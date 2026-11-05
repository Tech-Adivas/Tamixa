package com.tamixa.ui.screen.memory

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemoryStage
import com.tamixa.game.memory.MemoryTheme
import com.tamixa.ui.components.FrostedUi
import com.tamixa.ui.screen.tangram.darken
import com.tamixa.ui.screen.tangram.drawGoldStar
import com.tamixa.ui.theme.TamixaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Memory Match palette, taken from the app theme (teal card backs, amber rewards on the starfield). */
internal object MemoryColors {
    val backTop = Color(0xFF3E7A78)
    val backBottom = TamixaColors.deepTeal
    val hintGlow = TamixaColors.eduStoryMint
    val matchedBorder = FrostedUi.star
    val matchedFace = listOf(Color(0xFFFFFBF0), Color(0xFFFFE9B8))

    /** Soft face tints, one per theme, so each level has its own look. */
    private val faceTints = listOf(
        Color(0xFFFFE3EC), Color(0xFFFFF0D6), Color(0xFFE3F4FF), Color(0xFFE6F8E0),
        Color(0xFFF1E6FF), Color(0xFFFFE8DC), Color(0xFFE0F7F4), Color(0xFFFFF7CF),
    )

    fun faceTint(theme: MemoryTheme): Color = faceTints[theme.ordinal % faceTints.size]

    fun stageGradient(stage: MemoryStage): List<Color> = when (stage) {
        // Same pairs as the Categories tiles.
        MemoryStage.Starter -> listOf(TamixaColors.deepTeal, TamixaColors.mintGreen)
        MemoryStage.Explorer -> listOf(TamixaColors.blue, TamixaColors.deepTeal)
        MemoryStage.Champion -> listOf(TamixaColors.purple, TamixaColors.blue)
        MemoryStage.Master -> listOf(TamixaColors.terracotta, TamixaColors.warmOrange)
    }
}

private fun cardShape(size: Dp) = RoundedCornerShape(size * 0.18f)

/** Card back: purple gradient, dotted pattern and a gold star. */
@Composable
internal fun MemoryCardBack(size: Dp, modifier: Modifier = Modifier) {
    val shape = cardShape(size)
    Box(
        modifier
            .size(size)
            .shadow(4.dp, shape, spotColor = MemoryColors.backBottom)
            .background(Brush.linearGradient(listOf(MemoryColors.backTop, MemoryColors.backBottom)), shape)
            .border(2.dp, Color.White.copy(alpha = 0.8f), shape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = this.size.minDimension * 0.1f
            drawRoundRect(
                Color.White.copy(alpha = 0.35f),
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                cornerRadius = CornerRadius(this.size.minDimension * 0.1f),
                style = Stroke(width = this.size.minDimension * 0.025f),
            )
            val step = this.size.minDimension / 5f
            for (ix in 1..4) for (iy in 1..4) {
                if ((ix + iy) % 2 == 0) drawCircle(Color.White.copy(alpha = 0.16f), step * 0.09f, Offset(ix * step, iy * step))
            }
            drawGoldStar(center, this.size.minDimension * 0.22f)
        }
    }
}

/** Card face: tinted tile with a large picture. Matched cards get a golden frame. */
@Composable
internal fun MemoryCardFace(glyph: String, tint: Color, size: Dp, matched: Boolean, modifier: Modifier = Modifier) {
    val shape = cardShape(size)
    Box(
        modifier
            .size(size)
            .shadow(if (matched) 2.dp else 4.dp, shape)
            .background(
                Brush.verticalGradient(
                    if (matched) MemoryColors.matchedFace else listOf(Color.White, tint),
                ),
                shape,
            )
            .border(if (matched) 3.dp else 2.dp, if (matched) MemoryColors.matchedBorder else tint.darken(0.12f), shape),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val fontSize = with(density) { (size * 0.56f).toSp() }
        Text(glyph, fontSize = fontSize, lineHeight = fontSize, maxLines = 1)
    }
}

/**
 * One interactive card. Flip, match pop + sparkles, hint glow and a gentle wiggle on a mismatch are all
 * animated here; taps are forwarded and the engine decides whether they count.
 */
@Composable
internal fun MemoryCardView(
    glyph: String,
    tint: Color,
    size: Dp,
    showFace: Boolean,
    matched: Boolean,
    hinted: Boolean,
    mismatched: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        if (showFace) 180f else 0f,
        tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "cardFlip",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed && !showFace) 0.94f else 1f, spring(stiffness = 700f), label = "cardPress")

    val pop = remember { Animatable(1f) }
    val sparkle = remember { Animatable(if (matched) 1f else 0f) }
    LaunchedEffect(matched) {
        if (matched && sparkle.value < 1f) {
            pop.animateTo(1.1f, tween(140))
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
        }
    }
    LaunchedEffect(matched) {
        if (matched && sparkle.value < 1f) sparkle.animateTo(1f, tween(750))
        if (!matched) sparkle.snapTo(0f)
    }
    // 0 → 1 over the wiggle; the offset is a damped sine, so the card always settles back at 0.
    val wiggle = remember { Animatable(1f) }
    LaunchedEffect(mismatched) {
        if (mismatched) {
            wiggle.snapTo(0f)
            wiggle.animateTo(1f, tween(durationMillis = 420))
        }
    }
    val density = LocalDensity.current

    Box(
        Modifier
            .size(size)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .graphicsLayer {
                val s = pop.value * pressScale
                scaleX = s
                scaleY = s
                translationX = sin(wiggle.value * 4f * PI.toFloat()) * 5f * (1f - wiggle.value) * density.density
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (hinted) HintGlow(size)
        Box(
            Modifier.graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density.density
            },
        ) {
            if (rotation <= 90f) {
                MemoryCardBack(size)
            } else {
                MemoryCardFace(glyph, tint, size, matched, Modifier.graphicsLayer { rotationY = 180f })
            }
        }
        if (sparkle.value in 0.01f..0.99f) {
            Canvas(Modifier.size(size)) { drawSparkles(sparkle.value) }
        }
    }
}

@Composable
private fun HintGlow(size: Dp) {
    val pulse by rememberInfiniteTransition(label = "hint").animateFloat(
        0.45f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "hintPulse",
    )
    Canvas(Modifier.size(size)) {
        val grow = this.size.minDimension * 0.08f
        drawRoundRect(
            Brush.radialGradient(
                listOf(MemoryColors.hintGlow.copy(alpha = 0.75f * pulse), Color.Transparent),
                radius = this.size.minDimension * 0.85f,
            ),
            topLeft = Offset(-grow, -grow),
            size = Size(this.size.width + grow * 2, this.size.height + grow * 2),
            cornerRadius = CornerRadius(this.size.minDimension * 0.25f),
        )
    }
}

/** Little gold stars and white dots bursting outward as a pair is matched. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkles(t: Float) {
    val unit = size.minDimension
    val radius = unit * (0.35f + 0.4f * t)
    val alpha = (1f - t).coerceIn(0f, 1f)
    for (i in 0 until 8) {
        val a = (i / 8f) * 2f * PI.toFloat() + 0.3f
        val p = center + Offset(cos(a), sin(a)) * radius
        val r = unit * 0.07f * (1f - 0.4f * t)
        if (i % 2 == 0) drawGoldStar(p, r * 1.5f, alpha) else drawCircle(Color.White.copy(alpha = alpha), r * 0.7f, p)
    }
}
