package com.tamixa.api.analytics

import com.tamixa.api.ApiVersion
import com.tamixa.api.analytics.dto.TrackAppEventRequest
import com.tamixa.api.analytics.dto.TrackStoryEventRequest
import com.tamixa.application.analytics.StoryAnalyticsService
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("${ApiVersion.V1}/analytics")
@PreAuthorize("hasRole('PARENT')")
class StoryAnalyticsController(
    private val storyAnalyticsService: StoryAnalyticsService,
    private val parentJpaRepository: ParentJpaRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping("/app-events")
    fun trackAppEvent(@Valid @RequestBody request: TrackAppEventRequest): ResponseEntity<Unit> {
        val parentId = currentParentId()
        if (parentId == null) return ResponseEntity.status(401).build()
        if (request.eventType == "library_hub") {
            if (request.hubKey.isNullOrBlank()) return ResponseEntity.badRequest().build()
        } else if (request.hubKey != null) {
            return ResponseEntity.badRequest().build()
        }
        if (request.eventType == "daily_content" && !DAILY_EVENT.matches(request.screenName.orEmpty())) {
            return ResponseEntity.badRequest().build()
        }
        if (request.eventType == "crisis_help_open") {
            val allowed = setOf("lib_sim", "settings", "player", "unknown")
            val entry = request.screenName?.trim().orEmpty()
            if (entry.isBlank() || entry !in allowed) return ResponseEntity.badRequest().build()
        }
        log.debug(
            "App event parentId={} type={} screen={} hubKey={} searchLen={} storyId={}",
            parentId,
            request.eventType,
            request.screenName,
            request.hubKey,
            request.searchQueryLength,
            request.storyId
        )
        return ResponseEntity.ok().build()
    }

    @PostMapping("/story-events")
    fun trackStoryEvent(@Valid @RequestBody request: TrackStoryEventRequest): ResponseEntity<Unit> {
        val parentId = currentParentId() ?: return ResponseEntity.status(401).build()
        storyAnalyticsService.trackEvent(
            parentId = parentId,
            storyId = request.storyId,
            storySource = request.storySource,
            language = request.language,
            eventType = request.eventType,
            playbackPositionSeconds = request.playbackPositionSeconds,
            childId = request.childId
        )
        return ResponseEntity.ok().build()
    }

    private fun currentParentId(): Long? {
        val email = SecurityContextHolder.getContext().authentication?.name ?: return null
        return parentJpaRepository.findByEmail(email)?.id
    }
}

/** Daily Discovery engagement event: action, category and optional language only (no free text, no PII). */
private val DAILY_EVENT = Regex("(opened|hint|answer_correct|answer_wrong|revealed|completed|audio|favorite|unfavorite|language|age_band):[A-Z_]{4,20}(:[a-z0-9-]{2,5})?")
