package com.tamixa.ui.screen.kindora

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.tamixa.ui.screen.puzzle.HubCardStyle
import com.tamixa.ui.screen.puzzle.rememberLoop
import com.tamixa.ui.screen.tangram.darken
import com.tamixa.ui.screen.tangram.lighten
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kindora art, all drawn in code (no image assets → almost nothing added to the download): the design tokens,
 * Pip with twelve moods and five cosmetics, a small glowing Earth and five reusable world scenes.
 * Continuous motion is read only in the draw phase and stops with reduced motion.
 */
internal object KindoraPalette {
    val navy = Color(0xFF0B1033)
    val navyDeep = Color(0xFF070A24)
    val purple = Color(0xFF2B1460)
    val cyan = Color(0xFF22D3EE)
    val violet = Color(0xFF8B5CF6)
    val leaf = Color(0xFF4ADE80)
    val gold = Color(0xFFFFC857)
    val orange = Color(0xFFFDBA74)
    val coral = Color(0xFFFB7185)
    val text = Color.White
    val textSoft = Color.White.copy(alpha = 0.8f)
    val glass = listOf(Color(0xFF3B82F6).copy(alpha = 0.22f), Color(0xFF8B5CF6).copy(alpha = 0.18f))
}

/** Glossy green 3D button (Play). */
internal val KindoraPlayStyle = HubCardStyle(
    glass = KindoraPalette.glass,
    glow = KindoraPalette.leaf,
    accentText = Color(0xFFBBF7D0),
    button = listOf(Color(0xFFA7F3B5), Color(0xFF22C55E), Color(0xFF15803D)),
    buttonDepth = Color(0xFF14532D),
    platform = KindoraPalette.leaf,
    progress = listOf(Color(0xFFBBF7D0), Color(0xFF22C55E)),
)

/** Cyan secondary 3D button. */
internal val KindoraCyanStyle = HubCardStyle(
    glass = KindoraPalette.glass,
    glow = KindoraPalette.cyan,
    accentText = Color(0xFFA5F3FC),
    button = listOf(Color(0xFFA5F3FC), Color(0xFF06B6D4), Color(0xFF0E7490)),
    buttonDepth = Color(0xFF164E63),
    platform = KindoraPalette.cyan,
    progress = listOf(Color(0xFFA5F3FC), Color(0xFF06B6D4)),
)

/** Violet 3D button (hints, secondary actions). */
internal val KindoraVioletStyle = HubCardStyle(
    glass = KindoraPalette.glass,
    glow = KindoraPalette.violet,
    accentText = Color(0xFFDDD6FE),
    button = listOf(Color(0xFFDDD6FE), Color(0xFF8B5CF6), Color(0xFF6D28D9)),
    buttonDepth = Color(0xFF4C1D95),
    platform = KindoraPalette.violet,
    progress = listOf(Color(0xFFDDD6FE), Color(0xFF8B5CF6)),
)

/** Per-world accent colours. */
internal fun worldAccent(world: Int): Color = when (world) {
    1 -> Color(0xFF4ADE80)
    2 -> Color(0xFF38BDF8)
    3 -> Color(0xFFFBBF24)
    4 -> Color(0xFF2DD4BF)
    else -> Color(0xFFC084FC)
}

// ======================================================================================================= Pip

/** Pip's twelve character states. */
enum class PipMood { Idle, Happy, Curious, Confused, Thinking, Excited, Teaching, Discovering, Helping, Celebrating, Disappointed, Sleeping }

/**
 * Pip, the little helper robot: dome head with a screen face, glowing antenna, small arms and a hover glow.
 * The face, arms and motion change with [mood]; [cosmetics] are the worlds Pip has completed (cap, scarf, badge,
 * goggles, cape). Each mood change gives a short hop so the reaction is visible.
 */
@Composable
internal fun Pip(
    mood: PipMood,
    size: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
    cosmetics: List<Int> = emptyList(),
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
    ) { drawPip(mood, loop.value, cosmetics) }
}

private val pipBody = Color(0xFFE0F2FE)
private val pipShade = Color(0xFF7DD3FC)
private val pipScreen = Color(0xFF0F172A)
private val pipEye = Color(0xFF67E8F9)

