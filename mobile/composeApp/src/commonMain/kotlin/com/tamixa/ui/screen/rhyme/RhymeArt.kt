package com.tamixa.ui.screen.rhyme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Looks3
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.tamixa.ui.theme.TamixaColors
import kotlin.math.PI
import kotlin.math.sin

internal data class RhymeTheme(val colors: List<Color>, val icon: ImageVector)

/** Same gradient pairs as the Categories tiles, so rhyme cards feel part of the app. */
internal fun rhymeTheme(category: String): RhymeTheme = when (category) {
    "bedtime" -> RhymeTheme(listOf(TamixaColors.purple, TamixaColors.blue), Icons.Filled.Bedtime)
    "animals" -> RhymeTheme(listOf(TamixaColors.deepTeal, TamixaColors.mintGreen), Icons.Filled.Pets)
    "counting" -> RhymeTheme(listOf(TamixaColors.warmOrange, TamixaColors.terracotta), Icons.Filled.Looks3)
    "play" -> RhymeTheme(listOf(TamixaColors.terracotta, TamixaColors.purple), Icons.Filled.Celebration)
    "food" -> RhymeTheme(listOf(TamixaColors.warmOrange, TamixaColors.mintGreen), Icons.Filled.Cake)
    "classic" -> RhymeTheme(listOf(TamixaColors.blue, TamixaColors.deepTeal), Icons.Filled.AutoStories)
    else -> RhymeTheme(listOf(TamixaColors.purple, TamixaColors.terracotta), Icons.Filled.MusicNote)
}

/**
 * Cover art for a rhyme: the admin-uploaded illustration when there is one, otherwise an original drawn card
 * (category colours + icon + music notes). [animate] makes the notes float while narration plays.
 */
@Composable
internal fun RhymeArt(
    category: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
    animate: Boolean = false,
) {
    val theme = rhymeTheme(category)
    val t by rememberInfiniteTransition(label = "rhymeArt").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "notes",
    )
    Box(modifier.background(Brush.linearGradient(theme.colors.map { it.copy(alpha = 0.92f) })), contentAlignment = Alignment.Center) {
        if (coverUrl != null) {
            AsyncImage(model = coverUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val phase = if (animate) t else 0f
                drawCircle(Color.White.copy(alpha = 0.18f), size.minDimension * 0.34f, center)
                for (i in 0 until 5) {
                    val x = size.width * (0.12f + i * 0.19f)
                    val wave = sin((phase + i * 0.21f) * 2f * PI.toFloat())
                    val y = size.height * (0.22f + (i % 2) * 0.55f) - wave * size.height * if (animate) 0.06f else 0.02f
                    drawCircle(Color.White.copy(alpha = if (i % 2 == 0) 0.75f else 0.45f), size.minDimension * if (i % 2 == 0) 0.028f else 0.02f, Offset(x, y))
                }
            }
            Icon(theme.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}
