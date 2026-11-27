package com.tamixa.application.stream

import com.tamixa.infrastructure.config.AppProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime

class AudioProxyCacheTest {

    @TempDir
    lateinit var dir: Path

    private fun cache(maxMb: Long = 2048) =
        AudioProxyCache(AppProperties(audio = AppProperties.AudioProperties(proxyCacheDir = dir.toString(), proxyCacheMaxMb = maxMb)))

    @Test
    fun `off when no folder is set`() {
        val off = AudioProxyCache(AppProperties())
        off.put("stories/1/ta/a.mp3", "v1", byteArrayOf(1))
        assertThat(off.enabled).isFalse()
        assertThat(off.get("stories/1/ta/a.mp3", "v1")).isNull()
    }

    @Test
    fun `a stored copy is served for the same key and version only`() {
        val c = cache()
        c.put("stories/89/ta/interactive_k1_default_tag.mp3", "abc", byteArrayOf(1, 2, 3))

        assertThat(c.get("stories/89/ta/interactive_k1_default_tag.mp3", "abc")).containsExactly(1, 2, 3)
        assertThat(c.get("stories/89/ta/interactive_k1_default_tag.mp3", "other")).isNull()
        assertThat(c.get("stories/89/ta/interactive_k1_default_tag.mp3", null)).isNull()
    }

    @Test
    fun `new audio for a key drops the older takes`() {
        val c = cache()
        val key = "stories/89/ta/interactive_k1_default_tag.mp3"
        c.put(key, null, byteArrayOf(1))
        c.put(key, "old", byteArrayOf(2))

        c.put(key, "new", byteArrayOf(3))

        assertThat(c.get(key, null)).isNull()
        assertThat(c.get(key, "old")).isNull()
        assertThat(c.get(key, "new")).containsExactly(3)
    }

    @Test
    fun `odd keys and versions never reach the disk`() {
        val c = cache()
        assertThat(c.fileFor("stories/../../etc/passwd", null)).isNull()
        assertThat(c.fileFor("other/1.mp3", null)).isNull()
        assertThat(c.fileFor("stories/1/ta/a.mp3", "../x")).isNull()
        assertThat(c.fileFor("stories/1/ta/a.mp3", "ok-1")).isNotNull()
    }

    @Test
    fun `trim deletes the least recently used files above the limit`() {
        val c = cache(maxMb = 16)
        val big = ByteArray(9 * 1024 * 1024)
        c.put("stories/1/ta/old.mp3", null, big)
        Files.setLastModifiedTime(c.fileFor("stories/1/ta/old.mp3", null)!!, FileTime.fromMillis(1_000))
        c.put("stories/1/ta/new.mp3", null, big)

        c.trim()

        assertThat(c.get("stories/1/ta/old.mp3", null)).isNull()
        assertThat(c.get("stories/1/ta/new.mp3", null)).isNotNull()
    }
}