private fun DrawScope.drawPip(mood: PipMood, t: Float, cosmetics: List<Int>) {
    val w = size.width
    val h = size.height
    val cx = w / 2
    val wave = sin(t * 2 * PI.toFloat())

    // Hover glow.
    drawOval(
        Brush.radialGradient(listOf(KindoraPalette.cyan.copy(alpha = 0.45f), Color.Transparent), Offset(cx, h * 0.93f), w * 0.32f),
        topLeft = Offset(cx - w * 0.3f, h * 0.88f), size = Size(w * 0.6f, h * 0.1f),
    )
    // Star cape (world 5) behind the body.
    if (5 in cosmetics) {
        val cape = Path().apply {
            moveTo(cx - w * 0.2f, h * 0.55f)
            lineTo(cx + w * 0.2f, h * 0.55f)
            lineTo(cx + w * 0.3f, h * 0.88f)
            quadraticTo(cx, h * (0.82f + 0.02f * wave), cx - w * 0.3f, h * 0.88f)
            close()
        }
        drawPath(cape, Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF4C1D95)), h * 0.55f, h * 0.9f))
        drawCircle(KindoraPalette.gold, w * 0.018f, Offset(cx - w * 0.12f, h * 0.76f))
        drawCircle(KindoraPalette.gold, w * 0.014f, Offset(cx + w * 0.14f, h * 0.7f))
    }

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
    drawCircle(KindoraPalette.coral.copy(alpha = heartGlow), w * 0.04f, Offset(cx, h * 0.72f))
    if (3 in cosmetics) { // Safety badge
        drawCircle(KindoraPalette.gold, w * 0.045f, Offset(cx + w * 0.12f, h * 0.66f))
        drawCircle(Color(0xFFB45309), w * 0.045f, Offset(cx + w * 0.12f, h * 0.66f), style = Stroke(w * 0.008f))
    }
    if (2 in cosmetics) { // Leaf scarf
        drawRoundRect(Color(0xFF16A34A), topLeft = Offset(cx - w * 0.2f, bodyTop - h * 0.01f), size = Size(w * 0.4f, h * 0.05f), cornerRadius = CornerRadius(w * 0.03f))
        drawRoundRect(Color(0xFF22C55E), topLeft = Offset(cx + w * 0.08f, bodyTop + h * 0.02f), size = Size(w * 0.06f, h * 0.1f), cornerRadius = CornerRadius(w * 0.03f))
    }

    // Head.
    val headC = Offset(cx, h * 0.36f)
    val headR = w * 0.25f
    drawCircle(Brush.radialGradient(listOf(Color.White, pipBody, pipShade), Offset(cx - headR * 0.3f, headC.y - headR * 0.4f), headR * 1.5f), headR, headC)
    // Antenna.
    val tip = Offset(cx + w * 0.02f * wave, headC.y - headR - h * 0.1f)
    drawLine(pipShade, Offset(cx, headC.y - headR), tip, strokeWidth = w * 0.025f, cap = StrokeCap.Round)
    val bulb = when (mood) {
        PipMood.Excited, PipMood.Celebrating, PipMood.Discovering -> KindoraPalette.gold
        PipMood.Confused, PipMood.Disappointed -> KindoraPalette.orange
        PipMood.Thinking, PipMood.Teaching -> KindoraPalette.violet
        else -> KindoraPalette.cyan
    }
    drawCircle(bulb.copy(alpha = 0.35f), w * 0.07f, tip)
    drawCircle(bulb, w * 0.035f, tip)

    // Screen face.
    val sw = headR * 1.5f
    val sh = headR * 1.0f
    val sTop = Offset(cx - sw / 2, headC.y - sh * 0.45f)
    drawRoundRect(pipScreen, topLeft = sTop, size = Size(sw, sh), cornerRadius = CornerRadius(sh * 0.45f))
    drawFace(mood, Offset(cx, sTop.y + sh * 0.48f), sw, sh, t)

    if (1 in cosmetics) { // Helper cap
        val cap = Path().apply {
            moveTo(cx - headR * 0.95f, headC.y - headR * 0.45f)
            quadraticTo(cx, headC.y - headR * 1.45f, cx + headR * 0.95f, headC.y - headR * 0.45f)
            close()
        }
        drawPath(cap, Color(0xFFEF4444))
        drawRoundRect(Color(0xFFB91C1C), topLeft = Offset(cx - headR * 0.2f, headC.y - headR * 0.55f), size = Size(headR * 1.35f, headR * 0.16f), cornerRadius = CornerRadius(headR * 0.08f))
    }
    if (4 in cosmetics) { // Explorer goggles on the forehead
        val gy = headC.y - headR * 0.68f
        drawLine(Color(0xFF92400E), Offset(cx - headR, gy), Offset(cx + headR, gy), strokeWidth = headR * 0.1f)
        for (s in listOf(-1f, 1f)) {
            drawCircle(Color(0xFF14B8A6), headR * 0.2f, Offset(cx + s * headR * 0.28f, gy))
            drawCircle(Color.White.copy(alpha = 0.6f), headR * 0.2f, Offset(cx + s * headR * 0.28f, gy), style = Stroke(headR * 0.05f))
        }
    }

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
            drawSparkle4(Offset(cx + cos(a) * r, h * 0.42f + sin(a) * r * 0.7f), w * 0.03f, if (i % 2 == 0) KindoraPalette.gold else KindoraPalette.cyan)
        }
        PipMood.Confused -> {
            val q = Offset(cx + w * 0.33f, h * 0.14f)
            drawArc(Color.White, -180f, 270f, false, topLeft = q - Offset(w * 0.04f, w * 0.04f), size = Size(w * 0.08f, w * 0.08f), style = Stroke(w * 0.016f, cap = StrokeCap.Round))
            drawCircle(Color.White, w * 0.012f, q + Offset(0f, w * 0.09f))
        }
        PipMood.Discovering, PipMood.Curious -> { // magnifier
            val m = Offset(cx + w * 0.34f, h * 0.5f)
            drawCircle(Color.White.copy(alpha = 0.25f), w * 0.07f, m)
            drawCircle(KindoraPalette.gold, w * 0.07f, m, style = Stroke(w * 0.016f))
            drawLine(KindoraPalette.gold, m + Offset(w * 0.05f, w * 0.05f), m + Offset(w * 0.11f, w * 0.11f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
        }
        PipMood.Teaching -> drawLine(KindoraPalette.gold, Offset(cx - w * 0.36f, h * 0.36f), Offset(cx - w * 0.44f, h * 0.18f), strokeWidth = w * 0.014f, cap = StrokeCap.Round)
        PipMood.Helping -> drawCircle(KindoraPalette.leaf.copy(alpha = 0.6f + 0.4f * wave), w * 0.035f, Offset(cx + w * 0.36f, h * 0.62f))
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
    fun starEye(x: Float) = drawSparkle4(Offset(x, ey), r * 1.3f, KindoraPalette.gold)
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

internal fun DrawScope.drawSparkle4(c: Offset, r: Float, color: Color) {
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

// ======================================================================================================= Earth

@Composable
internal fun GlowingEarth(size: Dp, animate: Boolean, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null) {
    val spin = rememberLoop(animate, durationMs = 24_000)
    val pulse = rememberLoop(animate, durationMs = 2_600, reverse = true)
    val tap = if (onTap != null) Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap)
        .semantics { role = Role.Button; contentDescription = "Earth — tap to discover a fact" } else Modifier
    Canvas(modifier.size(size).then(tap)) {
        val r = this.size.minDimension * 0.36f
        val c = center
        drawCircle(Brush.radialGradient(listOf(KindoraPalette.cyan.copy(alpha = 0.35f + 0.15f * pulse.value), Color.Transparent), c, r * 1.45f), r * 1.45f, c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF1E3A8A)), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f), r, c)
        // Continents drift across (clipped by drawing only inside the disc via alpha falloff).
        val shift = spin.value * 2f * r
        val lands = listOf(Offset(-0.3f, -0.25f) to 0.32f, Offset(0.35f, 0.1f) to 0.26f, Offset(-0.05f, 0.4f) to 0.22f, Offset(0.9f, -0.3f) to 0.3f, Offset(1.3f, 0.3f) to 0.25f)
        for ((o, s) in lands) {
            var x = c.x + o.x * r - shift
            while (x < c.x - r * 1.6f) x += r * 2.6f
            val p = Offset(x, c.y + o.y * r)
            val inside = ((r - (p - c).getDistance()) / (r * 0.35f)).coerceIn(0f, 1f)
            if (inside > 0f) drawCircle(Color(0xFF22C55E).copy(alpha = inside), s * r * inside.coerceAtLeast(0.4f), p)
        }
        drawCircle(Color.White.copy(alpha = 0.18f), r * 0.55f, c - Offset(r * 0.35f, r * 0.35f))
        drawCircle(Color.White.copy(alpha = 0.5f), r, c, style = Stroke(r * 0.04f))
    }
}

