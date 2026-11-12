package com.tamixa.ui.edu.activity

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Shapes the games can draw without any picture (shape matching, logic puzzles, coloring). */
object ActivityShapes {
    const val STAR = "star"
    const val MOON = "moon"
    const val HEART = "heart"
    const val CIRCLE = "circle"
    const val SQUARE = "square"
    const val TRIANGLE = "triangle"
    const val DIAMOND = "diamond"
    const val ROSE = "rose"
    val ALL = setOf(STAR, MOON, HEART, CIRCLE, SQUARE, TRIANGLE, DIAMOND, ROSE)
}

/** "#E53935" / "E53935" / "#FFE53935" → colour; null when it isn't a hex colour. */
fun parseHexColor(raw: String?): Color? {
    val hex = raw?.trim()?.removePrefix("#") ?: return null
    val v = hex.toLongOrNull(16) ?: return null
    return when (hex.length) {
        6 -> Color(0xFF000000 or v)
        8 -> Color(v)
        else -> null
    }
}

/**
 * Draws [shape] filled with [fill]; [outlineOnly] draws just a dashed outline (an empty place to fit the shape into).
 * Unknown shapes draw a circle.
 */
@Composable
fun ShapeIcon(shape: String, fill: Color, modifier: Modifier = Modifier, outlineOnly: Boolean = false, ink: Color = Color(0xFF1E1A17)) {
    Canvas(modifier = modifier) {
        val side = min(size.width, size.height)
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        if (shape == ActivityShapes.ROSE) {
            drawRose(topLeft, side, fill, outlineOnly, ink)
            return@Canvas
        }
        val path = shapePath(shape, topLeft, side * 0.9f + 0f, side)
        if (outlineOnly) {
            drawPath(path, ink.copy(alpha = 0.55f), style = Stroke(width = side * 0.04f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(side * 0.08f, side * 0.06f))))
        } else {
            drawPath(path, fill, style = Fill)
            drawPath(path, ink, style = Stroke(width = side * 0.035f))
        }
    }
}

private fun shapePath(shape: String, topLeft: Offset, inner: Float, side: Float): Path {
    val pad = (side - inner) / 2f
    val l = topLeft.x + pad
    val t = topLeft.y + pad
    val s = inner
    val cx = l + s / 2f
    val cy = t + s / 2f
    return Path().apply {
        when (shape) {
            ActivityShapes.STAR -> {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) s / 2f else s / 4.6f
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat() + s * 0.04f
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            ActivityShapes.MOON -> {
                // A crescent: big circle minus a shifted circle.
                val outer = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(l + s * 0.06f, t + s * 0.06f), Size(s * 0.88f, s * 0.88f))) }
                val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(l + s * 0.32f, t - s * 0.02f), Size(s * 0.8f, s * 0.8f))) }
                op(outer, cut, androidx.compose.ui.graphics.PathOperation.Difference)
            }
            ActivityShapes.HEART -> {
                moveTo(cx, t + s * 0.92f)
                cubicTo(l - s * 0.1f, t + s * 0.5f, l + s * 0.1f, t, cx, t + s * 0.28f)
                cubicTo(l + s * 0.9f, t, l + s * 1.1f, t + s * 0.5f, cx, t + s * 0.92f)
                close()
            }
            ActivityShapes.SQUARE -> addRoundRect(androidx.compose.ui.geometry.RoundRect(l + s * 0.08f, t + s * 0.08f, l + s * 0.92f, t + s * 0.92f, s * 0.08f, s * 0.08f))
            ActivityShapes.TRIANGLE -> { moveTo(cx, t + s * 0.06f); lineTo(l + s * 0.96f, t + s * 0.9f); lineTo(l + s * 0.04f, t + s * 0.9f); close() }
            ActivityShapes.DIAMOND -> { moveTo(cx, t); lineTo(l + s * 0.9f, cy); lineTo(cx, t + s); lineTo(l + s * 0.1f, cy); close() }
            else -> addOval(androidx.compose.ui.geometry.Rect(Offset(l + s * 0.05f, t + s * 0.05f), Size(s * 0.9f, s * 0.9f)))
        }
    }
}

/** A simple rose: petals of overlapping circles around a centre, with a leaf. */
private fun DrawScope.drawRose(topLeft: Offset, side: Float, fill: Color, outlineOnly: Boolean, ink: Color) {
    val cx = topLeft.x + side / 2f
    val cy = topLeft.y + side * 0.45f
    val r = side * 0.2f
    // Leaf and stem.
    drawLine(Color(0xFF3E7B3A), Offset(cx, cy + r), Offset(cx, topLeft.y + side * 0.98f), strokeWidth = side * 0.05f)
    drawOval(Color(0xFF4F9A4A), Offset(cx, topLeft.y + side * 0.72f), Size(side * 0.22f, side * 0.11f))
    for (i in 0 until 6) {
        val a = i * PI / 3
        val c = Offset(cx + (r * 0.9f * cos(a)).toFloat(), cy + (r * 0.9f * sin(a)).toFloat())
        if (outlineOnly) drawCircle(ink.copy(alpha = 0.5f), r, c, style = Stroke(side * 0.025f))
        else {
            drawCircle(fill, r, c)
            drawCircle(ink.copy(alpha = 0.55f), r, c, style = Stroke(side * 0.02f))
        }
    }
    if (!outlineOnly) {
        drawCircle(fill, r * 0.9f, Offset(cx, cy))
        drawCircle(ink.copy(alpha = 0.55f), r * 0.55f, Offset(cx, cy), style = Stroke(side * 0.02f))
    }
}
