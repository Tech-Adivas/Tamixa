package com.tamixa.activities.photo

import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.AiStatus
import com.tamixa.activities.CraftActivity
import com.tamixa.activities.CraftObservation
import com.tamixa.activities.Creation
import com.tamixa.activities.ModerationStatus
import com.tamixa.activities.UploadPermission
import com.tamixa.activities.noticing.CraftNoticingRules
import com.tamixa.activities.noticing.CraftObservationResult
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/*
 * Optional craft photo, in this order (each step is a replaceable interface; the UI only talks to [CreationPhotoFlow]):
 *
 *   photo captured → local quality check → face redaction → strip EXIF / location (re-encode)
 *   → save on device (creation already exists) → parent upload permission → upload → moderation → AI noticing
 *
 * AI is an extra: any failure leaves the creation and its photo saved.
 */

/** Device-side photo work (decode, re-encode without metadata, private file storage). */
interface CraftPhotoDevice {
    suspend fun decodeLuma(bytes: ByteArray): LumaImage?
    /** Re-encodes as JPEG, upright, without EXIF (so no GPS/location, device or time metadata). Null if unreadable. */
    suspend fun stripMetadata(bytes: ByteArray): ByteArray?
    /** Saves into app-private storage; returns a file:// URI. */
    suspend fun save(creationId: String, jpeg: ByteArray): String?
    suspend fun read(uri: String): ByteArray?
    suspend fun delete(uri: String)
}

/** Blurs faces before a photo is stored or sent. */
interface FaceRedactor {
    suspend fun redact(jpeg: ByteArray): ByteArray
}

/**
 * Placeholder: returns the photo unchanged.
 * TODO(privacy): plug in on-device face detection + blur (e.g. ML Kit face detection on Android, Vision on iOS)
 *  before enabling a production uploader. Guidance on the photo screen already asks for the craft on a table.
 */
class NoOpFaceRedactor : FaceRedactor {
    override suspend fun redact(jpeg: ByteArray): ByteArray = jpeg
}

/** A photo the backend accepted; [reference] is what moderation and noticing receive (never sent to analytics). */
data class UploadedPhoto(val reference: String, val bytes: ByteArray)

interface CraftPhotoUploader {
    suspend fun upload(creationId: String, jpeg: ByteArray): UploadedPhoto
}

interface CraftModerationService {
    suspend fun moderate(photo: UploadedPhoto): ModerationStatus
}

/**
 * Notices visible details in a craft photo. Must not grade, score or compare.
 * [languageCode] is the app language: observations come back in it (they are read to the child).
 */
interface CraftObservationService {
    suspend fun analyzeCreation(activity: CraftActivity, photo: UploadedPhoto, languageCode: String): CraftObservationResult
}

/**
 * Development uploader: nothing leaves the device.
 * TODO(backend): replace with an authenticated upload to the craft-photo endpoint (short retention, parent-deletable).
 */
class LocalOnlyCraftPhotoUploader : CraftPhotoUploader {
    override suspend fun upload(creationId: String, jpeg: ByteArray): UploadedPhoto = UploadedPhoto("local:$creationId", jpeg)
}

/** Development moderation: everything is safe. TODO(backend): call the image moderation service. */
class MockCraftModerationService : CraftModerationService {
    override suspend fun moderate(photo: UploadedPhoto): ModerationStatus = ModerationStatus.Safe
}

/**
 * Development noticing: a short pause ("Looking at your creation…") and two authored sample details per craft.
 * TODO(backend): replace with the vision model call; prompt with [CraftActivity.expectedFeatures] as context only.
 */
