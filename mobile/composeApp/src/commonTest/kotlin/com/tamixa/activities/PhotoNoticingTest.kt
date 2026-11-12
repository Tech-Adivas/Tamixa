package com.tamixa.activities

import com.tamixa.activities.noticing.CraftNoticingRules
import com.tamixa.activities.noticing.CraftObservationResult
import com.tamixa.activities.noticing.PhotoRelation
import com.tamixa.activities.photo.CraftModerationService
import com.tamixa.activities.photo.CraftObservationService
import com.tamixa.activities.photo.CraftPhotoDevice
import com.tamixa.activities.photo.CraftPhotoQualityChecker
import com.tamixa.activities.photo.CreationPhotoFlow
import com.tamixa.activities.photo.LocalOnlyCraftPhotoUploader
import com.tamixa.activities.photo.LumaImage
import com.tamixa.activities.photo.NoOpFaceRedactor
import com.tamixa.activities.photo.NoticingOutcome
import com.tamixa.activities.photo.PhotoQuality
import com.tamixa.activities.photo.SavePhotoResult
import com.tamixa.activities.photo.UploadDecision
import com.tamixa.activities.photo.UploadedPhoto
import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Checkerboard: bright, varied, sharp edges — passes every local check. */
private fun goodImage() = LumaImage(64, 64, IntArray(64 * 64) { i -> if (((i % 64) / 8 + (i / 64) / 8) % 2 == 0) 40 else 220 })
private fun flatImage(value: Int) = LumaImage(64, 64, IntArray(64 * 64) { value })

private class FakeDevice(var image: LumaImage? = goodImage()) : CraftPhotoDevice {
    val files = mutableMapOf<String, ByteArray>()
    override suspend fun decodeLuma(bytes: ByteArray) = image
    override suspend fun stripMetadata(bytes: ByteArray) = bytes
    override suspend fun save(creationId: String, jpeg: ByteArray): String = "file://photos/$creationId-${files.size}".also { files[it] = jpeg }
    override suspend fun read(uri: String) = files[uri]
    override suspend fun delete(uri: String) { files.remove(uri) }
}

private class FakeObserver(var result: () -> CraftObservationResult) : CraftObservationService {
    var calls = 0
    override suspend fun analyzeCreation(activity: CraftActivity, photo: UploadedPhoto, languageCode: String): CraftObservationResult {
        calls++
        return result()
    }
}

class CreationPhotoFlowTest {
    private val photo = byteArrayOf(1, 2, 3)

    private suspend fun setup(
        permission: UploadPermission = UploadPermission.Always,
        observer: FakeObserver = FakeObserver { CraftObservationResult(0.9f, listOf(CraftObservation("two big green back legs", 0.95f), CraftObservation("orange spots", 0.9f))) },
        moderation: ModerationStatus = ModerationStatus.Safe,
        device: FakeDevice = FakeDevice(),
    ): Triple<ActivitiesStore, CreationPhotoFlow, Creation> {
        val store = ActivitiesStore(FakeTangramPreferences())
        store.setUploadPermission(permission)
        val creation = assertNotNull(store.complete("jumping-frog", now = 1))
        val flow = CreationPhotoFlow(
            store, device, NoOpFaceRedactor(), LocalOnlyCraftPhotoUploader(),
            object : CraftModerationService { override suspend fun moderate(photo: UploadedPhoto) = moderation },
            observer,
        )
        return Triple(store, flow, creation)
    }

    @Test
    fun photoIsSavedAndNoticedWithTwoVisibleObservations() = runTest {
        val (store, flow, creation) = setup()
        val saved = assertIs<SavePhotoResult.Saved>(flow.savePhoto(creation.id, photo))
        assertEquals(UploadDecision.Upload, saved.upload)
        val outcome = assertIs<NoticingOutcome.Noticed>(flow.notice(creation.id))
        assertEquals(2, outcome.observations.size)
        val stored = assertNotNull(store.save.value.creation(creation.id))
        assertNotNull(stored.photoUri)
        assertEquals(AiStatus.Completed, stored.aiStatus)
    }

