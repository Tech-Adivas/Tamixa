package com.tamixa.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Layered vector icons for the Twilight quick-access tiles. Each icon is drawn from separate parts (book + turning
 * page, cap + tassel, target + arrow, headphones + waveform bars, trophy + sparkle, four squares) so the parts can
 * move on their own. [t] is the tap animation progress, 0 = resting, 1 = finished (back to resting).
 */
enum class QuickIcon(val durationMs: Int) {
    Stories(450), Learn(350), Quizzes(400), Audio(500), Progress(400), More(350),
}

@Composable
internal fun QuickIconArt(icon: QuickIcon, t: Float, modifier: Modifier) {
    Canvas(modifier) {
        when (icon) {
            QuickIcon.Stories -> drawBook(t)
            QuickIcon.Learn -> drawCap(t)
            QuickIcon.Quizzes -> drawTarget(t)
            QuickIcon.Audio -> drawHeadphones(t)
            QuickIcon.Progress -> drawTrophy(t)
            QuickIcon.More -> drawGrid(t)
        }
    }
}

// ---------- shared ----------

private val GoldLight = Color(0xFFFFE9A8)
private val Gold = Color(0xFFFFC94A)
private val GoldDeep = Color(0xFFC8851A)
private val Shade = Color.Black.copy(alpha = 0.28f)
private val ShadeBrush = SolidColor(Shade)

private fun goldBrush(top: Float, bottom: Float) = Brush.verticalGradient(listOf(GoldLight, Gold, GoldDeep), startY = top, endY = bottom)

/** 0 → 1 → 0 over the animation (the "out and back" of most icons). */
private fun bump(t: Float): Float = sin(PI * t.coerceIn(0f, 1f)).toFloat()

/** Progress of a sub-step that runs from [start] to [end] of the animation, clamped to 0..1. */
private fun phase(t: Float, start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)

/** Draws [block] twice: a soft dark copy a little lower (depth), then the real one. */
private inline fun DrawScope.withDepth(block: DrawScope.(shadow: Boolean) -> Unit) {
    translate(top = 1.6f * density) { block(true) }
    block(false)
}

// ---------- Stories: open book, the right page turns to the left ----------

private fun DrawScope.drawBook(t: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val top = h * 0.16f
    val bottom = h * 0.86f
    val half = min(w * 0.42f, h * 0.78f)
    // Cover opens a little wider in the first half of the turn.
    val open = 1f + 0.08f * bump(t)
    withDepth { shadow ->
        fun page(dir: Float, lift: Float): Path = Path().apply {
            moveTo(cx, top + h * 0.06f)
            cubicTo(cx + dir * half * 0.35f, top - lift, cx + dir * half * 0.75f, top - lift, cx + dir * half * open, top + h * 0.02f)
            lineTo(cx + dir * half * open, bottom - h * 0.06f)
            cubicTo(cx + dir * half * 0.7f, bottom - h * 0.1f, cx + dir * half * 0.3f, bottom - h * 0.1f, cx, bottom)
            close()
        }
        // Covers (deeper gold) under the pages.
        val cover = Path().apply {
            addPath(page(-1f, 0f)); addPath(page(1f, 0f))
        }
        translate(top = h * 0.05f) { drawPath(cover, if (shadow) Shade else Color(0xFFB8741A)) }
        drawPath(page(-1f, h * 0.06f), if (shadow) ShadeBrush else goldBrush(top, bottom))
        drawPath(page(1f, h * 0.06f), if (shadow) ShadeBrush else goldBrush(top, bottom))
        if (!shadow) {
            // Text lines on the resting pages.
            for (i in 0..2) {
                val y = top + h * (0.22f + i * 0.14f)
                drawLine(GoldDeep.copy(alpha = 0.55f), Offset(cx - half * 0.75f, y), Offset(cx - half * 0.2f, y + h * 0.02f), strokeWidth = 1.4f * density)
                drawLine(GoldDeep.copy(alpha = 0.55f), Offset(cx + half * 0.2f, y + h * 0.02f), Offset(cx + half * 0.75f, y), strokeWidth = 1.4f * density)
            }
        }
    }
    // The turning page: rotates around the spine from right (angle 0) to left (angle π).
    val turn = phase(t, 0.1f, 0.85f)
    if (turn > 0f && turn < 1f) {
        val angle = PI * turn
        val edgeX = cx + half * cos(angle).toFloat()
        val lift = h * 0.18f * sin(angle).toFloat()
        val page = Path().apply {
            moveTo(cx, top + h * 0.06f)
            quadraticTo((cx + edgeX) / 2, top - lift, edgeX, top + h * 0.02f - lift * 0.4f)
            lineTo(edgeX, bottom - h * 0.06f - lift * 0.4f)
            quadraticTo((cx + edgeX) / 2, bottom - h * 0.1f - lift, cx, bottom)
            close()
        }
        // Back of the page is a touch darker as it passes the spine.
        drawPath(page, if (cos(angle) < 0) Color(0xFFFFD877) else Color(0xFFFFF1C7))
        drawPath(page, GoldDeep.copy(alpha = 0.6f), style = Stroke(1.2f * density))
    }
    // Spine.
    drawLine(GoldDeep, Offset(cx, top + h * 0.06f), Offset(cx, bottom), strokeWidth = 1.6f * density)
}

