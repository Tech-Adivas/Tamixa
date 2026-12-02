package com.tamixa.api.admin

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.api.ApiVersion
import com.tamixa.application.library.StoryActivitySuggestService
import com.tamixa.application.story.ContentModerationException
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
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
 * AI suggestions for simple activities in a story (admin "🎮 Activities"). Returns suggestions to review; nothing is
 * saved here. The editor saves them into the story's graph with the normal story update.
 */
@RestController
@RequestMapping("${ApiVersion.V1}/admin/stories/{id}/activities")
@PreAuthorize("@adminAuth.hasPermission('MANAGE_STORIES')")
class StoryActivitySuggestAdminController(
    private val suggestService: StoryActivitySuggestService,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class SuggestRequest(
        @field:Size(max = 500) val instruction: String? = null,
        @field:Min(1) @field:Max(5) val count: Int = 3,
        @field:Min(3) @field:Max(12) val age: Int? = null,
        /** Make one activity for this scene (the "+ Add activity" prompt box). */
        @field:Size(max = 100) val sceneId: String? = null,
    )

    /** 200 `{ activities: [...] }`; 400 no scenes / unusable instruction / incomplete AI answer; 422 safety check. */
    @PostMapping("/suggest")
    fun suggest(@PathVariable id: Long, @Valid @RequestBody request: SuggestRequest): ResponseEntity<Any> =
        try {
            val json = suggestService.suggest(id, StoryActivitySuggestService.Request(request.instruction, request.count, request.age, request.sceneId))
            ResponseEntity.ok(objectMapper.readTree(json))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(mapOf("message" to (e.message ?: "Invalid request")))
        } catch (e: ContentModerationException) {
            ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(mapOf("message" to "The suggestions didn't pass the child-safety check. Please try again."))
        } catch (e: Exception) {
            log.error("Activity suggestions failed storyId={}: {}", id, e.message, e)
            ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(mapOf("message" to "The suggestions could not be made. Please try again."))
        }
}
