package com.tamixa.application.stream

import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.FileTime
import java.util.concurrent.atomic.AtomicLong
import kotlin.io.path.isRegularFile

/**
 * Local disk copies of narration files served by GET /audio (app.audio.proxy-cache-dir; blank = off).
 *
 * Without it every play, and every range request of the player, downloads the file again from S3 before the first
 * byte reaches the listener (tens of seconds over a long link). With it a file is fetched from storage once per
 * backend instance and then served from disk.
 *
 * A copy is identified by its storage key plus the URL's `v` version (set when audio is generated), so a re-recorded
 * scene never plays an old copy. Writing new audio for a key also drops this instance's older copies of that key.
 * The folder is kept under app.audio.proxy-cache-max-mb by deleting the least recently used files.
 */
@Component
class AudioProxyCache(appProperties: AppProperties) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val dir: Path? = appProperties.audio.proxyCacheDir.trim().takeIf { it.isNotEmpty() }
        ?.let { Paths.get(it).toAbsolutePath().normalize() }
    private val maxBytes: Long = appProperties.audio.proxyCacheMaxMb.coerceAtLeast(16) * 1024L * 1024L
    private val writesSinceTrim = AtomicLong()

    init {
        dir?.let { log.info("Audio proxy cache on: dir={} maxMb={}", it, maxBytes / (1024 * 1024)) }
    }

    val enabled: Boolean get() = dir != null

    /** The cached file for [key] at [version], or null when off, missing or unreadable. A hit marks it recently used. */
    fun get(key: String, version: String?): ByteArray? {
        val file = fileFor(key, version) ?: return null
        return try {
            if (!file.isRegularFile()) return null
            Files.readAllBytes(file).also { Files.setLastModifiedTime(file, FileTime.fromMillis(System.currentTimeMillis())) }
        } catch (e: Exception) {
            log.warn("Audio proxy cache: read failed key={} error={}", key, e.message)
            null
        }
    }

    /** Keeps [bytes] as the copy of [key] at [version]; drops older copies of the same key first. Never throws. */
    fun put(key: String, version: String?, bytes: ByteArray) {
        val file = fileFor(key, version) ?: return
        try {
            evictKey(key)
            Files.createDirectories(file.parent)
            val tmp = Files.createTempFile(file.parent, file.fileName.toString(), ".part")
            Files.write(tmp, bytes)
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            if (writesSinceTrim.incrementAndGet() % 20 == 1L) trim()
        } catch (e: Exception) {
            log.warn("Audio proxy cache: write failed key={} error={}", key, e.message)
        }
    }

    /** Drops every cached copy of [key] (all versions) on this instance. */
    fun evictKey(key: String) {
        val base = fileFor(key, null) ?: return
        val parent = base.parent ?: return
        if (!Files.isDirectory(parent)) return
        val name = base.fileName.toString()
        try {
            Files.list(parent).use { files ->
                files.filter { f -> f.fileName.toString().let { it == name || it.startsWith("$name$VERSION_SEP") } }
                    .forEach { Files.deleteIfExists(it) }
            }
        } catch (e: Exception) {
            log.warn("Audio proxy cache: evict failed key={} error={}", key, e.message)
        }
    }

    /** Deletes least recently used files until the folder is under the size limit. */
    internal fun trim() {
        val root = dir ?: return
        if (!Files.isDirectory(root)) return
        try {
            val files = Files.walk(root).use { s -> s.filter { it.isRegularFile() }.toList() }
                .map { Triple(it, Files.size(it), Files.getLastModifiedTime(it).toMillis()) }
            var total = files.sumOf { it.second }
            if (total <= maxBytes) return
            for ((f, size, _) in files.sortedBy { it.third }) {
                if (total <= maxBytes) break
                if (Files.deleteIfExists(f)) total -= size
            }
            log.info("Audio proxy cache: trimmed to {} MB", total / (1024 * 1024))
        } catch (e: Exception) {
            log.warn("Audio proxy cache: trim failed error={}", e.message)
        }
    }

    /** Only public narration keys under stories/ map to files; anything odd (or off) gives null. */
    internal fun fileFor(key: String, version: String?): Path? {
        val root = dir ?: return null
        if (!key.startsWith("stories/") || key.contains("..") || key.contains('\\') || key.contains(':')) return null
        val v = version?.trim()?.takeIf { it.isNotEmpty() }
        if (v != null && !VERSION.matches(v)) return null
        val file = root.resolve(key + (v?.let { "$VERSION_SEP$it" } ?: "")).normalize()
        return file.takeIf { it.startsWith(root) && it != root }
    }

    companion object {
        private const val VERSION_SEP = "@v"
        private val VERSION = Regex("[A-Za-z0-9_-]{1,40}")

        /** A short version stamp for a newly generated audio URL (`?v=`). */
        fun newVersion(): String = System.currentTimeMillis().toString(36)
    }
}
