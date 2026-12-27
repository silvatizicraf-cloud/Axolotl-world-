package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.AppMode
import com.example.game.AxolotlPet
import com.example.game.GameCatalog
import com.example.game.PlacedDecor
import com.example.game.RenderSnapshot
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val W = GameCatalog.WORLD_W
private const val H = GameCatalog.WORLD_H

private fun DrawScope.px(x: Float, y: Float, w: Float, h: Float, color: Color) {
    drawRect(
        color = color,
        topLeft = Offset(x.roundToInt().toFloat(), y.roundToInt().toFloat()),
        size = Size(w.roundToInt().toFloat(), h.roundToInt().toFloat()),
    )
}

private fun hslColor(hue: Float, sat: Float, light: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    return Color.hsl(h, sat.coerceIn(0f, 1f), light.coerceIn(0f, 1f))
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}

private data class WorldTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
) {
    fun toWorld(sx: Float, sy: Float): Pair<Float, Float> =
        ((sx - offsetX) / scale) to ((sy - offsetY) / scale)
}

private fun computeWorldTransform(canvasW: Float, canvasH: Float): WorldTransform {
    val scaleX = canvasW / W
    val scaleY = canvasH / H
    val uniformScale = if (canvasW > canvasH) {
        minOf(scaleX, scaleY)
    } else {
        minOf(scaleX, scaleY * 1.15f)
    }.coerceAtLeast(0.5f)
    val drawnW = W * uniformScale
    val drawnH = H * uniformScale
    val offsetX = (canvasW - drawnW) * 0.5f
    val offsetY = canvasH - drawnH
    return WorldTransform(uniformScale, offsetX, offsetY)
}

