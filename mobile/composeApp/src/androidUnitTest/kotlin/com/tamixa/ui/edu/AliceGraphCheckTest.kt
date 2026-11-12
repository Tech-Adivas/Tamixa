package com.tamixa.ui.edu

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** TEMPORARY: checks the generated Alice story data against the app's real game rules (not committed). */
class AliceGraphCheckTest {
    @Test
    fun everyAliceSceneHasAPlayableActivity() {
        val f = File("C:/Users/Naveen/AppData/Local/Temp/claude/8ffb50337b1a6d5f/b1811ece-c5ec-444f-9ff9-1eff975168a3/scratchpad/alice/out/alice_graph.json")
        if (!f.exists()) return
        val g = parseInteractiveStoryGraph(Json.parseToJsonElement(f.readText()).jsonObject as JsonObject)!!.forCharacter("alice")
        val scenes = g.segments.filterValues { it.kind == null }
        assertEquals(13, scenes.size)
        val types = mutableSetOf<String>()
        scenes.forEach { (id, s) ->
            val a = assertNotNull(g.activitySegmentOf(s), "scene $id: activity missing or not playable")
            types += a.activity!!.type
            assertNotNull(g.segments[a.activity!!.doneSegmentId], "scene $id: praise missing")
        }
        assertEquals(13, types.size, "types: $types")
        assertEquals(listOf("alice"), g.playableCharacters.map { it.id })
        assertTrue(g.learningQuestionCount >= 13)
        // The story runs start -> end through scenes that continue by themselves.
        assertEquals(12, g.scenesBefore("alice_7_return").size)
        println("ALICE OK types=$types stars=${g.learningQuestionCount}")
    }
}
