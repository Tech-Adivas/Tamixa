package com.tamixa.game.worddetective

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

data class Cell(val row: Int, val col: Int)

/** Directions a word may run. The last four read backwards (advanced levels only). */
enum class Direction(val dr: Int, val dc: Int) {
    Right(0, 1), Down(1, 0), DownRight(1, 1), UpRight(-1, 1),
    Left(0, -1), Up(-1, 0), UpLeft(-1, -1), DownLeft(1, -1);

    companion object {
        val FORWARD = listOf(Right, Down)
        val WITH_DIAGONAL = listOf(Right, Down, DownRight)
        val ALL_FORWARD = listOf(Right, Down, DownRight, UpRight)
        val ALL = entries.toList()
    }
}

/** A target word and the exact cells where it was placed. */
data class PlacedWord(val word: DetectiveWord, val tokens: List<String>, val cells: List<Cell>, val direction: Direction)

data class Puzzle(val size: Int, val grid: List<List<String>>, val placed: List<PlacedWord>) {
    fun tile(c: Cell): String = grid[c.row][c.col]
}

/**
 * Builds a word-search grid from already-tokenised words. Every grid is validated before it is returned: each target
 * appears exactly once (in any of the 8 directions, forwards or backwards), so no target is unfindable or ambiguous.
 * Invalid grids are regenerated; if a word list can't be placed at all, null is returned.
 */
object PuzzleGenerator {
    fun generate(
        words: List<Pair<DetectiveWord, List<String>>>,
        size: Int,
        directions: List<Direction>,
        fillers: List<String>,
        random: Random,
        attempts: Int = 40,
    ): Puzzle? {
        require(size in 3..10)
        if (words.isEmpty() || words.any { it.second.isEmpty() || it.second.size > size }) return null
        // Longest first places most reliably.
        val ordered = words.sortedByDescending { it.second.size }
        repeat(attempts) {
            val grid = Array(size) { arrayOfNulls<String>(size) }
            val placed = mutableListOf<PlacedWord>()
            var budget = STEP_BUDGET
            // Backtracking: try each word's spots in random order; undo and try the next spot when a later word is stuck.
            fun placeFrom(index: Int): Boolean {
                if (index == ordered.size) return true
                val (word, tokens) = ordered[index]
                for ((d, cells) in options(grid, tokens, directions).shuffled(random)) {
                    if (--budget < 0) return false
                    val before = cells.map { grid[it.row][it.col] }
                    cells.forEachIndexed { i, cell -> grid[cell.row][cell.col] = tokens[i] }
                    placed += PlacedWord(word, tokens, cells, d)
                    if (placeFrom(index + 1)) return true
                    placed.removeAt(placed.lastIndex)
                    cells.forEachIndexed { i, cell -> grid[cell.row][cell.col] = before[i] }
                }
                return false
            }
            if (!placeFrom(0)) return@repeat
            val filled = grid.map { row -> row.map { it ?: fillers[random.nextInt(fillers.size)] } }
            val puzzle = Puzzle(size, filled, placed.sortedBy { p -> words.indexOfFirst { it.first.id == p.word.id } })
            if (isValid(puzzle)) return puzzle
        }
        return null
    }

    /** Placement steps per attempt before starting over with a fresh random order. */
    private const val STEP_BUDGET = 4_000

    /** Every spot where [tokens] fits: cells empty or already holding the same tile (words may cross on a shared tile). */
    private fun options(grid: Array<Array<String?>>, tokens: List<String>, directions: List<Direction>): List<Pair<Direction, List<Cell>>> {
        val size = grid.size
        return buildList {
            for (d in directions) for (r in 0 until size) for (c in 0 until size) {
                val endR = r + d.dr * (tokens.size - 1)
                val endC = c + d.dc * (tokens.size - 1)
                if (endR !in 0 until size || endC !in 0 until size) continue
                val cells = tokens.indices.map { Cell(r + d.dr * it, c + d.dc * it) }
                if (cells.withIndex().all { (i, cell) -> grid[cell.row][cell.col].let { it == null || it == tokens[i] } }) add(d to cells)
            }
        }
    }

    /** Each target occurs exactly once in the grid (counting a line and its reverse as one occurrence). */
    fun isValid(puzzle: Puzzle): Boolean = puzzle.placed.all { p ->
        val occ = occurrences(puzzle, p.tokens)
        occ.size == 1 && occ.first() == p.cells.toSet()
    }

    /** Distinct cell sets where [tokens] can be read in a straight line. */
    fun occurrences(puzzle: Puzzle, tokens: List<String>): Set<Set<Cell>> {
        val n = puzzle.size
        val found = mutableSetOf<Set<Cell>>()
        for (d in Direction.entries) for (r in 0 until n) for (c in 0 until n) {
            val cells = tokens.indices.map { Cell(r + d.dr * it, c + d.dc * it) }
            if (cells.all { it.row in 0 until n && it.col in 0 until n } && cells.indices.all { puzzle.tile(cells[it]) == tokens[it] }) {
                found += cells.toSet()
            }
        }
        return found
    }

    /**
     * The straight line of cells from [start] towards [end], snapped to the nearest of the 8 directions (so a slightly
     * wobbly finger still selects a clean line). Ends at the grid edge.
     */
    fun line(start: Cell, end: Cell, size: Int): List<Cell> {
        val dr = end.row - start.row
        val dc = end.col - start.col
        if (dr == 0 && dc == 0) return listOf(start)
        val len = max(abs(dr), abs(dc))
        val (sr, sc) = when {
            abs(dr) * 2 < abs(dc) -> 0 to sign(dc)
            abs(dc) * 2 < abs(dr) -> sign(dr) to 0
            else -> sign(dr) to sign(dc)
        }
        return (0..len).map { Cell(start.row + sr * it, start.col + sc * it) }
            .takeWhile { it.row in 0 until size && it.col in 0 until size }
    }

    private fun sign(v: Int) = if (v > 0) 1 else if (v < 0) -1 else 0
}
