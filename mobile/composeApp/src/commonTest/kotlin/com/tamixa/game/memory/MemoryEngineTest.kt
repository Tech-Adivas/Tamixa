package com.tamixa.game.memory

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Gameplay rules and edge cases: matching, mismatch timing, hints, restart, pause and completion. */
class MemoryEngineTest {
    private fun level(n: Int) = MemoryLevels.byNumber(n)!!

    private fun started(n: Int, seed: Int = 7): MemoryGameState {
        val s = MemoryEngine.generateLevel(level(n), Random(seed))
        return MemoryEngine.endPreview(s, s.token)
    }

    /** Ids of the two cards of one pair that is still hidden. */
    private fun hiddenPair(s: MemoryGameState): Pair<Int, Int> {
        val cards = s.cards.filter { !it.isMatched }.groupBy { it.pairId }.values.first()
        return cards[0].id to cards[1].id
    }

    /** Two unmatched cards with different pictures. */
    private fun differentCards(s: MemoryGameState): Pair<Int, Int> {
        val open = s.cards.filter { !it.isMatched }
        val a = open.first()
        val b = open.first { it.pairId != a.pairId }
        return a.id to b.id
    }

    private fun solve(start: MemoryGameState): MemoryGameState {
        var s = start
        while (!s.isCompleted) {
            val (a, b) = hiddenPair(s)
            s = MemoryEngine.flipCard(MemoryEngine.flipCard(s, a), b)
        }
        return s
    }

    @Test
    fun levelOneHasFourCardsAndLevelTwentyHasFortyFour() {
        assertEquals(4, MemoryEngine.generateLevel(level(1)).cards.size)
        assertEquals(44, MemoryEngine.generateLevel(level(20)).cards.size)
    }

    @Test
    fun everyCardHasExactlyOnePartnerOnEveryLevel() {
        MemoryLevels.all.forEach { lv ->
            repeat(5) { seed ->
                val cards = MemoryEngine.generateCards(lv, Random(seed))
                assertEquals(lv.cardCount, cards.size)
                assertEquals((0 until lv.cardCount).toList(), cards.map { it.id }.sorted(), "unique ids")
                val groups = cards.groupBy { it.pairId }
                assertEquals(lv.pairs, groups.size)
                groups.values.forEach { pair ->
                    assertEquals(2, pair.size)
                    assertEquals(pair[0].picture, pair[1].picture)
                }
                assertEquals(lv.pairs, cards.map { it.picture.glyph }.toSet().size, "each picture used by one pair only")
            }
        }
    }

    @Test
    fun everyLevelCanBeCompleted() {
        MemoryLevels.all.forEach { lv ->
            val done = solve(started(lv.number))
            assertTrue(done.isCompleted)
            assertEquals(lv.pairs, done.matchedPairs)
            assertEquals(lv.pairs, done.moves, "perfect play = one move per pair")
            assertTrue(done.cards.all { it.isMatched })
            assertEquals(3, MemoryEngine.calculateStars(lv, done.moves))
        }
    }

    @Test
    fun shuffleChangesLayoutBetweenStarts() {
        val layouts = (1..10).map { seed -> MemoryEngine.generateLevel(level(10), Random(seed)).cards.map { it.picture.glyph } }
        assertTrue(layouts.toSet().size > 1)
    }

    @Test
    fun previewShowsEverythingThenHidesIt() {
        val s = MemoryEngine.generateLevel(level(3), Random(1))
        assertEquals(MemoryPhase.Preview, s.phase)
        assertTrue(s.cards.all { s.isShowingFace(it) })
        // Taps during preview are ignored.
        assertSame(s, MemoryEngine.flipCard(s, 0))
        val playing = MemoryEngine.endPreview(s, s.token)
        assertEquals(MemoryPhase.Playing, playing.phase)
        assertTrue(playing.cards.none { playing.isShowingFace(it) })
    }

    @Test
    fun matchingPairStaysFaceUpAndCounts() {
        val s0 = started(2)
        val (a, b) = hiddenPair(s0)
        val s1 = MemoryEngine.flipCard(s0, a)
        assertEquals(a, s1.selectedId)
        assertEquals(0, s1.moves)
        assertIs<MemoryEvent.Flipped>(s1.lastEvent)
        val s2 = MemoryEngine.flipCard(s1, b)
        assertEquals(1, s2.moves)
        assertEquals(1, s2.matchedPairs)
        assertNull(s2.selectedId)
        assertTrue(s2.card(a)!!.isMatched && s2.card(b)!!.isMatched)
        assertIs<MemoryEvent.Matched>(s2.lastEvent)
        assertEquals(MemoryPhase.Playing, s2.phase)
    }

