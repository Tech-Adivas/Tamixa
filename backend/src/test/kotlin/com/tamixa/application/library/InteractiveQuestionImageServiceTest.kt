package com.tamixa.application.library

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.ImageGenerationPort
import com.tamixa.application.port.ImageStoragePort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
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

class InteractiveQuestionImageServiceTest {

    private val mapper = ObjectMapper()
    private val repository: StoryLibraryRepositoryPort = mock()
    private val imageGeneration: ImageGenerationPort = mock()
    private val imageStorage: ImageStoragePort = mock()
    private val service = InteractiveQuestionImageService(repository, imageGeneration, imageStorage, mapper)

    private val graph = """
        {"startSegmentId":"hook","segments":{
          "hook":{"text":"Meena looks at the sky. இப்போது அவள் என்ன செய்ய வேண்டும்?","audioUrl":"a",
                  "choices":[{"id":"c1","label":"Fly","nextSegmentId":"mid"},{"id":"c2","label":"Wait","nextSegmentId":"end"}]},
          "mid":{"text":"She flies. Left or right?","audioUrl":"b",
                 "choices":[{"id":"c3","label":"Left","nextSegmentId":"end"}]},
          "end":{"text":"The end.","audioUrl":"c","choices":[]}}}
    """.trimIndent()

    private fun story(graphJson: String? = graph) = LibraryStory(
        id = 7,
        title = "Sky Mission",
        content = "Story",
        theme = "adventure",
        category = "adventure",
        language = "ta",
        age = 8,
        childName = "Child",
        wordCount = 100,
        readingTimeMinutes = 5.0,
        moral = null,
        audioFileUrl = null,
        status = LibraryStoryStatus.PUBLISHED,
        coverImageUrl = null,
        createdAt = Instant.now(),
        updatedAt = Instant.now(),
        interactiveGraphJson = graphJson,
    )

