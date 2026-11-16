package com.tamixa.api.config.openapi

/**
 * Which app an endpoint is meant for, used only to organise Swagger into groups. It does not change any URL,
 * request or response, and it does not affect security.
 */
enum class ApiAudience {
    /** Parent-app APIs that any client (Android, iOS, Web) may use. */
    SHARED,

    /** Only meaningful for the Android/iOS app (none yet). */
    ANDROID,

    /** Only meaningful for the Web app (none yet). */
    WEB,

    /** Admin dashboard APIs (admin roles). */
    ADMIN,

    /** Developer tools; these endpoints only exist in the dev profile. */
    DEV,

    /** Not yet decided; listed explicitly instead of guessed. */
    UNCLASSIFIED,
}

/**
 * Swagger classification of every endpoint, keyed by HTTP method + exact OpenAPI path.
 *
 * Classified by purpose, not by who calls it today: normal parent-app APIs are [ApiAudience.SHARED] even if only one
 * client uses them now. "Used by Android/Web" are separate markers taken from the client code
 * (mobile/composeApp/src/commonMain/kotlin/com/tamixa/network and web/src/lib/api.ts, audited 2026-11-16).
 *
 * When adding an endpoint: it is SHARED by default; add it to [ANDROID_ONLY], [WEB_ONLY] or [UNCLASSIFIED] when that
 * is more accurate, and to [USED_BY_ANDROID] / [USED_BY_WEB] when a client starts calling it.
 */
object ApiAudienceRegistry {

    private const val V1 = "/api/v1"

    private fun ops(vararg entries: String): Set<String> = entries.map { entry ->
        val (method, path) = entry.trim().split(Regex("\\s+"), limit = 2)
        key(method, if (path.startsWith("/api/") || path.startsWith("/audio") || path == "/" || path.startsWith("/s/")) path else V1 + path)
    }.toSet()

    private fun key(method: String, path: String) = "${method.uppercase()} $path"

    /** Android/iOS-specific endpoints. None today: every endpoint the mobile app calls is a general app API. */
    private val ANDROID_ONLY: Set<String> = emptySet()

    /** Web-specific endpoints. None today: every endpoint the web app calls is a general app API. */
    private val WEB_ONLY: Set<String> = emptySet()

    /** Endpoints whose owner/purpose is not decided yet (team lead to decide). */
    private val UNCLASSIFIED: Set<String> = ops(
        "GET /", // API root info
        "GET /health", // infrastructure health check
        "GET /home", // home feed; no client calls it
        "GET /seasonal/highlight", // no client calls it
        "POST /devices/push-token", // push notifications; no client calls it yet
        "DELETE /devices/push-token",
        "POST /narration/request", // no client calls it
        "GET /stories/{id}/stream", // older stream endpoint; clients use /stream-url
        "GET /stories/{id}/avatar-video-status", // no client calls it
        "GET /stories/library/{id}/share-url", // sharing; no client calls it
        "POST /stories/library/{id}/share-clip",
        "POST /stories/generated/{id}/share-clip",
        "GET /share-clips/{clipId}",
        "GET /share-clips/quota",
        "GET /s/{storyId}", // share link redirect
        "POST /teachers", // teacher/classroom setup; no client calls it
        "POST /teachers/{teacherId}/classrooms",
        "POST /vocabulary/words", // content creation (admin role); no client calls it
        "POST /webhooks/stripe", // called by Stripe, not by an app
        "POST /webhooks/zoho", // called by Zoho, not by an app
    )