@Composable
fun AquariumCanvas(
    snapshot: RenderSnapshot,
    modifier: Modifier = Modifier,
    onPointerDown: (Float, Float) -> Unit,
    onPointerMove: (Float, Float) -> Unit,
    onPointerUp: () -> Unit,
) {
    val emojiPaint = remember {
        Paint().apply {
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.DEFAULT
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val tf = computeWorldTransform(size.width.toFloat(), size.height.toFloat())
                    val (wx, wy) = tf.toWorld(offset.x, offset.y)
                    onPointerDown(wx, wy)
                    onPointerUp()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val tf = computeWorldTransform(size.width.toFloat(), size.height.toFloat())
                        val (wx, wy) = tf.toWorld(offset.x, offset.y)
                        onPointerDown(wx, wy)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val tf = computeWorldTransform(size.width.toFloat(), size.height.toFloat())
                        val (wx, wy) = tf.toWorld(change.position.x, change.position.y)
                        onPointerMove(wx, wy)
                    },
                    onDragEnd = { onPointerUp() },
                    onDragCancel = { onPointerUp() },
                )
            }
    ) {
        val tf = computeWorldTransform(size.width, size.height)
        val t = snapshot.tick.toFloat()
        val theme = GameCatalog.getTheme(snapshot.themeId)
        val region = GameCatalog.getRegion(snapshot.exploreRegionId)
        val isTitle = snapshot.mode == AppMode.MENU

        // 1. Full-bleed ocean gradient background
        val bgBrush = when {
            snapshot.mode == AppMode.EXPLORE -> Brush.verticalGradient(
                listOf(parseHexColor(region.topHex), parseHexColor(region.botHex)),
                startY = 0f,
                endY = size.height,
            )
            isTitle -> Brush.verticalGradient(
                0f to Color(0xFF53DCFF),
                0.22f to Color(0xFF33A6E8),
                0.55f to Color(0xFF2860B8),
                0.85f to Color(0xFF1F387A),
                1f to Color(0xFF182457),
                startY = 0f,
                endY = size.height,
            )
            else -> Brush.verticalGradient(
                0f to parseHexColor(theme.topHex),
                0.55f to parseHexColor(theme.midHex),
                1f to parseHexColor(theme.botHex),
                startY = 0f,
                endY = size.height,
            )
        }
        drawRect(brush = bgBrush, topLeft = Offset.Zero, size = size)

        // Full-bleed yellow toxic water overlay when yellow residue exists
        if (!isTitle && snapshot.mode == AppMode.TANK && snapshot.dirt.any { it.kind == "residue" }) {
            drawRect(color = Color(0x5CEAB308), topLeft = Offset.Zero, size = size)
        }

        // Surface caustic wave shimmer at top
        val waveStep = 14f * tf.scale
        val waveH = (2.5f * tf.scale).coerceAtLeast(2f)
        var wx = 0f
        while (wx < size.width) {
            val wy = 5f + sin(t * 0.05f + (wx / tf.scale) * 0.1f) * 2.5f
            drawRect(
                color = Color(0x47E0F9FF),
                topLeft = Offset(wx, wy),
                size = Size(9f * tf.scale, waveH),
            )
            wx += waveStep
        }

        // Full-bleed diagonal sunbeams
        for (i in 0 until 4) {
            val bx = size.width * (0.04f + i * 0.25f) + sin(t * 0.014f + i * 1.4f) * 18f
            val beam = Path().apply {
                moveTo(bx, 0f)
                lineTo(bx + size.width * 0.08f, 0f)
                lineTo(bx + size.width * 0.22f, size.height)
                lineTo(bx + size.width * 0.02f, size.height)
                close()
            }
            drawPath(beam, color = Color(if (isTitle) 0x16E8FBFF else 0x11FFFFFF))
        }

        // Full-bleed sand seabed strip anchored to bottom
        val sandTopY = tf.offsetY + (H - 38f) * tf.scale
        val sandTopCol = if (isTitle) Color(0xFF4CA97D) else parseHexColor(if (snapshot.mode == AppMode.EXPLORE) region.sandHex else theme.sandTopHex)
        val sandCol = if (isTitle) Color(0xFF285F59) else parseHexColor(if (snapshot.mode == AppMode.EXPLORE) region.sandHex else theme.sandHex)
        drawRect(
            color = sandTopCol,
            topLeft = Offset(0f, sandTopY),
            size = Size(size.width, 6f * tf.scale),
        )
        drawRect(
            color = sandCol,
            topLeft = Offset(0f, sandTopY + 6f * tf.scale),
            size = Size(size.width, (size.height - sandTopY).coerceAtLeast(0f)),
        )

        // 2. Uniformly scaled world space
        translate(left = tf.offsetX, top = tf.offsetY) {
            scale(scaleX = tf.scale, scaleY = tf.scale, pivot = Offset.Zero) {
                drawWorldSceneryProps(snapshot, t, theme, region, isTitle)

                when (snapshot.mode) {
                    AppMode.TRADE_WORLD -> Unit
                    AppMode.MENU -> {
                        drawMenuForegroundReef(t)
                        snapshot.axolotls.forEachIndexed { idx, pet ->
                            val drawScale = when (pet.uid) {
                                -1L -> 1.12f
                                -6L -> 0.72f
                                else -> 0.95f
                            }
                            drawAxolotl(pet, t, scaleFactor = drawScale)
                            // Little heart bubble above the center pink axolotl like the menu reference
                            if (pet.uid == -1L) {
                                val hy = pet.y - 26f + sin(t * 0.07f) * 1.8f
                                drawRoundRect(
                                    color = Color(0xFFFDF2F8),
                                    topLeft = Offset(pet.x + 12f, hy - 8f),
                                    size = Size(16f, 13f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                )
                                drawRoundRect(
                                    color = Color(0xFF5B1D54),
                                    topLeft = Offset(pet.x + 12f, hy - 8f),
                                    size = Size(16f, 13f),
                                    cornerRadius = CornerRadius(4f, 4f),
                                    style = Stroke(width = 1.1f),
                                )
                                emojiPaint.alpha = 255
                                emojiPaint.textSize = 8.5f
                                drawContext.canvas.nativeCanvas.drawText("♥", pet.x + 20f, hy + 1.5f, emojiPaint)
                            }
                        }
                    }
                    AppMode.VISIT -> {
                        snapshot.placedDecor.forEach { drawDecor(it, snapshot.tick) }
                        snapshot.axolotls.forEach { drawAxolotl(it, t) }
                    }
                    AppMode.TANK -> {
                        if (snapshot.filterLevel > 0) {
                            drawWaterFilter(snapshot.filterLevel, t)
                        }
                        snapshot.placedDecor.forEach { drawDecor(it, snapshot.tick) }

                        snapshot.placedEggs.forEach { pe ->
                            val et = GameCatalog.getEgg(pe.typeId)
                            val r = (pe.progress / pe.maxTime).coerceIn(0f, 1f)
                            val wig = if (pe.wiggle > 0 || r > 0.7f) sin(t * 0.5f) * 1.5f else 0f
                            val ex = (pe.x + wig).roundToInt().toFloat()
                            val ey = pe.y.roundToInt().toFloat()
                            // Soft nest
                            drawOval(
                                color = Color(0xFF92400E),
                                topLeft = Offset(ex - 11f, ey - 3f),
                                size = Size(22f, 7f),
                            )
                            // Rounded egg with subtle outline
                            drawOval(
                                color = parseHexColor(et.colorHex),
                                topLeft = Offset(ex - 7.5f, ey - 17.5f),
                                size = Size(15f, 16.5f),
                            )
                            drawOval(
                                color = Color(0xFF2B183D),
                                topLeft = Offset(ex - 7.5f, ey - 17.5f),
                                size = Size(15f, 16.5f),
                                style = Stroke(width = 1.1f),
                            )
                            drawCircle(parseHexColor(et.spotHex), radius = 2.1f, center = Offset(ex - 2.5f, ey - 12f))
                            drawCircle(parseHexColor(et.spotHex), radius = 1.9f, center = Offset(ex + 3f, ey - 8f))
                            drawCircle(Color(0xAAFFFFFF), radius = 1.6f, center = Offset(ex - 3f, ey - 14f))
                            // Progress bar
                            drawRoundRect(Color(0xFF191436), Offset(ex - 12f, ey - 25f), Size(24f, 5f), CornerRadius(2.5f, 2.5f))
                            drawRoundRect(
                                if (pe.warming > 0) Color(0xFFFB7185) else Color(0xFF67E8F9),
                                Offset(ex - 11f, ey - 24f),
                                Size((22f * r).coerceAtLeast(2f), 3f),
                                CornerRadius(1.5f, 1.5f),
                            )
                        }

                        snapshot.dirt.forEach { d ->
                            val x = d.x
                            val y = d.y
                            when (d.kind) {
                                "food_waste" -> {
                                    px(x - 5f, y - 3f, 6f, 5f, Color(0xFF78350F))
                                    px(x - 1f, y - 5f, 5f, 5f, Color(0xFF92400E))
                                    drawCircle(Color(0xFFB45309), 1.6f, Offset(x + 2f, y - 1f))
                                }
                                "poop" -> {
                                    drawOval(Color(0xFF5C2D0C), Offset(x - 7f, y - 3f), Size(14f, 5f))
                                    drawOval(Color(0xFF7C3F14), Offset(x - 5f, y - 6f), Size(10f, 5f))
                                    drawOval(Color(0xFF92400E), Offset(x - 3f, y - 9f), Size(6f, 4f))
                                }
                                else -> {
                                    // Yellow residue cloud
                                    drawOval(Color(0xA8CA8A04), Offset(x - 9f, y - 6f), Size(18f, 9f))
                                    drawOval(Color(0xDCFDE047), Offset(x - 6f, y - 9f), Size(12f, 6f))
                                    drawCircle(Color(0xFFFEF9C3), 1.5f, Offset(x - 2f, y - 6f))
                                }
                            }
                        }

                        snapshot.foods.forEach { f ->
                            drawOval(parseHexColor(f.colorHex), Offset(f.x - 3.8f, f.y - 2.6f), Size(7.6f, 5.2f))
                            if (f.mult > 1) drawCircle(Color.White, radius = 1.2f, center = Offset(f.x - 1f, f.y - 1f))
                        }

                        snapshot.axolotls.forEach { drawAxolotl(it, t) }

                        if (snapshot.isPettingHandVisible) {
                            val r = sin(snapshot.handRub) * 3f
                            val hx = snapshot.handX + r
                            val hy = snapshot.handY - 6f + abs(r) * 0.4f
                            drawRoundRect(Color(0xFFFFD2B8), Offset(hx - 6f, hy - 4f), Size(12f, 9f), CornerRadius(4f, 4f))
                            drawRoundRect(Color(0xFF4A2315), Offset(hx - 6f, hy - 4f), Size(12f, 9f), CornerRadius(4f, 4f), style = Stroke(1f))
                            drawRoundRect(Color(0xFFFFD2B8), Offset(hx - 4.5f, hy - 8f), Size(2.5f, 5f), CornerRadius(1.2f, 1.2f))
                            drawRoundRect(Color(0xFFFFD2B8), Offset(hx - 1.2f, hy - 9f), Size(2.5f, 6f), CornerRadius(1.2f, 1.2f))
                            drawRoundRect(Color(0xFFFFD2B8), Offset(hx + 2f, hy - 8f), Size(2.5f, 5f), CornerRadius(1.2f, 1.2f))
                        }
                    }
                    AppMode.EXPLORE -> {
                        snapshot.treasures.forEach { it ->
                            val iy = it.y + sin(t * 0.08f + it.phase) * 2f
                            when (it.kind) {
                                "coin" -> {
                                    drawCircle(Color(0xFFFFD166), radius = 4.6f, center = Offset(it.x, iy))
                                    drawCircle(Color(0xFF92400E), radius = 4.6f, center = Offset(it.x, iy), style = Stroke(0.9f))
                                    drawCircle(Color(0xFFFEF08A), radius = 1.8f, center = Offset(it.x - 1.3f, iy - 1.3f))
                                }
                                "crystal" -> {
                                    px(it.x - 3f, iy - 6f, 6f, 12f, Color(0xFF38BDF8))
                                    px(it.x - 1f, iy - 4f, 2f, 4f, Color.White)
                                }
                                "egg" -> {
                                    drawOval(Color(0xFFFF8EC7), Offset(it.x - 5.5f, iy - 6.5f), Size(11f, 13f))
                                    drawCircle(Color(0xFFFDE047), radius = 2f, center = Offset(it.x - 1f, iy - 2f))
                                }
                                else -> drawOval(Color(0xFF64748B), Offset(it.x - 4.5f, iy - 3.5f), Size(9f, 7f))
                            }
                        }
                        translate(left = snapshot.subX, top = snapshot.subY) {
                            scale(scaleX = snapshot.subDir.toFloat(), scaleY = 1f, pivot = Offset.Zero) {
                                px(-2f, -14f, 3f, 6f, Color(0xFFF472B6))
                                px(0f, -14f, 5f, 2f, Color(0xFFF472B6))
                                drawRoundRect(Color(0xFFFF7EB8), Offset(-14f, -9f), Size(28f, 16f), CornerRadius(7f, 7f))
                                drawRoundRect(Color(0xFF831843), Offset(-14f, -9f), Size(28f, 16f), CornerRadius(7f, 7f), style = Stroke(1.2f))
                                drawCircle(Color(0xFF67E8F9), radius = 4.2f, center = Offset(6f, -1f))
                                drawCircle(Color.White, radius = 1.4f, center = Offset(4.8f, -2.2f))
                                px(-17f, -4f, 3f, 8f, Color(0xFFFFD166))
                            }
                        }
                    }
                }

                // Bubbles
                snapshot.bubbles.forEach { b ->
                    drawCircle(
                        color = Color(0x33E1F8FF),
                        radius = b.r,
                        center = Offset(b.x, b.y),
                    )
                    drawCircle(
                        color = Color(0xC2E1F8FF),
                        radius = b.r,
                        center = Offset(b.x, b.y),
                        style = Stroke(width = 0.85f),
                    )
                    drawCircle(
                        color = Color(0xE6FFFFFF),
                        radius = (b.r * 0.3f).coerceAtLeast(0.6f),
                        center = Offset(b.x - b.r * 0.35f, b.y - b.r * 0.35f),
                    )
                }

                // Floating Emojis
                snapshot.emojis.forEach { em ->
                    val alpha = (em.life / 18f).coerceIn(0f, 1f)
                    emojiPaint.alpha = (alpha * 255).toInt()
                    emojiPaint.textSize = 13f * em.scale
                    drawContext.canvas.nativeCanvas.drawText(em.emoji, em.x, em.y, emojiPaint)
                }
            }
        }
    }
}

