package com.example.game

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Simulates the open-world Trade & Auction Plaza inspired by classic Pokémon Emerald interiors:
 * - North hall faithfully echoes the user's reference art: aquarium back walls, golden clam trophies,
 *   central wooden stairs, 4 giant sitting axolotl plushies, pink ornate rug, and 4 live glass display tanks.
 * - West wing: colorful market stalls (Eggs, Care/Medicine/Food, Decor & Accessories).
 * - East wing: trade booths & global stock kiosk.
 * - South plaza: live auction podium with NPC auctioneer, crowd bidders, and real-time countdowns.
 */
class TradeWorldController {
    companion object {
        const val WORLD_W = 620f
        const val WORLD_H = 440f
        private const val PLAYER_SPEED = 2.05f
        private const val PLAYER_RADIUS = 10f
    }

    var playerX: Float = 310f
    var playerY: Float = 178f
    var playerDir: FacingDir = FacingDir.DOWN
    var playerWalkPhase: Float = 0f
    var playerMoving: Boolean = false

    private var moveTargetX: Float? = null
    private var moveTargetY: Float? = null
    private var dpadDx: Float = 0f
    private var dpadDy: Float = 0f

    var nearbyStall: PlazaStall? = null
        private set
    var nearbyNpc: PlazaNpc? = null
        private set

    var activeStallId: String? = null
    var activeNpcId: String? = null
    var auctionModalTab: String = "live"

    private var lotIdSeq = 100L
    var activeAuction: AuctionLot
        private set
    val auctionHistory = mutableListOf<String>()

    val tanks: List<PlazaTankDisplay> = listOf(
        // Top-left silver-framed aquarium (matching reference)
        PlazaTankDisplay(x = 178f, y = 148f, w = 104f, h = 50f, woodFrame = false, speciesIds = listOf("uvita", "nube", "carbon", "brisa")),
        // Top-right silver-framed aquarium
        PlazaTankDisplay(x = 338f, y = 148f, w = 104f, h = 50f, woodFrame = false, speciesIds = listOf("miel", "uvita", "limon", "lulu")),
        // Bottom-left wooden-framed aquarium
        PlazaTankDisplay(x = 178f, y = 212f, w = 104f, h = 50f, woodFrame = true, speciesIds = listOf("nube", "lulu", "esmeralda", "turquesa")),
        // Bottom-right wooden-framed aquarium
        PlazaTankDisplay(x = 338f, y = 212f, w = 104f, h = 50f, woodFrame = true, speciesIds = listOf("carbon", "uvita", "miel", "amatista")),
    )

