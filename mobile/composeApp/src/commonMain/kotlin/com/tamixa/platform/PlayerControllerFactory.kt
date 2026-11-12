package com.tamixa.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tamixa.player.AvatarVideoControllerResult
import com.tamixa.player.StoryPlaybackController
import kotlinx.coroutines.CoroutineScope

/** Streaming audio controller (ExoPlayer on Android, AVPlayer on iOS). */
@Composable
expect fun rememberStreamingController(
    streamUrl: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit,
    onPlaybackError: (() -> Unit)?
): StoryPlaybackController

/** Local file controller (MediaPlayer on Android, AVPlayer on iOS). */
@Composable
expect fun rememberLocalFileController(
    fileUri: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit
): StoryPlaybackController

/** Avatar video controller (ExoPlayer on Android, AVPlayer on iOS). Returns controller + player for video surface. */
@Composable
expect fun rememberAvatarVideoController(
    videoUrl: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit,
    onPlaybackError: (() -> Unit)?,
    /** When true, video audio is silent (e.g. Phase 4 host clip while story audio plays). */
    muteVideoAudio: Boolean = false,
    /** When true, loop the clip (host story bumper). */
    repeatVideo: Boolean = false
): AvatarVideoControllerResult

/** Looping, muted video for story cover. Use when coverVideoUrl is present; image remains as fallback behind. */
@Composable
expect fun CoverVideoSurface(
    videoUrl: String?,
    modifier: Modifier
)

/**
 * Plays one short clip (e.g. an interactive story's "let's learn" explanation or a character's reply to an answer)
 * once whenever [url] changes, separately from the story player, and stops it when it leaves the screen.
 * Null or blank [url] plays nothing. [onEnded] runs once the clip has played to the end. [onPlayingChange] reports
 * whether the clip is audible right now (e.g. to animate a speaking character); false again when it ends or leaves.
 */
@Composable
expect fun PlayClip(url: String?, onEnded: () -> Unit = {}, onPlayingChange: (Boolean) -> Unit = {})
