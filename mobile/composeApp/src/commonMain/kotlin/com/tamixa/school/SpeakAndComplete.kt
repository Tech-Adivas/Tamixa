package com.tamixa.school

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/*
 * Class 1 English → Speak & Complete: Tamixa says "A for…", the child says the word ("Apple"), the device's speech
 * recognizer checks it. Prototype: letter A only. Pieces are kept apart so B–Z only need new [SpeakingLesson] data:
 *  - [SpeakingLesson] / [SpeakingLessons]: lesson data;
 *  - [SpeakingAnswerMatcher]: answer validation (whole words, no substring matches);
 *  - [SpeechServices]: platform narration + speech recognition (Android: TextToSpeech + SpeechRecognizer);
 *  - [SpeakAndCompleteController]: the state machine (IDLE → SPEAKING_PROMPT → LISTENING → PROCESSING →
 *    CORRECT / RETRY → COMPLETED); the Compose screen only renders [SpeakState] and calls the controller.
 * No audio is recorded or stored by the app.
 */

/** One "X for …" speaking lesson. Audio fields are the narration lines (spoken with TTS until recorded files exist). */
data class SpeakingLesson(
    val letter: String,
    val lowercaseLetter: String,
    /** The answer as shown after success, e.g. "Apple". */
    val expectedWord: String,
    /** Normalized whole words that count as the answer (e.g. "apple", "apples"). */
    val acceptedWords: Set<String>,
    /** Picture path inside composeResources, e.g. "files/learning/english/alphabet/images/a/apple.webp". */
    val imageAsset: String,
    /** Prompt narration, e.g. "A for…". */
    val promptAudio: String,
    /** Success narration, e.g. "Excellent! A for Apple!". */
    val successAudio: String,
    /** Hint narration after a miss. */
    val hintAudio: String,
) {
    /** The full phrase revealed after the answer, e.g. "A for Apple!". */
    val answerPhrase: String get() = "$letter for $expectedWord!"
}

object SpeakingLessons {
    /** Recognition language (Indian English). */
    const val LANGUAGE_TAG = "en-IN"
    const val TOTAL_LETTERS = 26

    /** Shared narration lines. */
    const val YOUR_TURN = "Your turn! Say the word."
    const val TRY_AGAIN = "Let's try again!"

    val all: List<SpeakingLesson> = listOf(
        SpeakingLesson(
            letter = "A",
            lowercaseLetter = "a",
            expectedWord = "Apple",
            acceptedWords = setOf("apple", "apples"),
            imageAsset = "${EnglishAlphabetContent.FOLDER}/images/a/apple.webp",
            promptAudio = "A for…",
            successAudio = "Excellent! A for Apple!",
            hintAudio = "Look at the picture. What is it?",
        ),
    )

    /** 1-based position of [lesson] among the 26 letters (for "1/26"). */
    fun position(lesson: SpeakingLesson): Int = (lesson.letter.firstOrNull()?.uppercaseChar()?.minus('A') ?: 0) + 1
}

/** Checks recognized speech against a lesson's answer: case-insensitive whole words, simple punctuation removed. */
object SpeakingAnswerMatcher {
    private val nonWord = Regex("[^a-z0-9'\\s-]")
    private val separators = Regex("[\\s-]+")

    /** "A for Apple!" → ["a", "for", "apple"]. */
    fun words(text: String): List<String> =
        text.lowercase().replace(nonWord, " ").split(separators).map { it.trim('\'') }.filter { it.isNotEmpty() }

    /** True when any recognition alternative contains one of the accepted words as a whole word. */
    fun matches(lesson: SpeakingLesson, alternatives: List<String>): Boolean =
        alternatives.any { alt -> words(alt).any { it in lesson.acceptedWords } }
}

// ---------- Platform speech ----------

/** Outcome of one listening session. */
sealed interface ListenResult {
    /** Recognized text, best guess first. */
    data class Heard(val alternatives: List<String>) : ListenResult
    /** Speech was heard but not understood. */
    data object NoMatch : ListenResult
    /** Nothing was said before the timeout. */
    data object Silence : ListenResult
    data object PermissionDenied : ListenResult
    /** No recognition service / language on this device. */
    data object Unavailable : ListenResult
    /** Service, network or busy error. */
    data class Failed(val reason: String) : ListenResult
}

/** Narration and one-shot speech recognition. Implementations never keep the child's audio. */
interface SpeechServices {
    /** False when the device has no speech recognition service. */
    val recognitionAvailable: Boolean

    fun hasMicPermission(): Boolean

    /** Shows the system microphone permission prompt; [onResult] gets whether it was granted. */
    fun requestMicPermission(onResult: (Boolean) -> Unit)

    /** Speaks [text] and returns when it has finished (false if it could not be spoken). Cancelling stops it. */
    suspend fun speak(text: String): Boolean