private fun DrawScope.drawWaterFilter(level: Int, t: Float) {
    val fx = 8f
    val fy = 104f
    val h = when (level) {
        1 -> 38f
        2 -> 46f
        else -> 54f
    }
    val bodyCol = when (level) {
        1 -> Color(0xFF475569)
        2 -> Color(0xFF334155)
        else -> Color(0xFF1E293B)
    }
    val accentCol = when (level) {
        1 -> Color(0xFF38BDF8)
        2 -> Color(0xFF22D3EE)
        else -> Color(0xFFFDE047)
    }
    val glowPulse = (0.65f + sin(t * 0.1f) * 0.25f).coerceIn(0.35f, 1f)

    // Mounting tube to top of tank
    drawRect(Color(0xFF64748B), Offset(fx + 6f, 0f), Size(5f, fy))
    drawRect(Color(0xFF94A3B8), Offset(fx + 7f, 0f), Size(1.5f, fy))

    // Main filter housing
    drawRoundRect(bodyCol, Offset(fx, fy), Size(18f, h), CornerRadius(3.5f, 3.5f))
    drawRoundRect(Color(0xFF0F172A), Offset(fx, fy), Size(18f, h), CornerRadius(3.5f, 3.5f), style = Stroke(1.1f))

    // Subtle glowing filter core window
    drawRoundRect(
        color = accentCol.copy(alpha = 0.28f * glowPulse),
        topLeft = Offset(fx + 3f, fy + 10f),
        size = Size(12f, h - 22f),
        cornerRadius = CornerRadius(2f, 2f),
    )

    // Intake slats at bottom
    for (i in 0 until 3) {
        drawRect(Color(0xFF0F172A), Offset(fx + 3f, fy + h - 10f + i * 2.5f), Size(12f, 1.3f))
    }

    // Level indicator LEDs
    for (i in 0 until level) {
        val ly = fy + 5f + i * 5f
        drawCircle(accentCol.copy(alpha = glowPulse), radius = 1.9f, center = Offset(fx + 13.5f, ly))
        drawCircle(Color.White, radius = 0.7f, center = Offset(fx + 13.2f, ly - 0.3f))
    }

    // Outflow spout pointing into tank
    drawRoundRect(Color(0xFF94A3B8), Offset(fx + 15f, fy + 4f), Size(7f, 5f), CornerRadius(1.5f, 1.5f))
}