    @Test
    fun unsureRelationIsAccepted() = runTest {
        val (_, flow, creation) = setup(observer = FakeObserver { CraftObservationResult(0.4f, listOf(CraftObservation("green paper shape", 0.8f))) })
        flow.savePhoto(creation.id, photo)
        assertIs<NoticingOutcome.Noticed>(flow.notice(creation.id))
    }

    @Test
    fun clearlyUnrelatedPhotoAsksGentlyAndKeepsTheCreation() = runTest {
        val (store, flow, creation) = setup(observer = FakeObserver { CraftObservationResult(0.1f, listOf(CraftObservation("a sofa", 0.9f))) })
        flow.savePhoto(creation.id, photo)
        assertEquals(NoticingOutcome.LooksUnrelated, flow.notice(creation.id))
        val stored = assertNotNull(store.save.value.creation(creation.id))
        assertTrue(stored.observations.isEmpty(), "nothing is said about an unrelated photo")
        assertEquals("badge-frog-maker", stored.badgeAwarded)
    }

    @Test
    fun aiFailureDoesNotBlockCompletion() = runTest {
        val (store, flow, creation) = setup(observer = FakeObserver { throw IllegalStateException("network down") })
        flow.savePhoto(creation.id, photo)
        assertEquals(NoticingOutcome.CouldNotLook, flow.notice(creation.id))
        val stored = assertNotNull(store.save.value.creation(creation.id))
        assertNotNull(stored.photoUri, "photo stays saved")
        assertEquals(AiStatus.Failed, stored.aiStatus)
        assertTrue("badge-frog-maker" in store.save.value.badges)
    }

    @Test
    fun parentUploadSettingDecidesWhetherNoticingRuns() = runTest {
        val never = setup(permission = UploadPermission.Never)
        val result = assertIs<SavePhotoResult.Saved>(never.second.savePhoto(never.third.id, photo))
        assertEquals(UploadDecision.NotAllowed, result.upload)
        assertEquals(AiStatus.Skipped, result.creation.aiStatus)
        assertEquals(NoticingOutcome.SavedWithoutLooking, NoticingOutcome.from(result.creation))

        val ask = setup(permission = UploadPermission.AskEveryTime)
        assertEquals(UploadDecision.AskParent, assertIs<SavePhotoResult.Saved>(ask.second.savePhoto(ask.third.id, photo)).upload)
        ask.second.skipNoticing(ask.third.id) // grown-up said "Not now"
        assertEquals(AiStatus.Skipped, ask.first.save.value.creation(ask.third.id)?.aiStatus)
    }

    @Test
    fun poorPhotoIsSentBackWithoutCallingTheAi() = runTest {
        val observer = FakeObserver { CraftObservationResult(0.9f, emptyList()) }
        val device = FakeDevice(image = flatImage(10))
        val (store, flow, creation) = setup(observer = observer, device = device)
        assertEquals(SavePhotoResult.TryAgain(PhotoQuality.TooDark), flow.savePhoto(creation.id, photo))
        assertNull(store.save.value.creation(creation.id)?.photoUri)
        assertTrue(device.files.isEmpty())
        assertEquals(0, observer.calls)
    }

    @Test
    fun flaggedPhotoGetsNeutralThanksAndNoFeedback() = runTest {
        val observer = FakeObserver { CraftObservationResult(0.9f, listOf(CraftObservation("legs", 0.9f))) }
        val (_, flow, creation) = setup(observer = observer, moderation = ModerationStatus.Flagged)
        flow.savePhoto(creation.id, photo)
        assertEquals(NoticingOutcome.ThanksForSharing, flow.notice(creation.id))
        assertEquals(0, observer.calls)
    }

    @Test
    fun deletingACreationRemovesItsPhotoFile() = runTest {
        val device = FakeDevice()
        val (store, flow, creation) = setup(device = device)
        flow.savePhoto(creation.id, photo)
        assertEquals(1, device.files.size)
        flow.deleteCreation(creation.id)
        assertTrue(device.files.isEmpty())
        assertNull(store.save.value.creation(creation.id))
    }
}