// ======================================================================================================= Worlds

/** The night sky behind every Kindora screen: midnight navy into deep purple with soft stars. */
@Composable
internal fun KindoraSky(animate: Boolean, modifier: Modifier = Modifier, world: Int? = null) {
    val twinkle = rememberLoop(animate, durationMs = 6_000)
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(KindoraPalette.navyDeep, KindoraPalette.navy, KindoraPalette.purple)))
        val accent = world?.let { worldAccent(it) } ?: KindoraPalette.violet
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent), Offset(w * 0.8f, h * 0.15f), w * 0.7f), w * 0.7f, Offset(w * 0.8f, h * 0.15f))
        drawCircle(Brush.radialGradient(listOf(KindoraPalette.cyan.copy(alpha = 0.12f), Color.Transparent), Offset(w * 0.1f, h * 0.7f), w * 0.6f), w * 0.6f, Offset(w * 0.1f, h * 0.7f))
        for (i in 0 until 28) {
            val x = ((i * 0.618f) % 1f) * w
            val y = ((i * 0.371f + 0.05f) % 1f) * h * 0.85f
            val a = 0.25f + 0.55f * kotlin.math.abs(sin((twinkle.value * 3f + i * 0.17f) * PI.toFloat()))
            drawCircle(Color.White.copy(alpha = a), 1.2f + (i % 3), Offset(x, y))
        }
    }
}

