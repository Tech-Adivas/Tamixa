package com.tamixa.game.tangram

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Gameplay rules: drag/drop, rotate, flip, snapping, overlap/boundary checks, completion, hints, progress. */
class TangramEngineTest {
    private fun level(n: Int) = TangramLevels.byNumber(n)!!

    /** Turn [id] (in the tray) to the slot's flip + rotation using the real rotate / flip actions. */
    private fun orient(state: TangramGameState, id: Int, slot: TangramSlot): TangramGameState {
        var s = state
        if (s.piece(id).flipped != slot.pose.flipped) s = TangramEngine.flip(s, id)
        var guard = 0
        while (s.piece(id).rotation != slot.pose.rotation && guard++ < 8) s = TangramEngine.rotate(s, id, clockwise = false)
        return s
    }

    /** Plays a level like a child would: every free piece is turned, dragged near its spot and dropped. */
    private fun playThrough(lv: TangramLevel, nudge: Vec2 = Vec2(0.3, -0.25)): TangramGameState {
        var s = TangramEngine.newGame(lv)
        val used = s.pieces.filter { it.locked }.map { it.id }.toMutableSet()
        lv.slots.forEachIndexed { index, slot ->
            if (index in lv.prePlacedSlots) return@forEachIndexed
            val piece = s.pieces.first { it.type == slot.type && it.id !in used && !it.onBoard }
            used += piece.id
            s = orient(s, piece.id, slot)
            s = TangramEngine.drop(s, piece.id, slot.pose.center + nudge)
            val e = s.lastEvent
            assertIs<TangramEvent.Placed>(e, "level ${lv.number}: piece ${piece.type} did not snap")
            assertTrue(e.exact, "level ${lv.number}: ${piece.type} snapped but not onto its spot")
        }
        return s
    }

    @Test
    fun everyLevelCanBeCompletedByDraggingAndSnapping() {
        TangramLevels.all.forEach { lv ->
            val s = playThrough(lv)
            assertTrue(s.solved, "level ${lv.number} not detected as solved")
            assertEquals(7, s.placedCount)
        }
    }

    @Test
    fun prePlacedPiecesAreLockedAndInPlace() {
        val lv = level(1)
        val s = TangramEngine.newGame(lv)
        val locked = s.pieces.filter { it.locked }
        assertEquals(lv.prePlacedSlots.size, locked.size)
        locked.forEach { p -> assertTrue(TangramEngine.isExactSlot(lv, p, p.center!!)) }
        val moved = TangramEngine.drop(s, locked.first().id, null)
        assertEquals(s, moved, "locked pieces cannot be moved")
    }

    @Test
    fun rotateIs45DegreeStepsAroundTheCentreAndFullTurnReturns() {
        val p = TangramPieceState(0, TangramPieceType.LargeTriangle, center = Vec2(3.0, 3.0))
        val start = p.polygon()!!
        val once = p.copy(spin = 1).polygon()!!
        assertEquals(TangramGeometry.area(start), TangramGeometry.area(once), 1e-9)
        val c0 = TangramGeometry.centroid(start)
        val c1 = TangramGeometry.centroid(once)
        assertEquals(c0.x, c1.x, 1e-9)
        assertEquals(c0.y, c1.y, 1e-9)
        assertFalse(TangramGeometry.sameVertexSet(start, once))
        assertTrue(TangramGeometry.sameVertexSet(start, p.copy(spin = 8).polygon()!!))
        assertTrue(TangramGeometry.sameVertexSet(start, p.copy(spin = -8).polygon()!!))
    }

    @Test
    fun rotateAndFlipActionsUpdatePiecesInTheTray() {
        var s = TangramEngine.newGame(level(25))
        s = TangramEngine.rotate(s, 6)
        assertEquals(7, s.piece(6).rotation)
        s = TangramEngine.flip(s, 6)
        assertTrue(s.piece(6).flipped)
        assertEquals(2, s.moves)
        assertEquals(6, s.selectedId)
    }

    @Test
    fun flipMirrorsTheParallelogramButNotTheSquare() {
        val at = Vec2(2.0, 2.0)
        val para = TangramPieceType.Parallelogram
        val a = para.polygon(TangramPose(0, false, at))
        val b = para.polygon(TangramPose(0, true, at))
        assertFalse(TangramGeometry.sameVertexSet(a, b), "flip must mirror the parallelogram")
        assertEquals(TangramGeometry.area(a), TangramGeometry.area(b), 1e-12)
        assertTrue(TangramGeometry.signedArea(b) > 0, "flipped polygon must stay counter-clockwise")
        val sq = TangramPieceType.Square
        assertTrue(TangramGeometry.sameVertexSet(sq.polygon(TangramPose(0, false, at)), sq.polygon(TangramPose(0, true, at))))
    }

