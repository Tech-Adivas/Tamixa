package com.tamixa.analytics

import com.tamixa.network.AnalyticsApi
import com.tamixa.util.TamixaConstants
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Lightweight analytics for screen views, search, and favorites. No PII. */
class AppAnalytics(
    private val analyticsApi: AnalyticsApi,
    private val scope: CoroutineScope
) {

    /** Daily Discovery engagement: [action] (opened, audio, answer_correct, …), category code, optional language. No PII. */
    fun trackDaily(action: String, category: String, language: String? = null) {
        val name = listOfNotNull(action, category, language).joinToString(":")
        scope.launch {
            runCatching { analyticsApi.trackAppEvent(eventType = "daily_content", screenName = name) }
                .onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent daily_content failed event=$name", it) }
        }
    }

    /**
     * Explore → Activities funnel ([event] e.g. activity_started, tutorial_step_completed), activity id and step.
     * Never carries photos, observations or any child data.
     */
    fun trackActivity(event: String, activityId: String?, step: Int? = null) {
        val name = listOfNotNull(event, activityId, step?.toString()).joinToString(":")
        scope.launch {
            runCatching { analyticsApi.trackAppEvent(eventType = "craft_activity", screenName = name) }
                .onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent craft_activity failed event=$name", it) }
        }
    }

    /**
     * "Do You Know?" events ([event] e.g. remember_review_correct), discovery id and an optional tag (day2 / day7),
     * so Day-7 Remember? accuracy can be measured. Ids only — no content, answers or child data.
     */
    fun trackDiscovery(event: String, discoveryId: String?, tag: String? = null) {
        val name = listOfNotNull(event, discoveryId, tag).joinToString(":")
        scope.launch {
            runCatching { analyticsApi.trackAppEvent(eventType = "do_you_know", screenName = name) }
                .onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent do_you_know failed event=$name", it) }
        }
    }

    fun trackScreenView(screenName: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "screen_view", screenName = screenName)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent screen_view failed screen=$screenName", it) }
        }
    }

    fun trackSearch(queryLength: Int) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "search", searchQueryLength = queryLength)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent search failed", it) }
        }
    }

    fun trackFavoriteAdd(storyId: Long, storySource: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "favorite_add", storyId = storyId, storySource = storySource)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent favorite_add failed storyId=$storyId", it) }
        }
    }

    fun trackFavoriteRemove(storyId: Long, storySource: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "favorite_remove", storyId = storyId, storySource = storySource)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent favorite_remove failed storyId=$storyId", it) }
        }
    }

    /** Fired once per player session when optional host story clip is shown (no PII). */
    fun trackHostStoryClipImpression(storyId: Long, storySource: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "host_story_clip_impression", storyId = storyId, storySource = storySource)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent host_story_clip_impression failed storyId=$storyId", it) }
        }
    }

    /** Library lane selection (Browse, Fun, Learn, Practice) — no PII. */
    fun trackLibraryHub(hubKey: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "library_hub", hubKey = hubKey)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent library_hub failed hub=$hubKey", it) }
        }
    }

    /** Interactive library story: user picked a branch (counts toward funnel; no choice text). */
    fun trackInteractiveBranch(storyId: Long, storySource: String, language: String) {
        scope.launch {
            runCatching {
                val src = if (storySource == TamixaConstants.STORY_SOURCE_LIBRARY) "library" else "generated"
                analyticsApi.trackStoryEvent(storyId = storyId, storySource = src, language = language, eventType = "interactive_branch", playbackPositionSeconds = 0)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackStoryEvent interactive_branch failed storyId=$storyId", it) }
        }
    }

    /**
     * Crisis help screen opened. [entrySource] must be one of: lib_sim, settings, player, unknown (sent as screenName; no PII).
     */
    fun trackCrisisHelpOpen(entrySource: String) {
        scope.launch {
            runCatching {
                analyticsApi.trackAppEvent(eventType = "crisis_help_open", screenName = entrySource.take(64))
            }.onFailure { TamixaLog.w("AppAnalytics", "trackAppEvent crisis_help_open failed", it) }
        }
    }

    /** User tapped in-player SOS during an interactive library story (no choice text). */
    fun trackCrisisHelpSosTap(storyId: Long, storySource: String, language: String) {
        scope.launch {
            runCatching {
                val src = if (storySource == TamixaConstants.STORY_SOURCE_LIBRARY) "library" else "generated"
                analyticsApi.trackStoryEvent(storyId = storyId, storySource = src, language = language, eventType = "crisis_help_sos_tap", playbackPositionSeconds = 0)
            }.onFailure { TamixaLog.w("AppAnalytics", "trackStoryEvent crisis_help_sos_tap failed storyId=$storyId", it) }
        }
    }
}