// ---------- Learn: graduation cap lifts and tilts, tassel swings ----------

private fun DrawScope.drawCap(t: Float) {
    val w = size.width
    val h = size.height
    val b = bump(t)
    val lift = -6f * density * b
    val tilt = -5f * b
    translate(top = lift) {
        rotate(tilt, pivot = Offset(w / 2, h / 2)) {
            val cx = w / 2
            val boardY = h * 0.36f
            val bw = min(w * 0.46f, h * 0.9f)
            val bh = bw * 0.36f
            withDepth { shadow ->
                // Skull cap under the board.
                val cap = Path().apply {
                    moveTo(cx - bw * 0.55f, boardY + bh * 0.2f)
                    lineTo(cx - bw * 0.5f, boardY + bh * 1.35f)
                    quadraticTo(cx, boardY + bh * 1.85f, cx + bw * 0.5f, boardY + bh * 1.35f)
                    lineTo(cx + bw * 0.55f, boardY + bh * 0.2f)
                    close()
                }
                drawPath(cap, if (shadow) ShadeBrush else Brush.verticalGradient(listOf(Color(0xFF1E5BB8), Color(0xFF0E3478)), boardY, boardY + bh * 1.8f))
                // Board (diamond seen in perspective).
                val board = Path().apply {
                    moveTo(cx, boardY - bh)
                    lineTo(cx + bw, boardY)
                    lineTo(cx, boardY + bh)
                    lineTo(cx - bw, boardY)
                    close()
                }
                drawPath(board, if (shadow) ShadeBrush else Brush.verticalGradient(listOf(Color(0xFF7CD9FF), Color(0xFF2F8FE0), Color(0xFF1B5FB5)), boardY - bh, boardY + bh))
            }
            // Button + tassel: swings like a pendulum, fading out as the cap settles.
            val swing = (22f * sin(2 * PI * t) * (1f - t)).toFloat()
            drawCircle(Gold, radius = 2.4f * density, center = Offset(cx, boardY))
            rotate(swing, pivot = Offset(cx + bw * 0.62f, boardY + bh * 0.2f)) {
                val ax = cx + bw * 0.62f
                val ay = boardY + bh * 0.2f
                drawLine(Gold, Offset(cx, boardY), Offset(ax, ay), strokeWidth = 1.6f * density)
                drawLine(Gold, Offset(ax, ay), Offset(ax, ay + bh * 1.6f), strokeWidth = 1.8f * density)
                drawRoundRect(goldBrush(ay + bh * 1.4f, ay + bh * 2.3f), topLeft = Offset(ax - 2.6f * density, ay + bh * 1.4f), size = Size(5.2f * density, bh * 0.9f), cornerRadius = CornerRadius(2f * density))
            }
        }
    }
}

// ---------- Quizzes: arrow flies into the bullseye, target pops ----------

