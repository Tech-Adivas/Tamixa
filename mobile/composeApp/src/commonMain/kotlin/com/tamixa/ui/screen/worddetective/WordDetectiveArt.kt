package com.tamixa.ui.screen.worddetective

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.TamixaMascot
import com.tamixa.ui.screen.puzzle.HubCardStyle

/** One mascot for the whole game; its face changes with what it is doing. */
enum class MascotState { IDLE, THINKING, TALKING, GIVING_HINT, CELEBRATING, DISCOVERING }

internal val DetectiveStyle = HubCardStyle(
    glass = listOf(Color(0xFF6366F1).copy(alpha = 0.32f), Color(0xFF7C3AED).copy(alpha = 0.32f), Color(0xFF1E1B4B).copy(alpha = 0.55f)),
    glow = Color(0xFF818CF8),
    accentText = Color(0xFFC7D2FE),
    button = listOf(Color(0xFFA5B4FC), Color(0xFF6366F1), Color(0xFF4338CA)),
    buttonDepth = Color(0xFF312E81),
    platform = Color(0xFF818CF8),
    progress = listOf(Color(0xFFC7D2FE), Color(0xFF6366F1)),
)

internal val EnglishCardStyle = HubCardStyle(
    glass = listOf(Color(0xFF22D3EE).copy(alpha = 0.30f), Color(0xFF1D4ED8).copy(alpha = 0.36f)),
    glow = Color(0xFF22D3EE), accentText = Color(0xFF8AF3FF),
    button = listOf(Color(0xFF6EF0E0), Color(0xFF14C3D6), Color(0xFF0B8FB0)), buttonDepth = Color(0xFF075E78),
    platform = Color(0xFF22D3EE), progress = listOf(Color(0xFF7DF9FF), Color(0xFF14B8D6)),
)

internal val TamilCardStyle = HubCardStyle(
    glass = listOf(Color(0xFFFB923C).copy(alpha = 0.30f), Color(0xFF9333EA).copy(alpha = 0.36f)),
    glow = Color(0xFFFF9A5B), accentText = Color(0xFFFFC38A),
    button = listOf(Color(0xFFFFB86B), Color(0xFFFF7A45), Color(0xFFD9468F)), buttonDepth = Color(0xFF8E2A5E),
    platform = Color(0xFFFF9A3C), progress = listOf(Color(0xFFFFC16B), Color(0xFFFF5E7E)),
)

/** Tamixa mascot with a detective magnifying glass. */
@Composable
internal fun DetectiveMascot(size: Dp, state: MascotState, animate: Boolean, modifier: Modifier = Modifier) {
    val t = if (animate) {
        rememberInfiniteTransition(label = "detective").animateFloat(
            0f, 1f, infiniteRepeatable(tween(if (state == MascotState.CELEBRATING) 450 else 1300), RepeatMode.Reverse), label = "detectiveT",
        ).value
    } else 0.5f
    val face = when (state) {
        MascotState.IDLE, MascotState.TALKING -> "🧸"
        MascotState.THINKING, MascotState.GIVING_HINT -> "🤔"
        MascotState.CELEBRATING -> "🥳"
        MascotState.DISCOVERING -> "🤩"
    }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                translationY = (-3f + 6f * t) * density * if (state == MascotState.CELEBRATING) 2f else 1f
                rotationZ = if (state == MascotState.TALKING) -3f + 6f * t else 0f
            },
        contentAlignment = Alignment.Center,
    ) {
        TamixaMascot(size = size * 0.86f, emoji = face)
        Text(
            "🔍",
            fontSize = (size.value * 0.34f).sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = size * 0.01f)
                .graphicsLayer { rotationZ = -20f + 25f * t },
        )
    }
}

/**
 * A picture as a solid shadow (Mystery Picture mode): the emoji is drawn, then everything it covers is painted one
 * colour (SrcIn), so the shape shows but not the picture.
 */
@Composable
internal fun Silhouette(emoji: String, size: Dp, color: Color = Color(0xFF0F0A2E), modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(color, blendMode = BlendMode.SrcIn)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (size.value * 0.78f).sp)
    }
}
