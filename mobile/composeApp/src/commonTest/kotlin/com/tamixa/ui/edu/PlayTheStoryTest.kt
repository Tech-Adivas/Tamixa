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

    private val rashomon = """
        {
          "startSegmentId": "a_end",
          "format": "play_the_story",
          "storyStyle": "rashomon",
          "characters": [{"id": "a", "name": "A"}, {"id": "b", "name": "B"}],
          "segments": {
            "a_end": {"audioUrl": "", "characterId": "a", "text": "A's side.", "sets": {"heard_a": true},
              "branches": [{"when": {"heard_b": true}, "nextSegmentId": "truth"}], "nextSegmentId": "a_version"},
            "b_end": {"audioUrl": "", "characterId": "b", "text": "B's side.", "sets": {"heard_b": true},
              "branches": [{"when": {"heard_a": true}, "nextSegmentId": "truth"}], "nextSegmentId": "b_version"},
            "a_version": {"audioUrl": "", "characterId": "a", "text": "Now ask B.", "ending": "version"},
            "b_version": {"audioUrl": "", "characterId": "b", "text": "Now ask A.", "ending": "version"},
            "truth": {"audioUrl": "", "characterId": "a", "text": "It was both.", "ending": "truth"}
          }
        }
    """.trimIndent()

    @Test
    fun rashomonStoriesAreTheirOwnKind() {
        val g = parseInteractiveStoryGraph(json(rashomon))!!
        assertTrue(g.isRashomon)
        assertTrue(isRashomonGraph(json(rashomon)))
        assertFalse(isRashomonGraph(json(story)))
        assertFalse(graph.isRashomon)
    }

    @Test
    fun theTruthOpensOnlyAfterEveryVersionIsHeard() {
        val g = parseInteractiveStoryGraph(json(rashomon))!!
        var p = PlayProgress()
        // First version (A): B not heard yet, so A's side ends without the truth.
        assertEquals("a_version", g.segments["a_end"]!!.nextSceneFor(p.facts, g))
        p = p.afterScene("a", g.segments["a_end"]!!)
        assertEquals(true, p.facts["heard_a"])
        // Second version (B): A was heard, so the truth opens.
        assertEquals("truth", g.segments["b_end"]!!.nextSceneFor(p.facts, g))
    }

    @Test
    fun theNextScenesAreFoundForPreloadingNearestFirst() {
        val session = com.tamixa.ui.edu.play.PlayTheStorySession(1L, graph, graph, null, PlayProgressStore())
        // Choices: all three doors lead to the same scene, found once.
        assertEquals(listOf("raja_end"), session.upcomingScenes("raja_1"))
        // A branch and the plain next scene are both pre-loaded, because the facts may still change.
        assertEquals(listOf("priya_no_key", "priya_key"), session.upcomingScenes("priya_1"))
        assertEquals(emptyList(), session.upcomingScenes("priya_key"))
        assertEquals(listOf("priya_no_key"), session.upcomingScenes("priya_1", max = 1))
    }

    @Test
    fun preloadingSkipsScenesWithoutAudio() {
        val asked = mutableListOf<String>()
        val prefetcher = object : com.tamixa.player.AudioPrefetcher {
            override fun prefetch(urls: List<String>) { asked += urls }
        }
        val withAudio = parseInteractiveStoryGraph(json(story.replace("\"text\": \"She finds it.\"", "\"text\": \"She finds it.\", \"audioUrl\": \"/audio/stories/1/ta/k.mp3?v=1\"")
            .replace("\"priya_key\": { \"characterId\": \"priya\", \"audioUrl\": \"\",", "\"priya_key\": { \"characterId\": \"priya\",")))!!
        val session = com.tamixa.ui.edu.play.PlayTheStorySession(1L, withAudio, withAudio, null, PlayProgressStore(), null, prefetcher)
        session.prefetchAfter("priya_1") { "http://host$it" }
        assertEquals(listOf("http://host/audio/stories/1/ta/k.mp3?v=1"), asked)
    }

    @Test
    fun aNarratedStoryPlaysAsOneQueueOnlyWhenItRunsStraightThrough() {
        val told = parseInteractiveStoryGraph(json("""
            { "format": "play_the_story", "storyStyle": "kathai_kelu", "characters": [], "startSegmentId": "s01",
              "segments": {
                "s01": { "audioUrl": "/a/1.mp3", "text": "One.", "nextSegmentId": "s02" },
                "s02": { "audioUrl": "/a/2.mp3", "text": "Two.", "nextSegmentId": "s03" },
                "s03": { "audioUrl": "/a/3.mp3", "text": "Three.", "ending": "truth" } } }
        """.trimIndent()))!!
        fun session(g: InteractiveStoryGraph, gapless: Boolean = true) =
            com.tamixa.ui.edu.play.PlayTheStorySession(1L, g, g, null, PlayProgressStore(), gaplessQueue = gapless)
        assertEquals(listOf("s01", "s02", "s03"), session(told).straightRun("s01"))
        // Resuming mid-story queues the rest; the last scene alone needs no queue.
        assertEquals(listOf("s02", "s03"), session(told).straightRun("s02"))
        assertNull(session(told).straightRun("s03"))
        // A platform without a gapless player keeps one clip per scene.
        assertNull(session(told, gapless = false).straightRun("s01"))
        // A scene still without audio, or a story with decisions or branches, is never queued.
        val missing = parseInteractiveStoryGraph(json("""
            { "format": "play_the_story", "characters": [], "startSegmentId": "s01",
              "segments": { "s01": { "audioUrl": "/a/1.mp3", "text": "One.", "nextSegmentId": "s02" },
                            "s02": { "audioUrl": "", "text": "Two.", "ending": "truth" } } }
        """.trimIndent()))!!
        assertNull(session(missing).straightRun("s01"))
        assertNull(session(graph).straightRun("raja_1"))
        assertNull(session(graph).straightRun("priya_1"))
    }

    @Test
    fun aQueueUrlCarriesItsClipsAndIsNeverAnOrdinaryUrl() {
        val urls = listOf("http://h/audio/1.mp3?v=a", "http://h/audio/2.mp3?v=b")
        val q = com.tamixa.player.AudioQueue.encode(urls)
        assertTrue(com.tamixa.player.AudioQueue.isQueue(q))
        assertEquals(urls, com.tamixa.player.AudioQueue.decode(q))
        assertFalse(com.tamixa.player.AudioQueue.isQueue(urls[0]))
        assertNull(com.tamixa.player.AudioQueue.decode(urls[0]))
    }

    @Test
    fun rashomonStoriesNeverAskForADecision() {
        // A Rashomon graph that wrongly carries a choice: it is dropped, decisions belong to the decision stories.
        val withChoice = json(rashomon.replace("\"text\": \"A's side.\"",
            "\"text\": \"A's side.\", \"choices\": [{\"id\": \"x\", \"label\": \"Pick\", \"nextSegmentId\": \"truth\"}]"))
        val g = parseInteractiveStoryGraph(withChoice)!!
        assertTrue(g.isRashomon)
        assertTrue(g.segments.values.all { it.choices.isEmpty() })
        // Decision stories keep their choices.
        assertTrue(graph.segments.getValue("raja_1").choices.size == 3)
    }

    @Test
    fun aReplayWithADifferentChoiceForgetsTheEarlierPick() {
        val kit = InteractiveChoice("kit", "Kit", "c1a", sets = mapOf("kit" to true))
        val rush = InteractiveChoice("rush", "Rush", "c1b", sets = mapOf("rush" to true))
        val keep = mapOf("heard_a" to true)
        // First listen: the kit was packed.
        var p = PlayProgress(facts = keep).afterChoice(kit, listOf(kit, rush))
        assertEquals(true, p.facts["kit"])
        // Replay: this time the child leaves at once; the old "kit" must not stay remembered.
        p = p.afterChoice(rush, listOf(kit, rush))
        assertEquals(true, p.facts["rush"])
        assertNull(p.facts["kit"])
        // Facts from other decisions are kept.
        assertEquals(true, p.facts["heard_a"])
    }
}
