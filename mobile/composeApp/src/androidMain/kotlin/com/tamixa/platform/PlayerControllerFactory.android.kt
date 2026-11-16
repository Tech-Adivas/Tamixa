package com.tamixa.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tamixa.android.player.rememberAvatarVideoExoPlayerController
import com.tamixa.android.player.rememberBackgroundStreamingController
import com.tamixa.android.player.rememberMediaPlayerController
import com.tamixa.player.AvatarVideoControllerResult
import com.tamixa.player.StoryPlaybackController
import kotlinx.coroutines.CoroutineScope

@Composable
actual fun rememberStreamingController(
    streamUrl: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit,
    onPlaybackError: (() -> Unit)?
): StoryPlaybackController = rememberBackgroundStreamingController(
    streamUrl = streamUrl,
    storyTitle = storyTitle,
    storyTheme = storyTheme,
    scope = scope,
    onProgressChanged = onProgressChanged,
    onPlaybackError = onPlaybackError
)

@Composable
actual fun rememberLocalFileController(
    fileUri: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit
): StoryPlaybackController = rememberMediaPlayerController(
    fileUri = fileUri,
    storyTitle = storyTitle,
    storyTheme = storyTheme,
    scope = scope,
    onProgressChanged = onProgressChanged
)

@Composable
actual fun rememberAvatarVideoController(
    videoUrl: String?,
    storyTitle: String,
    storyTheme: String,
    scope: CoroutineScope,
    onProgressChanged: (Float) -> Unit,
    onPlaybackError: (() -> Unit)?,
    muteVideoAudio: Boolean,
    repeatVideo: Boolean
): AvatarVideoControllerResult = rememberAvatarVideoExoPlayerController(
    videoUrl = videoUrl,
    storyTitle = storyTitle,
    storyTheme = storyTheme,
    scope = scope,
    onProgressChanged = onProgressChanged,
    onPlaybackError = onPlaybackError,
    muteVideoAudio = muteVideoAudio,
    repeatVideo = repeatVideo
)

/**
 * Looping, muted cover clip drawn over the static cover. Drawn on a [android.view.TextureView] that stays fully
 * transparent until the first video frame is rendered (then fades in), so the cover picture shows instead of a black
 * box while the clip loads. The clip is center-cropped to fill the box, like the picture's ContentScale.Crop, so the
 * picture underneath never shows around it.
 */
@Composable
actual fun CoverVideoSurface(
    videoUrl: String?,
    modifier: Modifier
) {
    if (videoUrl.isNullOrBlank()) return
    val context = androidx.compose.ui.platform.LocalContext.current
    var firstFrameShown by androidx.compose.runtime.remember(videoUrl) { androidx.compose.runtime.mutableStateOf(false) }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (firstFrameShown) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 350),
        label = "coverVideoFadeIn",
    )
    val textureView = remember(videoUrl) { android.view.TextureView(context) }
    val player = remember(videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            playWhenReady = true
            setVideoTextureView(textureView)
            prepare()
        }
    }
    DisposableEffect(videoUrl) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameShown = true
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                textureView.centerCropTo(videoSize.width, videoSize.height)
            }
        }
        val relayout = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            textureView.centerCropTo(player.videoSize.width, player.videoSize.height)
        }
        player.addListener(listener)
        textureView.addOnLayoutChangeListener(relayout)
        onDispose {
            textureView.removeOnLayoutChangeListener(relayout)
            player.removeListener(listener)
            player.release()
        }
    }
    AndroidView(
        modifier = modifier.graphicsLayer { this.alpha = alpha },
        factory = { textureView },
    )
}

/** Scales the video inside this view to fill it, cropping the overflow (center-crop). */
internal fun android.view.TextureView.centerCropTo(videoWidth: Int, videoHeight: Int) {
    val viewW = width.toFloat()
    val viewH = height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return
    val scale = maxOf(viewW / videoWidth, viewH / videoHeight)
    val matrix = android.graphics.Matrix()
    matrix.setScale(videoWidth * scale / viewW, videoHeight * scale / viewH, viewW / 2f, viewH / 2f)
    setTransform(matrix)
}

@Composable
actual fun PlayClip(url: String?, onEnded: () -> Unit, onPlayingChange: (Boolean) -> Unit) {
    if (url.isNullOrBlank()) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val ended = androidx.compose.runtime.rememberUpdatedState(onEnded)
    val playing = androidx.compose.runtime.rememberUpdatedState(onPlayingChange)
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            playWhenReady = true
            prepare()
        }
    }
    androidx.compose.runtime.DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) ended.value()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing.value(isPlaying)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            playing.value(false)
        }
    }
}
