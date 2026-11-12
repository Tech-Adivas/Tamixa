package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.tamixa.ui.screen.puzzle.rememberLoop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Pip's accent colours. */
private object PipColors {
    val cyan = Color(0xFF22D3EE)
    val violet = Color(0xFF8B5CF6)
    val leaf = Color(0xFF4ADE80)
    val gold = Color(0xFFFFC857)
    val orange = Color(0xFFFDBA74)
    val coral = Color(0xFFFB7185)
}

/** Pip's twelve character states. */
enum class PipMood { Idle, Happy, Curious, Confused, Thinking, Excited, Teaching, Discovering, Helping, Celebrating, Disappointed, Sleeping }

/**
 * Pip, the little helper robot: dome head with a screen face, glowing antenna, small arms and a hover glow.
 * The face, arms and motion change with [mood]; each mood change gives a short hop so the reaction is visible.
 * Drawn in code (no image assets). Used as the friendly guide in Abacus Speed Maths.
 */
@Composable
internal fun Pip(
    mood: PipMood,
    size: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    contentDescription: String = "Pip the robot",
) {
    val bob = rememberLoop(animate && mood != PipMood.Sleeping, durationMs = 2_400, reverse = true)
    val loop = rememberLoop(animate, durationMs = 1_200)
    val hop = remember { Animatable(0f) }
    LaunchedEffect(mood) {
        if (animate && mood != PipMood.Idle && mood != PipMood.Sleeping) {
            hop.snapTo(0f)
            hop.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            hop.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
        }
    }
    val clickMod = if (onTap != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap)
            .semantics { role = Role.Button; this.contentDescription = contentDescription }
    } else Modifier.semantics { this.contentDescription = contentDescription }
    Canvas(
        modifier.size(size).then(clickMod).graphicsLayer {
            val jump = if (mood == PipMood.Celebrating || mood == PipMood.Excited) 0.16f else 0.08f
            translationY = (-bob.value * 0.04f - hop.value * jump) * size.toPx()
            rotationZ = when (mood) {
                PipMood.Confused, PipMood.Curious -> -6f
                PipMood.Disappointed -> 3f
                else -> 0f
            }
        },
    ) { drawPip(mood, loop.value) }
}

private val pipBody = Color(0xFFE0F2FE)
private val pipShade = Color(0xFF7DD3FC)
private val pipScreen = Color(0xFF0F172A)
private val pipEye = Color(0xFF67E8F9)