class CraftNoticingRulesTest {
    @Test
    fun relationThresholds() {
        assertEquals(PhotoRelation.Related, CraftNoticingRules.relation(0.7f))
        assertEquals(PhotoRelation.Unsure, CraftNoticingRules.relation(0.69f))
        assertEquals(PhotoRelation.Unsure, CraftNoticingRules.relation(0.25f))
        assertEquals(PhotoRelation.PossiblyUnrelated, CraftNoticingRules.relation(0.24f))
        assertTrue(CraftNoticingRules.acceptAsCraft(0.3f), "when uncertain, accept")
    }

    @Test
    fun atMostTwoVisibleObservationsAndNoJudgingOrPeople() {
        val safe = CraftNoticingRules.safeObservations(
            listOf(
                CraftObservation("three fins", 0.9f),
                CraftObservation("You folded this perfectly", 0.99f),
                CraftObservation("score 80%", 0.99f),
                CraftObservation("a child's face", 0.99f),
                CraftObservation("a pointed top.", 0.95f),
                CraftObservation("a red stripe", 0.92f),
                CraftObservation("maybe a window", 0.3f),
            ),
        )
        assertEquals(listOf("a pointed top", "a red stripe"), safe.map { it.feature })
    }

    @Test
    fun noTrustworthyObservationsMeansWhatACreation() {
        assertTrue(CraftNoticingRules.safeObservations(listOf(CraftObservation("blob", 0.2f))).isEmpty())
    }
}

class CraftPhotoQualityTest {
    @Test
    fun checks() {
        assertEquals(PhotoQuality.Ok, CraftPhotoQualityChecker.check(goodImage()))
        assertEquals(PhotoQuality.Invalid, CraftPhotoQualityChecker.check(null))
        assertEquals(PhotoQuality.Invalid, CraftPhotoQualityChecker.check(LumaImage(10, 10, IntArray(100) { 128 })))
        assertEquals(PhotoQuality.TooDark, CraftPhotoQualityChecker.check(flatImage(12)))
        assertEquals(PhotoQuality.NothingVisible, CraftPhotoQualityChecker.check(flatImage(180)))
        // Smooth left-to-right gradient: varied brightness but no edges at all → blurry.
        val gradient = LumaImage(64, 64, IntArray(64 * 64) { i -> 60 + (i % 64) * 2 })
        assertEquals(PhotoQuality.Blurry, CraftPhotoQualityChecker.check(gradient))
    }
}

class ActivityCatalogTest {
    @Test
    fun launchActivitiesAreCompleteAndWellFormed() {
        val all = ActivityCatalog.all
        assertEquals(
            listOf("jumping-frog", "paper-butterfly", "paper-rocket", "torn-paper-rainbow", "woven-sea-turtle", "cardboard-robot"),
            all.map { it.id },
        )
        all.forEach { a ->
            assertTrue(a.steps.size in 5..8, "${a.id}: 5–8 steps")
            assertEquals(a.steps.size, a.steps.map { it.id }.toSet().size, "${a.id}: unique step ids")
            assertEquals(ActivityMediaRegistry.clipName(a.id, 1), a.steps.first().clip)
            assertTrue(a.expectedFeatures.isNotEmpty() && a.bonusIdeas.isNotEmpty() && a.makerTips.isNotEmpty(), a.id)
            assertTrue(a.materials.isNotEmpty(), a.id)
            a.steps.forEach { step ->
                assertTrue(step.voiceLine.resolve("en").isNotBlank() && step.textInstruction.resolve("en").isNotBlank(), step.id)
                step.scene.shapes.forEach { shape ->
                    shape.to?.let { assertEquals(shape.points.size, it.size, "${step.id}: a moving shape keeps its point count") }
                }
            }
        }
        assertEquals("activity_jumping_frog_step_01", ActivityMediaRegistry.clipName("jumping-frog", 1))
    }

    @Test
    fun untranslatedTextFallsBackToEnglish() {
        val text = LocalizedText("Fold it", ta = null)
        assertEquals("Fold it", text.resolve("ta"))
        assertEquals("en", text.languageFor("ta"))
    }
}
