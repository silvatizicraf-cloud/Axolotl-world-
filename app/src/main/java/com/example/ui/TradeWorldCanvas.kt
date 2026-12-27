package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.game.AvatarAppearance
import com.example.game.FacingDir
import com.example.game.GameCatalog
import com.example.game.PlazaNpc
import com.example.game.PlazaStall
import com.example.game.PlazaStallKind
import com.example.game.PlazaTankDisplay
import com.example.game.TradeWorldSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun safeHex(hex: String, fallback: Color = Color(0xFFFF9AC6)): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

/**
 * Top-down Pokémon Emerald pixel-art style open Trade & Auction Plaza canvas.
 * Faithfully includes the north aquarium back walls, golden clam trophies, central wooden stairs,
 * 4 giant sitting axolotl plushies, ornate pink rug, 4 live glass display aquariums, striped market
 * stalls, trade booths, wardrobe mirror, live auction podium, wandering NPCs, and the player avatar
 * carrying their companion axolotl on top of their head.
 */
@Composable
fun TradeWorldCanvas(
    snapshot: TradeWorldSnapshot,
    modifier: Modifier = Modifier,
    onTapWorld: (wx: Float, wy: Float) -> Unit,
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.WHITE
            textSize = 7.5f
        }
    }
    val bubblePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = android.graphics.Color.rgb(58, 28, 72)
            textSize = 6.8f
        }
    }
    val emojiPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 11f
        }
    }

    var camX by remember { mutableFloatStateOf(0f) }
    var camY by remember { mutableFloatStateOf(0f) }
    var curScale by remember { mutableFloatStateOf(1f) }
    var curOffsetX by remember { mutableFloatStateOf(0f) }
    var curOffsetY by remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = "Plaza abierta de intercambio y subastas estilo Pokémon Esmeralda" }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val wx = (offset.x - curOffsetX) / curScale + camX
                    val wy = (offset.y - curOffsetY) / curScale + camY
                    onTapWorld(wx, wy)
                }
            },
    ) {
        val w = snapshot.worldW
        val h = snapshot.worldH
        val t = snapshot.tick / 60f

        // Background outer stone frame fill
        drawRect(Color(0xFF474657))

        // Uniform square-pixel zoom so the pixel art stays crisp and spacious like Pokémon Emerald
        val targetViewW = if (size.width > size.height) 420f else 300f
        val targetViewH = if (size.width > size.height) 245f else 340f
        val scale = maxOf(size.width / w, minOf(size.width / targetViewW, size.height / targetViewH))
            .coerceIn(0.6f, 4.5f)
        val viewW = size.width / scale
        val viewH = size.height / scale

        // Smooth camera following player avatar with map clamping
        val targetCamX = (snapshot.playerX - viewW / 2f).coerceIn(0f, (w - viewW).coerceAtLeast(0f))
        val targetCamY = (snapshot.playerY - viewH / 2f).coerceIn(0f, (h - viewH).coerceAtLeast(0f))
        camX = targetCamX
        camY = targetCamY
        curScale = scale
        curOffsetX = if (viewW > w) (size.width - w * scale) / 2f else 0f
        curOffsetY = if (viewH > h) (size.height - h * scale) / 2f else 0f

        withTransform({
            translate(left = curOffsetX, top = curOffsetY)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            translate(left = -camX, top = -camY)
        }) {
            // 1. Cream tiled floor with pastel confetti speckles (matching screenshot!)
            drawPlazaFloor(w, h)

            // 2. North back wall: twin aquarium windows, golden clam trophies, peeking trainer, wooden stairs
            drawNorthHallWall(w, t)

            // 3. Pink ornate anchor/compass rug in front of stairs
            drawOrnatePinkRug(cx = 310f, cy = 126f)

            // 4. Soft stone aisle tiles guiding to West Shops, East Trades, South Auction
            drawZonePathways()

            // 5. Four giant adorable sitting axolotl plushies (Pink, Yellow, Sky Blue, Purple)
            drawGiantPlushie(cx = 204f, cy = 110f, body = Color(0xFFFFB5CE), dark = Color(0xFFD96493), gill = Color(0xFFFF7AA8))
            drawGiantPlushie(cx = 248f, cy = 110f, body = Color(0xFFFFD86B), dark = Color(0xFFCB8626), gill = Color(0xFFFFA93A))
            drawGiantPlushie(cx = 372f, cy = 110f, body = Color(0xFF9BE1FF), dark = Color(0xFF4B8FB8), gill = Color(0xFF5DC4F5))
            drawGiantPlushie(cx = 416f, cy = 110f, body = Color(0xFFC596E8), dark = Color(0xFF7B4A9E), gill = Color(0xFFA26BCE))

            // 6. Four large live glass display aquariums with animated mini axolotls!
            snapshot.tanks.forEach { tank ->
                drawDisplayAquarium(tank, t)
            }

            // 7. Zone floor signage banners
            drawZoneSign(63f, 94f, "TIENDAS", Color(0xFFEC4899), labelPaint)
            drawZoneSign(555f, 94f, "INTERCAMBIO", Color(0xFF8B5CF6), labelPaint)
            drawZoneSign(310f, 404f, "SUBASTAS EN VIVO", Color(0xFFD97706), labelPaint)

            // 8. Boothkeepers behind stalls (drawn before stalls so counters overlap lower torso cleanly!)
            snapshot.npcs.filter { it.stallId != null && !it.isAuctioneer }.forEach { npc ->
                drawChibiCharacter(
                    x = npc.x,
                    y = npc.y + 4f,
                    dir = FacingDir.DOWN,
                    walkPhase = 0f,
                    hair = safeHex(npc.hairHex),
                    outfit = safeHex(npc.outfitHex),
                    skin = safeHex(npc.skinHex),
                    hatKind = npc.hatKind,
                    petSpeciesId = npc.petSpeciesId,
                    t = t,
                    isPlayer = false,
                )
            }

            // 9. Stalls, Wardrobe mirror, Stair door marker & Auction stage
            snapshot.stalls.forEach { stall ->
                val isNearby = snapshot.nearbyStallId == stall.id
                drawPlazaStall(stall, t, isNearby, labelPaint, emojiPaint)
            }

            // 10. Auctioneer standing on top of the podium
            snapshot.npcs.find { it.isAuctioneer }?.let { auc ->
                drawChibiCharacter(
                    x = auc.x,
                    y = auc.y,
                    dir = FacingDir.DOWN,
                    walkPhase = sin(t * 2f) * 0.5f,
                    hair = safeHex(auc.hairHex),
                    outfit = safeHex(auc.outfitHex),
                    skin = safeHex(auc.skinHex),
                    hatKind = auc.hatKind,
                    petSpeciesId = auc.petSpeciesId,
                    t = t,
                    isPlayer = false,
                )
                // Auction live ticker mini-board right above auctioneer
                drawAuctionMiniTicker(
                    cx = 310f,
                    topY = 308f,
                    bid = snapshot.activeAuctionBid,
                    sec = snapshot.activeAuctionSec,
                    paint = labelPaint,
                )
            }

            // 11. Depth-sorted wandering NPCs + Player Avatar (with companion axolotl on head!)
            data class ActorDraw(val y: Float, val draw: () -> Unit)
            val actors = mutableListOf<ActorDraw>()
            snapshot.npcs.filter { it.stallId == null }.forEach { npc ->
                actors.add(
                    ActorDraw(npc.y) {
                        val isNear = snapshot.nearbyNpcId == npc.id
                        drawChibiCharacter(
                            x = npc.x,
                            y = npc.y,
                            dir = npc.dir,
                            walkPhase = npc.walkPhase,
                            hair = safeHex(npc.hairHex),
                            outfit = safeHex(npc.outfitHex),
                            skin = safeHex(npc.skinHex),
                            hatKind = npc.hatKind,
                            petSpeciesId = npc.petSpeciesId,
                            t = t,
                            isPlayer = false,
                        )
                        drawNameTag(npc.x, npc.y + 13f, npc.name, Color(0xCC241846), labelPaint)
                        if (isNear) {
                            drawInteractPing(npc.x, npc.y - 34f, t, emojiPaint)
                        }
                    }
                )
            }

            actors.add(
                ActorDraw(snapshot.playerY) {
                    drawChibiCharacter(
                        x = snapshot.playerX,
                        y = snapshot.playerY,
                        dir = snapshot.playerDir,
                        walkPhase = if (snapshot.playerMoving) snapshot.playerWalkPhase else 0f,
                        hair = safeHex(snapshot.avatar.hairHex, Color(0xFF5CE1E6)),
                        outfit = safeHex(snapshot.avatar.outfitHex, Color(0xFFFF8FC0)),
                        skin = safeHex(snapshot.avatar.skinHex, Color(0xFFFFE0C4)),
                        hatKind = snapshot.avatar.hatKind,
                        petSpeciesId = snapshot.playerPetSpeciesId,
                        t = t,
                        isPlayer = true,
                    )
                    drawNameTag(snapshot.playerX, snapshot.playerY + 13f, snapshot.playerName, Color(0xE6EC4899), labelPaint)
                }
            )
            actors.sortBy { it.y }
            actors.forEach { it.draw() }

            // 12. Speech bubbles above characters
            snapshot.npcs.forEach { npc ->
                val txt = npc.bubbleText
                if (!txt.isNullOrBlank()) {
                    drawSpeechBubble(
                        cx = npc.x,
                        bottomY = if (npc.isAuctioneer) npc.y - 36f else npc.y - 29f,
                        text = txt,
                        paint = bubblePaint,
                    )
                }
            }

            // 13. Crisp thick outer stone border like the screenshot
            drawOuterStoneFrame(w, h)
        }
    }
}

