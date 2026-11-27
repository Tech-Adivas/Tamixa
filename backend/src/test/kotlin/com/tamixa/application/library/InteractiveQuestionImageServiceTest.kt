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
    fun `scene pictures continue from the picture before, across scenes, in reading order`() {
        // "end" is listed first in the graph, but "start" leads to it, so it is drawn first.
        val film = """
            {"startSegmentId":"start","segments":{
              "end":{"text":"[Happy bird voice] Rain falls on the fields.","audioUrl":"","choices":[]},
              "start":{"text":"[Warm storytelling tone] Keechu flies up. Keechu sees the dry river.","audioUrl":"",
                       "choices":[{"id":"c1","label":"Go","nextSegmentId":"end"}]}}}
        """.trimIndent()
        whenever(repository.findById(7)).thenReturn(story(film))
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageGeneration.generateStoryScene(any(), any())).thenReturn(byteArrayOf(2), byteArrayOf(3))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any()))
            .thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}.png" }

        val result = service.generateScenePictures(7, null, null, null)

        assertEquals(listOf("start#pic_1", "start#pic_2", "end#pic_1"), result.generated.map { it.segmentId })
        // The very first picture has nothing before it.
        val first = argumentCaptor<String>()
        verify(imageGeneration, times(1)).generateImage(first.capture())
        assertFalse(first.firstValue.contains("MOMENT JUST BEFORE"))
        assertTrue(first.firstValue.contains("THIS MOMENT TO DRAW: Keechu flies up."))
        assertFalse(first.firstValue.contains("storytelling tone"), "narration markers are not drawn")
        // Every later picture is drawn from the one before it — inside the scene and into the next scene.
        val prompts = argumentCaptor<String>()
        val refs = argumentCaptor<List<ByteArray>>()
        verify(imageGeneration, times(2)).generateStoryScene(prompts.capture(), refs.capture())
        assertEquals(listOf(1.toByte()), refs.firstValue.single().toList())
        assertEquals(listOf(2.toByte()), refs.secondValue.single().toList())
        assertTrue(prompts.firstValue.contains("THE MOMENT JUST BEFORE (already drawn): Keechu flies up. If this moment changes little"))
        assertTrue(prompts.secondValue.contains("THE MOMENT JUST BEFORE (already drawn): Keechu sees the dry river."))
        prompts.allValues.forEach { assertTrue(it.contains("FIRST reference picture is the moment just before")) }
        // Picture start points follow the spoken text (markers removed).
        val start = mapper.readTree(result.interactiveGraph).path("segments").path("start").path("pictures")
        assertEquals(0.0, start[0].path("at").asDouble())
        assertEquals(round3("Keechu flies up. ".length / "Keechu flies up. Keechu sees the dry river.".length.toDouble()), start[1].path("at").asDouble())
    }

    private fun round3(v: Double) = kotlin.math.round(v * 1000) / 1000

    @Test
    fun `autoPictureCount gives about one picture per 15 words, 4 to 12`() {
        fun words(n: Int) = List(n) { "சொல்" }.joinToString(" ")
        assertEquals(4, InteractiveQuestionImageService.autoPictureCount(words(20)))
        assertEquals(7, InteractiveQuestionImageService.autoPictureCount(words(100)))
        assertEquals(12, InteractiveQuestionImageService.autoPictureCount(words(213)))
        assertEquals(12, InteractiveQuestionImageService.autoPictureCount(words(900)))
    }

    @Test
    fun `scene pictures use the story's own art style when it has one`() {
        val styled = """
            {"startSegmentId":"s1","pictureStyle":"hand-painted watercolour anime film look",
             "segments":{"s1":{"text":"Keechu flies.","audioUrl":"","choices":[]}}}
        """.trimIndent()
        whenever(repository.findById(7)).thenReturn(story(styled))
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any())).thenReturn("interactive_images/7/s1__pic_1.png")

        service.generateScenePictures(7, null, null, null)

        val prompt = argumentCaptor<String>()
        verify(imageGeneration).generateImage(prompt.capture())
        assertTrue(prompt.firstValue.contains("Art style for every picture of this story: hand-painted watercolour anime film look."))
        assertFalse(prompt.firstValue.contains("soft 3D"), "the story style replaces the default look")
    }

    @Test
    fun `scene with written shots draws one picture per shot, with feelings, without the picture before`() {
        val shots = """
            {"startSegmentId":"s1","segments":{
              "s1":{"text":"Keechu flies. The king is sad. Rain falls.","audioUrl":"","choices":[],"nextSegmentId":"s2",
                    "pictures":[{"imageUrl":"/api/v1/covers/interactive_images/7/s1__pic_1.jpg","at":0.0}],
                    "pictureShots":[{"at":0.6,"prompt":"Keechu looks up, surprised, as the first raindrops fall."},
                                    {"at":0.0,"prompt":"The king sits alone, sad, beside a dry cracked riverbed."}]},
              "s2":{"text":"The end.","audioUrl":"","choices":[]}}}
        """.trimIndent()
        whenever(repository.findById(7)).thenReturn(story(shots))
        whenever(imageGeneration.generateImage(any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any()))
            .thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}.png" }

        val result = service.generateScenePictures(7, listOf("s1"), null, null)

        assertEquals(listOf("s1#pic_1", "s1#pic_2"), result.generated.map { it.segmentId })
        // No character portraits and no earlier frame are sent: shots are drawn from text alone here.
        verify(imageGeneration, never()).generateStoryScene(any(), any())
        val prompts = argumentCaptor<String>()
        verify(imageGeneration, times(2)).generateImage(prompts.capture())
        assertTrue(prompts.firstValue.contains("DRAW EXACTLY THIS SHOT"))
        assertTrue(prompts.firstValue.endsWith("The king sits alone, sad, beside a dry cracked riverbed."), "shots in time order")
        assertTrue(prompts.secondValue.endsWith("Keechu looks up, surprised, as the first raindrops fall."))
        prompts.allValues.forEach {
            assertTrue(it.contains("AT MOST ONCE"), "one of each character")
            assertTrue(it.contains("Do not give everyone the same smile"), "feelings follow the story")
            assertFalse(it.contains("MOMENT JUST BEFORE"))
        }
        val pics = mapper.readTree(result.interactiveGraph).path("segments").path("s1").path("pictures")
        assertEquals(listOf(0.0, 0.6), pics.map { it.path("at").asDouble() })
    }

    @Test
    fun `a shot with a cast gets only those characters' portraits and looks, a shot without keeps all`() {
        val graphJson = """
            {"startSegmentId":"s1","characters":[
               {"id":"king","name":"Arul","appearance":"young king in blue","imageUrl":"/api/v1/covers/interactive_images/7/character_king.jpg"},
               {"id":"keechu","name":"Keechu","appearance":"small blue bird","imageUrl":"/api/v1/covers/interactive_images/7/character_keechu.jpg"}],
             "segments":{"s1":{"text":"The king pushes the rock. Keechu watches.","audioUrl":"","choices":[],
               "pictureShots":[{"at":0.0,"cast":["King"],"prompt":"The king pushes the boulder alone at night."},
                               {"at":0.5,"prompt":"The king and Keechu look at the rock."}]}}}
        """.trimIndent()
        val proxy: com.tamixa.application.port.ProxyStoragePort = mock()
        whenever(proxy.getObject("interactive_images/7/character_king.jpg")).thenReturn(byteArrayOf(11))
        whenever(proxy.getObject("interactive_images/7/character_keechu.jpg")).thenReturn(byteArrayOf(22))
        val withPortraits = InteractiveQuestionImageService(repository, imageGeneration, imageStorage, mapper, proxy)
        whenever(repository.findById(7)).thenReturn(story(graphJson))
        whenever(imageGeneration.generateStoryScene(any(), any())).thenReturn(byteArrayOf(1))
        whenever(imageStorage.storeInteractiveSegmentImage(eq(7L), any(), any()))
            .thenAnswer { "interactive_images/7/${it.getArgument<String>(1)}.png" }

        withPortraits.generateScenePictures(7, listOf("s1"), null, null)

        val prompts = argumentCaptor<String>()
        val refs = argumentCaptor<List<ByteArray>>()
        verify(imageGeneration, times(2)).generateStoryScene(prompts.capture(), refs.capture())
        // Shot 1 names only the king (ids match case-insensitively): only his portrait and look are sent.
        assertEquals(listOf(listOf(11.toByte())), refs.firstValue.map { it.toList() })
        assertTrue(prompts.firstValue.contains("Arul: young king in blue"))
        assertFalse(prompts.firstValue.contains("Keechu: small blue bird"))
        // Shot 2 has no cast: every playable character, as before.
        assertEquals(listOf(listOf(11.toByte()), listOf(22.toByte())), refs.secondValue.map { it.toList() })
        assertTrue(prompts.secondValue.contains("Keechu: small blue bird"))
    }

    @Test
    fun `narrationBeats never makes more moments than sentences`() {
        assertEquals(2, InteractiveQuestionImageService.narrationBeats("Short one. Short two.", 4).size)
        assertEquals(1, InteractiveQuestionImageService.narrationBeats("Just one sentence", 3).size)
        assertTrue(InteractiveQuestionImageService.narrationBeats("  ", 3).isEmpty())
    }
}