private fun DrawScope.drawPip(mood: PipMood, t: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val wave = sin(t * 2 * PI.toFloat())

    // Hover glow.
    drawOval(
        Brush.radialGradient(listOf(PipColors.cyan.copy(alpha = 0.45f), Color.Transparent), Offset(cx, h * 0.93f), w * 0.32f),
        topLeft = Offset(cx - w * 0.3f, h * 0.88f), size = Size(w * 0.6f, h * 0.1f),
    )
    // Arms (behind the body).
    val armUp = when (mood) {
        PipMood.Celebrating, PipMood.Excited -> 1f
        PipMood.Teaching -> 0.6f
        PipMood.Helping, PipMood.Discovering -> 0.3f
        PipMood.Disappointed, PipMood.Sleeping -> -0.3f
        else -> 0f
    }
    val swing = if (mood == PipMood.Celebrating || mood == PipMood.Happy) wave * 0.25f else 0f
    fun arm(side: Float, raise: Float) {
        val shoulder = Offset(cx + side * w * 0.2f, h * 0.6f)
        val angle = (PI / 2 + side * (0.5 - raise * 1.6)).toFloat()
        val hand = Offset(shoulder.x + side * cos(angle).let { kotlin.math.abs(it) } * w * 0.16f, shoulder.y + sin(angle) * h * 0.16f * (if (raise > 0.4f) -1f else 1f))
        drawLine(pipShade, shoulder, hand, strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawCircle(pipBody, w * 0.045f, hand)
    }
    arm(-1f, (if (mood == PipMood.Teaching) 0f else armUp) + swing)
    arm(1f, armUp - swing)

    // Body.
    val bodyTop = h * 0.52f
    drawRoundRect(
        Brush.verticalGradient(listOf(pipBody, pipShade), bodyTop, h * 0.86f),
        topLeft = Offset(cx - w * 0.22f, bodyTop), size = Size(w * 0.44f, h * 0.34f), cornerRadius = CornerRadius(w * 0.14f),
    )
    drawRoundRect(Color.White.copy(alpha = 0.6f), topLeft = Offset(cx - w * 0.16f, bodyTop + h * 0.03f), size = Size(w * 0.18f, h * 0.05f), cornerRadius = CornerRadius(w * 0.05f))
    // Heart light on the chest.
    val heartGlow = if (mood == PipMood.Sleeping) 0.35f else 0.75f + 0.25f * wave
    drawCircle(PipColors.coral.copy(alpha = heartGlow), w * 0.04f, Offset(cx, h * 0.72f))
    // Head.
    val headC = Offset(cx, h * 0.36f)
    val headR = w * 0.25f
    drawCircle(Brush.radialGradient(listOf(Color.White, pipBody, pipShade), Offset(cx - headR * 0.3f, headC.y - headR * 0.4f), headR * 1.5f), headR, headC)
    // Antenna.
    val tip = Offset(cx + w * 0.02f * wave, headC.y - headR - h * 0.1f)
    drawLine(pipShade, Offset(cx, headC.y - headR), tip, strokeWidth = w * 0.025f, cap = StrokeCap.Round)
    val bulb = when (mood) {
        PipMood.Excited, PipMood.Celebrating, PipMood.Discovering -> PipColors.gold
        PipMood.Confused, PipMood.Disappointed -> PipColors.orange
        PipMood.Thinking, PipMood.Teaching -> PipColors.violet
        else -> PipColors.cyan
    }
    drawCircle(bulb.copy(alpha = 0.35f), w * 0.07f, tip)
    drawCircle(bulb, w * 0.035f, tip)

    // Screen face.
    val sw = headR * 1.5f
    val sh = headR * 1.0f
    val sTop = Offset(cx - sw / 2, headC.y - sh * 0.45f)
    drawRoundRect(pipScreen, topLeft = sTop, size = Size(sw, sh), cornerRadius = CornerRadius(sh * 0.45f))
    drawFace(mood, Offset(cx, sTop.y + sh * 0.48f), sw, sh, t)

    // Mood extras around Pip.
    when (mood) {
        PipMood.Thinking -> for (i in 0..2) drawCircle(Color.White.copy(alpha = 0.5f + 0.5f * ((t * 3 + i) % 1f)), w * 0.02f, Offset(cx + w * (0.3f + i * 0.06f), h * (0.2f - i * 0.04f)))
        PipMood.Sleeping -> for (i in 0..2) {
            val zx = cx + w * (0.28f + i * 0.07f)
            val zy = h * (0.22f - i * 0.06f) - ((t + i * 0.3f) % 1f) * h * 0.03f
            val zs = w * (0.035f + i * 0.01f)
            val z = Path().apply { moveTo(zx, zy); lineTo(zx + zs, zy); lineTo(zx, zy + zs); lineTo(zx + zs, zy + zs) }
            drawPath(z, Color.White.copy(alpha = 0.8f), style = Stroke(w * 0.012f))
        }
        PipMood.Celebrating, PipMood.Excited -> for (i in 0 until 6) {
            val a = (i / 6f + t * 0.3f) * 2 * PI.toFloat()
            val r = w * (0.42f + 0.03f * sin(t * 6f + i))
            drawSparkle4(Offset(cx + cos(a) * r, h * 0.42f + sin(a) * r * 0.7f), w * 0.03f, if (i % 2 == 0) PipColors.gold else PipColors.cyan)
        }
        PipMood.Confused -> {
            val q = Offset(cx + w * 0.33f, h * 0.14f)
            drawArc(Color.White, -180f, 270f, false, topLeft = q - Offset(w * 0.04f, w * 0.04f), size = Size(w * 0.08f, w * 0.08f), style = Stroke(w * 0.016f, cap = StrokeCap.Round))
            drawCircle(Color.White, w * 0.012f, q + Offset(0f, w * 0.09f))
        }
        PipMood.Discovering, PipMood.Curious -> { // magnifier
            val m = Offset(cx + w * 0.34f, h * 0.5f)
            drawCircle(Color.White.copy(alpha = 0.25f), w * 0.07f, m)
            drawCircle(PipColors.gold, w * 0.07f, m, style = Stroke(w * 0.016f))
            drawLine(PipColors.gold, m + Offset(w * 0.05f, w * 0.05f), m + Offset(w * 0.11f, w * 0.11f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
        }
        PipMood.Teaching -> drawLine(PipColors.gold, Offset(cx - w * 0.36f, h * 0.36f), Offset(cx - w * 0.44f, h * 0.18f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
        PipMood.Helping -> drawCircle(PipColors.leaf.copy(alpha = 0.6f + 0.4f * wave), w * 0.035f, Offset(cx + w * 0.36f, h * 0.62f))
        else -> Unit
    }
}

private fun DrawScope.drawFace(mood: PipMood, c: Offset, sw: Float, sh: Float, t: Float) {
    val ex = sw * 0.22f
    val ey = c.y - sh * 0.06f
    val r = sh * 0.14f
    val stroke = Stroke(sh * 0.07f, cap = StrokeCap.Round)
    val blink = ((t * 7f) % 7f) > 6.6f
    fun roundEye(x: Float, scale: Float = 1f) = if (blink && mood == PipMood.Idle) drawLine(pipEye, Offset(x - r, ey), Offset(x + r, ey), strokeWidth = sh * 0.06f, cap = StrokeCap.Round)
    else { drawCircle(pipEye, r * scale, Offset(x, ey)); drawCircle(Color.White, r * 0.35f * scale, Offset(x + r * 0.3f, ey - r * 0.3f)) }
    fun happyEye(x: Float) = drawArc(pipEye, 200f, 140f, false, topLeft = Offset(x - r, ey - r * 0.6f), size = Size(r * 2, r * 2), style = stroke)
    fun sadEye(x: Float) = drawArc(pipEye, 20f, 140f, false, topLeft = Offset(x - r, ey - r * 1.6f), size = Size(r * 2, r * 2), style = stroke)
    fun starEye(x: Float) = drawSparkle4(Offset(x, ey), r * 1.3f, PipColors.gold)
    when (mood) {
        PipMood.Happy, PipMood.Helping, PipMood.Celebrating -> { happyEye(c.x - ex); happyEye(c.x + ex) }
        PipMood.Excited, PipMood.Discovering -> { starEye(c.x - ex); starEye(c.x + ex) }
        PipMood.Curious -> { roundEye(c.x - ex, 0.8f); roundEye(c.x + ex, 1.25f) }
        PipMood.Confused -> { roundEye(c.x - ex, 1.1f); roundEye(c.x + ex, 0.7f) }
        PipMood.Thinking -> { drawCircle(pipEye, r * 0.9f, Offset(c.x - ex + r * 0.4f, ey - r * 0.5f)); drawCircle(pipEye, r * 0.9f, Offset(c.x + ex + r * 0.4f, ey - r * 0.5f)) }
        PipMood.Teaching -> { roundEye(c.x - ex); roundEye(c.x + ex); drawLine(pipEye, Offset(c.x - ex - r * 1.2f, ey - r * 1.5f), Offset(c.x - ex + r, ey - r * 1.8f), strokeWidth = sh * 0.04f) }
        PipMood.Disappointed -> { sadEye(c.x - ex); sadEye(c.x + ex) }
        PipMood.Sleeping -> { drawLine(pipEye, Offset(c.x - ex - r, ey), Offset(c.x - ex + r, ey), strokeWidth = sh * 0.05f, cap = StrokeCap.Round); drawLine(pipEye, Offset(c.x + ex - r, ey), Offset(c.x + ex + r, ey), strokeWidth = sh * 0.05f, cap = StrokeCap.Round) }
        PipMood.Idle -> { roundEye(c.x - ex); roundEye(c.x + ex) }
    }
    // Mouth.
    val my = c.y + sh * 0.24f
    val mw = sw * 0.16f
    when (mood) {
        PipMood.Happy, PipMood.Celebrating, PipMood.Excited, PipMood.Helping, PipMood.Discovering ->
            drawArc(pipEye, 10f, 160f, true, topLeft = Offset(c.x - mw, my - mw * 0.7f), size = Size(mw * 2, mw * 1.2f))
        PipMood.Disappointed -> drawArc(pipEye, 200f, 140f, false, topLeft = Offset(c.x - mw * 0.7f, my - mw * 0.1f), size = Size(mw * 1.4f, mw), style = stroke)
        PipMood.Confused, PipMood.Thinking -> drawLine(pipEye, Offset(c.x - mw * 0.6f, my), Offset(c.x + mw * 0.5f, my - mw * 0.2f), strokeWidth = sh * 0.06f, cap = StrokeCap.Round)
        PipMood.Curious -> drawCircle(pipEye, mw * 0.3f, Offset(c.x, my))
        PipMood.Sleeping -> drawCircle(pipEye.copy(alpha = 0.6f), mw * 0.2f, Offset(c.x, my))
        else -> drawArc(pipEye, 20f, 140f, false, topLeft = Offset(c.x - mw * 0.8f, my - mw * 0.6f), size = Size(mw * 1.6f, mw), style = stroke)
    }
}

private fun DrawScope.drawSparkle4(c: Offset, r: Float, color: Color) {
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