private fun DrawScope.drawPlazaFloor(w: Float, h: Float) {
    // Warm cream floor base matching reference screenshot
    drawRect(color = Color(0xFFFFF1D6), size = Size(w, h))
    val tile = 20f
    var row = 0
    var y = 0f
    while (y < h) {
        var col = 0
        var x = 0f
        while (x < w) {
            if ((row + col) % 2 == 0) {
                drawRect(color = Color(0xFFFCE8C5), topLeft = Offset(x, y), size = Size(tile, tile))
            }
            // Subtle pixel tile seam
            drawRect(
                color = Color(0x18B8925A),
                topLeft = Offset(x, y),
                size = Size(tile, tile),
                style = Stroke(0.5f),
            )
            // Adorable pastel confetti tile speckles like the reference image!
            val seed = (row * 17 + col * 31) % 13
            if (seed == 1) drawRect(Color(0x80F9A8D4), Offset(x + 5f, y + 6f), Size(3f, 2f))
            if (seed == 4) drawRect(Color(0x807DD3FC), Offset(x + 12f, y + 11f), Size(3f, 2f))
            if (seed == 7) drawRect(Color(0x8086EFAC), Offset(x + 7f, y + 14f), Size(2.5f, 2.5f))
            if (seed == 10) drawRect(Color(0x80FDE68A), Offset(x + 14f, y + 5f), Size(3f, 2f))
            x += tile
            col++
        }
        y += tile
        row++
    }
}