    @Test
    fun matchedCardsCannotBeSelectedOrMatchedAgain() {
        val s0 = started(3)
        val (a, b) = hiddenPair(s0)
        val s1 = MemoryEngine.flipCard(MemoryEngine.flipCard(s0, a), b)
        assertSame(s1, MemoryEngine.flipCard(s1, a))
        assertSame(s1, MemoryEngine.flipCard(s1, b))
        assertEquals(1, s1.matchedPairs)
    }

    @Test
    fun sameCardTwiceAndRapidRepeatTapsAreIgnored() {
        val s0 = started(3)
        val s1 = MemoryEngine.flipCard(s0, 0)
        val again = MemoryEngine.flipCard(MemoryEngine.flipCard(s1, 0), 0)
        assertSame(s1, again)
        assertEquals(0, again.moves)
    }

    @Test
    fun unknownCardIdIsIgnored() {
        val s = started(1)
        assertSame(s, MemoryEngine.flipCard(s, 999))
        assertSame(s, MemoryEngine.flipCard(s, -1))
    }

    @Test
    fun mismatchBlocksThirdCardThenFlipsBack() {
        val s0 = started(4)
        val (a, b) = differentCards(s0)
        val s1 = MemoryEngine.flipCard(MemoryEngine.flipCard(s0, a), b)
        val phase = assertIs<MemoryPhase.Mismatch>(s1.phase)
        assertEquals(setOf(a, b), setOf(phase.firstId, phase.secondId))
        assertEquals(1, s1.moves)
        assertTrue(s1.isShowingFace(s1.card(a)!!) && s1.isShowingFace(s1.card(b)!!))

        // A third card can't be turned during the comparison, and hints wait too.
        val third = s1.cards.first { it.id != a && it.id != b }.id
        assertSame(s1, MemoryEngine.flipCard(s1, third))
        assertSame(s1, MemoryEngine.useHint(s1))

        // A stale token (e.g. from before a restart) does nothing.
        assertSame(s1, MemoryEngine.resolveMismatch(s1, s1.token - 1))

        val s2 = MemoryEngine.resolveMismatch(s1, s1.token)
        assertEquals(MemoryPhase.Playing, s2.phase)
        assertFalse(s2.card(a)!!.isFaceUp)
        assertFalse(s2.card(b)!!.isFaceUp)
        assertEquals(0, s2.matchedPairs)
        // Resolving twice is harmless.
        assertSame(s2, MemoryEngine.resolveMismatch(s2, s1.token))
    }

    @Test
    fun hintShowsOneHiddenPairWithoutMatchingIt() {
        val s0 = started(5)
        val s1 = MemoryEngine.useHint(s0, Random(3))
        val hint = assertIs<MemoryPhase.Hinting>(s1.phase)
        val first = s1.card(hint.firstId)!!
        val second = s1.card(hint.secondId)!!
        assertEquals(first.pairId, second.pairId)
        assertFalse(first.isMatched || second.isMatched)
        assertTrue(s1.isShowingFace(first) && s1.isShowingFace(second))
        assertEquals(MemoryEngine.HINTS_PER_LEVEL - 1, s1.hintsLeft)
        assertEquals(0, s1.moves)
        // No overlapping hints and no taps while it shows.
        assertSame(s1, MemoryEngine.useHint(s1))
        assertSame(s1, MemoryEngine.flipCard(s1, 0))

        val s2 = MemoryEngine.endHint(s1, s1.token)
        assertEquals(MemoryPhase.Playing, s2.phase)
        assertFalse(s2.isShowingFace(first))
    }

    @Test
    fun hintNeverRevealsMatchedCards() {
        var s = started(2)
        // Match all but the last pair.
        repeat(level(2).pairs - 1) {
            val (a, b) = hiddenPair(s)
            s = MemoryEngine.flipCard(MemoryEngine.flipCard(s, a), b)
        }
        val h = MemoryEngine.useHint(s)
        val hint = assertIs<MemoryPhase.Hinting>(h.phase)
        assertFalse(h.card(hint.firstId)!!.isMatched)
        assertFalse(h.card(hint.secondId)!!.isMatched)
    }

    @Test
    fun hintWithOneCardTurnedClearsItFirst() {
        val s0 = started(3)
        val s1 = MemoryEngine.flipCard(s0, 0)
        val s2 = MemoryEngine.useHint(s1)
        assertIs<MemoryPhase.Hinting>(s2.phase)
        assertNull(s2.selectedId)
        assertFalse(s2.card(0)!!.isFaceUp)
        assertEquals(0, s2.moves)
    }

