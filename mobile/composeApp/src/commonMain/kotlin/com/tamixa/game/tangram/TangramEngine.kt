package com.tamixa.game.tangram

import kotlin.math.abs

/** One of the seven pieces during play. [center] null = waiting in the tray. */
data class TangramPieceState(
    val id: Int,
    val type: TangramPieceType,
    /** Total 45° turns (unbounded so the UI can animate forwards); geometry uses [rotation]. */
    val spin: Int = 0,
    val flipped: Boolean = false,
    val center: Vec2? = null,
    /** Pre-placed helper piece: already correct, cannot be moved. */
    val locked: Boolean = false,
) {
    val rotation: Int get() = floorMod8(spin)
    val onBoard: Boolean get() = center != null
    fun poseAt(at: Vec2): TangramPose = TangramPose(rotation, flipped, at)
    fun polygon(): List<Vec2>? = center?.let { type.polygon(poseAt(it)) }
}

/**
 * Hint ladder for one piece: 1 = highlight the piece, 2 = highlight where it can go, 3 = show the direction
 * (arrow + outline in the right turn), 4 = place it. [slotIndex] null means "this piece is in the way" —
 * step 2 then lifts it back to the tray.
 */
data class TangramHint(val step: Int, val pieceId: Int, val slotIndex: Int?)

sealed interface TangramEvent {
    val pieceId: Int

    /** [exact] = landed exactly on a piece of the reference solution (UI shows a sparkle). */
    data class Placed(override val pieceId: Int, val exact: Boolean) : TangramEvent
    /** The drop would overlap or leave the outline; the piece went back to where it was. */
    data class Bounced(override val pieceId: Int) : TangramEvent
    data class ReturnedToTray(override val pieceId: Int) : TangramEvent
}

data class TangramGameState(
    val level: TangramLevel,
    val pieces: List<TangramPieceState>,
    val selectedId: Int? = null,
    val moves: Int = 0,
    val hintStepsUsed: Int = 0,
    val hint: TangramHint? = null,
    val solved: Boolean = false,
    val lastEvent: TangramEvent? = null,
    /** Increments on every event so the UI can react to repeated identical events. */
    val eventSerial: Int = 0,
) {
    val placedCount: Int get() = pieces.count { it.onBoard }
    val hintStepsLeft: Int get() = (level.difficulty.maxHintSteps - hintStepsUsed).coerceAtLeast(0)
    fun piece(id: Int): TangramPieceState = pieces[id]
}

/** Pure game rules; every function returns a new state. */
object TangramEngine {
    /** A dropped piece jumps to a matching solution spot within this distance (units) of its centre. */
    const val SLOT_SNAP_DISTANCE = 0.8
    /** A dropped piece's corner jumps onto a nearby outline / piece corner within this distance. */
    const val VERTEX_SNAP_DISTANCE = 0.45

    fun newGame(level: TangramLevel): TangramGameState {
        val pieces = TangramPieceType.SET.mapIndexed { id, type -> TangramPieceState(id, type) }.toMutableList()
        for (slotIndex in level.prePlacedSlots) {
            val slot = level.slots[slotIndex]
            val free = pieces.firstOrNull { it.type == slot.type && !it.onBoard } ?: continue
            pieces[free.id] = free.copy(
                spin = slot.pose.rotation,
                flipped = slot.pose.flipped,
                center = slot.pose.center,
                locked = true,
            )
        }
        return TangramGameState(level = level, pieces = pieces)
    }

    /** Start over; hint steps already used still count for the stars (fair and simple). */
    fun reset(state: TangramGameState): TangramGameState =
        newGame(state.level).copy(hintStepsUsed = state.hintStepsUsed, moves = state.moves)

    fun select(state: TangramGameState, id: Int?): TangramGameState {
        if (id != null && state.piece(id).locked) return state
        return state.copy(selectedId = id)
    }

    fun rotate(state: TangramGameState, id: Int, clockwise: Boolean = true): TangramGameState {
        val p = state.piece(id)
        if (p.locked || state.solved) return state
        return retransform(state, p.copy(spin = p.spin + if (clockwise) -1 else 1))
    }

    fun flip(state: TangramGameState, id: Int): TangramGameState {
        val p = state.piece(id)
        if (p.locked || state.solved) return state
        return retransform(state, p.copy(flipped = !p.flipped))
    }

