package com.tamixa.game.rhymecatcher

import com.tamixa.domain.SingAttemptResult
import kotlin.math.roundToInt

/** How an attempt went. Never negative: below the pass mark the child is taught and tries again. */
enum class CatcherBand {
    /** 90–100 %. */
    Excellent,

    /** 75–89 % — passes. */
    Great,

    /** 50–74 % — sing it once more with a little help. */
    GuidedRetry,

    /** 0–49 % — sing it together, slowly. */
    PatientTeaching;

    val passed: Boolean get() = this == Excellent || this == Great

    companion object {
        const val PASS_ACCURACY = 75

        fun of(accuracy: Int): CatcherBand = when {
            accuracy >= 90 -> Excellent
            accuracy >= PASS_ACCURACY -> Great
            accuracy >= 50 -> GuidedRetry
            else -> PatientTeaching
        }
    }
}

/** Microphone flow of one challenge. */
enum class MicState { IDLE, REQUESTING_PERMISSION, READY, LISTENING, PROCESSING, RESULT, ERROR }

sealed interface CatcherPhase {
    /** Mascot says hello. */
    data object Intro : CatcherPhase

    /** The whole rhyme plays once (or the words are shown when there is no audio). */
    data object Learning : CatcherPhase

    /** "Wonderful! Now let's sing together" — Listen again / Let's sing. */
    data object Learned : CatcherPhase

    /** Narration is playing towards challenge [index] (synced challenges only). */
    data class Approaching(val index: Int) : CatcherPhase

    /** The child sings challenge [index]. */
    data class Challenge(val index: Int) : CatcherPhase

    /** Narration finishes after the last challenge. */
    data object Finale : CatcherPhase

    data object Completed : CatcherPhase
}

/** Best outcome of one challenge (each attempt is a real score: speech recognition or the word-choice fallback). */
@kotlinx.serialization.Serializable
data class ChallengeOutcome(
    val bestAccuracy: Int,
    val correctWords: Int,
    val totalWords: Int,
    val attempts: Int,
    val passed: Boolean,
    /** Finished together with the mascot after repeated difficulty (not by passing). */
    val assisted: Boolean,
    val firstAccuracy: Int,
)

data class CatcherSessionState(
    val rhyme: CatcherRhyme,
    val phase: CatcherPhase = CatcherPhase.Intro,
    val mic: MicState = MicState.IDLE,
    /** Attempts on the current challenge. */
    val attempts: Int = 0,
    /** Latest scored attempt on the current challenge. */
    val lastResult: SingAttemptResult? = null,
    val lastBand: CatcherBand? = null,
    val outcomes: Map<Int, ChallengeOutcome> = emptyMap(),
    /** Child-friendly message for [MicState.ERROR] / unclear recordings. */
    val notice: CatcherNotice? = null,
) {
    val challengeIndex: Int?
        get() = when (val p = phase) {
            is CatcherPhase.Approaching -> p.index
            is CatcherPhase.Challenge -> p.index
            else -> null
        }
    val currentChallenge: CatcherChallenge? get() = challengeIndex?.let { rhyme.challenges.getOrNull(it) }
    val currentOutcome: ChallengeOutcome? get() = challengeIndex?.let { outcomes[it] }
    /** Repeated difficulty: offer finishing together instead of endless retries. */
    val offerGuidedFinish: Boolean get() = attempts >= RhymeCatcherEngine.ATTEMPTS_BEFORE_GUIDED && currentOutcome?.passed != true
}

enum class CatcherNotice { Unclear, MicDenied, MicUnavailable, RecordingFailed, NetworkError, RhymeChanged, ListeningUnavailable }

/** Pure Rhymes Catcher session rules; every function returns a new state. */
object RhymeCatcherEngine {
    const val ATTEMPTS_BEFORE_GUIDED = 3

    fun start(rhyme: CatcherRhyme) = CatcherSessionState(rhyme)

