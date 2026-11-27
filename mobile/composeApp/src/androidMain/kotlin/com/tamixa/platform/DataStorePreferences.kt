package com.tamixa.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaConstants
import kotlinx.coroutines.flow.first

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tamixa_preferences")

class DataStorePreferences(private val context: Context) : PreferencesPort {

    override suspend fun getUseSystemTheme(): Boolean {
        return context.dataStore.data.first()[USE_SYSTEM_THEME_KEY] ?: true
    }

    override suspend fun setUseSystemTheme(use: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[USE_SYSTEM_THEME_KEY] = use
        }
    }

    override suspend fun getDarkMode(): Boolean {
        return context.dataStore.data.first()[DARK_MODE_KEY] ?: false
    }

    override suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DARK_MODE_KEY] = enabled
        }
    }

    override suspend fun getLanguageCode(): String {
        return context.dataStore.data.first()[LANGUAGE_CODE_KEY] ?: ""
    }

    override suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[LANGUAGE_CODE_KEY] = code
        }
    }

    override suspend fun getHasCompletedLanguageSelection(): Boolean {
        return context.dataStore.data.first()[HAS_COMPLETED_LANGUAGE_SELECTION_KEY] ?: false
    }

    override suspend fun setHasCompletedLanguageSelection(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HAS_COMPLETED_LANGUAGE_SELECTION_KEY] = completed
        }
    }

    override suspend fun getPreferredVoiceProfile(): String {
        return context.dataStore.data.first()[PREFERRED_VOICE_PROFILE_KEY] ?: TamixaConstants.VOICE_PROFILE_DEFAULT
    }

    override suspend fun setPreferredVoiceProfile(profile: String) {
        context.dataStore.edit { prefs ->
            prefs[PREFERRED_VOICE_PROFILE_KEY] = profile
        }
    }

    override suspend fun getHasCompletedOnboarding(): Boolean {
        return context.dataStore.data.first()[HAS_COMPLETED_ONBOARDING_KEY] ?: false
    }

    override suspend fun setHasCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[HAS_COMPLETED_ONBOARDING_KEY] = completed
        }
    }

    override suspend fun getPreferredThemes(): String {
        return context.dataStore.data.first()[PREFERRED_THEMES_KEY] ?: ""
    }

    override suspend fun setPreferredThemes(themes: String) {
        context.dataStore.edit { prefs ->
            prefs[PREFERRED_THEMES_KEY] = themes
        }
    }

    override suspend fun getBedtimeReminderEnabled(): Boolean {
        return context.dataStore.data.first()[BEDTIME_REMINDER_ENABLED_KEY] ?: false
    }

    override suspend fun setBedtimeReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[BEDTIME_REMINDER_ENABLED_KEY] = enabled
        }
    }

    override suspend fun getBedtimeReminderHour(): Int {
        return context.dataStore.data.first()[BEDTIME_REMINDER_HOUR_KEY] ?: 20
    }

    override suspend fun setBedtimeReminderHour(hour: Int) {
        context.dataStore.edit { prefs ->
            prefs[BEDTIME_REMINDER_HOUR_KEY] = hour.coerceIn(0, 23)
        }
    }

    override suspend fun getBedtimeReminderMinute(): Int {
        return context.dataStore.data.first()[BEDTIME_REMINDER_MINUTE_KEY] ?: 0
    }

    override suspend fun setBedtimeReminderMinute(minute: Int) {
        context.dataStore.edit { prefs ->
            prefs[BEDTIME_REMINDER_MINUTE_KEY] = minute.coerceIn(0, 59)
        }
    }

    override suspend fun getStoryArtPersonalizationOptIn(): Boolean =
        context.dataStore.data.first()[STORY_ART_PERSONALIZATION_OPT_IN_KEY] ?: false

    override suspend fun setStoryArtPersonalizationOptIn(optIn: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[STORY_ART_PERSONALIZATION_OPT_IN_KEY] = optIn
        }
    }

    override suspend fun getVoiceAnswersEnabled(): Boolean =
        context.dataStore.data.first()[VOICE_ANSWERS_ENABLED_KEY] ?: false

    override suspend fun setVoiceAnswersEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[VOICE_ANSWERS_ENABLED_KEY] = enabled
        }
    }

    override suspend fun getThemeMode(): String =
        context.dataStore.data.first()[THEME_MODE_KEY]?.trim().orEmpty()

    override suspend fun setThemeMode(key: String) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = key
        }
    }

    override suspend fun getStoryAgeBand(): String =
        context.dataStore.data.first()[STORY_AGE_BAND_KEY]?.trim().orEmpty()

    override suspend fun setStoryAgeBand(key: String) {
        context.dataStore.edit { prefs ->
            val t = key.trim()
            if (t.isEmpty()) prefs.remove(STORY_AGE_BAND_KEY) else prefs[STORY_AGE_BAND_KEY] = t
        }
    }

    override suspend fun getApiBaseUrlOverride(): String =
        context.dataStore.data.first()[API_BASE_URL_OVERRIDE_KEY]?.trim().orEmpty()

    override suspend fun setApiBaseUrlOverride(value: String) {
        context.dataStore.edit { prefs ->
            val t = value.trim()
            if (t.isEmpty()) prefs.remove(API_BASE_URL_OVERRIDE_KEY) else prefs[API_BASE_URL_OVERRIDE_KEY] = t
        }
    }

    override suspend fun getSubscriptionWebUrlOverride(): String =
        context.dataStore.data.first()[SUBSCRIPTION_WEB_URL_OVERRIDE_KEY]?.trim().orEmpty()

    override suspend fun setSubscriptionWebUrlOverride(value: String) {
        context.dataStore.edit { prefs ->
            val t = value.trim()
            if (t.isEmpty()) prefs.remove(SUBSCRIPTION_WEB_URL_OVERRIDE_KEY)
            else prefs[SUBSCRIPTION_WEB_URL_OVERRIDE_KEY] = t
        }
    }

    override suspend fun getPendingProfileUpdate(): String =
        context.dataStore.data.first()[PENDING_PROFILE_UPDATE_KEY]?.trim().orEmpty()

    override suspend fun setPendingProfileUpdate(json: String) {
        context.dataStore.edit { prefs ->
            val t = json.trim()
            if (t.isEmpty()) prefs.remove(PENDING_PROFILE_UPDATE_KEY) else prefs[PENDING_PROFILE_UPDATE_KEY] = t
        }
    }

    override suspend fun getPendingVoiceDeletes(): String =
        context.dataStore.data.first()[PENDING_VOICE_DELETES_KEY]?.trim().orEmpty()

    override suspend fun setPendingVoiceDeletes(value: String) {
        context.dataStore.edit { prefs ->
            val t = value.trim()
            if (t.isEmpty()) prefs.remove(PENDING_VOICE_DELETES_KEY) else prefs[PENDING_VOICE_DELETES_KEY] = t
        }
    }

    override suspend fun getLifeSkillPreferredChildId(): Long? {
        val s = context.dataStore.data.first()[LIFE_SKILL_PREFERRED_CHILD_ID_KEY]?.trim().orEmpty()
        if (s.isEmpty()) return null
        return s.toLongOrNull()
    }

    override suspend fun setLifeSkillPreferredChildId(id: Long?) {
        context.dataStore.edit { prefs ->
            if (id == null || id <= 0L) prefs.remove(LIFE_SKILL_PREFERRED_CHILD_ID_KEY)
            else prefs[LIFE_SKILL_PREFERRED_CHILD_ID_KEY] = id.toString()
        }
    }

    override suspend fun getCrisisSafetyVaultText(): String =
        context.dataStore.data.first()[CRISIS_SAFETY_VAULT_KEY]?.trim().orEmpty()

    override suspend fun setCrisisSafetyVaultText(text: String) {
        context.dataStore.edit { prefs ->
            val t = text.trim()
            if (t.isEmpty()) prefs.remove(CRISIS_SAFETY_VAULT_KEY) else prefs[CRISIS_SAFETY_VAULT_KEY] = t
        }
    }

    override suspend fun getTangramProgress(): String =
        context.dataStore.data.first()[TANGRAM_PROGRESS_KEY].orEmpty()

    override suspend fun setTangramProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[TANGRAM_PROGRESS_KEY] = value }
    }

    override suspend fun getMemoryMatchProgress(): String =
        context.dataStore.data.first()[MEMORY_MATCH_PROGRESS_KEY].orEmpty()

    override suspend fun setMemoryMatchProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[MEMORY_MATCH_PROGRESS_KEY] = value }
    }

    override suspend fun getVowelMatchingProgress(): String =
        context.dataStore.data.first()[VOWEL_MATCHING_PROGRESS_KEY].orEmpty()

    override suspend fun setVowelMatchingProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[VOWEL_MATCHING_PROGRESS_KEY] = value }
    }

    override suspend fun getTracingProgress(): String =
        context.dataStore.data.first()[TRACING_PROGRESS_KEY].orEmpty()

    override suspend fun setTracingProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[TRACING_PROGRESS_KEY] = value }
    }

    override suspend fun getRhymeCatcherProgress(): String =
        context.dataStore.data.first()[RHYME_CATCHER_PROGRESS_KEY].orEmpty()

    override suspend fun setRhymeCatcherProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[RHYME_CATCHER_PROGRESS_KEY] = value }
    }

    override suspend fun getPendingRewardEvents(): String =
        context.dataStore.data.first()[PENDING_REWARD_EVENTS_KEY].orEmpty()

    override suspend fun setPendingRewardEvents(value: String) {
        context.dataStore.edit { prefs -> prefs[PENDING_REWARD_EVENTS_KEY] = value }
    }

    override suspend fun getWordDetectiveProgress(): String =
        context.dataStore.data.first()[WORD_DETECTIVE_PROGRESS_KEY].orEmpty()

    override suspend fun setWordDetectiveProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[WORD_DETECTIVE_PROGRESS_KEY] = value }
    }

    override suspend fun getAbacusProgress(): String =
        context.dataStore.data.first()[ABACUS_PROGRESS_KEY].orEmpty()

    override suspend fun setAbacusProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[ABACUS_PROGRESS_KEY] = value }
    }

    override suspend fun getActivitiesData(): String =
        context.dataStore.data.first()[ACTIVITIES_DATA_KEY].orEmpty()

    override suspend fun setActivitiesData(value: String) {
        context.dataStore.edit { prefs -> prefs[ACTIVITIES_DATA_KEY] = value }
    }

    override suspend fun getDiscoveryData(): String =
        context.dataStore.data.first()[DISCOVERY_DATA_KEY].orEmpty()

    override suspend fun setDiscoveryData(value: String) {
        context.dataStore.edit { prefs -> prefs[DISCOVERY_DATA_KEY] = value }
    }

    override suspend fun getWorldQuizProgress(): String =
        context.dataStore.data.first()[WORLD_QUIZ_PROGRESS_KEY].orEmpty()

    override suspend fun setWorldQuizProgress(value: String) {
        context.dataStore.edit { prefs -> prefs[WORLD_QUIZ_PROGRESS_KEY] = value }
    }

    override suspend fun getNotesData(): String =
        context.dataStore.data.first()[NOTES_DATA_KEY].orEmpty()

    override suspend fun setNotesData(value: String) {
        context.dataStore.edit { prefs -> prefs[NOTES_DATA_KEY] = value }
    }

    companion object {
        private val NOTES_DATA_KEY = stringPreferencesKey("notes_data")
        private val WORLD_QUIZ_PROGRESS_KEY = stringPreferencesKey("world_quiz_progress")
        private val DISCOVERY_DATA_KEY = stringPreferencesKey("do_you_know_data")
        private val ACTIVITIES_DATA_KEY = stringPreferencesKey("activities_data")
        private val ABACUS_PROGRESS_KEY = stringPreferencesKey("abacus_progress")
        private val TANGRAM_PROGRESS_KEY = stringPreferencesKey("tangram_progress")
        private val MEMORY_MATCH_PROGRESS_KEY = stringPreferencesKey("memory_match_progress")
        private val VOWEL_MATCHING_PROGRESS_KEY = stringPreferencesKey("vowel_matching_progress")
        private val TRACING_PROGRESS_KEY = stringPreferencesKey("tracing_progress")
        private val RHYME_CATCHER_PROGRESS_KEY = stringPreferencesKey("rhyme_catcher_progress")
        private val PENDING_REWARD_EVENTS_KEY = stringPreferencesKey("pending_reward_events")
        private val WORD_DETECTIVE_PROGRESS_KEY = stringPreferencesKey("word_detective_progress")
        private val USE_SYSTEM_THEME_KEY = booleanPreferencesKey("use_system_theme")
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val VOICE_ANSWERS_ENABLED_KEY = booleanPreferencesKey("voice_answers_enabled")
        private val STORY_AGE_BAND_KEY = stringPreferencesKey("story_age_band")
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val LANGUAGE_CODE_KEY = stringPreferencesKey("language_code")
        private val HAS_COMPLETED_LANGUAGE_SELECTION_KEY = booleanPreferencesKey("has_completed_language_selection")
        private val PREFERRED_VOICE_PROFILE_KEY = stringPreferencesKey("preferred_voice_profile")
        private val HAS_COMPLETED_ONBOARDING_KEY = booleanPreferencesKey("has_completed_onboarding")
        private val PREFERRED_THEMES_KEY = stringPreferencesKey("preferred_themes")
        private val BEDTIME_REMINDER_ENABLED_KEY = booleanPreferencesKey("bedtime_reminder_enabled")
        private val BEDTIME_REMINDER_HOUR_KEY = intPreferencesKey("bedtime_reminder_hour")
        private val BEDTIME_REMINDER_MINUTE_KEY = intPreferencesKey("bedtime_reminder_minute")
        private val STORY_ART_PERSONALIZATION_OPT_IN_KEY = booleanPreferencesKey("story_art_personalization_opt_in")
        private val API_BASE_URL_OVERRIDE_KEY = stringPreferencesKey("api_base_url_override")
        private val SUBSCRIPTION_WEB_URL_OVERRIDE_KEY = stringPreferencesKey("subscription_web_url_override")
        private val PENDING_PROFILE_UPDATE_KEY = stringPreferencesKey("pending_profile_update")
        private val PENDING_VOICE_DELETES_KEY = stringPreferencesKey("pending_voice_deletes")
        private val LIFE_SKILL_PREFERRED_CHILD_ID_KEY = stringPreferencesKey("life_skill_preferred_child_id")
        private val CRISIS_SAFETY_VAULT_KEY = stringPreferencesKey("crisis_safety_vault_text")
    }
}
