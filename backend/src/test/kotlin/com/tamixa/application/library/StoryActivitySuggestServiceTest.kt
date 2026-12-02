package com.tamixa.application.library

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.narration.NarrationLLMPort
import com.tamixa.application.port.narration.NarrationLLMResult
import com.tamixa.application.story.StoryModerationService
import com.tamixa.application.story.StorySafetyMiddleware
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
import com.tamixa.infrastructure.config.AppProperties
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

class StoryActivitySuggestServiceTest {
    private val mapper = ObjectMapper()
    private val repo = mock<StoryLibraryRepositoryPort>()
    private val llm = mock<NarrationLLMPort>()
    private val moderation = mock<StoryModerationService>()
    private val safety = mock<StorySafetyMiddleware> {
        on { isGeneratedContentChildSafe(any()) } doReturn true
        on { sanitizeParentCustomPrompt(any()) } doAnswer { it.getArgument<String>(0) }
    }
    private val service = StoryActivitySuggestService(repo, llm, mapper, AppProperties(), moderation, safety)

    private val graph = """{"startSegmentId":"s1","segments":{
        "s1":{"text":"அருள் சிக்னலுக்கு வந்தான்.","activitySegmentId":"act1"},
        "act1":{"kind":"ACTIVITY","text":"tamixa intro","activity":{"type":"choice"}},
        "s2":{"text":"பூங்காவுல அஞ்சு மாம்பழம் விழுந்துச்சு."},
        "s3":{"text":"வீட்டுக்குத் திரும்பினான்."},
        "empty":{"text":""}}}"""

    private fun story(g: String?) = LibraryStory(
        id = 81, title = "நகரம்", content = "c", theme = "t", language = "ta", age = 7, childName = "Child", wordCount = 1,
        readingTimeMinutes = 1.0, moral = null, audioFileUrl = null, status = LibraryStoryStatus.PUBLISHED, coverImageUrl = null,
        createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH, interactiveGraphJson = g,
    )

    private val good = """{"activities":[
        {"afterSceneId":"s2","type":"counting","title":"மாம்பழம் எண்ணு","intro":"எத்தனை மாம்பழம்னு எண்ணுங்க!","success":"சூப்பர்!","retry":"இன்னொரு தடவை பாருங்க.",
         "config":{"emoji":"🥭","count":5,"question":"எத்தனை மாம்பழம்?"}},
        {"afterSceneId":"s3","type":"choice","title":"சரியான வழி","intro":"எந்த வழி?","success":"அருமை!","retry":"யோசிங்க.",
         "config":{"question":"எங்க போறான்?","options":[{"id":"a","label":"வீடு","emoji":"🏠","correct":true},{"id":"b","label":"கடல்","emoji":"🌊","correct":false}]}}]}"""

    @Test
    fun `offers only story scenes without an activity`() {
        val scenes = service.scenesOf(mapper.readTree(graph))
        assertEquals(listOf("s2", "s3"), scenes.map { it.id })
    }

    @Test
    fun `accepts valid suggestions and checks their safety`() {
        whenever(repo.findById(81)).thenReturn(story(graph))
        whenever(llm.transformWithCustomPrompt(any(), any(), any())).thenReturn(NarrationLLMResult(good, 1, 1))

        val out = mapper.readTree(service.suggest(81, StoryActivitySuggestService.Request(count = 2)))

        assertEquals(2, out.path("activities").size())
        verify(safety).isGeneratedContentChildSafe(any())
        verify(moderation).moderateBeforeSave(any(), anyOrNull())
    }

    @Test
    fun `retries once and then gives up on broken suggestions`() {
        whenever(repo.findById(81)).thenReturn(story(graph))
        val bad = """{"activities":[{"afterSceneId":"s9","type":"puzzle","title":"","intro":"x","success":"y","retry":"z","config":{}}]}"""
        whenever(llm.transformWithCustomPrompt(any(), any(), any())).thenReturn(NarrationLLMResult(bad, 1, 1))

        assertThrows(IllegalArgumentException::class.java) { service.suggest(81, StoryActivitySuggestService.Request()) }
        verify(llm, times(2)).transformWithCustomPrompt(any(), any(), any())
    }

    @Test
    fun `finds rule problems the app would reject`() {
        val p = service.problems(
            mapper.readTree("""{"activities":[
                {"afterSceneId":"s2","type":"choice","title":"t","intro":"i","success":"s","retry":"r","config":{"question":"q","options":[{"id":"a","label":"x","correct":true},{"id":"a","label":"y","correct":true}]}},
                {"afterSceneId":"s2","type":"counting","title":"t","intro":"i","success":"s","retry":"r","config":{"emoji":"","count":40,"question":"q"}}]}"""),
            setOf("s2", "s3"), 3,
        )
        val all = p.joinToString(" | ")
        assertTrue(all.contains("exactly one answer must be correct"), all)
        assertTrue(all.contains("answers need different ids"), all)
        assertTrue(all.contains("already has an activity"), all)
        assertTrue(all.contains("count must be 2 to 10"), all)
        assertTrue(all.contains("counting needs an emoji"), all)
    }

    @Test
    fun `refuses a story without scenes`() {
        whenever(repo.findById(5)).thenReturn(story(null))
        assertThrows(IllegalArgumentException::class.java) { service.suggest(5, StoryActivitySuggestService.Request()) }
    }

    @Test
    fun `makes one activity for a chosen scene, even one that already has an activity`() {
        whenever(repo.findById(81)).thenReturn(story(graph))
        val one = """{"activities":[{"afterSceneId":"s1","type":"choice","title":"சிக்னல்","intro":"தொடுங்க!","success":"சூப்பர்!","retry":"பாருங்க.",
            "config":{"question":"எப்போ நிக்கணும்?","options":[{"id":"a","label":"சிவப்பு","emoji":"🔴","correct":true},{"id":"b","label":"பச்சை","emoji":"🟢","correct":false}]}}]}"""
        whenever(llm.transformWithCustomPrompt(any(), any(), any())).thenReturn(NarrationLLMResult(one, 1, 1))

        val out = mapper.readTree(service.suggest(81, StoryActivitySuggestService.Request(instruction = "ask which light means stop", sceneId = "s1")))

        assertEquals("s1", out.path("activities").get(0).path("afterSceneId").asText())
        assertThrows(IllegalArgumentException::class.java) { service.suggest(81, StoryActivitySuggestService.Request(sceneId = "act1")) }
    }
}
