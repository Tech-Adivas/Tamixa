package com.tamixa.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import com.tamixa.ui.theme.HeritagePalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Ancient-theme screen background. With [art] (a painted jungle/temple scene without any UI) it is drawn
 * full-bleed; without it, a code-drawn emerald backdrop with a faint kolam dot pattern and leafy corners stands in.
 */
@Composable
fun HeritageSceneBackground(
    art: DrawableResource?,
    modifier: Modifier = Modifier,
    emeraldWash: Boolean = false,
    readabilityScrim: Boolean = false,
) {
    Box(modifier.fillMaxSize().background(HeritagePalette.emerald)) {
        if (art != null) {
            Image(
                painterResource(art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (emeraldWash) {
                // Home: the scene shows behind the header, then deepens to emerald so the section titles on it
                // stay readable (as in the reference).
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.3f to Color.Transparent,
                            0.48f to HeritagePalette.emeraldDeep.copy(alpha = 0.72f),
                            1f to HeritagePalette.emeraldDeep.copy(alpha = 0.86f),
                        ),
                    ),
                )
            }
            if (readabilityScrim) {
                // Even emerald veil: the scene still shows, but text drawn on it reads like on the Home lower half.
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to HeritagePalette.emeraldDeep.copy(alpha = 0.62f),
                            1f to HeritagePalette.emeraldDeep.copy(alpha = 0.74f),
                        ),
                    ),
                )
            }
            return@Box
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to HeritagePalette.emeraldDeep,
                    0.35f to HeritagePalette.emerald,
                    0.7f to Color(0xFF03504F),
                    1f to HeritagePalette.emeraldDeep,
                ),
            )
            // Warm light pools, like sun through the canopy.
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF2E7D5B).copy(alpha = 0.45f), Color.Transparent), center = Offset(size.width * 0.85f, size.height * 0.12f), radius = size.width * 0.7f),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.85f, size.height * 0.12f),
            )
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF1F6B57).copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width * 0.1f, size.height * 0.62f), radius = size.width * 0.8f),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.1f, size.height * 0.62f),
            )
            kolamDots()
            leafCluster(Offset(0f, 0f), 1f, 1f)
            leafCluster(Offset(size.width, 0f), -1f, 1f)
            leafCluster(Offset(0f, size.height * 0.72f), 1f, 1f, scale = 0.8f)
            leafCluster(Offset(size.width, size.height * 0.55f), -1f, 1f, scale = 0.7f)
        }
    }
}

/** Faint kolam-style dot lattice with small diamonds; decorative only. */
private fun DrawScope.kolamDots() {
    val step = 46f * density / 2.6f * 2.6f
    val dot = Color(0xFFE9C46A).copy(alpha = 0.07f)
    var y = step / 2
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) step / 2 else step
        while (x < size.width) {
            drawCircle(dot, radius = 1.6f * density, center = Offset(x, y))
            x += step
        }
        y += step * 0.8f
        row++
    }
}

private fun DrawScope.leafCluster(origin: Offset, sx: Float, sy: Float, scale: Float = 1f) {
    val base = size.width * 0.22f * scale
    val shades = listOf(Color(0xFF0E5A3A), Color(0xFF1B7A43), Color(0xFF2E8B3E), Color(0xFF0A4B33))
    val angles = listOf(20f, 45f, 70f, 5f, 95f, 32f, 58f)
    angles.forEachIndexed { i, a ->
        val len = base * (0.75f + (i % 3) * 0.18f)
        rotate(if (sx > 0) a else 180f - a, pivot = origin) {
            val p = Path().apply {
                moveTo(origin.x, origin.y)
                quadraticTo(origin.x + len * 0.5f, origin.y - len * 0.22f * sy, origin.x + len, origin.y)
                quadraticTo(origin.x + len * 0.5f, origin.y + len * 0.22f * sy, origin.x, origin.y)
            }
            drawPath(p, shades[i % shades.size].copy(alpha = 0.9f))
        }
    }
}