private fun DrawScope.drawMenuForegroundReef(t: Float) {
    val cY = H - 38f
    // Central mossy mound under main pink axolotl
    drawOval(Color(0xFF285F54), Offset(138f, cY - 122f), Size(164f, 142f))
    drawOval(Color(0xFF3E8E6E), Offset(146f, cY - 120f), Size(148f, 128f))
    drawOval(Color(0xFF5DC47C), Offset(158f, cY - 118f), Size(124f, 44f))

    // Left mossy shelf under albino & sleeping dark axolotl
    drawOval(Color(0xFF285E4C), Offset(-24f, cY - 68f), Size(154f, 88f))
    drawOval(Color(0xFF47A76B), Offset(-14f, cY - 66f), Size(134f, 48f))
    drawOval(Color(0xFF6DD67D), Offset(2f, cY - 62f), Size(102f, 20f))

    // Right coral & mossy shelf
    drawOval(Color(0xFF2C5A68), Offset(320f, cY - 58f), Size(145f, 78f))
    drawOval(Color(0xFF4AA18A), Offset(334f, cY - 54f), Size(120f, 36f))

    // Pink & peach corals around the edges like the menu reference
    drawCoralCluster(22f, cY - 28f, Color(0xFFFF7EB8), Color(0xFFFBCFE8))
    drawCoralCluster(112f, cY - 10f, Color(0xFFC084FC), Color(0xFFE9D5FF))
    drawCoralCluster(355f, cY - 18f, Color(0xFFFF8FAB), Color(0xFFFFD6E0))
    drawCoralCluster(422f, cY - 40f, Color(0xFFFB7185), Color(0xFFFECDD3))
    drawCoralCluster(292f, cY - 28f, Color(0xFF67E8F9), Color(0xFFCFFAFE))

    // Tiny floating star dust near waterfall & castle
    for (i in 0 until 6) {
        val sx = 40f + i * 68f + sin(t * 0.03f + i) * 8f
        val sy = 50f + (i % 3) * 32f + cos(t * 0.04f + i) * 5f
        val a = (0.35f + 0.55f * abs(sin(t * 0.06f + i * 1.1f))).coerceIn(0f, 1f)
        drawCircle(Color(0xFFFFF7B2).copy(alpha = a), radius = 1.6f, center = Offset(sx, sy))
    }
}

private fun DrawScope.drawCoralCluster(x: Float, y: Float, c1: Color, c2: Color) {
    drawRoundRect(c1, Offset(x - 6f, y - 16f), Size(5f, 18f), CornerRadius(2.5f, 2.5f))
    drawRoundRect(c2, Offset(x - 10f, y - 20f), Size(5f, 10f), CornerRadius(2.5f, 2.5f))
    drawRoundRect(c2, Offset(x, y - 22f), Size(5f, 24f), CornerRadius(2.5f, 2.5f))
    drawRoundRect(c1, Offset(x + 5f, y - 14f), Size(4.5f, 16f), CornerRadius(2.2f, 2.2f))
}

