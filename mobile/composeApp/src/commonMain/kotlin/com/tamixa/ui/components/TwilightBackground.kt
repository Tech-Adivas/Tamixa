package com.tamixa.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.tamixa.ui.theme.TwilightPalette
import kotlin.random.Random

/**
 * Twilight (Open World) screen background: deep navy night sky with a few still stars and a warm gold glow near
 * the top, like the last light behind the hills. Static (no animation), so it is cheap on low-end phones.
 */
@Composable
fun TwilightBackground(modifier: Modifier = Modifier) {
    val stars = remember {
        val rnd = Random(42)
        List(70) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.75f, 0.6f + rnd.nextFloat() * 1.6f) }
    }
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to TwilightPalette.night,
                    0.45f to TwilightPalette.navy,
                    1f to Color(0xFF0D1F45),
                ),
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Gold glow behind the hero (top right) and a faint violet one low on the left.
            drawCircle(
                Brush.radialGradient(
                    listOf(TwilightPalette.gold.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.16f),
                    radius = size.width * 0.75f,
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.78f, size.height * 0.16f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(TwilightPalette.violet.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(0f, size.height * 0.7f),
                    radius = size.width * 0.8f,
                ),
                radius = size.width * 0.8f,
                center = Offset(0f, size.height * 0.7f),
            )
            stars.forEach { (x, y, r) ->
                drawCircle(
                    Color.White.copy(alpha = 0.25f + (r - 0.6f) * 0.25f),
                    radius = r * density,
                    center = Offset(x * size.width, y * size.height),
                )
            }
        }
    }
}
