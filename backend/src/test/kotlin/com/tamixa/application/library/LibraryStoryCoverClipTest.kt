package com.tamixa.application.library

import com.tamixa.application.port.CoverVideoStoragePort
import com.tamixa.application.port.ImageGenerationPort
import com.tamixa.application.port.ImageStoragePort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.StoryTranslationRepositoryPort
import com.tamixa.application.stream.CoverImageUrlResolver
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

/** An admin-made cover clip (story-moments montage) is stored under its own key and set as the animated cover. */
class LibraryStoryCoverClipTest {

    private val repository: StoryLibraryRepositoryPort = mock()
    private val clipStorage: CoverVideoStoragePort = mock()
    private val service = LibraryStoryIllustrationService(
        repository, mock<StoryTranslationRepositoryPort>(), mock<CoverImageUrlResolver>(),
        mock<ImageGenerationPort>(), mock<ImageStoragePort>(), null, clipStorage, null,
    )

    private val story = LibraryStory(
        id = 78, title = "கதை", content = "உள்ளடக்கம்", theme = "Learn · Simulator · Life Skills", language = "ta",
        age = 5, childName = "Child", wordCount = 1, readingTimeMinutes = 1.0, moral = null, audioFileUrl = null,
        status = LibraryStoryStatus.PUBLISHED, coverImageUrl = "curated_covers/78.png",
        createdAt = Instant.parse("2026-11-01T00:00:00Z"), updatedAt = Instant.parse("2026-11-05T00:00:00Z"),
    )

    private val mp4 = byteArrayOf(0, 0, 0, 0x20) + "ftypisom".toByteArray() + ByteArray(32)
    private val gif = "GIF89a".toByteArray() + ByteArray(32)

    @Test
    fun `file type comes from the header bytes`() {
        assertEquals("mp4", service.coverClipExtension(mp4))
        assertEquals("gif", service.coverClipExtension(gif))
        assertNull(service.coverClipExtension("\u0089PNG\r\n\u001a\n".toByteArray() + ByteArray(8)))
        assertNull(service.coverClipExtension(ByteArray(3)))
    }

    @Test
    fun `mp4 clip is stored and set as the story's animated cover`() {
        whenever(repository.findById(78)).thenReturn(story)
        whenever(clipStorage.storeUploadedCoverClip(eq(78), any(), eq("mp4"))).thenReturn("curated_cover_videos/78_abc.mp4")

        service.uploadCoverClip(78, mp4)

        verify(repository).update(argThat { coverVideoUrl == "curated_cover_videos/78_abc.mp4" && coverImageUrl == "curated_covers/78.png" })
    }

    @Test
    fun `a file that is not mp4 or gif is rejected before anything is stored`() {
        whenever(repository.findById(78)).thenReturn(story)

        assertThrows<IllegalArgumentException> { service.uploadCoverClip(78, "not a video".toByteArray()) }
        verify(clipStorage, never()).storeUploadedCoverClip(any(), any(), any())
        verify(repository, never()).update(any())
    }

    @Test
    fun `unknown story returns null`() {
        assertNull(service.uploadCoverClip(999, mp4))
    }
}
