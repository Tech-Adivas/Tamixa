package com.tamixa.platform

import androidx.compose.runtime.Composable

/**
 * Small audio player for rhyme narration: play / pause, seek, speed and repeat (the story player has no
 * speed or seek API, so rhymes use their own to keep story playback untouched).
 * Properties are Compose state, so screens recompose as playback moves.
 */
interface RhymeAudioPlayer {
    val isReady: Boolean
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    /** True once playback reached the end (and repeat is off). Cleared by [play] / [seekTo]. */
    val ended: Boolean
    val error: String?

    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setSpeed(speed: Float)
    fun setRepeat(enabled: Boolean)
}

/** Player bound to the composition; loads [url] whenever it changes (null = nothing loaded). Released on dispose. */
@Composable
expect fun rememberRhymeAudioPlayer(url: String?): RhymeAudioPlayer