private fun DrawScope.drawTarget(t: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.46f, h * 0.54f)
    val r = min(w, h) * 0.4f
    // At rest the arrow sits in the bullseye; on tap it jumps back outside, then flies in.
    val hit = if (t <= 0f || t >= 1f) 1f else phase(t, 0.12f, 0.55f)
    val pop = 1f + 0.08f * bump(phase(t, 0.5f, 1f))
    scale(pop, pivot = c) {
        withDepth { shadow ->
            val rings = listOf(Gold, Color(0xFF7B3FC4), Gold, Color(0xFF7B3FC4), GoldLight)
            rings.forEachIndexed { i, col ->
                drawCircle(if (shadow) Shade else col, radius = r * (1f - i * 0.2f), center = c)
            }
        }
    }
    // Arrow: starts outside the target (top right) and slides along its line into the centre.
    val start = Offset(c.x + r * 1.0f, c.y - r * 1.0f)
    val tipFromStart = Offset(start.x + (c.x - start.x) * easeOut(hit), start.y + (c.y - start.y) * easeOut(hit))
    val dir = Offset(c.x - start.x, c.y - start.y).let { val len = kotlin.math.sqrt(it.x * it.x + it.y * it.y); Offset(it.x / len, it.y / len) }
    val tail = Offset(tipFromStart.x - dir.x * r * 0.95f, tipFromStart.y - dir.y * r * 0.95f)
    drawLine(Color(0xFF5A2D0C), tail, tipFromStart, strokeWidth = 2.6f * density, cap = StrokeCap.Round)
    drawLine(GoldLight, tail, tipFromStart, strokeWidth = 1.3f * density, cap = StrokeCap.Round)
    // Feathers at the tail.
    val n = Offset(-dir.y, dir.x)
    for (k in 0..1) {
        val base = Offset(tail.x + dir.x * k * 4f * density, tail.y + dir.y * k * 4f * density)
        drawLine(Color(0xFFFF8A3D), base, Offset(base.x - dir.x * 5f * density + n.x * 4f * density, base.y - dir.y * 5f * density + n.y * 4f * density), strokeWidth = 2f * density, cap = StrokeCap.Round)
        drawLine(Color(0xFFFF8A3D), base, Offset(base.x - dir.x * 5f * density - n.x * 4f * density, base.y - dir.y * 5f * density - n.y * 4f * density), strokeWidth = 2f * density, cap = StrokeCap.Round)
    }
}

private fun easeOut(x: Float): Float = 1f - (1f - x) * (1f - x)

// ---------- Audio: headphones stay still, five waveform bars bounce ----------

private fun DrawScope.drawHeadphones(t: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val r = min(w * 0.36f, h * 0.62f)
    val top = h * 0.12f
    withDepth { shadow ->
        val band = if (shadow) Shade else Color(0xFF9EE7F5)
        drawArc(band, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - r, top), size = Size(r * 2, r * 2), style = Stroke(3.6f * density, cap = StrokeCap.Round))
        val cupW = r * 0.36f
        val cupH = r * 0.78f
        val cupY = top + r * 0.85f
        val cup = if (shadow) Shade else Color(0xFF39C6DE)
        drawRoundRect(cup, topLeft = Offset(cx - r - cupW * 0.35f, cupY), size = Size(cupW, cupH), cornerRadius = CornerRadius(cupW * 0.45f))
        drawRoundRect(cup, topLeft = Offset(cx + r - cupW * 0.65f, cupY), size = Size(cupW, cupH), cornerRadius = CornerRadius(cupW * 0.45f))
    }
    // Waveform: 5 bars, each on its own phase, rising and falling with the animation.
    val env = bump(t)
    val rest = listOf(0.25f, 0.45f, 0.6f, 0.45f, 0.25f)
    val barW = r * 0.13f
    val gap = r * 0.09f
    val total = barW * 5 + gap * 4
    val baseY = top + r * 1.25f
    rest.forEachIndexed { i, base ->
        val wave = (0.5f + 0.5f * sin(2 * PI * (t * 2f + i * 0.21f))).toFloat()
        val hgt = r * (base + env * wave * 0.55f)
        val x = cx - total / 2 + i * (barW + gap)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color.White, Color(0xFF8BE9FF)), baseY - hgt / 2, baseY + hgt / 2),
            topLeft = Offset(x, baseY - hgt / 2),
            size = Size(barW, hgt),
            cornerRadius = CornerRadius(barW / 2),
        )
    }
}

