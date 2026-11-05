package com.tamixa.api.rhyme

import com.tamixa.api.ApiVersion
import com.tamixa.application.rhyme.RhymeSingingService
import com.tamixa.infrastructure.config.AppProperties
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.Refill
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

data class SungWordResponse(val expected: String, val heard: String?, val matched: Boolean)

data class SingAttemptResponse(
    val rhymeId: Long,
    /** SCORED, or UNCLEAR when too little was heard to judge — the app asks the child to sing again. */
    val status: String,
    val heardText: String,
    val words: List<SungWordResponse>,
    val correct: Int,
    val total: Int,
    /** Word-level accuracy: correct / total × 100. */
    val accuracy: Int,
)

/**
 * Rhymes Catcher: the app sends a short recording of the child singing the missing words of a rhyme plus those
 * words; the response is the real word-level score. The recording is processed in memory and not stored.
 */
@RestController
@RequestMapping("${ApiVersion.V1}/rhymes")
@PreAuthorize("hasRole('PARENT')")
class RhymeSingingController(
    private val singingService: RhymeSingingService,
    @Value("\${app.rhymes.singing.enabled:true}") private val enabled: Boolean,
    @Value("\${app.rhymes.singing.max-audio-bytes:1572864}") private val maxAudioBytes: Long,
    @Value("\${app.rhymes.singing.per-parent-per-hour:120}") private val perParentPerHour: Long,
    private val appProperties: AppProperties,
    private val redisTemplate: ObjectProvider<RedisTemplate<String, String>>,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Per-account limit; bounds transcription cost. Redis-shared when app.rate-limit.use-redis=true. */
    private val buckets = ConcurrentHashMap<String, Bucket>()

    @PostMapping("/{id}/sing-attempts", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun singAttempt(
        @PathVariable id: Long,
        @RequestParam("audio") audio: MultipartFile,
        @RequestParam("expected") expected: String,
    ): ResponseEntity<Any> {
        if (!enabled) return error(HttpStatus.SERVICE_UNAVAILABLE, "Singing games are turned off")
        val principal = SecurityContextHolder.getContext().authentication?.name
            ?: return error(HttpStatus.UNAUTHORIZED, "Not signed in")
        if (audio.isEmpty) return error(HttpStatus.BAD_REQUEST, "Recording is empty")
        if (audio.size > maxAudioBytes) return error(HttpStatus.PAYLOAD_TOO_LARGE, "Recording is too long")
        val type = audio.contentType.orEmpty().lowercase()
        if (type.isNotBlank() && !type.startsWith("audio/") && type != MediaType.APPLICATION_OCTET_STREAM_VALUE) {
            return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Recording must be audio")
        }
        if (expected.isBlank() || expected.length > MAX_EXPECTED_CHARS) return error(HttpStatus.BAD_REQUEST, "Invalid words to sing")
        if (!tryConsume(principal)) {
            log.warn("Rhyme singing rate limit exceeded rhymeId={} limit={}/hr", id, perParentPerHour)
            return error(HttpStatus.TOO_MANY_REQUESTS, "Lots of singing! Let's take a little break.")
        }
        val result = singingService.scoreAttempt(
            rhymeId = id,
            expectedText = expected,
            audio = audio.bytes,
            fileName = audio.originalFilename?.takeIf { it.isNotBlank() } ?: "singing.m4a",
        )
        val s = result.score
        return ResponseEntity.ok(
            SingAttemptResponse(
                rhymeId = result.rhymeId,
                status = if (s.confident) "SCORED" else "UNCLEAR",
                heardText = result.heardText,
                words = s.words.map { SungWordResponse(it.expected, it.heard, it.matched) },
                correct = s.correct,
                total = s.total,
                accuracy = s.accuracy,
            ),
        )
    }

    private fun tryConsume(principal: String): Boolean {
        val redis = if (appProperties.rateLimit.useRedis) redisTemplate.getIfAvailable() else null
        if (redis != null) {
            try {
                val hourWindow = System.currentTimeMillis() / 3_600_000L
                val key = "$REDIS_KEY_PREFIX${principal.replace(":", "_").replace(" ", "_").take(120)}:$hourWindow"
                val count = redis.opsForValue().increment(key) ?: 1L
                if (count == 1L) redis.expire(key, Duration.ofSeconds(3900))
                return count <= perParentPerHour
            } catch (e: Exception) {
                // Not fail-open: every attempt is a paid transcription, so keep the per-instance limit instead.
                log.warn("Redis rhyme singing rate limit failed, using in-memory limit: {}", e.message)
            }
        }
        val bucket = buckets.computeIfAbsent(principal) {
            Bucket.builder()
                .addLimit(Bandwidth.classic(perParentPerHour, Refill.greedy(perParentPerHour, Duration.ofHours(1))))
                .build()
        }
        return bucket.tryConsume(1)
    }

    private fun error(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("message" to message, "status" to status.value()))

    private companion object {
        const val REDIS_KEY_PREFIX = "rl:rhyme-singing:"
        const val MAX_EXPECTED_CHARS = 400
    }
}
