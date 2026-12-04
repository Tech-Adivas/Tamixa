package com.tamixa.school

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Look and Say: scene data and one-word-at-a-time playback. */
class LookAndSayTest {

    private val scene = VocabularyScenes.playground

    @Test
    fun playground_has_the_six_words() {
        assertEquals(listOf("Sky", "Kite", "Tree", "Swing", "Bench", "Tank").sorted(), scene.items.map { it.word }.sorted())
        assertEquals(scene.items.size, scene.items.map { it.id }.toSet().size, "unique ids")
    }

    @Test
    fun positions_are_normalized_and_regions_valid() {
        scene.items.forEach { item ->
            val p = item.labelPosition
            assertTrue(p.x in 0f..1f && p.y in 0f..1f, "${item.id} label inside the picture")
            val r = item.highlightRegion
            assertTrue(r.left in 0f..1f && r.right in 0f..1f && r.top in 0f..1f && r.bottom in 0f..1f, "${item.id} region inside")
            assertTrue(r.left < r.right && r.top < r.bottom, "${item.id} region not empty")
        }
    }

    private class FakeSpeech : SpeechServices {
        val spoken = mutableListOf<String>()
        var speaking = 0
        var maxSpeaking = 0
        var stops = 0
        override val recognitionAvailable = false
        override fun hasMicPermission() = false
        override fun requestMicPermission(onResult: (Boolean) -> Unit) = error("Look and Say must not ask for the microphone")
        override suspend fun speak(text: String): Boolean {
            speaking++
            maxSpeaking = maxOf(maxSpeaking, speaking)
            spoken += text
            try {
                delay(800)
            } finally {
                speaking--
            }
            return true
        }
        override suspend fun listen(languageTag: String, onLevel: (Float) -> Unit, onEndOfSpeech: () -> Unit): ListenResult =
            error("Look and Say must not listen")
        override fun stopAll() { stops++ }
        override fun setInterruptionListener(listener: (() -> Unit)?) = Unit
    }

    @Test
    fun tapping_another_word_stops_the_first() = runTest {
        val speech = FakeSpeech()
        val player = VocabularyAudioPlayer(speech, this)
        val kite = scene.items.first { it.id == "kite" }
        val tree = scene.items.first { it.id == "tree" }
        player.play(kite)
        testScheduler.advanceTimeBy(200)
        testScheduler.runCurrent()
        assertEquals("kite", player.playing.value)
        player.play(tree)
        assertEquals("tree", player.playing.value)
        advanceUntilIdle()
        assertEquals(listOf("Kite", "Tree"), speech.spoken)
        assertEquals(1, speech.maxSpeaking, "never two words at once")
        assertNull(player.playing.value)
    }

    @Test
    fun same_word_can_be_replayed_and_missing_speech_is_safe() = runTest {
        val speech = FakeSpeech()
        val player = VocabularyAudioPlayer(speech, this)
        val sky = scene.items.first()
        player.play(sky)
        advanceUntilIdle()
        player.play(sky)
        advanceUntilIdle()
        assertEquals(listOf(sky.word, sky.word), speech.spoken)

        val silent = VocabularyAudioPlayer(null, this)
        silent.play(sky)
        assertNull(silent.playing.value)
    }
}