    /**
     * Listens once in [languageTag] and returns the result. Only one session at a time; cancelling stops listening.
     * [onLevel] gets input loudness 0..1; [onEndOfSpeech] fires when the child stops talking (processing starts).
     */
    suspend fun listen(languageTag: String, onLevel: (Float) -> Unit, onEndOfSpeech: () -> Unit): ListenResult

    /** Stops narration and listening immediately. */
    fun stopAll()

    /** Called when the app goes to the background (narration/listening must stop). */
    fun setInterruptionListener(listener: (() -> Unit)?)
}

/**
 * Supplies the platform [SpeechServices] to shared screens. Android provides it from MainActivity; elsewhere it is
 * null and Speak & Complete offers the no-voice fallback.
 */
val LocalSpeechServicesFactory = staticCompositionLocalOf<@Composable () -> SpeechServices?> { { null } }

// ---------- State machine ----------

enum class SpeakPhase { Idle, SpeakingPrompt, Listening, Processing, Correct, Retry, Completed }

/** Why the child is asked to try again (drives the gentle message). */
enum class RetryReason { NotRecognized, Silence, PermissionDenied, MicUnavailable, ServiceError, Interrupted }

data class SpeakState(
    val phase: SpeakPhase = SpeakPhase.Idle,
    /** Unsuccessful voice attempts so far. */
    val attempts: Int = 0,
    val retryReason: RetryReason? = null,
    /** Narration is playing (mic buttons wait). */
    val narrating: Boolean = false,
    /** The answer was shown/spoken (success or "Hear the answer"). */
    val answerRevealed: Boolean = false,
    /** True only when the speech recognizer heard the right word. */
    val recognizedByVoice: Boolean = false,
) {
    /** After repeated misses: offer "Hear the answer", "Try again", "Continue without voice". */
    val showFallback: Boolean get() = phase == SpeakPhase.Retry && (attempts >= FALLBACK_AFTER_ATTEMPTS || retryReason in NO_VOICE_REASONS)

    companion object {
        const val FALLBACK_AFTER_ATTEMPTS = 2
        val NO_VOICE_REASONS = setOf(RetryReason.PermissionDenied, RetryReason.MicUnavailable)
    }
}

/** Letters finished in Speak & Complete during this app session (not saved yet). */
object SpeakingProgress {
    private val _completed = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    /** Letter → recognized by voice (false = finished with the no-voice fallback). */
    val completed: StateFlow<Map<String, Boolean>> = _completed

    fun mark(letter: String, byVoice: Boolean) {
        // Never downgrade a voice success to a fallback finish.
        _completed.value = _completed.value + (letter to (byVoice || _completed.value[letter] == true))
    }
}

/**
 * Runs one lesson. Every step runs in a single job, so narration and listening never overlap: a new step cancels the
 * previous one (which stops speech/listening) before it starts. The microphone is only opened by [start], [retry] or
 * [replayPrompt] — never automatically after an error.
 */
