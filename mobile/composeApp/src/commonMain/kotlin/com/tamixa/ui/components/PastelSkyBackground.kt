package com.tamixa.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.tamixa.ui.theme.TamixaPastel

/**
 * Light "Pastel Sky" page background (approved Home mock): sky-blue gradient, a lavender glow in the
 * bottom-right corner, puffy white clouds and a few soft sparkles. Static, so it is cheap on low-RAM devices.
 */
@Composable
fun PastelSkyBackground(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(TamixaPastel.skyBrush())) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Lavender glow, bottom-right (and a faint one top-right behind the mascot).
            drawCircle(
                Brush.radialGradient(
                    listOf(TamixaPastel.lavenderCorner, TamixaPastel.lavenderCorner.copy(alpha = 0f)),
                    center = Offset(w * 1.0f, h * 0.98f),
                    radius = w * 0.75f,
                ),
                radius = w * 0.75f,
                center = Offset(w * 1.0f, h * 0.98f),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(TamixaPastel.lavenderCorner.copy(alpha = 0.7f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.12f),
                    radius = w * 0.35f,
                ),
                radius = w * 0.35f,
                center = Offset(w * 0.85f, h * 0.12f),
            )
            // Clouds: top band (behind logo / greeting), then smaller ones down the page edges.
            cloud(Offset(w * 0.50f, h * 0.035f), w * 0.46f, alpha = 0.95f)
            cloud(Offset(w * 0.08f, h * 0.075f), w * 0.36f, alpha = 0.75f)
            cloud(Offset(w * 0.92f, h * 0.22f), w * 0.34f, alpha = 0.7f)
            cloud(Offset(w * 0.02f, h * 0.36f), w * 0.30f, alpha = 0.6f)
            cloud(Offset(w * 1.00f, h * 0.52f), w * 0.30f, alpha = 0.55f)
            cloud(Offset(w * 0.00f, h * 0.68f), w * 0.32f, alpha = 0.55f)
            cloud(Offset(w * 0.98f, h * 0.84f), w * 0.30f, alpha = 0.5f)
            // Soft sparkles.
            sparkle(Offset(w * 0.86f, h * 0.045f), w * 0.022f)
            sparkle(Offset(w * 0.30f, h * 0.18f), w * 0.014f)
            sparkle(Offset(w * 0.95f, h * 0.40f), w * 0.016f)
            sparkle(Offset(w * 0.06f, h * 0.58f), w * 0.014f)
        }
    }
}

/** Puffy cumulus: union of a few bumps on a flat rounded base, with a soft halo around it. */
private fun DrawScope.cloud(center: Offset, width: Float, alpha: Float) {
    val path = Path().apply {
        fun bump(dx: Float, dy: Float, r: Float) =
            addOval(Rect(Offset(center.x + dx * width, center.y + dy * width), r * width))
        bump(-0.30f, 0.02f, 0.20f)
        bump(-0.08f, -0.10f, 0.28f)
        bump(0.18f, -0.04f, 0.22f)
        bump(0.36f, 0.05f, 0.15f)
        addRoundRect(
            RoundRect(
                left = center.x - 0.48f * width,
                top = center.y,
                right = center.x + 0.50f * width,
                bottom = center.y + 0.20f * width,
                cornerRadius = CornerRadius(0.10f * width),
            ),
        )
    }
    // Halo: the same shape slightly larger and very faint, twice, for a soft edge.
    listOf(1.10f to 0.18f, 1.05f to 0.28f).forEach { (k, a) ->
        scale(k, pivot = center) { drawPath(path, Color.White.copy(alpha = a * alpha)) }
    }
    drawPath(
        path,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = alpha), Color(0xFFEAF3FF).copy(alpha = alpha * 0.85f)),
            startY = center.y - 0.38f * width,
            endY = center.y + 0.20f * width,
        ),
    )
}

/** Four-point twinkle. */
private fun DrawScope.sparkle(center: Offset, r: Float) {
    val p = Path().apply {
        moveTo(center.x, center.y - r * 2)
        quadraticTo(center.x, center.y, center.x + r * 2, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r * 2)
        quadraticTo(center.x, center.y, center.x - r * 2, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r * 2)
        close()
    }
    drawPath(p, Color.White.copy(alpha = 0.9f))
}