    @Test
    fun hintsRunOutAndAreUnavailableAfterCompletion() {
        var s = started(6)
        repeat(MemoryEngine.HINTS_PER_LEVEL) {
            s = MemoryEngine.useHint(s)
            s = MemoryEngine.endHint(s, s.token)
        }
        assertEquals(0, s.hintsLeft)
        assertSame(s, MemoryEngine.useHint(s))
        val done = solve(started(1))
        assertFalse(done.canUseHint)
        assertSame(done, MemoryEngine.useHint(done))
    }

    @Test
    fun pauseFreezesPlayAndClock() {
        val s0 = started(3)
        val paused = MemoryEngine.pauseGame(s0)
        assertTrue(paused.paused)
        assertSame(paused, MemoryEngine.flipCard(paused, 0))
        assertSame(paused, MemoryEngine.useHint(paused))
        assertSame(paused, MemoryEngine.tick(paused, 1000))
        val resumed = MemoryEngine.resumeGame(paused)
        assertFalse(resumed.paused)
        assertEquals(1000, MemoryEngine.tick(resumed, 1000).elapsedMs)
    }

    @Test
    fun pauseDuringComparisonKeepsTheMismatchUntilResolved() {
        val s0 = started(4)
        val (a, b) = differentCards(s0)
        val s1 = MemoryEngine.pauseGame(MemoryEngine.flipCard(MemoryEngine.flipCard(s0, a), b))
        assertIs<MemoryPhase.Mismatch>(s1.phase)
        val s2 = MemoryEngine.resolveMismatch(MemoryEngine.resumeGame(s1), s1.token)
        assertEquals(MemoryPhase.Playing, s2.phase)
        assertTrue(s2.cards.none { it.isFaceUp })
    }

    @Test
    fun clockOnlyRunsWhilePlaying() {
        val preview = MemoryEngine.generateLevel(level(1))
        assertSame(preview, MemoryEngine.tick(preview, 1000))
        val done = solve(started(1))
        assertSame(done, MemoryEngine.tick(done, 1000))
    }

    @Test
    fun restartResetsEverythingAndInvalidatesPendingTimers() {
        val s0 = started(4)
        val (a, b) = differentCards(s0)
        val s1 = MemoryEngine.tick(MemoryEngine.flipCard(MemoryEngine.flipCard(s0, a), b), 5000)
        val restarted = MemoryEngine.restartLevel(s1, Random(99))
        assertEquals(MemoryPhase.Preview, restarted.phase)
        assertEquals(0, restarted.moves)
        assertEquals(0, restarted.matchedPairs)
        assertEquals(0L, restarted.elapsedMs)
        assertEquals(MemoryEngine.HINTS_PER_LEVEL, restarted.hintsLeft)
        assertNull(restarted.selectedId)
        assertFalse(restarted.paused)
        assertEquals(s1.round + 1, restarted.round)
        assertNotEquals(s1.token, restarted.token)
        assertTrue(restarted.cards.none { it.isMatched || it.isFaceUp })
        // The mismatch timer from before the restart can't touch the new board.
        assertSame(restarted, MemoryEngine.resolveMismatch(restarted, s1.token))
        assertSame(restarted, MemoryEngine.endPreview(restarted, s1.token))
    }

    @Test
    fun finalPairCompletesTheLevel() {
        var s = started(2)
        repeat(level(2).pairs - 1) {
            val (a, b) = hiddenPair(s)
            s = MemoryEngine.flipCard(MemoryEngine.flipCard(s, a), b)
        }
        assertFalse(s.isCompleted)
        val (a, b) = hiddenPair(s)
        val done = MemoryEngine.flipCard(MemoryEngine.flipCard(s, a), b)
        assertTrue(done.isCompleted)
        assertEquals(MemoryEvent.Completed, done.lastEvent)
        assertSame(done, MemoryEngine.flipCard(done, a))
        assertSame(done, MemoryEngine.pauseGame(done))
    }

    @Test
    fun levelTwentyIsPlayableEndToEndWithMistakes() {
        var s = started(20, seed = 42)
        assertEquals(44, s.cards.size)
        // A few wrong guesses first.
        repeat(3) {
            val (a, b) = differentCards(s)
            s = MemoryEngine.flipCard(MemoryEngine.flipCard(s, a), b)
            s = MemoryEngine.resolveMismatch(s, s.token)
        }
        val done = solve(s)
        assertTrue(done.isCompleted)
        assertEquals(22, done.matchedPairs)
        assertEquals(25, done.moves)
        assertTrue(done.moves >= 0)
    }
}
