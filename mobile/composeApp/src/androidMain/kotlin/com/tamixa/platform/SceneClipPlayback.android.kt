package com.tamixa.platform

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.tamixa.android.player.SceneClipCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
@Composable
actual fun SceneClipSurface(videoUrl: String, playing: Boolean, playbackSpeed: Float, modifier: Modifier) {
    val context = LocalContext.current
    var firstFrameShown by remember(videoUrl) { mutableStateOf(false) }
    // The clip's first frame is the still picture underneath, so a short fade is enough to hide the switch.
    val alpha by animateFloatAsState(
        targetValue = if (firstFrameShown) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "sceneClipFadeIn",
    )
    val textureView = remember(videoUrl) { android.view.TextureView(context) }
    val player = remember(videoUrl) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(SceneClipCache.dataSourceFactory(context)))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(videoUrl))
                // Once through, then hold the last frame: no loop jump in the middle of a sentence.
                repeatMode = Player.REPEAT_MODE_OFF
                volume = 0f
                setVideoTextureView(textureView)
                prepare()
            }
    }
    LaunchedEffect(player, playing) { player.playWhenReady = playing }
    LaunchedEffect(player, playbackSpeed) { player.setPlaybackSpeed(playbackSpeed.coerceIn(MIN_SPEED, 1f)) }
    DisposableEffect(player) {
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

@OptIn(UnstableApi::class)
@Composable
actual fun PreloadSceneClips(urls: List<String>) {
    if (urls.isEmpty()) return
    val context = LocalContext.current
    LaunchedEffect(urls) {
        withContext(Dispatchers.IO) {
            // In order: the next clip is ready first.
            urls.forEach { SceneClipCache.preload(context, it) }
        }
    }
}

private const val MIN_SPEED = 0.5f
