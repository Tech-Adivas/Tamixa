package com.tamixa.game.memory

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * Picks how many columns the board uses on the current screen. The level's logical grid (or its transpose)
 * is used when it gives cards nearly as big as the best possible fit; otherwise the cards reflow. If even
 * the best fit would make cards smaller than [minCard], the board keeps comfortable cards and scrolls.
 * All sizes are in the same unit (dp).
 */
object MemoryBoardLayout {
    data class Fit(val columns: Int, val rows: Int, val cardSize: Float, val scrolls: Boolean)

    /** Prefer the level's own grid if its cards are at least this share of the best card size. */
    private const val LOGICAL_GRID_TOLERANCE = 0.85f

    fun fit(
        cardCount: Int,
        logicalRows: Int,
        logicalColumns: Int,
        width: Float,
        height: Float,
        gap: Float,
        minCard: Float,
        maxCard: Float,
    ): Fit {
        require(cardCount > 0)
        fun sizeFor(columns: Int): Float {
            val rows = ceil(cardCount / columns.toFloat()).toInt()
            val w = (width - gap * (columns - 1)) / columns
            val h = (height - gap * (rows - 1)) / rows
            return min(min(w, h), maxCard)
        }
        fun fitFor(columns: Int, size: Float, scrolls: Boolean = false) =
            Fit(columns, ceil(cardCount / columns.toFloat()).toInt(), size, scrolls)

        val candidates = (1..cardCount).map { it to sizeFor(it) }
        // Best size; ties go to the board with fewer empty slots in the last row.
        val best = candidates.maxWith(
            compareBy<Pair<Int, Float>> { it.second }.thenByDescending { (c, _) -> (c - cardCount % c) % c },
        )
        val logical = listOf(logicalColumns, logicalRows).distinct()
            .filter { it in 1..cardCount }
            .map { it to sizeFor(it) }
            .maxByOrNull { it.second }
        if (logical != null && logical.second >= minCard && logical.second >= best.second * LOGICAL_GRID_TOLERANCE) {
            return fitFor(logical.first, logical.second)
        }
        if (best.second >= minCard) return fitFor(best.first, best.second)

        // Too many cards for one screen: keep cards tappable and scroll vertically.
        val columns = floor((width + gap) / (minCard + gap)).toInt().coerceIn(1, cardCount)
        val size = min((width - gap * (columns - 1)) / columns, maxCard)
        return fitFor(columns, size, scrolls = true)
    }
}
