package com.tamixa.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A scene picture's moving clip (muted), drawn over the still picture and kept in step with the narration: it plays
 * only while [playing] (the narration plays) and pauses with it, runs once at [playbackSpeed] (slowed so its motion
 * lasts as long as the picture is narrated) and then holds its last frame — no loop jump. Stays invisible until its
 * first frame is ready, so the still picture shows meanwhile.
 */
@Composable
expect fun SceneClipSurface(videoUrl: String, playing: Boolean, playbackSpeed: Float, modifier: Modifier)

/** Downloads the scene's upcoming clips ahead of time, so each starts at once when its picture comes up. */
@Composable
expect fun PreloadSceneClips(urls: List<String>)
