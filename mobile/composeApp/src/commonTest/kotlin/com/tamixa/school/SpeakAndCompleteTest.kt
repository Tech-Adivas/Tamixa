package com.tamixa.school

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Speak & Complete: answer matching and the lesson state machine (with a fake recognizer). */
class SpeakAndCompleteTest {

    private val apple = SpeakingLessons.all.first()

    // ---------- answer matching ----------

    @Test
    fun accepts_apple_in_any_case_and_with_punctuation() {
        listOf("Apple", "apple", "APPLE", " apple. ", "Apple!", "an apple", "A for apple", "apples").forEach {
            assertTrue(SpeakingAnswerMatcher.matches(apple, listOf(it)), it)
        }
    }

    @Test
    fun rejects_other_words_and_substrings() {
        listOf("pineapple", "app", "applesauce", "banana", "", "   ", "a pull").forEach {
            assertFalse(SpeakingAnswerMatcher.matches(apple, listOf(it)), it)
        }
    }

    @Test
    fun uses_recognition_alternatives() {
        assertTrue(SpeakingAnswerMatcher.matches(apple, listOf("a pull", "apple", "happen")))
        assertFalse(SpeakingAnswerMatcher.matches(apple, emptyList()))
    }

    @Test
    fun prototype_has_only_letter_a() {
        assertEquals(listOf("A"), SpeakingLessons.all.map { it.letter })
        assertEquals(1, SpeakingLessons.position(apple))
        assertEquals("A for Apple!", apple.answerPhrase)
    }

    // ---------- state machine ----------

    private class FakeSpeech(
        val results: ArrayDeque<ListenResult>,
        var permission: Boolean = true,
        var grantOnRequest: Boolean = true,
        override val recognitionAvailable: Boolean = true,
    ) : SpeechServices {
        val events = mutableListOf<String>()
        var speaking = false
        var listening = false
        var listenCount = 0
        var interruption: (() -> Unit)? = null
        /** When set, listen() waits here (to test exit / backgrounding while listening). */
        var listenForever = false

        override fun hasMicPermission() = permission
        override fun requestMicPermission(onResult: (Boolean) -> Unit) {
            events += "permission"
            permission = grantOnRequest
            onResult(grantOnRequest)
        }

        override suspend fun speak(text: String): Boolean {
            check(!listening) { "narration started while listening" }
            speaking = true
            events += "speak:$text"
            try {
                delay(500)
            } finally {
                speaking = false
            }
            return true
        }

        override suspend fun listen(languageTag: String, onLevel: (Float) -> Unit, onEndOfSpeech: () -> Unit): ListenResult {
            check(!speaking) { "listening started while narration plays" }
            check(!listening) { "two listening sessions at once" }
            assertEquals("en-IN", languageTag)
            listening = true
            listenCount++
            events += "listen"
            try {
                onLevel(0.5f)
                if (listenForever) delay(Long.MAX_VALUE)
                delay(1000)
                onEndOfSpeech()
                return results.removeFirst()
            } finally {
                listening = false
            }
        }

        override fun stopAll() { events += "stop" }
        override fun setInterruptionListener(listener: (() -> Unit)?) { interruption = listener }
    }

    private fun TestScope.controller(speech: SpeechServices?, rewards: MutableList<Unit> = mutableListOf()) =
        SpeakAndCompleteController(apple, speech, this, playReward = { rewards += Unit })

