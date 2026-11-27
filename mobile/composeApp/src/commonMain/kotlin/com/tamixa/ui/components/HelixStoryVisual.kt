package com.tamixa.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Royal-gold hologram colours for the spinning helix (same family as the Home storybook's gold). */
internal object HoloColors {
    val Gold = Color(0xFFE9C46A)
    val GoldLight = Color(0xFFFFF1B8)
    val GoldSoft = Color(0xFFF6DC93)
    val GoldDeep = Color(0xFF9A6B12)
    val Cream = Color(0xFFFFF8E1)
    val Night = Color(0xFF0B1430)
    // Bright day card (2026-11-23): white to warm cream, matching the storybook.
    val CardTop = Color(0xFFFFFFFF)
    val CardBottom = Color(0xFFFFEFD2)
}

private const val HelixTiles = 9
private const val HelixStepDegrees = 40f
private const val HelixTurnMillis = 9_000

/** Tiles are ~44 dp wide (zoomed 2.2x for crops of one cover), so small decodes are plenty and much cheaper to draw. */
private const val HelixDecodePx = 256

/**
 * A spinning gold hologram "helix staircase": [imageUrls] (a story's own pictures) climb around a glowing core above an
 * emitter pad. With several pictures each tile shows one of them; with a single picture (a plain story's cover) the
 * tiles show different parts of it. Everything is drawn in one Canvas from one clock (no recomposition per frame);
 * tiles are drawn back to front by depth. Still when the system asks for reduced motion.
 */
@Composable
internal fun HelixStoryVisual(imageUrls: List<String>, modifier: Modifier = Modifier) {
    val context = LocalPlatformContext.current
    val painters: List<Painter> = imageUrls.map { url ->
        key(url) {
            val request = remember(url) { ImageRequest.Builder(context).data(url).size(HelixDecodePx).build() }
            rememberAsyncImagePainter(request)
        }
    }
    val animate = !platformIsReduceMotionEnabled()
    val spin: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "helix").animateFloat(
            0f, 360f, infiniteRepeatable(tween(HelixTurnMillis, easing = LinearEasing)), label = "helixSpin",
        )
    } else remember { mutableFloatStateOf(20f) }
    val cropsOfOne = painters.size == 1
    Canvas(modifier) {
        val turn = spin.value
        drawEmitter(turn)
        // Back half of the spiral, then the core, then the front half (so the core passes between them).
        drawTiles(turn, painters, cropsOfOne, front = false)
        drawCore()
        drawTiles(turn, painters, cropsOfOne, front = true)
    }
}

/** Pad with a rippling ring and a soft cone of light rising from it. */
private fun DrawScope.drawEmitter(turn: Float) {
    val cx = size.width / 2f
    val padY = size.height - 16.dp.toPx()
    val padW = size.width * 0.72f
    val padH = 20.dp.toPx()
    // Cone of light.
    val cone = Path().apply {
        moveTo(cx - padW * 0.16f, padY)
        lineTo(cx + padW * 0.16f, padY)
        lineTo(cx + padW * 0.5f, 6.dp.toPx())
        lineTo(cx - padW * 0.5f, 6.dp.toPx())
        close()
    }
    drawPath(cone, Brush.verticalGradient(listOf(Color.Transparent, HoloColors.Gold.copy(alpha = 0.30f)), startY = 0f, endY = padY))
    // Pad.
    drawOval(
        Brush.radialGradient(listOf(HoloColors.GoldLight, HoloColors.Gold, HoloColors.GoldDeep), center = Offset(cx, padY), radius = padW / 2f),
        topLeft = Offset(cx - padW / 2f, padY - padH / 2f), size = Size(padW, padH),
    )
    drawOval(HoloColors.Gold.copy(alpha = 0.25f), topLeft = Offset(cx - padW * 0.6f, padY - padH * 0.9f), size = Size(padW * 1.2f, padH * 1.8f))
    // Ripple: three per turn, growing and fading.
    val r = (turn / 120f) % 1f
    val rw = padW * (0.5f + r * 0.9f)
    val rh = padH * (0.5f + r * 0.9f)
    drawOval(
        HoloColors.GoldLight.copy(alpha = (1f - r) * 0.8f),
        topLeft = Offset(cx - rw / 2f, padY - rh / 2f), size = Size(rw, rh), style = Stroke(1.5.dp.toPx()),
    )
}

