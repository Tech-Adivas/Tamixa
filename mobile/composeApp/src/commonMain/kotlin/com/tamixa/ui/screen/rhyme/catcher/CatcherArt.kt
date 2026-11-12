package com.tamixa.ui.screen.rhyme.catcher

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.TamixaMascot
import com.tamixa.ui.screen.puzzle.HubCardStyle
import com.tamixa.ui.screen.puzzle.HubPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Rhymes Catcher visuals. The screen chrome (midnight background, sparkles, glossy 3D buttons, glowing bars) is
 * shared with the Puzzle hub ([com.tamixa.ui.screen.puzzle.FantasyBackground] etc.); this file adds the singing
 * mascot, glass panels and the microphone.
 */

internal val CatcherHeroStyle = HubCardStyle(
    glass = listOf(Color(0xFFD946EF).copy(alpha = 0.32f), Color(0xFF7C3AED).copy(alpha = 0.34f), Color(0xFF1E1B4B).copy(alpha = 0.55f)),
    glow = Color(0xFFE879F9),
    accentText = Color(0xFFF5B4FF),
    button = listOf(Color(0xFFF0ABFC), Color(0xFFD946EF), Color(0xFF9333EA)),
    buttonDepth = Color(0xFF6B21A8),
    platform = Color(0xFFE879F9),
    progress = listOf(Color(0xFFF9A8D4), Color(0xFFD946EF)),
)

/** Cards in the rhyme collection alternate between these, so the grid feels colourful. */
internal val CatcherCardStyles = listOf(
    HubCardStyle(
        glass = listOf(Color(0xFF22D3EE).copy(alpha = 0.26f), Color(0xFF1D4ED8).copy(alpha = 0.32f)),
        glow = Color(0xFF22D3EE), accentText = Color(0xFF8AF3FF),
        button = listOf(Color(0xFF6EF0E0), Color(0xFF14C3D6), Color(0xFF0B8FB0)), buttonDepth = Color(0xFF075E78),
        platform = Color(0xFF22D3EE), progress = listOf(Color(0xFF7DF9FF), Color(0xFF14B8D6)),
    ),
    HubCardStyle(
        glass = listOf(Color(0xFFFB923C).copy(alpha = 0.26f), Color(0xFFDB2777).copy(alpha = 0.30f)),
        glow = Color(0xFFFF8A5B), accentText = Color(0xFFFFC38A),
        button = listOf(Color(0xFFFFB86B), Color(0xFFFF7A45), Color(0xFFF0506E)), buttonDepth = Color(0xFFA62D46),
        platform = Color(0xFFFF9A3C), progress = listOf(Color(0xFFFFC16B), Color(0xFFFF5E7E)),
    ),
    HubCardStyle(
        glass = listOf(Color(0xFF4ADE80).copy(alpha = 0.22f), Color(0xFF0F766E).copy(alpha = 0.32f)),
        glow = Color(0xFF4ADE80), accentText = Color(0xFFA7F3D0),
        button = listOf(Color(0xFF86EFAC), Color(0xFF22C55E), Color(0xFF15803D)), buttonDepth = Color(0xFF14532D),
        platform = Color(0xFF4ADE80), progress = listOf(Color(0xFFA7F3D0), Color(0xFF22C55E)),
    ),
    CatcherHeroStyle,
)

/** Tamixa mascot wearing headphones, holding a microphone, gently bobbing. */
@Composable
internal fun SingingMascot(size: Dp, animate: Boolean, modifier: Modifier = Modifier) {
    val bob = if (animate) {
        rememberInfiniteTransition(label = "mascot").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "mascotBob",
        ).value
    } else 0.5f
    Box(
        modifier
            .size(size)
            .graphicsLayer { translationY = (-4f + 8f * bob) * density },
        contentAlignment = Alignment.Center,
    ) {
        TamixaMascot(size = size * 0.86f)
        // Headphones: band over the top and two cups.
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val band = Color(0xFF7C3AED)
            drawArc(
                band, startAngle = 195f, sweepAngle = 150f, useCenter = false,
                topLeft = Offset(w * 0.12f, w * 0.06f), size = Size(w * 0.76f, w * 0.76f),
                style = Stroke(width = w * 0.07f),
            )
            for (x in listOf(0.13f, 0.87f)) {
                val c = Offset(w * x, w * 0.5f)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color(0xFFF0ABFC), Color(0xFFD946EF)), c.y - w * 0.13f, c.y + w * 0.13f),
                    topLeft = Offset(c.x - w * 0.08f, c.y - w * 0.13f), size = Size(w * 0.16f, w * 0.26f),
                    cornerRadius = CornerRadius(w * 0.07f),
                )
                drawRoundRect(
                    Color.White.copy(alpha = 0.45f), topLeft = Offset(c.x - w * 0.045f, c.y - w * 0.1f),
                    size = Size(w * 0.04f, w * 0.12f), cornerRadius = CornerRadius(w * 0.02f),
                )
            }
        }
        Text("🎤", fontSize = (size.value * 0.3f).sp, modifier = Modifier.align(Alignment.BottomEnd).padding(end = size * 0.02f))
    }
}