private fun DrawScope.drawZonePathways() {
    // Soft stone runner connecting west stalls, center tanks, east trades, and south auction
    drawRoundRect(
        color = Color(0x55E5C69A),
        topLeft = Offset(108f, 166f),
        size = Size(404f, 24f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(
        color = Color(0x55E5C69A),
        topLeft = Offset(292f, 148f),
        size = Size(36f, 178f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    // Velvet rope corner posts around auction zone
    val postColor = Color(0xFF92400E)
    val ropeColor = Color(0xFFDC2626)
    drawLine(ropeColor, Offset(196f, 356f), Offset(234f, 356f), strokeWidth = 2.5f)
    drawLine(ropeColor, Offset(386f, 356f), Offset(424f, 356f), strokeWidth = 2.5f)
    listOf(196f, 234f, 386f, 424f).forEach { px ->
        drawRect(postColor, Offset(px - 2f, 348f), Size(4f, 12f))
        drawCircle(Color(0xFFFDE047), radius = 2.6f, center = Offset(px, 348f))
    }
}

private fun DrawScope.drawNorthHallWall(w: Float, t: Float) {
    // Blue underwater panoramic aquarium back wall
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF0E7490))),
        topLeft = Offset(14f, 14f),
        size = Size(w - 28f, 82f),
    )
    // Wall pillars framing the central staircase
    val pillarColor = Color(0xFFCBB2A0)
    val pillarShade = Color(0xFF9C8474)
    listOf(254f, 348f).forEach { px ->
        drawRect(pillarColor, Offset(px, 14f), Size(18f, 82f))
        drawRect(pillarShade, Offset(px + 13f, 14f), Size(5f, 82f))
        drawRect(Color(0xFF6B5344), Offset(px, 14f), Size(18f, 82f), style = Stroke(1.2f))
    }

    // Little decorative bubbles/kelp across the back wall
    for (i in 0..14) {
        val kx = 28f + i * 38f
        if (kx in 252f..370f) continue
        val sway = sin(t * 2.2f + i).toFloat() * 3f
        drawLine(Color(0xFF15803D), Offset(kx, 96f), Offset(kx + sway, 68f), strokeWidth = 3f)
        drawLine(Color(0xFF4ADE80), Offset(kx + 4f, 96f), Offset(kx + 4f - sway, 72f), strokeWidth = 2f)
        // Floating light dot
        val by = 82f - ((t * 10f + i * 13f) % 58f)
        drawCircle(Color(0x66BFDBFE), radius = 1.8f, center = Offset(kx + 8f, by))
    }

    // Left framed mini aquarium window with orange & green swimming fish (from screenshot!)
    drawRoundRect(Color(0xFF785A43), Offset(180f, 34f), Size(64f, 36f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF1E3A8A), Offset(184f, 38f), Size(56f, 28f))
    drawRect(Color(0xFF38BDF8), Offset(184f, 38f), Size(56f, 10f), alpha = 0.25f)
    // Orange fish
    val fx1 = 196f + sin(t * 1.4f).toFloat() * 9f
    drawOval(Color(0xFFFB923C), Offset(fx1 - 5f, 46f), Size(10f, 6f))
    drawCircle(Color(0xFF0F172A), radius = 0.9f, center = Offset(fx1 + 2.5f, 48.5f))
    // Green fish
    val fx2 = 222f - sin(t * 1.1f + 1.5f).toFloat() * 9f
    drawOval(Color(0xFF4ADE80), Offset(fx2 - 5f, 54f), Size(10f, 6f))
    drawCircle(Color(0xFF0F172A), radius = 0.9f, center = Offset(fx2 - 2.5f, 56.5f))

    // Right framed portrait window with peeking blue-haired trainer (from screenshot!)
    drawRoundRect(Color(0xFF785A43), Offset(376f, 34f), Size(64f, 36f), CornerRadius(3f, 3f))
    drawRect(Color(0xFF0E7490), Offset(380f, 38f), Size(56f, 28f))
    // Peeking hair & face silhouette
    drawOval(Color(0xFF1D4ED8), Offset(396f, 44f), Size(24f, 22f))
    drawOval(Color(0xFF3B82F6), Offset(400f, 47f), Size(16f, 14f))
    drawRect(Color(0xFFFFE4C4), Offset(403f, 56f), Size(10f, 9f))
    drawCircle(Color(0xFF0F172A), radius = 1.2f, center = Offset(405.5f, 60f))
    drawCircle(Color(0xFF0F172A), radius = 1.2f, center = Offset(410.5f, 60f))

    // Golden clam-shell trophies flanking the windows
    listOf(158f, 462f).forEach { tx ->
        drawCircle(Color(0xFFFDE047), radius = 8f, center = Offset(tx, 52f))
        drawCircle(Color(0xFFB45309), radius = 8f, center = Offset(tx, 52f), style = Stroke(1.3f))
        drawRect(Color(0xFFF59E0B), Offset(tx - 6f, 57f), Size(12f, 4f))
        drawRect(Color(0xFF92400E), Offset(tx - 4f, 61f), Size(8f, 3f))
    }

    // Wooden bottom trim ledge along north wall
    drawRect(Color(0xFF9A5B32), Offset(14f, 90f), Size(244f, 6f))
    drawRect(Color(0xFF9A5B32), Offset(362f, 90f), Size(w - 376f, 6f))

    // Central warm wooden staircase leading back to the aquarium!
    drawRect(Color(0xFF6B3A1D), Offset(272f, 14f), Size(76f, 82f))
    for (i in 0 until 8) {
        val sy = 16f + i * 9.5f
        val tone = if (i % 2 == 0) Color(0xFFB87143) else Color(0xFF9A5B32)
        drawRect(tone, Offset(276f, sy), Size(68f, 8f))
        drawRect(Color(0xFF532B14), Offset(276f, sy + 7f), Size(68f, 1.5f))
    }
    // Red runner border accent at bottom of stairs
    drawRect(Color(0xFF991B1B), Offset(276f, 92f), Size(68f, 5f))
}

