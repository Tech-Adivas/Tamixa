package com.tamixa.ui.edu

import com.tamixa.ui.edu.activity.ActivityGoal
import com.tamixa.ui.edu.activity.ActivityRegistry
import com.tamixa.ui.edu.scene.SceneConfig
import com.tamixa.ui.edu.scene.SceneLayer
import com.tamixa.ui.edu.scene.SceneProp
import com.tamixa.ui.edu.activity.BoardConfig
import com.tamixa.ui.edu.activity.BoardPiece
import com.tamixa.ui.edu.activity.BoardSlot
import com.tamixa.ui.edu.activity.ChoiceConfig
import com.tamixa.ui.edu.activity.ChoiceOption
import com.tamixa.ui.edu.activity.ColorItem
import com.tamixa.ui.edu.activity.ColoringConfig
import com.tamixa.ui.edu.activity.ColoringState
import com.tamixa.ui.edu.activity.CountingConfig
import com.tamixa.ui.edu.activity.HiddenObjectConfig
import com.tamixa.ui.edu.activity.HiddenObjectState
import com.tamixa.ui.edu.activity.HiddenTarget
import com.tamixa.ui.edu.activity.JigsawState
import com.tamixa.ui.edu.activity.MazeConfig
import com.tamixa.ui.edu.activity.MazeMove
import com.tamixa.ui.edu.activity.MazeState
import com.tamixa.ui.edu.activity.MemoryCard
import com.tamixa.ui.edu.activity.MemoryConfig
import com.tamixa.ui.edu.activity.MemoryFlip
import com.tamixa.ui.edu.activity.MemoryState
import com.tamixa.ui.edu.activity.SlotBoardState
import com.tamixa.ui.edu.activity.parseHexColor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Every registered game: its rules (right / wrong / solved) and which settings make it playable. */
class ActivityGamesTest {

    private inline fun <reified T> activity(type: String, config: T, imageUrl: String? = null) =
        StoryActivity(type = type, imageUrl = imageUrl, config = Json.encodeToJsonElement(config).jsonObject as JsonObject)

    @Test
    fun everyActivityTypeHasAGame() {
        val all = listOf(
            "fill_form", "hidden_object", "drag_and_drop", "path_building", "maze", "color_matching", "shape_matching",
            "jigsaw_puzzle", "memory_game", "object_matching", "counting", "logic_puzzle", "choice",
            // Library story activities (LibraryGames.kt).
            "catalogue_search", "floor_plan", "calendar_date",
        )
        assertEquals(all.toSet(), ActivityRegistry.types)
    }

    // --- board games (drag and drop, path, shapes, logic, object matching)

    private val crown = BoardConfig(
        pieces = listOf(BoardPiece("star", shape = "star"), BoardPiece("moon", shape = "moon"), BoardPiece("heart", shape = "heart")),
        slots = listOf(BoardSlot("s1", shape = "star", accepts = listOf("star")), BoardSlot("s2", shape = "moon", accepts = listOf("moon")), BoardSlot("s3", shape = "heart", accepts = listOf("heart"))),
    )

    @Test
    fun boardAcceptsOnlyTheRightPieceAndIsSolvedWhenFull() {
        val b = SlotBoardState(crown)
        assertEquals(FormDrop.WRONG, b.drop("s1", "moon"))
        assertEquals(FormDrop.CORRECT, b.drop("s1", "star"))
        assertEquals(FormDrop.IGNORED, b.drop("s1", "heart")) // already filled
        assertEquals(listOf("moon", "heart"), b.trayPieces.map { it.id })
        b.drop("s2", "moon"); b.drop("s3", "heart")
        assertTrue(b.isComplete)
    }

    @Test
    fun logicPuzzleKeepsGivenCellsAndReusablePieces() {
        val pattern = BoardConfig(
            pieces = listOf(BoardPiece("star", shape = "star"), BoardPiece("moon", shape = "moon")),
            slots = listOf(BoardSlot("a", given = "star"), BoardSlot("b", given = "moon"), BoardSlot("c", accepts = listOf("star")), BoardSlot("d", accepts = listOf("moon"))),
            columns = 2, reusablePieces = true,
        )
        assertTrue(pattern.problems().isEmpty())
        val b = SlotBoardState(pattern)
        assertEquals(FormDrop.IGNORED, b.drop("a", "star")) // given cell
        assertEquals(FormDrop.CORRECT, b.drop("c", "star"))
        assertEquals(2, b.trayPieces.size) // pieces stay in the tray
        b.drop("d", "moon")
        assertTrue(b.isComplete)
    }

    @Test
    fun boardWithoutARightPieceIsNotPlayable() {
        val broken = crown.copy(slots = crown.slots + BoardSlot("s4", accepts = listOf("sun")))
        assertFalse(ActivityRegistry.isPlayable(activity("shape_matching", broken)))
        assertTrue(ActivityRegistry.isPlayable(activity("shape_matching", crown)))
        assertTrue(ActivityRegistry.isPlayable(activity("path_building", crown)))
    }

    // --- hidden object

    @Test
    fun hiddenObjectFindsTargetsAndCountsMisses() {
        val c = HiddenObjectConfig(listOf(HiddenTarget("key", x = 0.7f, y = 0.6f, r = 0.06f)))
        val s = HiddenObjectState(c)
        assertEquals(FormDrop.WRONG, s.tap(0.2f, 0.2f, 0.8f))
        assertEquals(FormDrop.CORRECT, s.tap(0.72f, 0.61f, 0.8f))
        assertEquals(FormDrop.IGNORED, s.tap(0.7f, 0.6f, 0.8f))
        assertTrue(s.isComplete)
        assertFalse(ActivityRegistry.isPlayable(activity("hidden_object", c))) // needs the picture
        assertTrue(ActivityRegistry.isPlayable(activity("hidden_object", c, imageUrl = "/k.jpg")))
    }