/** Frosted glass panel with a soft neon edge. */
@Composable
internal fun GlassPanel(
    modifier: Modifier = Modifier,
    glow: Color = HubPalette.glowPurple,
    corner: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))))
            .border(1.5.dp, Brush.linearGradient(listOf(glow.copy(alpha = 0.9f), glow.copy(alpha = 0.25f), glow.copy(alpha = 0.7f))), shape),
        content = content,
    )
}

/** Small glass chip (filters, stats). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlassChip(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    accent: Color = HubPalette.glowPurple,
) {
    val shape = RoundedCornerShape(50)
    val bg = if (selected) Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.55f)))
    else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f)))
    val label = @Composable {
        Text(
            text,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.background(bg).padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick, shape = shape, color = Color.Transparent,
            border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.22f)),
        ) { label() }
    } else {
        Surface(shape = shape, color = Color.Transparent, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))) { label() }
    }
}

@Composable
internal fun Stars(earned: Int, size: Dp = 16.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(3) { i ->
            Icon(
                if (i < earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (i < earned) HubPalette.gold else Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Pulsing placeholder while rhymes load. */
@Composable
internal fun Skeleton(modifier: Modifier, corner: Dp = 22.dp) {
    val a by rememberInfiniteTransition(label = "skeleton").animateFloat(
        0.06f, 0.16f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "skeletonAlpha",
    )
    Box(modifier.background(Color.White.copy(alpha = a), RoundedCornerShape(corner)))
}

/**
 * Big microphone: tap to start / stop. While [listening], a red ring and live level bars show the recording is on
 * (visible recording indicator); while [processing], a spinner.
 */
@Composable
internal fun MicButton(
    listening: Boolean,
    processing: Boolean,
    enabled: Boolean,
    level: Float,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val pulse by animateFloatAsState(if (listening) 1f + (level * 2.5f).coerceAtMost(0.18f) else 1f, tween(120), label = "micPulse")
    Box(contentAlignment = Alignment.Center) {
        if (listening) {
            Canvas(Modifier.size(120.dp)) {
                drawCircle(Color(0xFFFF4D6D).copy(alpha = 0.25f), radius = size.minDimension / 2 * pulse)
                drawCircle(Color(0xFFFF4D6D), radius = size.minDimension / 2 * 0.86f, style = Stroke(width = 4f))
            }
        }
        @OptIn(ExperimentalMaterial3Api::class)
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer { scaleX = pulse; scaleY = pulse; alpha = if (enabled) 1f else 0.5f }
                .semantics { this.contentDescription = contentDescription },
        ) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        if (listening) listOf(Color(0xFFFF8FA3), Color(0xFFE11D48)) else CatcherHeroStyle.button,
                    ),
                ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    processing -> CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                    listening -> Icon(Icons.Filled.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
                    else -> Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
            }
        }
    }
}

/** Live level bars under the mic while recording. */
@Composable
internal fun LevelBars(level: Float, active: Boolean, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "bars").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900)), label = "barsT",
    )
    Canvas(modifier.width(150.dp).height(30.dp)) {
        val n = 15
        val gap = size.width / n
        for (i in 0 until n) {
            val wave = abs(sin((t * 2f + i * 0.17f) * PI.toFloat()))
            val h = if (active) size.height * (0.15f + 0.85f * (level * 3f).coerceIn(0f, 1f) * (0.35f + 0.65f * wave)) else size.height * 0.12f
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFF9A8D4), Color(0xFFD946EF))),
                topLeft = Offset(i * gap + gap * 0.2f, (size.height - h) / 2),
                size = Size(gap * 0.6f, h),
                cornerRadius = CornerRadius(gap * 0.3f),
            )
        }
    }
}
