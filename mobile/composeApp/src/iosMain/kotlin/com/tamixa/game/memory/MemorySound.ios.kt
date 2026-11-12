package com.tamixa.game.memory

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create

/** One AVAudioPlayer per tone with in-memory WAV. The default audio session respects the silent switch. */
@OptIn(ExperimentalForeignApi::class)
actual object MemorySound {
    private val players = mutableMapOf<MemoryTone, AVAudioPlayer>()

    actual fun play(tone: MemoryTone) {
        try {
            val p = players[tone] ?: run {
                val bytes = MemoryTones.wav(tone)
                val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
                AVAudioPlayer(data = data, error = null).also { it.prepareToPlay(); players[tone] = it }
            }
            p.currentTime = 0.0
            p.play()
        } catch (e: Throwable) {
            println("MemorySound: tone $tone failed (${e::class.simpleName})")
            players.remove(tone)
        }
    }
}
