package com.tamixa.ui.screen.discovery

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.discovery.AnimationTemplate
import com.tamixa.discovery.Illustration
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun ease(x: Float) = x.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/**
 * Reusable discovery illustration + reveal, driven by the discovery's [AnimationTemplate] (one template per category,
 * not a custom animation per fact). Before [revealed] the subject is a soft silhouette with a gentle idle motion;
 * revealing plays a ~2.5 s template animation and places the reveal symbols (❤️ ×3 around the octopus…).
 * Narration is never baked in. With [reducedMotion] the final state is shown still.
 * Bundled art / Lottie / short video can replace the emoji subject per [Illustration.asset] later.
 */
@Composable
fun DiscoveryReveal(
    illustration: Illustration,
    template: AnimationTemplate,
    revealed: Boolean,
    reducedMotion: Boolean,
    description: String,
    modifier: Modifier = Modifier,
    subjectSize: Dp = 132.dp,
) {
    val progress = remember { Animatable(if (revealed) 1f else 0f) }
    LaunchedEffect(revealed, reducedMotion) {
        if (!revealed) progress.snapTo(0f)
        else if (reducedMotion) progress.snapTo(1f)
        else progress.animateTo(1f, tween(2_500, easing = LinearEasing))
    }
    val idle = rememberInfiniteTransition(label = "idle")
    val float by idle.animateFloat(-1f, 1f, infiniteRepeatable(tween(2_800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    val spin by idle.animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "spin")
    val blinkCycle by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(4_200, easing = LinearEasing)), label = "blink")
    val still = reducedMotion
    val p = progress.value

    BoxWithConstraints(modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        val radius = minOf(maxWidth, maxHeight) * 0.38f
        // Soft glow behind the subject.
        Box(
            Modifier
                .graphicsLayer { scaleX = 0.9f + 0.1f * p; scaleY = 0.9f + 0.1f * p; alpha = 0.6f + 0.4f * p }
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0f))), CircleShape)
                .fillMaxSize(0.9f),
        )
        if (template == AnimationTemplate.Space) {
            // Orbit line draws in on reveal.
            Canvas(Modifier.fillMaxSize()) {
                val r = radius.toPx()
                drawCircle(
                    Color(0xFF7C3AED).copy(alpha = 0.35f * ease(p / 0.5f)),
                    radius = r,
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), if (still) 0f else -spin)),
                )
            }
        }
        // The subject.
        val enter = ease(p / 0.45f)
        val blink = if (still || !revealed) 1f else { val b = blinkCycle; if (b in 0.92f..0.98f) 0.86f else 1f }
        Text(
            illustration.emoji,
            fontSize = (subjectSize.value * 0.72f).sp,
            modifier = Modifier
                .graphicsLayer {
                    val bob = if (still) 0f else float * 4.dp.toPx()
                    when (template) {
                        AnimationTemplate.Animal -> {
                            translationX = if (revealed) (1f - enter) * -40.dp.toPx() else 0f
                            translationY = bob
                            scaleY = blink
                        }
                        AnimationTemplate.Space -> {
                            rotationZ = if (still) 0f else spin * 0.15f
                            translationY = bob * 0.5f
                        }
                        AnimationTemplate.Body -> {
                            val beat = if (revealed && !still) 1f + 0.06f * sin(p * 6 * PI.toFloat()).coerceAtLeast(0f) else 1f
                            scaleX = beat; scaleY = beat
                        }
                        AnimationTemplate.Nature -> {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            scaleY = if (revealed) 0.4f + 0.6f * enter else 1f
                            translationY = bob * 0.5f
                        }
                        AnimationTemplate.Number -> translationY = bob
                        AnimationTemplate.India -> {
                            translationY = (if (revealed) (1f - enter) * 30.dp.toPx() else 0f) + bob * 0.5f
                        }
                    }
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                // Teaser: a dark silhouette so the answer isn't given away.
                .drawWithContent {
                    drawContent()
                    val shadow = 1f - ease(p / 0.35f)
                    if (shadow > 0f) drawRect(Color(0xFF2E2A5C).copy(alpha = shadow), blendMode = BlendMode.SrcAtop)
                },
        )
        // Reveal symbols appear one by one around the subject.
        val symbol = illustration.revealSymbol
        val count = illustration.revealCount
        if (symbol != null && count > 0 && revealed) {
            for (i in 0 until count) {
                val start = 0.4f + i * (0.45f / count)
                val k = ease((p - start) / 0.18f)
                if (k <= 0f) continue
                val angle = when (template) {
                    AnimationTemplate.Nature, AnimationTemplate.India -> PI / 2 + (i - (count - 1) / 2f) * 0.6
                    else -> -PI / 2 + i * (2 * PI / count) + if (template == AnimationTemplate.Space && !still) spin * PI / 180 else 0.0
                }
                val r = radius * 0.95f
                Text(
                    symbol,
                    fontSize = 30.sp,
                    modifier = Modifier
                        .offset(x = r * cos(angle).toFloat(), y = r * sin(angle).toFloat())
                        .graphicsLayer { scaleX = 0.4f + 0.6f * k; scaleY = 0.4f + 0.6f * k; alpha = k },
                )
            }
            if (template == AnimationTemplate.Number) {
                // Count appears visually: 1, 2, 3…
                val shown = (count * ease((p - 0.4f) / 0.5f)).toInt().coerceIn(0, count)
                Text("$shown", fontSize = 28.sp, modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = ease((p - 0.4f) / 0.2f) })
            }
        }
    }
}

/** Short pause helper so stages don't jump instantly (skipped with reduced motion). */
internal suspend fun beat(reducedMotion: Boolean, ms: Long) {
    if (!reducedMotion) delay(ms)
}
