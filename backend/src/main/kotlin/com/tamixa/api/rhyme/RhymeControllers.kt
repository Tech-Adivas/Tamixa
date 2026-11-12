package com.tamixa.api.rhyme

import com.tamixa.api.ApiVersion
import com.tamixa.application.port.ParentRepositoryPort
import com.tamixa.application.rhyme.RhymeNarration
import com.tamixa.application.rhyme.RhymeNarrationService
import com.tamixa.application.rhyme.RhymeService
import com.tamixa.application.rhyme.RhymeUpsert
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import com.fasterxml.jackson.annotation.JsonProperty
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.time.Instant

// ------------------------------------------------------------------ DTOs

data class RhymeSummaryResponse(
    val id: Long,
    val title: String,
    val slug: String,
    val language: String,
    val category: String,
    val description: String?,
    val coverImageUrl: String?,
    val ageMin: Int,
    val ageMax: Int,
    val firstLine: String,
    val lineCount: Int,
    /** Narrator audio length when it has been prepared; null = not narrated yet. */
    val durationSeconds: Int? = null,
    /** Word-timing status of the narrator audio (READY = Rhymes Catcher pauses exactly at blanks); null = no audio yet. */
    val timingStatus: String? = null,
)

data class RhymeLineResponse(val text: String, /** 0-based verse number (blank lines separate verses). */ val verse: Int)

data class RhymeDetailResponse(
    val id: Long,
    val title: String,
    val slug: String,
    val language: String,
    val category: String,
    val description: String?,
    val coverImageUrl: String?,
    val ageMin: Int,
    val ageMax: Int,
    val lyrics: String,
    val lines: List<RhymeLineResponse>,
    val lyricsVersion: Int,
    val copyrightStatus: RhymeCopyrightStatus,
    val copyrightSource: String,
)

data class RhymeNarrationRequest(
    /** A saved voice from GET /api/v1/voice; null = Tamixa narrator. */
    val voiceProfileId: Long? = null,
)

data class RhymeNarrationResponse(
    val rhymeId: Long,
    val voiceKey: String,
    val audioUrl: String,
    val durationSeconds: Int,
    val cached: Boolean,
    val lyricsVersion: Int,
    /** Always "spoken": voices read the rhyme rhythmically; they do not sing it. */
    val style: String = "spoken",
    /**
     * READY: [words] are real word timings of this audio (forced alignment). PENDING: being prepared, ask again in a
     * few seconds. FAILED / UNAVAILABLE: no timings — clients must not pretend the audio is synchronised.
     */
    val timingStatus: String = "UNAVAILABLE",
    val words: List<RhymeWordTimingResponse> = emptyList(),
)

data class RhymeWordTimingResponse(val text: String, val startMs: Long, val endMs: Long)

data class RhymeUpsertRequest(
    val title: String = "",
    val lyrics: String = "",
    val language: String = "en",
    val category: String = "classic",
    val description: String? = null,
    val ageMin: Int = 2,
    val ageMax: Int = 8,
    val copyrightStatus: RhymeCopyrightStatus? = null,
    val copyrightSource: String = "",
    @get:JsonProperty("isPublished") @param:JsonProperty("isPublished") val isPublished: Boolean = false,
    val sortOrder: Int = 0,
    val coverImage: String? = null,
)

data class RhymePublishRequest(val published: Boolean = true)

data class RhymeAdminResponse(
    val id: Long,
    val title: String,
    val slug: String,
    val lyrics: String,
    val lyricsVersion: Int,
    val language: String,
    val category: String,
    val description: String?,
    val coverImage: String?,
    val coverImageUrl: String?,
    val ageMin: Int,
    val ageMax: Int,
    val copyrightStatus: RhymeCopyrightStatus,
    val copyrightSource: String,
    @get:JsonProperty("isPublished") val isPublished: Boolean,
    val sortOrder: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    /**
     * Rhymes Catcher readiness of the narrator audio: null = never narrated yet (narrate/preview it once),
     * READY = word timings stored, PENDING / FAILED / UNAVAILABLE = the game uses guided (unsynchronised) mode.
     */
    val narratorTimingStatus: String? = null,
)

private fun RhymeNarration.toResponse() = RhymeNarrationResponse(
    rhymeId, voiceKey, audioUrl, durationSeconds, cached, lyricsVersion,
    timingStatus = timingStatus.name,
    words = words.map { RhymeWordTimingResponse(it.text, (it.startSec * 1000).toLong(), (it.endSec * 1000).toLong()) },
)

private fun versesOf(lyrics: String): List<RhymeLineResponse> =
    RhymeService.normalizeLyrics(lyrics).split(Regex("\n\\s*\n")).flatMapIndexed { verse, block ->
        block.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { RhymeLineResponse(it, verse) }
    }

// ------------------------------------------------------------------ child app