class SpeakAndCompleteController(
    val lesson: SpeakingLesson,
    private val speech: SpeechServices?,
    private val scope: CoroutineScope,
    private val playReward: () -> Unit = {},
    private val log: (String) -> Unit = {},
) {
    private val _state = MutableStateFlow(SpeakState())
    val state: StateFlow<SpeakState> = _state

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel

    private var job: Job? = null

    init {
        speech?.setInterruptionListener { interrupt() }
    }

    /** Opens the lesson: prompt, "your turn", then listen. */
    fun start() {
        if (_state.value.phase != SpeakPhase.Idle) return
        log("Speak & Complete ${lesson.letter}: start")
        runStep { promptThenListen(withPrompt = true) }
    }

    /** Replays the prompt (or the success line once answered); listens again if the answer is not found yet. */
    fun replayPrompt() {
        log("Speak & Complete ${lesson.letter}: replay in ${_state.value.phase}")
        when (_state.value.phase) {
            SpeakPhase.Correct, SpeakPhase.Completed -> runStep { narrate(lesson.successAudio) }
            else -> runStep { promptThenListen(withPrompt = true) }
        }
    }

    /** Listens again after a miss. */
    fun retry() {
        log("Speak & Complete ${lesson.letter}: retry")
        runStep { promptThenListen(withPrompt = false) }
    }

    /** Fallback: speaks and shows the answer. Does NOT count as recognized. */
    fun hearAnswer() {
        _state.value = _state.value.copy(answerRevealed = true)
        runStep { narrate("${lesson.letter} for ${lesson.expectedWord}!") }
    }

    /** Fallback: finish without voice (recorded as not recognized). */
    fun continueWithoutVoice() {
        stopStep()
        SpeakingProgress.mark(lesson.letter, byVoice = false)
        _state.value = _state.value.copy(phase = SpeakPhase.Completed, narrating = false, answerRevealed = true, recognizedByVoice = false)
        log("Speak & Complete ${lesson.letter}: finished without voice after ${_state.value.attempts} attempts")
    }

    /** Continue after a correct answer → completion state. */
    fun continueAfterSuccess() {
        if (_state.value.phase != SpeakPhase.Correct) return
        stopStep()
        _state.value = _state.value.copy(phase = SpeakPhase.Completed, narrating = false)
    }

    /** Back to the start (Play again). */
    fun restart() {
        stopStep()
        _state.value = SpeakState()
        start()
    }

    /** App went to the background (or similar): stop speaking/listening; the child taps Retry to continue. */
    fun interrupt() {
        val phase = _state.value.phase
        val active = phase == SpeakPhase.SpeakingPrompt || phase == SpeakPhase.Listening || phase == SpeakPhase.Processing
        stopStep()
        if (active) {
            _state.value = _state.value.copy(phase = SpeakPhase.Retry, retryReason = RetryReason.Interrupted, narrating = false)
        } else {
            _state.value = _state.value.copy(narrating = false)
        }
    }

    /** Screen left: stop everything and release the listener. */
    fun dispose() {
        stopStep()
        speech?.setInterruptionListener(null)
    }

    // ---------- steps ----------

    private fun runStep(block: suspend () -> Unit) {
        stopStep()
        job = scope.launch { block() }
    }

    private fun stopStep() {
        job?.cancel()
        job = null
        speech?.stopAll()
        _micLevel.value = 0f
    }

    private suspend fun narrate(text: String) {
        _state.value = _state.value.copy(narrating = true)
        try {
            speech?.speak(text)
        } finally {
            _state.value = _state.value.copy(narrating = false)
        }
    }

    private suspend fun promptThenListen(withPrompt: Boolean) {
        _state.value = _state.value.copy(phase = SpeakPhase.SpeakingPrompt, retryReason = null)
        if (withPrompt) {
            narrate(lesson.promptAudio)
            delay(PAUSE_MS)
        }
        narrate(SpeakingLessons.YOUR_TURN)
        // Let the speaker go quiet so the recognizer does not hear the tail of the narration.
        delay(PAUSE_MS)
        listenOnce()
    }

    private suspend fun listenOnce() {
        val speech = speech
        if (speech == null || !speech.recognitionAvailable) return miss(RetryReason.MicUnavailable, countAttempt = false)
        if (!speech.hasMicPermission()) {
            val granted = suspendCancellableCoroutine { cont -> speech.requestMicPermission { cont.resume(it) } }
            if (!granted) return miss(RetryReason.PermissionDenied, countAttempt = false)
        }
        _state.value = _state.value.copy(phase = SpeakPhase.Listening)
        val result = try {
            speech.listen(
                SpeakingLessons.LANGUAGE_TAG,
                onLevel = { _micLevel.value = it },
                onEndOfSpeech = { _state.value = _state.value.copy(phase = SpeakPhase.Processing) },
            )
        } finally {
            _micLevel.value = 0f
        }
        _state.value = _state.value.copy(phase = SpeakPhase.Processing)
        when (result) {
            is ListenResult.Heard ->
                if (SpeakingAnswerMatcher.matches(lesson, result.alternatives)) correct()
                else miss(RetryReason.NotRecognized, countAttempt = true, alternatives = result.alternatives.size)
            ListenResult.NoMatch -> miss(RetryReason.NotRecognized, countAttempt = true)
            ListenResult.Silence -> miss(RetryReason.Silence, countAttempt = true)
            ListenResult.PermissionDenied -> miss(RetryReason.PermissionDenied, countAttempt = false)
            ListenResult.Unavailable -> miss(RetryReason.MicUnavailable, countAttempt = false)
            is ListenResult.Failed -> miss(RetryReason.ServiceError, countAttempt = true, detail = result.reason)
        }
    }

    private suspend fun correct() {
        SpeakingProgress.mark(lesson.letter, byVoice = true)
        _state.value = _state.value.copy(phase = SpeakPhase.Correct, retryReason = null, answerRevealed = true, recognizedByVoice = true)
        log("Speak & Complete ${lesson.letter}: recognized after ${_state.value.attempts} misses")
        playReward()
        delay(PAUSE_MS)
        narrate(lesson.successAudio)
    }

    private suspend fun miss(reason: RetryReason, countAttempt: Boolean, alternatives: Int = 0, detail: String? = null) {
        val attempts = _state.value.attempts + if (countAttempt) 1 else 0
        _state.value = _state.value.copy(phase = SpeakPhase.Retry, retryReason = reason, attempts = attempts)
        // Never log what the child said; only the outcome.
        log("Speak & Complete ${lesson.letter}: retry reason=$reason attempts=$attempts alternatives=$alternatives${detail?.let { " detail=$it" } ?: ""}")
        if (reason in SpeakState.NO_VOICE_REASONS) return
        narrate(SpeakingLessons.TRY_AGAIN)
        if (reason == RetryReason.NotRecognized || reason == RetryReason.Silence) {
            delay(PAUSE_MS)
            narrate(lesson.hintAudio)
        }
    }

    private companion object {
        const val PAUSE_MS = 300L
    }
}
