package com.tamixa.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ApiBaseUrlPolicyTest {
    @Test
    fun releaseUsesTheHttpsBuildUrl() {
        assertEquals("https://api.tamixa.in", ApiBaseUrlPolicy.resolve("", "https://api.tamixa.in", debug = false))
    }

    @Test
    fun releaseRefusesHttpBuildUrl() {
        assertFailsWith<IllegalStateException> { ApiBaseUrlPolicy.resolve("", "http://api.tamixa.in", debug = false) }
        assertFailsWith<IllegalStateException> { ApiBaseUrlPolicy.resolve("", null, debug = false) }
        assertFailsWith<IllegalStateException> { ApiBaseUrlPolicy.resolve("", "https://", debug = false) }
    }

    @Test
    fun releaseIgnoresTheSavedOverride() {
        val url = ApiBaseUrlPolicy.resolve("http://evil.example", "https://api.tamixa.in", debug = false)
        assertEquals("https://api.tamixa.in", url)
        val url2 = ApiBaseUrlPolicy.resolve("https://evil.example", "https://api.tamixa.in", debug = false)
        assertEquals("https://api.tamixa.in", url2)
    }

    @Test
    fun debugKeepsOverrideAndHttp() {
        assertEquals("http://192.168.1.5:8080", ApiBaseUrlPolicy.resolve(" http://192.168.1.5:8080 ", "https://x", debug = true))
        assertEquals("http://localhost:8080", ApiBaseUrlPolicy.resolve("", "http://localhost:8080", debug = true))
        assertEquals(ApiBaseUrlPolicy.DEBUG_FALLBACK, ApiBaseUrlPolicy.resolve("", null, debug = true))
    }
}
