package com.tamixa.school

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Shape check for handwriting practice: compares the child's ink with the letter's shape on a small grid.
 * Not handwriting recognition and not stroke order — it answers "does this ink look like the letter?":
 *  - precision: share of the ink that lies on (near) the letter;
 *  - coverage: share of the letter that the ink passes over.
 * Both must be high, so a scribble (low precision) or a part of the letter (low coverage) does not pass.
 */

/** A square boolean grid in normalized board space: cell (x, y) covers [x/n, (x+1)/n). */
class ShapeGrid(val n: Int, val cells: BooleanArray = BooleanArray(n * n)) {
    operator fun get(x: Int, y: Int) = cells[y * n + x]
    fun set(x: Int, y: Int) { if (x in 0 until n && y in 0 until n) cells[y * n + x] = true }
    val count: Int get() = cells.count { it }

    /** Bounding box (minX, minY, maxX, maxY) in cells, or null when empty. */
    fun bounds(): IntArray? {
        var x0 = n; var y0 = n; var x1 = -1; var y1 = -1
        for (y in 0 until n) for (x in 0 until n) if (this[x, y]) {
            x0 = min(x0, x); y0 = min(y0, y); x1 = max(x1, x); y1 = max(y1, y)
        }
        return if (x1 < 0) null else intArrayOf(x0, y0, x1, y1)
    }

    /** Every cell within [r] cells of a set cell. */
    fun dilate(r: Int): ShapeGrid {
        val out = ShapeGrid(n)
        for (y in 0 until n) for (x in 0 until n) if (this[x, y]) {
            for (dy in -r..r) for (dx in -r..r) if (dx * dx + dy * dy <= r * r) out.set(x + dx, y + dy)
        }
        return out
    }
}

enum class CheckMode {
    /** Trace: the ink must lie on the letter where it is drawn. */
    InPlace,
    /** Free writing: the ink may be anywhere and any size; it is fitted to the letter's box first. */
    FitToLetter,
}

data class ShapeScore(val precision: Float, val coverage: Float, val passed: Boolean)

object HandwritingCheck {
    /**
     * Tolerances per mode, calibrated on the emulator (2026-11-16) with a 96-cell grid:
     * free writing — correct அ 0.97 / 0.90, scribble 0.64 / 0.54, a wrong letter-like drawing 0.60 / 0.56,
     * இ 0.55 / 0.39 (precision / coverage). Tracing is in place, so it can be more forgiving.
     */
    data class Tolerance(val precisionRadius: Int, val coverageRadius: Int, val minPrecision: Float, val minCoverage: Float)

    val TRACE = Tolerance(precisionRadius = 4, coverageRadius = 4, minPrecision = 0.75f, minCoverage = 0.6f)
    val FREE_WRITING = Tolerance(precisionRadius = 2, coverageRadius = 3, minPrecision = 0.78f, minCoverage = 0.72f)

    fun toleranceFor(mode: CheckMode) = if (mode == CheckMode.InPlace) TRACE else FREE_WRITING

    /** Rasterizes normalized (0..1) strokes into [n]×[n] cells, sampling each segment densely. */
    fun rasterize(strokes: List<List<Pair<Float, Float>>>, n: Int, map: (Float, Float) -> Pair<Float, Float> = { x, y -> x to y }): ShapeGrid {
        val grid = ShapeGrid(n)
        for (stroke in strokes) {
            if (stroke.isEmpty()) continue
            var (px, py) = map(stroke[0].first, stroke[0].second)
            grid.set((px * n).toInt(), (py * n).toInt())
            for (i in 1 until stroke.size) {
                val (qx, qy) = map(stroke[i].first, stroke[i].second)
                val dist = sqrt((qx - px) * (qx - px) + (qy - py) * (qy - py)) * n
                val steps = max(1, (dist * 2).roundToInt())
                for (s in 1..steps) {
                    val t = s.toFloat() / steps
                    grid.set(((px + (qx - px) * t) * n).toInt(), ((py + (qy - py) * t) * n).toInt())
                }
                px = qx; py = qy
            }
        }
        return grid
    }

    fun score(
        letter: ShapeGrid,
        strokes: List<List<Pair<Float, Float>>>,
        mode: CheckMode,
        tolerance: Tolerance = toleranceFor(mode),
    ): ShapeScore {
        val n = letter.n
        val fail = ShapeScore(0f, 0f, false)
        if (strokes.all { it.size < 2 } || letter.count == 0) return fail
        val map: (Float, Float) -> Pair<Float, Float> = when (mode) {
            CheckMode.InPlace -> { x, y -> x to y }
            CheckMode.FitToLetter -> {
                val lb = letter.bounds() ?: return fail
                val xs = strokes.flatten().map { it.first }
                val ys = strokes.flatten().map { it.second }
                val ix0 = xs.min(); val ix1 = xs.max(); val iy0 = ys.min(); val iy1 = ys.max()
                // A dot or a single line is not a letter.
                if (ix1 - ix0 < 0.03f || iy1 - iy0 < 0.03f) return fail
                val lx0 = lb[0] / n.toFloat(); val ly0 = lb[1] / n.toFloat()
                val lw = (lb[2] + 1) / n.toFloat() - lx0; val lh = (lb[3] + 1) / n.toFloat() - ly0
                ({ x, y -> (lx0 + (x - ix0) / (ix1 - ix0) * lw) to (ly0 + (y - iy0) / (iy1 - iy0) * lh) })
            }
        }
        val ink = rasterize(strokes, n, map)
        val inkCount = ink.count
        if (inkCount == 0) return fail
        val nearLetter = letter.dilate(tolerance.precisionRadius)
        val reach = ink.dilate(tolerance.coverageRadius)
        var onLetter = 0
        var covered = 0
        for (i in 0 until n * n) {
            if (ink.cells[i] && nearLetter.cells[i]) onLetter++
            if (letter.cells[i] && reach.cells[i]) covered++
        }
        val precision = onLetter.toFloat() / inkCount
        val coverage = covered.toFloat() / letter.count
        return ShapeScore(precision, coverage, precision >= tolerance.minPrecision && coverage >= tolerance.minCoverage)
    }
}
