package com.tamixa.game.tangram

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create

/** AVAudioPlayer with the chime as in-memory WAV. Default audio session respects the silent switch. */
@OptIn(ExperimentalForeignApi::class)
actual object TangramSound {
    private var player: AVAudioPlayer? = null

    actual fun playCorrectPlacement() {
        try {
            val p = player ?: run {
                val bytes = TangramChime.wav()
                val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
                AVAudioPlayer(data = data, error = null).also { it.prepareToPlay(); player = it }
            }
            p.currentTime = 0.0
            p.play()
        } catch (e: Throwable) {
            println("TangramSound: chime failed (${e::class.simpleName})")
            player = null
        }
    }
}
