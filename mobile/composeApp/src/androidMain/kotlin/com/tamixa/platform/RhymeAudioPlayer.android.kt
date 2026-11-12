package com.tamixa.platform

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private class ExoRhymePlayer(context: Context) : RhymeAudioPlayer {
    private val exo: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
            /* handleAudioFocus = */ true,
        )
    }

    override var isReady by mutableStateOf(false)
    override var isPlaying by mutableStateOf(false)
    override var positionMs by mutableLongStateOf(0L)
    override var durationMs by mutableLongStateOf(0L)
    override var ended by mutableStateOf(false)
    override var error by mutableStateOf<String?>(null)

    init {
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_READY -> {
                        isReady = true
                        durationMs = exo.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0) ?: 0L
                    }
                    Player.STATE_ENDED -> {
                        ended = true
                        positionMs = durationMs
                    }
                    else -> Unit
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(e: PlaybackException) {
                error = e.errorCodeName
                isPlaying = false
            }
        })
    }

    fun load(url: String) {
        isReady = false
        ended = false
        error = null
        positionMs = 0
        durationMs = 0
        exo.setMediaItem(MediaItem.fromUri(url))
        exo.prepare()
    }

    /** Polled every 100 ms: position plus a resync of playing/ready so the UI never lags the player. */
    fun tick() {
        if (exo.playbackState != Player.STATE_IDLE) positionMs = exo.currentPosition.coerceAtLeast(0)
        isPlaying = exo.isPlaying
        if (exo.playbackState == Player.STATE_READY && !isReady) isReady = true
    }

    override fun play() {
        if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0)
        ended = false
        exo.play()
    }

    override fun pause() = exo.pause()

    override fun seekTo(positionMs: Long) {
        ended = false
        exo.seekTo(positionMs.coerceAtLeast(0))
        this.positionMs = positionMs
    }

    override fun setSpeed(speed: Float) = exo.setPlaybackSpeed(speed.coerceIn(0.5f, 2f))

    override fun setRepeat(enabled: Boolean) {
        exo.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun release() = exo.release()
}

@Composable
actual fun rememberRhymeAudioPlayer(url: String?): RhymeAudioPlayer {
    val context = LocalContext.current
    val player = remember { ExoRhymePlayer(context.applicationContext) }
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
