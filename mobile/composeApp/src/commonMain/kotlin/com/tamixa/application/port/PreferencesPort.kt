package com.tamixa.application.port

/**
 * Platform-agnostic interface for persisting user preferences (e.g. dark mode, language).
 * Android: DataStore; iOS: UserDefaults/NSUserDefaults.
 */
interface PreferencesPort {

    /** When true, theme follows system day/night; when false, use [getDarkMode]. */
    suspend fun getUseSystemTheme(): Boolean

    suspend fun setUseSystemTheme(use: Boolean)

    suspend fun getDarkMode(): Boolean

    suspend fun setDarkMode(enabled: Boolean)

    suspend fun getLanguageCode(): String

    suspend fun setLanguageCode(code: String)

    suspend fun getHasCompletedLanguageSelection(): Boolean

    suspend fun setHasCompletedLanguageSelection(completed: Boolean)

    /** Preferred narration voice applied globally: "default", "calm", or "family". */
    suspend fun getPreferredVoiceProfile(): String

    suspend fun setPreferredVoiceProfile(profile: String)

    // --- Onboarding ---

    suspend fun getHasCompletedOnboarding(): Boolean

    suspend fun setHasCompletedOnboarding(completed: Boolean)

    /** Comma-separated preferred story themes (e.g. "Animals,Adventure,Friendship"). */
    suspend fun getPreferredThemes(): String

    suspend fun setPreferredThemes(themes: String)

    suspend fun getBedtimeReminderEnabled(): Boolean

    suspend fun setBedtimeReminderEnabled(enabled: Boolean)

    /** Hour (0–23) for bedtime reminder. Default 20 (8 PM). */
    suspend fun getBedtimeReminderHour(): Int

    suspend fun setBedtimeReminderHour(hour: Int)

    /** Minute (0–59) for bedtime reminder. */
    suspend fun getBedtimeReminderMinute(): Int

    suspend fun setBedtimeReminderMinute(minute: Int)

    /** Parent opt-in for future cautious story-art personalization (Phase 3). Default false. */
    suspend fun getStoryArtPersonalizationOptIn(): Boolean

    suspend fun setStoryArtPersonalizationOptIn(optIn: Boolean)

    /** Parent setting: children may answer interactive story questions by voice. Default true. */
    suspend fun getVoiceAnswersEnabled(): Boolean

    suspend fun setVoiceAnswersEnabled(enabled: Boolean)

    /** App visual theme key ([com.tamixa.ui.theme.TamixaThemeMode.storageKey]); empty when never chosen. */
    suspend fun getThemeMode(): String

    suspend fun setThemeMode(key: String)

    /** Library age filter: [com.tamixa.domain.AgeBand.key] (e.g. "7-8"), or empty for all ages. */
    suspend fun getStoryAgeBand(): String

    suspend fun setStoryAgeBand(key: String)

    // --- Runtime API / subscription URLs (staging, Railway, QA). Empty = build-time default. ---

    /** Overrides API base at next cold start. No trailing slash. */
    suspend fun getApiBaseUrlOverride(): String

    suspend fun setApiBaseUrlOverride(value: String)

    /** Full https URL for subscription management; applies after save via [com.tamixa.runtime.ServerEnvironmentCache]. */
    suspend fun getSubscriptionWebUrlOverride(): String

    suspend fun setSubscriptionWebUrlOverride(value: String)

    /**
     * Profile edit (nickname, display name) saved on the device first and not yet confirmed by the server,
     * as JSON. Empty when nothing is pending. Cleared once the server accepts it.
     */
    suspend fun getPendingProfileUpdate(): String

    suspend fun setPendingProfileUpdate(json: String)

    /**
     * Server-side voice deletes still to do (recording already deleted on the device), one entry per line:
     * "id:<voiceProfileId>" or "file:<recording file name>". Empty when nothing is pending.
     */
    suspend fun getPendingVoiceDeletes(): String

    suspend fun setPendingVoiceDeletes(value: String)

    /**
     * Profile → life-skill counters: which child id the parent last chose when multiple children exist.
     * Null clears storage (use first available child in UI).
     */
    suspend fun getLifeSkillPreferredChildId(): Long?

    suspend fun setLifeSkillPreferredChildId(id: Long?)

    /**
     * Optional local “safety vault” lines (police, bank RM, insurance TPA, etc.).
     * Stored on-device only (DataStore / NSUserDefaults); never sent to Tamixa servers by this API.
     */
    suspend fun getCrisisSafetyVaultText(): String

    suspend fun setCrisisSafetyVaultText(text: String)

    /** Tangram puzzle progress ([com.tamixa.game.tangram.TangramProgress.encode]); empty when none. On-device only. */
    suspend fun getTangramProgress(): String

    suspend fun setTangramProgress(value: String)

    /** Memory Match progress + sound setting ([com.tamixa.game.memory.MemoryMatchProgress.encode]); empty when none. On-device only. */
    suspend fun getMemoryMatchProgress(): String

    suspend fun setMemoryMatchProgress(value: String)

    /** Class 1 Tamil vowel matching game progress ([com.tamixa.school.VowelMatchingProgress.encode]); empty when none. On-device only. */
    suspend fun getVowelMatchingProgress(): String

    suspend fun setVowelMatchingProgress(value: String)

    /** Class 1 Tamil handwriting practice: completed letters ([com.tamixa.school.TracingProgress.encode]); empty when none. On-device only. */
    suspend fun getTracingProgress(): String

    suspend fun setTracingProgress(value: String)

    /** Rhymes Catcher progress per rhyme ID (JSON, [com.tamixa.game.rhymecatcher.RhymeCatcherProgress]); empty when none. On-device only. */
    suspend fun getRhymeCatcherProgress(): String

    suspend fun setRhymeCatcherProgress(value: String)

    /** Game completions not yet confirmed by the shared reward service (JSON list); empty when none. On-device only. */
    suspend fun getPendingRewardEvents(): String

    suspend fun setPendingRewardEvents(value: String)

    /** Word Detective: last chosen language ("en" / "ta") and progress / Discovery Album (JSON). On-device only. */
    suspend fun getWordDetectiveProgress(): String

    suspend fun setWordDetectiveProgress(value: String)

    /** Abacus Speed Maths: progress, records, daily challenges, settings and a paused level (JSON). On-device only. */
    suspend fun getAbacusProgress(): String

    suspend fun setAbacusProgress(value: String)

    /** Explore → Activities: tutorial progress, creations, badges and parent settings (JSON). On-device only. */
    suspend fun getActivitiesData(): String

    suspend fun setActivitiesData(value: String)

    /** "Do You Know?": per-profile daily assignment, history, reviews, queue and cached content (JSON). On-device only. */
    suspend fun getDiscoveryData(): String

    suspend fun setDiscoveryData(value: String)

    /**
     * General Knowledge → World quiz: best score per continent ([com.tamixa.world.WorldQuizProgress.encode]); empty when
     * none. On-device only. The defaults keep nothing, so a platform that has not added storage yet (iOS) still works.
     */
    suspend fun getWorldQuizProgress(): String = ""

    suspend fun setWorldQuizProgress(value: String) {}

    /**
     * Notes tab: the child's typed notes and whiteboard drawings ([com.tamixa.notes.NotesData.encode]); empty when none.
     * On-device only. The defaults keep nothing, so a platform that has not added storage yet (iOS) still works.
     */
    suspend fun getNotesData(): String = ""

    suspend fun setNotesData(value: String) {}
}
