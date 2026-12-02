package com.tamixa.network

/**
 * Chooses the API base URL at start-up (S-08).
 *
 * The Ktor CIO engine opens raw sockets and ignores Android's `usesCleartextTraffic`, so the manifest flag alone
 * does not stop sign-in tokens going over plain http. Release builds therefore:
 * - ignore the saved API override (a dev setting that could point tokens at any host), and
 * - refuse any base URL that is not https (fail closed: the app stops instead of sending tokens in clear text).
 * Debug builds keep the override and http (local backend via adb reverse).
 */
object ApiBaseUrlPolicy {
    const val DEBUG_FALLBACK = "http://10.0.2.2:8080"

    fun resolve(override: String, buildConfigUrl: String?, debug: Boolean): String {
        if (debug) return override.trim().ifBlank { buildConfigUrl?.trim().orEmpty() }.ifBlank { DEBUG_FALLBACK }
        val url = buildConfigUrl?.trim().orEmpty()
        check(url.startsWith("https://", ignoreCase = true) && url.length > "https://".length) {
            "Release builds need an https API base URL (S-08)"
        }
        return url
    }
}
