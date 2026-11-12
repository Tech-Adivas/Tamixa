package com.tamixa.game.memory

import kotlin.random.Random

/** One card on the board. [id] is unique on the board; the two cards of a pair share [pairId]. */
data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val picture: MemoryPicture,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
)

/** What the board is doing. Card taps are only accepted in [Playing]. */
sealed interface MemoryPhase {
    /** All cards shown so the child can memorise them. */
    data object Preview : MemoryPhase

    /** Waiting for a tap (zero or one card turned over). */
    data object Playing : MemoryPhase

    /** Two different pictures are showing; they turn back after a short pause. */
    data class Mismatch(val firstId: Int, val secondId: Int) : MemoryPhase

    /** A hint is briefly showing one hidden pair. */
    data class Hinting(val firstId: Int, val secondId: Int) : MemoryPhase

    /** Every pair is matched. */
    data object Completed : MemoryPhase
}

/** Last thing that happened (drives sounds, messages and animations). */
sealed interface MemoryEvent {
    data class Flipped(val cardId: Int) : MemoryEvent
    data class Matched(val pairId: Int, val firstId: Int, val secondId: Int) : MemoryEvent
    data class Mismatched(val firstId: Int, val secondId: Int) : MemoryEvent
    data class HintShown(val firstId: Int, val secondId: Int) : MemoryEvent
    data object Completed : MemoryEvent
}

/**
 * Immutable game state. Timed phases ([MemoryPhase.Preview], [MemoryPhase.Mismatch], [MemoryPhase.Hinting])
 * end only through the engine with the matching [token], so a stale timer (e.g. after a restart) can never
 * change a newer board.
 */
data class MemoryGameState(
    val level: MemoryLevel,
    val cards: List<MemoryCard>,
    val phase: MemoryPhase = MemoryPhase.Preview,
    /** First card of the current turn, face up and waiting for its partner. */
    val selectedId: Int? = null,
    val moves: Int = 0,
    val matchedPairs: Int = 0,
    val elapsedMs: Long = 0L,
    val hintsLeft: Int = MemoryEngine.HINTS_PER_LEVEL,
    val hintsUsed: Int = 0,
    val paused: Boolean = false,
    /** Increases on every restart. */
    val round: Int = 0,
    /** Increases whenever a timed phase starts (and on restart). */
    val token: Int = 0,
    val lastEvent: MemoryEvent? = null,
    val eventSerial: Int = 0,
) {
    val totalPairs: Int get() = level.pairs
    val isCompleted: Boolean get() = phase == MemoryPhase.Completed

    /** Clock runs while the child is playing (not during the preview, pause or after finishing). */
    val clockRunning: Boolean
        get() = !paused && (phase == MemoryPhase.Playing || phase is MemoryPhase.Mismatch || phase is MemoryPhase.Hinting)

    val canUseHint: Boolean get() = !paused && phase == MemoryPhase.Playing && hintsLeft > 0

    fun card(id: Int): MemoryCard? = cards.firstOrNull { it.id == id }

    /** Whether the picture side is visible right now. */
    fun isShowingFace(card: MemoryCard): Boolean = when (val p = phase) {
        MemoryPhase.Preview, MemoryPhase.Completed -> true
        is MemoryPhase.Hinting -> card.isFaceUp || card.isMatched || card.id == p.firstId || card.id == p.secondId
        else -> card.isFaceUp || card.isMatched
    }

    fun isHinted(cardId: Int): Boolean = (phase as? MemoryPhase.Hinting)?.let { cardId == it.firstId || cardId == it.secondId } ?: false
    fun isMismatched(cardId: Int): Boolean = (phase as? MemoryPhase.Mismatch)?.let { cardId == it.firstId || cardId == it.secondId } ?: false
}

/** Pure Memory Match rules. Every function returns a new state; invalid actions return the state unchanged. */
object MemoryEngine {
    const val HINTS_PER_LEVEL = 3
    /** How long two different pictures stay visible before turning back. */
    const val MISMATCH_SHOW_MS = 1_000L
    /** How long a hint shows its pair. */
    const val HINT_SHOW_MS = 1_600L

    /** A fresh, shuffled board for [level], starting with the preview. */
    fun generateLevel(level: MemoryLevel, random: Random = Random.Default, round: Int = 0, token: Int = 0): MemoryGameState =
        MemoryGameState(level = level, cards = generateCards(level, random), round = round, token = token)

    /** [MemoryLevel.pairs] different pictures from the level theme, two cards each, shuffled. */
    fun generateCards(level: MemoryLevel, random: Random = Random.Default): List<MemoryCard> {
        val pool = level.theme.pictures
        require(pool.size >= level.pairs) { "Theme ${level.theme} has ${pool.size} pictures, level ${level.number} needs ${level.pairs}" }
        val pictures = pool.shuffled(random).take(level.pairs)
        val cards = pictures.flatMapIndexed { pairId, picture ->
            listOf(MemoryCard(id = 0, pairId = pairId, picture = picture), MemoryCard(id = 0, pairId = pairId, picture = picture))
        }
        return shuffleCards(cards, random)
    }

    /** New positions; ids are reassigned 0..n-1 in board order. */
    fun shuffleCards(cards: List<MemoryCard>, random: Random = Random.Default): List<MemoryCard> =
        cards.shuffled(random).mapIndexed { index, card -> card.copy(id = index) }

    fun checkMatch(first: MemoryCard, second: MemoryCard): Boolean = first.id != second.id && first.pairId == second.pairId

