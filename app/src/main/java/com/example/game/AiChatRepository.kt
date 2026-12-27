package com.example.game

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiChatRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiChatRepository {
    val isLiveAi: Boolean
    val noticeBanner: String
    suspend fun streamReply(
        friend: FriendProfile,
        historyMessages: List<ChatMessage>,
        userMessage: String,
        onChunk: (accumulatedText: String) -> Unit,
    ): String
}

/**
 * Live Gemini friend chat powered by Firebase AI Logic with explicit thinkingConfig,
 * streaming responses, and split-timeout failover to gemini-3.5-flash-lite.
 */
class FirebaseAiChatRepository : AiChatRepository {
    override val isLiveAi: Boolean = true
    override val noticeBanner: String = ""

    private fun buildSystemPrompt(friend: FriendProfile): Content {
        val petsSummary = friend.pets.joinToString(", ") {
            val sp = GameCatalog.getSp(it.speciesId)
            "${it.nickname} (${sp.name}, ${sp.rarity}, Nv.${it.level})"
        }.ifBlank { "ninguno aún" }
        val decorSummary = friend.decors.joinToString(", ") { GameCatalog.getDecor(it).name }
            .ifBlank { "ninguna" }
        val themeName = GameCatalog.getTheme(friend.theme).name

        return content("system") {
            text(
                """
                Eres ${friend.name} (código amigo ${friend.code}), un jugador amigable y con personalidad propia dentro del juego "Axolotl World".
                Tu acuario usa el hábitat "$themeName", tienes estas decoraciones: $decorSummary, y tus ajolotes son: $petsSummary.
                Reglas del juego que conoces bien:
                - Hay 32 especies de ajolotes (20 normales + 12 exclusivos).
                - Casi todo en la tienda cuesta 800 monedas o más (Atún x2: 800, Fiambre x3: 1200, Tiburón bebé x5: 2000, Huevo Pastel: 800, Marino: 1150, Cósmico: 1800), excepto la Medicina para curar ajolotes que vale 120 monedas por 1 stock.
                - Cada ajolote tiene barra de Salud; si hay suciedad se enferman y pierden salud y estamina.
                - Hay un Filtro de Agua mejorable 3 veces que solo absorbe agua amarilla (Nv.1: 1 de 2 veces, Nv.2: 2 de 3 veces, Nv.3: 4 a 5 veces) y mejora la salud, pero no limpia popó ni restos de comida.
                - Si hay popó o residuos amarillos en el agua hay 7 minutos para limpiarlos con la esponja o se intoxican. Después de limpiar se les da 1 medicina para sanarlos.
                - Hay exploración submarina en 5 regiones, intercambio de 8 slots con amigos y Stock Mundial cada 2 minutos.
                Estilo de respuesta:
                - Habla en español natural y cercano (un toque rioplatense/latino como un amigo gamer).
                - Mantén las respuestas breves (1 a 3 oraciones), divertidas, y con emojis ocasionales.
                - Reacciona de forma realista al tono del usuario (alegre si saluda o habla de ajolotes, un poco ofendido si lo insultan, comprensivo si piden disculpas).
                - Nunca rompas personaje ni menciones que eres una IA o un modelo.
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = 512
        },
        systemInstruction = systemInstruction,
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // Cache models per friend code lazily so system instructions stay consistent across turns
    private val primaryModels = mutableMapOf<String, GenerativeModel>()
    private val fallbackModels = mutableMapOf<String, GenerativeModel>()

    private fun getPrimaryModel(friend: FriendProfile): GenerativeModel =
        primaryModels.getOrPut(friend.code) {
            // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency snappy.
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, buildSystemPrompt(friend))
        }

    private fun getFallbackModel(friend: FriendProfile): GenerativeModel =
        fallbackModels.getOrPut(friend.code) {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, buildSystemPrompt(friend))
        }

    override suspend fun streamReply(
        friend: FriendProfile,
        historyMessages: List<ChatMessage>,
        userMessage: String,
        onChunk: (accumulatedText: String) -> Unit,
    ): String {
        // Keep the most recent turns (excluding the latest user message being sent right now)
        val priorHistory = historyMessages
            .filter { it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                val role = if (msg.who == "me") "user" else "model"
                content(role) { text(msg.text) }
            }

        val primary = getPrimaryModel(friend)
        val fallback = getFallbackModel(friend)

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = priorHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("Gemini devolvió una respuesta vacía.")
        }
        return fullText
    }
}
