package com.tamixa.ui.edu

import com.tamixa.network.NarrativeSceneVisual
import com.tamixa.ui.components.activeNarrativeScene
import com.tamixa.ui.components.narrativeShotProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Picture-book scenes: several pictures follow the narration, each with one slow camera move. */
class InteractivePictureBookTest {

    private val resolve: (String) -> String? = { "https://api/$it" }

    @Test
    fun picturesFollowTheNarrationInOrderWithAlternatingMoves() {
        val seg = InteractiveSegment(
            audioUrl = "",
            pictures = listOf(
                ScenePicture("c.jpg", at = 0.7f),
                ScenePicture("a.jpg", at = 0.1f), // the first picture always starts at 0
                ScenePicture("b.jpg", at = 0.35f, motion = PictureMotion.PULL_OUT),
            ),
        )
        val shots = seg.pictureBookShots(resolve)!!
        assertEquals(listOf("https://api/a.jpg", "https://api/b.jpg", "https://api/c.jpg"), shots.map { it.illustrationUrl })
        assertEquals(listOf(0f, 0.35f, 0.7f), shots.map { it.startProgress })
        // Named motion kept; others alternate so two pictures in a row never move the same way.
        assertEquals(listOf(PictureMotion.PUSH_IN, PictureMotion.PULL_OUT, PictureMotion.PULL_OUT), shots.map { it.movement })
    }

    @Test
    fun aSinglePictureIsShownForTheWholeSceneWithoutAZoomJump() {
        val shots = InteractiveSegment(audioUrl = "", imageUrl = "one.jpg").pictureBookShots(resolve)!!
        assertEquals(1, shots.size)
        assertEquals(PictureMotion.PUSH_IN, shots.single().movement)
    }

    @Test
    fun aPictureWithAClipCarriesItsResolvedVideoUrl() {
        val seg = InteractiveSegment(
            audioUrl = "",
            pictures = listOf(
                ScenePicture("a.jpg", at = 0f, videoUrl = "a_clip.mp4"),
                ScenePicture("b.jpg", at = 0.5f, videoUrl = " "),
            ),
        )
        val shots = seg.pictureBookShots(resolve)!!
        assertEquals(listOf("https://api/a_clip.mp4", null), shots.map { it.videoUrl })
    }

    @Test
    fun clipSpeedStretchesTheClipOverThePicturesNarration() {
        val shots = listOf(
            NarrativeSceneVisual(sceneIndex = 0, startProgress = 0f),
            NarrativeSceneVisual(sceneIndex = 1, startProgress = 0.25f),
        )
        assertEquals(0.25f, com.tamixa.ui.components.shotLengthFraction(shots[0], shots))
        assertEquals(0.75f, com.tamixa.ui.components.shotLengthFraction(shots[1], shots))
        // 40 s scene: first picture 10 s → an 8 s clip runs at 0.8x.
        assertEquals(0.8f, com.tamixa.ui.components.sceneClipSpeed(0.25f, 1f / 40f), 0.001f)
        // Long picture: never slower than half speed. Short picture: never faster than normal.
        assertEquals(0.5f, com.tamixa.ui.components.sceneClipSpeed(0.75f, 1f / 40f), 0.001f)
        assertEquals(1f, com.tamixa.ui.components.sceneClipSpeed(0.1f, 1f / 40f), 0.001f)
    }

    @Test
    fun noPictureKeepsTheCover() {
        assertNull(InteractiveSegment(audioUrl = "").pictureBookShots(resolve))
    }

    @Test
    fun theCameraMoveIsPacedByTheNarration() {
        val shots = listOf(
            NarrativeSceneVisual(sceneIndex = 0, startProgress = 0f, illustrationUrl = "a"),
            NarrativeSceneVisual(sceneIndex = 1, startProgress = 0.4f, illustrationUrl = "b"),
        )
        assertEquals(0.5f, narrativeShotProgress(0.2f, shots[0], shots), 0.001f)
        assertEquals(1f, narrativeShotProgress(0.9f, shots[0], shots)) // fading out: move finished
        assertEquals(0.5f, narrativeShotProgress(0.7f, shots[1], shots), 0.001f) // last shot runs to the end
        assertEquals("b", activeNarrativeScene(0.5f, shots)?.illustrationUrl)
    }
}
