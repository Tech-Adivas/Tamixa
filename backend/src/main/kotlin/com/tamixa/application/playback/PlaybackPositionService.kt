package com.tamixa.application.playback

import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.StoryRepositoryPort
import com.tamixa.application.stream.CoverImageUrlResolver
import com.tamixa.infrastructure.config.AppProperties
import com.tamixa.infrastructure.persistence.ChildJpaRepository
import com.tamixa.infrastructure.persistence.ParentJpaRepository
import com.tamixa.infrastructure.persistence.StoryPlaybackPositionEntity
import com.tamixa.infrastructure.persistence.StoryPlaybackPositionJpaRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Resume playback: save and retrieve last position per story.
 */
@Service
class PlaybackPositionService(
    private val positionJpaRepository: StoryPlaybackPositionJpaRepository,
    private val parentJpaRepository: ParentJpaRepository,
    private val childJpaRepository: ChildJpaRepository,
    private val storyLibraryRepository: StoryLibraryRepositoryPort,
    private val storyRepository: StoryRepositoryPort,
    private val coverImageUrlResolver: CoverImageUrlResolver,
    private val appProperties: AppProperties
) {
    private val log = org.slf4j.LoggerFactory.getLogger(javaClass)

    /**
     * Saves where the child is in a story. For interactive stories, [currentSegmentId] / [completedActivities] /
     * [completed] record the scene to resume at and the finished activities; null leaves each unchanged (older apps).
     */
    @Transactional
    fun savePosition(
        parentId: Long,
        storyId: Long,
        storySource: String,
        positionSeconds: Int,
        childId: Long? = null,
        currentSegmentId: String? = null,
        completedActivities: List<String>? = null,
        completed: Boolean? = null,
    ) {
        val parent = parentJpaRepository.findById(parentId).orElse(null) ?: return
        val child = childId?.let { childJpaRepository.findById(it).orElse(null) }?.takeIf { it.parent.id == parentId }
        val source = if (storySource.lowercase() == "library") "library" else "generated"
        val activities = completedActivities?.let(::cleanSegmentIds)
        val entity = positionJpaRepository.findByParent_IdAndStoryIdAndStorySource(parentId, storyId, source)
            ?: StoryPlaybackPositionEntity(parent = parent, storyId = storyId, storySource = source, child = child)
        entity.positionSeconds = positionSeconds.coerceAtLeast(0)
        entity.updatedAt = java.time.Instant.now()
        currentSegmentId?.trim()?.takeIf { SEGMENT_ID.matches(it) }?.let { entity.currentSegmentId = it }
        activities?.let { entity.completedActivities = it }
        when (completed) {
            true -> if (entity.completedAt == null) entity.completedAt = java.time.Instant.now()
            // Playing a finished story again starts a new run.
            false -> entity.completedAt = null
            null -> {}
        }
        positionJpaRepository.save(entity)
        if (currentSegmentId != null || activities != null || completed != null) {
            log.debug(
                "Interactive progress saved parentId={} storyId={} segment={} activities={} completed={}",
                parentId, storyId, entity.currentSegmentId, entity.completedActivities.size, entity.completedAt != null,
            )
        }
    }

    @Transactional(readOnly = true)
    fun getPosition(parentId: Long, storyId: Long, storySource: String): Int? =
        getProgress(parentId, storyId, storySource)?.positionSeconds

    /** Saved position plus, for interactive stories, the scene to resume at and the finished activities. */
    @Transactional(readOnly = true)
    fun getProgress(parentId: Long, storyId: Long, storySource: String): StoryProgress? {
        val source = if (storySource.lowercase() == "library") "library" else "generated"
        return positionJpaRepository.findByParent_IdAndStoryIdAndStorySource(parentId, storyId, source)?.let {
            StoryProgress(
                positionSeconds = it.positionSeconds,
                currentSegmentId = it.currentSegmentId,
                completedActivities = it.completedActivities,
                completed = it.completedAt != null,
            )
        }
    }

    private fun cleanSegmentIds(ids: List<String>): List<String> =
        ids.map { it.trim() }.filter { it.length <= 120 && SEGMENT_ID.matches(it) }.distinct().take(100)

    @Transactional(readOnly = true)
    fun getRecentWithPositions(parentId: Long, limit: Int = 10): List<PlaybackPositionDto> {
        val page = positionJpaRepository.findByParent_IdOrderByUpdatedAtDesc(
            parentId,
            PageRequest.of(0, limit.coerceIn(1, 50))
        )
        return page.map {
            PlaybackPositionDto(
                storyId = it.storyId,
                storySource = it.storySource,
                positionSeconds = it.positionSeconds,
                updatedAt = it.updatedAt
            )
        }
    }

    /**
     * Returns recent playback positions enriched with story title, cover, and progress.
     * Used for "Continue Adventure" home section.
     */
    @Transactional(readOnly = true)
    fun getRecentEnriched(parentId: Long, limit: Int = 10): List<PlaybackPositionEnrichedDto> {
        val positions = getRecentWithPositions(parentId, limit)
        return positions.map { pos ->
            val (title, coverPath, durationSeconds) = when (pos.storySource) {
                "library" -> {
                    val story = storyLibraryRepository.findById(pos.storyId)
                    Triple(
                        story?.title ?: story?.theme ?: "Story",
                        story?.coverImageUrl,
                        (story?.readingTimeMinutes ?: 0.0).toInt() * 60
                    )
                }
                else -> {
                    val story = storyRepository.findById(pos.storyId)
                    Triple(
                        story?.title ?: story?.theme ?: "Story",
                        story?.coverImageUrl,
                        (story?.readingTimeMinutes ?: 0.0).toInt() * 60
                    )
                }
            }
            val progress = if (durationSeconds > 0) (pos.positionSeconds.toDouble() / durationSeconds).coerceIn(0.0, 1.0) else null
            
            // Use CoverImageUrlResolver for consistent URL resolution (proxy URLs)
            val coverImageUrl = coverImageUrlResolver.resolveCoverPath(coverPath)
            
            PlaybackPositionEnrichedDto(
                storyId = pos.storyId,
                storySource = pos.storySource,
                positionSeconds = pos.positionSeconds,
                updatedAt = pos.updatedAt,
                title = title,
                coverImageUrl = coverImageUrl,
                progress = progress
            )
        }
    }
}

/** Graph segment ids as written by Admin: letters, digits, underscore and dash. */
private val SEGMENT_ID = Regex("^[A-Za-z0-9_\\-]+$")

/** Where the child is in one story (interactive stories also: scene to resume at, finished activities). */
data class StoryProgress(
    val positionSeconds: Int,
    val currentSegmentId: String?,
    val completedActivities: List<String>,
    val completed: Boolean,
)

data class PlaybackPositionDto(
    val storyId: Long,
    val storySource: String,
    val positionSeconds: Int,
    val updatedAt: java.time.Instant
)

data class PlaybackPositionEnrichedDto(
    val storyId: Long,
    val storySource: String,
    val positionSeconds: Int,
    val updatedAt: java.time.Instant,
    val title: String,
    val coverImageUrl: String?,
    val progress: Double?
)