    @Test
    fun generatesOneImagePerQuestion_andSavesUrlsToGraph() {
        whenever(repository.findById(7)).thenReturn(story())
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1, 2, 3))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any()))
            .thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}.png" }

        val result = service.generateQuestionImages(7, null, null)

        assertEquals(listOf("hook", "mid"), result.generated.map { it.segmentId })
        assertTrue(result.failed.isEmpty())
        val saved = argumentCaptor<LibraryStory>()
        verify(repository).update(saved.capture())
        val segs = mapper.readTree(saved.firstValue.interactiveGraphJson).path("segments")
        assertTrue(segs.path("hook").path("imageUrl").asText().startsWith("/api/v1/covers/interactive_images/7/hook.png?v="))
        assertTrue(segs.path("mid").path("imageUrl").asText().startsWith("/api/v1/covers/interactive_images/7/mid.png?v="))
        assertFalse(segs.path("end").has("imageUrl"), "segments without a question get no picture")
        assertEquals(LibraryStoryStatus.PUBLISHED, saved.firstValue.status)
    }

    @Test
    fun promptKeepsTamilVowelSigns() {
        whenever(repository.findById(7)).thenReturn(story())
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(any(), any(), any())).thenReturn("interactive_images/7/hook.png")

        service.generateQuestionImages(7, listOf("hook"), "warm light")

        val prompt = argumentCaptor<String>()
        verify(imageGeneration).generateImage(prompt.capture())
        assertTrue(prompt.firstValue.contains("இப்போது அவள் என்ன செய்ய வேண்டும்?"))
        assertTrue(prompt.firstValue.contains("warm light"))
    }

    @Test
    fun retriesWithFallbackPrompt_thenReportsFailureWithoutSaving() {
        whenever(repository.findById(7)).thenReturn(story())
        whenever(imageGeneration.generateImage(any())).thenReturn(null)

        val result = service.generateQuestionImages(7, listOf("hook"), null)

        // 3 tries of the scene prompt (rate-limit retries), then the fallback prompt.
        verify(imageGeneration, times(4)).generateImage(any())
        assertEquals(listOf("hook"), result.failed.map { it.segmentId })
        verify(repository, never()).update(any())
    }

    @Test
    fun writesIntoTheLatestSavedGraph() {
        val editedMeanwhile = graph.replace("The end.", "The happy end.")
        whenever(repository.findById(7)).thenReturn(story(), story(editedMeanwhile))
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(any(), any(), any())).thenReturn("interactive_images/7/hook.png")

        service.generateQuestionImages(7, listOf("hook"), null)

        val saved = argumentCaptor<LibraryStory>()
        verify(repository).update(saved.capture())
        val segs = mapper.readTree(saved.firstValue.interactiveGraphJson).path("segments")
        assertEquals("The happy end.", segs.path("end").path("text").asText())
        assertTrue(segs.path("hook").has("imageUrl"))
    }

    @Test
    fun rejectsStoryWithoutQuestions() {
        whenever(repository.findById(7)).thenReturn(
            story("""{"startSegmentId":"a","segments":{"a":{"text":"x","audioUrl":"","choices":[]}}}""")
        )
        assertThrows<IllegalArgumentException> { service.generateQuestionImages(7, null, null) }
        assertThrows<IllegalArgumentException> {
            whenever(repository.findById(7)).thenReturn(story())
            service.generateQuestionImages(7, listOf("end"), null)
        }
    }

    @Test
    fun allScenesDrawsEveryStoryScene_withTheCast_butNoHelperSegments() {
        val pictureBook = """
            {"startSegmentId":"s1","characters":[
               {"id":"raja","name":"ராஜா","about":"8 வயது சுட்டிப் பையன்","startSegmentId":"s1"},
               {"id":"tamixa","name":"Tamixa","companion":true,"playable":false}],
             "segments":{
              "s1":{"characterId":"raja","text":"ராஜா SMS பார்த்தான்.","audioUrl":"","choices":[],"nextSegmentId":"s2",
                    "doubtSegmentId":"s1__doubt","explainSegmentId":"s1__explain"},
              "s1__doubt":{"characterId":"raja","kind":"doubt","text":"TANGEDCO-னா என்ன?","audioUrl":"","choices":[]},
              "s1__explain":{"characterId":"raja","kind":"explain","text":"மின்சார வாரியம்.","audioUrl":"","choices":[]},
              "s2":{"characterId":"raja","text":"மாமா கேட்டார்.","audioUrl":"","question":"?",
                    "choices":[{"id":"c1","label":"Ask Dad","nextSegmentId":"s3","correct":true,"replySegmentId":"s2__reply_c1"}]},
              "s2__reply_c1":{"characterId":"raja","kind":"reply","text":"சரி!","audioUrl":"","choices":[]},
              "s3":{"characterId":"raja","text":"முடிவு.","audioUrl":"","choices":[]}}}
        """.trimIndent()
        whenever(repository.findById(7)).thenReturn(story(pictureBook))
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any()))
            .thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}.png" }

        val result = service.generateQuestionImages(7, null, null, allScenes = true)

        assertEquals(listOf("s1", "s2", "s3"), result.generated.map { it.segmentId })
        val prompts = argumentCaptor<String>()
        verify(imageGeneration, times(3)).generateImage(prompts.capture())
        prompts.allValues.forEach { p ->
            assertTrue(p.contains("ராஜா: 8 வயது சுட்டிப் பையன்"), "every picture gets the same cast")
            // The cast lists only ராஜா: the companion is drawn on top of the pictures in the app, not inside them.
            assertTrue(p.contains("this story): ராஜா: 8 வயது சுட்டிப் பையன். Story title"), "cast without the companion")
            assertTrue(p.contains("picture-book"), "one picture-book style for every scene")
        }
    }

    @Test
    fun `narrationBeats splits a scene into moments of whole sentences with their start`() {
        val text = "ஒன்று இரண்டு. மூன்று நான்கு. ஐந்து ஆறு. ஏழு எட்டு. ஒன்பது பத்து. பதினொன்று!"
        val beats = InteractiveQuestionImageService.narrationBeats(text, 3)

        assertEquals(3, beats.size)
        assertEquals(0.0, beats.first().at)
        assertTrue(beats.zipWithNext().all { (a, b) -> a.at < b.at }, "moments in narration order")
        assertTrue(beats.all { it.at in 0.0..1.0 })
        // No sentence is lost or cut in half.
        assertEquals(text.replace(Regex("""\s+"""), " "), beats.joinToString(" ") { it.text })
        beats.forEach { assertTrue(it.text.endsWith(".") || it.text.endsWith("!"), "ends on a sentence: ${it.text}") }
    }

    @Test
    fun `narrationBeats never makes more moments than sentences`() {
        assertEquals(2, InteractiveQuestionImageService.narrationBeats("Short one. Short two.", 4).size)
        assertEquals(1, InteractiveQuestionImageService.narrationBeats("Just one sentence", 3).size)
        assertTrue(InteractiveQuestionImageService.narrationBeats("  ", 3).isEmpty())
    }
}
