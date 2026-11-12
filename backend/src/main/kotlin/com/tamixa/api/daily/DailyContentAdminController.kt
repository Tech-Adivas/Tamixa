package com.tamixa.api.daily

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.api.ApiVersion
import com.tamixa.application.daily.DailyContentService
import com.tamixa.application.daily.DailyItemNotFoundException
import com.tamixa.application.daily.KuralNotAvailableException
import com.tamixa.application.daily.ThirukkuralService
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.DailyReviewStatus
import com.tamixa.domain.daily.Thirukkural
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate

data class AdminDailyItemResponse(
    val id: Long,
    val contentDate: LocalDate,
    val category: String,
    val status: String,
    val payload: JsonNode,
    val topic: String?,
    val difficulty: String?,
    val ageMin: Int,
    val ageMax: Int,
    val thirukkuralNumber: Int?,
    val kural: DailyKuralResponse?,
    val proverbId: Long?,
    val proverbText: String?,
    val sourceName: String?,
    val sourceUrl: String?,
    val verificationStatus: String,
    val reviewStatus: String,
    val reviewedAt: Instant?,
    val generatedBy: String,
    val generationAttempts: Int,
    val validationNotes: String?,
    val createdAt: Instant,
    val publishedAt: Instant?,
)

data class AdminDailyRunResponse(
    val id: Long, val contentDate: LocalDate, val category: String, val attempt: Int, val outcome: String,
    val reason: String?, val itemId: Long?, val triggeredBy: String, val createdAt: Instant,
)

data class AdminDailyGenerateRequest(val date: LocalDate, val category: String? = null, val kuralNumber: Int? = null)

data class AdminDailyGenerateResponse(val date: LocalDate, val published: List<String>, val failed: List<String>, val skipped: List<String>)

data class AdminDailyStatusRequest(val status: String? = null, val review: String? = null)

data class AdminKuralResponse(
    val number: Int, val chapterNumber: Int, val chapterNameTa: String, val chapterNameEn: String,
    val line1: String?, val line2: String?,
    val sourceA: List<String>, val sourceB: List<String>,
    val verificationStatus: String, val verificationNote: String?, val verifiedAt: Instant?,
)

data class AdminKuralVerifyRequest(val source: String)

data class AdminProverbStatusRequest(val status: String, val reason: String? = null)

data class AdminCompareModelsRequest(val models: List<String>, val categories: List<String>? = null)

