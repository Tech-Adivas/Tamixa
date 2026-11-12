package com.tamixa.ui.edu

import com.tamixa.ui.edu.play.PlayProgress
import com.tamixa.ui.edu.play.PlayProgressStore
import com.tamixa.ui.edu.play.afterChoice
import com.tamixa.ui.edu.play.afterScene
import com.tamixa.ui.edu.play.allEndings
import com.tamixa.ui.edu.play.allHaveTapAreas
import com.tamixa.ui.edu.play.availableChoices
import com.tamixa.ui.edu.play.endingOf
import com.tamixa.ui.edu.play.momentViews
import com.tamixa.ui.edu.play.nextSceneFor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** "Play the story": tap-in-the-picture choices, remembered facts that cross characters, moments and endings. */
class PlayTheStoryTest {

    private fun json(s: String): JsonObject = Json.parseToJsonElement(s).jsonObject

    private val story = """
        {
          "format": "play_the_story",
          "facts": [ { "id": "raja_hid_key", "label": "Raja hid the key" } ],
          "moments": [ { "id": "corridor", "title": "The long corridor" } ],
          "endings": [ { "id": "found", "title": "The key is found" }, { "id": "lost", "title": "Lost forever" } ],
          "characters": [
            { "id": "raja", "name": "Raja", "startSegmentId": "raja_1", "transformText": "You are Raja now!" },
            { "id": "priya", "name": "Priya", "startSegmentId": "priya_1" }
          ],
          "startSegmentId": "raja_1",
          "segments": {
            "raja_1": { "characterId": "raja", "audioUrl": "", "moment": "corridor", "text": "Three doors.",
              "imageUrl": "/doors.jpg",
              "choices": [
                { "id": "red", "label": "Red door", "nextSegmentId": "raja_end",
                  "area": { "x": 0.05, "y": 0.2, "w": 0.25, "h": 0.6 }, "sets": { "raja_hid_key": true } },
                { "id": "blue", "label": "Blue door", "nextSegmentId": "raja_end",
                  "area": { "x": 0.4, "y": 0.2, "w": 0.25, "h": 0.6 } },
                { "id": "secret", "label": "Secret door", "nextSegmentId": "raja_end",
                  "area": { "x": 0.7, "y": 0.2, "w": 0.25, "h": 0.6 }, "requires": { "raja_hid_key": true } }
              ] },
            "raja_end": { "characterId": "raja", "audioUrl": "", "text": "The end.", "ending": "found" },
            "priya_1": { "characterId": "priya", "audioUrl": "", "moment": "corridor", "text": "Priya walks in.",
              "branches": [ { "when": { "raja_hid_key": true }, "nextSegmentId": "priya_no_key" } ],
              "nextSegmentId": "priya_key" },
            "priya_key": { "characterId": "priya", "audioUrl": "", "text": "She finds it.", "ending": "found" },
            "priya_no_key": { "characterId": "priya", "audioUrl": "", "text": "Nothing here.", "ending": "lost" }
          }
        }
    """.trimIndent()

    private val graph = parseInteractiveStoryGraph(json(story))!!

    @Test
    fun readsTheFormatAndNewFields() {
        assertTrue(graph.isPlayTheStory)
        assertTrue(isPlayTheStoryGraph(json(story)))
        assertFalse(isLearnWithTamixaGraph(json(story)))
        assertEquals("You are Raja now!", graph.characters[0].transformText)
        assertEquals(listOf("found", "lost"), graph.allEndings.map { it.id })
        assertEquals(0.4f, graph.segments["raja_1"]!!.choices[1].area!!.x)
    }

    @Test
    fun olderGraphsStillParseWithoutTheNewFields() {
        val old = parseInteractiveStoryGraph(
            json("""{ "startSegmentId": "a", "segments": { "a": { "audioUrl": "", "choices": [ { "id": "c", "label": "Go", "nextSegmentId": "a" } ] } } }"""),
        )!!
        assertFalse(old.isPlayTheStory)
        assertTrue(old.segments["a"]!!.choices[0].sets.isEmpty())
        assertNull(old.segments["a"]!!.choices[0].area)
    }

    @Test
    fun choicesNeedingAFactAreHiddenUntilItIsRemembered() {
        val doors = graph.segments["raja_1"]!!
        assertEquals(listOf("red", "blue"), doors.availableChoices(emptyMap()).map { it.id })
        assertEquals(listOf("red", "blue", "secret"), doors.availableChoices(mapOf("raja_hid_key" to true)).map { it.id })
        assertTrue(doors.availableChoices(emptyMap()).allHaveTapAreas())
    }

    @Test
    fun aChoiceRemembersItsFactsAndTheyCrossToTheOtherCharacter() {
        val red = graph.segments["raja_1"]!!.choices.first { it.id == "red" }
        val afterRaja = PlayProgress().afterChoice(red)
        assertEquals(true, afterRaja.facts["raja_hid_key"])
        // Playing Priya afterwards: her story branches on what Raja did.
        val priya = graph.forCharacter("priya")
        val priyaStart = priya.segments["priya_1"]!!
        assertEquals("priya_no_key", priyaStart.nextSceneFor(afterRaja.facts, priya))
        // Priya played first (nothing remembered yet): the default path.
        assertEquals("priya_key", priyaStart.nextSceneFor(emptyMap(), priya))
    }

    @Test
    fun aSceneWithChoicesNeverContinuesByItself() {
        assertNull(graph.segments["raja_1"]!!.nextSceneFor(emptyMap(), graph))
        assertNull(graph.segments["raja_end"]!!.nextSceneFor(emptyMap(), graph))
    }

    @Test
    fun aBranchToAMissingSceneFallsBackToTheNextScene() {
        val seg = graph.segments["priya_1"]!!.copy(branches = listOf(SceneBranch(mapOf("raja_hid_key" to true), "nope")))
        assertEquals("priya_key", seg.nextSceneFor(mapOf("raja_hid_key" to true), graph))
    }

    @Test
    fun scenesRecordMomentsAndEndings() {
        val p = PlayProgress()
            .afterScene("raja", graph.segments["raja_1"]!!)
            .afterScene("raja", graph.segments["raja_end"]!!)
        assertEquals(setOf("raja"), p.momentsSeen["corridor"])
        assertEquals(setOf("found"), p.endingsFound)
        assertEquals("The key is found", graph.endingOf(graph.segments["raja_end"])!!.title)
    }

    @Test
    fun sharedMomentsListEveryCharacterWhoSeesThem() {
        val views = graph.momentViews()
        assertEquals(1, views.size)
        assertEquals("The long corridor", views[0].moment.title)
        assertEquals(listOf("raja", "priya"), views[0].characters.map { it.id })
    }

    @Test
    fun theStoreKeepsProgressPerStoryAndCanStartFresh() {
        val store = PlayProgressStore()
        store.update(7L) { it.copy(facts = mapOf("x" to true)) }
        assertEquals(true, store.get(7L).facts["x"])
        assertTrue(store.get(8L).facts.isEmpty())
        store.reset(7L)
        assertTrue(store.get(7L).facts.isEmpty())
    }

    @Test
    fun tapAreasOutsideThePictureAreRejected() {
        assertTrue(TapArea(0.1f, 0.1f, 0.3f, 0.3f).isValid)
        assertFalse(TapArea(0.8f, 0.1f, 0.3f, 0.3f).isValid)
        assertFalse(TapArea(0.1f, 0.1f, 0f, 0.3f).isValid)
    }
}
