package com.tamixa.game.tangram

import kotlin.math.max
import kotlin.math.min

/** Stage of the level ladder; also sets how many hint steps the child may use. */
enum class TangramDifficulty(val maxHintSteps: Int) {
    Easy(12),
    Beginner(10),
    Intermediate(8),
    Advanced(6),
    Master(4),
}

/**
 * The traditional pieces, cut from one square of side 2√2 (total area 8). Vertices are counter-clockwise
 * in puzzle units with the small-triangle leg = 1.
 */
enum class TangramPieceType(val code: Char, baseVertices: List<Vec2>) {
    LargeTriangle('L', listOf(Vec2(0.0, 0.0), Vec2(2.0, 0.0), Vec2(0.0, 2.0))),
    MediumTriangle('M', listOf(Vec2(0.0, 0.0), Vec2(2.0, 0.0), Vec2(1.0, 1.0))),
    SmallTriangle('S', listOf(Vec2(0.0, 0.0), Vec2(1.0, 0.0), Vec2(0.0, 1.0))),
    Square('Q', listOf(Vec2(0.0, 0.0), Vec2(1.0, 0.0), Vec2(1.0, 1.0), Vec2(0.0, 1.0))),
    Parallelogram('P', listOf(Vec2(0.0, 0.0), Vec2(1.0, 0.0), Vec2(2.0, 1.0), Vec2(1.0, 1.0))),
    ;

    /** Vertices relative to the piece centroid (rotation / flip happen around the centroid). */
    val centeredVertices: List<Vec2> = TangramGeometry.centroid(baseVertices).let { c -> baseVertices.map { it - c } }

    val area: Double = TangramGeometry.area(baseVertices)

    /** Distance from the centroid to the farthest vertex. */
    val radius: Double = centeredVertices.maxOf { it.length() }

    /** World polygon (counter-clockwise) for a pose. */
    fun polygon(pose: TangramPose): List<Vec2> {
        val pts = centeredVertices.map { v ->
            val f = if (pose.flipped) Vec2(-v.x, v.y) else v
            f.rotated(pose.rotation) + pose.center
        }
        return if (pose.flipped) pts.reversed() else pts
    }

    /** The pose that reproduces [polygon] exactly, or null if the polygon is not this piece. */
    fun poseOf(polygon: List<Vec2>, tolerance: Double = 1e-6): TangramPose? {
        if (polygon.size != centeredVertices.size) return null
        val center = TangramGeometry.centroid(polygon)
        for (flipped in listOf(false, true)) {
            for (rotation in 0 until 8) {
                val pose = TangramPose(rotation, flipped, center)
                if (TangramGeometry.sameVertexSet(polygon(pose), polygon, tolerance)) return pose
            }
        }
        return null
    }

    companion object {
        fun fromCode(code: Char): TangramPieceType =
            entries.firstOrNull { it.code == code } ?: throw IllegalArgumentException("Unknown tangram piece '$code'")

        /** The seven pieces, in tray order. Piece ids are indices into this list. */
        val SET: List<TangramPieceType> = listOf(
            LargeTriangle, LargeTriangle, MediumTriangle, SmallTriangle, SmallTriangle, Square, Parallelogram,
        )

        /** Total area of the seven pieces (= area of every target silhouette). */
        const val TOTAL_AREA = 8.0
    }
}

/** Rotation in 45° steps (0..7), mirror flag, and centroid position. */
data class TangramPose(val rotation: Int, val flipped: Boolean, val center: Vec2)

/** One piece of a level's reference solution. */
data class TangramSlot(val type: TangramPieceType, val pose: TangramPose, val polygon: List<Vec2>)

data class TangramLevel(
    val number: Int,
    val shapeKey: String,
    val difficulty: TangramDifficulty,
    /** Reference solution; the target silhouette is exactly the union of these seven polygons. */
    val slots: List<TangramSlot>,
    /** Slot indices that start already placed (beginner help). */
    val prePlacedSlots: List<Int>,
    /** Number of distinct tilings the generator found (capped); more = more forgiving. */
    val solutionCount: Int,
) {
    val id: String = "tangram_level_" + number.toString().padStart(3, '0')
    val width: Double = slots.maxOf { s -> s.polygon.maxOf { it.x } }
    val height: Double = slots.maxOf { s -> s.polygon.maxOf { it.y } }
    val targetVertices: List<Vec2> = slots.flatMap { it.polygon }.distinctBy { roundKey(it) }
    val isNamedShape: Boolean get() = shapeKey != TangramLevels.MYSTERY_KEY
}

private fun roundKey(v: Vec2): Pair<Long, Long> = Pair((v.x * 1e6).toLong(), (v.y * 1e6).toLong())

/** All levels, parsed once from [TangramLevelData]. */
object TangramLevels {
    const val MYSTERY_KEY = "mystery"

    val all: List<TangramLevel> by lazy { TangramLevelData.specs.map(::parse) }

    val count: Int get() = TangramLevelData.specs.size

    fun byNumber(number: Int): TangramLevel? = all.getOrNull(number - 1)

    internal fun parse(spec: TangramLevelSpec): TangramLevel {
        val raw = spec.solution.split(';').map { part ->
            val type = TangramPieceType.fromCode(part[0])
            val nums = part.substring(2).split(',').map { it.trim().toDouble() }
            require(nums.size % 2 == 0) { "Level ${spec.number}: odd coordinate list" }
            type to nums.chunked(2).map { Vec2(it[0], it[1]).rotated(spec.displayRotation) }
        }
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        raw.forEach { (_, pts) -> pts.forEach { minX = min(minX, it.x); minY = min(minY, it.y) } }
        val origin = Vec2(minX, minY)
        val slots = raw.map { (type, pts) ->
            val poly = TangramGeometry.counterClockwise(pts.map { it - origin })
            val pose = type.poseOf(poly) ?: error("Level ${spec.number}: polygon is not a ${type.name}")
            TangramSlot(type, pose, type.polygon(pose))
        }
        val pre = spec.prePlaced.split(',').filter { it.isNotBlank() }.map { it.trim().toInt() }
        return TangramLevel(spec.number, spec.shapeKey, spec.difficulty, slots, pre, max(spec.solutionCount, 1))
    }
}