    /** After a rotate/flip on the board, keep the piece if it still fits (with snapping), else send it to the tray. */
    private fun retransform(state: TangramGameState, changed: TangramPieceState): TangramGameState {
        val base = state.copy(selectedId = changed.id, moves = state.moves + 1)
        val center = changed.center ?: return base.replace(changed).finish(null)
        val fit = findPlacement(base, changed, center)
        return if (fit != null) {
            base.replace(changed.copy(center = fit)).finish(TangramEvent.Placed(changed.id, isExactSlot(base.level, changed, fit)))
        } else {
            base.replace(changed.copy(center = null)).finish(TangramEvent.ReturnedToTray(changed.id))
        }
    }

    /** Drop a dragged piece at [proposed] (board units), or null when released over the tray. */
    fun drop(state: TangramGameState, id: Int, proposed: Vec2?): TangramGameState {
        val p = state.piece(id)
        if (p.locked || state.solved) return state
        if (proposed == null) {
            val moved = p.onBoard
            return state.replace(p.copy(center = null)).copy(selectedId = id, moves = state.moves + if (moved) 1 else 0)
                .finish(TangramEvent.ReturnedToTray(id))
        }
        val fit = findPlacement(state, p, proposed)
            ?: return state.copy(selectedId = id).finish(TangramEvent.Bounced(id))
        return state.replace(p.copy(center = fit)).copy(selectedId = id, moves = state.moves + 1)
            .finish(TangramEvent.Placed(id, isExactSlot(state.level, p, fit)))
    }

    /**
     * Best valid centre near [proposed]: a matching solution spot first, then corner-to-corner snaps
     * (outline corners and other pieces' corners), then the raw position. Null when nothing fits.
     */
    fun findPlacement(state: TangramGameState, piece: TangramPieceState, proposed: Vec2): Vec2? {
        val raw = piece.type.polygon(piece.poseAt(proposed))
        val candidates = ArrayList<Pair<Double, Vec2>>()
        state.level.slots.forEach { slot ->
            if (slot.type == piece.type && sameOrientation(slot, raw, proposed)) {
                val d = (slot.pose.center - proposed).length()
                if (d <= SLOT_SNAP_DISTANCE) candidates.add(Pair(d - 100.0, slot.pose.center))
            }
        }
        val anchors = state.level.targetVertices +
            state.pieces.filter { it.id != piece.id }.flatMap { it.polygon().orEmpty() }
        for (v in raw) {
            for (a in anchors) {
                val delta = a - v
                val d = delta.length()
                if (d <= VERTEX_SNAP_DISTANCE) candidates.add(Pair(d, proposed + delta))
            }
        }
        candidates.add(Pair(VERTEX_SNAP_DISTANCE + 1.0, proposed))
        candidates.sortBy { it.first }
        val tried = ArrayList<Vec2>()
        for ((_, c) in candidates) {
            if (tried.any { (it - c).length() < 1e-7 }) continue
            tried.add(c)
            if (isValidPlacement(state, piece.id, piece.type.polygon(piece.poseAt(c)))) return c
        }
        return null
    }

    /** Fully inside the silhouette and not overlapping any other board piece. */
    fun isValidPlacement(state: TangramGameState, pieceId: Int, polygon: List<Vec2>): Boolean {
        if (!isInsideTarget(state.level, polygon)) return false
        return state.pieces.none { other ->
            other.id != pieceId && other.polygon()?.let { TangramGeometry.overlaps(it, polygon) } == true
        }
    }

    /** Area of the piece inside the silhouette = area of the piece (silhouette = union of non-overlapping slots). */
    fun isInsideTarget(level: TangramLevel, polygon: List<Vec2>): Boolean {
        val inside = level.slots.sumOf { TangramGeometry.convexIntersectionArea(polygon, it.polygon) }
        return inside >= TangramGeometry.area(polygon) - TangramGeometry.AREA_EPSILON
    }

    /**
     * Complete = all seven pieces used, each inside the silhouette, no two overlapping, and the covered
     * area equals the silhouette area (so no gap remains). Accepts any valid tiling, not just the reference.
     */
    fun isSolved(level: TangramLevel, polygons: List<List<Vec2>>): Boolean {
        if (polygons.size != TangramPieceType.SET.size) return false
        if (polygons.any { !isInsideTarget(level, it) }) return false
        for (i in polygons.indices) {
            for (j in i + 1 until polygons.size) {
                if (TangramGeometry.overlaps(polygons[i], polygons[j])) return false
            }
        }
        val covered = polygons.sumOf { p -> level.slots.sumOf { TangramGeometry.convexIntersectionArea(p, it.polygon) } }
        return abs(covered - TangramPieceType.TOTAL_AREA) < TangramGeometry.AREA_EPSILON * 10
    }