    val stalls: List<PlazaStall> = listOf(
        // West Market Stalls (Compra)
        PlazaStall(
            id = "stall_eggs",
            name = "Puesto de Huevos",
            shortLabel = "Huevos",
            icon = "🥚",
            kind = PlazaStallKind.SHOP_EGGS,
            x = 24f, y = 112f, w = 78f, h = 44f,
            awningHex1 = "#FF7AB6", awningHex2 = "#FFF0F7",
            ownerName = "Sofía",
            desc = "Huevos raros y ajolotes de cría listos para tu acuario.",
            interactX = 63f, interactY = 170f,
        ),
        PlazaStall(
            id = "stall_care",
            name = "Botica & Comida",
            shortLabel = "Salud",
            icon = "💊",
            kind = PlazaStallKind.SHOP_CARE,
            x = 24f, y = 196f, w = 78f, h = 44f,
            awningHex1 = "#34D399", awningHex2 = "#ECFDF5",
            ownerName = "Dr. Burbuja",
            desc = "Medicina (120 🪙), comida gourmet y mejora de filtro.",
            interactX = 63f, interactY = 254f,
        ),
        PlazaStall(
            id = "stall_decor",
            name = "Moda & Decoración",
            shortLabel = "Deco",
            icon = "👑",
            kind = PlazaStallKind.SHOP_DECOR,
            x = 24f, y = 282f, w = 78f, h = 44f,
            awningHex1 = "#60A5FA", awningHex2 = "#EFF6FF",
            ownerName = "Valentina",
            desc = "Accesorios reales y decoraciones exclusivas para tu pecera.",
            interactX = 63f, interactY = 340f,
        ),
        // East Trade Wing (Intercambio)
        PlazaStall(
            id = "stall_trade_1",
            name = "Cambios Pastel",
            shortLabel = "Cambiar",
            icon = "🤝",
            kind = PlazaStallKind.TRADE_BOOTH,
            x = 516f, y = 112f, w = 78f, h = 44f,
            awningHex1 = "#C084FC", awningHex2 = "#FAF5FF",
            ownerName = "Mateo",
            desc = "Intercambia ajolotes comunes y poco comunes al instante.",
            interactX = 555f, interactY = 170f,
        ),
        PlazaStall(
            id = "stall_trade_2",
            name = "Rincón Exótico",
            shortLabel = "Raros",
            icon = "✨",
            kind = PlazaStallKind.TRADE_BOOTH,
            x = 516f, y = 196f, w = 78f, h = 44f,
            awningHex1 = "#FBBF24", awningHex2 = "#FFFBEB",
            ownerName = "Camila",
            desc = "Cambios especiales con monedas bonus por especies raras.",
            interactX = 555f, interactY = 254f,
        ),
        PlazaStall(
            id = "stall_global",
            name = "Bolsa Global",
            shortLabel = "Stock",
            icon = "🌍",
            kind = PlazaStallKind.GLOBAL_STOCK,
            x = 516f, y = 282f, w = 78f, h = 44f,
            awningHex1 = "#22D3EE", awningHex2 = "#ECFEFF",
            ownerName = "Red Mundial",
            desc = "Publica ofertas y revisa el stock global rotativo.",
            interactX = 555f, interactY = 340f,
        ),
        // Center-North interactive spots
        PlazaStall(
            id = "wardrobe_booth",
            name = "Espejo de Avatar",
            shortLabel = "Avatar",
            icon = "🎨",
            kind = PlazaStallKind.WARDROBE,
            x = 122f, y = 104f, w = 42f, h = 34f,
            awningHex1 = "#F472B6", awningHex2 = "#FCE7F3",
            ownerName = "Estilo",
            desc = "Personaliza tu avatar y elige qué ajolote llevas en la cabeza.",
            interactX = 143f, interactY = 150f,
        ),
        PlazaStall(
            id = "tank_door",
            name = "Volver al Acuario",
            shortLabel = "Acuario",
            icon = "🫧",
            kind = PlazaStallKind.TANK_DOOR,
            x = 274f, y = 24f, w = 72f, h = 48f,
            awningHex1 = "#9A5B32", awningHex2 = "#C8824E",
            ownerName = "Escalera",
            desc = "Regresa directo a cuidar tus ajolotes.",
            interactX = 310f, interactY = 88f,
            solid = false,
        ),
        // South Auction Stage
        PlazaStall(
            id = "auction_stage",
            name = "Subasta en Vivo",
            shortLabel = "Subasta",
            icon = "🔨",
            kind = PlazaStallKind.AUCTION_STAGE,
            x = 236f, y = 326f, w = 148f, h = 50f,
            awningHex1 = "#7C3AED", awningHex2 = "#FDE68A",
            ownerName = "Don Ajolote",
            desc = "¡Puja en vivo por ajolotes y tesoros raros o subasta los tuyos!",
            interactX = 310f, interactY = 310f,
        ),
    )

    private val obstacles: List<PlazaObstacle> = buildList {
        // North wall barrier (leave staircase entry reachable)
        add(PlazaObstacle(0f, 0f, 272f, 96f))
        add(PlazaObstacle(348f, 0f, WORLD_W - 348f, 96f))
        // Side and bottom stone walls
        add(PlazaObstacle(0f, 0f, 14f, WORLD_H))
        add(PlazaObstacle(WORLD_W - 14f, 0f, 14f, WORLD_H))
        add(PlazaObstacle(0f, WORLD_H - 18f, WORLD_W, 18f))
        // 4 live glass display tanks
        tanks.forEach { add(PlazaObstacle(it.x, it.y, it.w, it.h)) }
        // Solid booths & auction podium
        stalls.filter { it.solid }.forEach { add(PlazaObstacle(it.x, it.y, it.w, it.h)) }
    }