private fun DrawScope.drawOrnatePinkRug(cx: Float, cy: Float) {
    val rw = 74f
    val rh = 44f
    val left = cx - rw / 2f
    val top = cy - rh / 2f
    // Outer shadow + cream border
    drawRoundRect(Color(0x33703B56), Offset(left + 1.5f, top + 2f), Size(rw, rh), CornerRadius(7f, 7f))
    drawRoundRect(Color(0xFF8E5B74), Offset(left, top), Size(rw, rh), CornerRadius(7f, 7f))
    drawRoundRect(Color(0xFFE7A9C3), Offset(left + 3f, top + 3f), Size(rw - 6f, rh - 6f), CornerRadius(5f, 5f))
    drawRoundRect(
        color = Color(0xFFFFE5F0),
        topLeft = Offset(left + 6f, top + 6f),
        size = Size(rw - 12f, rh - 12f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(1.3f),
    )
    // Center compass / star emblem matching reference rug
    drawCircle(Color(0xFFFFE5F0), radius = 6f, center = Offset(cx, cy), style = Stroke(1.4f))
    drawLine(Color(0xFFFFE5F0), Offset(cx - 10f, cy), Offset(cx + 10f, cy), strokeWidth = 1.4f)
    drawLine(Color(0xFFFFE5F0), Offset(cx, cy - 9f), Offset(cx, cy + 9f), strokeWidth = 1.4f)
    drawCircle(Color(0xFFF9C6DC), radius = 2.5f, center = Offset(cx, cy))
}

private fun DrawScope.drawGiantPlushie(cx: Float, cy: Float, body: Color, dark: Color, gill: Color) {
    // Ground shadow
    drawOval(Color(0x303B1D36), Offset(cx - 19f, cy + 12f), Size(38f, 10f))
    // 3 fluffy gills on each side
    for (i in -1..1) {
        drawLine(dark, Offset(cx - 10f, cy - 16f + i * 4f), Offset(cx - 21f, cy - 19f + i * 6f), strokeWidth = 5.5f)
        drawLine(gill, Offset(cx - 10f, cy - 16f + i * 4f), Offset(cx - 20f, cy - 19f + i * 6f), strokeWidth = 3.2f)
        drawLine(dark, Offset(cx + 10f, cy - 16f + i * 4f), Offset(cx + 21f, cy - 19f + i * 6f), strokeWidth = 5.5f)
        drawLine(gill, Offset(cx + 10f, cy - 16f + i * 4f), Offset(cx + 20f, cy - 19f + i * 6f), strokeWidth = 3.2f)
    }
    // Chubby sitting body
    drawOval(dark, Offset(cx - 18f, cy - 8f), Size(36f, 27f))
    drawOval(body, Offset(cx - 16f, cy - 6f), Size(32f, 23f))
    // Little stubby paws & feet
    drawOval(dark, Offset(cx - 11f, cy + 9f), Size(9f, 10f))
    drawOval(body, Offset(cx - 9.5f, cy + 10.5f), Size(6f, 7f))
    drawOval(dark, Offset(cx + 2f, cy + 9f), Size(9f, 10f))
    drawOval(body, Offset(cx + 3.5f, cy + 10.5f), Size(6f, 7f))
    // Round head
    drawOval(dark, Offset(cx - 14f, cy - 26f), Size(28f, 22f))
    drawOval(body, Offset(cx - 12f, cy - 24f), Size(24f, 18f))
    // Cute eyes + smile
    drawCircle(Color(0xFF2B1328), radius = 1.9f, center = Offset(cx - 5f, cy - 16f))
    drawCircle(Color(0xFF2B1328), radius = 1.9f, center = Offset(cx + 5f, cy - 16f))
    drawCircle(Color.White, radius = 0.7f, center = Offset(cx - 5.5f, cy - 16.6f))
    drawCircle(Color.White, radius = 0.7f, center = Offset(cx + 4.5f, cy - 16.6f))
    drawLine(Color(0xFF4A1E3E), Offset(cx - 3.5f, cy - 12f), Offset(cx + 3.5f, cy - 12f), strokeWidth = 1.2f)
}

private fun DrawScope.drawDisplayAquarium(tank: PlazaTankDisplay, t: Float) {
    val frameOuter = if (tank.woodFrame) Color(0xFF6B4226) else Color(0xFF7B8794)
    val frameTop = if (tank.woodFrame) Color(0xFF9C6644) else Color(0xFFCBD5E1)
    // Drop shadow
    drawRoundRect(Color(0x38201228), Offset(tank.x + 2f, tank.y + 3f), Size(tank.w, tank.h), CornerRadius(5f, 5f))
    // Frame casing
    drawRoundRect(frameOuter, Offset(tank.x, tank.y), Size(tank.w, tank.h), CornerRadius(5f, 5f))
    drawRoundRect(frameTop, Offset(tank.x + 1.5f, tank.y + 1.5f), Size(tank.w - 3f, 8f), CornerRadius(4f, 4f))

    // Interior glass water & sand bed
    val gx = tank.x + 3.5f
    val gy = tank.y + 9f
    val gw = tank.w - 7f
    val gh = tank.h - 13f
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF7CC4E0), Color(0xFF488DB0), Color(0xFF366C8A))),
        topLeft = Offset(gx, gy),
        size = Size(gw, gh),
    )
    drawRect(Color(0xFFE0CCA4), Offset(gx, gy + gh - 8f), Size(gw, 8f))

    // Swaying green kelp and rocks
    for (i in 0..3) {
        val kx = gx + 14f + i * 24f
        val sway = sin(t * 2f + i + tank.x * 0.1f).toFloat() * 2.5f
        drawLine(Color(0xFF15803D), Offset(kx, gy + gh - 6f), Offset(kx + sway, gy + gh - 20f), strokeWidth = 2.6f)
    }
    drawOval(Color(0xFF475569), Offset(gx + 18f, gy + gh - 13f), Size(14f, 9f))
    drawOval(Color(0xFF64748B), Offset(gx + gw - 28f, gy + gh - 12f), Size(12f, 8f))

    // Live swimming miniature axolotls inside every display tank!
    tank.speciesIds.forEachIndexed { idx, spId ->
        val sp = GameCatalog.getSp(spId)
        val cx = gx + 16f + ((idx * 24f + sin(t * (0.9f + idx * 0.15f) + idx).toFloat() * 14f) % (gw - 26f)).coerceAtLeast(0f)
        val cy = gy + 12f + (idx % 2) * 11f + cos(t * 1.6f + idx).toFloat() * 2.5f
        val facingRight = cos(t * (0.9f + idx * 0.15f) + idx) >= 0f
        drawTinyAquariumAxo(cx, cy, safeHex(sp.bodyHex), safeHex(sp.gillsHex), facingRight)
    }

    // Glass shine streak
    drawLine(Color(0x55FFFFFF), Offset(gx + 8f, gy + 3f), Offset(gx + 22f, gy + gh - 4f), strokeWidth = 3f)
    drawRect(Color(0xFF334155), Offset(gx, gy), Size(gw, gh), style = Stroke(1f))
}