/**
 * One world's environment drawn into the current canvas: a floating island with that world's landmarks.
 * Reused for world cards, level maps and gameplay backdrops (never one picture per level).
 */
internal fun DrawScope.drawWorldScene(world: Int, t: Float, healed: Float = 1f) {
    val w = size.width
    val h = size.height
    val accent = worldAccent(world)
    val ground = when (world) {
        1 -> listOf(Color(0xFF86EFAC), Color(0xFF16A34A))
        2 -> listOf(Color(0xFF67E8F9), Color(0xFF0369A1))
        3 -> listOf(Color(0xFFFDE68A), Color(0xFFB45309))
        4 -> listOf(Color(0xFF99F6E4), Color(0xFF0F766E))
        else -> listOf(Color(0xFFE9D5FF), Color(0xFF7C3AED))
    }
    // Island rock + top.
    val island = Path().apply {
        moveTo(w * 0.04f, h * 0.62f)
        lineTo(w * 0.96f, h * 0.62f)
        quadraticTo(w * 0.8f, h * 0.95f, w * 0.5f, h * 0.98f)
        quadraticTo(w * 0.2f, h * 0.95f, w * 0.04f, h * 0.62f)
        close()
    }
    drawPath(island, Brush.verticalGradient(listOf(Color(0xFF7C5A43), Color(0xFF3B2A20)), h * 0.6f, h))
    drawOval(Brush.verticalGradient(ground, h * 0.5f, h * 0.7f), topLeft = Offset(w * 0.02f, h * 0.5f), size = Size(w * 0.96f, h * 0.2f))
    drawOval(Color.White.copy(alpha = 0.18f), topLeft = Offset(w * 0.1f, h * 0.52f), size = Size(w * 0.5f, h * 0.06f))
    val bob = sin(t * 2 * PI.toFloat())
    when (world) {
        1 -> { // park: trees, bench, swing
            val unit = minOf(w * 0.1f, h * 0.11f)
            for ((x, s) in listOf(0.18f to 1f, 0.78f to 0.85f, 0.88f to 0.6f)) tree(Offset(w * x, h * 0.6f), unit * s, healed)
            drawRoundRect(Color(0xFF92400E), topLeft = Offset(w * 0.4f, h * 0.53f), size = Size(w * 0.18f, h * 0.025f), cornerRadius = CornerRadius(4f))
            drawLine(Color(0xFF78350F), Offset(w * 0.42f, h * 0.555f), Offset(w * 0.42f, h * 0.59f), strokeWidth = 4f)
            drawLine(Color(0xFF78350F), Offset(w * 0.56f, h * 0.555f), Offset(w * 0.56f, h * 0.59f), strokeWidth = 4f)
            drawLine(Color(0xFFF59E0B), Offset(w * 0.62f, h * 0.38f), Offset(w * 0.62f, h * 0.6f), strokeWidth = 5f)
            drawLine(Color(0xFFF59E0B), Offset(w * 0.72f, h * 0.38f), Offset(w * 0.72f, h * 0.6f), strokeWidth = 5f)
            drawLine(Color(0xFFF59E0B), Offset(w * 0.6f, h * 0.38f), Offset(w * 0.74f, h * 0.38f), strokeWidth = 5f)
            val sx = w * 0.67f + bob * w * 0.02f
            drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.67f, h * 0.38f), Offset(sx, h * 0.52f), strokeWidth = 2f)
            drawRoundRect(Color(0xFFEF4444), topLeft = Offset(sx - w * 0.025f, h * 0.52f), size = Size(w * 0.05f, h * 0.012f), cornerRadius = CornerRadius(3f))
        }
        2 -> { // ocean & garden: waves, coral, fish, flowers
            for (i in 0..2) {
                val y = h * (0.56f + i * 0.02f)
                val wave = Path().apply {
                    moveTo(w * 0.06f, y)
                    var x = w * 0.06f
                    while (x < w * 0.94f) { quadraticTo(x + w * 0.04f, y - h * 0.02f * (1 + bob * 0.3f), x + w * 0.08f, y); x += w * 0.08f }
                }
                drawPath(wave, Color.White.copy(alpha = 0.35f - i * 0.08f), style = Stroke(3f))
            }
            for ((x, c) in listOf(0.22f to Color(0xFFFB7185), 0.3f to Color(0xFFF97316), 0.8f to Color(0xFFF472B6))) {
                for (k in -1..1) drawLine(c, Offset(w * x, h * 0.62f), Offset(w * x + k * w * 0.03f, h * 0.48f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            val fx = w * (0.45f + 0.1f * bob)
            drawOval(Color(0xFFFBBF24), topLeft = Offset(fx, h * 0.45f), size = Size(w * 0.08f, h * 0.045f))
            val tail = Path().apply { moveTo(fx, h * 0.472f); lineTo(fx - w * 0.03f, h * 0.45f); lineTo(fx - w * 0.03f, h * 0.495f); close() }
            drawPath(tail, Color(0xFFF59E0B))
            for ((x, c) in listOf(0.62f to Color(0xFFFDE047), 0.68f to Color(0xFFF472B6))) flower(Offset(w * x, h * 0.55f), w * 0.025f, c)
        }
        3 -> { // houses & street with zebra crossing
            for ((x, c) in listOf(0.12f to Color(0xFFFCA5A5), 0.34f to Color(0xFF93C5FD), 0.68f to Color(0xFFFDE68A))) house(Offset(w * x, h * 0.58f), w * 0.16f, c)
            drawRect(Color(0xFF475569), topLeft = Offset(w * 0.05f, h * 0.59f), size = Size(w * 0.9f, h * 0.05f))
            for (i in 0 until 5) drawRect(Color.White, topLeft = Offset(w * (0.48f + i * 0.025f), h * 0.595f), size = Size(w * 0.013f, h * 0.04f))
            drawCircle(Color(0xFF22C55E), w * 0.012f, Offset(w * 0.92f, h * 0.45f))
            drawLine(Color(0xFF334155), Offset(w * 0.92f, h * 0.46f), Offset(w * 0.92f, h * 0.59f), strokeWidth = 3f)
        }
        4 -> { // wind turbines, solar panels, weather station, garden beds
            for (x in listOf(0.2f, 0.34f)) {
                val hub = Offset(w * x, h * 0.32f)
                drawLine(Color.White, hub, Offset(w * x, h * 0.6f), strokeWidth = 4f)
                rotate(t * 360f, hub) { for (k in 0..2) rotate(k * 120f, hub) { drawLine(Color.White, hub, hub + Offset(0f, -h * 0.1f), strokeWidth = 4f, cap = StrokeCap.Round) } }
            }
            for (i in 0..2) drawRect(Color(0xFF1E3A8A), topLeft = Offset(w * (0.5f + i * 0.08f), h * 0.52f), size = Size(w * 0.07f, h * 0.04f))
            drawLine(Color(0xFFCBD5E1), Offset(w * 0.86f, h * 0.36f), Offset(w * 0.86f, h * 0.6f), strokeWidth = 3f)
            drawCircle(Color(0xFFFBBF24), w * 0.02f, Offset(w * 0.86f, h * 0.35f))
            for (i in 0..2) drawRoundRect(Color(0xFF65A30D), topLeft = Offset(w * (0.5f + i * 0.1f), h * 0.58f), size = Size(w * 0.08f, h * 0.02f), cornerRadius = CornerRadius(4f))
        }
        else -> { // future city: towers with green roofs, monorail, sun
            for ((x, ht) in listOf(0.18f to 0.32f, 0.3f to 0.42f, 0.44f to 0.26f, 0.62f to 0.38f, 0.76f to 0.3f)) {
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE0E7FF), Color(0xFF818CF8))), topLeft = Offset(w * x, h * (0.6f - ht)), size = Size(w * 0.09f, h * ht), cornerRadius = CornerRadius(6f))
                drawRoundRect(Color(0xFF4ADE80), topLeft = Offset(w * x - 2f, h * (0.6f - ht) - 4f), size = Size(w * 0.09f + 4f, 8f), cornerRadius = CornerRadius(4f))
                for (k in 0 until (ht * 12).toInt()) drawRect(Color(0xFFFEF3C7).copy(alpha = 0.7f), topLeft = Offset(w * x + w * 0.02f, h * (0.6f - ht) + 10f + k * 14f), size = Size(w * 0.05f, 5f))
            }
            drawLine(Color(0xFFE2E8F0), Offset(w * 0.05f, h * 0.44f), Offset(w * 0.95f, h * 0.44f), strokeWidth = 3f)
            val tx = w * (0.1f + 0.7f * ((t * 0.5f) % 1f))
            drawRoundRect(Color(0xFF22D3EE), topLeft = Offset(tx, h * 0.415f), size = Size(w * 0.12f, h * 0.025f), cornerRadius = CornerRadius(8f))
            drawCircle(Brush.radialGradient(listOf(KindoraPalette.gold, Color.Transparent), Offset(w * 0.88f, h * 0.18f), w * 0.12f), w * 0.12f, Offset(w * 0.88f, h * 0.18f))
        }
    }
    // Healing sparkle when a world is restored.
    if (healed >= 1f) drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.18f), Color.Transparent), Offset(w / 2, h * 0.55f), w * 0.5f), w * 0.5f, Offset(w / 2, h * 0.55f))
}

