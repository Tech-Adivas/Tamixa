package com.tamixa.platform

import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaConstants
import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of PreferencesPort using NSUserDefaults.
 */
class NsUserDefaultsPreferences : PreferencesPort {

    private val defaults = NSUserDefaults.standardUserDefaults
    private val prefix = "tamixa_pref_"

    override suspend fun getUseSystemTheme(): Boolean =
        defaults.stringForKey("${prefix}use_system_theme") != "false"

    override suspend fun setUseSystemTheme(use: Boolean) {
        defaults.setObject(if (use) "true" else "false", forKey = "${prefix}use_system_theme")
        defaults.synchronize()
    }

    override suspend fun getDarkMode(): Boolean =
        defaults.boolForKey("${prefix}dark_mode")

    override suspend fun setDarkMode(enabled: Boolean) {
        defaults.setBool(enabled, forKey = "${prefix}dark_mode")
        defaults.synchronize()
    }

    override suspend fun getLanguageCode(): String =
        defaults.stringForKey("${prefix}language_code") ?: ""

    override suspend fun setLanguageCode(code: String) {
        defaults.setObject(code, forKey = "${prefix}language_code")
        defaults.synchronize()
    }

    override suspend fun getHasCompletedLanguageSelection(): Boolean =
        defaults.boolForKey("${prefix}has_completed_language_selection")

    override suspend fun setHasCompletedLanguageSelection(completed: Boolean) {
        defaults.setBool(completed, forKey = "${prefix}has_completed_language_selection")
        defaults.synchronize()
    }

    override suspend fun getPreferredVoiceProfile(): String =
        defaults.stringForKey("${prefix}preferred_voice_profile") ?: TamixaConstants.VOICE_PROFILE_DEFAULT

    override suspend fun setPreferredVoiceProfile(profile: String) {
        defaults.setObject(profile, forKey = "${prefix}preferred_voice_profile")
        defaults.synchronize()
    }

    override suspend fun getHasCompletedOnboarding(): Boolean =
        defaults.boolForKey("${prefix}has_completed_onboarding")

    override suspend fun setHasCompletedOnboarding(completed: Boolean) {
        defaults.setBool(completed, forKey = "${prefix}has_completed_onboarding")
        defaults.synchronize()
    }

    override suspend fun getPreferredThemes(): String =
        defaults.stringForKey("${prefix}preferred_themes") ?: ""

    override suspend fun setPreferredThemes(themes: String) {
        defaults.setObject(themes, forKey = "${prefix}preferred_themes")
        defaults.synchronize()
    }

    override suspend fun getBedtimeReminderEnabled(): Boolean =
        defaults.boolForKey("${prefix}bedtime_reminder_enabled")