    val npcs: MutableList<PlazaNpc> = mutableListOf(
        // Boothkeepers
        PlazaNpc(
            id = "npc_sofia", name = "Sofía", role = "Huevos",
            x = 63f, y = 112f, homeX = 63f, homeY = 112f,
            hairHex = "#FF7EB6", outfitHex = "#FFE4F1", skinHex = "#FFE0C4",
            petSpeciesId = "lulu", stallId = "stall_eggs",
            greetings = listOf("¡Huevos fresquitos hoy!", "¿Buscas un Huevo Cósmico?"),
        ),
        PlazaNpc(
            id = "npc_doc", name = "Dr. Burbuja", role = "Botica",
            x = 63f, y = 196f, homeX = 63f, homeY = 196f,
            hairHex = "#38BDF8", outfitHex = "#E0F2FE", skinHex = "#F3C7A3",
            hatKind = "glasses", petSpeciesId = "menta", stallId = "stall_care",
            greetings = listOf("Medicina a 120 🪙 cada una.", "¡Mantén el agua limpia!"),
        ),
        PlazaNpc(
            id = "npc_val", name = "Valentina", role = "Moda",
            x = 63f, y = 282f, homeX = 63f, homeY = 282f,
            hairHex = "#A855F7", outfitHex = "#F3E8FF", skinHex = "#FFE0C4",
            hatKind = "crown", petSpeciesId = "perlita", stallId = "stall_decor",
            greetings = listOf("¡Coronas y lazos nuevos!", "Decorá tu pecera real."),
        ),
        PlazaNpc(
            id = "npc_mateo", name = "Mateo", role = "Cambios",
            x = 555f, y = 112f, homeX = 555f, homeY = 112f,
            hairHex = "#2563EB", outfitHex = "#DBEAFE", skinHex = "#E5B48C",
            petSpeciesId = "nube", stallId = "stall_trade_1",
            greetings = listOf("¿Cambiamos ajolotes?", "¡Tengo Nube y Miel!"),
        ),
        PlazaNpc(
            id = "npc_cami", name = "Camila", role = "Raros",
            x = 555f, y = 196f, homeX = 555f, homeY = 196f,
            hairHex = "#F59E0B", outfitHex = "#FEF3C7", skinHex = "#FFE0C4",
            hatKind = "bow", petSpeciesId = "uvita", stallId = "stall_trade_2",
            greetings = listOf("¡Pago bonus por raros!", "Traigo especies épicas."),
        ),
        // Auctioneer standing right on the podium
        PlazaNpc(
            id = "npc_auctioneer", name = "Don Ajolote", role = "Subastador",
            x = 310f, y = 342f, homeX = 310f, homeY = 342f,
            hairHex = "#475569", outfitHex = "#5B21B6", skinHex = "#F5CFA8",
            hatKind = "crown", petSpeciesId = "ex7", stallId = "auction_stage",
            isAuctioneer = true,
            greetings = listOf("¡A la una, a las dos...!", "¡Gran subasta abierta!", "¿Quién da más monedas?"),
            bubbleText = "¡Subasta abierta!", bubbleTimer = 4f,
        ),
        // Wandering trainers & bidders around the open plaza!
        PlazaNpc(
            id = "npc_luna", name = "Luna", role = "Entrenadora",
            x = 138f, y = 216f, homeX = 138f, homeY = 230f, wanderRadius = 38f,
            hairHex = "#63E6BE", outfitHex = "#FF99C8", skinHex = "#FFE0C4",
            hatKind = "bow", petSpeciesId = "lulu",
            greetings = listOf("¡Qué linda la pecera!", "Estoy buscando una Uvita."),
        ),
        PlazaNpc(
            id = "npc_tomas", name = "Tomás", role = "Coleccionista",
            x = 472f, y = 228f, homeX = 472f, homeY = 238f, wanderRadius = 36f,
            hairHex = "#1E293B", outfitHex = "#60A5FA", skinHex = "#D9A47B",
            hatKind = "frog", petSpeciesId = "limon",
            greetings = listOf("Los acuarios de arriba se ven geniales.", "Me encanta el intercambio abierto."),
        ),
        PlazaNpc(
            id = "npc_mili", name = "Mili", role = "Postora",
            x = 212f, y = 304f, homeX = 204f, homeY = 308f, wanderRadius = 26f,
            hairHex = "#FB7185", outfitHex = "#C4B5FD", skinHex = "#FFE0C4",
            petSpeciesId = "durazno",
            greetings = listOf("¡Voy a ganar la subasta!", "Ahí viene un ajolote raro."),
        ),
        PlazaNpc(
            id = "npc_nico", name = "Nico", role = "Postor",
            x = 408f, y = 304f, homeX = 414f, homeY = 308f, wanderRadius = 26f,
            hairHex = "#FACC15", outfitHex = "#34D399", skinHex = "#F2C6A0",
            hatKind = "glasses", petSpeciesId = "coral",
            greetings = listOf("¡Tengo monedas listas para pujar!", "¿Subastaste algo hoy?"),
        ),
        PlazaNpc(
            id = "npc_zoe", name = "Zoe", role = "Visitante",
            x = 310f, y = 278f, homeX = 310f, homeY = 274f, wanderRadius = 46f,
            hairHex = "#C084FC", outfitHex = "#F9A8D4", skinHex = "#FFE0C4",
            petSpeciesId = "nube",
            greetings = listOf("¡Probá cambiar tu avatar en el espejo!", "Amo llevar mi ajolote en la cabeza."),
        ),
    )

