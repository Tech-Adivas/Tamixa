package com.tamixa.application.storylibrary

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.StoryTranslationRepositoryPort
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
import com.tamixa.domain.StoryTranslation
import com.tamixa.domain.TranslationPipelineStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

class NarratedStoryPublishServiceTest {
    private val repo = mock<StoryLibraryRepositoryPort>()
    private val translations = mock<StoryTranslationRepositoryPort>()
    private val service = NarratedStoryPublishService(repo, translations, ObjectMapper())

    private fun story(graph: String?, approvedAt: Instant? = null) = LibraryStory(
        id = 117, title = "கடைசி மின்மினி", content = "summary", theme = "Learn · Simulator · Play the Story",
        language = "ta", age = 8, childName = "Child", wordCount = 680, readingTimeMinutes = 6.8, moral = null,
        audioFileUrl = null, status = LibraryStoryStatus.DRAFT, coverImageUrl = null,
        createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH, narrationApprovedAt = approvedAt,
        interactiveGraphJson = graph,
    )

    private val recorded = """{"startSegmentId":"s01","segments":{
        "s01":{"text":"a","audioUrl":"http://localhost:8080/audio/stories/117/ta/interactive_s01_default_x.mp3?v=1","nextSegmentId":"s02"},
        "s02":{"text":"b","audioUrl":"stories/117/ta/interactive_s02_default_y.mp3","ending":"truth"}}}"""

    @Test
    fun `publishes a fully recorded story without running any pipeline`() {
        whenever(repo.findById(117)).thenReturn(story(recorded))
        whenever(translations.findByMasterStoryIdAndLanguage(117, "ta")).thenReturn(null)

        val r = service.publish(117)

        assertEquals(NarratedStoryPublishService.Result.Published("stories/117/ta/interactive_s01_default_x.mp3", 2), r)
        verify(repo).updateAudioUrl(117, "stories/117/ta/interactive_s01_default_x.mp3")
        verify(repo).updateStatus(117, LibraryStoryStatus.PUBLISHED)
        verify(repo).updateNarrationApprovedAt(eq(117L), any())
        val saved = argumentCaptor<StoryTranslation>()
        verify(translations).save(saved.capture())
        assertEquals(TranslationPipelineStatus.COMPLETED, saved.firstValue.status)
        assertEquals("ta", saved.firstValue.language)
    }

    @Test
    fun `refuses while any scene has no audio and changes nothing`() {
        whenever(repo.findById(117)).thenReturn(story("""{"segments":{"s01":{"audioUrl":"x.mp3"},"s02":{"text":"b"},"s03":{"audioUrl":" "}}}"""))

        val r = service.publish(117)

        assertTrue(r is NarratedStoryPublishService.Result.Problem && r.message.contains("s02, s03"))
        verify(repo, never()).updateStatus(any(), any())
        verify(translations, never()).save(any())
    }

    @Test
    fun `refuses a story without scenes and reports unknown ids`() {
        whenever(repo.findById(5)).thenReturn(story(null))
        assertTrue(service.publish(5) is NarratedStoryPublishService.Result.Problem)
        whenever(repo.findById(6)).thenReturn(null)
        assertEquals(NarratedStoryPublishService.Result.NotFound, service.publish(6))
    }

    @Test
    fun `keeps an earlier approval time and completes an existing pending translation`() {
        whenever(repo.findById(117)).thenReturn(story(recorded, approvedAt = Instant.EPOCH))
        val pending = StoryTranslation(
            id = 9, masterStoryId = 117, language = "ta", title = "old", content = "old", moral = null,
            wordCount = 1, readingTimeMinutes = 1.0, createdAt = Instant.EPOCH, status = TranslationPipelineStatus.PENDING,
        )
        whenever(translations.findByMasterStoryIdAndLanguage(117, "ta")).thenReturn(pending)

        service.publish(117)

        verify(repo, never()).updateNarrationApprovedAt(any(), any())
        val saved = argumentCaptor<StoryTranslation>()
        verify(translations).save(saved.capture())
        assertEquals(9, saved.firstValue.id)
        assertEquals(TranslationPipelineStatus.COMPLETED, saved.firstValue.status)
        assertEquals("கடைசி மின்மினி", saved.firstValue.title)
    }

    @Test
    fun `turns audio links into storage keys`() {
        assertEquals("stories/1/ta/a.mp3", NarratedStoryPublishService.storageKeyOf("https://h/api/audio/stories/1/ta/a.mp3?v=2"))
        assertEquals("stories/1/ta/a.mp3", NarratedStoryPublishService.storageKeyOf("/stories/1/ta/a.mp3"))
    }
}
