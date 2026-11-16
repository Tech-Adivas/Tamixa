package com.tamixa.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * iOS for now plays the clip like a cover clip (looping, muted, not paused with the narration).
 * TODO: AVPlayer rate = [playbackSpeed] while [playing], no loop, and a preloading cache, as on Android.
 */
@Composable
actual fun SceneClipSurface(videoUrl: String, playing: Boolean, playbackSpeed: Float, modifier: Modifier) {
    CoverVideoSurface(videoUrl = videoUrl, modifier = modifier)
}

@Composable
actual fun PreloadSceneClips(urls: List<String>) {
    // No preloading on iOS yet; the still picture shows while a clip loads.
}
