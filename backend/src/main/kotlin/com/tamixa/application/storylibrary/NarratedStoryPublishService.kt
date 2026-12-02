package com.tamixa.application.storylibrary

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.StoryTranslationRepositoryPort
import com.tamixa.domain.LibraryStoryStatus
import com.tamixa.domain.StoryTranslation
import com.tamixa.domain.TranslationPipelineStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * One-click publish for a story whose scenes are already narrated (the admin "Add a story" page, 2026-12-01).
 *
 * These stories carry their audio per scene in the interactive graph, so they must not go through the text
 * pipeline (translate → rewrite → TTS), which would rewrite or re-narrate them. Publishing only:
 * - checks that every scene has audio,
 * - sets `audio_file_url` to the first scene's audio key (library lists need a non-empty value),
 * - marks the story PUBLISHED and narration approved,
 * - makes sure the story's own-language translation row exists and is COMPLETED.
 * Nothing is generated and no pipeline runs. Same result as the content team's publish.sh script.
 */
@Service
class NarratedStoryPublishService(
    private val repository: StoryLibraryRepositoryPort,
    private val translations: StoryTranslationRepositoryPort,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    sealed interface Result {
        data class Published(val audioFileUrl: String, val scenes: Int) : Result
        data object NotFound : Result
        data class Problem(val message: String) : Result
    }

    @Transactional
    fun publish(id: Long): Result {
        val story = repository.findById(id) ?: return Result.NotFound
        val graph = story.interactiveGraphJson?.takeIf { it.isNotBlank() }
            ?.let { runCatching { objectMapper.readTree(it) }.getOrNull() }
            ?: return Result.Problem("This story has no scenes.")
        val segments = graph.path("segments").takeIf { it.isObject && it.size() > 0 }
            ?: return Result.Problem("This story has no scenes.")

        val missing = segments.fieldNames().asSequence().filter { audioOf(segments.path(it)) == null }.sorted().toList()
        if (missing.isNotEmpty()) {
            return Result.Problem("Scenes without audio: ${missing.joinToString(", ")}. Record them first.")
        }
        val start = graph.path("startSegmentId").asText("").ifBlank { segments.fieldNames().asSequence().sorted().first() }
        val firstAudio = audioOf(segments.path(start))
            ?: return Result.Problem("The first scene ($start) has no audio.")
        val audioKey = storageKeyOf(firstAudio)

        val now = Instant.now()
        repository.updateAudioUrl(id, audioKey)
        repository.updateStatus(id, LibraryStoryStatus.PUBLISHED)
        if (story.narrationApprovedAt == null) repository.updateNarrationApprovedAt(id, now)

        val existing = translations.findByMasterStoryIdAndLanguage(id, story.language)
        if (existing == null) {
            translations.save(
                StoryTranslation(
                    id = 0,
                    masterStoryId = id,
                    language = story.language,
                    title = story.title,
                    content = story.content,
                    moral = story.moral,
                    wordCount = story.wordCount,
                    readingTimeMinutes = story.readingTimeMinutes,
                    createdAt = now,
                    status = TranslationPipelineStatus.COMPLETED,
                ),
            )
        } else if (existing.status != TranslationPipelineStatus.COMPLETED) {
            translations.save(existing.copy(title = story.title, content = story.content, status = TranslationPipelineStatus.COMPLETED))
        }
        log.info("Narrated story id={} published ({} scenes, audio={})", id, segments.size(), audioKey)
        return Result.Published(audioKey, segments.size())
    }

    private fun audioOf(segment: JsonNode): String? =
        segment.path("audioUrl").asText("").trim().takeIf { it.isNotEmpty() }

    companion object {
        /** "http://host/audio/stories/117/ta/x.mp3?v=1" → "stories/117/ta/x.mp3" (what library rows store). */
        fun storageKeyOf(audioUrl: String): String =
            audioUrl.trim().let { u -> if (u.contains("/audio/")) u.substringAfterLast("/audio/") else u.trimStart('/') }
                .substringBefore("?")
    }
}