    fun isExactSlot(level: TangramLevel, piece: TangramPieceState, at: Vec2): Boolean {
        val poly = piece.type.polygon(piece.poseAt(at))
        return level.slots.any { it.type == piece.type && TangramGeometry.sameVertexSet(it.polygon, poly, 1e-4) }
    }

    /** Next hint step (see [TangramHint]). Does nothing when solved or out of hint steps. */
    fun hint(state: TangramGameState): TangramGameState {
        if (state.solved || state.hintStepsLeft <= 0) return state
        val current = state.hint?.takeIf { isHintStillUseful(state, it) }
        if (current == null) {
            val next = chooseHintTarget(state) ?: return state
            return state.copy(hint = next, selectedId = next.pieceId, hintStepsUsed = state.hintStepsUsed + 1)
        }
        val used = state.copy(hintStepsUsed = state.hintStepsUsed + 1)
        if (current.slotIndex == null) {
            // Piece in the way: step 2 gently lifts it back to the tray.
            val p = state.piece(current.pieceId)
            return used.replace(p.copy(center = null)).copy(hint = null).finish(TangramEvent.ReturnedToTray(p.id))
        }
        if (current.step < 3) return used.copy(hint = current.copy(step = current.step + 1))
        // Step 4: reveal this one piece.
        val slot = state.level.slots[current.slotIndex]
        val p = state.piece(current.pieceId)
        val placed = p.copy(spin = nearestSpin(p.spin, slot.pose.rotation), flipped = slot.pose.flipped, center = slot.pose.center)
        return used.replace(placed).copy(hint = null, selectedId = p.id, moves = state.moves + 1)
            .finish(TangramEvent.Placed(p.id, exact = true))
    }

    /** 3 stars with up to 2 hint steps, 2 stars up to 6, otherwise 1 — never 0, never time-based. */
    fun stars(hintStepsUsed: Int): Int = when {
        hintStepsUsed <= 2 -> 3
        hintStepsUsed <= 6 -> 2
        else -> 1
    }

    // --- internals ---

    private fun chooseHintTarget(state: TangramGameState): TangramHint? {
        val free = freeSlots(state)
        // Bigger pieces first — they decide the most.
        val order = state.pieces.filter { !it.onBoard && !it.locked }.sortedByDescending { it.type.area }
        for (p in order) {
            val slot = free.firstOrNull { state.level.slots[it].type == p.type }
            if (slot != null) return TangramHint(1, p.id, slot)
        }
        val blocker = state.pieces.firstOrNull { it.onBoard && !it.locked && !isExactSlot(state.level, it, it.center!!) }
        return blocker?.let { TangramHint(1, it.id, null) }
    }

    private fun isHintStillUseful(state: TangramGameState, h: TangramHint): Boolean {
        val p = state.piece(h.pieceId)
        if (h.slotIndex == null) return p.onBoard
        return !p.onBoard && h.slotIndex in freeSlots(state)
    }

    /** Solution slots that no board piece covers at all. */
    fun freeSlots(state: TangramGameState): List<Int> {
        val board = state.pieces.mapNotNull { it.polygon() }
        return state.level.slots.indices.filter { i ->
            board.none { TangramGeometry.overlaps(it, state.level.slots[i].polygon) }
        }
    }

    private fun sameOrientation(slot: TangramSlot, raw: List<Vec2>, rawCenter: Vec2): Boolean {
        val a = slot.polygon.map { it - slot.pose.center }
        val b = raw.map { it - rawCenter }
        return TangramGeometry.sameVertexSet(a, b, 1e-4)
    }

    private fun nearestSpin(current: Int, rotation: Int): Int {
        val base = current - floorMod8(current)
        return listOf(base + rotation - 8, base + rotation, base + rotation + 8).minBy { abs(it - current) }
    }

    private fun TangramGameState.replace(p: TangramPieceState): TangramGameState =
        copy(pieces = pieces.map { if (it.id == p.id) p else it })

    private fun TangramGameState.finish(event: TangramEvent?): TangramGameState {
        val polys = pieces.mapNotNull { it.polygon() }
        val done = polys.size == pieces.size && isSolved(level, polys)
        return copy(
            solved = done,
            hint = if (done) null else hint?.takeIf { isHintStillUseful(this, it) },
            lastEvent = event ?: lastEvent,
            eventSerial = if (event != null) eventSerial + 1 else eventSerial,
            selectedId = if (done) null else selectedId,
        )
    }
}
