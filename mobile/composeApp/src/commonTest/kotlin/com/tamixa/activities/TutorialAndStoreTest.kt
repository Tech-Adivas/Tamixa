package com.tamixa.activities

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TutorialStateTest {

    @Test
    fun iDidItAdvancesOneStepAndFinishesAfterTheLast() {
        var s = TutorialState(stepCount = 3)
        assertEquals(1, s.stepNumber)
        s = s.iDidIt()
        assertEquals(2, s.stepNumber)
        s = s.iDidIt()
        assertTrue(s.isLast)
        assertFalse(s.finished)
        s = s.iDidIt()
        assertTrue(s.finished)
        assertEquals(s, s.iDidIt(), "nothing happens after finishing")
    }

    @Test
    fun tutorialNeverAdvancesWithoutITapIDidIt() {
        val start = TutorialState(stepCount = 7, currentStep = 2)
        // Clips ending, replays, pausing and hearing again must never move the step.
        var s = start
        repeat(20) { s = s.onClipLoopFinished() }
        s = s.replay().togglePause().togglePause().replay()
        assertEquals(start.currentStep, s.currentStep)
        assertFalse(s.finished)
        assertEquals(2, s.replayToken)
    }

    @Test
    fun previousGoesBackButNotBeforeTheFirstStep() {
        val s = TutorialState(stepCount = 5, currentStep = 1).previous()
        assertEquals(0, s.currentStep)
        assertEquals(s, s.previous())
    }

    @Test
    fun progressCountsTheStepOnScreen() {
        assertEquals(1f / 4, TutorialState(stepCount = 4).progress)
        assertEquals(1f, TutorialState(stepCount = 4, currentStep = 3).progress)
    }

    @Test
    fun resumeClampsAStaleStep() {
        assertEquals(6, TutorialState.resume(stepCount = 7, savedStep = 42).currentStep)
    }
}

class ActivitiesStoreTest {
    private val frog = "jumping-frog"
    private var ids = 0
    private fun store(prefs: FakeTangramPreferences) = ActivitiesStore(prefs, newId = { "c${++ids}" })

    @Test
    fun closingHalfwayResumesOnTheExactStep() = runTest {
        val prefs = FakeTangramPreferences()
        val first = store(prefs)
        assertEquals(0, first.startOrResume(frog, now = 1).currentStep)
        first.setStep(frog, 3, now = 2)

        // App closed: a new store reads the same storage.
        val reopened = store(prefs)
        reopened.load()
        val running = assertNotNull(reopened.save.value.inProgress)
        assertEquals(frog, running.activityId)
        assertEquals(3, running.currentStep)
        assertEquals(3, reopened.startOrResume(frog, now = 3).currentStep)
    }

    @Test
    fun completionSavesACreationWithBadgeAndNoPhoto() = runTest {
        val s = store(FakeTangramPreferences())
        s.startOrResume(frog, now = 1)
        val creation = assertNotNull(s.complete(frog, now = 10))
        val save = s.save.value
        assertEquals(listOf(creation), save.creations)
        assertNull(creation.photoUri)
        assertEquals("badge-frog-maker", creation.badgeAwarded)
        assertTrue("badge-frog-maker" in save.badges)
        assertEquals(AiStatus.NotRequested, creation.aiStatus)
        assertNull(save.inProgress, "a finished craft is no longer 'Continue Creating'")
        assertNotNull(creation.bonusIdeaShown)
    }

    @Test
    fun startingAgainAfterFinishingBeginsAtStepOne() = runTest {
        val s = store(FakeTangramPreferences())
        s.startOrResume(frog, now = 1)
        s.setStep(frog, 6, now = 2)
        s.complete(frog, now = 3)
        assertEquals(0, s.startOrResume(frog, now = 4).currentStep)
    }

    @Test
    fun makerTipIsOnlyPickedWhenEnabled() = runTest {
        val s = store(FakeTangramPreferences())
        assertNull(assertNotNull(s.complete(frog, now = 1)).makerTipShown)
        s.setMakerTipsEnabled(true)
        assertNotNull(assertNotNull(s.complete(frog, now = 2)).makerTipShown)
    }

    @Test
    fun bonusIdeasRotateBetweenCreations() = runTest {
        val s = store(FakeTangramPreferences())
        val a = assertNotNull(s.complete(frog, now = 1)).bonusIdeaShown
        val b = assertNotNull(s.complete(frog, now = 2)).bonusIdeaShown
        assertTrue(a != b)
    }

    @Test
    fun parentSettingsPersist() = runTest {
        val prefs = FakeTangramPreferences()
        val s = store(prefs)
        assertEquals(UploadPermission.AskEveryTime, s.load().settings.uploadPermission)
        s.setUploadPermission(UploadPermission.Never)
        assertEquals(UploadPermission.Never, store(prefs).load().settings.uploadPermission)
    }

    @Test
    fun brokenOrUnknownDataIsIgnoredAndStaleProcessingBecomesFailed() = runTest {
        val prefs = FakeTangramPreferences()
        prefs.activities = "not json"
        assertEquals(ActivitiesSave(), store(prefs).load())

        val save = ActivitiesSave(
            progress = mapOf("gone-activity" to TutorialProgress("gone-activity", 2, 1, 1)),
            creations = listOf(Creation("x", frog, 1, aiStatus = AiStatus.Processing)),
        )
        prefs.activities = ActivitiesSave.encode(save)
        val loaded = store(prefs).load()
        assertTrue(loaded.progress.isEmpty())
        assertEquals(AiStatus.Failed, loaded.creations.single().aiStatus)
    }
}