    override suspend fun setBedtimeReminderEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = "${prefix}bedtime_reminder_enabled")
        defaults.synchronize()
    }

    override suspend fun getBedtimeReminderHour(): Int {
        val v = defaults.integerForKey("${prefix}bedtime_reminder_hour").toInt()
        return if (v != 0) v else 20
    }

    override suspend fun setBedtimeReminderHour(hour: Int) {
        defaults.setInteger(hour.coerceIn(0, 23).toLong(), forKey = "${prefix}bedtime_reminder_hour")
        defaults.synchronize()
    }

    override suspend fun getBedtimeReminderMinute(): Int =
        defaults.integerForKey("${prefix}bedtime_reminder_minute").toInt()

    override suspend fun setBedtimeReminderMinute(minute: Int) {
        defaults.setInteger(minute.coerceIn(0, 59).toLong(), forKey = "${prefix}bedtime_reminder_minute")
        defaults.synchronize()
    }

    override suspend fun getStoryArtPersonalizationOptIn(): Boolean =
        defaults.boolForKey("${prefix}story_art_personalization_opt_in")

    override suspend fun setStoryArtPersonalizationOptIn(optIn: Boolean) {
        defaults.setBool(optIn, forKey = "${prefix}story_art_personalization_opt_in")
        defaults.synchronize()
    }

    override suspend fun getVoiceAnswersEnabled(): Boolean {
        val key = "${prefix}voice_answers_enabled"
        return if (defaults.objectForKey(key) == null) false else defaults.boolForKey(key)
    }

    override suspend fun setVoiceAnswersEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = "${prefix}voice_answers_enabled")
        defaults.synchronize()
    }

    override suspend fun getThemeMode(): String =
        defaults.stringForKey("${prefix}theme_mode")?.trim().orEmpty()

    override suspend fun setThemeMode(key: String) {
        defaults.setObject(key, forKey = "${prefix}theme_mode")
        defaults.synchronize()
    }

    override suspend fun getStoryAgeBand(): String =
        defaults.stringForKey("${prefix}story_age_band")?.trim().orEmpty()

    override suspend fun setStoryAgeBand(key: String) {
        val k = "${prefix}story_age_band"
        val t = key.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey(k)
        } else {
            defaults.setObject(t, forKey = k)
        }
        defaults.synchronize()
    }

    override suspend fun getApiBaseUrlOverride(): String =
        defaults.stringForKey("${prefix}api_base_url_override")?.trim().orEmpty()

    override suspend fun setApiBaseUrlOverride(value: String) {
        val t = value.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey("${prefix}api_base_url_override")
        } else {
            defaults.setObject(t, forKey = "${prefix}api_base_url_override")
        }
        defaults.synchronize()
    }

    override suspend fun getSubscriptionWebUrlOverride(): String =
        defaults.stringForKey("${prefix}subscription_web_url_override")?.trim().orEmpty()

    override suspend fun setSubscriptionWebUrlOverride(value: String) {
        val t = value.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey("${prefix}subscription_web_url_override")
        } else {
            defaults.setObject(t, forKey = "${prefix}subscription_web_url_override")
        }
        defaults.synchronize()
    }

    override suspend fun getPendingProfileUpdate(): String =
        defaults.stringForKey("${prefix}pending_profile_update")?.trim().orEmpty()

    override suspend fun setPendingProfileUpdate(json: String) {
        val t = json.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey("${prefix}pending_profile_update")
        } else {
            defaults.setObject(t, forKey = "${prefix}pending_profile_update")
        }
        defaults.synchronize()
    }

    override suspend fun getPendingVoiceDeletes(): String =
        defaults.stringForKey("${prefix}pending_voice_deletes")?.trim().orEmpty()

    override suspend fun setPendingVoiceDeletes(value: String) {
        val t = value.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey("${prefix}pending_voice_deletes")
        } else {
            defaults.setObject(t, forKey = "${prefix}pending_voice_deletes")
        }
        defaults.synchronize()
    }

    override suspend fun getLifeSkillPreferredChildId(): Long? {
        val s = defaults.stringForKey("${prefix}life_skill_preferred_child_id")?.trim().orEmpty()
        if (s.isEmpty()) return null
        return s.toLongOrNull()
    }

    override suspend fun setLifeSkillPreferredChildId(id: Long?) {
        val key = "${prefix}life_skill_preferred_child_id"
        if (id == null || id <= 0L) {
            defaults.removeObjectForKey(key)
        } else {
            defaults.setObject(id.toString(), forKey = key)
        }
        defaults.synchronize()
    }

    override suspend fun getCrisisSafetyVaultText(): String =
        defaults.stringForKey("${prefix}crisis_safety_vault")?.trim().orEmpty()

    override suspend fun setCrisisSafetyVaultText(text: String) {
        val key = "${prefix}crisis_safety_vault"
        val t = text.trim()
        if (t.isEmpty()) {
            defaults.removeObjectForKey(key)
        } else {
            defaults.setObject(t, forKey = key)
        }
        defaults.synchronize()
    }

    override suspend fun getTangramProgress(): String =
        defaults.stringForKey("${prefix}tangram_progress").orEmpty()

    override suspend fun setTangramProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}tangram_progress")
        defaults.synchronize()
    }

    override suspend fun getMemoryMatchProgress(): String =
        defaults.stringForKey("${prefix}memory_match_progress").orEmpty()

    override suspend fun setMemoryMatchProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}memory_match_progress")
        defaults.synchronize()
    }

    override suspend fun getVowelMatchingProgress(): String =
        defaults.stringForKey("${prefix}vowel_matching_progress").orEmpty()

    override suspend fun setVowelMatchingProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}vowel_matching_progress")
        defaults.synchronize()
    }

    override suspend fun getTracingProgress(): String =
        defaults.stringForKey("${prefix}tracing_progress").orEmpty()

    override suspend fun setTracingProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}tracing_progress")
        defaults.synchronize()
    }

    override suspend fun getRhymeCatcherProgress(): String =
        defaults.stringForKey("${prefix}rhyme_catcher_progress").orEmpty()

    override suspend fun setRhymeCatcherProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}rhyme_catcher_progress")
        defaults.synchronize()
    }

    override suspend fun getPendingRewardEvents(): String =
        defaults.stringForKey("${prefix}pending_reward_events").orEmpty()

    override suspend fun setPendingRewardEvents(value: String) {
        defaults.setObject(value, forKey = "${prefix}pending_reward_events")
        defaults.synchronize()
    }

    override suspend fun getWordDetectiveProgress(): String =
        defaults.stringForKey("${prefix}word_detective_progress").orEmpty()

    override suspend fun setWordDetectiveProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}word_detective_progress")
        defaults.synchronize()
    }

    override suspend fun getAbacusProgress(): String =
        defaults.stringForKey("${prefix}abacus_progress").orEmpty()

    override suspend fun setAbacusProgress(value: String) {
        defaults.setObject(value, forKey = "${prefix}abacus_progress")
    }

    override suspend fun getActivitiesData(): String =
        defaults.stringForKey("${prefix}activities_data").orEmpty()

    override suspend fun setActivitiesData(value: String) {
        defaults.setObject(value, forKey = "${prefix}activities_data")
    }

    override suspend fun getDiscoveryData(): String =
        defaults.stringForKey("${prefix}do_you_know_data").orEmpty()

    override suspend fun setDiscoveryData(value: String) {
        defaults.setObject(value, forKey = "${prefix}do_you_know_data")
    }
}
