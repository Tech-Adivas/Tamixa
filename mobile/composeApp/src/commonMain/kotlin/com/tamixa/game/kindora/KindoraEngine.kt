package com.tamixa.game.kindora

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The shared Kindora gameplay engine: pure, platform-free state machines (unit-tested) that the UI drives.
 * Every puzzle state is [Serializable] so an interrupted level can be saved and resumed exactly.
 */

/** What Pip should say / do after an action. */
sealed interface KindoraFeedback {
    val message: String

    /** A helpful action: snap into place, Pip smiles. */
    data class Correct(override val message: String) : KindoraFeedback

    /** An unhelpful action: gentle shake, Pip explains why; the child can try again. */
    data class Incorrect(override val message: String) : KindoraFeedback

    /** Neutral information (e.g. "that one is already fine"). */
    data class Info(override val message: String) : KindoraFeedback

    /** The puzzle is solved. */
    data class Solved(override val message: String) : KindoraFeedback
}

/** The saved, resumable state of any Kindora puzzle. */
@Serializable
sealed interface KindoraState {
    val score: KindoraScore
}

/** How one play went; drives stars and the Kindness & Knowledge score. Never negative. */
@Serializable
data class KindoraScore(
    val helpfulActions: Int = 0,
    val mistakes: Int = 0,
    /** A mistake later fixed by the child (counts in their favour). */
    val corrections: Int = 0,
    val hintsUsed: Int = 0,
) {
    fun helpful() = copy(helpfulActions = helpfulActions + 1)
    fun mistake() = copy(mistakes = mistakes + 1)
    fun corrected() = copy(corrections = corrections + 1)
    fun hint() = copy(hintsUsed = hintsUsed + 1)
}

object KindoraScoring {
    /**
     * Stars for a completed level (1–3). Finishing always earns at least one star, and mistakes that the child
     * corrects or a hint or two never take everything away. Discovery Mode (ages 1–3) always earns 3 stars.
     */
    fun stars(score: KindoraScore, age: KindoraAge): Int {
        if (age == KindoraAge.TODDLER) return 3
        val allowance = when (age) {
            KindoraAge.EXPLORER -> 3
            KindoraAge.INVENTOR -> 2
            else -> 1
        }
        var stars = 3
        val uncorrected = (score.mistakes - score.corrections).coerceAtLeast(0)
        if (score.mistakes > allowance || score.hintsUsed > 2) stars--
        if (uncorrected + score.mistakes > allowance * 3 + 2 || score.hintsUsed > 4) stars--
        return stars.coerceIn(1, KindoraCatalog.MAX_STARS_PER_LEVEL)
    }

    /** Kindness & Knowledge points for one completed play (separate from stars). */
    fun kindnessKnowledge(score: KindoraScore, age: KindoraAge): Int {
        val perAction = when (age) {
            KindoraAge.TODDLER -> 5
            KindoraAge.EXPLORER -> 8
            KindoraAge.INVENTOR -> 10
            KindoraAge.CREATOR -> 12
        }
        val completion = 20
        val thoughtful = if (score.mistakes == 0) 15 else 0
        return completion + score.helpfulActions * perAction + score.corrections * 5 + thoughtful
    }
}

// ---------------------------------------------------------------------------------------------------- sorting / drag

/** A thing on the scene. [target] is the bin it belongs in, or null when it must be left alone (e.g. a fish). */
@Serializable
data class SortToken(
    val id: String,
    val label: String,
    val emoji: String,
    val target: String?,
    /** Shown when the child puts it in the wrong place: teaches why. */
    val why: String,
    /** Shown when it lands in the right place. */
    val praise: String = "",
)

@Serializable
data class SortBin(val id: String, val label: String, val emoji: String, val colorArgb: Long)

/** Sorting (bins) and rescue drag-and-drop (one target bin, things that must stay). */
@Serializable
data class SortSpec(
    val tokens: List<SortToken>,
    val bins: List<SortBin>,
    /** Hints in teaching order: they explain how to think, they do not place items. */
    val hints: List<String>,
)

@Serializable
@SerialName("sort")
data class SortState(
    val placed: Map<String, String> = emptyMap(),
    /** Tokens the child got wrong at least once (a later right answer counts as a correction). */
    val missed: Set<String> = emptySet(),
    override val score: KindoraScore = KindoraScore(),
) : KindoraState

object SortEngine {
    fun required(spec: SortSpec): List<SortToken> = spec.tokens.filter { it.target != null }

    fun remaining(spec: SortSpec, state: SortState): List<SortToken> =
        spec.tokens.filter { it.id !in state.placed }

    fun isSolved(spec: SortSpec, state: SortState): Boolean = required(spec).all { state.placed[it.id] == it.target }

    fun progress(spec: SortSpec, state: SortState): Float {
        val req = required(spec)
        return if (req.isEmpty()) 1f else req.count { state.placed[it.id] == it.target } / req.size.toFloat()
    }

    /** The child drops [tokenId] on [binId]. Wrong drops are explained and the token stays on the scene. */
    fun drop(spec: SortSpec, state: SortState, tokenId: String, binId: String): Pair<SortState, KindoraFeedback> {
        val token = spec.tokens.firstOrNull { it.id == tokenId } ?: return state to KindoraFeedback.Info("")
        if (tokenId in state.placed) return state to KindoraFeedback.Info("${token.label} is already in place.")
        val bin = spec.bins.firstOrNull { it.id == binId } ?: return state to KindoraFeedback.Info("")
        if (token.target != binId) {
            return state.copy(missed = state.missed + tokenId, score = state.score.mistake()) to
                KindoraFeedback.Incorrect(token.why.ifBlank { "${token.label} doesn't go in the ${bin.label}." })
        }
        var score = state.score.helpful()
        if (tokenId in state.missed) score = score.corrected()
        val next = state.copy(placed = state.placed + (tokenId to binId), score = score)
        val praise = token.praise.ifBlank { "Yes! ${token.label} goes in the ${bin.label}." }
        return next to if (isSolved(spec, next)) KindoraFeedback.Solved(praise) else KindoraFeedback.Correct(praise)
    }

    fun hint(spec: SortSpec, state: SortState): Pair<SortState, String> {
        val text = spec.hints.getOrNull(state.score.hintsUsed.coerceAtMost(spec.hints.lastIndex)) ?: "Look at what each thing is made of."
        return state.copy(score = state.score.hint()) to text
    }
}
