package com.tamixa.ui.screen.tangram

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Small drawing helpers shared by the puzzle games (Tangram pieces, sparkles, Memory Match card stars).
 * Screen chrome uses the app's own components ([com.tamixa.ui.components.FrostedSurface] etc.).
 */

/** Bright piece colours, one per piece id (sky, orange, pink, navy, yellow, mint, coral). Also used for confetti. */
internal val TangramPieceColors = listOf(
    Color(0xFF4FB3F6), // large 1 — sky blue
    Color(0xFFFF9A3C), // large 2 — orange
    Color(0xFFFF6FA8), // medium — pink
    Color(0xFF3B4FB0), // small 1 — navy
    Color(0xFFFFD23F), // small 2 — yellow
    Color(0xFF4FD1A5), // square — mint
    Color(0xFFFF7B6B), // parallelogram — coral
)

internal fun Color.lighten(f: Float): Color = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)

internal fun Color.darken(f: Float): Color = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

private val StarLight = Color(0xFFFFE08A)
private val StarMid = Color(0xFFFFC857)
private val StarEdge = Color(0xFFC48A2C)

internal fun starPath(center: Offset, outer: Float, inner: Float = outer * 0.45f, points: Int = 5): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI.toFloat() / 2 + i * PI.toFloat() / points
        val p = center + Offset(cos(a), sin(a)) * r
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

internal fun DrawScope.drawGoldStar(center: Offset, r: Float, alpha: Float = 1f) {
    drawPath(starPath(center, r), Brush.radialGradient(listOf(StarLight, StarMid), center, r), alpha = alpha)
    drawPath(starPath(center, r), StarEdge.copy(alpha = alpha), style = Stroke(width = r * 0.12f))
}