    val tradeOffers: MutableList<PlazaTradeOffer> = generateTradeOffers()

    init {
        activeAuction = generateNpcAuctionLot()
    }

    fun getOffersForStall(stallId: String): List<PlazaBuyOffer> = when (stallId) {
        "stall_eggs" -> listOf(
            PlazaBuyOffer("e1", "egg", "egg_pastel", "Huevo Pastel", "Especies clásicas adorables", "🥚", 800, 1),
            PlazaBuyOffer("e2", "egg", "egg_coral", "Huevo Marino", "Raros del arrecife e hielo", "💠", 1150, 1),
            PlazaBuyOffer("e3", "egg", "egg_cosmic", "Huevo Cósmico", "¡Épicos, Legendarios y Secreto!", "🌟", 1800, 1),
            PlazaBuyOffer("a1", "axolotl", "nube", "Nube (Adopción)", "Ajolote Azul Hielo listo", "🩵", 1100, 1),
            PlazaBuyOffer("a2", "axolotl", "miel", "Miel (Adopción)", "Ajolote Dorado Miel", "💛", 1050, 1),
            PlazaBuyOffer("a3", "axolotl", "uvita", "Uvita (Adopción)", "Ajolote Lavanda Raro", "💜", 1450, 1),
        )
        "stall_care" -> listOf(
            PlazaBuyOffer("m1", "medicine", "med", "Medicina x1", "Cura 1 ajolote tras limpiar", "💊", GameCatalog.MEDICINE_COST, 1),
            PlazaBuyOffer("m3", "medicine", "med", "Pack Medicina x3", "3 dosis para tu acuario", "💉", GameCatalog.MEDICINE_COST * 3, 3),
            PlazaBuyOffer("f1", "food", "atun", "Atún x2 (6u)", "Doble crecimiento", "🐟", 800, 6),
            PlazaBuyOffer("f2", "food", "fiambre", "Fiambre x3 (6u)", "Triple crecimiento", "🥩", 1200, 6),
            PlazaBuyOffer("f3", "food", "tiburon", "Tiburón bebé x5 (6u)", "Mega experiencia", "🦈", 2000, 6),
        )
        "stall_decor" -> listOf(
            PlazaBuyOffer("ac1", "acc", "bow", "Lazo Rosa", "Accesorio tierno", "🎀", 800, 1),
            PlazaBuyOffer("ac2", "acc", "crown", "Coronita Oro", "Estilo real", "👑", 1200, 1),
            PlazaBuyOffer("ac3", "acc", "a11", "Gorrito Rana", "Clásico divertido", "🐸", 1100, 1),
            PlazaBuyOffer("ac4", "acc", "a16", "Halo Ángel", "Brillo celestial", "😇", 1400, 1),
            PlazaBuyOffer("d1", "decor", "sakura_t", "Árbol Sakura", "Decoración rosa", "🌸", 950, 1),
            PlazaBuyOffer("d2", "decor", "castle", "Castillo Real", "Palacio del acuario", "🏰", 1500, 1),
            PlazaBuyOffer("d3", "decor", "d29", "Estatua Ajolote", "Pieza de colección", "🗿", 1600, 1),
        )
        else -> emptyList()
    }