private fun DrawScope.drawTinyAquariumAxo(cx: Float, cy: Float, body: Color, gills: Color, right: Boolean) {
    val s = if (right) 1f else -1f
    // Tail
    drawOval(body, Offset(cx - s * 7f - 3f, cy - 2f), Size(6f, 4f))
    // Body
    drawOval(body, Offset(cx - 5f, cy - 3.5f), Size(10f, 7f))
    // Cute feathery gills
    drawLine(gills, Offset(cx + s * 3f, cy - 3f), Offset(cx + s * 1f, cy - 6f), strokeWidth = 1.6f)
    drawLine(gills, Offset(cx + s * 3f, cy + 3f), Offset(cx + s * 1f, cy + 6f), strokeWidth = 1.6f)
    // Tiny eye
    drawCircle(Color(0xFF1E1030), radius = 0.9f, center = Offset(cx + s * 3f, cy - 0.8f))
}

private fun DrawScope.drawPlazaStall(
    stall: PlazaStall,
    t: Float,
    isNearby: Boolean,
    labelPaint: Paint,
    emojiPaint: Paint,
) {
    if (stall.kind == PlazaStallKind.TANK_DOOR) {
        // Subtle glowing arrow over the wooden staircase returning to the player's aquarium
        val bob = sin(t * 4f).toFloat() * 2.5f
        drawCircle(Color(0x55FDE047), radius = 12f, center = Offset(stall.interactX, 42f + bob))
        drawContext.canvas.nativeCanvas.drawText("🫧", stall.interactX, 45f + bob, emojiPaint)
        drawNameTag(stall.interactX, 86f, "Acuario ▲", Color(0xD90E7490), labelPaint)
        if (isNearby) drawInteractPing(stall.interactX, 64f, t, emojiPaint)
        return
    }

    if (stall.kind == PlazaStallKind.WARDROBE) {
        // Glowing pixel mirror vanity booth
        drawRoundRect(Color(0x402E1B54), Offset(stall.x + 2f, stall.y + 3f), Size(stall.w, stall.h), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF9D4EDD), Offset(stall.x, stall.y), Size(stall.w, stall.h), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFFE0F2FE), Offset(stall.x + 6f, stall.y + 5f), Size(stall.w - 12f, stall.h - 14f), CornerRadius(4f, 4f))
        drawLine(Color.White, Offset(stall.x + 10f, stall.y + 7f), Offset(stall.x + 18f, stall.y + 19f), strokeWidth = 2.2f)
        drawRect(Color(0xFF4A1D72), Offset(stall.x, stall.y), Size(stall.w, stall.h), style = Stroke(1.6f))
        drawContext.canvas.nativeCanvas.drawText("✨", stall.x + stall.w / 2f, stall.y + 20f, emojiPaint)
        drawNameTag(stall.x + stall.w / 2f, stall.y + stall.h + 8f, "Avatar", Color(0xD9DB2777), labelPaint)
        if (isNearby) drawInteractPing(stall.x + stall.w / 2f, stall.y - 8f, t, emojiPaint)
        return
    }

    if (stall.kind == PlazaStallKind.AUCTION_STAGE) {
        // Elevated wooden royal auction stage with velvet carpet & golden trim!
        drawRoundRect(Color(0x440F172A), Offset(stall.x + 3f, stall.y + 4f), Size(stall.w, stall.h), CornerRadius(7f, 7f))
        drawRoundRect(Color(0xFF5B21B6), Offset(stall.x, stall.y), Size(stall.w, stall.h), CornerRadius(7f, 7f))
        drawRoundRect(Color(0xFF7C3AED), Offset(stall.x + 4f, stall.y + 4f), Size(stall.w - 8f, stall.h - 12f), CornerRadius(5f, 5f))
        // Front wood lip + golden gavel accent
        drawRect(Color(0xFF78350F), Offset(stall.x + 3f, stall.y + stall.h - 10f), Size(stall.w - 6f, 10f))
        drawRect(Color(0xFFFDE047), Offset(stall.x + 3f, stall.y + stall.h - 10f), Size(stall.w - 6f, 2f))
        drawRoundRect(
            color = if (isNearby) Color(0xFFFDE047) else Color(0xFF2E1065),
            topLeft = Offset(stall.x, stall.y),
            size = Size(stall.w, stall.h),
            cornerRadius = CornerRadius(7f, 7f),
            style = Stroke(if (isNearby) 2.6f else 1.6f),
        )
        drawContext.canvas.nativeCanvas.drawText("🔨", stall.x + 22f, stall.y + 30f, emojiPaint)
        drawContext.canvas.nativeCanvas.drawText("🏆", stall.x + stall.w - 22f, stall.y + 30f, emojiPaint)
        if (isNearby) drawInteractPing(stall.x + stall.w / 2f, stall.y - 10f, t, emojiPaint)
        return
    }

    // Standard Pokémon Emerald striped market / trade booth
    val c1 = safeHex(stall.awningHex1)
    val c2 = safeHex(stall.awningHex2)
    // Shadow
    drawRoundRect(Color(0x3828183A), Offset(stall.x + 2f, stall.y + 3f), Size(stall.w, stall.h), CornerRadius(5f, 5f))
    // Wooden counter base
    drawRoundRect(Color(0xFF8C5328), Offset(stall.x + 2f, stall.y + 22f), Size(stall.w - 4f, stall.h - 22f), CornerRadius(3f, 3f))
    drawRect(Color(0xFFCD945D), Offset(stall.x + 4f, stall.y + 24f), Size(stall.w - 8f, 6f))
    // Striped canvas awning roof
    val stripeCount = 6
    val sw = stall.w / stripeCount
    for (i in 0 until stripeCount) {
        drawRect(
            color = if (i % 2 == 0) c1 else c2,
            topLeft = Offset(stall.x + i * sw, stall.y),
            size = Size(sw + 0.5f, 22f),
        )
        // Scalloped awning edge
        drawCircle(
            color = if (i % 2 == 0) c1 else c2,
            radius = sw / 2f,
            center = Offset(stall.x + i * sw + sw / 2f, stall.y + 22f),
        )
    }
    drawRoundRect(
        color = if (isNearby) Color(0xFFFDE047) else Color(0xFF3E2723),
        topLeft = Offset(stall.x, stall.y),
        size = Size(stall.w, stall.h),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(if (isNearby) 2.5f else 1.5f),
    )
    // Stall icon badge
    drawCircle(Color.White, radius = 9f, center = Offset(stall.x + stall.w / 2f, stall.y + 11f))
    drawContext.canvas.nativeCanvas.drawText(stall.icon, stall.x + stall.w / 2f, stall.y + 14.5f, emojiPaint)
    drawNameTag(stall.x + stall.w / 2f, stall.y + stall.h + 8f, stall.shortLabel, Color(0xE0251748), labelPaint)
    if (isNearby) {
        drawInteractPing(stall.x + stall.w / 2f, stall.y - 10f, t, emojiPaint)
    }
}