class MockCraftObservationService(private val thinkingMs: Long = 1_200) : CraftObservationService {
    override suspend fun analyzeCreation(activity: CraftActivity, photo: UploadedPhoto, languageCode: String): CraftObservationResult {
        delay(thinkingMs)
        val samples = when (activity.id) {
            "jumping-frog" -> listOf(t("two big green back legs", ta = "இரண்டு பெரிய பச்சைப் பின்னங்கால்கள்", hi = "दो बड़े हरे पिछले पैर", te = "రెండు పెద్ద ఆకుపచ్చ వెనక కాళ్ళు", kn = "ಎರಡು ದೊಡ್ಡ ಹಸಿರು ಹಿಂಗಾಲುಗಳು", ml = "രണ്ട് വലിയ പച്ച പിൻകാലുകൾ") to 0.95f, t("orange spots on the body", ta = "உடலில் ஆரஞ்சுப் புள்ளிகள்", hi = "शरीर पर नारंगी धब्बे", te = "శరీరం మీద నారింజ మచ్చలు", kn = "ದೇಹದ ಮೇಲೆ ಕಿತ್ತಳೆ ಚುಕ್ಕೆಗಳು", ml = "ശരീരത്തിൽ ഓറഞ്ച് പുള്ളികൾ") to 0.91f)
            "paper-butterfly" -> listOf(t("two wide colourful wings", ta = "இரண்டு அகலமான வண்ண இறக்கைகள்", hi = "दो चौड़े रंगीन पंख", te = "రెండు వెడల్పైన రంగురంగుల రెక్కలు", kn = "ಎರಡು ಅಗಲವಾದ ಬಣ್ಣಬಣ್ಣದ ರೆಕ್ಕೆಗಳು", ml = "രണ്ട് വീതിയുള്ള വർണ്ണച്ചിറകുകൾ") to 0.93f, t("a body down the middle", ta = "நடுவில் ஒரு உடல்", hi = "बीच में एक शरीर", te = "మధ్యలో ఒక శరీరం", kn = "ಮಧ್ಯದಲ್ಲಿ ಒಂದು ದೇಹ", ml = "നടുവിലൂടെ ഒരു ശരീരം") to 0.88f)
            "paper-rocket" -> listOf(t("a pointed top", ta = "கூர்மையான மேல் முனை", hi = "एक नुकीला सिरा", te = "మొనదేలిన పైభాగం", kn = "ಒಂದು ಚೂಪಾದ ತುದಿ", ml = "ഒരു കൂർത്ത മുകൾഭാഗം") to 0.94f, t("three fins at the bottom", ta = "அடியில் மூன்று துடுப்புகள்", hi = "नीचे तीन पंख", te = "కింద మూడు రెక్కలు", kn = "ಕೆಳಗೆ ಮೂರು ರೆಕ್ಕೆಗಳು", ml = "താഴെ മൂന്ന് ചിറകുകൾ") to 0.9f)
            "torn-paper-rainbow" -> listOf(t("curvy bands of colour", ta = "வளைந்த வண்ணப் பட்டைகள்", hi = "रंगों की घुमावदार पट्टियाँ", te = "వంపులు తిరిగిన రంగుల పట్టీలు", kn = "ಬಾಗಿದ ಬಣ್ಣದ ಪಟ್ಟೆಗಳು", ml = "വളഞ്ഞ നിറപ്പട്ടകൾ") to 0.92f, t("lots of torn paper pieces", ta = "நிறைய கிழித்த காகிதத் துண்டுகள்", hi = "फटे कागज़ के ढेर सारे टुकड़े", te = "చాలా చింపిన కాగితపు ముక్కలు", kn = "ಹರಿದ ಕಾಗದದ ತುಂಬಾ ಚೂರುಗಳು", ml = "ഒരുപാട് കീറിയ കടലാസ് കഷണങ്ങൾ") to 0.9f)
            "woven-sea-turtle" -> listOf(t("woven strips on the shell", ta = "ஓட்டில் பின்னிய பட்டைகள்", hi = "खोल पर बुनी हुई पट्टियाँ", te = "చిప్ప మీద అల్లిన పట్టీలు", kn = "ಚಿಪ್ಪಿನ ಮೇಲೆ ನೇಯ್ದ ಪಟ್ಟಿಗಳು", ml = "തോടിൽ നെയ്ത നാടകൾ") to 0.93f, t("four little flippers", ta = "நான்கு சின்னத் துடுப்புக் கால்கள்", hi = "चार छोटे फ़्लिपर", te = "నాలుగు చిన్న ఈత కాళ్ళు", kn = "ನಾಲ್ಕು ಪುಟ್ಟ ಈಜುರೆಕ್ಕೆಗಳು", ml = "നാല് കുഞ്ഞു തുഴക്കാലുകൾ") to 0.87f)
            "cardboard-robot" -> listOf(t("a big box body", ta = "ஒரு பெரிய பெட்டி உடல்", hi = "एक बड़ा डिब्बे जैसा शरीर", te = "ఒక పెద్ద పెట్టె శరీరం", kn = "ದೊಡ್ಡ ಪೆಟ್ಟಿಗೆಯ ದೇಹ", ml = "ഒരു വലിയ പെട്ടി ശരീരം") to 0.92f, t("round button eyes", ta = "வட்டமான பொத்தான் கண்கள்", hi = "गोल बटन जैसी आँखें", te = "గుండ్రని బొత్తం కళ్ళు", kn = "ದುಂಡಗಿನ ಗುಂಡಿ ಕಣ್ಣುಗಳು", ml = "ഉരുണ്ട ബട്ടൺ കണ്ണുകൾ") to 0.86f)
            else -> emptyList()
        }
        return CraftObservationResult(0.88f, samples.map { (f, c) -> CraftObservation(f.resolve(languageCode), c) })
    }

