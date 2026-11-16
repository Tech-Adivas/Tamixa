package com.tamixa.game.tangram

import com.tamixa.application.port.PreferencesPort

/** In-memory [PreferencesPort]; only the puzzle-game values (Tangram, Memory Match) are stored, everything else returns defaults. */
class FakeTangramPreferences : PreferencesPort {
    var tangram: String = ""

    override suspend fun getTangramProgress(): String = tangram
    override suspend fun setTangramProgress(value: String) { tangram = value }

    var memoryMatch: String = ""
    override suspend fun getMemoryMatchProgress(): String = memoryMatch
    override suspend fun setMemoryMatchProgress(value: String) { memoryMatch = value }

    var vowelMatching: String = ""
    override suspend fun getVowelMatchingProgress(): String = vowelMatching
    override suspend fun setVowelMatchingProgress(value: String) { vowelMatching = value }

    var tracing: String = ""
    override suspend fun getTracingProgress(): String = tracing
    override suspend fun setTracingProgress(value: String) { tracing = value }

    var rhymeCatcher: String = ""
    override suspend fun getRhymeCatcherProgress(): String = rhymeCatcher
    override suspend fun setRhymeCatcherProgress(value: String) { rhymeCatcher = value }

    var pendingRewards: String = ""
    override suspend fun getPendingRewardEvents(): String = pendingRewards
    override suspend fun setPendingRewardEvents(value: String) { pendingRewards = value }

    var wordDetective: String = ""
    override suspend fun getWordDetectiveProgress(): String = wordDetective
    override suspend fun setWordDetectiveProgress(value: String) { wordDetective = value }

    var abacus: String = ""
    override suspend fun getAbacusProgress(): String = abacus
    override suspend fun setAbacusProgress(value: String) { abacus = value }

    var activities: String = ""
    override suspend fun getActivitiesData(): String = activities
    override suspend fun setActivitiesData(value: String) { activities = value }

    var discovery: String = ""
    override suspend fun getDiscoveryData(): String = discovery
    override suspend fun setDiscoveryData(value: String) { discovery = value }

    override suspend fun getUseSystemTheme(): Boolean = false
    override suspend fun setUseSystemTheme(use: Boolean) {}
    override suspend fun getDarkMode(): Boolean = false
    override suspend fun setDarkMode(enabled: Boolean) {}
    override suspend fun getLanguageCode(): String = ""
    override suspend fun setLanguageCode(code: String) {}
    override suspend fun getHasCompletedLanguageSelection(): Boolean = false
    override suspend fun setHasCompletedLanguageSelection(completed: Boolean) {}
    override suspend fun getPreferredVoiceProfile(): String = ""
    override suspend fun setPreferredVoiceProfile(profile: String) {}
    override suspend fun getHasCompletedOnboarding(): Boolean = false
    override suspend fun setHasCompletedOnboarding(completed: Boolean) {}
    override suspend fun getPreferredThemes(): String = ""
    override suspend fun setPreferredThemes(themes: String) {}
    override suspend fun getBedtimeReminderEnabled(): Boolean = false
    override suspend fun setBedtimeReminderEnabled(enabled: Boolean) {}
    override suspend fun getBedtimeReminderHour(): Int = 0
    override suspend fun setBedtimeReminderHour(hour: Int) {}
    override suspend fun getBedtimeReminderMinute(): Int = 0
    override suspend fun setBedtimeReminderMinute(minute: Int) {}
    override suspend fun getStoryArtPersonalizationOptIn(): Boolean = false
    override suspend fun setStoryArtPersonalizationOptIn(optIn: Boolean) {}
    override suspend fun getVoiceAnswersEnabled(): Boolean = false
    override suspend fun setVoiceAnswersEnabled(enabled: Boolean) {}
    override suspend fun getThemeMode(): String = ""
    override suspend fun setThemeMode(key: String) {}
    override suspend fun getStoryAgeBand(): String = ""
    override suspend fun setStoryAgeBand(key: String) {}
    override suspend fun getApiBaseUrlOverride(): String = ""
    override suspend fun setApiBaseUrlOverride(value: String) {}
    override suspend fun getSubscriptionWebUrlOverride(): String = ""
    override suspend fun setSubscriptionWebUrlOverride(value: String) {}
    override suspend fun getPendingProfileUpdate(): String = ""
    override suspend fun setPendingProfileUpdate(json: String) {}
    override suspend fun getPendingVoiceDeletes(): String = ""
    override suspend fun setPendingVoiceDeletes(value: String) {}
    override suspend fun getLifeSkillPreferredChildId(): Long? = null
    override suspend fun setLifeSkillPreferredChildId(id: Long?) {}
    override suspend fun getCrisisSafetyVaultText(): String = ""
    override suspend fun setCrisisSafetyVaultText(text: String) {}
}
