package com.tamixa.api.admin

import com.tamixa.api.ApiVersion
import com.tamixa.application.library.PlayTheStoryDraftService
import com.tamixa.application.story.ContentModerationException
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * "Play the story" authoring: an AI draft of the whole story from a short idea, returned for the editor to review
 * (not saved). Pictures and narration audio use the existing interactive-segments endpoints.
 */
@RestController
@RequestMapping("${ApiVersion.V1}/admin/stories/{id}/play-the-story")
@PreAuthorize("@adminAuth.hasPermission('MANAGE_STORIES')")
class PlayTheStoryAdminController(private val draftService: PlayTheStoryDraftService) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class DraftRequest(
        @field:NotBlank @field:Size(max = 1000) val idea: String,
        @field:Min(2) @field:Max(3) val characterCount: Int = 2,
        @field:Min(1) @field:Max(3) val decisionsPerCharacter: Int = 2,
        @field:Min(3) @field:Max(12) val age: Int? = null,
        @field:Size(max = 8) val language: String? = null,
    )

    /** 200 `{ interactiveGraph }`; 400 bad idea / incomplete draft; 422 failed the child-safety check. */
    @PostMapping("/draft")
    fun draft(@PathVariable id: Long, @Valid @RequestBody request: DraftRequest): ResponseEntity<Any> =
        try {
            val graph = draftService.draft(
                id,
                PlayTheStoryDraftService.DraftRequest(
                    idea = request.idea,
                    characterCount = request.characterCount,
                    decisionsPerCharacter = request.decisionsPerCharacter,
                    age = request.age,
                    language = request.language,
                ),
            )
            ResponseEntity.ok(mapOf("interactiveGraph" to graph))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(mapOf("message" to (e.message ?: "Invalid request")))
        } catch (e: ContentModerationException) {
            ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(mapOf("message" to "The draft didn't pass the child-safety check. Please try again or change the idea."))
        } catch (e: Exception) {
            log.error("Play-the-story draft failed storyId={}: {}", id, e.message, e)
            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(mapOf("message" to "The draft could not be made. Please try again."))
        }
}
