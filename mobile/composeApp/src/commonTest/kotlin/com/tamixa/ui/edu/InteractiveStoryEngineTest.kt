package com.tamixa.ui.edu

import com.tamixa.ui.edu.activity.ActivityRegistry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The story engine: activities come from the registry by type; resume picks up at the saved scene. */
class InteractiveStoryEngineTest {

    private fun graph(json: String): InteractiveStoryGraph =
        parseInteractiveStoryGraph(Json.parseToJsonElement(json).jsonObject as JsonObject)!!

    /** s1 → (activity) → s2 → s3 (ending, with a closing activity). */
    private val story = """
        {
          "characters": [ { "id": "tamixa", "name": "Tamixa", "playable": false, "companion": true } ],
          "startSegmentId": "s1",
          "segments": {
            "s1": { "audioUrl": "", "text": "Alice sees a rabbit.", "choices": [], "nextSegmentId": "s2", "activitySegmentId": "s1__activity" },
            "s1__activity": { "kind": "activity", "audioUrl": "", "text": "Help Alice!", "choices": [],
              "activity": { "type": "fill_form", "fields": [ { "id": "f1", "label": "Key", "answer": "c1" } ],
                            "cards": [ { "id": "c1", "label": "Gold key" }, { "id": "c2", "label": "Spoon" } ] } },
            "s2": { "audioUrl": "", "text": "The pool of tears.", "choices": [], "nextSegmentId": "s3" },
            "s3": { "audioUrl": "", "text": "Alice wakes up.", "choices": [], "activitySegmentId": "s3__activity" },
            "s3__activity": { "kind": "activity", "audioUrl": "", "text": "One more!", "choices": [],
              "activity": { "type": "some_future_game", "config": { "x": 1 } } }
          }
        }
    """.trimIndent()

    @Test
    fun activitiesAreFoundByTypeInTheRegistry() {
        val g = graph(story)
        assertTrue(ActivityRegistry.types.contains(StoryActivityType.FILL_FORM))
        assertEquals("fill_form", g.activitySegmentOf(g.segments["s1"])?.activity?.type)
        // A type this app version doesn't have is skipped: the story just ends after s3.
        assertNull(g.activitySegmentOf(g.segments["s3"]))
        assertFalse(ActivityRegistry.isPlayable(StoryActivity(type = "some_future_game")))
    }

    @Test
    fun aFormActivityGivesOneStarPerBoxOtherActivitiesOne() {
        assertEquals(1, graph(story).learningQuestionCount) // the form's one box; the unknown game counts nothing
        assertEquals(1, StoryActivity(type = StoryActivityType.MAZE).starCount)
    }

    @Test
    fun theStoryResumesAtTheSavedScene() {
        val g = graph(story)
        assertEquals("s2", g.resumeSegmentId("s2", completed = false))
        assertEquals(listOf("s1"), g.scenesBefore("s2")) // the progress bar counts s1 as heard
        assertEquals(listOf("s1", "s2"), g.scenesBefore("s3"))
        assertEquals(emptyList(), g.scenesBefore("s1"))
    }

    @Test
    fun aFinishedOrUnknownSavedSceneStartsOver() {
        val g = graph(story)
        assertEquals("s1", g.resumeSegmentId("s3", completed = true))
        assertEquals("s1", g.resumeSegmentId("gone", completed = false))
        assertEquals("s1", g.resumeSegmentId("s1__activity", completed = false)) // helper segments are not scenes
        assertEquals("s1", g.resumeSegmentId(null, completed = false))
    }

    @Test
    fun aFinishedActivityIsNotPlayedAgain() {
        val learning = InteractiveLearningState()
        assertTrue(learning.shouldOpenActivity("s1", "s1__activity"))
        learning.openActivity("s1")
        assertFalse(learning.shouldOpenActivity("s1", "s1__activity")) // opened once per playback
        val resumed = InteractiveLearningState().apply { completedActivities = setOf("s1__activity") }
        assertFalse(resumed.shouldOpenActivity("s1", "s1__activity")) // finished in an earlier playback
        learning.activityDone("s1", "s1__activity", com.tamixa.ui.edu.activity.ActivityResult(setOf("solved"), skipped = false))
        assertEquals(setOf("s1__activity"), learning.completedActivities)
        assertEquals(setOf("s1#solved"), learning.firstTryCorrect)
    }
}