/** The bright vertical core the tiles climb around. */
private fun DrawScope.drawCore() {
    val cx = size.width / 2f
    val top = 8.dp.toPx()
    val bottom = size.height - 22.dp.toPx()
    val brush = Brush.verticalGradient(listOf(Color.Transparent, HoloColors.GoldLight, Color.Transparent), startY = top, endY = bottom)
    drawLine(brush, Offset(cx, top), Offset(cx, bottom), strokeWidth = 8.dp.toPx(), alpha = 0.25f, cap = StrokeCap.Round)
    drawLine(brush, Offset(cx, top), Offset(cx, bottom), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
}

private class HelixTile(val index: Int, val x: Float, val y: Float, val depth: Float, val facing: Float)

private fun DrawScope.drawTiles(turn: Float, painters: List<Painter>, cropsOfOne: Boolean, front: Boolean) {
    val cx = size.width / 2f
    val radius = size.width * 0.30f
    val tileW = 44.dp.toPx()
    val tileH = 34.dp.toPx()
    val top = 10.dp.toPx() + tileH / 2f
    val bottom = size.height - 36.dp.toPx()
    val tiles = (0 until HelixTiles).map { i ->
        val a = ((i * HelixStepDegrees + turn) * PI / 180.0).toFloat()
        HelixTile(
            index = i,
            x = cx + radius * sin(a),
            y = bottom - (bottom - top) * i / (HelixTiles - 1),
            depth = cos(a),
            facing = abs(cos(a)),
        )
    }.filter { (it.depth >= 0f) == front }.sortedBy { it.depth }
    val corner = CornerRadius(5.dp.toPx())
    for (t in tiles) {
        val near = (t.depth + 1f) / 2f // 0 = back, 1 = front
        val s = 0.78f + 0.22f * near
        val w = tileW * s * (0.3f + 0.7f * t.facing) // thin when seen edge-on
        val h = tileH * s
        val left = t.x - w / 2f
        val topY = t.y - h / 2f
        val alpha = 0.45f + 0.55f * near
        val clip = Path().apply { addRoundRect(RoundRect(left, topY, left + w, topY + h, corner)) }
        clipPath(clip) {
            translate(left, topY) {
                val p = painters.getOrNull(if (cropsOfOne) 0 else t.index % max(1, painters.size))
                if (p != null) {
                    if (cropsOfOne) drawPicture(p, Size(w, h), zoom = 2.2f, fx = (t.index % 3) / 2f, fy = ((t.index / 3) % 3) / 2f, alpha = alpha)
                    else drawPicture(p, Size(w, h), zoom = 1f, fx = 0.5f, fy = 0.5f, alpha = alpha)
                } else {
                    drawRect(HoloColors.GoldDeep.copy(alpha = alpha), size = Size(w, h))
                }
                // Hologram tint, darker towards the back.
                drawRect(HoloColors.Gold.copy(alpha = 0.10f), size = Size(w, h))
                drawRect(HoloColors.Night.copy(alpha = (1f - near) * 0.35f), size = Size(w, h))
            }
        }
        drawRoundRect(
            HoloColors.GoldLight.copy(alpha = 0.35f + 0.5f * near),
            topLeft = Offset(left, topY), size = Size(w, h), cornerRadius = corner, style = Stroke(1.dp.toPx()),
        )
    }
}

/** Draws [p] covering [dst] (centre-crop), zoomed by [zoom] and positioned by [fx]/[fy] (0..1) inside the tile. */
private fun DrawScope.drawPicture(p: Painter, dst: Size, zoom: Float, fx: Float, fy: Float, alpha: Float) {
    val src = p.intrinsicSize
    if (src.isUnspecified || src.width <= 0f || src.height <= 0f) return
    val sc = max(dst.width / src.width, dst.height / src.height) * zoom
    val dw = src.width * sc
    val dh = src.height * sc
    translate(-(dw - dst.width) * fx, -(dh - dst.height) * fy) {
        with(p) { draw(Size(dw, dh), alpha = alpha) }
    }
}