    /** Preview finished: all cards face down, play starts. */
    fun endPreview(state: MemoryGameState, token: Int): MemoryGameState {
        if (state.phase != MemoryPhase.Preview || token != state.token) return state
        return state.copy(phase = MemoryPhase.Playing, cards = state.cards.map { it.copy(isFaceUp = false) })
    }

    /** A tap on [cardId]. Ignored unless playing, unpaused, and the card is face down and unmatched. */
    fun flipCard(state: MemoryGameState, cardId: Int): MemoryGameState {
        if (state.paused || state.phase != MemoryPhase.Playing) return state
        val card = state.card(cardId) ?: return state
        if (card.isMatched || card.isFaceUp || cardId == state.selectedId) return state
        val flipped = state.withCard(card.copy(isFaceUp = true))
        val firstId = state.selectedId
            ?: return flipped.copy(selectedId = cardId).withEvent(MemoryEvent.Flipped(cardId))
        val first = flipped.card(firstId) ?: return state
        val turn = flipped.copy(selectedId = null, moves = state.moves + 1)
        return if (checkMatch(first, card)) handleMatch(turn, first, card) else handleMismatch(turn, first, card)
    }

    internal fun handleMatch(state: MemoryGameState, first: MemoryCard, second: MemoryCard): MemoryGameState {
        if (first.isMatched || second.isMatched) return state
        val matched = state
            .withCard(first.copy(isFaceUp = true, isMatched = true))
            .withCard(second.copy(isFaceUp = true, isMatched = true))
        val pairs = matched.cards.count { it.isMatched } / 2
        val next = matched.copy(matchedPairs = pairs).withEvent(MemoryEvent.Matched(first.pairId, first.id, second.id))
        return if (pairs >= state.totalPairs) completeLevel(next) else next
    }

    internal fun handleMismatch(state: MemoryGameState, first: MemoryCard, second: MemoryCard): MemoryGameState =
        state.copy(phase = MemoryPhase.Mismatch(first.id, second.id), token = state.token + 1)
            .withEvent(MemoryEvent.Mismatched(first.id, second.id))

    /** The mismatch pause is over: both cards turn back. */
    fun resolveMismatch(state: MemoryGameState, token: Int): MemoryGameState {
        val p = state.phase as? MemoryPhase.Mismatch ?: return state
        if (token != state.token) return state
        val cards = state.cards.map { if (it.id == p.firstId || it.id == p.secondId) it.copy(isFaceUp = false) else it }
        return state.copy(cards = cards, phase = MemoryPhase.Playing)
    }

    /**
     * Shows one hidden pair for [HINT_SHOW_MS]. If a first card is already turned over it is quietly turned
     * back (no move counted) so the hint never overlaps a turn.
     */
    fun useHint(state: MemoryGameState, random: Random = Random.Default): MemoryGameState {
        if (!state.canUseHint) return state
        val cleared = state.selectedId?.let { id ->
            state.card(id)?.let { state.withCard(it.copy(isFaceUp = false)) }
        }?.copy(selectedId = null) ?: state
        val hiddenPairs = cleared.cards.filter { !it.isMatched && !it.isFaceUp }.groupBy { it.pairId }.values.filter { it.size == 2 }
        val pair = hiddenPairs.randomOrNull(random) ?: return state
        val (a, b) = pair
        return cleared.copy(
            phase = MemoryPhase.Hinting(a.id, b.id),
            hintsLeft = cleared.hintsLeft - 1,
            hintsUsed = cleared.hintsUsed + 1,
            token = cleared.token + 1,
        ).withEvent(MemoryEvent.HintShown(a.id, b.id))
    }

    /** Hint time is over: the pair turns back. */
    fun endHint(state: MemoryGameState, token: Int): MemoryGameState {
        if (state.phase !is MemoryPhase.Hinting || token != state.token) return state
        return state.copy(phase = MemoryPhase.Playing)
    }

    /** Same level, new shuffle, counters and timer reset, preview again. Pending timers become stale. */
    fun restartLevel(state: MemoryGameState, random: Random = Random.Default): MemoryGameState =
        generateLevel(state.level, random, round = state.round + 1, token = state.token + 1)
            .copy(eventSerial = state.eventSerial + 1)

    fun pauseGame(state: MemoryGameState): MemoryGameState =
        if (state.isCompleted || state.paused) state else state.copy(paused = true)

    fun resumeGame(state: MemoryGameState): MemoryGameState =
        if (!state.paused) state else state.copy(paused = false)

    /** Adds play time while the clock is running. */
    fun tick(state: MemoryGameState, deltaMs: Long): MemoryGameState =
        if (!state.clockRunning || deltaMs <= 0) state else state.copy(elapsedMs = state.elapsedMs + deltaMs)

    internal fun completeLevel(state: MemoryGameState): MemoryGameState =
        state.copy(phase = MemoryPhase.Completed, selectedId = null, paused = false).withEvent(MemoryEvent.Completed)

    fun calculateStars(level: MemoryLevel, moves: Int): Int = level.starRule.stars(level.pairs, moves)

    private fun MemoryGameState.withCard(card: MemoryCard): MemoryGameState =
        copy(cards = cards.map { if (it.id == card.id) card else it })

    private fun MemoryGameState.withEvent(event: MemoryEvent): MemoryGameState =
        copy(lastEvent = event, eventSerial = eventSerial + 1)
}