    @Test
    fun dropNearTheRightSpotSnapsExactly() {
        val lv = level(21)
        val slot = lv.slots.first { it.type == TangramPieceType.LargeTriangle }
        var s = orient(TangramEngine.newGame(lv), 0, slot)
        s = TangramEngine.drop(s, 0, slot.pose.center + Vec2(-0.45, 0.4))
        assertEquals(slot.pose.center, s.piece(0).center)
        assertEquals(TangramEvent.Placed(0, exact = true), s.lastEvent)
    }

    @Test
    fun overlappingDropBouncesBack() {
        val lv = level(21)
        val slot = lv.slots.first { it.type == TangramPieceType.LargeTriangle }
        var s = orient(TangramEngine.newGame(lv), 0, slot)
        s = TangramEngine.drop(s, 0, slot.pose.center)
        s = orient(s, 1, slot)
        s = TangramEngine.drop(s, 1, slot.pose.center)
        // The second large triangle may snap to the other large spot, never on top of the first.
        val second = s.piece(1).polygon()
        if (second != null) assertFalse(TangramGeometry.overlaps(second, s.piece(0).polygon()!!))
        val polys = s.pieces.mapNotNull { it.polygon() }
        for (i in polys.indices) for (j in i + 1 until polys.size) assertFalse(TangramGeometry.overlaps(polys[i], polys[j]))
    }

    @Test
    fun dropOnTopOfAPlacedPieceIsRejected() {
        val lv = level(21)
        var s = TangramEngine.newGame(lv)
        val sq = lv.slots.first { it.type == TangramPieceType.Square }
        s = TangramEngine.drop(s, 5, sq.pose.center)
        assertNotNull(s.piece(5).center)
        // A small triangle dropped right on the square's centre with nothing nearby that fits there.
        val trial = TangramEngine.isValidPlacement(
            s, 3, TangramPieceType.SmallTriangle.polygon(TangramPose(0, false, sq.pose.center)),
        )
        assertFalse(trial, "overlap must be invalid")
    }

    @Test
    fun outsideTheOutlineIsRejected() {
        val lv = level(30)
        val s0 = TangramEngine.newGame(lv)
        val far = TangramEngine.drop(s0, 2, Vec2(lv.width + 3.0, lv.height + 3.0))
        assertNull(far.piece(2).center)
        assertIs<TangramEvent.Bounced>(far.lastEvent)
        // Half in, half out is not allowed either.
        val edge = TangramPieceType.Square.polygon(TangramPose(0, false, Vec2(-0.25, lv.height / 2)))
        assertFalse(TangramEngine.isInsideTarget(lv, edge))
    }

    @Test
    fun bouncedPieceKeepsItsPreviousBoardPosition() {
        val lv = level(21)
        val slot = lv.slots.first { it.type == TangramPieceType.Square }
        var s = TangramEngine.drop(TangramEngine.newGame(lv), 5, slot.pose.center)
        val before = s.piece(5).center
        s = TangramEngine.drop(s, 5, Vec2(-9.0, -9.0))
        assertEquals(before, s.piece(5).center)
    }

    @Test
    fun droppingOnTheTrayReturnsThePiece() {
        val lv = level(21)
        val slot = lv.slots.first { it.type == TangramPieceType.Square }
        var s = TangramEngine.drop(TangramEngine.newGame(lv), 5, slot.pose.center)
        s = TangramEngine.drop(s, 5, null)
        assertNull(s.piece(5).center)
        assertIs<TangramEvent.ReturnedToTray>(s.lastEvent)
    }

    @Test
    fun completionNeedsAllPiecesNoGapsAndNoOverlap() {
        val lv = level(12)
        val polys = lv.slots.map { it.polygon }
        assertTrue(TangramEngine.isSolved(lv, polys))
        assertFalse(TangramEngine.isSolved(lv, polys.drop(1)), "a missing piece is not solved")
        assertFalse(TangramEngine.isSolved(lv, polys.dropLast(1) + listOf(polys.first())), "duplicate = overlap + gap")
        val shifted = polys.mapIndexed { i, p -> if (i == 0) p.map { it + Vec2(0.0, 0.5) } else p }
        assertFalse(TangramEngine.isSolved(lv, shifted), "a gap is not solved")
    }

    @Test
    fun anyValidArrangementCountsNotOnlyTheReference() {
        // Swapping the two identical large triangles (or small ones) is still a solution.
        val lv = level(1)
        val polys = lv.slots.map { it.polygon }
        assertTrue(TangramEngine.isSolved(lv, polys.reversed()))
    }

    @Test
    fun hintsGoPieceThenSpotThenDirectionThenPlace() {
        val lv = level(21)
        var s = TangramEngine.newGame(lv)
        s = TangramEngine.hint(s)
        val h = assertNotNull(s.hint)
        assertEquals(1, h.step)
        assertEquals(TangramPieceType.LargeTriangle, s.piece(h.pieceId).type)
        assertEquals(h.pieceId, s.selectedId)
        s = TangramEngine.hint(s)
        assertEquals(2, s.hint?.step)
        s = TangramEngine.hint(s)
        assertEquals(3, s.hint?.step)
        assertNull(s.piece(h.pieceId).center, "steps 1–3 only guide, they do not move the piece")
        s = TangramEngine.hint(s)
        assertNull(s.hint)
        assertTrue(TangramEngine.isExactSlot(lv, s.piece(h.pieceId), s.piece(h.pieceId).center!!))
        assertEquals(4, s.hintStepsUsed)
        assertFalse(s.solved, "one hint never solves the whole puzzle")
    }