    /** Continues an interrupted session at challenge [index] with its saved outcomes (same blanks: same seed). */
    fun resume(rhyme: CatcherRhyme, index: Int, outcomes: Map<Int, ChallengeOutcome>): CatcherSessionState {
        val base = CatcherSessionState(rhyme, outcomes = outcomes.filterKeys { it in rhyme.challenges.indices })
        val i = index.coerceIn(0, rhyme.challenges.size)
        return goTo(base.copy(phase = CatcherPhase.Learned), i)
    }

    /**
     * Fallback when the microphone can't be used: the child taps the missing words in order. Scored by position —
     * the same word-level percentage as singing, computed from what was actually tapped.
     */
    fun choiceResult(s: CatcherSessionState, picked: List<String>): SingAttemptResult {
        val ch = s.currentChallenge ?: return SingAttemptResult(rhymeId = s.rhyme.rhymeId, status = "UNCLEAR")
        val expected = ch.words.map { s.rhyme.words[it] }
        val sung = expected.mapIndexed { i, w ->
            val tapped = picked.getOrNull(i)
            com.tamixa.domain.SungWord(expected = w.text, heard = tapped, matched = tapped != null && RhymeCatcherAdapter.key(tapped) == w.key)
        }
        val correct = sung.count { it.matched }
        return SingAttemptResult(
            rhymeId = s.rhyme.rhymeId, status = "SCORED", heardText = picked.joinToString(" "), words = sung,
            correct = correct, total = expected.size, accuracy = if (expected.isEmpty()) 0 else (correct * 100 + expected.size / 2) / expected.size,
        )
    }

    fun startLearning(s: CatcherSessionState) = s.copy(phase = CatcherPhase.Learning)

    fun finishLearning(s: CatcherSessionState) =
        if (s.phase == CatcherPhase.Learning) s.copy(phase = CatcherPhase.Learned) else s

    /** "Let's sing together": first challenge (synced ones are reached by playing the narration). */
    fun startSinging(s: CatcherSessionState): CatcherSessionState = goTo(s, 0)

    /** Narration reached the pause point of the challenge being approached. */
    fun reachedPause(s: CatcherSessionState): CatcherSessionState {
        val p = s.phase as? CatcherPhase.Approaching ?: return s
        return s.copy(phase = CatcherPhase.Challenge(p.index), mic = MicState.READY)
    }

    fun micRequesting(s: CatcherSessionState) = s.copy(mic = MicState.REQUESTING_PERMISSION, notice = null)
    fun micListening(s: CatcherSessionState) = s.copy(mic = MicState.LISTENING, notice = null)
    fun micProcessing(s: CatcherSessionState) = s.copy(mic = MicState.PROCESSING)
    fun micError(s: CatcherSessionState, notice: CatcherNotice) = s.copy(mic = MicState.ERROR, notice = notice)
    fun micReady(s: CatcherSessionState) = s.copy(mic = MicState.READY, notice = null)

    /** A real score came back for the current challenge. */
    fun onResult(s: CatcherSessionState, result: SingAttemptResult): CatcherSessionState {
        val index = (s.phase as? CatcherPhase.Challenge)?.index ?: return s
        if (result.unclear || result.total == 0) {
            // Too little heard to judge: no score, no attempt used — just ask again.
            return s.copy(mic = MicState.ERROR, notice = CatcherNotice.Unclear, lastResult = null, lastBand = null)
        }
        val band = CatcherBand.of(result.accuracy)
        val attempts = s.attempts + 1
        val previous = s.outcomes[index]
        val outcome = ChallengeOutcome(
            bestAccuracy = maxOf(previous?.bestAccuracy ?: 0, result.accuracy),
            correctWords = maxOf(previous?.correctWords ?: 0, result.correct),
            totalWords = result.total,
            attempts = attempts,
            passed = band.passed || previous?.passed == true,
            assisted = false,
            firstAccuracy = previous?.firstAccuracy ?: result.accuracy,
        )
        return s.copy(
            mic = MicState.RESULT,
            attempts = attempts,
            lastResult = result,
            lastBand = band,
            outcomes = s.outcomes + (index to outcome),
            notice = null,
        )
    }