/** Content ops for Daily Discovery. Kural and proverb source texts can only be chosen between imported versions here. */
@RestController
@RequestMapping("${ApiVersion.V1}/admin/daily-content")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CONTENT_MANAGER')")
class DailyContentAdminController(
    private val service: DailyContentService,
    private val kurals: ThirukkuralService,
    private val proverbs: com.tamixa.application.daily.ProverbService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Every item (all statuses, newest first per category) between two dates, default: yesterday to tomorrow. */
    @GetMapping("/items")
    fun items(@RequestParam(required = false) from: LocalDate?, @RequestParam(required = false) to: LocalDate?): List<AdminDailyItemResponse> {
        val today = service.today()
        val start = from ?: today.minusDays(1)
        val end = (to ?: today.plusDays(1)).let { if (it.isBefore(start)) start else it }
        require(end.toEpochDay() - start.toEpochDay() <= 62) { "Pick at most two months" }
        return service.adminItems(start, end).map { it.toAdmin() }
    }

    @GetMapping("/runs")
    fun runs(@RequestParam date: LocalDate): List<AdminDailyRunResponse> = service.adminRuns(date).map {
        AdminDailyRunResponse(it.id, it.contentDate, it.category.code, it.attempt, it.outcome.name, it.reason, it.itemId, it.triggeredBy, it.createdAt)
    }

    @GetMapping("/today")
    fun today(): Map<String, Any> = mapOf("date" to service.today(), "timezone" to service.zone.id, "categories" to service.categories.map { it.code })

    /** Generates the missing items of a date, or replaces one category's item (category given). */
    @PostMapping("/generate")
    fun generate(@RequestBody body: AdminDailyGenerateRequest): AdminDailyGenerateResponse {
        val today = service.today()
        require(!body.date.isBefore(today.minusDays(7)) && !body.date.isAfter(today.plusDays(7))) { "Date must be within a week of today" }
        val by = "admin"
        log.info("Admin daily content generate date={} category={}", body.date, body.category ?: "missing")
        if (body.category == null) {
            val r = service.ensurePackage(body.date, by)
            return AdminDailyGenerateResponse(r.date, r.published.map { it.code }, r.failed.map { it.code }, r.skipped.map { it.code })
        }
        val category = DailyCategory.fromCode(body.category) ?: throw IllegalArgumentException("Unknown category")
        val created = service.regenerate(body.date, category, by, body.kuralNumber)
        return if (created != null) AdminDailyGenerateResponse(body.date, listOf(category.code), emptyList(), emptyList())
        else AdminDailyGenerateResponse(body.date, emptyList(), listOf(category.code), emptyList())
    }

    @PostMapping("/items/{id}/status")
    fun status(@PathVariable id: Long, @RequestBody body: AdminDailyStatusRequest): AdminDailyItemResponse {
        val status = body.status?.let { s -> DailyItemStatus.entries.firstOrNull { it.name == s.uppercase() } ?: throw IllegalArgumentException("Unknown status") }
        val review = body.review?.let { r -> DailyReviewStatus.entries.firstOrNull { it.name == r.uppercase() } ?: throw IllegalArgumentException("Unknown review") }
        // A rejected item is taken down at the same time.
        val effectiveStatus = if (review == DailyReviewStatus.REJECTED && status == null) DailyItemStatus.UNPUBLISHED else status
        return try {
            service.setStatus(id, effectiveStatus, review, adminName()).toAdmin()
        } catch (e: com.tamixa.application.port.DuplicateDailyItemException) {
            throw IllegalArgumentException("Another item is already published for that day and category; unpublish it first")
        }
    }

    /** Edits texts (e.g. translations). The verified kural couplet is not part of the payload and cannot be edited. */
    @PutMapping("/items/{id}/payload")
    fun payload(@PathVariable id: Long, @RequestBody body: JsonNode): AdminDailyItemResponse {
        val obj = body as? ObjectNode ?: throw IllegalArgumentException("payload must be a JSON object")
        return service.updatePayload(id, obj, adminName()).toAdmin()
    }

    /**
     * Side-by-side model evaluation (nothing is published): e.g. {"models": ["openai:gpt-4o", "gemini:gemini-2.5-flash"]}.
     * Costs one generation per model and category.
     */
    @PostMapping("/compare-models")
    fun compareModels(@RequestBody body: AdminCompareModelsRequest): List<Map<String, Any?>> {
        require(body.models.size in 1..4) { "Compare one to four models" }
        val categories = body.categories?.map { DailyCategory.fromCode(it) ?: throw IllegalArgumentException("Unknown category $it") }
            ?: DailyCategory.entries
        log.info("Admin daily content model comparison models={} categories={}", body.models, categories.size)
        return service.compareModels(body.models, categories).map {
            mapOf(
                "model" to it.model, "category" to it.category.code, "accepted" to it.accepted, "reason" to it.reason,
                "payload" to it.payload, "kuralNumber" to it.kuralNumber, "millis" to it.millis,
            )
        }
    }

    /** Proverb list by status (CANDIDATE | APPROVED | EXCLUDED) with counts. */
    @GetMapping("/proverbs")
    fun proverbList(
        @RequestParam(defaultValue = "APPROVED") status: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "50") size: Int,
    ): Map<String, Any> {
        val s = com.tamixa.domain.daily.ProverbStatus.entries.firstOrNull { it.name == status.uppercase() } ?: throw IllegalArgumentException("Unknown status")
        return mapOf(
            "counts" to proverbs.counts().mapKeys { it.key.name },
            "unusedApproved" to proverbs.unusedApproved(),
            "items" to proverbs.list(s, page.coerceAtLeast(0), size.coerceIn(1, 100)).map {
                mapOf("id" to it.id, "text" to it.text, "note" to it.note, "status" to it.status.name, "reason" to it.statusReason, "screenedAt" to it.screenedAt)
            },
        )
    }

    /** Admin approves or excludes a proverb (the text itself cannot be changed). */
    @PostMapping("/proverbs/{id}/status")
    fun proverbStatus(@PathVariable id: Long, @RequestBody body: AdminProverbStatusRequest): Map<String, Any?> {
        val s = com.tamixa.domain.daily.ProverbStatus.entries.firstOrNull { it.name == body.status.uppercase() } ?: throw IllegalArgumentException("Unknown status")
        val p = proverbs.setStatus(id, s, body.reason, adminName())
        return mapOf("id" to p.id, "text" to p.text, "status" to p.status.name, "reason" to p.statusReason)
    }

    /** Screens more candidate proverbs now (normally done automatically when the approved pool runs low). */
    @PostMapping("/proverbs/screen")
    fun proverbScreen(): Map<String, Any> {
        val r = proverbs.topUp()
        return mapOf("screened" to r.screened, "approved" to r.approved, "excluded" to r.excluded, "unusedApproved" to proverbs.unusedApproved())
    }

    @GetMapping("/thirukkural")
    fun kuralReview(@RequestParam(defaultValue = "0") page: Int, @RequestParam(defaultValue = "50") size: Int): Map<String, Any> = mapOf(
        "counts" to kurals.counts().mapKeys { it.key.name },
        "items" to kurals.needingReview(page.coerceAtLeast(0), size.coerceIn(1, 100)).map { it.toAdmin() },
    )

    @GetMapping("/thirukkural/{number}")
    fun kural(@PathVariable number: Int): AdminKuralResponse =
        kurals.find(number)?.toAdmin() ?: throw DailyItemNotFoundException("Kural not found")

    /** Resolve a source disagreement by choosing version A or B (the text is copied, never typed). */
    @PostMapping("/thirukkural/{number}/verify")
    fun verify(@PathVariable number: Int, @RequestBody body: AdminKuralVerifyRequest): AdminKuralResponse =
        kurals.verify(number, body.source, adminName()).toAdmin()

    @ExceptionHandler(DailyItemNotFoundException::class)
    fun notFound(e: DailyItemNotFoundException) =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(mapOf("message" to (e.message ?: "Not found"), "status" to 404))

    @ExceptionHandler(com.tamixa.application.daily.ProverbNotAvailableException::class)
    fun proverbUnavailable(e: com.tamixa.application.daily.ProverbNotAvailableException) =
        ResponseEntity.status(HttpStatus.CONFLICT).body(mapOf("message" to (e.message ?: "Proverb not available"), "status" to 409))

    @ExceptionHandler(KuralNotAvailableException::class)
    fun kuralUnavailable(e: KuralNotAvailableException) =
        ResponseEntity.status(HttpStatus.CONFLICT).body(mapOf("message" to (e.message ?: "Kural not available"), "status" to 409))

    private fun adminName(): String = SecurityContextHolder.getContext().authentication?.name?.take(200) ?: "admin"

    private fun Thirukkural.toAdmin() = AdminKuralResponse(
        number, chapterNumber, chapterNameTa, chapterNameEn, line1, line2,
        listOf(sourceALine1, sourceALine2), listOf(sourceBLine1, sourceBLine2),
        verificationStatus.name, verificationNote, verifiedAt,
    )

    private fun DailyContentItem.toAdmin(): AdminDailyItemResponse {
        val k = thirukkuralNumber?.let { kurals.find(it) }
        return AdminDailyItemResponse(
            id, contentDate, category.code, status.name, payload, topic, difficulty, ageMin, ageMax, thirukkuralNumber,
            k?.let { with(DailyContentController) { it.toResponse() } }, proverbId, proverbId?.let { proverbs.find(it)?.text }, sourceName, sourceUrl, verificationStatus, reviewStatus.name,
            reviewedAt, generatedBy, generationAttempts, validationNotes, createdAt, publishedAt,
        )
    }
}
