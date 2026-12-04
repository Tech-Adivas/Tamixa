package com.tamixa.ui.edu

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Teaching activity: after Tamixa's doubt and the explanation, the child fills grandpa's bank form. */
class InteractiveStoryActivityTest {

    private fun graph(json: String): InteractiveStoryGraph =
        parseInteractiveStoryGraph(Json.parseToJsonElement(json).jsonObject as JsonObject)!!

    /** Scene 1 (bank, doubt + activity) continues by itself to scene 2 (the end). */
    private val bank = """
        {
          "characters": [
            { "id": "meena", "name": "மீனா", "startSegmentId": "meena_scene_1" },
            { "id": "tamixa", "name": "Tamixa", "playable": false, "companion": true }
          ],
          "startSegmentId": "meena_scene_1",
          "segments": {
            "meena_scene_1": { "characterId": "meena", "audioUrl": "", "text": "Grandpa can't fill the form.", "choices": [],
              "nextSegmentId": "meena_scene_2", "doubtSegmentId": "meena_scene_1__doubt",
              "explainSegmentId": "meena_scene_1__explain", "activitySegmentId": "meena_scene_1__activity" },
            "meena_scene_1__doubt": { "characterId": "meena", "kind": "doubt", "audioUrl": "", "text": "How do I fill it?", "choices": [] },
            "meena_scene_1__explain": { "characterId": "meena", "kind": "explain", "audioUrl": "", "text": "Name, date, amount.", "choices": [] },
            "meena_scene_1__activity": { "characterId": "meena", "kind": "activity", "audioUrl": "", "choices": [],
              "text": "Now I understand! Can you teach grandpa?",
              "activity": {
                "type": "fill_form", "title": "Withdrawal slip", "doneSegmentId": "meena_scene_1__praise",
                "fields": [
                  { "id": "name", "label": "Name", "answer": "c_name", "hint": "Grandpa's name!" },
                  { "id": "amount", "label": "Amount", "answer": "c_500" }
                ],
                "cards": [ { "id": "c_name", "label": "Ramasamy" }, { "id": "c_500", "label": "₹500" }, { "id": "c_5000", "label": "₹5000" } ]
              } },
            "meena_scene_1__praise": { "characterId": "meena", "kind": "praise", "audioUrl": "", "text": "You taught grandpa!", "choices": [] },
            "meena_scene_2": { "characterId": "meena", "audioUrl": "", "text": "Grandpa gets the money.", "choices": [] }
          }
        }
    """.trimIndent()

    @Test
    fun sceneHasItsActivityAfterTheDoubt() {
        val g = graph(bank).forCharacter("meena")
        val scene = g.segments.getValue("meena_scene_1")
        val activity = assertNotNull(g.activitySegmentOf(scene)).activity!!
        assertEquals("Withdrawal slip", activity.title)
        assertEquals(listOf("name", "amount"), activity.fields.map { it.id })
        assertEquals("meena_scene_1__praise", activity.doneSegmentId)
        assertEquals("meena_scene_2", scene.autoNextSegmentId) // the story still continues afterwards
    }

    @Test
    fun eachActivityFieldIsOneStar() {
        assertEquals(2, graph(bank).learningQuestionCount)
    }

    @Test
    fun activityWhoseAnswerIsNotACardIsSkipped() {
        val g = graph(bank.replace("\"answer\": \"c_500\"", "\"answer\": \"missing\""))
        assertNull(g.activitySegmentOf(g.segments["meena_scene_1"]))
        assertEquals(0, g.learningQuestionCount)
    }

    @Test
    fun unknownActivityTypeIsSkipped() {
        val g = graph(bank.replace("\"fill_form\"", "\"atm\""))
        assertNull(g.activitySegmentOf(g.segments["meena_scene_1"]))
    }

    @Test
    fun storyWithoutActivityHasNone() {
        val g = graph(bank.replace("\"activitySegmentId\": \"meena_scene_1__activity\"", "\"x\": 1"))
        assertNull(g.activitySegmentOf(g.segments["meena_scene_1"]))
    }

    @Test
    fun learnWithTamixaStoriesAreMarkedInTheGraph() {
        val json = { s: String -> Json.parseToJsonElement(s).jsonObject }
        val marked = bank.replaceFirst("{", "{ \"format\": \"learn_with_tamixa\",")
        assertTrue(isLearnWithTamixaGraph(json(marked)))
        assertEquals(StoryFormat.LEARN_WITH_TAMIXA, graph(marked).format)
        // Unmarked, or marked as point of view: listed under பார்வைக் கதைகள்.
        assertFalse(isLearnWithTamixaGraph(json(bank)))
        assertFalse(isLearnWithTamixaGraph(json(bank.replaceFirst("{", "{ \"format\": \"pov\","))))
        assertFalse(isLearnWithTamixaGraph(null))
    }

    private fun form() = FormActivityState(graph(bank).segments.getValue("meena_scene_1__activity").activity!!)

    @Test
    fun rightCardFillsTheBoxAndLeavesTheTray() {
        val f = form()
        assertEquals(FormDrop.CORRECT, f.drop("name", "c_name"))
        assertEquals("c_name", f.filled["name"])
        assertEquals(listOf("c_500", "c_5000"), f.trayCards.map { it.id })
        assertFalse(f.isComplete)
    }

    @Test
    fun wrongCardBouncesBackAndTheHintComesAfterTwoTries() {
        val f = form()
        assertEquals(FormDrop.WRONG, f.drop("name", "c_5000"))
        assertNull(f.hintFor("name"))
        assertEquals(FormDrop.WRONG, f.drop("name", "c_500"))
        assertEquals("Grandpa's name!", f.hintFor("name"))
        assertTrue(f.trayCards.any { it.id == "c_5000" }) // still in the tray
    }

    @Test
    fun starsOnlyForFieldsRightOnTheFirstTry() {
        val f = form()
        f.drop("name", "c_500") // wrong first
        f.drop("name", "c_name")
        f.drop("amount", "c_500")
        assertTrue(f.isComplete)
        assertEquals(setOf("amount"), f.firstTryFields)
    }

    @Test
    fun filledBoxIgnoresMoreCards() {
        val f = form()
        f.drop("name", "c_name")
        assertEquals(FormDrop.IGNORED, f.drop("name", "c_500"))
        assertEquals(FormDrop.IGNORED, f.drop("nope", "c_500"))
    }
}