    /** After repeated difficulty: finish this challenge together (kept as assisted, best real score kept). */
    fun finishTogether(s: CatcherSessionState): CatcherSessionState {
        val index = (s.phase as? CatcherPhase.Challenge)?.index ?: return s
        val ch = s.rhyme.challenges[index]
        val previous = s.outcomes[index]
        val outcome = ChallengeOutcome(
            bestAccuracy = previous?.bestAccuracy ?: 0,
            correctWords = previous?.correctWords ?: 0,
            totalWords = previous?.totalWords ?: ch.wordCount,
            attempts = s.attempts,
            passed = false,
            assisted = true,
            firstAccuracy = previous?.firstAccuracy ?: 0,
        )
        return next(s.copy(outcomes = s.outcomes + (index to outcome)))
    }

    /** Try the current challenge again (after teaching). */
    fun retry(s: CatcherSessionState) = s.copy(mic = MicState.READY, lastResult = null, lastBand = null, notice = null)

    /** Moves on after a passed (or assisted) challenge. */
    fun next(s: CatcherSessionState): CatcherSessionState {
        val index = s.challengeIndex ?: return s
        val done = s.outcomes[index]
        if (done == null || (!done.passed && !done.assisted)) return s
        return goTo(s, index + 1)
    }

    private fun goTo(s: CatcherSessionState, index: Int): CatcherSessionState {
        val base = s.copy(attempts = 0, lastResult = null, lastBand = null, notice = null)
        // After the last challenge, the rest of the rhyme plays only if the narration was actually paused mid-way.
        val leftPausedAudio = s.currentChallenge?.synced == true && s.rhyme.audioUrl != null
        val ch = s.rhyme.challenges.getOrNull(index)
            ?: return base.copy(phase = if (leftPausedAudio) CatcherPhase.Finale else CatcherPhase.Completed, mic = MicState.IDLE)
        return if (ch.synced && s.rhyme.audioUrl != null) {
            base.copy(phase = CatcherPhase.Approaching(index), mic = MicState.IDLE)
        } else {
            base.copy(phase = CatcherPhase.Challenge(index), mic = MicState.READY)
        }
    }

    fun finishFinale(s: CatcherSessionState) = if (s.phase == CatcherPhase.Finale) s.copy(phase = CatcherPhase.Completed) else s

    /** Overall performance across all challenges (each challenge's best real score). */
    fun summary(s: CatcherSessionState): SessionSummary {
        val outcomes = s.rhyme.challenges.indices.mapNotNull { s.outcomes[it] }
        val total = outcomes.sumOf { it.totalWords }
        val correct = outcomes.sumOf { it.correctWords }
        val score = if (outcomes.isEmpty()) 0 else (outcomes.sumOf { it.bestAccuracy }.toDouble() / outcomes.size).roundToInt()
        return SessionSummary(
            score = score,
            correctWords = correct,
            totalWords = total,
            challengesCompleted = outcomes.count { it.passed || it.assisted },
            challengesPassed = outcomes.count { it.passed },
            challengeCount = s.rhyme.challenges.size,
            improvedChallenges = outcomes.count { it.bestAccuracy > it.firstAccuracy },
            excellentChallenges = outcomes.count { it.passed && it.bestAccuracy >= 90 },
            assistedChallenges = outcomes.count { it.assisted },
        )
    }
}

data class SessionSummary(
    /** Average of each challenge's best word accuracy (0–100). */
    val score: Int,
    val correctWords: Int,
    val totalWords: Int,
    val challengesCompleted: Int,
    val challengesPassed: Int,
    val challengeCount: Int,
    val improvedChallenges: Int,
    val excellentChallenges: Int,
    val assistedChallenges: Int,
)

/** The game's own star rating of a finished rhyme (finishing always earns a star). Sent to the shared reward service. */
object CatcherRewards {
    fun stars(score: Int): Int = when {
        score >= 90 -> 3
        score >= CatcherBand.PASS_ACCURACY -> 2
        else -> 1
    }
}