    fun setDpadDirection(dx: Float, dy: Float) {
        dpadDx = dx
        dpadDy = dy
        if (dx != 0f || dy != 0f) {
            moveTargetX = null
            moveTargetY = null
        }
    }

    fun setWalkTarget(wx: Float, wy: Float) {
        moveTargetX = wx.coerceIn(24f, WORLD_W - 24f)
        moveTargetY = wy.coerceIn(78f, WORLD_H - 28f)
    }

    fun clearWalkTarget() {
        moveTargetX = null
        moveTargetY = null
        dpadDx = 0f
        dpadDy = 0f
    }

    fun warpTo(zone: String) {
        clearWalkTarget()
        when (zone) {
            "tanks" -> { playerX = 310f; playerY = 178f; playerDir = FacingDir.DOWN }
            "shops" -> { playerX = 128f; playerY = 224f; playerDir = FacingDir.LEFT }
            "trades" -> { playerX = 486f; playerY = 198f; playerDir = FacingDir.RIGHT }
            "auction" -> { playerX = 310f; playerY = 304f; playerDir = FacingDir.DOWN }
            "wardrobe" -> { playerX = 143f; playerY = 152f; playerDir = FacingDir.UP }
        }
        updateProximity()
    }

    fun stepFrame() {
        // Player movement from D-pad or tap-to-walk
        var mx = dpadDx
        var my = dpadDy
        if (mx == 0f && my == 0f && moveTargetX != null && moveTargetY != null) {
            val tx = moveTargetX!!
            val ty = moveTargetY!!
            val dx = tx - playerX
            val dy = ty - playerY
            val dist = hypot(dx, dy)
            if (dist < 4f) {
                moveTargetX = null
                moveTargetY = null
            } else {
                mx = dx / dist
                my = dy / dist
            }
        }

        if (mx != 0f || my != 0f) {
            val norm = hypot(mx, my).coerceAtLeast(1f)
            val vx = (mx / norm) * PLAYER_SPEED
            val vy = (my / norm) * PLAYER_SPEED
            tryMovePlayer(vx, 0f)
            tryMovePlayer(0f, vy)
            playerDir = if (abs(vx) > abs(vy)) {
                if (vx > 0f) FacingDir.RIGHT else FacingDir.LEFT
            } else {
                if (vy > 0f) FacingDir.DOWN else FacingDir.UP
            }
            playerWalkPhase += 0.22f
            playerMoving = true
        } else {
            playerMoving = false
        }

        // Wander NPCs gently
        npcs.forEach { npc ->
            if (npc.bubbleTimer > 0f) {
                npc.bubbleTimer -= 0.016f
                if (npc.bubbleTimer <= 0f) npc.bubbleText = null
            }
            if (npc.wanderRadius <= 0f) return@forEach
            if (npc.waitTimer > 0f) {
                npc.waitTimer -= 0.016f
                npc.vx = 0f
                npc.vy = 0f
                if (npc.waitTimer <= 0f) {
                    val ang = Random.nextFloat() * 6.283f
                    val dist = Random.nextFloat() * npc.wanderRadius
                    val tx = npc.homeX + kotlin.math.cos(ang) * dist
                    val ty = npc.homeY + kotlin.math.sin(ang) * dist
                    val dx = tx - npc.x
                    val dy = ty - npc.y
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    npc.vx = (dx / d) * 0.42f
                    npc.vy = (dy / d) * 0.42f
                }
            } else {
                val nx = npc.x + npc.vx
                val ny = npc.y + npc.vy
                if (!collides(nx, ny, 8f) && hypot(nx - npc.homeX, ny - npc.homeY) < npc.wanderRadius + 8f) {
                    npc.x = nx
                    npc.y = ny
                    npc.walkPhase += 0.14f
                    npc.dir = if (abs(npc.vx) > abs(npc.vy)) {
                        if (npc.vx > 0f) FacingDir.RIGHT else FacingDir.LEFT
                    } else {
                        if (npc.vy > 0f) FacingDir.DOWN else FacingDir.UP
                    }
                    if (Random.nextFloat() < 0.008f) {
                        npc.waitTimer = 1.6f + Random.nextFloat() * 2.8f
                    }
                } else {
                    npc.waitTimer = 1.5f
                }
            }
        }

        updateProximity()
    }

