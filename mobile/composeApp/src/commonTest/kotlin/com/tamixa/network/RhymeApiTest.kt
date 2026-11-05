package com.tamixa.network

import com.tamixa.domain.RhymeLine
import com.tamixa.domain.RhymeLineTiming
import com.tamixa.repository.VoiceTestServer
import com.tamixa.repository.json
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RhymeApiTest {
    @Test
    fun listParsesCardsAndSendsFilters() = runTest {
        val server = VoiceTestServer { json("""[{"id":1,"title":"Humpty Dumpty","category":"classic","firstLine":"Humpty Dumpty sat on a wall,","lineCount":4,"extra":"ignored"}]""") }
        val list = RhymeApi(server.client).list(category = "classic", query = "hum")
        assertEquals("Humpty Dumpty", list.single().title)
        val url = server.requests.single().url
        assertTrue(url.encodedPath.endsWith("/rhymes"))
        assertEquals("classic", url.parameters["category"])
        assertEquals("hum", url.parameters["q"])
    }

    @Test
    fun narrationSendsVoiceAndReturnsAudio() = runTest {
        val server = VoiceTestServer {
            json("""{"rhymeId":3,"voiceKey":"cloned:5","audioUrl":"http://x/audio/a.mp3?sig=1","durationSeconds":12,"cached":true,"lyricsVersion":2}""")
        }
        val n = RhymeApi(server.client).narration(3, voiceProfileId = 5)
        assertEquals("cloned:5", n.voiceKey)
        assertTrue(n.cached)
        assertEquals("spoken", n.style)
        val req = server.requestsTo("POST", "/rhymes/3/narration").single()
        val body = (req.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
        assertEquals("""{"voiceProfileId":5}""", body)
    }

    @Test
    fun narrationErrorsCarryTheServerMessage() = runTest {
        val server = VoiceTestServer { json("""{"message":"That voice is still being prepared","status":422}""", HttpStatusCode.UnprocessableEntity) }
        val e = assertFailsWith<RhymeNarrationException> { RhymeApi(server.client).narration(3, 9) }
        assertEquals(422, e.status)
        assertEquals("That voice is still being prepared", e.message)
    }

    @Test
    fun readAlongMovesThroughLinesInOrder() {
        val lines = listOf(RhymeLine("Jack and Jill went up the hill", 0), RhymeLine("To fetch a pail of water.", 0), RhymeLine("Up Jack got, and home did trot,", 1))
        val duration = 9_000L
        val starts = RhymeLineTiming.lineStarts(lines, duration)
        assertEquals(3, starts.size)
        assertTrue(starts.zipWithNext().all { (a, b) -> a < b }, "lines start in order")
        assertEquals(-1, RhymeLineTiming.lineIndexAt(lines, 0, duration))
        assertEquals(0, RhymeLineTiming.lineIndexAt(lines, starts[0] + 1, duration))
        assertEquals(1, RhymeLineTiming.lineIndexAt(lines, starts[1] + 1, duration))
        assertEquals(2, RhymeLineTiming.lineIndexAt(lines, duration, duration))
        assertEquals(-1, RhymeLineTiming.lineIndexAt(emptyList(), 100, duration))
    }
}
