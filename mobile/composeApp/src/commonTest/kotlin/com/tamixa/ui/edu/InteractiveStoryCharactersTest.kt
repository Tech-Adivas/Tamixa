package com.tamixa.ui.edu

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Point-of-view stories: the child picks a character and plays only that character's scenes. */
class InteractiveStoryCharactersTest {

    private fun graph(json: String): InteractiveStoryGraph =
        parseInteractiveStoryGraph(Json.parseToJsonElement(json).jsonObject as JsonObject)!!

    private val twoCharacters = """
        {
          "summary": "Friends by the river.",
          "characters": [
            { "id": "monkey", "name": "குரங்கு", "about": "Clever monkey", "imageUrl": "", "startSegmentId": "monkey_scene_1" },
            { "id": "crocodile", "name": "முதலை", "startSegmentId": "crocodile_scene_1" }
          ],
          "startSegmentId": "monkey_scene_1",
          "segments": {
            "monkey_scene_1": { "characterId": "monkey", "audioUrl": "", "text": "You are a monkey.", "question": "What now?",
              "choices": [ { "id": "c1", "label": "Climb", "nextSegmentId": "monkey_scene_2" },
                           { "id": "c2", "label": "Wait", "nextSegmentId": "monkey_scene_2" } ] },
            "monkey_scene_2": { "characterId": "monkey", "audioUrl": "", "text": "The end.", "choices": [] },
            "crocodile_scene_1": { "characterId": "crocodile", "audioUrl": "", "text": "You are a crocodile.", "choices": [] }
          }
        }
    """.trimIndent()

    @Test
    fun readsSummaryAndCharacters() {
        val g = graph(twoCharacters)
        assertTrue(g.hasCharacters)
        assertEquals("Friends by the river.", g.summary)
        assertEquals(listOf("குரங்கு", "முதலை"), g.characters.map { it.name })
        assertEquals("Clever monkey", g.characters[0].about)
        assertEquals("", g.characters[1].about)
    }

    @Test
    fun chosenCharacterPlaysOnlyItsOwnScenes() {
        val croc = graph(twoCharacters).forCharacter("crocodile")
        assertEquals("crocodile_scene_1", croc.startSegmentId)
        assertEquals(setOf("crocodile_scene_1"), croc.segments.keys)

        val monkey = graph(twoCharacters).forCharacter("monkey")
        assertEquals("monkey_scene_1", monkey.startSegmentId)
        assertEquals(setOf("monkey_scene_1", "monkey_scene_2"), monkey.segments.keys)
    }

    @Test
    fun noOrUnknownCharacterPlaysTheFirstCharacter() {
        assertEquals("monkey_scene_1", graph(twoCharacters).forCharacter(null).startSegmentId)
        assertEquals("monkey_scene_1", graph(twoCharacters).forCharacter("lion").startSegmentId)
    }

    @Test
    fun storiesWithoutCharactersAreUnchanged() {
        val old = graph(
            """{ "startSegmentId": "hook", "segments": { "hook": { "audioUrl": "a.mp3", "choices": [] } } }"""
        )
        assertFalse(old.hasCharacters)
        assertSame(old, old.forCharacter("monkey"))
    }

    /** Alien asks "What is a traffic signal?": learn box, one right answer, replies, reward message. */
    private val learning = """
        {
          "reward": { "message": "நீ ஏலியனுக்கு {count} விஷயங்கள் கற்றுக் கொடுத்தாய்!" },
          "characters": [ { "id": "child", "name": "நீ", "startSegmentId": "child_scene_1" } ],
          "startSegmentId": "child_scene_1",
          "segments": {
            "child_scene_1": { "characterId": "child", "audioUrl": "", "text": "Alien asks…", "question": "What is a traffic signal?",
              "learnSegmentId": "child_scene_1__learn", "answerPrompt": "இப்போது நீங்கள் ஏலியனுக்குச் சொல்லலாம்",
              "choices": [
                { "id": "c1", "label": "Lights that tell cars when to stop", "nextSegmentId": "child_scene_2", "correct": true, "replySegmentId": "child_scene_1__reply_c1" },
                { "id": "c2", "label": "A street lamp", "correct": false, "replySegmentId": "child_scene_1__reply_c2" } ] },
            "child_scene_1__learn": { "characterId": "child", "kind": "learn", "audioUrl": "", "text": "Red means stop…", "choices": [] },
            "child_scene_1__reply_c1": { "characterId": "child", "kind": "reply", "audioUrl": "", "text": "Wow!", "choices": [] },
            "child_scene_1__reply_c2": { "characterId": "child", "kind": "reply", "audioUrl": "", "text": "Not quite…", "choices": [] },
            "child_scene_2": { "characterId": "child", "audioUrl": "", "text": "The end.", "choices": [] }
          }
        }
    """.trimIndent()

    @Test
    fun readsLearningQuestions() {
        val g = graph(learning).forCharacter("child")
        val q = g.segments.getValue("child_scene_1")
        assertTrue(q.isLearningQuestion)
        assertEquals("child_scene_1__learn", q.learnSegmentId)
        assertEquals("இப்போது நீங்கள் ஏலியனுக்குச் சொல்லலாம்", q.answerPrompt)
        assertEquals(listOf(true, false), q.choices.map { it.correct })
        assertEquals("", q.choices[1].nextSegmentId) // wrong answer: asked again, leads nowhere
        // Helper segments stay in the character's story (their audio and text are needed) but are not questions.
        assertTrue(g.segments.containsKey("child_scene_1__reply_c2"))
        assertEquals(1, g.learningQuestionCount)
        assertEquals("நீ ஏலியனுக்கு {count} விஷயங்கள் கற்றுக் கொடுத்தாய்!", g.reward?.message)
    }

    @Test
    fun ordinaryStoryChoicesAreNotLearningQuestions() {
        val g = graph(twoCharacters)
        assertFalse(g.segments.getValue("monkey_scene_1").isLearningQuestion)
        assertEquals(0, g.learningQuestionCount)
    }

    @Test
    fun characterWhoseStartSceneIsMissingIsNotOffered() {
        val g = graph(twoCharacters.replace("\"startSegmentId\": \"crocodile_scene_1\"", "\"startSegmentId\": \"gone\""))
        assertTrue(g.hasCharacters) // the monkey is still playable
        assertEquals("monkey_scene_1", g.forCharacter("crocodile").startSegmentId)
    }
}