    @Test
    fun hiddenObjectInASceneIsImmersiveAndListsItsPropsAsGoals() {
        val scene = SceneConfig(
            layers = listOf(SceneLayer("/room_bg.jpg")),
            props = listOf(SceneProp("key", "/key.png", 0.6f, 0.7f, label = "Key"), SceneProp("hat", "/hat.png", 0.3f, 0.7f)),
        )
        val c = HiddenObjectConfig(listOf(HiddenTarget("key")), scene = scene)
        val a = activity("hidden_object", c) // no flat picture needed: the scene is the picture
        val game = ActivityRegistry.game("hidden_object")!!
        assertTrue(ActivityRegistry.isPlayable(a))
        assertTrue(game.isImmersive(a))
        assertEquals(listOf(ActivityGoal("key", "Key", "/key.png")), game.goals(a))
        // A target that isn't one of the scene's props can't be found.
        assertFalse(ActivityRegistry.isPlayable(activity("hidden_object", c.copy(targets = listOf(HiddenTarget("crown"))))))
        // Without a scene it's the flat-picture game, with no HUD goals pictures.
        val flat = activity("hidden_object", HiddenObjectConfig(listOf(HiddenTarget("key", "Key", 0.5f, 0.5f))), imageUrl = "/k.jpg")
        assertFalse(game.isImmersive(flat))
        assertEquals(listOf(ActivityGoal("key", "Key", null)), game.goals(flat))
    }

    // --- maze

    private val maze = MazeConfig(listOf("#####", "#S..#", "##.##", "#..G#", "#####"))

    @Test
    fun mazeMovesAroundWallsToTheGoal() {
        val m = MazeState(maze)
        assertEquals(MazeMove.BLOCKED, m.move(-1, 0))
        assertEquals(MazeMove.MOVED, m.move(0, 1))
        assertEquals(MazeMove.MOVED, m.move(1, 0))
        assertEquals(MazeMove.MOVED, m.move(1, 0))
        assertEquals(MazeMove.WON, m.move(0, 1))
        assertTrue(maze.problems().isEmpty())
    }

    @Test
    fun mazeWithoutAWayToTheGoalIsRejected() {
        val walled = MazeConfig(listOf("#####", "#S#G#", "#####"))
        assertTrue(walled.problems().any { "reached" in it })
        assertFalse(ActivityRegistry.isPlayable(activity("maze", walled)))
    }

    // --- coloring

    @Test
    fun coloringNeedsEveryRoseRed() {
        val c = ColoringConfig("#E53935", listOf("#E53935", "#FFFFFF", "#1E88E5"), listOf(ColorItem("r1"), ColorItem("r2")))
        val s = ColoringState(c)
        val red = parseHexColor("#E53935")!!
        assertEquals(FormDrop.WRONG, s.paint("r1", parseHexColor("#1E88E5")!!))
        assertEquals(FormDrop.CORRECT, s.paint("r1", red))
        assertFalse(s.isComplete)
        s.paint("r2", red)
        assertTrue(s.isComplete)
        assertTrue(ColoringConfig("#E53935", listOf("#FFFFFF", "#000000"), c.items).problems().isNotEmpty()) // red not in palette
    }

    // --- jigsaw

    @Test
    fun jigsawStartsShuffledAndSolvesBySwapping() {
        val j = JigsawState(2, 2, seed = 7)
        assertFalse(j.isSolved)
        // Put each place's tile home with swaps.
        for (place in 0 until 4) {
            val at = j.order.indexOf(place)
            if (at != place) j.swap(place, at)
        }
        assertTrue(j.isSolved)
    }

    // --- memory

    @Test
    fun memoryMatchesPairsAndFlagsMismatches() {
        val m = MemoryState(MemoryConfig(listOf(MemoryCard("cat", "🐱"), MemoryCard("hat", "🎩"))), seed = 3)
        val cat = m.deck.withIndex().filter { it.value == "cat" }.map { it.index }
        val hat = m.deck.indexOf("hat")
        assertEquals(MemoryFlip.FIRST, m.flip(cat[0]))
        assertEquals(MemoryFlip.MISMATCH, m.flip(hat))
        assertEquals(MemoryFlip.IGNORED, m.flip(cat[1])) // two cards already open
        m.hide()
        m.flip(cat[0]); assertEquals(MemoryFlip.MATCH, m.flip(cat[1]))
        val hats = m.deck.withIndex().filter { it.value == "hat" }.map { it.index }
        m.flip(hats[0]); m.flip(hats[1])
        assertTrue(m.isComplete)
    }

    // --- choice & counting

    @Test
    fun choiceAndCountingNeedARightAnswer() {
        assertTrue(ChoiceConfig("?", listOf(ChoiceOption("a", "A"), ChoiceOption("b", "B"))).problems().isNotEmpty())
        assertTrue(ActivityRegistry.isPlayable(activity("choice", ChoiceConfig("?", listOf(ChoiceOption("a", "A", correct = true), ChoiceOption("b", "B"))))))
        assertEquals(listOf(4, 5, 6), CountingConfig(count = 5).choices)
        assertTrue(CountingConfig(count = 5, options = listOf(1, 2)).problems().isNotEmpty())
        assertTrue(ActivityRegistry.isPlayable(activity("counting", CountingConfig(emoji = "🌹", count = 5))))
    }
}