    private fun t(en: String, ta: String? = null, hi: String? = null, te: String? = null, kn: String? = null, ml: String? = null) =
        com.tamixa.activities.LocalizedText(en, ta, hi, te, kn, ml)
}

/** What the child sees after showing a photo. Derived from the saved [Creation], so it survives the app closing. */
sealed interface NoticingOutcome {
    /** Empty list → "What a creation!" (nothing trustworthy enough to say). */
    data class Noticed(val observations: List<CraftObservation>) : NoticingOutcome
    data object LooksUnrelated : NoticingOutcome
    /** No upload (parent setting / declined): the photo is saved with the creation. */
    data object SavedWithoutLooking : NoticingOutcome
    /** Moderation flagged or could not clear it: neutral thanks, no craft feedback. */
    data object ThanksForSharing : NoticingOutcome
    /** Network or service trouble. The creation is still saved. */
    data object CouldNotLook : NoticingOutcome
    data object Looking : NoticingOutcome

    companion object {
        fun from(creation: Creation): NoticingOutcome = when {
            creation.moderationStatus == ModerationStatus.Flagged -> ThanksForSharing
            creation.aiStatus == AiStatus.Processing -> Looking
            creation.aiStatus == AiStatus.Failed -> CouldNotLook
            creation.aiStatus == AiStatus.Skipped || creation.aiStatus == AiStatus.NotRequested -> SavedWithoutLooking
            creation.moderationStatus != ModerationStatus.Safe -> ThanksForSharing
            creation.photoLooksUnrelated -> LooksUnrelated
            else -> Noticed(creation.observations)
        }
    }
}

sealed interface SavePhotoResult {
    /** Obviously unusable photo: nothing saved, nothing sent; the child can try again or skip. */
    data class TryAgain(val quality: PhotoQuality) : SavePhotoResult
    data object CouldNotSave : SavePhotoResult
    data class Saved(val creation: Creation, val upload: UploadDecision) : SavePhotoResult
}

enum class UploadDecision { Upload, AskParent, NotAllowed }

/** Parent permission check, kept apart from the UI so a real consent service can replace the settings-based one. */
fun interface UploadPermissionPolicy {
    fun decide(permission: UploadPermission): UploadDecision
}

/**
 * Today: the parent's Activities setting decides.
 * TODO(consent): when account-level verifiable parental consent exists, require it here as well
 *  (e.g. "Always" only after consent is on record for this child profile).
 */
val SettingsUploadPermissionPolicy = UploadPermissionPolicy { permission ->
    when (permission) {
        UploadPermission.Never -> UploadDecision.NotAllowed
        UploadPermission.AskEveryTime -> UploadDecision.AskParent
        UploadPermission.Always -> UploadDecision.Upload
    }
}

