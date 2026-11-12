package com.tamixa.application.rhyme

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.port.SpeechToTextPort
import com.tamixa.application.port.narration.AlignedWord
import com.tamixa.application.port.narration.SpeechAlignmentPort
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.timeout
import org.mockito.kotlin.verify

private fun rhyme(id: Long = 1, published: Boolean = true, lyrics: String = "Twinkle, twinkle, little star,\nHow I wonder what you are!", language: String = "en") =
    Rhyme(
        id = id, title = "Twinkle", slug = "twinkle-$id", lyrics = lyrics, language = language,
        copyrightStatus = RhymeCopyrightStatus.PUBLIC_DOMAIN, copyrightSource = "Traditional", isPublished = published,
    )

private class OneRhyme(private val r: Rhyme?) : RhymeRepositoryPort {
    override fun save(rhyme: Rhyme) = rhyme
    override fun findById(id: Long) = r?.takeIf { it.id == id }
    override fun findBySlug(slug: String) = null
    override fun findAll() = listOfNotNull(r)
    override fun findPublished() = listOfNotNull(r).filter { it.isPublished }
    override fun deleteById(id: Long) {}
}

class RhymeSingingScorerTest {
    @Test
    fun `exact singing scores 100 percent`() {
        val s = RhymeSingingScorer.score("little star", "Little star!")
        assertEquals(2, s.correct)
        assertEquals(100, s.accuracy)
        assertTrue(s.confident)
    }

    @Test
    fun `children's pronunciation is tolerated`() {
        assertTrue(RhymeSingingScorer.similar("wonder", "wunder"))
        assertTrue(RhymeSingingScorer.similar("diamond", "dimond"))
        assertTrue(RhymeSingingScorer.similar("twinkle", "tinkle"))
        assertTrue(RhymeSingingScorer.similar("star", "stah"))
        assertFalse(RhymeSingingScorer.similar("star", "moon"))
        assertFalse(RhymeSingingScorer.similar("up", "on"))
    }

    @Test
    fun `numbers sung as digits count`() {
        assertEquals(100, RhymeSingingScorer.score("three bags full", "3 bags full").accuracy)
    }

    @Test
    fun `partial singing gives the real fraction`() {
        val s = RhymeSingingScorer.score("how I wonder what you are", "how I wonder")
        assertEquals(3, s.correct)
        assertEquals(6, s.total)
        assertEquals(50, s.accuracy)
        assertEquals(listOf(true, true, true, false, false, false), s.words.map { it.matched })
    }

    @Test
    fun `extra words are ignored and a word is never counted twice`() {
        val s = RhymeSingingScorer.score("star", "star star star star")
        assertEquals(1, s.correct)
        assertEquals(100, s.accuracy)
        val order = RhymeSingingScorer.score("up above the world", "world up")
        assertEquals(1, order.correct, "words must be matched in order")
    }

    @Test
    fun `silence is not confident and never fakes a score`() {
        val s = RhymeSingingScorer.score("little star", "")
        assertFalse(s.confident)
        assertEquals(0, s.correct)
    }

    @Test
    fun `tamil words keep their vowel signs`() {
        val t = RhymeSingingScorer.tokens("நிலா நிலா ஓடி வா")
        assertEquals(listOf("நிலா", "நிலா", "ஓடி", "வா"), t)
        assertEquals(100, RhymeSingingScorer.score("ஓடி வா", "ஓடி வா").accuracy)
    }

    @Test
    fun `display words keep lyric spelling`() {
        val s = RhymeSingingScorer.score("Little Bo-Peep", "little bo peep")
        assertEquals(listOf("Little", "Bo", "Peep"), s.words.map { it.expected })
        assertEquals(100, s.accuracy)
    }
}

class RhymeSingingServiceTest {
    private val stt = mock<SpeechToTextPort> {
        on { transcribe(any(), any(), any(), anyOrNull()) } doReturn "twinkle twinkle little star"
    }

    @Test
    fun `scores the real transcript against the expected words`() {
        val service = RhymeSingingService(OneRhyme(rhyme()), stt)
        val result = service.scoreAttempt(1, "little star", byteArrayOf(1, 2, 3), "a.m4a")
        assertEquals(100, result.score.accuracy)
        assertEquals("twinkle twinkle little star", result.heardText)
        // No hint: the model would copy it into the transcript.
        verify(stt).transcribe(any(), eq("a.m4a"), eq("en"), isNull())
    }