    @Test
    fun hintPointsAtAPieceThatIsInTheWay() {
        val lv = level(21)
        val bigSlot = lv.slots.indexOfFirst { it.type == TangramPieceType.LargeTriangle }
        // The square is dropped onto a large triangle's spot: valid, but blocks that spot.
        var s = TangramEngine.drop(TangramEngine.newGame(lv), 5, lv.slots[bigSlot].pose.center)
        assertNotNull(s.piece(5).center)
        assertFalse(TangramEngine.isExactSlot(lv, s.piece(5), s.piece(5).center!!))
        // Everything that still has a free spot goes there.
        lv.slots.forEachIndexed { i, slot ->
            if (i !in TangramEngine.freeSlots(s)) return@forEachIndexed
            val piece = s.pieces.firstOrNull { it.type == slot.type && !it.onBoard } ?: return@forEachIndexed
            s = TangramEngine.drop(orient(s, piece.id, slot), piece.id, slot.pose.center)
        }
        assertFalse(s.solved)
        s = TangramEngine.hint(s)
        assertEquals(TangramHint(1, 5, null), s.hint)
        s = TangramEngine.hint(s)
        assertNull(s.piece(5).center, "step 2 lifts the blocking piece back to the tray")
    }

    @Test
    fun hintStepsAreLimitedPerStage() {
        val master = TangramLevels.all.last { it.difficulty == TangramDifficulty.Master }
        var s = TangramEngine.newGame(master)
        repeat(20) { s = TangramEngine.hint(s) }
        assertEquals(TangramDifficulty.Master.maxHintSteps, s.hintStepsUsed)
        assertEquals(0, s.hintStepsLeft)
    }

    @Test
    fun starsAreFriendlyAndNeverZero() {
        assertEquals(3, TangramEngine.stars(0))
        assertEquals(3, TangramEngine.stars(2))
        assertEquals(2, TangramEngine.stars(3))
        assertEquals(2, TangramEngine.stars(6))
        assertEquals(1, TangramEngine.stars(7))
        assertEquals(1, TangramEngine.stars(100))
    }

    @Test
    fun resetKeepsHintCountButClearsTheBoard() {
        val lv = level(21)
        var s = TangramEngine.hint(TangramEngine.newGame(lv))
        s = TangramEngine.drop(s, 5, lv.slots.first { it.type == TangramPieceType.Square }.pose.center)
        s = TangramEngine.reset(s)
        assertEquals(0, s.placedCount)
        assertEquals(1, s.hintStepsUsed)
    }

    // --- progress ---

    @Test
    fun finishingALevelUnlocksTheNext() {
        var p = TangramProgress()
        assertEquals(1, p.highestUnlocked)
        assertTrue(p.isUnlocked(1))
        assertFalse(p.isUnlocked(2))
        p = p.withResult(1, moves = 9, hintSteps = 0)
        assertTrue(p.isUnlocked(2))
        assertFalse(p.isUnlocked(3))
        assertEquals(3, p.resultFor(1)?.stars)
    }

    @Test
    fun replayKeepsTheBestResult() {
        val p = TangramProgress().withResult(1, 10, 0).withResult(1, 7, 9)
        val r = p.resultFor(1)!!
        assertEquals(3, r.stars)
        assertEquals(7, r.bestMoves)
        assertEquals(0, r.fewestHintSteps)
        assertEquals(3, p.totalStars)
    }

    @Test
    fun progressEncodingRoundTripsAndSurvivesGarbage() {
        val p = TangramProgress().withResult(1, 10, 0).withResult(2, 12, 4).withResult(3, 30, 9)
        assertEquals(p, TangramProgress.decode(p.encode()))
        assertEquals(TangramProgress(), TangramProgress.decode(""))
        assertEquals(TangramProgress(), TangramProgress.decode("nonsense"))
        assertEquals(1, TangramProgress.decode("v1|1:3:4:0,xx,999:3:1:1,2:9:1:1").results.size)
    }

    @Test
    fun progressIsPersistedThroughPreferences() = runTest {
        val prefs = FakeTangramPreferences()
        val store = TangramProgressStore(prefs)
        assertEquals(1, store.load().highestUnlocked)
        assertEquals(2, store.recordCompletion(level = 1, moves = 11, hintSteps = 4))
        assertNotEquals("", prefs.tangram)
        val reopened = TangramProgressStore(prefs).load()
        assertEquals(2, reopened.resultFor(1)?.stars)
        assertTrue(reopened.isUnlocked(2))
    }
}