// ---------- Progress: trophy tilts and lifts, a sparkle appears beside it ----------

private fun DrawScope.drawTrophy(t: Float) {
    val w = size.width
    val h = size.height
    val b = bump(t)
    val cx = w / 2
    translate(top = -3f * density * b) {
        rotate(5f * b, pivot = Offset(cx, h * 0.9f)) {
            val cupW = min(w * 0.34f, h * 0.62f)
            val top = h * 0.1f
            val cupH = h * 0.48f
            withDepth { shadow ->
                val fill: Brush = if (shadow) ShadeBrush else goldBrush(top, h * 0.95f)
                // Handles.
                val handle = Stroke(2.6f * density)
                drawArc(if (shadow) Shade else GoldDeep, 90f, 180f, false, Offset(cx - cupW * 0.85f, top + cupH * 0.1f), Size(cupW * 0.55f, cupH * 0.55f), style = handle)
                drawArc(if (shadow) Shade else GoldDeep, -90f, 180f, false, Offset(cx + cupW * 0.3f, top + cupH * 0.1f), Size(cupW * 0.55f, cupH * 0.55f), style = handle)
                // Cup.
                val cup = Path().apply {
                    moveTo(cx - cupW * 0.5f, top)
                    lineTo(cx + cupW * 0.5f, top)
                    cubicTo(cx + cupW * 0.5f, top + cupH * 0.8f, cx + cupW * 0.15f, top + cupH, cx, top + cupH)
                    cubicTo(cx - cupW * 0.15f, top + cupH, cx - cupW * 0.5f, top + cupH * 0.8f, cx - cupW * 0.5f, top)
                    close()
                }
                drawPath(cup, fill)
                // Stem and base.
                drawRect(fill, topLeft = Offset(cx - cupW * 0.08f, top + cupH), size = Size(cupW * 0.16f, h * 0.14f))
                drawRoundRect(fill, topLeft = Offset(cx - cupW * 0.38f, top + cupH + h * 0.13f), size = Size(cupW * 0.76f, h * 0.14f), cornerRadius = CornerRadius(2f * density))
            }
            // Star on the cup.
            drawStar(Offset(cx, top + cupH * 0.42f), cupW * 0.17f, GoldDeep.copy(alpha = 0.8f))
        }
    }
    // Sparkle beside the trophy: grows in and fades out.
    val s = bump(phase(t, 0.25f, 1f))
    if (s > 0.01f) drawSparkle(Offset(cx + w * 0.3f, h * 0.22f), 7f * density * s, Color.White.copy(alpha = s))
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val rr = if (i % 2 == 0) r else r * 0.45f
        val a = -PI / 2 + i * PI / 5
        val x = c.x + rr * cos(a).toFloat()
        val y = c.y + rr * sin(a).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

// ---------- More: four squares spread out, turn a little, come back ----------

private fun DrawScope.drawGrid(t: Float) {
    val w = size.width
    val h = size.height
    val b = bump(t)
    val side = min(w, h) * 0.3f
    val gap = side * 0.22f
    val c = Offset(w / 2, h / 2)
    val spread = 4f * density * b
    val turn = 12f * b
    val colors = listOf(Color(0xFFBFF3F7), Color(0xFF8FE3EC), Color(0xFF8FE3EC), Color(0xFF5CCAD8))
    for (i in 0..3) {
        val sx = if (i % 2 == 0) -1f else 1f
        val sy = if (i < 2) -1f else 1f
        val center = Offset(c.x + sx * (side / 2 + gap / 2 + spread), c.y + sy * (side / 2 + gap / 2 + spread))
        rotate(sx * sy * turn, pivot = center) {
            withDepth { shadow ->
                drawRoundRect(
                    if (shadow) Shade else colors[i],
                    topLeft = Offset(center.x - side / 2, center.y - side / 2),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(side * 0.28f),
                )
            }
        }
    }
}