private fun DrawScope.drawWorldSceneryProps(
    snapshot: RenderSnapshot,
    t: Float,
    theme: com.example.game.TankTheme,
    region: com.example.game.ExploreRegion,
    isTitle: Boolean,
) {
    if (isTitle || theme.id == "pastel" || theme.id == "sakura" || theme.id == "atlantis") {
        val cX = 320f
        val cY = H - 38f

        // Royal purple underwater castle on the right
        px(cX, cY - 82f, 84f, 82f, Color(0xBD5A5CB8))
        px(cX + 12f, cY - 118f, 56f, 118f, Color(0xCC706FD3))
        px(cX + 6f, cY - 124f, 18f, 52f, Color(0xCC827CE0))
        px(cX + 58f, cY - 112f, 20f, 52f, Color(0xCC827CE0))
        // Rounded dome & pointed turrets
        drawOval(Color(0xFF6B5DD3), Offset(cX + 18f, cY - 146f), Size(44f, 38f))
        drawOval(Color(0xFF8B7CE8), Offset(cX + 24f, cY - 144f), Size(22f, 20f))
        px(cX + 39f, cY - 156f, 2.5f, 12f, Color(0xFFFDE047))
        // Side turret cones
        drawOval(Color(0xFF5D50BD), Offset(cX + 4f, cY - 138f), Size(22f, 20f))
        drawOval(Color(0xFF5D50BD), Offset(cX + 56f, cY - 126f), Size(24f, 20f))
        // Warm glowing castle windows
        for (wy in 0 until 3) {
            drawRoundRect(Color(0xFFFFE599), Offset(cX + 24f, cY - 102f + wy * 24f), Size(7f, 12f), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFFFFE599), Offset(cX + 49f, cY - 102f + wy * 24f), Size(7f, 12f), CornerRadius(3f, 3f))
        }
        drawRoundRect(Color(0xFFFFF1B8), Offset(cX + 36f, cY - 26f), Size(12f, 26f), CornerRadius(6f, 6f))

        // Left mossy waterfall rock cliff with glowing star
        px(8f, cY - 96f, 84f, 96f, Color(0xB83A579C))
        px(16f, cY - 118f, 64f, 30f, Color(0xC94C6EC4))
        drawOval(Color(0xFF3E8E6E), Offset(10f, cY - 122f), Size(74f, 14f))
        // Cascading waterfall
        val wf = ((t * 0.45f).toInt()) % 10
        px(54f, cY - 76f, 18f, 76f, Color(0xFF67E8F9))
        var wy = 0f
        while (wy < 72f) {
            px(57f, cY - 74f + ((wy + wf) % 68f), 5f, 6f, Color(0xFFE0F7FF))
            px(66f, cY - 70f + ((wy + wf + 4f) % 66f), 3f, 5f, Color(0xFFCFFAFE))
            wy += 10f
        }
        // Waterfall splash foam
        drawOval(Color(0xFFE0F7FF), Offset(48f, cY - 6f), Size(30f, 9f))
        // Glowing golden star emblem in waterfall arch
        drawCircle(Color(0x55FFF1A8), radius = 14f, center = Offset(63f, cY - 92f))
        drawStarShape(Offset(63f, cY - 92f), outerR = 8f, innerR = 3.8f, color = Color(0xFFFDE047))
    }

    // Floating glowing jellyfish
    if (isTitle || theme.id == "galaxia" || theme.id == "neon") {
        listOf(410f to 52f, 44f to 42f, 336f to 166f).forEachIndexed { idx, (jx, jy) ->
            val yo = sin(t * 0.05f + idx * 2.1f) * 5f
            drawOval(Color(0x88E879F9), Offset(jx - 7.5f, jy - 2f + yo), Size(15f, 10f))
            drawOval(Color(0xCCFBCFE8), Offset(jx - 5.5f, jy - 1f + yo), Size(11f, 5f))
            for (k in -1..1) {
                val tx = jx + k * 3.5f
                drawLine(
                    color = Color(0x99C084FC),
                    start = Offset(tx, jy + 7f + yo),
                    end = Offset(tx + sin(t * 0.09f + k + idx) * 2f, jy + 16f + yo),
                    strokeWidth = 1.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    if (snapshot.mode == AppMode.EXPLORE) {
        when (region.id) {
            "mines" -> for (i in 0 until 6) px(30f + i * 72f, H - 78f, 12f, 40f, Color(0xFFA855F7))
            "volcan" -> {
                px(170f, H - 95f, 90f, 60f, Color(0xFF450A0A))
                px(195f, H - 95f, 40f, 12f, Color(0xFFF97316))
            }
            "atlantis" -> for (i in 0 until 4) px(55f + i * 105f, H - 95f, 14f, 60f, Color(0xFF93C5FD))
        }
    }

    // Swaying kelp
    data class Kelp(val x: Float, val h: Float, val c1: Color, val c2: Color, val ph: Float)
    listOf(
        Kelp(26f, 50f, Color(0xFF16A34A), Color(0xFF4ADE80), 0f),
        Kelp(40f, 34f, Color(0xFF15803D), Color(0xFF22C55E), 1.4f),
        Kelp(392f, 54f, Color(0xFF0D9488), Color(0xFF2DD4BF), 2.2f),
        Kelp(412f, 38f, Color(0xFF16A34A), Color(0xFF86EFAC), 0.7f),
    ).forEach { k ->
        val sw = sin(t * 0.045f + k.ph) * 2.5f
        var s = 0f
        while (s < k.h) {
            val o = (s / k.h) * sw
            px(k.x + o, H - 36f - s, 4.5f, 4f, k.c1)
            px(k.x + o + 1f, H - 36f - s, 2f, 3f, k.c2)
            s += 4f
        }
    }
}

private fun DrawScope.drawStarShape(center: Offset, outerR: Float, innerR: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawDecor(item: PlacedDecor, tick: Int) {
    val d = GameCatalog.getDecor(item.id)
    val c1 = parseHexColor(d.c1Hex)
    val c2 = parseHexColor(d.c2Hex)
    val x = item.x
    val y = item.y
    when (d.shape) {
        "coral" -> {
            drawRoundRect(c1, Offset(x - 7f, y - 12f), Size(5f, 14f), CornerRadius(2.5f, 2.5f))
            drawRoundRect(c2, Offset(x - 10f, y - 16f), Size(5f, 7f), CornerRadius(2.5f, 2.5f))
            drawRoundRect(c2, Offset(x, y - 15f), Size(5f, 17f), CornerRadius(2.5f, 2.5f))
            drawRoundRect(c1, Offset(x + 5f, y - 10f), Size(4f, 12f), CornerRadius(2f, 2f))
        }
        "tree" -> {
            px(x - 2f, y - 18f, 4f, 20f, Color(0xFF783F2A))
            drawOval(c1, Offset(x - 13f, y - 30f), Size(26f, 15f))
            drawOval(c2, Offset(x - 9f, y - 34f), Size(18f, 9f))
            val drift = ((tick * 0.25f) % 16f)
            drawCircle(c2, 1.2f, Offset(x - 6f + sin(tick * 0.08f) * 3f, y - 22f + drift))
        }
        "castle" -> {
            px(x - 13f, y - 24f, 26f, 26f, c1)
            px(x - 15f, y - 28f, 7f, 30f, c1)
            px(x + 8f, y - 28f, 7f, 30f, c1)
            px(x - 15f, y - 32f, 7f, 4f, c2)
            px(x + 8f, y - 32f, 7f, 4f, c2)
            px(x - 4f, y - 11f, 8f, 13f, Color(0xFF334155))
        }
        "crystal" -> {
            px(x - 4f, y - 17f, 8f, 19f, c1)
            px(x - 2f, y - 21f, 4f, 5f, c2)
            px(x + 4f, y - 11f, 5f, 13f, c1)
            px(x - 9f, y - 9f, 5f, 11f, c2)
        }
        "lantern" -> {
            px(x - 1f, y - 24f, 2f, 26f, Color(0xFF475569))
            drawRoundRect(c1, Offset(x - 6f, y - 22f), Size(12f, 10f), CornerRadius(4f, 4f))
            drawRoundRect(c2, Offset(x - 4f, y - 20f), Size(8f, 6f), CornerRadius(3f, 3f))
        }
        "chest" -> {
            drawRoundRect(c1, Offset(x - 10f, y - 13f), Size(20f, 14f), CornerRadius(3f, 3f))
            px(x - 2f, y - 10f, 4f, 4f, c2)
        }
        "pillar" -> {
            px(x - 4f, y - 26f, 8f, 28f, c1)
            px(x - 6f, y - 28f, 12f, 3f, c2)
            px(x - 6f, y - 2f, 12f, 4f, c2)
        }
        "mush" -> {
            px(x - 2f, y - 10f, 4f, 12f, Color(0xFFFEF3C7))
            drawOval(c1, Offset(x - 9f, y - 18f), Size(18f, 10f))
            drawCircle(c2, 1.8f, Offset(x - 4f, y - 14f))
            drawCircle(c2, 1.6f, Offset(x + 3.5f, y - 13f))
        }
        "shell" -> {
            drawOval(c1, Offset(x - 9f, y - 9f), Size(18f, 11f))
            drawOval(c2, Offset(x - 6f, y - 12f), Size(12f, 6f))
            drawCircle(Color.White, 2.2f, Offset(x, y - 5f))
        }
        "anchor" -> {
            px(x - 1f, y - 20f, 3f, 20f, c1)
            px(x - 7f, y - 16f, 15f, 2f, c1)
            px(x - 6f, y - 5f, 13f, 4f, c2)
        }
        else -> {
            px(x - 6f, y - 6f, 12f, 8f, Color(0xFF94A3B8))
            drawOval(c1, Offset(x - 6f, y - 18f), Size(12f, 12f))
            drawOval(c2, Offset(x - 3.5f, y - 21f), Size(7f, 4f))
        }
    }
}

private fun DrawScope.drawAccessory(accId: String, ox: Float, oy: Float) {
    val a = GameCatalog.getAc(accId)
    if (a.kind == "none") return
    val c1 = parseHexColor(a.c1Hex)
    val c2 = parseHexColor(a.c2Hex)
    when (a.kind) {
        "crown" -> {
            val crownPath = Path().apply {
                moveTo(ox - 5.5f, oy - 7.5f)
                lineTo(ox - 6.5f, oy - 13f)
                lineTo(ox - 2.5f, oy - 10f)
                lineTo(ox, oy - 14.5f)
                lineTo(ox + 2.5f, oy - 10f)
                lineTo(ox + 6.5f, oy - 13f)
                lineTo(ox + 5.5f, oy - 7.5f)
                close()
            }
            drawPath(crownPath, c1)
            drawPath(crownPath, c2, style = Stroke(0.9f, join = StrokeJoin.Round))
            drawCircle(Color.White, 1f, Offset(ox, oy - 10.5f))
        }
        "bow" -> {
            drawOval(c1, Offset(ox - 6f, oy - 11.5f), Size(5f, 4f))
            drawOval(c1, Offset(ox + 1f, oy - 11.5f), Size(5f, 4f))
            drawCircle(c2, 1.8f, Offset(ox, oy - 9.5f))
        }
        "glasses" -> {
            drawRoundRect(c1, Offset(ox - 5.5f, oy - 2.5f), Size(4.6f, 3.6f), CornerRadius(1.2f, 1.2f))
            drawRoundRect(c1, Offset(ox + 1.2f, oy - 2.5f), Size(4.6f, 3.6f), CornerRadius(1.2f, 1.2f))
            drawLine(c2, Offset(ox - 0.9f, oy - 0.8f), Offset(ox + 1.2f, oy - 0.8f), strokeWidth = 1f)
        }
        "flower" -> {
            for (i in 0 until 5) {
                val ang = i * (2f * PI.toFloat() / 5f)
                drawCircle(c1, 1.8f, Offset(ox - 5f + cos(ang) * 2.1f, oy - 9.5f + sin(ang) * 2.1f))
            }
            drawCircle(c2, 1.5f, Offset(ox - 5f, oy - 9.5f))
        }
        "hat" -> {
            drawOval(c2, Offset(ox - 7f, oy - 10.5f), Size(14f, 4f))
            drawRoundRect(c1, Offset(ox - 4.5f, oy - 15.5f), Size(9f, 6.5f), CornerRadius(3f, 3f))
        }
        "halo" -> {
            drawOval(c1, Offset(ox - 6f, oy - 15f), Size(12f, 3.5f), style = Stroke(1.5f))
            drawOval(c2, Offset(ox - 5f, oy - 14.5f), Size(10f, 2.5f), style = Stroke(0.6f))
        }
        "phones" -> {
            drawArc(
                color = c2,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(ox - 8f, oy - 10f),
                size = Size(16f, 14f),
                style = Stroke(1.5f),
            )
            drawRoundRect(c1, Offset(ox - 9.5f, oy - 4f), Size(3.2f, 6f), CornerRadius(1.5f, 1.5f))
            drawRoundRect(c1, Offset(ox + 6.3f, oy - 4f), Size(3.2f, 6f), CornerRadius(1.5f, 1.5f))
        }
    }
}

/**
 * Cute rounded chubby axolotl matching the attached character art with a subtle ~5% pixel charm.
 */
private fun DrawScope.drawAxolotl(a: AxolotlPet, t: Float, scaleFactor: Float = 1f) {
    val s = GameCatalog.getSp(a.speciesId)
    val bob = sin(t * 0.065f + a.phase) * 1.6f
    val x = a.x + if (a.sick) sin(t * 0.65f) * 0.7f else 0f
    val y = a.y + bob

    val bodyCol: Color
    val bellyCol: Color
    val gillCol: Color
    val outCol: Color
    if (s.rainbow) {
        val h = t * 2.4f + a.phase * 50f
        bodyCol = hslColor(h, 0.85f, 0.76f)
        bellyCol = hslColor(h + 30f, 0.92f, 0.90f)
        gillCol = hslColor(h + 145f, 0.90f, 0.60f)
        outCol = hslColor(h + 260f, 0.52f, 0.30f)
    } else {
        bodyCol = parseHexColor(s.bodyHex)
        bellyCol = parseHexColor(s.bellyHex)
        gillCol = parseHexColor(s.gillsHex)
        outCol = lerpColor(parseHexColor(s.outlineHex), bodyCol, 0.14f)
    }
    val eyeCol = parseHexColor(s.eyeHex)
    val finCol = lerpColor(gillCol, bellyCol, 0.42f).copy(alpha = 0.82f)
    val rotDeg = (if (a.spinAngle != 0f) a.spinAngle else a.tilt) * (180f / PI.toFloat())
    val dirScale = if (a.dir < 0) -1f else 1f
    val happy = a.petHeat > 0 || a.moodEmoji == "☺️" || a.moodEmoji == "🥰" || a.moodEmoji == "💖"
    val sad = a.sick || a.health < 55f || a.hunger < 30f || a.moodEmoji == "😢" || a.moodEmoji == "💀"
    val sleeping = a.action == "sleep"

    translate(left = x, top = y) {
        rotate(degrees = rotDeg, pivot = Offset.Zero) {
            scale(
                scaleX = dirScale * scaleFactor * (1f + a.squish * 0.28f),
                scaleY = scaleFactor * (1f - a.squish * 0.24f),
                pivot = Offset.Zero,
            ) {
                val wag = sin(t * 0.13f + a.phase) * 2.2f
                val step = if (sleeping) 0f else sin(t * 0.16f + a.phase) * 1.4f
                val gillWiggle = sin(t * 0.10f + a.phase) * 1.0f

                // 1. Graceful curved tail with translucent wavy fin
                val tailPath = Path().apply {
                    moveTo(-7f, -4.5f)
                    cubicTo(-15f, -7.5f + wag * 0.5f, -21f, -2.5f + wag, -24.5f, 0f + wag)
                    cubicTo(-20f, 5.5f + wag, -13f, 6.5f + wag * 0.4f, -6f, 4.5f)
                    close()
                }
                drawPath(tailPath, color = finCol)
                val tailCore = Path().apply {
                    moveTo(-6f, -2.5f)
                    cubicTo(-14f, -3.5f + wag * 0.5f, -19.5f, -0.5f + wag, -22.5f, 0.2f + wag)
                    cubicTo(-18.5f, 3.2f + wag, -12.5f, 4f + wag * 0.4f, -6f, 3f)
                    close()
                }
                drawPath(tailCore, color = bodyCol)
                drawPath(tailPath, color = outCol.copy(alpha = 0.65f), style = Stroke(0.9f, join = StrokeJoin.Round))

                // 2. Back little rounded leg
                drawRoundRect(
                    color = lerpColor(bodyCol, outCol, 0.15f),
                    topLeft = Offset(-7.5f, 3.2f - step * 0.5f),
                    size = Size(4.6f, 6.2f),
                    cornerRadius = CornerRadius(2.4f, 2.4f),
                )

                // 3. Plump rounded body capsule
                drawOval(
                    brush = Brush.verticalGradient(listOf(bodyCol, bodyCol, lerpColor(bodyCol, outCol, 0.12f))),
                    topLeft = Offset(-10.5f, -6.5f),
                    size = Size(20f, 13.5f),
                )
                // Soft pale belly
                drawOval(
                    color = bellyCol.copy(alpha = 0.85f),
                    topLeft = Offset(-8.2f, -0.4f),
                    size = Size(14.5f, 6.6f),
                )
                drawOval(
                    color = outCol.copy(alpha = 0.7f),
                    topLeft = Offset(-10.5f, -6.5f),
                    size = Size(20f, 13.5f),
                    style = Stroke(0.95f),
                )

                // Front cute stubby rounded flipper/leg
                drawRoundRect(
                    color = bodyCol,
                    topLeft = Offset(-1.2f, 3.5f + step * 0.6f),
                    size = Size(4.5f, 6.0f),
                    cornerRadius = CornerRadius(2.3f, 2.3f),
                )
                drawRoundRect(
                    color = outCol.copy(alpha = 0.65f),
                    topLeft = Offset(-1.2f, 3.5f + step * 0.6f),
                    size = Size(4.5f, 6.0f),
                    cornerRadius = CornerRadius(2.3f, 2.3f),
                    style = Stroke(0.8f),
                )

                // 4. Big feathery gills behind head (left side of head)
                drawFeatheryGill(Offset(0.5f, -6.8f), Offset(-7.2f, -11.5f + gillWiggle), gillCol, outCol, flip = false)
                drawFeatheryGill(Offset(-0.5f, -2.5f), Offset(-8.8f, -3.2f - gillWiggle * 0.5f), gillCol, outCol, flip = false)
                drawFeatheryGill(Offset(0.5f, 1.5f), Offset(-7.0f, 4.8f - gillWiggle), gillCol, outCol, flip = false)

                // Right side feathery gills peeking past cheek
                drawFeatheryGill(Offset(14.5f, -6.8f), Offset(21.2f, -10.8f + gillWiggle), gillCol, outCol, flip = true)
                drawFeatheryGill(Offset(15.2f, -2.5f), Offset(22.2f, -2.5f - gillWiggle * 0.5f), gillCol, outCol, flip = true)
                drawFeatheryGill(Offset(14.2f, 1.5f), Offset(20.6f, 4.6f - gillWiggle), gillCol, outCol, flip = true)

                // 5. Big adorable rounded head
                drawOval(
                    brush = Brush.verticalGradient(listOf(bellyCol.copy(alpha = 0.92f), bodyCol, bodyCol)),
                    topLeft = Offset(-0.5f, -10.8f),
                    size = Size(18f, 15.8f),
                )
                drawOval(
                    color = outCol.copy(alpha = 0.78f),
                    topLeft = Offset(-0.5f, -10.8f),
                    size = Size(18f, 15.8f),
                    style = Stroke(1.0f),
                )
                // Tiny subtle 5% pixel shimmer highlight on forehead
                px(4.5f, -8.5f, 2f, 1.3f, Color(0x88FFFFFF))
                px(6.5f, -9f, 1.2f, 1f, Color(0x66FFFFFF))

                // Soft rosy blush cheeks
                drawOval(
                    color = gillCol.copy(alpha = 0.48f),
                    topLeft = Offset(2.0f, -0.8f),
                    size = Size(3.6f, 2.1f),
                )
                drawOval(
                    color = gillCol.copy(alpha = 0.48f),
                    topLeft = Offset(12.2f, -0.8f),
                    size = Size(3.6f, 2.1f),
                )

                // 6. Expressive eyes & mouth matching reference art
                val leftEye = Offset(5.2f, -3.4f)
                val rightEye = Offset(12.6f, -3.4f)
                when {
                    sleeping -> {
                        drawArc(eyeCol, 15f, 150f, false, Offset(leftEye.x - 2f, leftEye.y - 1f), Size(4f, 2.8f), style = Stroke(1.1f, cap = StrokeCap.Round))
                        drawArc(eyeCol, 15f, 150f, false, Offset(rightEye.x - 2f, rightEye.y - 1f), Size(4f, 2.8f), style = Stroke(1.1f, cap = StrokeCap.Round))
                        drawArc(eyeCol, 20f, 140f, false, Offset(7.2f, -0.2f), Size(3.4f, 2f), style = Stroke(0.95f, cap = StrokeCap.Round))
                    }
                    happy -> {
                        // Joyful curved happy eyes ^ ^
                        drawArc(eyeCol, 195f, 150f, false, Offset(leftEye.x - 2.1f, leftEye.y - 1.3f), Size(4.2f, 3.2f), style = Stroke(1.2f, cap = StrokeCap.Round))
                        drawArc(eyeCol, 195f, 150f, false, Offset(rightEye.x - 2.1f, rightEye.y - 1.3f), Size(4.2f, 3.2f), style = Stroke(1.2f, cap = StrokeCap.Round))
                        // Cute open happy smile
                        drawArc(Color(0xFF7B1C42), 0f, 180f, true, Offset(6.5f, -1.0f), Size(5f, 4.2f))
                        drawOval(Color(0xFFFF8FAB), Offset(7.6f, 1.3f), Size(2.8f, 1.6f))
                    }
                    sad -> {
                        // Big glossy sad eyes + teardrop
                        drawOval(eyeCol, Offset(leftEye.x - 1.9f, leftEye.y - 2.2f), Size(3.8f, 4.4f))
                        drawCircle(Color.White, 0.9f, Offset(leftEye.x - 0.6f, leftEye.y - 0.8f))
                        drawOval(eyeCol, Offset(rightEye.x - 1.9f, rightEye.y - 2.2f), Size(3.8f, 4.4f))
                        drawCircle(Color.White, 0.9f, Offset(rightEye.x - 0.6f, rightEye.y - 0.8f))
                        // Tear
                        drawOval(Color(0xFF60A5FA), Offset(leftEye.x - 2.4f, leftEye.y + 1.8f), Size(1.9f, 2.8f))
                        // Sad little frown
                        drawArc(eyeCol, 200f, 140f, false, Offset(6.8f, 0.7f), Size(4.2f, 2.5f), style = Stroke(1.0f, cap = StrokeCap.Round))
                    }
                    a.blink > 0 -> {
                        drawLine(eyeCol, Offset(leftEye.x - 1.8f, leftEye.y), Offset(leftEye.x + 1.8f, leftEye.y), 1.15f, cap = StrokeCap.Round)
                        drawLine(eyeCol, Offset(rightEye.x - 1.8f, rightEye.y), Offset(rightEye.x + 1.8f, rightEye.y), 1.15f, cap = StrokeCap.Round)
                        drawArc(eyeCol, 15f, 150f, false, Offset(7.0f, -0.4f), Size(4.0f, 2.3f), style = Stroke(0.95f, cap = StrokeCap.Round))
                    }
                    else -> {
                        // Big glossy cute eyes with double sparkle highlights
                        drawOval(eyeCol, Offset(leftEye.x - 2.0f, leftEye.y - 2.3f), Size(4.0f, 4.6f))
                        drawCircle(Color.White, 1.05f, Offset(leftEye.x - 0.6f, leftEye.y - 0.8f))
                        drawCircle(Color(0xBBFFFFFF), 0.45f, Offset(leftEye.x + 0.7f, leftEye.y + 0.8f))

                        drawOval(eyeCol, Offset(rightEye.x - 2.0f, rightEye.y - 2.3f), Size(4.0f, 4.6f))
                        drawCircle(Color.White, 1.05f, Offset(rightEye.x - 0.6f, rightEye.y - 0.8f))
                        drawCircle(Color(0xBBFFFFFF), 0.45f, Offset(rightEye.x + 0.7f, rightEye.y + 0.8f))

                        // Sweet little smile
                        drawArc(eyeCol, 15f, 150f, false, Offset(6.7f, -0.4f), Size(4.6f, 2.6f), style = Stroke(1.0f, cap = StrokeCap.Round))
                    }
                }

                // 7. Equipped accessory
                drawAccessory(a.accessory, 8.6f, -3.5f)

                // Shimmer sparkle for rare/epic/exclusive species
                if (s.sparkle && ((t.toInt() / 12 + a.uid.toInt()) % 3 == 0)) {
                    val sx = sin(t * 0.11f + a.phase) * 14f + 4f
                    val sy = -13f + sin(t * 0.09f + a.phase * 1.7f) * 2.5f
                    drawStarShape(Offset(sx, sy), outerR = 2.6f, innerR = 1.0f, color = Color(0xFFFEF08A))
                }
            }
        }
    }
}

private fun DrawScope.drawFeatheryGill(
    start: Offset,
    end: Offset,
    gillCol: Color,
    outCol: Color,
    flip: Boolean,
) {
    // Soft feather halo behind stem
    val midX = (start.x + end.x) * 0.5f
    val midY = (start.y + end.y) * 0.5f
    drawLine(
        color = lerpColor(gillCol, Color.White, 0.25f).copy(alpha = 0.85f),
        start = start,
        end = end,
        strokeWidth = 4.2f,
        cap = StrokeCap.Round,
    )
    // Cute little feathery fronds along the gill
    val offX = if (flip) 1.6f else -1.6f
    drawCircle(gillCol, radius = 2.1f, center = Offset(midX + offX * 0.4f, midY - 1.6f))
    drawCircle(gillCol, radius = 1.9f, center = Offset(end.x, end.y))
    drawCircle(gillCol, radius = 1.7f, center = Offset(midX + offX * 0.6f, midY + 1.4f))
    // Inner crisp stem
    drawLine(
        color = gillCol,
        start = start,
        end = end,
        strokeWidth = 2.6f,
        cap = StrokeCap.Round,
    )
    // Subtle dark outline tip accent for ~5% pixel charm
    drawCircle(outCol.copy(alpha = 0.35f), radius = 1.0f, center = Offset(end.x, end.y))
}

/**
 * Shared drawing helper for AxolotlPortrait and AxolotlFaceIcon (replaces lizard emoji everywhere).
 */
private fun DrawScope.drawAxolotlFaceOnly(
    speciesId: String,
    accessoryId: String = "none",
) {
    val s = GameCatalog.getSp(speciesId)
    val body = parseHexColor(s.bodyHex)
    val belly = parseHexColor(s.bellyHex)
    val gill = parseHexColor(s.gillsHex)
    val out = lerpColor(parseHexColor(s.outlineHex), body, 0.14f)
    val eye = parseHexColor(s.eyeHex)

    // Left feathery gills
    drawFeatheryGill(Offset(9.5f, 15.5f), Offset(2.8f, 10.5f), gill, out, flip = false)
    drawFeatheryGill(Offset(8.5f, 19.5f), Offset(1.8f, 19.2f), gill, out, flip = false)
    drawFeatheryGill(Offset(9.8f, 23.5f), Offset(3.4f, 27.5f), gill, out, flip = false)
    // Right feathery gills
    drawFeatheryGill(Offset(26.5f, 15.5f), Offset(33.2f, 10.5f), gill, out, flip = true)
    drawFeatheryGill(Offset(27.5f, 19.5f), Offset(34.2f, 19.2f), gill, out, flip = true)
    drawFeatheryGill(Offset(26.2f, 23.5f), Offset(32.6f, 27.5f), gill, out, flip = true)

    // Rounded cute head
    drawOval(
        brush = Brush.verticalGradient(listOf(belly.copy(alpha = 0.9f), body, body)),
        topLeft = Offset(7.5f, 9.5f),
        size = Size(21f, 18.5f),
    )
    drawOval(
        color = out.copy(alpha = 0.78f),
        topLeft = Offset(7.5f, 9.5f),
        size = Size(21f, 18.5f),
        style = Stroke(1.3f),
    )
    // Rosy cheeks
    drawOval(gill.copy(alpha = 0.45f), Offset(9.5f, 20.5f), Size(4.2f, 2.5f))
    drawOval(gill.copy(alpha = 0.45f), Offset(22.3f, 20.5f), Size(4.2f, 2.5f))
    // Big glossy eyes
    drawOval(eye, Offset(11.6f, 15.5f), Size(4.2f, 4.8f))
    drawCircle(Color.White, 1.15f, Offset(13.0f, 17.0f))
    drawOval(eye, Offset(20.2f, 15.5f), Size(4.2f, 4.8f))
    drawCircle(Color.White, 1.15f, Offset(21.6f, 17.0f))
    // Sweet wide smile
    drawArc(eye, 15f, 150f, false, Offset(15.2f, 20.5f), Size(5.6f, 3.2f), style = Stroke(1.2f, cap = StrokeCap.Round))
    // Tiny forehead highlight
    px(13.5f, 11.2f, 2.2f, 1.3f, Color(0x88FFFFFF))

    if (accessoryId != "none") {
        drawAccessory(accessoryId, 18f, 17f)
    }
}

@Composable
fun AxolotlPortrait(
    speciesId: String,
    accessoryId: String = "none",
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF28559A), Color(0xFF1A3163)))
            )
            .border(1.5.dp, Color(0x70FFFFFF), RoundedCornerShape(10.dp))
    ) {
        val s = minOf(this.size.width, this.size.height) / 36f
        scale(s, s, Offset.Zero) {
            drawAxolotlFaceOnly(speciesId, accessoryId)
        }
    }
}

/**
 * Compact borderless adorable axolotl face icon to replace lizard emojis across buttons, titles, and lists.
 */
@Composable
fun AxolotlFaceIcon(
    speciesId: String = "lulu",
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val s = minOf(this.size.width, this.size.height) / 36f
        scale(s, s, Offset.Zero) {
            drawAxolotlFaceOnly(speciesId, "none")
        }
    }
}
