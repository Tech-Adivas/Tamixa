package com.tamixa.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.tamixa.ui.theme.GoldenColors
import com.tamixa.ui.theme.TwilightPalette

/**
 * Twilight screen background, now the "Marutham" deep green (2026-11-25, matching the website home): dark green
 * fading slightly darker towards the bottom, with a warm amber-gold glow top right and faint green glows. Static (no
 * animation) so low-end phones stay cheap. The Home arch scene is drawn by the Home hero, not here. The name is kept so
 * every screen that used the earlier backgrounds follows.
 */
@Composable
fun TwilightBackground(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to TwilightPalette.navyMid,
                    0.35f to TwilightPalette.navy,
                    1f to TwilightPalette.night,
                ),
            ),
    ) {
        val golden = TwilightPalette.current === GoldenColors
        Canvas(Modifier.fillMaxSize()) {
            if (golden) {
                // Emerald Heritage: soft royal-teal light high up, a faint warm gold touch, darker teal at the edges.
                glow(TwilightPalette.navyLight, 0.7f, Offset(size.width * 0.5f, size.height * 0.12f), size.width * 1.1f)
                glow(TwilightPalette.gold, 0.06f, Offset(size.width * 0.85f, size.height * 0.05f), size.width * 0.6f)
                glow(TwilightPalette.night, 0.55f, Offset(0f, size.height * 0.9f), size.width * 0.8f)
                return@Canvas
            }
            // Warm lamp light, top right.
            glow(TwilightPalette.gold, 0.16f, Offset(size.width * 0.9f, size.height * 0.04f), size.width * 0.6f)
            // Faint paddy-green glows and an amber glow low down.
            glow(TwilightPalette.navyLight, 0.55f, Offset(0f, size.height * 0.45f), size.width * 0.7f)
            glow(TwilightPalette.amberLight, 0.22f, Offset(size.width, size.height * 0.7f), size.width * 0.7f)
        }
    }
}

private fun DrawScope.glow(color: Color, alpha: Float, center: Offset, radius: Float) {
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}
