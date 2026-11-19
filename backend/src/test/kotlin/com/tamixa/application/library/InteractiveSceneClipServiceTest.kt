package com.tamixa.application.library

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.CoverVideoStoragePort
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.SceneClipGenerationPort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
import com.tamixa.infrastructure.config.AppProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

class InteractiveSceneClipServiceTest {

    private val mapper = ObjectMapper()
    private val repository: StoryLibraryRepositoryPort = mock()
    private val generator: SceneClipGenerationPort = mock()
    private val storage: CoverVideoStoragePort = mock()
    private val proxy: ProxyStoragePort = mock()
    private val props = AppProperties(sceneClips = AppProperties.SceneClipProperties(enabled = true, maxClipsPerRequest = 8))
    private val service = InteractiveSceneClipService(repository, mapper, props, generator, storage, proxy)

    private val graph = """
        {"pictureStyle":"soft watercolour","segments":{
          "s1":{"text":"Keechu flies.","pictureShots":[{"at":0.0,"prompt":"Keechu takes off"},{"at":0.5,"prompt":"Keechu over the hills"}],
                "pictures":[{"imageUrl":"/api/v1/covers/interactive_images/7/s1__pic_1.jpg?v=1","at":0.0},
                            {"imageUrl":"/api/v1/covers/interactive_images/7/s1__pic_2.jpg?v=1","at":0.5,
                             "videoUrl":"/api/v1/covers/interactive_images/7/old_clip.mp4"}]},
          "s2":{"text":"No pictures here."}}}
    """.trimIndent()

    private fun story(graphJson: String = graph) = LibraryStory(
        id = 7, title = "Keechu", content = "Story", theme = "adventure", category = "adventure", language = "ta", age = 8,
        childName = "Child", wordCount = 100, readingTimeMinutes = 5.0, moral = null, audioFileUrl = null,
        status = LibraryStoryStatus.PUBLISHED, coverImageUrl = null, createdAt = Instant.now(), updatedAt = Instant.now(),
        interactiveGraphJson = graphJson,
    )