private fun DrawScope.drawChibiCharacter(
    x: Float,
    y: Float,
    dir: FacingDir,
    walkPhase: Float,
    hair: Color,
    outfit: Color,
    skin: Color,
    hatKind: String,
    petSpeciesId: String?,
    t: Float,
    isPlayer: Boolean,
) {
    val bob = kotlin.math.abs(sin(walkPhase)) * 1.8f
    val step = sin(walkPhase) * 2.2f

    // Soft ground shadow
    drawOval(Color(0x452A1838), Offset(x - 8f, y + 2f), Size(16f, 6f))
    // Subtle golden selection ring under the player avatar
    if (isPlayer) {
        drawOval(Color(0x88FDE047), Offset(x - 10f, y + 1f), Size(20f, 8f), style = Stroke(1.3f))
    }

    // Little boots / walking legs
    drawRect(Color(0xFF33293A), Offset(x - 5.5f, y - 2f + step * 0.5f), Size(4.2f, 4.5f))
    drawRect(Color(0xFF33293A), Offset(x + 1.3f, y - 2f - step * 0.5f), Size(4.2f, 4.5f))

    // Cute chibi outfit torso
    drawRoundRect(
        color = outfit,
        topLeft = Offset(x - 7f, y - 13f - bob),
        size = Size(14f, 12f),
        cornerRadius = CornerRadius(4f, 4f),
    )
    // Little white collar ribbon accent
    drawRect(Color.White, Offset(x - 2f, y - 12.5f - bob), Size(4f, 2f))
    drawRoundRect(
        color = Color(0xFF2B1B3D),
        topLeft = Offset(x - 7f, y - 13f - bob),
        size = Size(14f, 12f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(1.2f),
    )

    // Back hair volume (matching the fluffy aqua-blue hair in the screenshot!)
    drawOval(hair, Offset(x - 10f, y - 26f - bob), Size(20f, 16f))
    drawOval(Color(0xFF2B1B3D), Offset(x - 10f, y - 26f - bob), Size(20f, 16f), style = Stroke(1.2f))

    // Head skin (show face unless facing UP)
    drawOval(skin, Offset(x - 6.8f, y - 22.5f - bob), Size(13.6f, 11.2f))
    if (dir != FacingDir.UP) {
        val eyeShift = when (dir) {
            FacingDir.LEFT -> -1.4f
            FacingDir.RIGHT -> 1.4f
            else -> 0f
        }
        drawCircle(Color(0xFF1F122B), radius = 1.3f, center = Offset(x - 2.8f + eyeShift, y - 16.8f - bob))
        drawCircle(Color(0xFF1F122B), radius = 1.3f, center = Offset(x + 2.8f + eyeShift, y - 16.8f - bob))
        // Rosy blush
        drawCircle(Color(0x88FB7185), radius = 1.5f, center = Offset(x - 4.5f + eyeShift, y - 15f - bob))
        drawCircle(Color(0x88FB7185), radius = 1.5f, center = Offset(x + 4.5f + eyeShift, y - 15f - bob))
    }

    // Hair bangs framing top of face
    drawArc(
        color = hair,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(x - 8.2f, y - 26f - bob),
        size = Size(16.4f, 11.5f),
    )

    // Optional hat accessory
    when (hatKind) {
        "crown" -> {
            val crown = Path().apply {
                moveTo(x - 5f, y - 24f - bob)
                lineTo(x - 6f, y - 29f - bob)
                lineTo(x - 2f, y - 26.5f - bob)
                lineTo(x, y - 30f - bob)
                lineTo(x + 2f, y - 26.5f - bob)
                lineTo(x + 6f, y - 29f - bob)
                lineTo(x + 5f, y - 24f - bob)
                close()
            }
            drawPath(crown, Color(0xFFFDE047))
            drawPath(crown, Color(0xFF92400E), style = Stroke(0.9f))
        }
        "bow" -> {
            drawOval(Color(0xFFFF4D94), Offset(x - 7f, y - 27f - bob), Size(6f, 4f))
            drawOval(Color(0xFFFF4D94), Offset(x + 1f, y - 27f - bob), Size(6f, 4f))
            drawCircle(Color(0xFFFFD6E7), radius = 1.6f, center = Offset(x, y - 25f - bob))
        }
        "glasses" -> {
            drawRect(Color(0xFF0F172A), Offset(x - 5.5f, y - 18.2f - bob), Size(4.4f, 2.8f))
            drawRect(Color(0xFF0F172A), Offset(x + 1.1f, y - 18.2f - bob), Size(4.4f, 2.8f))
            drawLine(Color(0xFF0F172A), Offset(x - 1.1f, y - 16.8f - bob), Offset(x + 1.1f, y - 16.8f - bob), strokeWidth = 1f)
        }
        "frog" -> {
            drawOval(Color(0xFF4ADE80), Offset(x - 8f, y - 28f - bob), Size(16f, 6.5f))
            drawCircle(Color.White, radius = 2.1f, center = Offset(x - 4f, y - 28f - bob))
            drawCircle(Color.White, radius = 2.1f, center = Offset(x + 4f, y - 28f - bob))
            drawCircle(Color(0xFF14532D), radius = 1f, center = Offset(x - 4f, y - 28f - bob))
            drawCircle(Color(0xFF14532D), radius = 1f, center = Offset(x + 4f, y - 28f - bob))
        }
    }

    // Companion Axolotl perched ADORABLY right on top of their head (signature look from screenshot!)
    if (!petSpeciesId.isNullOrBlank()) {
        val sp = GameCatalog.getSp(petSpeciesId)
        val petBob = sin(t * 4.5f + x * 0.1f).toFloat() * 1.1f
        val py = y - 29f - bob + petBob - (if (hatKind == "crown" || hatKind == "frog") 4f else 0f)
        val pBody = safeHex(sp.bodyHex)
        val pGill = safeHex(sp.gillsHex)
        val pOut = safeHex(sp.outlineHex)
        // Gills
        drawLine(pGill, Offset(x - 5.5f, py - 1f), Offset(x - 9f, py - 3f), strokeWidth = 2.2f)
        drawLine(pGill, Offset(x - 5.5f, py + 1.5f), Offset(x - 9f, py + 2f), strokeWidth = 2.2f)
        drawLine(pGill, Offset(x + 5.5f, py - 1f), Offset(x + 9f, py - 3f), strokeWidth = 2.2f)
        drawLine(pGill, Offset(x + 5.5f, py + 1.5f), Offset(x + 9f, py + 2f), strokeWidth = 2.2f)
        // Head/body loaf
        drawOval(pOut, Offset(x - 7f, py - 5f), Size(14f, 9f))
        drawOval(pBody, Offset(x - 5.8f, py - 3.9f), Size(11.6f, 6.9f))
        // Tiny smiling face
        drawCircle(Color(0xFF1E1030), radius = 0.9f, center = Offset(x - 2.3f, py - 0.6f))
        drawCircle(Color(0xFF1E1030), radius = 0.9f, center = Offset(x + 2.3f, py - 0.6f))
    }
}

private fun DrawScope.drawOuterStoneFrame(w: Float, h: Float) {
    val wall = Color(0xFFDCD6D0)
    val shade = Color(0xFF9E948C)
    val border = Color(0xFF453C4C)
    // Left / right / bottom thick stone border rails
    drawRect(wall, Offset(0f, 0f), Size(14f, h))
    drawRect(wall, Offset(w - 14f, 0f), Size(14f, h))
    drawRect(wall, Offset(0f, 0f), Size(w, 14f))
    drawRect(wall, Offset(0f, h - 18f), Size(w, 18f))
    drawRect(shade, Offset(0f, h - 10f), Size(w, 10f))
    // Crisp dark ink outline around the whole room
    drawRect(border, Offset(14f, 14f), Size(w - 28f, h - 32f), style = Stroke(1.8f))
    drawRect(border, Offset(0.8f, 0.8f), Size(w - 1.6f, h - 1.6f), style = Stroke(2f))
}

private fun DrawScope.drawZoneSign(cx: Float, cy: Float, text: String, bg: Color, paint: Paint) {
    val width = text.length * 5.2f + 12f
    drawRoundRect(bg, Offset(cx - width / 2f, cy - 6.5f), Size(width, 13f), CornerRadius(6f, 6f))
    drawRoundRect(Color.White, Offset(cx - width / 2f, cy - 6.5f), Size(width, 13f), CornerRadius(6f, 6f), style = Stroke(1f))
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy + 2.5f, paint)
}