private fun DrawScope.tree(base: Offset, r: Float, healed: Float) {
    drawLine(Color(0xFF78350F), base, base - Offset(0f, r * 1.4f), strokeWidth = r * 0.3f)
    val leaf = if (healed >= 1f) Color(0xFF22C55E) else Color(0xFF84CC16).darken(0.2f)
    drawCircle(leaf.darken(0.2f), r, base - Offset(r * 0.3f, r * 1.7f))
    drawCircle(leaf, r * 0.9f, base - Offset(-r * 0.3f, r * 1.9f))
    drawCircle(leaf.lighten(0.3f), r * 0.35f, base - Offset(-r * 0.1f, r * 2.3f))
}

private fun DrawScope.flower(c: Offset, r: Float, color: Color) {
    drawLine(Color(0xFF15803D), c, c + Offset(0f, r * 2.5f), strokeWidth = r * 0.3f)
    for (k in 0 until 5) {
        val a = k * 2 * PI.toFloat() / 5
        drawCircle(color, r * 0.55f, c + Offset(cos(a) * r * 0.7f, sin(a) * r * 0.7f))
    }
    drawCircle(Color(0xFFFDE047), r * 0.4f, c)
}

private fun DrawScope.house(base: Offset, wd: Float, color: Color) {
    val top = base.y - wd * 0.7f
    drawRect(color, topLeft = Offset(base.x, top), size = Size(wd, wd * 0.7f))
    val roof = Path().apply { moveTo(base.x - wd * 0.1f, top); lineTo(base.x + wd / 2, top - wd * 0.45f); lineTo(base.x + wd * 1.1f, top); close() }
    drawPath(roof, color.darken(0.35f))
    drawRect(Color(0xFF7C2D12), topLeft = Offset(base.x + wd * 0.4f, base.y - wd * 0.35f), size = Size(wd * 0.2f, wd * 0.35f))
    drawRect(Color(0xFFFEF3C7), topLeft = Offset(base.x + wd * 0.1f, top + wd * 0.12f), size = Size(wd * 0.2f, wd * 0.16f))
}

/** A world environment as its own composable (cards, maps, gameplay backdrop). */
@Composable
internal fun WorldScene(world: Int, animate: Boolean, modifier: Modifier = Modifier, healed: Float = 1f) {
    val t = rememberLoop(animate, durationMs = 8_000)
    Canvas(modifier) { drawWorldScene(world, t.value, healed) }
}

/** Short horizontal shake (wrong answer); returns the x offset in px for the current value. */
internal fun shakeOffset(progress: Float, amplitude: Float): Float = sin(progress * PI.toFloat() * 6f) * amplitude * (1f - progress)

/** Draws a translucent bubble tail etc. at an offset (helper for speech bubbles). */
internal fun DrawScope.withOffset(o: Offset, block: DrawScope.() -> Unit) = translate(o.x, o.y, block)
