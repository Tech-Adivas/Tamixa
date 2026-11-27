package com.tamixa.api.stream

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.stream.AudioLinkSigner
import com.tamixa.application.stream.AudioProxyCache
import com.tamixa.infrastructure.config.AppProperties
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.nio.file.Path

/** GET /audio with the disk cache on: storage is read once per file, ranges come from the copy. */
class AudioStreamProxyCacheTest {

    @TempDir
    lateinit var dir: Path

    private val key = "stories/89/ta/interactive_kayal_1_default_tag.mp3"
    private val audio = ByteArray(100) { it.toByte() }
    private val storage = mock<ProxyStoragePort> { on { getObject(any()) } doReturn audio }

    private fun mvc() = AppProperties(audio = AppProperties.AudioProperties(proxyCacheDir = dir.toString(), linkSigningSecret = "s")).let { props ->
        MockMvcBuilders.standaloneSetup(
            AudioStreamProxyController(storage, ObjectMapper(), AudioLinkSigner(props), AudioProxyCache(props)),
        ).build()
    }

    @Test
    fun `a file is fetched from storage once, then served from disk`() {
        val m = mvc()
        repeat(3) { m.perform(get("/audio/$key?v=abc")).andExpect(status().isOk).andExpect(content().bytes(audio)) }

        verify(storage, times(1)).getObject(key)
    }

    @Test
    fun `range requests are cut from the cached copy`() {
        val m = mvc()
        m.perform(get("/audio/$key?v=abc").header(HttpHeaders.RANGE, "bytes=10-19"))
            .andExpect(status().isPartialContent)
            .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 10-19/100"))
            .andExpect(content().bytes(audio.copyOfRange(10, 20)))
        m.perform(get("/audio/$key?v=abc").header(HttpHeaders.RANGE, "bytes=90-"))
            .andExpect(status().isPartialContent)
            .andExpect(content().bytes(audio.copyOfRange(90, 100)))

        verify(storage, times(1)).getObject(key)
        verify(storage, never()).getObjectRange(any(), any(), any())
        verify(storage, never()).getContentLength(anyOrNull())
    }

    @Test
    fun `versioned narration may be kept by phones, unversioned must revalidate`() {
        val m = mvc()
        m.perform(get("/audio/$key?v=abc")).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable"))
        m.perform(get("/audio/$key")).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate"))
    }
}
