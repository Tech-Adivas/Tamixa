package com.tamixa.api.stream

import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.stream.AudioLinkSigner
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.stream.AudioProxyCache
import com.tamixa.infrastructure.config.AppProperties

// Proxies GET /audio/stories/... to backing storage when presigned URLs fall back to direct URLs.
// Supports HTTP Range requests (206 Partial Content) so iOS AVPlayer does not fail with -12939.
// Content-Type is derived from file extension so multiple audio formats (MP3, M4A, AAC, OGG, WAV) are supported.
// Cloned-voice audio (cloned_*) is served only with a valid signature from AudioLinkSigner.
// With app.audio.proxy-cache-dir set, public narration comes from S3 once per instance and then from local disk
// (AudioProxyCache); a URL carrying ?v= (set when audio is generated) is immutable, so phones may keep it.
@RestController
@RequestMapping("/audio")
@ConditionalOnProperty(name = ["app.storage.type"], havingValue = "s3")
class AudioStreamProxyController(
    private val proxyStorage: ProxyStoragePort,
    private val objectMapper: ObjectMapper,
    private val audioLinkSigner: AudioLinkSigner,
    private val audioProxyCache: AudioProxyCache = AudioProxyCache(AppProperties()),
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * The whole file from the local cache, downloading it once from storage when missing. Null when the cache is off,
     * the key is private (cloned voice), or storage has no such file.
     */
    private fun cachedBytes(key: String, version: String?): ByteArray? {
        if (!audioProxyCache.enabled || audioLinkSigner.requiresSignature(key)) return null
        audioProxyCache.get(key, version)?.let { return it }
        val bytes = proxyStorage.getObject(key) ?: return null
        audioProxyCache.put(key, version, bytes)
        log.info("Audio proxy cache: stored key={} v={} size={}", key, version, bytes.size)
        return bytes
    }

    /** Versioned public narration never changes at its URL: let phones and CDNs keep it. Everything else revalidates. */
    private fun cacheControl(key: String, version: String?): String =
        if (!version.isNullOrBlank() && VERSION.matches(version) && !audioLinkSigner.requiresSignature(key)) {
            "public, max-age=31536000, immutable"
        } else {
            "no-cache, no-store, must-revalidate"
        }

    /** Map file extension to media type for correct playback and Range requests. */
    private fun contentTypeForKey(key: String): MediaType {
        val ext = key.substringAfterLast('.').lowercase().take(8)
        return when (ext) {
            "mp3" -> MediaType.parseMediaType("audio/mpeg")
            "m4a", "mp4" -> MediaType.parseMediaType("audio/mp4")
            "aac" -> MediaType.parseMediaType("audio/aac")
            "ogg" -> MediaType.parseMediaType("audio/ogg")
            "wav" -> MediaType.parseMediaType("audio/wav")
            "weba", "webm" -> MediaType.parseMediaType("audio/webm")
            else -> MediaType.parseMediaType("audio/mpeg") // default for unknown
        }
    }

    @GetMapping("/**")
    fun streamAudio(request: HttpServletRequest): ResponseEntity<Any> {
        val key = request.requestURI.removePrefix("/audio").removePrefix("/").takeIf { it.isNotBlank() }
            ?: return jsonError(HttpStatus.BAD_REQUEST, "Missing path")
        if (!key.startsWith("stories/")) {
            log.warn("Rejected invalid audio path: {}", key)
            return jsonError(HttpStatus.BAD_REQUEST, "Invalid path")
        }
        // A parent's cloned-voice audio needs the signed link from the authenticated stream-url call.
        if (audioLinkSigner.requiresSignature(key) &&
            !audioLinkSigner.isValid(key, request.getParameter("exp"), request.getParameter("sig"))
        ) {
            log.warn("Audio proxy: refused unsigned or expired link to private audio key={}", key)
            return jsonError(HttpStatus.FORBIDDEN, "Link expired or invalid")
        }
        val rangeHeader = request.getHeader(HttpHeaders.RANGE)?.trim()?.takeIf { it.lowercase().startsWith("bytes=") }
        val version = request.getParameter("v")?.trim()?.takeIf { it.isNotEmpty() }
        return if (rangeHeader != null) {
            streamAudioRange(key, version, rangeHeader)
        } else {
            streamAudioFull(key, version)
        }
    }

    private fun jsonError(status: HttpStatus, message: String): ResponseEntity<Any> {
        val body = mapOf("message" to message, "status" to status.value())
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_JSON)
            .body(objectMapper.writeValueAsString(body))
    }

    private fun streamAudioFull(key: String, version: String?): ResponseEntity<Any> {
        log.info("Audio proxy: key={}", key)
        val bytes = cachedBytes(key, version) ?: proxyStorage.getObject(key)
            ?: return jsonError(HttpStatus.NOT_FOUND, "Audio not found")
        log.info("Audio proxy: served key={} size={}", key, bytes.size)
        return ResponseEntity.ok()
            .contentType(contentTypeForKey(key))
            .header(HttpHeaders.CONTENT_LENGTH, bytes.size.toString())
            .header(HttpHeaders.CACHE_CONTROL, cacheControl(key, version))
            .body(bytes)
    }

    private fun streamAudioRange(key: String, version: String?, rangeHeader: String): ResponseEntity<Any> {
        // With the local cache, the range is cut from the cached file (one download per file, none per range).
        val cached = cachedBytes(key, version)
        val totalLength = cached?.size?.toLong() ?: proxyStorage.getContentLength(key)
            ?: return jsonError(HttpStatus.NOT_FOUND, "Audio not found")
        val rangeValue = rangeHeader.removePrefix("bytes=").trim()
        val (start, end) = when {
            rangeValue.contains("-") -> {
                val parts = rangeValue.split("-", limit = 2)
                val s = parts[0].toLongOrNull() ?: 0L
                val e = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.toLongOrNull() ?: (totalLength - 1).coerceAtLeast(s)
                s to e.coerceAtMost(totalLength - 1).coerceAtLeast(s)
            }
            else -> 0L to (totalLength - 1).coerceAtLeast(0L)
        }
        val length = (end - start + 1).coerceIn(0, totalLength)
        val bytes = cached?.takeIf { start < it.size }?.copyOfRange(start.toInt(), (end + 1).toInt())
            ?: proxyStorage.getObjectRange(key, start, end)
            ?: return jsonError(HttpStatus.INTERNAL_SERVER_ERROR, "Stream failed")
        log.debug("Audio proxy: range key={} bytes={}-{}/{}", key, start, end, totalLength)
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
            .contentType(contentTypeForKey(key))
            .header(HttpHeaders.CONTENT_LENGTH, length.toString())
            .header(HttpHeaders.CONTENT_RANGE, "bytes $start-$end/$totalLength")
            .header(HttpHeaders.CACHE_CONTROL, cacheControl(key, version))
            .header(HttpHeaders.ACCEPT_RANGES, "bytes")
            .body(bytes)
    }

    private companion object {
        val VERSION = Regex("[A-Za-z0-9_-]{1,40}")
    }
}