    private fun stubHappyPath() {
        whenever(repository.findById(7)).thenReturn(story())
        whenever(proxy.getObject(any())).thenReturn(byteArrayOf(9))
        whenever(generator.generateSceneClip(any(), any())).thenReturn(byteArrayOf(1, 2))
        whenever(storage.storeSceneClip(eq(7L), any(), any())).thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}_clip_x.mp4" }
    }

    @Test
    fun makesClipsOnlyForPicturesWithoutOne_andSavesVideoUrl() {
        stubHappyPath()

        val result = service.generateSceneClips(7, listOf("s1"), null, overwrite = false, motionNote = null)

        assertEquals(listOf("s1#pic_1"), result.generated.map { it.picture })
        assertEquals(listOf("s1#pic_2"), result.skipped.map { it.picture })
        verify(proxy).getObject("interactive_images/7/s1__pic_1.jpg")
        val saved = argumentCaptor<LibraryStory>()
        verify(repository).update(saved.capture())
        val pictures = mapper.readTree(saved.firstValue.interactiveGraphJson).path("segments").path("s1").path("pictures")
        assertEquals("/api/v1/covers/interactive_images/7/s1__pic_1_clip_x.mp4", pictures[0].path("videoUrl").asText())
        assertEquals("/api/v1/covers/interactive_images/7/old_clip.mp4", pictures[1].path("videoUrl").asText())
    }

    @Test
    fun overwriteRemakesExistingClips_withinTheRequestLimit() {
        stubHappyPath()

        val result = service.generateSceneClips(7, listOf("s1"), maxClips = 1, overwrite = true, motionNote = null)

        assertEquals(listOf("s1#pic_1"), result.generated.map { it.picture })
        assertTrue(result.skipped.any { it.picture == "s1#pic_2" && it.message!!.contains("limit") })
        verify(generator, times(1)).generateSceneClip(any(), any())
    }

    @Test
    fun failedGenerationIsReported_andGraphIsNotSaved() {
        stubHappyPath()
        whenever(generator.generateSceneClip(any(), any())).thenReturn(null)

        val result = service.generateSceneClips(7, listOf("s1"), null, overwrite = false, motionNote = null)

        assertEquals(listOf("s1#pic_1"), result.failed.map { it.picture })
        verify(repository, never()).update(any())
    }

    @Test
    fun clipIsDroppedWhenItsPictureWasReplacedMeanwhile() {
        stubHappyPath()
        val redrawn = graph.replace("s1__pic_1.jpg?v=1", "s1__pic_1.jpg?v=2")
        whenever(repository.findById(7)).thenReturn(story(), story(redrawn))

        val result = service.generateSceneClips(7, listOf("s1"), null, overwrite = false, motionNote = null)

        assertEquals(1, result.generated.size)
        verify(repository, never()).update(any())
    }

    @Test
    fun rejectsMissingSegmentsAndDisabledGenerator() {
        whenever(repository.findById(7)).thenReturn(story())
        assertThrows<IllegalArgumentException> { service.generateSceneClips(7, emptyList(), null, false, null) }
        assertThrows<IllegalArgumentException> { service.generateSceneClips(7, listOf("nope"), null, false, null) }
        val off = InteractiveSceneClipService(repository, mapper, props, null, storage, proxy)
        assertThrows<IllegalArgumentException> { off.generateSceneClips(7, listOf("s1"), null, false, null) }
    }

    @Test
    fun motionPromptUsesShotStyleAndNote_andKeepsThePictureAsIs() {
        val prompt = service.motionPrompt("Keechu takes off", "soft watercolour", "slow and dreamy")
        assertTrue(prompt.contains("Keechu takes off"))
        assertTrue(prompt.contains("soft watercolour"))
        assertTrue(prompt.contains("slow and dreamy"))
        assertTrue(prompt.contains("no new characters"))
        assertFalse(service.motionPrompt(null, null, null).contains("The moment:"))
    }

    private fun coverStory(cover: String? = "interactive_images/7/s1__pic_1.jpg", clip: String? = null) =
        story().copy(coverImageUrl = cover, coverVideoUrl = clip)

    @Test
    fun coverClipIsMadeFromTheCoverPicture_andSavedAsCoverVideo() {
        whenever(repository.findById(7)).thenReturn(coverStory())
        whenever(proxy.getObject("interactive_images/7/s1__pic_1.jpg")).thenReturn(byteArrayOf(9))
        whenever(generator.generateSceneClip(any(), any())).thenReturn(byteArrayOf(1, 2))
        whenever(storage.storeUploadedCoverClip(7L, byteArrayOf(1, 2), "mp4")).thenReturn("curated_cover_videos/7_ab.mp4")

        val result = service.generateCoverClip(7, overwrite = false, motionNote = null)

        assertEquals("GENERATED", result.status)
        val saved = argumentCaptor<LibraryStory>()
        verify(repository).update(saved.capture())
        assertEquals("curated_cover_videos/7_ab.mp4", saved.firstValue.coverVideoUrl)
    }

    @Test
    fun coverClipSkipsStoriesThatHaveOne_unlessOverwrite() {
        whenever(repository.findById(7)).thenReturn(coverStory(clip = "curated_cover_videos/7_old.mp4"))

        assertEquals("SKIPPED", service.generateCoverClip(7, overwrite = false, motionNote = null).status)
        verify(generator, never()).generateSceneClip(any(), any())
    }

    @Test
    fun coverClipReadsCoversPathKeys_andReportsFailures() {
        whenever(repository.findById(7)).thenReturn(coverStory(cover = "/api/v1/covers/curated_covers/c.jpg?v=3"))
        whenever(proxy.getObject("curated_covers/c.jpg")).thenReturn(byteArrayOf(9))
        whenever(generator.generateSceneClip(any(), any())).thenReturn(null)

        assertEquals("FAILED", service.generateCoverClip(7, overwrite = true, motionNote = null).status)
        verify(repository, never()).update(any())
        whenever(repository.findById(7)).thenReturn(coverStory(cover = null))
        assertThrows<IllegalArgumentException> { service.generateCoverClip(7, overwrite = true, motionNote = null) }
    }

    @Test
    fun coverMotionPromptAsksFor3dDepthAndALoop_withoutText() {
        val prompt = service.coverMotionPrompt("extra sparkles")
        assertTrue(prompt.contains("3D"))
        assertTrue(prompt.contains("no text"))
        assertTrue(prompt.contains("loops"))
        assertTrue(prompt.contains("extra sparkles"))
    }
}
