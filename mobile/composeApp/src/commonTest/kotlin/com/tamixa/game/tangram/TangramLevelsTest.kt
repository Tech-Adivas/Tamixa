package com.tamixa.game.tangram

import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** Level database: geometry of every reference solution, uniqueness, and the difficulty ladder. */
class TangramLevelsTest {
    private val levels = TangramLevels.all

    @Test
    fun atLeastFiftyLevelsNumberedInOrder() {
        assertTrue(levels.size >= 50, "need at least 50 levels, have ${levels.size}")
        levels.forEachIndexed { i, lv ->
            assertEquals(i + 1, lv.number)
            assertEquals("tangram_level_" + (i + 1).toString().padStart(3, '0'), lv.id)
        }
    }

    @Test
    fun everyLevelUsesExactlyTheSevenTraditionalPieces() {
        val expected = TangramPieceType.SET.groupingBy { it }.eachCount()
        levels.forEach { lv ->
            assertEquals(expected, lv.slots.map { it.type }.groupingBy { it }.eachCount(), "level ${lv.number}")
            lv.slots.forEach { slot ->
                assertEquals(slot.type.area, TangramGeometry.area(slot.polygon), 1e-9, "level ${lv.number} ${slot.type}")
                assertNotNull(slot.type.poseOf(slot.polygon), "level ${lv.number}: slot is not a real ${slot.type}")
            }
        }
    }

    @Test
    fun referenceSolutionsTileTheSilhouetteWithoutOverlap() {
        levels.forEach { lv ->
            val polys = lv.slots.map { it.polygon }
            for (i in polys.indices) for (j in i + 1 until polys.size) {
                assertTrue(!TangramGeometry.overlaps(polys[i], polys[j]), "level ${lv.number}: slots $i and $j overlap")
            }
            assertEquals(TangramPieceType.TOTAL_AREA, polys.sumOf { TangramGeometry.area(it) }, 1e-9)
            assertTrue(TangramEngine.isSolved(lv, polys), "level ${lv.number}: reference solution not accepted")
        }
    }

    @Test
    fun piecesComeFromTheSameStandardSquare() {
        assertEquals(2.0, TangramPieceType.LargeTriangle.area, 1e-12)
        assertEquals(1.0, TangramPieceType.MediumTriangle.area, 1e-12)
        assertEquals(0.5, TangramPieceType.SmallTriangle.area, 1e-12)
        assertEquals(1.0, TangramPieceType.Square.area, 1e-12)
        assertEquals(1.0, TangramPieceType.Parallelogram.area, 1e-12)
        assertEquals(TangramPieceType.TOTAL_AREA, TangramPieceType.SET.sumOf { it.area }, 1e-12)
    }

    @Test
    fun noSilhouetteRepeatsAnEarlierOneEvenRotatedOrMirrored() {
        val seen = HashMap<List<Pair<Int, Int>>, Int>()
        TangramLevelData.specs.forEach { spec ->
            val key = canonicalSilhouette(spec)
            val earlier = seen[key]
            if (earlier != null) fail("level ${spec.number} repeats the silhouette of level $earlier")
            seen[key] = spec.number
        }
    }

    @Test
    fun namedShapesAreNotRepeated() {
        val named = levels.filter { it.isNamedShape }.map { it.shapeKey }
        assertEquals(named.size, named.toSet().size)
    }

    @Test
    fun allFiveStagesExistAndDifficultyNeverGoesDown() {
        assertEquals(TangramDifficulty.entries.toSet(), levels.map { it.difficulty }.toSet())
        levels.zipWithNext().forEach { (a, b) -> assertTrue(b.difficulty >= a.difficulty, "level ${b.number}") }
        assertTrue(levels.take(10).all { it.difficulty == TangramDifficulty.Easy })
        assertTrue(levels.subList(10, 20).all { it.difficulty == TangramDifficulty.Beginner })
    }

    @Test
    fun prePlacedHelpShrinksWithDifficulty() {
        levels.forEach { lv ->
            val n = lv.prePlacedSlots.size
            when (lv.difficulty) {
                TangramDifficulty.Easy -> assertTrue(n in 3..5, "level ${lv.number}: $n")
                TangramDifficulty.Beginner -> assertTrue(n in 1..3, "level ${lv.number}: $n")
                else -> assertEquals(0, n, "level ${lv.number}")
            }
        }
    }

    @Test
    fun displayRotationKeepsTheSquareUpright() {
        val square = levels.first { it.shapeKey == "square" }
        // Turned 45°, the classic square has axis-aligned sides of length 2√2.
        assertEquals(2 * kotlin.math.sqrt(2.0), square.width, 1e-9)
        assertEquals(2 * kotlin.math.sqrt(2.0), square.height, 1e-9)
    }

    // --- exact silhouette identity on the quarter-cell lattice (same as the generator) ---

    private fun canonicalSilhouette(spec: TangramLevelSpec): List<Pair<Int, Int>> {
        val atoms = HashSet<Pair<Int, Int>>() // atom centroid × 6, integer
        spec.solution.split(';').forEach { part ->
            val nums = part.substring(2).split(',').map { it.toDouble() }
            val poly = nums.chunked(2).map { Vec2(it[0], it[1]) }
            val minX = floor(poly.minOf { it.x }).toInt()
            val maxX = poly.maxOf { it.x }.toInt()
            val minY = floor(poly.minOf { it.y }).toInt()
            val maxY = poly.maxOf { it.y }.toInt()
            for (cx in minX until maxX) for (cy in minY until maxY) {
                for ((ox, oy) in listOf(3 to 1, 5 to 3, 3 to 5, 1 to 3)) {
                    val p = Vec2(cx + ox / 6.0, cy + oy / 6.0)
                    if (TangramGeometry.pointInPolygon(p, poly)) {
                        assertTrue(atoms.add(Pair(6 * cx + ox, 6 * cy + oy)), "level ${spec.number}: pieces overlap")
                    }
                }
            }
        }
        assertEquals(32, atoms.size, "level ${spec.number}: silhouette area must be 8")
        val syms: List<(Int, Int) -> Pair<Int, Int>> = listOf(
            { x, y -> x to y }, { x, y -> -y to x }, { x, y -> -x to -y }, { x, y -> y to -x },
            { x, y -> -x to y }, { x, y -> y to x }, { x, y -> x to -y }, { x, y -> -y to -x },
        )
        return syms.map { f ->
            val t = atoms.map { (x, y) -> f(x, y) }
            val mx = t.minOf { it.first }.let { it - (((it % 6) + 6) % 6) }
            val my = t.minOf { it.second }.let { it - (((it % 6) + 6) % 6) }
            t.map { (x, y) -> (x - mx) to (y - my) }.sortedWith(compareBy({ it.first }, { it.second }))
        }.minWithOrNull { a, b -> compareLists(a, b) }!!
    }

    private fun compareLists(a: List<Pair<Int, Int>>, b: List<Pair<Int, Int>>): Int {
        for (i in a.indices) {
            val c = compareValuesBy(a[i], b[i], { it.first }, { it.second })
            if (c != 0) return c
        }
        return 0
    }
}
