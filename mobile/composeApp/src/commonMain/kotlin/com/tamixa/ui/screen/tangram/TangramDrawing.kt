package com.tamixa.ui.screen.tangram

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import com.tamixa.game.tangram.TangramGeometry
import com.tamixa.game.tangram.TangramLevel
import com.tamixa.game.tangram.TangramPieceType
import com.tamixa.game.tangram.Vec2
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun List<Offset>.toPath(): Path = Path().apply {
    if (isEmpty()) return@apply
    moveTo(this@toPath[0].x, this@toPath[0].y)
    for (i in 1 until size) lineTo(this@toPath[i].x, this@toPath[i].y)
    close()
}

/**
 * Screen polygon of a piece. [angleDeg] is counter-clockwise in puzzle space (y up), [flipX] goes -1..1 while
 * the flip animates, [unitPx] = pixels per puzzle unit (already multiplied by any tray / lift scale).
 */
internal fun pieceScreenPolygon(
    type: TangramPieceType,
    center: Offset,
    angleDeg: Float,
    flipX: Float,
    unitPx: Float,
): List<Offset> {
    val a = angleDeg * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    return type.centeredVertices.map { v ->
        val x = v.x.toFloat() * flipX
        val y = v.y.toFloat()
        val rx = x * c - y * s
        val ry = x * s + y * c
        Offset(center.x + rx * unitPx, center.y - ry * unitPx)
    }
}

internal fun pointInScreenPolygon(p: Offset, poly: List<Offset>): Boolean =
    TangramGeometry.pointInPolygon(Vec2(p.x.toDouble(), p.y.toDouble()), poly.map { Vec2(it.x.toDouble(), it.y.toDouble()) })

/** Maps puzzle units to the board area and lays out the seven tray cells under it. */
internal class TangramBoardLayout(
    level: TangramLevel,
    val widthPx: Float,
    val heightPx: Float,
    paddingPx: Float,
    maxUnitPx: Float,
) {
    private val levelHeight = level.height.toFloat()
    val trayTop: Float = heightPx * 0.6f
    val unit: Float = min(
        maxUnitPx,
        min((widthPx - 2 * paddingPx) / level.width.toFloat(), (trayTop - 2 * paddingPx) / levelHeight),
    )
    private val originX = (widthPx - level.width.toFloat() * unit) / 2f
    private val originY = (trayTop - levelHeight * unit) / 2f
    val boardRect = Rect(0f, 0f, widthPx, trayTop)
    val trayRect = Rect(0f, trayTop + paddingPx / 2, widthPx, heightPx)

    fun toScreen(v: Vec2): Offset = Offset(originX + v.x.toFloat() * unit, originY + (levelHeight - v.y.toFloat()) * unit)

    fun toModel(o: Offset): Vec2 = Vec2(((o.x - originX) / unit).toDouble(), (levelHeight - (o.y - originY) / unit).toDouble())

    /** Tray cells for [count] waiting pieces: one centred row up to 4, otherwise two rows. */
    private fun columns(count: Int): Int = if (count <= 4) count.coerceAtLeast(1) else (count + 1) / 2
    private fun rows(count: Int): Int = if (count <= 4) 1 else 2
    private fun cellW(count: Int) = widthPx / maxOf(columns(count), 3)
    private fun cellH(count: Int) = trayRect.height / rows(count)

    /** Tray pieces are shrunk only as much as needed to fit their cell; they grow to full size when picked up. */
    fun trayScale(type: TangramPieceType, count: Int): Float =
        min(1f, 0.44f * min(cellW(count), cellH(count)) / (type.radius.toFloat() * unit))

    /** Centre of the [index]-th waiting piece when [count] pieces are in the tray (re-centres as pieces leave). */
    fun trayCenter(index: Int, count: Int): Offset {
        val cols = columns(count)
        val row = index / cols
        val inRow = if (row == rows(count) - 1) count - row * cols else cols
        val col = index - row * cols
        val cw = cellW(count)
        val rowStart = (widthPx - inRow * cw) / 2f
        return Offset(rowStart + cw * (col + 0.5f), trayRect.top + cellH(count) * (row + 0.5f))
    }
}

/**
 * Target silhouette without giving away the solution: thick light strokes first, then the fills on top,
 * so only the outer outline stays visible (inner edges are covered by the neighbouring fills).
 */
internal fun DrawScope.drawSilhouette(
    level: TangramLevel,
    toScreen: (Vec2) -> Offset,
    fill: Color,
    outline: Color,
    outlineWidth: Float,
) {
    val paths = level.slots.map { slot -> slot.polygon.map(toScreen).toPath() }
    paths.forEach { drawPath(it, outline, style = Stroke(width = outlineWidth, join = StrokeJoin.Round)) }
    paths.forEach {
        drawPath(it, fill)
        drawPath(it, fill, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
    }
}

/** Fits a level silhouette into [rect] (used by level tiles and the completion card). */
internal fun DrawScope.drawLevelThumbnail(level: TangramLevel, rect: Rect, fill: Color, pieces: Boolean = false) {
    val unit = min(rect.width / level.width.toFloat(), rect.height / level.height.toFloat())
    val ox = rect.left + (rect.width - level.width.toFloat() * unit) / 2f
    val oy = rect.top + (rect.height - level.height.toFloat() * unit) / 2f
    val map = { v: Vec2 -> Offset(ox + v.x.toFloat() * unit, oy + (level.height.toFloat() - v.y.toFloat()) * unit) }
    level.slots.forEachIndexed { i, slot ->
        val path = slot.polygon.map(map).toPath()
        val color = if (pieces) StorybookPieceColors[i % StorybookPieceColors.size] else fill
        drawPath(path, color)
        drawPath(path, if (pieces) Color.White.copy(alpha = 0.75f) else fill, style = Stroke(width = if (pieces) 2f else 1f))
    }
}