    @Test
    fun `words from another rhyme are rejected`() {
        val service = RhymeSingingService(OneRhyme(rhyme()), stt)
        assertThrows<RhymeLyricsMismatchException> { service.scoreAttempt(1, "humpty dumpty", byteArrayOf(1), "a.m4a") }
        verify(stt, never()).transcribe(any(), any(), any(), anyOrNull())
    }

    @Test
    fun `unpublished rhymes cannot be played`() {
        val service = RhymeSingingService(OneRhyme(rhyme(published = false)), stt)
        assertThrows<RhymeNotFoundException> { service.scoreAttempt(1, "little star", byteArrayOf(1), "a.m4a") }
    }

    @Test
    fun `recognition failure is reported, not scored`() {
        val failing = mock<SpeechToTextPort> { on { transcribe(any(), any(), any(), anyOrNull()) } doReturn null }
        val service = RhymeSingingService(OneRhyme(rhyme()), failing)
        assertThrows<RhymeSingingUnavailableException> { service.scoreAttempt(1, "little star", byteArrayOf(1), "a.m4a") }
    }

    @Test
    fun `run detection follows word order`() {
        val words = listOf("how", "i", "wonder", "what")
        assertTrue(RhymeSingingService.containsRun(words, listOf("i", "wonder")))
        assertFalse(RhymeSingingService.containsRun(words, listOf("wonder", "i")))
    }
}

class RhymeWordTimingServiceTest {
    private val mapper: ObjectMapper = jacksonObjectMapper()
    private val audio = RhymeAudio(
        rhymeId = 1, voiceProfileId = null, voiceKey = "default", lyricsVersion = 1, narrationConfig = "spoken-v1",
        provider = "elevenlabs", model = "x", storagePath = "stories/rhymes/1/en/v1-abc/narrator.mp3", durationSeconds = 10,
    )

    @Test
    fun `without alignment the status says unavailable`() {
        val service = RhymeWordTimingService(mapper, alignment = null, audioStorage = null, proxyStorage = null)
        val t = service.timingsFor(rhyme(), audio)
        assertEquals(RhymeTimingStatus.UNAVAILABLE, t.status)
        assertTrue(t.words.isEmpty())
    }

    @Test
    fun `stored timings for the same audio are returned`() {
        val words = listOf(AlignedWord("Twinkle", 0.1, 0.5))
        val stored = mapper.writeValueAsBytes(RhymeWordTimingService.StoredTimings(audio.storagePath, 1234, words))
        val proxy = mock<ProxyStoragePort> {
            on { getContentLength(audio.storagePath) } doReturn 1234L
            on { getObject(RhymeWordTimingService.timingsKeyFor(audio.storagePath)) } doReturn stored
        }
        val service = RhymeWordTimingService(mapper, mock<SpeechAlignmentPort>(), mock<AudioStorageService>(), proxy)
        val t = service.timingsFor(rhyme(), audio)
        assertEquals(RhymeTimingStatus.READY, t.status)
        assertEquals("Twinkle", t.words.single().text)
    }

    @Test
    fun `missing timings are aligned in the background from the rhyme lines`() {
        val mp3 = ByteArray(2000) { 1 }
        val proxy = mock<ProxyStoragePort> {
            on { getContentLength(audio.storagePath) } doReturn 2000L
            on { getObject(audio.storagePath) } doReturn mp3
        }
        val alignment = mock<SpeechAlignmentPort> {
            on { alignWords(any(), any()) } doReturn listOf(AlignedWord("Twinkle", 0.0, 0.4))
        }
        val storage = mock<AudioStorageService> { on { putNarrationObject(any(), any(), any()) } doReturn true }
        val service = RhymeWordTimingService(mapper, alignment, storage, proxy)
        val first = service.timingsFor(rhyme(), audio)
        assertEquals(RhymeTimingStatus.PENDING, first.status)
        verify(alignment, timeout(2000)).alignWords(eq(mp3), eq("Twinkle, twinkle, little star,\nHow I wonder what you are!"))
        verify(storage, timeout(2000)).putNarrationObject(eq(RhymeWordTimingService.timingsKeyFor(audio.storagePath)), any(), eq("application/json"))
        service.shutdown()
    }

    @Test
    fun `admin status is null before the rhyme was ever narrated`() {
        val service = RhymeWordTimingService(mapper, alignment = null, audioStorage = null, proxyStorage = null)
        assertNull(service.storedStatus(null))
    }
}
