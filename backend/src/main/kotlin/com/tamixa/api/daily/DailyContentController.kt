package com.tamixa.api.daily

import com.fasterxml.jackson.databind.JsonNode
import com.tamixa.api.ApiVersion
import com.tamixa.application.daily.DailyAudioService
import com.tamixa.application.daily.DailyAudioUnavailableException
import com.tamixa.application.daily.DailyContentService
import com.tamixa.application.daily.DailyItemNotFoundException
import com.tamixa.application.daily.DailyItemView
import com.tamixa.application.daily.DailyPackageView
import com.tamixa.application.port.ParentRepositoryPort
import com.tamixa.domain.daily.DailyReviewStatus
import com.tamixa.domain.daily.Thirukkural
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.LocalDate

data class DailyKuralResponse(
    val number: Int,
    val chapterNumber: Int,
    val chapterNameTa: String,
    val chapterNameEn: String,
    val sectionNameTa: String,
    val sectionNameEn: String,
    val iyalNameTa: String,
    val iyalNameEn: String,
    /** The verified original couplet (never AI-generated). */
    val line1: String,
    val line2: String,
    val textSource: String,
)

data class DailySourceResponse(val name: String?, val url: String?)

/** The sourced proverb (never AI-written). */
data class DailyProverbResponse(val id: Long, val text: String, val note: String?, val source: String)

data class DailyProgressResponse(val completed: Boolean, val correct: Boolean?, val attempts: Int, val hintsUsed: Int)

data class DailyItemResponse(
    val id: Long,
    val category: String,
    val contentDate: LocalDate,
    val fromEarlierDay: Boolean,
    val topic: String?,
    val difficulty: String?,
    val ageMin: Int,
    val ageMax: Int,
    /** Category fields; every child-facing text is {"ta": …, "en": …}. */
    val payload: JsonNode,
    val kural: DailyKuralResponse?,
    val proverb: DailyProverbResponse?,
    val source: DailySourceResponse?,
    /** All explanations are AI-written; true when an admin has approved this item. */
    val humanReviewed: Boolean,
    val progress: DailyProgressResponse?,
    val favorite: Boolean,
)

data class DailyPackageResponse(
    val date: LocalDate,
    val timezone: String,
    val total: Int,
    val completed: Int,
    val streakDays: Int,
    val items: List<DailyItemResponse>,
    val missing: List<String>,
)

data class DailyProgressRequest(
    val completed: Boolean = false,
    val correct: Boolean? = null,
    val attempts: Int? = null,
    val hintsUsed: Int? = null,
    val language: String? = null,
    val ageBand: String? = null,
)

data class DailyFavoriteRequest(val favorite: Boolean)

data class DailyAudioResponse(val audioUrl: String, val durationSeconds: Int, val cached: Boolean)

/** Fun & Learn → Today: the day's items (one per category), the family's progress, favourites and narration. */
@RestController
@RequestMapping("${ApiVersion.V1}/daily-content")
@PreAuthorize("hasRole('PARENT')")
class DailyContentController(
    private val service: DailyContentService,
    private val audio: DailyAudioService,
    private val parentRepository: ParentRepositoryPort,
) {
    /** Today's package (or an earlier day's with ?date=; future dates return today). */
    @GetMapping
    fun today(@RequestParam(required = false) date: LocalDate?): DailyPackageResponse =
        service.packageFor(currentParentId(), date ?: service.today()).toResponse()

    @GetMapping("/items/{id}")
    fun item(@PathVariable id: Long): DailyItemResponse = service.itemView(currentParentId(), id).toResponse()

    @PostMapping("/items/{id}/progress")
    fun progress(@PathVariable id: Long, @RequestBody body: DailyProgressRequest): DailyProgressResponse {
        val p = service.recordProgress(currentParentId(), id, body.completed, body.correct, body.attempts, body.hintsUsed, body.language, body.ageBand)
        return DailyProgressResponse(p.completed, p.correct, p.attempts, p.hintsUsed)
    }

    @PutMapping("/items/{id}/favorite")
    fun favorite(@PathVariable id: Long, @RequestBody body: DailyFavoriteRequest): ResponseEntity<Void> {
        service.setFavorite(currentParentId(), id, body.favorite)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/items/{id}/favorite")
    fun unfavorite(@PathVariable id: Long): ResponseEntity<Void> {
        service.setFavorite(currentParentId(), id, false)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/favorites")
    fun favorites(): List<DailyItemResponse> = service.favorites(currentParentId()).map { it.toResponse() }

    /** Narration of one part of an item (generated once, then cached). part = main | couplet | explanation. */
    @PostMapping("/items/{id}/audio")
    fun audio(@PathVariable id: Long, @RequestParam(defaultValue = "en") language: String, @RequestParam(defaultValue = "main") part: String): DailyAudioResponse {
        service.publishedItem(id)
        val a = audio.audio(id, language, part)
        return DailyAudioResponse(a.audioUrl, a.durationSeconds, a.cached)
    }

    @ExceptionHandler(DailyItemNotFoundException::class)
    fun notFound(e: DailyItemNotFoundException): ResponseEntity<Map<String, Any>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to (e.message ?: "Not found"), "status" to 404))

    @ExceptionHandler(DailyAudioUnavailableException::class)
    fun audioUnavailable(e: DailyAudioUnavailableException): ResponseEntity<Map<String, Any>> =
        ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(mapOf("message" to (e.message ?: "Audio unavailable"), "status" to 503))

    private fun currentParentId(): Long {
        val email = SecurityContextHolder.getContext().authentication?.name
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in")
        return parentRepository.findByEmail(email)?.id
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in")
    }

    companion object {
        const val KURAL_TEXT_SOURCE =
            "Original text, cross-checked between tk120404/thirukkural (Apache-2.0) and nramc/thirukkural-api (MIT)"

        fun Thirukkural.toResponse(): DailyKuralResponse? = if (!verified) null else DailyKuralResponse(
            number, chapterNumber, chapterNameTa, chapterNameEn, sectionNameTa, sectionNameEn, iyalNameTa, iyalNameEn,
            line1!!, line2!!, KURAL_TEXT_SOURCE,
        )

        fun DailyItemView.toResponse() = DailyItemResponse(
            id = item.id,
            category = item.category.code,
            contentDate = item.contentDate,
            fromEarlierDay = fromEarlierDay,
            topic = item.topic,
            difficulty = item.difficulty,
            ageMin = item.ageMin,
            ageMax = item.ageMax,
            payload = item.payload,
            kural = kural?.toResponse(),
            proverb = proverb?.let { DailyProverbResponse(it.id, it.text, it.note, com.tamixa.application.daily.DailyContentService.PROVERB_SOURCE) },
            source = if (item.sourceName != null || item.sourceUrl != null) DailySourceResponse(item.sourceName, item.sourceUrl) else null,
            humanReviewed = item.reviewStatus == DailyReviewStatus.APPROVED,
            progress = progress?.let { DailyProgressResponse(it.completed, it.correct, it.attempts, it.hintsUsed) },
            favorite = favorite,
        )

        fun DailyPackageView.toResponse() = DailyPackageResponse(
            date = date,
            timezone = timezone,
            total = total,
            completed = completedToday,
            streakDays = streakDays,
            items = items.map { it.toResponse() },
            missing = missing.map { it.code },
        )
    }
}
