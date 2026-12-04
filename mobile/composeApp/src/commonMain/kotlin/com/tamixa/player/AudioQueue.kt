package com.tamixa.player

/**
 * Several audio clips handed to the streaming player as one "stream URL", so they play back to back with no break
 * (a story's scenes, see TamixaNavHost). Only platforms that bind [GaplessQueuePlayback] get such a URL; it is never
 * sent to the network or resolved against the API base.
 */
object AudioQueue {
    private const val PREFIX = "tamixa-queue:"
    private const val SEPARATOR = "\n"

    fun encode(urls: List<String>): String = PREFIX + urls.joinToString(SEPARATOR)

    fun isQueue(url: String?): Boolean = url?.startsWith(PREFIX) == true

    /** The clips of a queue URL, or null for an ordinary URL. */
    fun decode(url: String?): List<String>? =
        url?.takeIf { isQueue(it) }?.removePrefix(PREFIX)?.split(SEPARATOR)?.map { it.trim() }?.filter { it.isNotEmpty() }
}

/** Bound (Koin) by platforms whose streaming player plays an [AudioQueue] URL gapless (Android: Media3 playlist). */
interface GaplessQueuePlayback