/** The only entry point the photo / noticing screens use. */
class CreationPhotoFlow(
    private val store: ActivitiesStore,
    private val device: CraftPhotoDevice,
    private val faceRedactor: FaceRedactor,
    private val uploader: CraftPhotoUploader,
    private val moderation: CraftModerationService,
    private val observer: CraftObservationService,
    private val permissionPolicy: UploadPermissionPolicy = SettingsUploadPermissionPolicy,
    private val catalog: (String) -> CraftActivity? = com.tamixa.activities.ActivityCatalog::find,
    private val languageCode: () -> String = { com.tamixa.ui.strings.Strings.languageCode },
) {
    /** Steps 1–5: check, redact, strip metadata, save on the device. Decides whether noticing may run. */
    suspend fun savePhoto(creationId: String, bytes: ByteArray): SavePhotoResult {
        val quality = CraftPhotoQualityChecker.check(runCatching { device.decodeLuma(bytes) }.getOrNull())
        if (quality != PhotoQuality.Ok) return SavePhotoResult.TryAgain(quality)
        val clean = try {
            device.stripMetadata(faceRedactor.redact(bytes))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w(TAG, "photo prepare failed (${e::class.simpleName})", e)
            null
        } ?: return SavePhotoResult.TryAgain(PhotoQuality.Invalid)
        val uri = device.save(creationId, clean) ?: return SavePhotoResult.CouldNotSave
        val previous = store.save.value.creation(creationId)?.photoUri
        val decision = permissionPolicy.decide(store.save.value.settings.uploadPermission)
        val creation = store.updateCreation(creationId) {
            it.copy(
                photoUri = uri,
                observations = emptyList(),
                photoLooksUnrelated = false,
                moderationStatus = ModerationStatus.NotChecked,
                aiStatus = if (decision == UploadDecision.NotAllowed) AiStatus.Skipped else AiStatus.NotRequested,
            )
        } ?: run { device.delete(uri); return SavePhotoResult.CouldNotSave }
        if (previous != null && previous != uri) device.delete(previous)
        return SavePhotoResult.Saved(creation, decision)
    }

    /** A grown-up said no (or the gate was closed): keep the photo, skip noticing. */
    suspend fun skipNoticing(creationId: String) {
        store.updateCreation(creationId) { it.copy(aiStatus = AiStatus.Skipped) }
    }

    /** Steps 6–8: upload → moderation → noticing. Every failure ends in a saved creation. */
    suspend fun notice(creationId: String): NoticingOutcome {
        val creation = store.save.value.creation(creationId) ?: return NoticingOutcome.CouldNotLook
        val activity = catalog(creation.activityId) ?: return NoticingOutcome.CouldNotLook
        val uri = creation.photoUri ?: return NoticingOutcome.SavedWithoutLooking
        store.updateCreation(creationId) { it.copy(aiStatus = AiStatus.Processing) }
        val updated = try {
            val bytes = device.read(uri) ?: error("photo missing")
            val uploaded = uploader.upload(creationId, bytes)
            val safety = moderation.moderate(uploaded)
            if (safety != ModerationStatus.Safe) {
                store.updateCreation(creationId) { it.copy(moderationStatus = safety, aiStatus = AiStatus.Completed, observations = emptyList()) }
            } else {
                val result = observer.analyzeCreation(activity, uploaded, languageCode())
                val accepted = CraftNoticingRules.acceptAsCraft(result.relatedConfidence)
                store.updateCreation(creationId) {
                    it.copy(
                        moderationStatus = ModerationStatus.Safe,
                        aiStatus = AiStatus.Completed,
                        photoLooksUnrelated = !accepted,
                        observations = if (accepted) CraftNoticingRules.safeObservations(result.observations) else emptyList(),
                    )
                }
            }
        } catch (e: CancellationException) {
            store.updateCreation(creationId) { it.copy(aiStatus = AiStatus.Failed) }
            throw e
        } catch (e: Exception) {
            TamixaLog.w(TAG, "noticing failed (${e::class.simpleName})", e)
            store.updateCreation(creationId) { it.copy(aiStatus = AiStatus.Failed) }
        }
        return updated?.let(NoticingOutcome::from) ?: NoticingOutcome.CouldNotLook
    }

    /** Deletes a creation and its photo file. */
    suspend fun deleteCreation(creationId: String) {
        store.deleteCreation(creationId)?.let { device.delete(it) }
    }

    /** Parent control: delete every craft photo from the device. */
    suspend fun deleteAllPhotos() {
        store.clearAllPhotos().forEach { device.delete(it) }
    }

    private companion object {
        const val TAG = "CreationPhotoFlow"
    }
}