    /**
     * Advances live auction countdown & triggers realistic NPC bidding and ambient plaza bubbles.
     * Returns an optional notification message when an auction finishes.
     */
    fun stepSecond(onAuctionSettled: (AuctionLot, Boolean) -> Unit) {
        val lot = activeAuction
        if (lot.active) {
            lot.timeLeftSec = max(0, lot.timeLeftSec - 1)

            // Occasional NPC rival bid
            val bidChance = when {
                lot.isPlayerLot -> if (lot.timeLeftSec > 6) 0.28f else 0.18f
                lot.timeLeftSec in 5..40 -> 0.16f
                else -> 0.06f
            }
            if (Random.nextFloat() < bidChance && lot.currentBid < 2600) {
                val rivals = listOf("Mili", "Nico", "Luna", "Tomás", "Zoe", "Mateo", "Camila")
                val bidder = rivals.filter { it != lot.highestBidder }.random()
                val inc = lot.minIncrement * listOf(1, 1, 2).random()
                lot.currentBid += inc
                lot.highestBidder = bidder
                lot.isPlayerHighest = false
                lot.bidLog.add(0, AuctionBidEntry(bidder, lot.currentBid, isPlayer = false))
                if (lot.bidLog.size > 12) lot.bidLog.removeAt(lot.bidLog.lastIndex)
                if (lot.timeLeftSec < 8) lot.timeLeftSec = 10

                // Speech bubble on matching NPC & auctioneer
                npcs.find { it.name == bidder }?.let {
                    it.bubbleText = "¡${lot.currentBid} 🪙!"
                    it.bubbleTimer = 2.8f
                }
                npcs.find { it.isAuctioneer }?.let {
                    it.bubbleText = "¡$bidder da ${lot.currentBid}!"
                    it.bubbleTimer = 2.8f
                }
            }

            if (lot.timeLeftSec <= 0) {
                lot.active = false
                val summary = if (lot.isPlayerLot) {
                    "🔨 Vendiste ${lot.title} a ${lot.highestBidder} por ${lot.currentBid} 🪙"
                } else {
                    "🔨 ${lot.highestBidder} ganó ${lot.title} (${lot.currentBid} 🪙)"
                }
                auctionHistory.add(0, summary)
                if (auctionHistory.size > 8) auctionHistory.removeAt(auctionHistory.lastIndex)
                npcs.find { it.isAuctioneer }?.let {
                    it.bubbleText = "¡Vendido a ${lot.highestBidder}!"
                    it.bubbleTimer = 3.5f
                }
                onAuctionSettled(lot, lot.isPlayerHighest)
                activeAuction = generateNpcAuctionLot()
            }
        }

        // Ambient chat bubbles on wandering NPCs
        if (Random.nextFloat() < 0.22f) {
            val candidates = npcs.filter { it.bubbleText == null }
            if (candidates.isNotEmpty()) {
                val chosen = candidates.random()
                chosen.bubbleText = chosen.greetings.random()
                chosen.bubbleTimer = 3.2f
            }
        }
    }

