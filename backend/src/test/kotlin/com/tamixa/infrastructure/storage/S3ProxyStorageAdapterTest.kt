package com.tamixa.infrastructure.storage

import com.tamixa.infrastructure.config.AppProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import software.amazon.awssdk.core.ResponseInputStream
import software.amazon.awssdk.http.AbortableInputStream
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.GetObjectResponse
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/**
 * Every S3 download must hand its connection back, even when the read fails halfway: on 2026-11-28 unclosed streams
 * leaked pooled connections until every cover, audio and recording request hung.
 */
class S3ProxyStorageAdapterTest {

    private class TrackedStream(private val inner: InputStream, private val failAfter: Int = -1) : InputStream() {
        var closed = false
        private var read = 0
        override fun read(): Int {
            if (failAfter in 0..read) throw IOException("connection reset")
            read++
            return inner.read()
        }
        override fun close() { closed = true; inner.close() }
    }

    private fun adapterReturning(stream: TrackedStream): S3ProxyStorageAdapter {
        val s3 = mock<S3Client>()
        whenever(s3.getObject(any<GetObjectRequest>())).thenReturn(
            ResponseInputStream(GetObjectResponse.builder().build(), AbortableInputStream.create(stream)),
        )
        return S3ProxyStorageAdapter(s3, AppProperties())
    }

    @Test
    fun `a full download returns the bytes and closes the stream`() {
        val stream = TrackedStream(ByteArrayInputStream(byteArrayOf(1, 2, 3)))
        assertThat(adapterReturning(stream).getObject("curated_covers/1.png")).containsExactly(1, 2, 3)
        assertThat(stream.closed).isTrue()
    }

    @Test
    fun `a download that breaks halfway still closes the stream`() {
        val stream = TrackedStream(ByteArrayInputStream(ByteArray(100)), failAfter = 10)
        assertThat(adapterReturning(stream).getObject("curated_covers/1.png")).isNull()
        assertThat(stream.closed).isTrue()
    }

    @Test
    fun `a ranged download that breaks halfway still closes the stream`() {
        val stream = TrackedStream(ByteArrayInputStream(ByteArray(100)), failAfter = 5)
        assertThat(adapterReturning(stream).getObjectRange("stories/1/ta/a.mp3", 0, 99)).isNull()
        assertThat(stream.closed).isTrue()
    }
}