private fun DrawScope.drawNameTag(cx: Float, cy: Float, text: String, bg: Color, paint: Paint) {
    val width = text.length * 4.5f + 10f
    drawRoundRect(bg, Offset(cx - width / 2f, cy - 5.5f), Size(width, 10.5f), CornerRadius(5f, 5f))
    drawContext.canvas.nativeCanvas.drawText(text, cx, cy + 2.5f, paint)
}

private fun DrawScope.drawAuctionMiniTicker(cx: Float, topY: Float, bid: Int, sec: Int, paint: Paint) {
    val txt = "🔨 $bid 🪙 · ${sec}s"
    val w = txt.length * 4.8f + 14f
    drawRoundRect(Color(0xE63B0764), Offset(cx - w / 2f, topY), Size(w, 13f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFFFDE047), Offset(cx - w / 2f, topY), Size(w, 13f), CornerRadius(6f, 6f), style = Stroke(1.2f))
    drawContext.canvas.nativeCanvas.drawText(txt, cx, topY + 9.2f, paint)
}

private fun DrawScope.drawInteractPing(cx: Float, cy: Float, t: Float, emojiPaint: Paint) {
    val bob = sin(t * 7f).toFloat() * 2.5f
    drawCircle(Color(0xFFFDE047), radius = 7.5f, center = Offset(cx, cy + bob))
    drawCircle(Color(0xFF78350F), radius = 7.5f, center = Offset(cx, cy + bob), style = Stroke(1.3f))
    drawContext.canvas.nativeCanvas.drawText("!", cx, cy + 3.8f + bob, emojiPaint)
}

private fun DrawScope.drawSpeechBubble(cx: Float, bottomY: Float, text: String, paint: Paint) {
    val width = (text.length * 4.1f + 12f).coerceIn(40f, 128f)
    val left = cx - width / 2f
    val top = bottomY - 14f
    drawRoundRect(Color(0xFAFFFFFF), Offset(left, top), Size(width, 13f), CornerRadius(6f, 6f))
    drawRoundRect(Color(0xFF5B21B6), Offset(left, top), Size(width, 13f), CornerRadius(6f, 6f), style = Stroke(1.1f))
    drawContext.canvas.nativeCanvas.drawText(text, cx, top + 9f, paint)
}
