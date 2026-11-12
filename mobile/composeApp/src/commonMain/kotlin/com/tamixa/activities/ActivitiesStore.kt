package com.tamixa.activities

import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/**
 * On-device repository for Activities: tutorial progress, creations, badges and the parent settings.
 * Stored as one JSON value through [PreferencesPort] (DataStore on Android, NSUserDefaults on iOS), like the games.
 */
class ActivitiesStore(
    private val preferences: PreferencesPort,
    private val catalog: (String) -> CraftActivity? = ActivityCatalog::find,
    private val newId: () -> String = { randomId() },
) {
    private val _save = MutableStateFlow(ActivitiesSave())
    val save: StateFlow<ActivitiesSave> = _save.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): ActivitiesSave {
        mutex.withLock {
            if (!loaded) {
                _save.value = runCatching { ActivitiesSave.decode(preferences.getActivitiesData()) { catalog(it)?.steps?.size } }
                    .onFailure { TamixaLog.w(TAG, "load failed (${it::class.simpleName})", it) }
                    .getOrDefault(ActivitiesSave())
                loaded = true
            }
        }
        return _save.value
    }

    private suspend fun update(change: (ActivitiesSave) -> ActivitiesSave): ActivitiesSave {
        if (!loaded) load()
        return mutex.withLock {
            val updated = change(_save.value)
            _save.value = updated
            runCatching { preferences.setActivitiesData(ActivitiesSave.encode(updated)) }
                .onFailure { TamixaLog.w(TAG, "save failed (${it::class.simpleName})", it) }
            updated
        }
    }

    // ---------- Tutorial progress ----------

    /**
     * Opens the tutorial for [activityId]: resumes an unfinished run at its exact step, otherwise starts at step 1.
     * Returns the step to show.
     */
    suspend fun startOrResume(activityId: String, now: Long): TutorialProgress {
        val saved = update { s ->
            val existing = s.progress[activityId]
            val progress = if (existing != null && !existing.completed) {
                existing.copy(lastOpenedAt = now)
            } else {
                TutorialProgress(activityId, currentStep = 0, startedAt = now, lastOpenedAt = now)
            }
            s.copy(progress = s.progress + (activityId to progress))
        }
        return saved.progress.getValue(activityId)
    }

    /** Records the step on screen (after "I Did It!" or "Previous"), so closing the app resumes exactly here. */
    suspend fun setStep(activityId: String, step: Int, now: Long) {
        val count = catalog(activityId)?.steps?.size ?: return
        update { s ->
            val p = s.progress[activityId] ?: return@update s
            s.copy(progress = s.progress + (activityId to p.copy(currentStep = step.coerceIn(0, count - 1), lastOpenedAt = now)))
        }
    }

    /**
     * The child finished the last step: the craft is done and saved to My Creations right away, with its badge.
     * A photo is only ever asked for after this.
     */
    suspend fun complete(activityId: String, now: Long): Creation? {
        val activity = catalog(activityId) ?: return null
        var created: Creation? = null
        update { s ->
            val made = s.creations.count { it.activityId == activityId }
            val rotation = s.bonusRotation[activityId] ?: 0
            val creation = Creation(
                id = newId(),
                activityId = activityId,
                completedAt = now,
                badgeAwarded = activity.badge.id,
                bonusIdeaShown = if (activity.bonusIdeas.isNotEmpty()) rotation % activity.bonusIdeas.size else null,
                makerTipShown = if (s.settings.makerTipsEnabled && activity.makerTips.isNotEmpty()) made % activity.makerTips.size else null,
            )
            created = creation
            val progress = s.progress[activityId]?.copy(completed = true, lastOpenedAt = now)
                ?: TutorialProgress(activityId, activity.steps.size - 1, now, now, completed = true)
            s.copy(
                progress = s.progress + (activityId to progress),
                creations = (listOf(creation) + s.creations).take(ActivitiesSave.MAX_CREATIONS),
                badges = s.badges + activity.badge.id,
                bonusRotation = s.bonusRotation + (activityId to rotation + 1),
            )
        }
        return created
    }

    // ---------- Creations ----------

    suspend fun updateCreation(id: String, change: (Creation) -> Creation): Creation? {
        var result: Creation? = null
        update { s ->
            s.copy(creations = s.creations.map { c -> if (c.id == id) change(c).also { result = it } else c })
        }
        return result
    }

    /** Removes a creation; returns its photo URI so the caller can delete the file. */
    suspend fun deleteCreation(id: String): String? {
        val photo = _save.value.creation(id)?.photoUri
        update { s -> s.copy(creations = s.creations.filterNot { it.id == id }) }
        return photo
    }

    /** Parent control: forget every photo (creations and badges stay). Returns the photo URIs to delete. */
    suspend fun clearAllPhotos(): List<String> {
        val uris = _save.value.creations.mapNotNull { it.photoUri }
        update { s ->
            s.copy(creations = s.creations.map {
                it.copy(photoUri = null, observations = emptyList(), aiStatus = AiStatus.NotRequested, moderationStatus = ModerationStatus.NotChecked, photoLooksUnrelated = false)
            })
        }
        return uris
    }

    // ---------- Parent settings ----------

    suspend fun setUploadPermission(permission: UploadPermission) {
        update { it.copy(settings = it.settings.copy(uploadPermission = permission)) }
    }

    suspend fun setMakerTipsEnabled(enabled: Boolean) {
        update { it.copy(settings = it.settings.copy(makerTipsEnabled = enabled)) }
    }

    companion object {
        private const val TAG = "ActivitiesStore"
        private fun randomId(): String = List(16) { "abcdefghijklmnopqrstuvwxyz0123456789"[Random.nextInt(36)] }.joinToString("")
    }
}
