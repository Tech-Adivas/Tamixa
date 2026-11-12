package com.tamixa.activities

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where the photo-noticing step got to for one creation. AI is an optional extra: no status here blocks completion. */
@Serializable
enum class AiStatus { NotRequested, Processing, Completed, Failed, Skipped }

/** Result of the safety check that runs before any noticing. Details stay out of the child's UI. */
@Serializable
enum class ModerationStatus { NotChecked, Safe, Flagged, Unknown, Failed }

/** One visible detail the noticing service reported, e.g. "two big green back legs". */
@Serializable
data class CraftObservation(val feature: String, val confidence: Float)

/** A finished craft in My Creations. It exists as soon as the last step is done — photo or not. */
@Serializable
data class Creation(
    val id: String,
    val activityId: String,
    val completedAt: Long,
    /** file:// URI of the saved photo (metadata already stripped), or null. */
    val photoUri: String? = null,
    val badgeAwarded: String? = null,
    val observations: List<CraftObservation> = emptyList(),
    /** Index into the activity's maker tips, or null when none was shown. */
    val makerTipShown: Int? = null,
    /** Index into the activity's bonus ideas. */
    val bonusIdeaShown: Int? = null,
    val aiStatus: AiStatus = AiStatus.NotRequested,
    val moderationStatus: ModerationStatus = ModerationStatus.NotChecked,
    /** True when the child showed us something that did not look like this craft (they can try another photo). */
    val photoLooksUnrelated: Boolean = false,
)

/** A craft the child has started. Only [completed] = false ones are offered under "Continue Creating". */
@Serializable
data class TutorialProgress(
    val activityId: String,
    /** 0-based index of the step on screen. */
    val currentStep: Int,
    val startedAt: Long,
    val lastOpenedAt: Long,
    val completed: Boolean = false,
)

/** Parent choice for sending craft photos to the noticing service. */
@Serializable
enum class UploadPermission { Never, AskEveryTime, Always }

@Serializable
data class ActivitiesSettings(
    /** Default: a grown-up confirms each upload. */
    val uploadPermission: UploadPermission = UploadPermission.AskEveryTime,
    val makerTipsEnabled: Boolean = false,
)

/** Everything Activities keeps on the device. */
@Serializable
data class ActivitiesSave(
    val version: Int = 1,
    val progress: Map<String, TutorialProgress> = emptyMap(),
    /** Newest first. */
    val creations: List<Creation> = emptyList(),
    val badges: Set<String> = emptySet(),
    val settings: ActivitiesSettings = ActivitiesSettings(),
    /** Rotates bonus ideas so a child making the same craft again sees a new one. */
    val bonusRotation: Map<String, Int> = emptyMap(),
) {
    /** The most recently opened unfinished craft, for "Continue Creating". */
    val inProgress: TutorialProgress?
        get() = progress.values.filter { !it.completed }.maxByOrNull { it.lastOpenedAt }

    fun creation(id: String): Creation? = creations.firstOrNull { it.id == id }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun encode(save: ActivitiesSave): String = json.encodeToString(serializer(), save)

        /** Reads a save; anything broken is dropped instead of crashing, unknown activities are ignored. */
        fun decode(text: String, knownActivity: (String) -> Int?): ActivitiesSave {
            if (text.isBlank()) return ActivitiesSave()
            val raw = runCatching { json.decodeFromString(serializer(), text) }.getOrElse { return ActivitiesSave() }
            return raw.copy(
                progress = raw.progress.mapNotNull { (id, p) ->
                    val steps = knownActivity(id) ?: return@mapNotNull null
                    id to p.copy(currentStep = p.currentStep.coerceIn(0, (steps - 1).coerceAtLeast(0)))
                }.toMap(),
                // A run cut short by the app closing is not still "looking".
                creations = raw.creations.distinctBy { it.id }.take(MAX_CREATIONS)
                    .map { if (it.aiStatus == AiStatus.Processing) it.copy(aiStatus = AiStatus.Failed) else it },
            )
        }

        const val MAX_CREATIONS = 500
    }
}