    @Test
    fun correct_answer_after_prompt_then_success_narration() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.Heard(listOf("Apple")))))
        val rewards = mutableListOf<Unit>()
        val c = controller(speech, rewards)
        c.start()
        advanceUntilIdle()
        val s = c.state.value
        assertEquals(SpeakPhase.Correct, s.phase)
        assertTrue(s.recognizedByVoice)
        assertTrue(s.answerRevealed)
        assertEquals(1, rewards.size)
        val spoken = speech.events.filter { it.startsWith("speak:") || it == "listen" }
        assertEquals(listOf("speak:A for…", "speak:${SpeakingLessons.YOUR_TURN}", "listen", "speak:Excellent! A for Apple!"), spoken)
        assertEquals(true, SpeakingProgress.completed.value["A"])
        c.continueAfterSuccess()
        assertEquals(SpeakPhase.Completed, c.state.value.phase)
    }

    @Test
    fun wrong_word_asks_to_try_again_without_reopening_the_mic() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.Heard(listOf("banana")))))
        val c = controller(speech)
        c.start()
        advanceUntilIdle()
        val s = c.state.value
        assertEquals(SpeakPhase.Retry, s.phase)
        assertEquals(RetryReason.NotRecognized, s.retryReason)
        assertEquals(1, s.attempts)
        assertFalse(s.recognizedByVoice)
        assertFalse(s.answerRevealed)
        assertEquals(1, speech.listenCount, "no automatic second listen")
        assertTrue("speak:${SpeakingLessons.TRY_AGAIN}" in speech.events)
        assertTrue("speak:${apple.hintAudio}" in speech.events)
    }

    @Test
    fun silence_then_retry_succeeds() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.Silence, ListenResult.Heard(listOf("apple")))))
        val c = controller(speech)
        c.start()
        advanceUntilIdle()
        assertEquals(RetryReason.Silence, c.state.value.retryReason)
        c.retry()
        advanceUntilIdle()
        assertEquals(SpeakPhase.Correct, c.state.value.phase)
        assertEquals(2, speech.listenCount)
    }

    @Test
    fun repeated_misses_offer_fallback_that_is_not_marked_as_recognized() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.NoMatch, ListenResult.Failed("network"))))
        val c = controller(speech)
        c.start()
        advanceUntilIdle()
        assertFalse(c.state.value.showFallback)
        c.retry()
        advanceUntilIdle()
        assertTrue(c.state.value.showFallback)
        c.hearAnswer()
        advanceUntilIdle()
        assertTrue(c.state.value.answerRevealed)
        assertFalse(c.state.value.recognizedByVoice)
        assertEquals(SpeakPhase.Retry, c.state.value.phase)
        c.continueWithoutVoice()
        assertEquals(SpeakPhase.Completed, c.state.value.phase)
        assertFalse(c.state.value.recognizedByVoice)
    }

    @Test
    fun permission_denied_never_listens_and_offers_fallback() = runTest {
        val speech = FakeSpeech(ArrayDeque(), permission = false, grantOnRequest = false)
        val c = controller(speech)
        c.start()
        advanceUntilIdle()
        assertEquals(RetryReason.PermissionDenied, c.state.value.retryReason)
        assertTrue(c.state.value.showFallback)
        assertEquals(0, speech.listenCount)
        assertTrue("permission" in speech.events)
    }

    @Test
    fun recognition_unavailable_or_missing_platform_goes_to_fallback() = runTest {
        val unavailable = FakeSpeech(ArrayDeque(), recognitionAvailable = false)
        val c1 = controller(unavailable)
        c1.start()
        advanceUntilIdle()
        assertEquals(RetryReason.MicUnavailable, c1.state.value.retryReason)
        assertEquals(0, unavailable.listenCount)

        val c2 = controller(null)
        c2.start()
        advanceUntilIdle()
        assertEquals(RetryReason.MicUnavailable, c2.state.value.retryReason)
        assertTrue(c2.state.value.showFallback)
    }

    @Test
    fun backgrounding_while_listening_stops_and_waits_for_retry() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.Heard(listOf("apple")))))
        speech.listenForever = true
        val c = controller(speech)
        c.start()
        advanceTimeByUntilListening(speech)
        assertEquals(SpeakPhase.Listening, c.state.value.phase)
        speech.interruption!!.invoke()
        advanceUntilIdle()
        assertEquals(SpeakPhase.Retry, c.state.value.phase)
        assertEquals(RetryReason.Interrupted, c.state.value.retryReason)
        assertFalse(speech.listening)
        assertEquals(0, c.state.value.attempts, "an interruption is not a wrong answer")
    }

    @Test
    fun leaving_the_screen_while_listening_cancels_it() = runTest {
        val speech = FakeSpeech(ArrayDeque())
        speech.listenForever = true
        val c = controller(speech)
        c.start()
        advanceTimeByUntilListening(speech)
        c.dispose()
        advanceUntilIdle()
        assertFalse(speech.listening)
        assertEquals(null, speech.interruption)
    }

    @Test
    fun replay_during_listening_stops_listening_before_narrating() = runTest {
        val speech = FakeSpeech(ArrayDeque(listOf(ListenResult.Heard(listOf("apple")))))
        speech.listenForever = true
        val c = controller(speech)
        c.start()
        advanceTimeByUntilListening(speech)
        speech.listenForever = false
        c.replayPrompt() // FakeSpeech.speak throws if it starts while still listening.
        advanceUntilIdle()
        assertEquals(SpeakPhase.Correct, c.state.value.phase)
        assertEquals(2, speech.listenCount)
    }

    private fun TestScope.advanceTimeByUntilListening(speech: FakeSpeech) {
        repeat(100) {
            if (speech.listening) return
            testScheduler.advanceTimeBy(100)
            testScheduler.runCurrent()
        }
        error("never started listening")
    }
}