/** Child-facing rhyme library: published rhymes only, narration with the narrator or the parent's saved voice. */
@RestController
@RequestMapping("${ApiVersion.V1}/rhymes")
class RhymeController(
    private val rhymeService: RhymeService,
    private val narrationService: RhymeNarrationService,
    private val parentRepository: ParentRepositoryPort,
) {
    @GetMapping
    fun list(
        @RequestParam(required = false) language: String?,
        @RequestParam(required = false) category: String?,
        @RequestParam(required = false, name = "q") query: String?,
    ): List<RhymeSummaryResponse> = rhymeService.listPublished(language, category, query?.take(100)).map { it.toSummary() }

    @GetMapping("/categories")
    fun categories(@RequestParam(required = false) language: String?): List<String> = rhymeService.publishedCategories(language)

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): RhymeDetailResponse = rhymeService.getPublished(id).toDetail()

    /** Returns cached narration or generates it once (can take a few seconds the first time). */
    @PostMapping("/{id}/narration")
    fun narration(@PathVariable id: Long, @RequestBody(required = false) body: RhymeNarrationRequest?): RhymeNarrationResponse =
        narrationService.narrate(id, currentParentId(), body?.voiceProfileId).toResponse()

    private fun currentParentId(): Long? =
        SecurityContextHolder.getContext().authentication?.name?.let { parentRepository.findByEmail(it)?.id }

    private fun Rhyme.toSummary() = RhymeSummaryResponse(
        id, title, slug, language, category, description, rhymeService.coverUrl(this), ageMin, ageMax,
        lines.firstOrNull().orEmpty(), lines.size,
        durationSeconds = narrationService.narratorDurationSeconds(this),
        timingStatus = narrationService.narratorTimingStatus(this)?.name,
    )

    private fun Rhyme.toDetail() = RhymeDetailResponse(
        id, title, slug, language, category, description, rhymeService.coverUrl(this), ageMin, ageMax,
        lyrics, versesOf(lyrics), lyricsVersion, copyrightStatus, copyrightSource,
    )
}

// ------------------------------------------------------------------ admin

/** Admin panel rhyme management. Same roles as library story content management. */
@RestController
@RequestMapping("${ApiVersion.V1}/admin/rhymes")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN','CONTENT_MANAGER')")
class RhymeAdminController(
    private val rhymeService: RhymeService,
    private val narrationService: RhymeNarrationService,
) {
    @GetMapping
    fun list(): List<RhymeAdminResponse> = rhymeService.adminList().map { it.toAdmin() }

    @GetMapping("/{id}")
    fun get(@PathVariable id: Long): RhymeAdminResponse = rhymeService.adminGet(id).toAdmin()

    @PostMapping
    fun create(@RequestBody body: RhymeUpsertRequest): ResponseEntity<RhymeAdminResponse> =
        ResponseEntity.status(HttpStatus.CREATED).body(rhymeService.create(body.toUpsert()).toAdmin())

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @RequestBody body: RhymeUpsertRequest): RhymeAdminResponse =
        rhymeService.update(id, body.toUpsert()).toAdmin()

    @PostMapping("/{id}/publish")
    fun publish(@PathVariable id: Long, @RequestBody(required = false) body: RhymePublishRequest?): RhymeAdminResponse =
        rhymeService.setPublished(id, body?.published ?: true).toAdmin()

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        rhymeService.delete(id)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/{id}/cover", consumes = ["multipart/form-data"])
    fun uploadCover(@PathVariable id: Long, @RequestPart("file") file: MultipartFile): RhymeAdminResponse {
        require(!file.isEmpty) { "Choose an image to upload" }
        require(file.size <= RhymeService.MAX_COVER_BYTES) { "Cover image must be 3 MB or smaller" }
        return rhymeService.uploadCover(id, file.bytes, file.contentType).toAdmin()
    }

    /** Narrates with the Tamixa narrator (parents' private voices are never available to admins); works for drafts. */
    @PostMapping("/{id}/preview-narration")
    fun previewNarration(@PathVariable id: Long): RhymeNarrationResponse =
        narrationService.narrate(id, parentId = null, voiceProfileId = null, requirePublished = false).toResponse()

    private fun RhymeUpsertRequest.toUpsert() = RhymeUpsert(
        title = title,
        lyrics = lyrics,
        language = language,
        category = category,
        description = description,
        ageMin = ageMin,
        ageMax = ageMax,
        copyrightStatus = copyrightStatus ?: throw IllegalArgumentException("Copyright status is required"),
        copyrightSource = copyrightSource,
        isPublished = isPublished,
        sortOrder = sortOrder,
        coverImage = coverImage,
    )

    private fun Rhyme.toAdmin() = RhymeAdminResponse(
        id, title, slug, lyrics, lyricsVersion, language, category, description, coverImage, rhymeService.coverUrl(this),
        ageMin, ageMax, copyrightStatus, copyrightSource, isPublished, sortOrder, createdAt, updatedAt,
        narratorTimingStatus = narrationService.narratorTimingStatus(this)?.name,
    )
}
