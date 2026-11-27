package com.tamixa.application.narration

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.narration.NarrationLLMPort
import com.tamixa.domain.LibraryStory
import com.tamixa.domain.LibraryStoryStatus
import com.tamixa.infrastructure.config.AppProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

/**
 * Segment audio keys carry the story's own tag, so a story never overwrites another database's story with the same id
 * in the shared bucket, and the tag is kept so every language and later run uses the same file names.
 */
class InteractiveSegmentAudioKeyTest {

    private val mapper = ObjectMapper()
    private val repository: StoryLibraryRepositoryPort = mock()
    private val tts: TTSService = mock()
    private val ssml: SSMLBuilderService = mock()
    private val storage: AudioStorageService = mock()
    private val service = InteractiveEpisodeAdminService(repository, tts, ssml, storage, mock<NarrationLLMPort>(), mapper, AppProperties())

    private val graph = """
        {"startSegmentId":"s1","segments":{
          "s1":{"text":"கீச்சு பறந்தது.","audioUrl":"","choices":[{"id":"c1","label":"Go","nextSegmentId":"s2"}]},
          "s2":{"text":"முடிவு.","audioUrl":"","choices":[]}}}
    """.trimIndent()

    private fun story() = LibraryStory(
        id = 78, title = "Three mountains", content = "Story", theme = "Learn · Simulator · Life Skills",
        category = "Learn · Simulator · Life Skills", language = "ta", age = 7, childName = "Child", wordCount = 100,
        readingTimeMinutes = 5.0, moral = null, audioFileUrl = null, status = LibraryStoryStatus.PUBLISHED,
        coverImageUrl = null, createdAt = Instant.now(), updatedAt = Instant.now(), interactiveGraphJson = graph,
    )

    private fun inputs() = listOf(
        InteractiveEpisodeAdminService.SegmentAudioInput("s1", "கீச்சு பறந்தது.", overwriteExisting = true),
        InteractiveEpisodeAdminService.SegmentAudioInput("s2", "முடிவு.", overwriteExisting = true),
    )

    @Test
    fun `segment audio keys carry one story tag, kept in the graph and reused on the next run`() {
        whenever(repository.findById(78)).thenReturn(story())
        whenever(ssml.buildSSML(any(), any(), any(), any())).thenReturn("<speak>x</speak>")
        whenever(tts.synthesize(any(), any(), any())).thenReturn(byteArrayOf(1))
        whenever(storage.uploadNarrationAudio(eq(78L), any(), any(), any())).thenAnswer { "stories/78/ta/${it.getArgument<String>(2)}.mp3" }

        val first = service.generateSegmentAudio(78, "ta", "default", graph, inputs())

        val names = argumentCaptor<String>()
        verify(storage, times(2)).uploadNarrationAudio(eq(78L), eq("ta"), names.capture(), any())
        val tag = mapper.readTree(first.updatedGraphJson).path("audioKeyTag").asText()
        assertThat(tag).matches("[a-z0-9]{10}")
        assertThat(names.allValues).containsExactly("interactive_s1_default_$tag", "interactive_s2_default_$tag")

        // Next run (e.g. another language) with the saved graph: same tag, same file names in that language's folder.
        service.generateSegmentAudio(78, "en", "default", first.updatedGraphJson, inputs())
        val again = argumentCaptor<String>()
        verify(storage, times(2)).uploadNarrationAudio(eq(78L), eq("en"), again.capture(), any())
        assertThat(again.allValues).containsExactly("interactive_s1_default_$tag", "interactive_s2_default_$tag")
    }

    @Test
    fun `a story's own narrator voice is used for its default narration, file names stay the same`() {
        whenever(repository.findById(78)).thenReturn(story())
        whenever(ssml.buildSSML(any(), any(), any(), any())).thenReturn("<speak>x</speak>")
        whenever(tts.synthesize(any(), any(), any())).thenReturn(byteArrayOf(1))
        whenever(storage.uploadNarrationAudio(eq(78L), any(), any(), any())).thenAnswer { "stories/78/ta/${it.getArgument<String>(2)}.mp3" }
        val withVoice = graph.replaceFirst("{", """{"narratorVoice":"Leda","audioKeyTag":"abc123def0",""")

        service.generateSegmentAudio(78, "ta", "default", withVoice, inputs())

        verify(tts, times(2)).synthesize(any(), eq("ta"), eq("voice:Leda"))
        val names = argumentCaptor<String>()
        verify(storage, times(2)).uploadNarrationAudio(eq(78L), eq("ta"), names.capture(), any())
        assertThat(names.allValues).containsExactly("interactive_s1_default_abc123def0", "interactive_s2_default_abc123def0")
    }
}
