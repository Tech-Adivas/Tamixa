package com.tamixa.api.admin

import com.tamixa.api.ApiVersion
import com.tamixa.application.library.InteractiveSceneClipService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Moving clips for a story's picture-book scene pictures (see [InteractiveSceneClipService]). Synchronous: one clip
 * takes about 1–3 minutes, so keep [GenerateSceneClipsRequest.maxClips] small. Also makes a story's animated cover
 * clip from its cover picture.
 */
@RestController
@Validated
@RequestMapping("${ApiVersion.V1}/admin/stories/{id}")
class InteractiveSceneClipAdminController(
    private val sceneClips: InteractiveSceneClipService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping("/interactive-segments/generate-clips")
    @PreAuthorize("@adminAuth.hasPermission('MANAGE_STORIES')")
    fun generateClips(
        @PathVariable id: Long,
        @Valid @RequestBody request: GenerateSceneClipsRequest,
    ): ResponseEntity<Any> = try {
        val result = sceneClips.generateSceneClips(id, request.segmentIds, request.maxClips, request.overwrite, request.motionNote)
        ResponseEntity.ok(result)
    } catch (e: IllegalArgumentException) {
        ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).body(mapOf("message" to (e.message ?: "Invalid request")))
    } catch (e: Exception) {
        log.error("Scene clip generation failed storyId={}: {}", id, e.message, e)
        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("message" to "Could not generate scene clips. Check the video provider configuration and retry."))
    }

    /** Animated cover clip from the story's cover picture (about 1–3 minutes). Body is optional. */
    @PostMapping("/cover-clip/generate")
    @PreAuthorize("@adminAuth.hasPermission('MANAGE_STORIES')")
    fun generateCoverClip(
        @PathVariable id: Long,
        @Valid @RequestBody(required = false) request: GenerateCoverClipRequest?,
    ): ResponseEntity<Any> = try {
        val body = request ?: GenerateCoverClipRequest()
        val adminEmail = SecurityContextHolder.getContext().authentication?.name ?: "unknown"
        log.info("Cover clip generation requested storyId={} overwrite={} by={}", id, body.overwrite, adminEmail)
        val result = sceneClips.generateCoverClip(id, body.overwrite, body.motionNote)
        if (result.status == "FAILED") {
            ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(result)
        } else {
            ResponseEntity.ok(result)
        }
    } catch (e: IllegalArgumentException) {
        ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON).body(mapOf("message" to (e.message ?: "Invalid request")))
    } catch (e: Exception) {
        log.error("Cover clip generation failed storyId={}: {}", id, e.message, e)
        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("message" to "Could not generate the cover clip. Check the video provider configuration and retry."))
    }
}

data class GenerateCoverClipRequest(
    val overwrite: Boolean = false,
    @field:Size(max = 300)
    val motionNote: String? = null,
)

data class GenerateSceneClipsRequest(
    @field:NotEmpty
    @field:Size(max = 20)
    val segmentIds: List<@Size(max = 100) String> = emptyList(),
    @field:Min(1)
    @field:Max(8)
    val maxClips: Int? = null,
    val overwrite: Boolean = false,
    @field:Size(max = 300)
    val motionNote: String? = null,
)
