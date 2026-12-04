package com.tamixa.player

/**
 * Downloads audio the listener is about to hear into the platform's playback cache, so the next scene starts without
 * waiting on the network. Best effort: failures are logged by the platform, never shown. Platforms without a
 * playback cache bind nothing and callers use [NoAudioPrefetcher].
 */
interface AudioPrefetcher {
    fun prefetch(urls: List<String>)
}

object NoAudioPrefetcher : AudioPrefetcher {
    override fun prefetch(urls: List<String>) = Unit
}