    /** Endpoints the Android/iOS app calls today (shared KMP networking code). */
    private val USED_BY_ANDROID: Set<String> = ops(
        "DELETE /auth/account", "DELETE /favorites/{storyId}", "DELETE /parents/me/avatar",
        "DELETE /stories/{id}/delete-family-voice", "DELETE /voice/{id}",
        "GET /achievements/children/{childId}", "GET /achievements/definitions", "GET /achievements/me",
        "GET /auth/me", "GET /consent", "GET /daily-content", "GET /daily-content/items/{id}", "GET /data-export",
        "GET /edu/life-skill-choices/counters", "GET /favorites", "GET /favorites/{storyId}/check",
        "GET /listening-progress", "GET /listening-progress/streak", "GET /parents/me/avatar",
        "GET /playback/position", "GET /playback/recent", "GET /profile", "GET /quizzes/stories/{storyId}",
        "GET /reading-levels/{childId}", "GET /reading-streaks/{childId}", "GET /rewards/me", "GET /rewards/me/levels",
        "GET /rhymes", "GET /rhymes/categories", "GET /rhymes/{id}", "GET /short-content", "GET /short-content/daily",
        "GET /short-content/types", "GET /stories", "GET /stories/generation-topics", "GET /stories/library",
        "GET /stories/library/{id}", "GET /stories/library/{id}/interactive-segments/{segmentId}/audio-url",
        "GET /stories/recommended", "GET /stories/search", "GET /stories/{id}", "GET /stories/{id}/narration-script",
        "GET /stories/{id}/stream-url", "GET /stories/{id}/voice-preference", "GET /stories/{id}/voices",
        "GET /subscription", "GET /subscription/referral-code/validate", "GET /subscription/usage",
        "GET /teachers/child/{childId}/classrooms", "GET /vocabulary/child/{childId}/progress",
        "GET /vocabulary/child/{childId}/suggestions", "GET /vocabulary/child/{childId}/words", "GET /voice",
        "GET /voice/{id}", "GET /voice/{id}/reference-audio",
        "PATCH /auth/me/story-art-personalization", "PATCH /auth/profile",
        "POST /analytics/app-events", "POST /analytics/story-events", "POST /auth/login", "POST /auth/otp/send",
        "POST /auth/otp/verify", "POST /auth/passwordless", "POST /auth/passwordless/verify", "POST /auth/refresh",
        "POST /auth/register", "POST /consent", "POST /daily-content/items/{id}/audio",
        "POST /daily-content/items/{id}/progress", "POST /data-export/request", "POST /edu/life-skill-choices",
        "POST /favorites/{storyId}", "POST /parents/me/avatar",
        "POST /play-the-story/stories/{storyId}/characters/{characterId}/cartoon", "POST /playback/position",
        "POST /quizzes/{quizId}/submit", "POST /reading-streaks/{childId}/record-read",
        "POST /rewards/game-completions", "POST /rhymes/{id}/narration", "POST /rhymes/{id}/sing-attempts",
        "POST /stories/generate", "POST /stories/library/{id}/interactive-segments/{segmentId}/voice-answer",
        "POST /stories/stream/analytics", "POST /stories/{id}/regenerate-cover", "POST /stories/{id}/remix",
        "POST /stories/{id}/upload-family-voice", "POST /subscription/cancel", "POST /subscription/upgrade",
        "POST /teachers/classrooms/join", "POST /vocabulary/learn", "POST /voice/upload",
        "POST /word-detective/pronunciations",
        "PUT /daily-content/items/{id}/favorite", "PUT /stories/{id}/voice-preference",
        "GET /api/v1/covers/**", "GET /audio/**", // images and audio loaded from URLs the API returns
    )

    /** Endpoints the Web app calls today (web/src/lib/api.ts on this branch). */
    private val USED_BY_WEB: Set<String> = ops(
        "DELETE /auth/account", "DELETE /favorites/{storyId}", "DELETE /parents/me/avatar",
        "DELETE /stories/{id}/delete-family-voice",
        "GET /achievements/children/{childId}", "GET /achievements/definitions", "GET /auth/me", "GET /consent",
        "GET /data-export", "GET /edu/life-skill-choices/counters", "GET /favorites", "GET /favorites/{storyId}/check",
        "GET /listening-progress", "GET /parents/me/avatar", "GET /playback/position", "GET /playback/recent",
        "GET /profile", "GET /stories", "GET /stories/generated/{id}/stream-url", "GET /stories/generation-topics",
        "GET /stories/library", "GET /stories/library/categories", "GET /stories/library/{id}/stream-url",
        "GET /stories/recommended", "GET /stories/search", "GET /stories/{id}/narration-script",
        "GET /stories/{id}/stream-url", "GET /stories/{id}/timeline", "GET /stories/{id}/voice-preference",
        "GET /stories/{id}/voices", "GET /subscription", "GET /subscription/referral-code/validate",
        "GET /subscription/usage", "GET /voice", "GET /voice-cloning", "GET /voice-cloning/ready",
        "GET /voice-cloning/tiers",
        "PATCH /auth/me/story-art-personalization",
        "POST /analytics/app-events", "POST /analytics/story-events", "POST /auth/login", "POST /auth/passwordless",
        "POST /auth/passwordless/verify", "POST /auth/refresh", "POST /auth/register", "POST /consent",
        "POST /data-export/request", "POST /edu/life-skill-choices", "POST /favorites/{storyId}", "POST /feedback",
        "POST /parents/me/avatar", "POST /playback/position", "POST /stories/generate",
        "POST /stories/stream/analytics", "POST /stories/{id}/regenerate-cover", "POST /stories/{id}/remix",
        "POST /stories/{id}/upload-family-voice", "POST /subscription/cancel", "POST /subscription/upgrade",
        "POST /voice/upload", "POST /voice-cloning",
        "PUT /stories/{id}/voice-preference",
        "GET /api/v1/covers/**", "GET /audio/**",
    )

    fun audienceOf(method: String, path: String): ApiAudience {
        val k = key(method, path)
        return when {
            path.startsWith("$V1/admin/") || path.startsWith("$V1/library/stories/") -> ApiAudience.ADMIN
            path.startsWith("$V1/dev/") || path.startsWith("$V1/debug/") -> ApiAudience.DEV
            k in UNCLASSIFIED -> ApiAudience.UNCLASSIFIED
            k in ANDROID_ONLY -> ApiAudience.ANDROID
            k in WEB_ONLY -> ApiAudience.WEB
            else -> ApiAudience.SHARED
        }
    }

    fun usedByAndroid(method: String, path: String) = key(method, path) in USED_BY_ANDROID

    fun usedByWeb(method: String, path: String) = key(method, path) in USED_BY_WEB

    /** Every explicitly listed endpoint, so a test can check none of them has disappeared or been mistyped. */
    internal fun listedEndpoints(): Set<String> = UNCLASSIFIED + ANDROID_ONLY + WEB_ONLY + USED_BY_ANDROID + USED_BY_WEB
}
