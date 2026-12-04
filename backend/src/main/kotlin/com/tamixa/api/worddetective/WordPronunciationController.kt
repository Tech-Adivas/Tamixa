package com.tamixa.api.worddetective

import com.tamixa.api.ApiVersion
import com.tamixa.application.worddetective.WordPronunciationService
import com.tamixa.application.worddetective.WordPronunciationUnavailableException
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.Refill
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

data class WordPronunciationRequest(val text: String = "", val language: String = "en")

data class WordPronunciationResponse(val text: String, val language: String, val audioUrl: String, val cached: Boolean)

/** Word Detective: spoken pronunciation of one vocabulary word (cached after the first request). */
@RestController
@RequestMapping("${ApiVersion.V1}/word-detective")
@PreAuthorize("hasRole('PARENT')")
class WordPronunciationController(
    private val service: WordPronunciationService,
    @Value("\${app.word-detective.pronunciations-per-parent-per-hour:200}") private val perParentPerHour: Long,
) {
    private val buckets = ConcurrentHashMap<String, Bucket>()

    @PostMapping("/pronunciations")
    fun pronounce(@RequestBody body: WordPronunciationRequest): ResponseEntity<Any> {
        val principal = SecurityContextHolder.getContext().authentication?.name
            ?: return error(HttpStatus.UNAUTHORIZED, "Not signed in")
        val bucket = buckets.computeIfAbsent(principal) {
            Bucket.builder().addLimit(Bandwidth.classic(perParentPerHour, Refill.greedy(perParentPerHour, Duration.ofHours(1)))).build()
        }
        if (!bucket.tryConsume(1)) return error(HttpStatus.TOO_MANY_REQUESTS, "Lots of listening! Let's take a little break.")
        return try {
            val p = service.pronounce(body.text, body.language)
            ResponseEntity.ok(WordPronunciationResponse(p.text, p.language, p.audioUrl, p.cached))
        } catch (e: IllegalArgumentException) {
            error(HttpStatus.BAD_REQUEST, e.message ?: "Invalid word")
        } catch (e: WordPronunciationUnavailableException) {
            error(HttpStatus.SERVICE_UNAVAILABLE, e.message ?: "Pronunciation unavailable")
        }
    }

    private fun error(status: HttpStatus, message: String): ResponseEntity<Any> =
        ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(mapOf("message" to message, "status" to status.value()))
}
