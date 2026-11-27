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
 *
 * Clips are kept in an on-device cache (see [CoverVideoCache]) so they start at once after the first download and
 * survive a slow server; downloads wait up to 30 s and retry twice. At most [CoverVideoSlots.MAX] clips play at the
 * same time; other cards keep their still picture until a slot frees up (too many players at once ran a phone out of
 * memory and made every download time out).
 */
@Composable
actual fun CoverVideoSurface(
    videoUrl: String?,
    modifier: Modifier
) {
    if (videoUrl.isNullOrBlank()) return
    val token = remember(videoUrl) { Any() }
    DisposableEffect(token) {
        CoverVideoSlots.queue.add(token)
        onDispose { CoverVideoSlots.queue.remove(token) }
    }
    val granted = CoverVideoSlots.queue.indexOf(token).let { it in 0 until CoverVideoSlots.MAX }
    if (!granted) return
    CoverVideoPlayer(videoUrl, modifier)
}

@Composable
private fun CoverVideoPlayer(videoUrl: String, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var firstFrameShown by androidx.compose.runtime.remember(videoUrl) { androidx.compose.runtime.mutableStateOf(false) }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (firstFrameShown) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 350),
        label = "coverVideoFadeIn",
    )
    val textureView = remember(videoUrl) { android.view.TextureView(context) }
    val player = remember(videoUrl) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(CoverVideoCache.dataSourceFactory(context)))
            .build().apply {
                setMediaItem(MediaItem.fromUri(videoUrl))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                playWhenReady = true
                setVideoTextureView(textureView)
                prepare()
            }
    }
    DisposableEffect(videoUrl) {
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var retries = 0
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameShown = true
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                textureView.centerCropTo(videoSize.width, videoSize.height)
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // A slow or dropped download: try again a little later (the still picture stays meanwhile).
                if (retries < 2) {
                    retries++
                    handler.postDelayed({ player.prepare() }, 2_000L * retries)
                } else {
                    android.util.Log.w("CoverVideo", "Cover clip failed after retries: ${error.errorCodeName}")
                }
            }
        }
        val relayout = android.view.View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            textureView.centerCropTo(player.videoSize.width, player.videoSize.height)
        }
        player.addListener(listener)
        textureView.addOnLayoutChangeListener(relayout)
        onDispose {
            handler.removeCallbacksAndMessages(null)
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

/** Cover clips waiting to play, in arrival order; the first [MAX] may play. */
internal object CoverVideoSlots {
    // Matches CoverClipBudget.MAX in commonMain (which picks the front cards first).
    const val MAX = 4
    val queue = androidx.compose.runtime.mutableStateListOf<Any>()
}

/** One shared on-device cache for cover clips (least recently used are dropped past 100 MB). */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object CoverVideoCache {
    private const val MAX_BYTES = 100L * 1024 * 1024
    private const val TIMEOUT_MS = 30_000
    @Volatile private var cache: androidx.media3.datasource.cache.SimpleCache? = null

    private fun cache(context: android.content.Context): androidx.media3.datasource.cache.SimpleCache =
        cache ?: synchronized(this) {
            cache ?: androidx.media3.datasource.cache.SimpleCache(
                java.io.File(context.applicationContext.cacheDir, "cover_videos"),
                androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor(MAX_BYTES),
                androidx.media3.database.StandaloneDatabaseProvider(context.applicationContext),
            ).also { cache = it }
        }

    fun dataSourceFactory(context: android.content.Context): androidx.media3.datasource.DataSource.Factory {
        val http = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(TIMEOUT_MS)
            .setReadTimeoutMs(TIMEOUT_MS)
            .setAllowCrossProtocolRedirects(true)
        val upstream = androidx.media3.datasource.DefaultDataSource.Factory(context, http)
        return androidx.media3.datasource.cache.CacheDataSource.Factory()
            .setCache(cache(context))
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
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
