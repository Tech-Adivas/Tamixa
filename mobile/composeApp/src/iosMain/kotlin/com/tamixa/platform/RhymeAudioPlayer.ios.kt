package com.tamixa.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFoundation.*
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.darwin.NSEC_PER_SEC
import platform.darwin.NSObjectProtocol

@OptIn(ExperimentalForeignApi::class)
private class AvRhymePlayer : RhymeAudioPlayer {
    private val player = AVPlayer()
    private var endObserver: NSObjectProtocol? = null
    private var repeat = false
    private var speed = 1f

    override var isReady by mutableStateOf(false)
    override var isPlaying by mutableStateOf(false)
    override var positionMs by mutableLongStateOf(0L)
    override var durationMs by mutableLongStateOf(0L)
    override var ended by mutableStateOf(false)
    override var error by mutableStateOf<String?>(null)

    fun load(url: String) {
        isReady = false
        ended = false
        error = null
        positionMs = 0
        durationMs = 0
        val nsUrl = NSURL.URLWithString(url) ?: run { error = "Invalid audio link"; return }
        val item = AVPlayerItem(uRL = nsUrl)
        endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        endObserver = NSNotificationCenter.defaultCenter.addObserverForName(
            AVPlayerItemDidPlayToEndTimeNotification, item, NSOperationQueue.mainQueue,
        ) { _ ->
            if (repeat) {
                player.seekToTime(CMTimeMakeWithSeconds(0.0, NSEC_PER_SEC.toInt()))
                player.setRate(speed)
            } else {
                ended = true
                isPlaying = false
                positionMs = durationMs
            }
        }
        player.replaceCurrentItemWithPlayerItem(item)
    }

    fun tick() {
        val item = player.currentItem ?: return
        when (item.status) {
            AVPlayerItemStatusReadyToPlay -> {
                isReady = true
                val d = CMTimeGetSeconds(item.duration)
                if (!d.isNaN() && d > 0) durationMs = (d * 1000).toLong()
            }
            AVPlayerItemStatusFailed -> error = item.error?.localizedDescription ?: "Playback failed"
            else -> Unit
        }
        val p = CMTimeGetSeconds(player.currentTime())
        if (!p.isNaN()) positionMs = (p * 1000).toLong().coerceAtLeast(0)
        isPlaying = player.rate > 0f
    }

    override fun play() {
        runCatching { AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryPlayback, null) }
        if (ended) player.seekToTime(CMTimeMakeWithSeconds(0.0, NSEC_PER_SEC.toInt()))
        ended = false
        player.setRate(speed)
        isPlaying = true
    }

    override fun pause() {
        player.pause()
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) {
        ended = false
        player.seekToTime(CMTimeMakeWithSeconds(positionMs / 1000.0, NSEC_PER_SEC.toInt()))
        this.positionMs = positionMs
    }

    override fun setSpeed(speed: Float) {
        this.speed = speed.coerceIn(0.5f, 2f)
        if (player.rate > 0f) player.setRate(this.speed)
    }

    override fun setRepeat(enabled: Boolean) {
        repeat = enabled
    }

    fun release() {
        player.pause()
        endObserver?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        endObserver = null
        player.replaceCurrentItemWithPlayerItem(null)
    }
}

@Composable
actual fun rememberRhymeAudioPlayer(url: String?): RhymeAudioPlayer {
    val player = remember { AvRhymePlayer() }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(url) { if (url != null) player.load(url) }
    LaunchedEffect(player) {
        while (true) {
            player.tick()
            delay(100)
        }
    }
    return player
}
