package com.tamixa.api.admin

import com.tamixa.api.ApiVersion
import com.tamixa.application.admin.AdminService
import com.tamixa.application.storylibrary.NarratedStoryPublishService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Publish a story whose scenes already have narration (admin "Add a story" page). No pipeline runs; see
 * [NarratedStoryPublishService].
 */
@RestController
@RequestMapping("${ApiVersion.V1}/admin/stories/{id}/publish-narrated")
@PreAuthorize("@adminAuth.hasPermission('MANAGE_STORIES')")
class NarratedStoryPublishAdminController(
    private val publishService: NarratedStoryPublishService,
    private val adminService: AdminService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** 200 `{ message, audioFileUrl, scenes }`; 404 unknown story; 400 `{ message }` when scenes lack audio. */
    @PostMapping
    fun publish(@PathVariable id: Long): ResponseEntity<Map<String, Any>> =
        when (val r = publishService.publish(id)) {
            is NarratedStoryPublishService.Result.Published -> {
                val adminEmail = SecurityContextHolder.getContext().authentication?.name ?: "unknown"
                adminService.recordAdminAuditAction(adminEmail, "library_publish_narrated", "story", id.toString(), "Published narrated story (${r.scenes} scenes)")
                ResponseEntity.ok(mapOf("message" to "Published. The story is now live in the app.", "audioFileUrl" to r.audioFileUrl, "scenes" to r.scenes))
            }
            NarratedStoryPublishService.Result.NotFound -> ResponseEntity.notFound().build()
            is NarratedStoryPublishService.Result.Problem -> {
                log.info("Publish refused for story id={}: {}", id, r.message)
                ResponseEntity.badRequest().body(mapOf("message" to r.message))
            }
        }
}