    fun placePlayerBid(bidderName: String, increment: Int, playerCoins: Int): Int? {
        val lot = activeAuction
        if (!lot.active || lot.isPlayerLot) return null
        val targetBid = lot.currentBid + increment
        if (playerCoins < targetBid) return null
        lot.currentBid = targetBid
        lot.highestBidder = bidderName
        lot.isPlayerHighest = true
        lot.bidLog.add(0, AuctionBidEntry(bidderName, targetBid, isPlayer = true))
        if (lot.bidLog.size > 12) lot.bidLog.removeAt(lot.bidLog.lastIndex)
        if (lot.timeLeftSec < 10) lot.timeLeftSec = 12
        npcs.find { it.isAuctioneer }?.let {
            it.bubbleText = "¡$bidderName da $targetBid 🪙!"
            it.bubbleTimer = 3.0f
        }
        return targetBid
    }

    fun startPlayerLot(pet: AxolotlPet, startPrice: Int): AuctionLot {
        val sp = GameCatalog.getSp(pet.speciesId)
        val lot = AuctionLot(
            id = ++lotIdSeq,
            itemKind = "axolotl",
            refId = pet.speciesId,
            title = "${pet.nickname} (${sp.name})",
            rarity = sp.rarity,
            sellerName = "Tú",
            currentBid = startPrice.coerceIn(150, 2000),
            minIncrement = 50,
            highestBidder = "Precio inicial",
            isPlayerHighest = false,
            timeLeftSec = 35,
            totalTimeSec = 35,
            isPlayerLot = true,
            playerPetUid = pet.uid,
            active = true,
            bidLog = mutableListOf(AuctionBidEntry("Salida", startPrice.coerceIn(150, 2000), isPlayer = true)),
        )
        activeAuction = lot
        npcs.find { it.isAuctioneer }?.let {
            it.bubbleText = "¡Nuevo lote: ${pet.nickname}!"
            it.bubbleTimer = 3.5f
        }
        return lot
    }

    fun refreshTradeOffers() {
        tradeOffers.clear()
        tradeOffers.addAll(generateTradeOffers())
    }

    fun toSnapshot(tick: Int, playerName: String, petSpId: String, avatar: AvatarAppearance): TradeWorldSnapshot {
        return TradeWorldSnapshot(
            tick = tick,
            playerX = playerX,
            playerY = playerY,
            playerDir = playerDir,
            playerWalkPhase = playerWalkPhase,
            playerMoving = playerMoving,
            playerName = playerName,
            playerPetSpeciesId = petSpId,
            avatar = avatar,
            npcs = npcs.map { it.copy() },
            stalls = stalls,
            tanks = tanks,
            nearbyStallId = nearbyStall?.id,
            nearbyNpcId = nearbyNpc?.id,
            activeAuctionBid = activeAuction.currentBid,
            activeAuctionSec = activeAuction.timeLeftSec,
            activeAuctionTitle = activeAuction.title,
            activeAuctionBidder = activeAuction.highestBidder,
        )
    }

    private fun tryMovePlayer(dx: Float, dy: Float) {
        val nx = (playerX + dx).coerceIn(22f, WORLD_W - 22f)
        val ny = (playerY + dy).coerceIn(78f, WORLD_H - 26f)
        if (!collides(nx, ny, PLAYER_RADIUS)) {
            playerX = nx
            playerY = ny
        }
    }

    private fun collides(x: Float, y: Float, r: Float): Boolean {
        return obstacles.any { ob ->
            x + r > ob.x && x - r < ob.x + ob.w && y + r > ob.y && y - r < ob.y + ob.h
        }
    }

