package com.example.game

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class GameUiState(
    val mode: AppMode = AppMode.MENU,
    val tool: ToolType = ToolType.PET,
    val modal: ModalType = ModalType.NONE,
    val activeIdx: Int = 0,
    val accounts: List<AccountSave> = emptyList(),
    val accountName: String = "Cuenta 1",
    val avatarSp: String = "lulu",
    val friendCode: String = "AXO-0000",
    val coins: Int = 950,
    val crystals: Int = 8,
    val capacity: Int = 6,
    val capUpgrades: Int = 0,
    val themeId: String = "pastel",
    val unlockedThemes: List<String> = listOf("pastel"),
    val unlockedDecor: List<String> = listOf("coral"),
    val placedDecor: List<PlacedDecor> = emptyList(),
    val unlockedAcc: List<String> = listOf("none"),
    val discovered: List<String> = listOf("lulu"),
    val eggBag: List<String> = emptyList(),
    val foodBag: Map<String, Int> = emptyMap(),
    val activeFood: String = "worm",
    val axolotls: List<AxolotlPet> = emptyList(),
    val friends: List<FriendProfile> = emptyList(),
    val notifsEnabled: Boolean = true,
    val notifications: List<String> = emptyList(),
    val unreadCount: Int = 0,
    val notifPopup: String? = null,
    val toast: String? = null,
    val toxicSecondsRemaining: Int = 0,
    val musicOn: Boolean = false,
    val sfxOn: Boolean = true,
    val exploreRegionId: String? = null,
    val exploreTreasureCount: Int = 0,
    val visitFriend: FriendProfile? = null,
    val selectedPetUid: Long? = null,
    val selectedFriendCode: String? = null,
    val stockTimerSec: Int = 120,
    val stockOffers: List<StockOffer> = emptyList(),
    val myStock: List<MyStockItem> = emptyList(),
    val festivalClaimed: Boolean = false,
    val shopTab: String = "food",
    val axopediaTab: String = "normal",
    val stockTab: String = "plaza",
    val aiChatNotice: String = "",
    val isLiveAi: Boolean = true,
    val chatTypingFriendCode: String? = null,
    val chatStreamingText: String = "",
    val chatError: String? = null,
    val filterLevel: Int = 0,
    val medicineBag: Int = 0,
    val dirtCount: Int = 0,
    val tradeWorld: TradeWorldUiState = TradeWorldUiState(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val persistence = GamePersistence(application)
    val soundEngine = SoundEngine()
    val aiChatRepository: AiChatRepository = FirebaseAiChatRepository()

    private var db: GameDatabase = persistence.load()
    private val st: AccountSave
        get() = db.accounts[db.activeIdx]

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _renderState = MutableStateFlow(RenderSnapshot())
    val renderState: StateFlow<RenderSnapshot> = _renderState.asStateFlow()

    val tradeWorld = TradeWorldController()
    private val _tradeWorldRender = MutableStateFlow(TradeWorldSnapshot())
    val tradeWorldRender: StateFlow<TradeWorldSnapshot> = _tradeWorldRender.asStateFlow()
    private var plazaLastNearbyStallId: String? = null
    private var plazaLastNearbyNpcId: String? = null

    private var mode: AppMode = AppMode.MENU
    private var tool: ToolType = ToolType.PET
    private var modal: ModalType = ModalType.NONE
    private var unread = 0
    private var tick = 0
    private var visitFriend: FriendProfile? = null
    private var exploreRegion: ExploreRegion? = null
    private var selectedPetUid: Long? = null
    private var selectedFriendCode: String? = null
    private var stockTimer = 120
    private var stockOffers = GameCatalog.generateStockOffers()

    private val foods = mutableListOf<FoodDrop>()
    private val bubbles = mutableListOf<BubbleParticle>()
    private val emojis = mutableListOf<FloatingEmoji>()
    private val dirt = mutableListOf<DirtItem>()
    private var dirtSpawnCooldownSec = Random.nextInt(30, 50)
    private var residueSpawnCounter = 0
    private val expItems = mutableListOf<ExploreTreasure>()
    private var expCd = 240

    private var subX = 60f
    private var subY = 130f
    private var subVx = 0f
    private var subVy = 0f
    private var subDir = 1
    private var subTx: Float? = null
    private var subTy: Float? = null

    private var ptrX = GameCatalog.WORLD_W / 2f
    private var ptrY = GameCatalog.WORLD_H / 2f
    private var ptrDown = false
    private var ptrPet = false
    private var ptrRub = 0f
    private var ptrLx = 0f
    private var ptrLy = 0f
    private var ptrCd = 0
    private var grabPet: AxolotlPet? = null

    private var toastJob: Job? = null
    private var notifJob: Job? = null
    private var lastSecMs = System.currentTimeMillis()
    private var renderVersion = 0

    init {
        syncUiState()
        startGameLoop()
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            while (isActive) {
                stepFrame()
                val now = System.currentTimeMillis()
                if (now - lastSecMs >= 1000L) {
                    lastSecMs = now
                    stepSecond()
                }
                delay(16L) // ~60fps simulation
            }
        }
    }

    private fun stepFrame() {
        tick++
        if (ptrCd > 0) ptrCd--
        val w = GameCatalog.WORLD_W
        val h = GameCatalog.WORLD_H

        when (mode) {
            AppMode.MENU -> {
                // Static decorative pets animate via tick
            }
            AppMode.TRADE_WORLD -> {
                tradeWorld.stepFrame()
                val nStall = tradeWorld.nearbyStall?.id
                val nNpc = tradeWorld.nearbyNpc?.id
                if (nStall != plazaLastNearbyStallId || nNpc != plazaLastNearbyNpcId) {
                    plazaLastNearbyStallId = nStall
                    plazaLastNearbyNpcId = nNpc
                    syncUiState()
                }
            }
            AppMode.VISIT -> {
                val fr = visitFriend
                if (fr != null) {
                    fr.pets.forEachIndexed { idx, p ->
                        if (p.vx == 0f && p.vy == 0f) {
                            p.x = 80f + idx * 85f
                            p.y = 120f + idx * 15f
                            p.vx = if (idx % 2 == 0) 0.38f else -0.35f
                            p.vy = 0.1f
                            p.dir = if (p.vx >= 0) 1 else -1
                            p.phase = idx.toFloat()
                        }
                        p.x += p.vx
                        p.y += p.vy
                        if (p.x < 28f || p.x > w - 28f) {
                            p.vx *= -1f
                            p.dir = if (p.vx > 0f) 1 else -1
                        }
                        if (p.y < 40f || p.y > h - 50f) p.vy *= -1f
                        updatePetAnimTimers(p)
                    }
                }
            }
            AppMode.TANK -> {
                st.placedEggs.forEach { pe ->
                    if (pe.wiggle > 0) pe.wiggle--
                }
                for (i in foods.indices.reversed()) {
                    val f = foods[i]
                    f.y = min(h - 38f, f.y + f.vy)
                }
                val foodToxic = dirt.any { it.kind == "food_waste" }
                var ateFood = false
                for (a in st.axolotls) {
                    updatePetAnimTimers(a)
                    if (grabPet === a) continue
                    val sp = GameCatalog.getSp(a.speciesId)
                    if (foods.isNotEmpty() && !foodToxic) {
                        var nr = foods[0]
                        var md = hypot(nr.x - a.x, nr.y - a.y)
                        for (f in foods) {
                            val d = hypot(f.x - a.x, f.y - a.y)
                            if (d < md) {
                                md = d
                                nr = f
                            }
                        }
                        val ang = atan2(nr.y - a.y, nr.x - a.x)
                        val spd = if (sp.personality == "Glotón") 1.25f else 0.9f
                        a.vx = cos(ang) * spd
                        a.vy = sin(ang) * spd
                        a.dir = if (a.vx >= 0f) 1 else -1
                        if (md < 13f) {
                            val mult = nr.mult
                            foods.remove(nr)
                            a.hunger = min(100f, a.hunger + 18f * mult)
                            a.funStat = min(100f, a.funStat + 6f * mult)
                            a.squish = 0.25f
                            st.coins += 12f * mult
                            gainXp(a, 6 * mult)
                            soundEngine.playEat()
                            spawnEmoji(a.x, a.y - 4f, if (mult >= 5) "🤩" else if (mult >= 2) "😋" else "☺️", 1.2f)
                            ateFood = true
                        }
                    } else {
                        a.actionTimer--
                        if (a.actionTimer <= 0) {
                            val r = Random.nextFloat()
                            if (r < 0.2f || (sp.personality == "Dormilón" && r < 0.45f)) {
                                a.action = "sleep"
                                a.actionTimer = 140 + Random.nextInt(120)
                                a.vx = 0f
                                a.vy = 0.1f
                            } else if (r < 0.26f) {
                                a.action = "hop"
                                a.actionTimer = 30
                                a.vy = -1.3f
                                a.vx = (if (Random.nextBoolean()) 1f else -1f) * 0.6f
                            } else {
                                a.action = "swim"
                                a.actionTimer = 110 + Random.nextInt(140)
                                val spv = if (a.sick) 0.2f else if (sp.personality == "Tranquilo") 0.25f else 0.48f
                                a.vx = (if (Random.nextBoolean()) 1f else -1f) * (spv + Random.nextFloat() * 0.2f)
                                a.vy = (Random.nextFloat() - 0.5f) * 0.22f
                            }
                        }
                        if (a.action == "hop") a.vy += 0.06f
                        if (abs(a.vx) > 0.05f && a.petHeat <= 0) a.dir = if (a.vx > 0f) 1 else -1
                    }
                    a.x += a.vx
                    a.y += a.vy
                    if (a.x < 28f) {
                        a.x = 28f
                        a.vx = abs(a.vx)
                        a.dir = 1
                    }
                    if (a.x > w - 28f) {
                        a.x = w - 28f
                        a.vx = -abs(a.vx)
                        a.dir = -1
                    }
                    if (a.y < 36f) {
                        a.y = 36f
                        a.vy = abs(a.vy)
                    }
                    if (a.y > h - 48f) {
                        a.y = h - 48f
                        a.vy = -abs(a.vy) * 0.4f
                    }
                }
                if (ateFood) {
                    save()
                    syncUiState()
                }
            }
            AppMode.EXPLORE -> {
                val tx = subTx
                val ty = subTy
                if (tx != null && ty != null) {
                    val dx = tx - subX
                    val dy = ty - subY
                    val d = hypot(dx, dy)
                    if (d < 4f) {
                        subTx = null
                        subTy = null
                        subVx *= 0.6f
                        subVy *= 0.6f
                    } else {
                        subVx = (dx / d) * 1.9f
                        subVy = (dy / d) * 1.6f
                    }
                } else {
                    subVx *= 0.88f
                    subVy *= 0.88f
                }
                if (abs(subVx) > 0.1f) subDir = if (subVx >= 0f) 1 else -1
                subX = (subX + subVx).coerceIn(22f, w - 22f)
                subY = (subY + subVy).coerceIn(28f, h - 48f)
                expCd--
                if (expCd <= 0 && expItems.size < 3) {
                    expCd = 380 + Random.nextInt(260)
                    val rl = Random.nextFloat()
                    val kind = when {
                        rl > 0.985f -> "egg"
                        rl > 0.93f -> "crystal"
                        rl > 0.18f -> "coin"
                        else -> "empty"
                    }
                    expItems.add(
                        ExploreTreasure(
                            x = 70f + Random.nextFloat() * (w - 100f),
                            y = 36f + Random.nextFloat() * (h - 80f),
                            kind = kind,
                            phase = Random.nextFloat() * 6f,
                        )
                    )
                    syncUiState()
                }
                for (i in expItems.indices.reversed()) {
                    val it = expItems[i]
                    val iy = it.y + sin(tick * 0.08f + it.phase) * 2f
                    if (hypot(subX - it.x, subY - iy) < 20f) {
                        expItems.removeAt(i)
                        when (it.kind) {
                            "coin" -> {
                                st.coins += 25f
                                soundEngine.playCoin()
                                showToast("🪙 +25 Monedas")
                            }
                            "crystal" -> {
                                st.crystals += 1
                                soundEngine.playCoin()
                                showToast("💎 +1 Cristal")
                            }
                            "egg" -> {
                                if (st.eggBag.size >= 4) {
                                    showToast("🥚 ¡Bolsa llena (4/4)!")
                                } else {
                                    st.eggBag.add(if (Random.nextFloat() < 0.2f) "egg_cosmic" else "egg_coral")
                                    soundEngine.playHatch()
                                    showToast("🥚 ¡Huevo raro encontrado!")
                                }
                            }
                            else -> {
                                soundEngine.playSad()
                                showToast("🪨 Solo una piedra...")
                            }
                        }
                        save()
                        syncUiState()
                    }
                }
            }
        }

        if (tick % 30 == 0) {
            bubbles.add(
                BubbleParticle(
                    x = 20f + Random.nextFloat() * (w - 40f),
                    y = h - 40f,
                    r = 1.5f + Random.nextFloat() * 1.5f,
                    vy = -0.38f,
                    life = 240,
                )
            )
        }
        for (i in bubbles.indices.reversed()) {
            val b = bubbles[i]
            b.y += b.vy
            b.life--
            if (b.life <= 0 || b.y < 6f) bubbles.removeAt(i)
        }
        for (i in emojis.indices.reversed()) {
            val em = emojis[i]
            em.y += em.vy
            em.life--
            if (em.life <= 0) emojis.removeAt(i)
        }

        renderVersion++
        val activeTheme = when (mode) {
            AppMode.VISIT -> visitFriend?.theme ?: "pastel"
            else -> st.theme
        }
        val activeDecor = when (mode) {
            AppMode.VISIT -> visitFriend?.placedDecor?.toList() ?: emptyList()
            else -> st.placedDecor.toList()
        }
        val activePets = when (mode) {
            AppMode.MENU -> GameCatalog.TITLE_DECORATIVE_PETS
            AppMode.VISIT -> visitFriend?.pets?.map { it.copy() } ?: emptyList()
            else -> st.axolotls.map { it.copy() }
        }
        _renderState.value = RenderSnapshot(
            tick = tick,
            mode = mode,
            themeId = activeTheme,
            exploreRegionId = exploreRegion?.id,
            axolotls = activePets,
            placedDecor = activeDecor,
            placedEggs = if (mode == AppMode.TANK) st.placedEggs.map { it.copy() } else emptyList(),
            dirt = if (mode == AppMode.TANK) dirt.map { it.copy() } else emptyList(),
            foods = if (mode == AppMode.TANK) foods.map { it.copy() } else emptyList(),
            bubbles = bubbles.map { it.copy() },
            emojis = emojis.map { it.copy() },
            subX = subX,
            subY = subY,
            subDir = subDir,
            treasures = if (mode == AppMode.EXPLORE) expItems.toList() else emptyList(),
            isPettingHandVisible = mode == AppMode.TANK && ptrPet && ptrDown,
            handX = ptrX,
            handY = ptrY,
            handRub = ptrRub,
            filterLevel = if (mode == AppMode.TANK) st.filterLevel else 0,
        )
        if (mode == AppMode.TRADE_WORLD) {
            _tradeWorldRender.value = tradeWorld.toSnapshot(
                tick = tick,
                playerName = st.name,
                petSpId = st.avatarSp,
                avatar = currentAvatar(),
            )
        }
    }

    private fun updatePetAnimTimers(a: AxolotlPet) {
        a.tilt *= 0.9f
        a.squish *= 0.85f
        if (a.petHeat > 0) a.petHeat--
        if (a.blink > 0) a.blink-- else if (Random.nextFloat() < 0.006f) a.blink = 7
    }

    private fun stepSecond() {
        stockTimer--
        if (stockTimer <= 0) {
            stockTimer = 120
            stockOffers = GameCatalog.generateStockOffers()
            if (st.myStock.isNotEmpty() && Random.nextFloat() < 0.65f) {
                val deal = st.myStock.removeAt(0)
                addAxolotl(deal.wantId, "Intercambio de Stock")
                notify("¡Aceptaron tu oferta en Stock (${deal.giveLabel})!")
            }
        }

        if (mode == AppMode.TRADE_WORLD) {
            tradeWorld.stepSecond { lot, playerWon ->
                handleAuctionSettled(lot, playerWon)
            }
            syncUiState()
        }

        if (mode != AppMode.MENU && mode != AppMode.VISIT && mode != AppMode.TRADE_WORLD) {
            for (i in st.placedEggs.indices.reversed()) {
                val pe = st.placedEggs[i]
                val et = GameCatalog.getEgg(pe.typeId)
                pe.progress += 0.55f * (if (pe.warming > 0) 2.6f else 1f)
                pe.warming = max(0, pe.warming - 1)
                if (pe.progress >= pe.maxTime) {
                    st.placedEggs.removeAt(i)
                    val chosen = et.pool.random()
                    addAxolotl(chosen, "Incubado en ${et.name}", pe.x, pe.y - 16f)
                }
            }

            if (mode == AppMode.TANK) {
                if (st.filterLevel > 0 && tick % 2 == 0) {
                    // Subtle bubble stream emitted from tank water filter on the left wall
                    bubbles.add(
                        BubbleParticle(
                            x = 20f + (Random.nextFloat() - 0.5f) * 6f,
                            y = 112f,
                            r = 1.4f + Random.nextFloat() * 1.4f,
                            vy = -0.5f,
                            life = 110,
                        )
                    )
                }
                if (dirt.size < 4) {
                    dirtSpawnCooldownSec--
                    if (dirtSpawnCooldownSec <= 0) {
                        dirtSpawnCooldownSec = Random.nextInt(35, 65)
                        val r = Random.nextFloat()
                        val kind = when {
                            r < 0.55f -> "food_waste"
                            r < 0.83f -> "poop"
                            else -> "residue"
                        }
                        if (kind == "residue" && shouldFilterAbsorbResidue(st.filterLevel)) {
                            // Water filter absorbs yellow residue ONLY — never food_waste or poop
                            repeat(6) {
                                bubbles.add(
                                    BubbleParticle(
                                        x = 22f + (Random.nextFloat() - 0.5f) * 14f,
                                        y = 118f + (Random.nextFloat() - 0.5f) * 16f,
                                        r = 2f + Random.nextFloat() * 2f,
                                        vy = -0.6f,
                                        life = 120,
                                    )
                                )
                            }
                            spawnEmoji(26f, 108f, "🫧", 1.2f)
                            notify("🫧 ¡El Filtro Nv.${st.filterLevel} absorbió el agua amarilla!")
                            showToast("🫧 ¡Filtro absorbió residuos amarillos!")
                        } else {
                            dirt.add(
                                DirtItem(
                                    id = System.currentTimeMillis() + Random.nextLong(1000),
                                    kind = kind,
                                    x = 45f + Random.nextFloat() * (GameCatalog.WORLD_W - 90f),
                                    y = GameCatalog.WORLD_H - 42f - Random.nextFloat() * 14f,
                                    age = 0,
                                )
                            )
                            if (kind == "poop") notify("💩 ¡Hay popó! Límpiala antes de 7 min")
                            else if (kind == "residue") notify("☣️ ¡Residuos amarillos! Límpialos antes de 7 min")
                        }
                    }
                }
                val hasFW = dirt.any { it.kind == "food_waste" }
                val hasPoop = dirt.any { it.kind == "poop" }
                val hasResidue = dirt.any { it.kind == "residue" }
                var maxD = 0
                dirt.forEach { d ->
                    d.age++
                    if ((d.kind == "poop" || d.kind == "residue") && d.age > maxD) maxD = d.age
                }
                if (maxD > 0) {
                    val rem = max(0, 420 - maxD)
                    if (rem == 0 && st.axolotls.isNotEmpty()) {
                        val dead = st.axolotls.removeAt(st.axolotls.lastIndex)
                        dirt.removeAll { it.kind != "food_waste" }
                        soundEngine.playSad()
                        notify("💀 ${dead.nickname} murió por suciedad (7 min)")
                        showToast("💀 ¡${dead.nickname} murió!")
                        if (st.axolotls.isEmpty()) addAxolotl("lulu", "Nuevo comienzo")
                    }
                }
                val anyD = dirt.isNotEmpty()
                val deadByHealth = mutableListOf<AxolotlPet>()
                for (a in st.axolotls) {
                    if (anyD) {
                        a.sick = true
                        val healthDrain = (if (hasResidue) 1.3f else 0f) +
                            (if (hasPoop) 0.8f else 0f) +
                            (if (hasFW) 0.45f else 0f)
                        a.health = max(0f, a.health - healthDrain)
                        if (a.health <= 0f) {
                            deadByHealth.add(a)
                        }
                    } else {
                        if (st.filterLevel > 0 && a.health < 100f) {
                            a.health = min(100f, a.health + 0.35f * st.filterLevel)
                        }
                        a.sick = a.health < 75f
                    }
                    a.hunger = max(12f, a.hunger - 0.55f)
                    a.funStat = max(14f, a.funStat - if (hasFW) 1.5f else 0.45f)
                    a.energy = if (anyD) {
                        val eDrain = if (hasFW) 1.8f else if (hasResidue) 1.1f else 0.8f
                        max(10f, a.energy - eDrain)
                    } else if (a.action == "sleep") {
                        min(100f, a.energy + 1.6f)
                    } else {
                        max(18f, a.energy - 0.25f)
                    }
                    if (a.sick && Random.nextFloat() < 0.35f) spawnEmoji(a.x, a.y, "🤢")
                    else if (a.hunger < 30f) spawnEmoji(a.x, a.y, if (Random.nextBoolean()) "💀" else "😢")
                }
                if (deadByHealth.isNotEmpty()) {
                    deadByHealth.forEach { dead ->
                        st.axolotls.remove(dead)
                        soundEngine.playSad()
                        notify("💀 ${dead.nickname} murió por salud baja")
                        showToast("💀 ¡${dead.nickname} murió! Usa filtro y medicina")
                    }
                    if (st.axolotls.isEmpty()) addAxolotl("lulu", "Nuevo comienzo")
                }
            }
            save()
        }
        syncUiState()
    }

    // POINTER GESTURES IN WORLD COORDINATES (440 x 260)
    fun onCanvasDown(wx: Float, wy: Float) {
        ptrX = wx
        ptrY = wy
        ptrLx = wx
        ptrLy = wy
        ptrDown = true
        if (mode == AppMode.MENU || mode == AppMode.VISIT) return
        if (mode == AppMode.EXPLORE) {
            subTx = wx
            subTy = wy
            bubbles.add(BubbleParticle(subX, subY, 2f, -0.5f, 45))
            return
        }
        when (tool) {
            ToolType.PET -> {
                if (!rubPet(wx, wy, true)) {
                    bubbles.add(BubbleParticle(wx, wy, 2.5f, -0.55f, 90))
                    soundEngine.playBubble()
                }
            }
            ToolType.GRAB -> {
                for (i in st.axolotls.indices.reversed()) {
                    val a = st.axolotls[i]
                    if (hypot(wx - a.x, wy - a.y) < 28f) {
                        grabPet = a
                        a.spinTotal = 0f
                        soundEngine.playSpin()
                        return
                    }
                }
            }
            ToolType.FEED -> {
                if (foods.size < 10) {
                    var fid = st.activeFood
                    if (fid != "worm") {
                        val count = st.foodBag[fid] ?: 0
                        if (count > 0) {
                            st.foodBag[fid] = count - 1
                            if (count - 1 <= 0) st.activeFood = "worm"
                        } else {
                            fid = "worm"
                            st.activeFood = "worm"
                        }
                    }
                    val fd = GameCatalog.getFd(fid)
                    foods.add(
                        FoodDrop(
                            x = wx,
                            y = min(wy, GameCatalog.WORLD_H - 44f),
                            vy = 0.36f,
                            mult = fd.mult,
                            colorHex = fd.colorHex,
                            icon = fd.icon,
                        )
                    )
                    soundEngine.playBubble()
                    save()
                    syncUiState()
                }
            }
            ToolType.BUBBLE -> {
                repeat(5) {
                    bubbles.add(
                        BubbleParticle(
                            x = wx + (Random.nextFloat() - 0.5f) * 16f,
                            y = wy + (Random.nextFloat() - 0.5f) * 10f,
                            r = 2f + Random.nextFloat() * 2.5f,
                            vy = -0.45f,
                            life = 150,
                        )
                    )
                }
                soundEngine.playBubble()
            }
            ToolType.CLEAN -> {
                cleanDirtAt(wx, wy)
            }
            ToolType.MEDICINE -> {
                for (i in st.axolotls.indices.reversed()) {
                    val a = st.axolotls[i]
                    if (hypot(wx - a.x, wy - a.y) < 30f) {
                        useMedicine(a.uid)
                        return
                    }
                }
                showToast("Toca un ajolote para darle medicina 💊")
            }
            ToolType.INSPECT -> {
                for (i in st.axolotls.indices.reversed()) {
                    val a = st.axolotls[i]
                    if (hypot(wx - a.x, wy - a.y) < 28f) {
                        soundEngine.playClick()
                        selectedPetUid = a.uid
                        modal = ModalType.PET_SHEET
                        syncUiState()
                        return
                    }
                }
                showToast("Toca un ajolote para abrir su Ficha")
            }
            ToolType.POKE -> {
                for (i in st.axolotls.indices.reversed()) {
                    val a = st.axolotls[i]
                    if (hypot(wx - a.x, wy - a.y) < 28f) {
                        a.funStat = max(10f, a.funStat - 12f)
                        a.friendship = max(10f, a.friendship - 6f)
                        a.squish = -0.25f
                        a.vx = if (a.x < wx) -1.4f else 1.4f
                        val bad = listOf("😢", "💀", "😭", "💔", "😠").random()
                        a.moodEmoji = bad
                        spawnEmoji(a.x, a.y - 6f, bad, 1.25f)
                        soundEngine.playSad()
                        save()
                        syncUiState()
                        return
                    }
                }
            }
        }
    }

    fun onCanvasMove(wx: Float, wy: Float) {
        ptrX = wx
        ptrY = wy
        if (!ptrDown || mode == AppMode.MENU || mode == AppMode.VISIT) return
        if (mode == AppMode.EXPLORE) {
            subTx = wx
            subTy = wy
            return
        }
        if (tool == ToolType.PET && hypot(wx - ptrLx, wy - ptrLy) > 2f) {
            ptrRub += 0.45f
            rubPet(wx, wy, false)
            ptrLx = wx
            ptrLy = wy
        } else if (tool == ToolType.GRAB) {
            val g = grabPet
            if (g != null) {
                val dx = wx - ptrLx
                val dy = wy - ptrLy
                g.x = wx.coerceIn(24f, GameCatalog.WORLD_W - 24f)
                g.y = wy.coerceIn(26f, GameCatalog.WORLD_H - 44f)
                g.spinAngle += (dx + dy) * 0.09f
                g.spinTotal += hypot(dx, dy)
                if (g.spinTotal > 45f && ptrCd <= 0) {
                    ptrCd = 18
                    soundEngine.playSpin()
                    spawnEmoji(g.x, g.y - 8f, if (g.spinTotal > 180f) "😵" else "🌀", 1.15f)
                }
                ptrLx = wx
                ptrLy = wy
            }
        } else if (tool == ToolType.CLEAN) {
            cleanDirtAt(wx, wy)
            ptrLx = wx
            ptrLy = wy
        } else if (tool == ToolType.BUBBLE && ptrCd <= 0) {
            ptrCd = 8
            bubbles.add(
                BubbleParticle(
                    x = wx + (Random.nextFloat() - 0.5f) * 14f,
                    y = wy + (Random.nextFloat() - 0.5f) * 8f,
                    r = 1.8f + Random.nextFloat() * 2.2f,
                    vy = -0.45f,
                    life = 140,
                )
            )
            soundEngine.playBubble()
        }
    }

    private fun cleanDirtAt(wx: Float, wy: Float) {
        var cleaned = false
        val iter = dirt.iterator()
        while (iter.hasNext()) {
            val d = iter.next()
            if (hypot(wx - d.x, wy - d.y) < 32f) {
                iter.remove()
                cleaned = true
                st.coins += 25f
                spawnEmoji(d.x, d.y, "✨", 1.15f)
            }
        }
        if (cleaned) {
            soundEngine.playCoin()
            showToast("🧽 ¡Limpio! +25 🪙")
            if (dirt.isEmpty()) {
                dirtSpawnCooldownSec = max(dirtSpawnCooldownSec, 35)
                var needsMed = false
                st.axolotls.forEach { a ->
                    if (a.health < 75f) {
                        a.sick = true
                        needsMed = true
                    } else {
                        a.sick = false
                        spawnEmoji(a.x, a.y, "☺️")
                    }
                }
                if (needsMed) {
                    showToast("🧽 ¡Limpio! Ahora dales medicina 💊 para curarlos")
                }
            }
            save()
            syncUiState()
        }
    }

    fun onCanvasUp() {
        ptrDown = false
        ptrPet = false
        grabPet?.let {
            it.spinAngle = 0f
            grabPet = null
            save()
        }
    }

    private fun rubPet(px: Float, py: Float, tap: Boolean): Boolean {
        for (pe in st.placedEggs) {
            if (hypot(px - pe.x, py - (pe.y - 6f)) < 25f) {
                pe.warming = 3
                pe.wiggle = 12
                ptrPet = true
                if (ptrCd <= 0) {
                    ptrCd = 14
                    soundEngine.playPet()
                    spawnEmoji(pe.x, pe.y - 10f, "🔥", 0.9f)
                }
                return true
            }
        }
        for (i in st.axolotls.indices.reversed()) {
            val a = st.axolotls[i]
            if (hypot(px - a.x, py - a.y) < 28f) {
                ptrPet = true
                val belly = py >= a.y - 1f
                a.petHeat = 24
                a.tilt = if (belly) a.dir * -0.38f else 0f
                a.squish = 0.24f
                a.vx *= 0.68f
                a.vy *= 0.68f
                if (ptrCd <= 0 || tap) {
                    ptrCd = 15
                    a.friendship = min(100f, a.friendship + 3f)
                    a.funStat = min(100f, a.funStat + 4f)
                    gainXp(a, 4)
                    st.coins += 8f
                    soundEngine.playPet()
                    val em = (if (belly) listOf("☺️", "🥰", "💖", "✨") else listOf("☺️", "😍", "💕")).random()
                    a.moodEmoji = em
                    spawnEmoji(a.x, a.y - 4f, em, 1.15f)
                    if (tap) showToast(if (belly) "🤚 ¡Cosquillas en la panza de ${a.nickname}! ☺️" else "🤚 ¡Mimitos a ${a.nickname}! 🥰")
                    save()
                    syncUiState()
                }
                return true
            }
        }
        return false
    }

    private fun spawnEmoji(x: Float, y: Float, emoji: String, scale: Float = 1f) {
        emojis.add(
            FloatingEmoji(
                x = x + (Random.nextFloat() - 0.5f) * 14f,
                y = y - 10f,
                vy = -0.42f,
                life = 54,
                emoji = emoji,
                scale = scale,
            )
        )
    }

    private fun gainXp(a: AxolotlPet, amount: Int) {
        a.xp += amount
        while (a.xp >= a.level * 30) {
            a.xp -= a.level * 30
            a.level++
            st.coins += 40f
            soundEngine.playCoin()
            notify("${a.nickname} subió a Nivel ${a.level} (+40 🪙)")
            spawnEmoji(a.x, a.y, "🥳", 1.2f)
        }
    }

    private fun addAxolotl(spId: String, mem: String, sx: Float? = null, sy: Float? = null) {
        val s = GameCatalog.getSp(spId)
        if (!st.discovered.contains(spId)) {
            st.discovered.add(spId)
            notify("¡Nuevo en Axopedia: ${s.name}!")
        }
        soundEngine.playHatch()
        if (st.axolotls.size >= st.capacity) {
            st.coins += 75f
            showToast("Acuario lleno (${st.axolotls.size}/${st.capacity}): +75 🪙")
            save()
            syncUiState()
            return
        }
        val nx = sx ?: (80f + Random.nextFloat() * 270f)
        val ny = sy ?: (80f + Random.nextFloat() * 100f)
        st.axolotls.add(
            AxolotlPet(
                uid = System.currentTimeMillis() + Random.nextLong(1000),
                speciesId = spId,
                nickname = s.name,
                level = 1,
                xp = 0,
                hunger = 92f,
                energy = 96f,
                funStat = 92f,
                friendship = 60f,
                accessory = "none",
                sick = false,
                memory = mem,
                x = nx,
                y = ny,
                vx = (if (Random.nextBoolean()) 1f else -1f) * 0.4f,
                vy = -0.2f,
                dir = 1,
                action = "swim",
                actionTimer = 120,
                phase = Random.nextFloat() * 6f,
                squish = 0.3f,
                moodEmoji = "🥳",
            )
        )
        spawnEmoji(nx, ny, "🥳", 1.2f)
        save()
        syncUiState()
    }

    // NAVIGATION & MODALS
    fun enterGame() {
        mode = AppMode.TANK
        visitFriend = null
        exploreRegion = null
        modal = ModalType.NONE
        soundEngine.playHatch()
        syncUiState()
    }

    fun backToMenu() {
        exitSubModes()
        mode = AppMode.MENU
        modal = ModalType.NONE
        soundEngine.playClick()
        syncUiState()
    }

    fun enterTradeWorld() {
        mode = AppMode.TRADE_WORLD
        visitFriend = null
        exploreRegion = null
        modal = ModalType.NONE
        tradeWorld.activeStallId = null
        tradeWorld.activeNpcId = null
        tradeWorld.clearWalkTarget()
        soundEngine.playBubble()
        syncUiState()
        showToast("🏛️ ¡Bienvenido a la Plaza de Intercambio!")
    }

    fun exitSubModes() {
        if (mode == AppMode.EXPLORE || mode == AppMode.VISIT || mode == AppMode.TRADE_WORLD) mode = AppMode.TANK
        visitFriend = null
        exploreRegion = null
        tradeWorld.clearWalkTarget()
        syncUiState()
    }

    fun selectTool(t: ToolType) {
        soundEngine.playClick()
        tool = t
        syncUiState()
    }

    fun selectActiveFood(foodId: String) {
        st.activeFood = foodId
        save()
        syncUiState()
    }

    fun openModal(m: ModalType, clearMode: Boolean = false) {
        soundEngine.playClick()
        if (clearMode && (mode == AppMode.EXPLORE || mode == AppMode.VISIT)) {
            mode = AppMode.TANK
            visitFriend = null
            exploreRegion = null
        }
        if (m == ModalType.NOTIFS) unread = 0
        if ((m == ModalType.FRIENDS || m == ModalType.TRADE_STOCK) && !isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return
        }
        modal = m
        syncUiState()
    }

    fun closeModal() {
        soundEngine.playClick()
        modal = ModalType.NONE
        syncUiState()
    }

    fun openPetSheet(uid: Long) {
        soundEngine.playClick()
        selectedPetUid = uid
        modal = ModalType.PET_SHEET
        syncUiState()
    }

    fun setShopTab(tab: String) {
        _uiState.update { it.copy(shopTab = tab) }
    }

    fun setAxopediaTab(tab: String) {
        _uiState.update { it.copy(axopediaTab = tab) }
    }

    fun setStockTab(tab: String) {
        _uiState.update { it.copy(stockTab = tab) }
    }

    fun toggleMusic() {
        soundEngine.toggleMusic()
        syncUiState()
    }

    fun toggleSfx() {
        soundEngine.sfxEnabled = !soundEngine.sfxEnabled
        syncUiState()
    }

    fun toggleNotifs() {
        st.notifsEnabled = !st.notifsEnabled
        save()
        syncUiState()
    }

    // EGGS
    fun placeEgg(index: Int) {
        if (index !in st.eggBag.indices) return
        if (st.placedEggs.size >= 4) {
            showToast("Máximo 4 huevos incubando")
            return
        }
        val eid = st.eggBag.removeAt(index)
        val et = GameCatalog.getEgg(eid)
        st.placedEggs.add(
            PlacedEgg(
                uid = System.currentTimeMillis() + Random.nextLong(1000),
                typeId = et.id,
                x = 85f + Random.nextFloat() * (GameCatalog.WORLD_W - 170f),
                y = GameCatalog.WORLD_H - 40f,
                progress = 0f,
                maxTime = et.hatchTimeSec,
            )
        )
        soundEngine.playBubble()
        showToast("🥚 ¡${et.name} colocado! Frótalo para darle calor")
        save()
        syncUiState()
    }

    // PET ACTIONS
    fun equipAccessory(petUid: Long, accId: String) {
        st.axolotls.find { it.uid == petUid }?.let {
            it.accessory = accId
            soundEngine.playClick()
            save()
            syncUiState()
        }
    }

    fun renamePet(petUid: Long, newName: String) {
        val clean = newName.trim().take(18)
        if (clean.isEmpty()) return
        st.axolotls.find { it.uid == petUid }?.let {
            it.nickname = clean
            soundEngine.playClick()
            save()
            syncUiState()
            showToast("✏️ Ahora se llama $clean")
        }
    }

    // SHOP
    fun buyFood(foodId: String) {
        val fd = GameCatalog.getFd(foodId)
        if (st.coins < fd.cost) {
            showToast("Te faltan monedas 🪙")
            return
        }
        st.coins -= fd.cost
        st.foodBag[fd.id] = (st.foodBag[fd.id] ?: 0) + fd.pack
        st.activeFood = fd.id
        soundEngine.playCoin()
        save()
        syncUiState()
        showToast("🍽️ ¡Compraste ${fd.name} (x${fd.pack})!")
    }

    fun buyEgg(eggId: String) {
        val eg = GameCatalog.getEgg(eggId)
        if (st.eggBag.size >= 4) {
            showToast("Máximo 4 huevos")
            return
        }
        if (st.coins < eg.cost) {
            showToast("Faltan monedas 🪙")
            return
        }
        st.coins -= eg.cost
        st.eggBag.add(eg.id)
        soundEngine.playCoin()
        save()
        if (mode == AppMode.MENU) mode = AppMode.TANK
        modal = ModalType.NONE
        syncUiState()
        showToast("🥚 ¡${eg.name} guardado!")
    }

    fun upgradeCapacity() {
        if (st.capUpgrades >= 6) return
        val cost = 900 + st.capUpgrades * 300
        if (st.coins < cost) {
            showToast("Faltan monedas 🪙")
            return
        }
        st.coins -= cost
        st.capacity++
        st.capUpgrades++
        soundEngine.playHatch()
        save()
        syncUiState()
        showToast("📦 ¡Espacio ampliado a ${st.capacity}!")
    }

    fun buyDecor(decorId: String) {
        val d = GameCatalog.getDecor(decorId)
        if (st.unlockedDecor.contains(decorId)) return
        if (st.coins < d.cost) {
            showToast("Faltan monedas 🪙")
            return
        }
        st.coins -= d.cost
        st.unlockedDecor.add(decorId)
        if (st.placedDecor.size < 7) {
            st.placedDecor.add(PlacedDecor(decorId, 55f + Random.nextFloat() * (GameCatalog.WORLD_W - 110f), GameCatalog.WORLD_H - 36f))
        } else {
            showToast("Comprado (límite 7 puestas)")
        }
        soundEngine.playCoin()
        save()
        syncUiState()
    }

    fun buyAccessory(accId: String) {
        val ac = GameCatalog.getAc(accId)
        if (st.unlockedAcc.contains(accId)) return
        if (st.coins < ac.cost) {
            showToast("Faltan monedas 🪙")
            return
        }
        st.coins -= ac.cost
        st.unlockedAcc.add(accId)
        soundEngine.playCoin()
        save()
        syncUiState()
        showToast("🎀 ¡Desbloqueaste ${ac.name}!")
    }

    private fun shouldFilterAbsorbResidue(level: Int): Boolean {
        if (level <= 0) return false
        val idx = residueSpawnCounter++
        return when (level) {
            1 -> (idx % 2) == 0 // 1 de cada 2 veces
            2 -> (idx % 3) != 2 // 2 de cada 3 veces
            else -> {
                // Nivel 3: de 4 a 5 veces cada 5 (alterna ciclo de 5/5 y 4/5)
                val cycle = idx / 5
                val pos = idx % 5
                if (cycle % 2 == 0) true else pos != 4
            }
        }
    }

    fun buyMedicine(qty: Int = 1) {
        val totalCost = GameCatalog.MEDICINE_COST * qty
        if (st.coins < totalCost) {
            showToast("Faltan monedas ($totalCost 🪙)")
            return
        }
        st.coins -= totalCost
        st.medicineBag += qty
        soundEngine.playCoin()
        save()
        syncUiState()
        showToast("💊 ¡Compraste $qty medicina(s)!")
    }

    fun useMedicine(petUid: Long) {
        val pet = st.axolotls.find { it.uid == petUid } ?: return
        if (dirt.isNotEmpty()) {
            showToast("Primero limpia la suciedad del acuario 🧽")
            return
        }
        if (st.medicineBag <= 0) {
            showToast("Sin medicina. Compra en la Tienda (120 🪙)")
            return
        }
        if (!pet.sick && pet.health >= 99f) {
            showToast("${pet.nickname} ya está completamente sano 💖")
            return
        }
        st.medicineBag--
        pet.health = 100f
        pet.energy = min(100f, pet.energy + 25f)
        pet.sick = false
        pet.moodEmoji = "💖"
        spawnEmoji(pet.x, pet.y - 6f, "💊", 1.15f)
        spawnEmoji(pet.x, pet.y - 16f, "💖", 1.25f)
        soundEngine.playHatch()
        notify("💊 ¡Curaste a ${pet.nickname}! Salud al 100%")
        showToast("💖 ¡${pet.nickname} está sano de nuevo!")
        save()
        syncUiState()
    }

    fun buyOrUpgradeFilter() {
        val nextLevel = st.filterLevel + 1
        val info = GameCatalog.filterInfo(nextLevel)
        if (info == null) {
            showToast("¡El filtro ya está al máximo (Nv.3)!")
            return
        }
        if (st.coins < info.cost) {
            showToast("Faltan monedas (${info.cost} 🪙)")
            return
        }
        st.coins -= info.cost
        st.filterLevel = nextLevel
        soundEngine.playHatch()
        notify("🫧 ¡Instalaste ${info.name}! (${info.rateLabel})")
        showToast("🫧 ¡${info.name} activado!")
        save()
        syncUiState()
    }

    // HABITATS & DECOR
    fun selectOrBuyTheme(themeId: String) {
        val t = GameCatalog.getTheme(themeId)
        if (!st.unlockedThemes.contains(themeId)) {
            if (st.coins < t.cost) {
                showToast("Faltan monedas 🪙")
                return
            }
            st.coins -= t.cost
            st.unlockedThemes.add(themeId)
        }
        st.theme = themeId
        soundEngine.playClick()
        save()
        syncUiState()
    }

    fun togglePlacedDecor(decorId: String) {
        val placed = st.placedDecor.any { it.id == decorId }
        if (placed) {
            st.placedDecor.removeAll { it.id == decorId }
        } else {
            if (st.placedDecor.size >= 7) {
                showToast("Máximo 7 decoraciones")
                return
            }
            st.placedDecor.add(PlacedDecor(decorId, 45f + Random.nextFloat() * (GameCatalog.WORLD_W - 90f), GameCatalog.WORLD_H - 36f))
        }
        soundEngine.playBubble()
        save()
        syncUiState()
    }

    // EXPLORE
    fun launchExplore(regionId: String) {
        exploreRegion = GameCatalog.getRegion(regionId)
        mode = AppMode.EXPLORE
        subX = 50f
        subY = 130f
        subVx = 0f
        subVy = 0f
        subDir = 1
        subTx = null
        subTy = null
        expItems.clear()
        expCd = 200
        modal = ModalType.NONE
        soundEngine.playBubble()
        syncUiState()
    }

    // FESTIVAL
    fun claimFestivalReward() {
        if (st.eggBag.size >= 4) {
            showToast("Bolsa llena (4/4)")
            return
        }
        st.coins += 800f
        st.eggBag.add("egg_pastel")
        st.festivalClaimed = true
        soundEngine.playHatch()
        save()
        if (mode == AppMode.MENU) mode = AppMode.TANK
        modal = ModalType.NONE
        syncUiState()
        showToast("🎁 ¡Recibiste +800 🪙 y 1 Huevo Pastel!")
    }

    // ACCOUNTS & PROFILE
    fun setAvatar(spId: String) {
        st.avatarSp = spId
        save()
        syncUiState()
    }

    fun createAccount(rawName: String) {
        if (db.accounts.size >= 3) {
            showToast("Máximo 3 cuentas")
            return
        }
        val nm = rawName.trim().ifEmpty { "Cuenta ${db.accounts.size + 1}" }
        save()
        db.accounts.add(GameCatalog.freshSave(nm))
        db.activeIdx = db.accounts.lastIndex
        dirt.clear()
        dirtSpawnCooldownSec = Random.nextInt(30, 50)
        foods.clear()
        save()
        syncUiState()
        showToast("✨ ¡$nm creada!")
    }

    fun switchAccount(idx: Int) {
        if (idx !in db.accounts.indices) return
        save()
        db.activeIdx = idx
        dirt.clear()
        dirtSpawnCooldownSec = Random.nextInt(30, 50)
        foods.clear()
        save()
        syncUiState()
        showToast("Cambiaste a ${st.name}")
    }

    fun deleteAccount(idx: Int) {
        if (idx !in db.accounts.indices) return
        if (db.accounts.size == 1) {
            db.accounts[0] = GameCatalog.freshSave("Cuenta 1")
            db.activeIdx = 0
        } else {
            db.accounts.removeAt(idx)
            if (db.activeIdx >= db.accounts.size) db.activeIdx = 0
        }
        dirt.clear()
        dirtSpawnCooldownSec = Random.nextInt(30, 50)
        foods.clear()
        save()
        syncUiState()
        showToast("Cuenta borrada")
    }

    fun resetCurrentAccount() {
        val currentName = st.name
        db.accounts[db.activeIdx] = GameCatalog.freshSave(currentName)
        dirt.clear()
        dirtSpawnCooldownSec = Random.nextInt(30, 50)
        foods.clear()
        modal = ModalType.NONE
        save()
        syncUiState()
        showToast("Cuenta reiniciada")
    }

    // FRIENDS, CHAT & TRADE
    fun addFriend(rawCode: String) {
        val code = rawCode.trim().uppercase(Locale.getDefault())
        if (code.isEmpty()) return
        if (code == st.friendCode) {
            showToast("Ese es tu código")
            return
        }
        if (st.friends.any { it.code == code }) {
            showToast("Ya son amigos")
            return
        }
        val loc = db.accounts.find { it.friendCode == code }
        if (loc != null) {
            st.friends.add(
                FriendProfile(
                    code = loc.friendCode,
                    name = loc.name,
                    avatarSp = loc.avatarSp,
                    theme = loc.theme,
                    placedDecor = loc.placedDecor.toMutableList(),
                    pets = loc.axolotls.toMutableList(),
                    decors = loc.unlockedDecor.toMutableList(),
                    themes = loc.unlockedThemes.toMutableList(),
                    chat = mutableListOf(),
                )
            )
        } else if (code.startsWith("AXO-")) {
            st.friends.add(
                FriendProfile(
                    code = code,
                    name = "Amigo $code",
                    avatarSp = "miel",
                    theme = "tropical",
                    placedDecor = mutableListOf(PlacedDecor("coral", 100f, 222f)),
                    pets = mutableListOf(
                        AxolotlPet(900L, "miel", "Mielcito", level = 3, accessory = "bow", hunger = 90f, energy = 90f, funStat = 90f, friendship = 80f)
                    ),
                    decors = mutableListOf("coral", "d1"),
                    themes = mutableListOf("tropical"),
                    chat = mutableListOf(ChatMessage("them", "¡Hola! ¿Todo bien por tu pecera? 😊", null, "Ahora")),
                )
            )
        } else {
            showToast("Código inválido (usa AXO-XXXX)")
            return
        }
        save()
        syncUiState()
        showToast("¡Amigo agregado!")
    }

    fun visitFriendTank(friendCode: String) {
        if (!isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return
        }
        val fr = syncFriendWithLocalAccount(st.friends.find { it.code == friendCode } ?: return)
        if (mode == AppMode.MENU) mode = AppMode.TANK
        mode = AppMode.VISIT
        visitFriend = fr
        modal = ModalType.NONE
        syncUiState()
    }

    fun openFriendChat(friendCode: String) {
        if (!isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return
        }
        selectedFriendCode = friendCode
        modal = ModalType.CHAT
        syncUiState()
    }

    fun openFriendTrade(friendCode: String) {
        if (!isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return
        }
        selectedFriendCode = friendCode
        modal = ModalType.TRADE_FRIEND
        syncUiState()
    }

    fun sendChatMessage(friendCode: String, text: String, imageUri: String? = null) {
        if (!isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return
        }
        if (text.isBlank() && imageUri == null) return
        val fr = st.friends.find { it.code == friendCode } ?: return
        val time = nowTimeStr()
        fr.chat.add(ChatMessage("me", text.trim(), imageUri, time))
        soundEngine.playClick()

        val loc = db.accounts.find { it.friendCode == fr.code }
        if (loc != null && imageUri == null) {
            val back = loc.friends.find { it.code == st.friendCode }
            back?.chat?.add(ChatMessage("them", text.trim(), null, time))
            save()
            syncUiState()
            return
        }
        save()
        syncUiState()

        if (text.isNotBlank()) {
            val cleanText = text.trim()
            // Capture history prior to the message just appended
            val priorHistory = fr.chat.dropLast(1)
            _uiState.update {
                it.copy(
                    chatTypingFriendCode = friendCode,
                    chatStreamingText = "",
                    chatError = null,
                )
            }
            viewModelScope.launch {
                try {
                    val replyText = aiChatRepository.streamReply(
                        friend = fr,
                        historyMessages = priorHistory,
                        userMessage = cleanText,
                        onChunk = { accumulated ->
                            _uiState.update { it.copy(chatStreamingText = accumulated) }
                        },
                    )
                    fr.chat.add(ChatMessage("them", replyText, null, nowTimeStr()))
                    _uiState.update {
                        it.copy(
                            chatTypingFriendCode = null,
                            chatStreamingText = "",
                            chatError = null,
                        )
                    }
                    save()
                    syncUiState()
                } catch (e: TimeoutCancellationException) {
                    Log.e("GameViewModel", "Gemini chat timed out", e)
                    _uiState.update {
                        it.copy(
                            chatTypingFriendCode = null,
                            chatStreamingText = "",
                            chatError = "La respuesta tardó demasiado. Intenta enviar el mensaje otra vez.",
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("GameViewModel", "Gemini chat failed", e)
                    _uiState.update {
                        it.copy(
                            chatTypingFriendCode = null,
                            chatStreamingText = "",
                            chatError = e.localizedMessage ?: "No se pudo conectar con Gemini.",
                        )
                    }
                }
            }
        }
    }

    fun dismissChatError() {
        _uiState.update { it.copy(chatError = null) }
    }

    fun confirmFriendTrade(
        friendCode: String,
        myOffer: List<TradeSlotItem>,
        theirOffer: List<TradeSlotItem>,
    ): Boolean {
        if (!isOnline()) {
            showToast("📡 Sin internet no podés usar funciones online")
            return false
        }
        if (myOffer.isEmpty()) {
            showToast("Agrega al menos 1 objeto")
            return false
        }
        val fr = st.friends.find { it.code == friendCode } ?: return false
        val axIndices = myOffer.filter { it.kind == "axolotl" }.mapNotNull { it.petIndex }.sortedDescending()
        if (st.axolotls.size - axIndices.size < 1 && theirOffer.none { it.kind == "axolotl" }) {
            showToast("Debes quedarte al menos con 1 ajolote")
            return false
        }
        axIndices.forEach { idx ->
            if (idx in st.axolotls.indices) st.axolotls.removeAt(idx)
        }
        myOffer.filter { it.kind == "decor" }.forEach { x ->
            st.unlockedDecor.remove(x.id)
            st.placedDecor.removeAll { it.id == x.id }
        }
        myOffer.filter { it.kind == "theme" }.forEach { x ->
            st.unlockedThemes.remove(x.id)
            if (st.theme == x.id) st.theme = "pastel"
        }
        theirOffer.forEach { x ->
            when (x.kind) {
                "axolotl" -> addAxolotl(x.petData?.speciesId ?: x.id, "Intercambio con ${fr.name}")
                "decor" -> if (!st.unlockedDecor.contains(x.id)) st.unlockedDecor.add(x.id)
                "theme" -> if (!st.unlockedThemes.contains(x.id)) st.unlockedThemes.add(x.id)
            }
        }
        soundEngine.playHatch()
        save()
        modal = ModalType.NONE
        syncUiState()
        showToast("🎉 ¡Intercambio completado con ${fr.name}!")
        return true
    }

    // GLOBAL TRADE STOCK
    fun acceptStockOffer(index: Int) {
        if (index !in stockOffers.indices) return
        val o = stockOffers[index]
        if (o.wType == "axolotl") {
            val i = st.axolotls.indexOfFirst { it.speciesId == o.wId }
            if (i < 0) {
                showToast("Necesitas ${o.wLabel}")
                return
            }
            if (st.axolotls.size == 1 && o.gType != "axolotl") {
                showToast("No te quedes sin ajolotes")
                return
            }
            st.axolotls.removeAt(i)
        } else {
            val i = st.unlockedDecor.indexOf(o.wId)
            if (i < 0) {
                showToast("Necesitas ${o.wLabel}")
                return
            }
            st.unlockedDecor.removeAt(i)
            st.placedDecor.removeAll { it.id == o.wId }
        }
        when (o.gType) {
            "axolotl" -> addAxolotl(o.gId, "Stock de ${o.user}")
            "decor" -> if (!st.unlockedDecor.contains(o.gId)) st.unlockedDecor.add(o.gId)
            else -> {
                if (!st.unlockedThemes.contains(o.gId)) st.unlockedThemes.add(o.gId)
                st.theme = o.gId
            }
        }
        stockOffers.removeAt(index)
        soundEngine.playHatch()
        save()
        syncUiState()
        showToast("¡Intercambio de stock exitoso!")
    }

    fun publishToStock(giveKey: String, wantSpeciesId: String) {
        val parts = giveKey.split(":")
        if (parts.size != 2) return
        val kind = parts[0]
        val value = parts[1]
        val label = when (kind) {
            "ax" -> {
                if (st.axolotls.size <= 1) {
                    showToast("Deja al menos 1 ajolote")
                    return
                }
                val idx = value.toIntOrNull() ?: return
                if (idx !in st.axolotls.indices) return
                st.axolotls.removeAt(idx).nickname
            }
            "dc" -> {
                st.unlockedDecor.remove(value)
                st.placedDecor.removeAll { it.id == value }
                GameCatalog.getDecor(value).name
            }
            else -> {
                st.unlockedThemes.remove(value)
                if (st.theme == value) st.theme = "pastel"
                GameCatalog.getTheme(value).name
            }
        }
        st.myStock.add(MyStockItem(label, wantSpeciesId))
        save()
        syncUiState()
        showToast("📤 ¡Publicado en el Stock Mundial!")
    }

    // OPEN TRADE WORLD PLAZA (Pokémon Emerald style)
    private fun currentAvatar(): AvatarAppearance = AvatarAppearance(
        hairHex = st.avatarHairHex,
        outfitHex = st.avatarOutfitHex,
        skinHex = st.avatarSkinHex,
        hatKind = st.avatarHatKind,
    )

    fun setPlazaDpad(dx: Float, dy: Float) {
        tradeWorld.setDpadDirection(dx, dy)
    }

    fun onPlazaCanvasTap(wx: Float, wy: Float) {
        if (mode != AppMode.TRADE_WORLD) return
        // Direct tap on stall opens it if close, else walks straight toward it
        val tappedStall = tradeWorld.stalls.find {
            wx >= it.x - 6f && wx <= it.x + it.w + 6f && wy >= it.y - 8f && wy <= it.y + it.h + 12f
        }
        if (tappedStall != null) {
            if (hypot(tradeWorld.playerX - tappedStall.interactX, tradeWorld.playerY - tappedStall.interactY) < 58f) {
                interactWithPlazaStall(tappedStall)
            } else {
                tradeWorld.setWalkTarget(tappedStall.interactX, tappedStall.interactY)
            }
            return
        }
        val tappedNpc = tradeWorld.npcs.find { it.stallId == null && hypot(wx - it.x, wy - it.y) < 18f }
        if (tappedNpc != null) {
            if (hypot(tradeWorld.playerX - tappedNpc.x, tradeWorld.playerY - tappedNpc.y) < 42f) {
                tradeWorld.activeNpcId = tappedNpc.id
                modal = ModalType.PLAZA_NPC
                soundEngine.playClick()
                syncUiState()
            } else {
                tradeWorld.setWalkTarget(tappedNpc.x, tappedNpc.y + 14f)
            }
            return
        }
        tradeWorld.setWalkTarget(wx, wy)
    }

    fun warpPlazaZone(zone: String) {
        tradeWorld.warpTo(zone)
        soundEngine.playBubble()
        syncUiState()
    }

    fun interactPlazaContext() {
        val stTarget = tradeWorld.nearbyStall
        if (stTarget != null) {
            interactWithPlazaStall(stTarget)
            return
        }
        val npc = tradeWorld.nearbyNpc
        if (npc != null) {
            tradeWorld.activeNpcId = npc.id
            modal = ModalType.PLAZA_NPC
            soundEngine.playClick()
            syncUiState()
        }
    }

    private fun interactWithPlazaStall(stall: PlazaStall) {
        tradeWorld.clearWalkTarget()
        soundEngine.playClick()
        when (stall.kind) {
            PlazaStallKind.TANK_DOOR -> enterGame()
            PlazaStallKind.GLOBAL_STOCK -> openModal(ModalType.TRADE_STOCK)
            PlazaStallKind.AUCTION_STAGE -> {
                tradeWorld.auctionModalTab = "live"
                modal = ModalType.PLAZA_AUCTION
                syncUiState()
            }
            PlazaStallKind.WARDROBE -> {
                modal = ModalType.PLAZA_WARDROBE
                syncUiState()
            }
            PlazaStallKind.SHOP_EGGS,
            PlazaStallKind.SHOP_CARE,
            PlazaStallKind.SHOP_DECOR,
            PlazaStallKind.TRADE_BOOTH -> {
                tradeWorld.activeStallId = stall.id
                modal = ModalType.PLAZA_STALL
                syncUiState()
            }
        }
    }

    fun openPlazaAuction(tab: String = "live") {
        tradeWorld.auctionModalTab = tab
        modal = ModalType.PLAZA_AUCTION
        soundEngine.playClick()
        syncUiState()
    }

    fun setPlazaAuctionTab(tab: String) {
        tradeWorld.auctionModalTab = tab
        syncUiState()
    }

    fun buyPlazaOffer(offer: PlazaBuyOffer) {
        if (st.coins < offer.cost) {
            showToast("Faltan monedas (${offer.cost} 🪙)")
            return
        }
        when (offer.kind) {
            "egg" -> {
                if (st.eggBag.size >= 4) {
                    showToast("Bolsa de huevos llena (4/4)")
                    return
                }
                st.coins -= offer.cost
                st.eggBag.add(offer.refId)
            }
            "medicine" -> {
                st.coins -= offer.cost
                st.medicineBag += offer.qty
            }
            "food" -> {
                st.coins -= offer.cost
                st.foodBag[offer.refId] = (st.foodBag[offer.refId] ?: 0) + offer.qty
            }
            "acc" -> {
                if (st.unlockedAcc.contains(offer.refId)) {
                    showToast("¡Ya tienes ese accesorio!")
                    return
                }
                st.coins -= offer.cost
                st.unlockedAcc.add(offer.refId)
            }
            "decor" -> {
                if (st.unlockedDecor.contains(offer.refId)) {
                    showToast("¡Ya tienes esa decoración!")
                    return
                }
                st.coins -= offer.cost
                st.unlockedDecor.add(offer.refId)
            }
            "axolotl" -> {
                if (st.axolotls.size >= st.capacity) {
                    showToast("Acuario lleno (${st.axolotls.size}/${st.capacity})")
                    return
                }
                st.coins -= offer.cost
                addAxolotl(offer.refId, "Adoptado en la Plaza")
            }
        }
        soundEngine.playHatch()
        save()
        syncUiState()
        showToast("🛍️ ¡Compraste ${offer.title}!")
    }

    fun acceptPlazaTrade(offerId: String) {
        val offer = tradeWorld.tradeOffers.find { it.id == offerId } ?: return
        if (offer.completed) return
        val idx = st.axolotls.indexOfFirst { it.speciesId == offer.wantSpeciesId }
        if (idx < 0) {
            showToast("Necesitas un ajolote ${offer.wantName}")
            return
        }
        st.axolotls.removeAt(idx)
        addAxolotl(offer.giveSpeciesId, "Cambio en Plaza con ${offer.traderName}")
        if (offer.bonusCoins > 0) {
            st.coins += offer.bonusCoins
        }
        offer.completed = true
        soundEngine.playHatch()
        save()
        syncUiState()
        showToast("🤝 ¡Cambiaste por ${offer.giveName}! (+${offer.bonusCoins} 🪙)")
    }

    fun refreshPlazaTrades() {
        tradeWorld.refreshTradeOffers()
        soundEngine.playBubble()
        syncUiState()
        showToast("🔄 Nuevos intercambios en la Plaza")
    }

    fun bidOnPlazaAuction(increment: Int) {
        val lot = tradeWorld.activeAuction
        val nextBid = lot.currentBid + increment
        if (lot.isPlayerLot) {
            showToast("Es tu propio lote en subasta")
            return
        }
        if (st.coins < nextBid) {
            showToast("Faltan monedas ($nextBid 🪙)")
            return
        }
        val placed = tradeWorld.placePlayerBid(st.name, increment, st.coins.toInt())
        if (placed != null) {
            soundEngine.playClick()
            syncUiState()
            showToast("🔨 ¡Pujaste $placed 🪙 por ${lot.title}!")
        }
    }

    fun startPlayerAuction(petUid: Long, startPrice: Int) {
        if (tradeWorld.activeAuction.isPlayerLot && tradeWorld.activeAuction.active) {
            showToast("Ya tienes un lote activo en subasta")
            return
        }
        if (st.axolotls.size <= 1) {
            showToast("Conserva al menos 1 ajolote en tu acuario")
            return
        }
        val idx = st.axolotls.indexOfFirst { it.uid == petUid }
        if (idx < 0) return
        val pet = st.axolotls[idx]
        tradeWorld.startPlayerLot(pet, startPrice)
        tradeWorld.auctionModalTab = "live"
        soundEngine.playHatch()
        syncUiState()
        showToast("📣 ¡${pet.nickname} salió a subasta por $startPrice 🪙!")
    }

    private fun handleAuctionSettled(lot: AuctionLot, playerWon: Boolean) {
        if (lot.isPlayerLot) {
            val petIdx = st.axolotls.indexOfFirst { it.uid == lot.playerPetUid }
            if (petIdx >= 0 && st.axolotls.size > 1) {
                st.axolotls.removeAt(petIdx)
                st.coins += lot.currentBid
                soundEngine.playHatch()
                notify("🔨 ¡Vendiste ${lot.title} por ${lot.currentBid} 🪙!")
                showToast("💰 ¡Subasta vendida! +${lot.currentBid} 🪙")
                save()
            } else {
                showToast("Subasta cancelada: te queda 1 ajolote")
            }
            return
        }
        if (playerWon) {
            if (st.coins < lot.currentBid) {
                showToast("No alcanzaron las monedas para pagar la subasta")
                return
            }
            st.coins -= lot.currentBid
            when (lot.itemKind) {
                "axolotl" -> {
                    if (st.axolotls.size < st.capacity) {
                        addAxolotl(lot.refId, "Ganado en subasta (${lot.currentBid} 🪙)")
                    } else {
                        st.eggBag.add("egg_cosmic")
                        showToast("Acuario lleno: recibiste Huevo Cósmico")
                    }
                }
                "egg" -> {
                    if (st.eggBag.size < 4) st.eggBag.add(lot.refId)
                    else {
                        val et = GameCatalog.getEgg(lot.refId)
                        addAxolotl(et.pool.random(), "Huevo ganado en subasta")
                    }
                }
                "decor" -> {
                    if (!st.unlockedDecor.contains(lot.refId)) st.unlockedDecor.add(lot.refId)
                }
            }
            soundEngine.playHatch()
            notify("🏆 ¡Ganaste ${lot.title} en la subasta!")
            showToast("🎉 ¡Ganaste ${lot.title} por ${lot.currentBid} 🪙!")
            save()
        }
    }

    fun updatePlazaAvatar(hairHex: String, outfitHex: String, skinHex: String, hatKind: String, companionSpeciesId: String) {
        st.avatarHairHex = hairHex
        st.avatarOutfitHex = outfitHex
        st.avatarSkinHex = skinHex
        st.avatarHatKind = hatKind
        st.avatarSp = companionSpeciesId
        soundEngine.playBubble()
        save()
        syncUiState()
        showToast("✨ ¡Avatar actualizado!")
    }

    private fun syncFriendWithLocalAccount(fr: FriendProfile): FriendProfile {
        val loc = db.accounts.find { it.friendCode == fr.code }
        if (loc != null) {
            fr.name = loc.name
            fr.theme = loc.theme
            fr.placedDecor = loc.placedDecor.toMutableList()
            fr.pets = loc.axolotls.map { it.copy() }.toMutableList()
            fr.decors = loc.unlockedDecor.toMutableList()
            fr.themes = loc.unlockedThemes.toMutableList()
            fr.avatarSp = loc.avatarSp
        }
        return fr
    }

    private fun notify(msg: String) {
        st.notifications.add(0, msg)
        if (st.notifications.size > 15) st.notifications.removeAt(st.notifications.lastIndex)
        if (st.notifsEnabled) {
            unread++
            _uiState.update { it.copy(notifPopup = "🔔 $msg", unreadCount = unread) }
            notifJob?.cancel()
            notifJob = viewModelScope.launch {
                delay(3400L)
                _uiState.update { it.copy(notifPopup = null) }
            }
        }
        save()
    }

    private fun showToast(msg: String) {
        _uiState.update { it.copy(toast = msg) }
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(toast = null) }
        }
    }

    private fun isOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun nowTimeStr(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun save() {
        persistence.save(db)
    }

    private fun syncUiState() {
        st.friends.forEach { syncFriendWithLocalAccount(it) }
        val maxDirtAge = dirt.filter { it.kind == "poop" || it.kind == "residue" }.maxOfOrNull { it.age } ?: 0
        val toxicRem = if (maxDirtAge > 0 && mode == AppMode.TANK) max(0, 420 - maxDirtAge) else 0
        _uiState.update { prev ->
            prev.copy(
                mode = mode,
                tool = tool,
                modal = modal,
                activeIdx = db.activeIdx,
                accounts = db.accounts.map { it.copy() },
                accountName = st.name,
                avatarSp = st.avatarSp,
                friendCode = st.friendCode,
                coins = st.coins.toInt(),
                crystals = st.crystals,
                capacity = st.capacity,
                capUpgrades = st.capUpgrades,
                themeId = st.theme,
                unlockedThemes = st.unlockedThemes.toList(),
                unlockedDecor = st.unlockedDecor.toList(),
                placedDecor = st.placedDecor.toList(),
                unlockedAcc = st.unlockedAcc.toList(),
                discovered = st.discovered.toList(),
                eggBag = st.eggBag.toList(),
                foodBag = st.foodBag.toMap(),
                activeFood = st.activeFood,
                axolotls = st.axolotls.map { it.copy() },
                friends = st.friends.map { it.copy(chat = it.chat.toMutableList()) },
                notifsEnabled = st.notifsEnabled,
                notifications = st.notifications.toList(),
                unreadCount = unread,
                toxicSecondsRemaining = toxicRem,
                musicOn = soundEngine.musicEnabled,
                sfxOn = soundEngine.sfxEnabled,
                exploreRegionId = exploreRegion?.id,
                exploreTreasureCount = expItems.size,
                visitFriend = visitFriend,
                selectedPetUid = selectedPetUid,
                selectedFriendCode = selectedFriendCode,
                stockTimerSec = stockTimer,
                stockOffers = stockOffers.toList(),
                myStock = st.myStock.toList(),
                festivalClaimed = st.festivalClaimed,
                aiChatNotice = aiChatRepository.noticeBanner,
                isLiveAi = aiChatRepository.isLiveAi,
                filterLevel = st.filterLevel,
                medicineBag = st.medicineBag,
                dirtCount = dirt.size,
                tradeWorld = TradeWorldUiState(
                    nearbyStall = tradeWorld.nearbyStall,
                    nearbyNpc = tradeWorld.nearbyNpc,
                    activeStallId = tradeWorld.activeStallId,
                    activeNpcId = tradeWorld.activeNpcId,
                    activeAuction = tradeWorld.activeAuction.copy(bidLog = tradeWorld.activeAuction.bidLog.toMutableList()),
                    auctionHistory = tradeWorld.auctionHistory.toList(),
                    stallOffers = tradeWorld.activeStallId?.let { tradeWorld.getOffersForStall(it) } ?: emptyList(),
                    tradeOffers = tradeWorld.tradeOffers.map { it.copy() },
                    avatar = currentAvatar(),
                    auctionModalTab = tradeWorld.auctionModalTab,
                ),
            )
        }
    }

    override fun onCleared() {
        soundEngine.release()
        save()
        super.onCleared()
    }
}