    private fun updateProximity() {
        var bestStall: PlazaStall? = null
        var bestStallDist = 42f
        stalls.forEach { st ->
            val d = hypot(playerX - st.interactX, playerY - st.interactY)
            // Also allow standing right along the front edge of wide stalls (like auction stage)
            val cx = playerX.coerceIn(st.x, st.x + st.w)
            val cy = playerY.coerceIn(st.y - 6f, st.y + st.h + 18f)
            val edgeDist = hypot(playerX - cx, playerY - cy)
            val effDist = min(d, edgeDist)
            if (effDist < bestStallDist) {
                bestStallDist = effDist
                bestStall = st
            }
        }
        nearbyStall = bestStall

        var bestNpc: PlazaNpc? = null
        var bestNpcDist = 30f
        npcs.filter { it.stallId == null }.forEach { npc ->
            val d = hypot(playerX - npc.x, playerY - npc.y)
            if (d < bestNpcDist) {
                bestNpcDist = d
                bestNpc = npc
            }
        }
        nearbyNpc = bestNpc
    }

    private fun generateNpcAuctionLot(): AuctionLot {
        val pool = listOf(
            Triple("axolotl", "uvita", 450),
            Triple("axolotl", "limon", 500),
            Triple("axolotl", "cereza", 520),
            Triple("axolotl", "brisa", 480),
            Triple("axolotl", "amatista", 780),
            Triple("axolotl", "esmeralda", 820),
            Triple("axolotl", "rainbow", 900),
            Triple("egg", "egg_cosmic", 950),
            Triple("egg", "egg_coral", 600),
            Triple("decor", "d29", 720),
        )
        val (kind, refId, basePrice) = pool.random()
        val seller = listOf("Sofía", "Mateo", "Camila", "Valentina", "Luna", "Tomás").random()
        val title: String
        val rarity: String
        when (kind) {
            "axolotl" -> {
                val sp = GameCatalog.getSp(refId)
                title = "${sp.name} (${sp.variant})"
                rarity = sp.rarity
            }
            "egg" -> {
                val e = GameCatalog.getEgg(refId)
                title = e.name
                rarity = if (refId == "egg_cosmic") "Épico" else "Raro"
            }
            else -> {
                val d = GameCatalog.getDecor(refId)
                title = d.name
                rarity = "Colección"
            }
        }
        return AuctionLot(
            id = ++lotIdSeq,
            itemKind = kind,
            refId = refId,
            title = title,
            rarity = rarity,
            sellerName = seller,
            currentBid = basePrice,
            minIncrement = 50,
            highestBidder = "Salida",
            isPlayerHighest = false,
            timeLeftSec = 45,
            totalTimeSec = 45,
            isPlayerLot = false,
            active = true,
            bidLog = mutableListOf(AuctionBidEntry("Salida ($seller)", basePrice)),
        )
    }

    private fun generateTradeOffers(): MutableList<PlazaTradeOffer> {
        val gives = listOf("nube", "miel", "menta", "turquesa", "uvita", "limon", "cereza", "esmeralda")
        val wants = listOf("lulu", "perlita", "coral", "durazno", "nube", "miel", "carbon")
        return mutableListOf(
            PlazaTradeOffer("t1", "Mateo", gives[0], GameCatalog.getSp(gives[0]).name, wants[0], GameCatalog.getSp(wants[0]).name, bonusCoins = 80),
            PlazaTradeOffer("t2", "Mateo", gives[1], GameCatalog.getSp(gives[1]).name, wants[1], GameCatalog.getSp(wants[1]).name, bonusCoins = 60),
            PlazaTradeOffer("t3", "Mateo", gives[2], GameCatalog.getSp(gives[2]).name, wants[2], GameCatalog.getSp(wants[2]).name, bonusCoins = 100),
            PlazaTradeOffer("t4", "Camila", gives[4], GameCatalog.getSp(gives[4]).name, wants[4], GameCatalog.getSp(wants[4]).name, bonusCoins = 150),
            PlazaTradeOffer("t5", "Camila", gives[5], GameCatalog.getSp(gives[5]).name, wants[5], GameCatalog.getSp(wants[5]).name, bonusCoins = 180),
            PlazaTradeOffer("t6", "Camila", gives[7], GameCatalog.getSp(gives[7]).name, wants[6], GameCatalog.getSp(wants[6]).name, bonusCoins = 220),
        )
    }
}
