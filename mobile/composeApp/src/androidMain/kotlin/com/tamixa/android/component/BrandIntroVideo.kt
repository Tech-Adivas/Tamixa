package com.tamixa.android.component

import android.net.Uri
import android.widget.ImageView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.tamixa.android.R
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Launch-screen green; the intro video fades in from it and back out to it (baked into res/raw/tamixa_intro.mp4). */
private val IntroGreen = Color(0xFF0D3B28)
/** After the video (which ends on plain green), the green fades away to reveal the app. */
private const val FADE_OUT_MS = 450
/** The loading ring fades out as the video (fading in from green) starts. */
private const val RING_FADE_MS = 350
/** The rest of the app starts building once the ring has faded (the ring's fade runs on the UI thread). The video plays
 *  on its own surface, so it stays smooth while the app builds underneath. */
private const val APP_LOAD_DELAY_MS = RING_FADE_MS + 120L
/** Safety nets: give up if the video hasn't started by then; once playing, never stay longer than its length + slack. */
private const val START_TIMEOUT_MS = 8_000L
private const val END_SLACK_MS = 1_500L

/** Creates the intro player. MainActivity calls this in onCreate so the video starts loading at once, in parallel with
 *  the first screen being set up (the decoder is slow to start on some phones). */
object BrandIntroPlayer {
    fun create(context: android.content.Context): ExoPlayer =
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.tamixa_intro}")
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_OFF
            // Starts by itself as soon as it can (on the player thread), not waiting for the UI thread.
            playWhenReady = true
            prepare()
        }
}

/** True while the brand intro is on screen; the Compose splash chime stays silent so the two sounds don't clash. */
object BrandIntroState {
    @Volatile
    var playing: Boolean = false
}

/**
 * Full-screen Tamixa brand intro (res/raw/tamixa_intro.mp4, ~6 s, with sound) shown on every cold start.
 *
 * Smooth start: the launch screen's spinning gold ring (res/drawable/splash_loader.xml) carries on here, same size and
 * place, until the video is ready; the video itself fades in from the launch green and the ring fades away.
 * [onStarted] fires shortly after the first video frame so the app (splash → home/login) builds underneath while the
 * video plays (SurfaceView playback is not held up by that work). The video fades out to green at its end; then the
 * green fades away to reveal the app and [onFinished] is called. Tap anywhere to skip. [onStarted] always runs first.
 */
@Composable
fun BrandIntroVideo(preparedPlayer: ExoPlayer? = null, onStarted: () -> Unit = {}, onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val alpha = remember { Animatable(1f) }
    val ringAlpha = remember { Animatable(1f) }
    var finishing by remember { mutableStateOf(false) }
    var videoGone by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var firstFrameShown by remember { mutableStateOf(false) }
    var appStarted by remember { mutableStateOf(false) }

    fun startApp() {
        if (appStarted) return
        appStarted = true
        onStarted()
    }

    fun finish() {
        if (finishing) return
        finishing = true
        startApp()
        // Remove the video surface (it cannot fade); the plain green behind it then fades away over the app.
        videoGone = true
        scope.launch {
            alpha.animateTo(0f, tween(FADE_OUT_MS))
            BrandIntroState.playing = false
            onFinished()
        }
    }

    val player = remember { preparedPlayer ?: BrandIntroPlayer.create(context) }

    DisposableEffect(player) {
        BrandIntroState.playing = true
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) finish()
            }

            override fun onRenderedFirstFrame() {
                firstFrameShown = true
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) started = true
            }

            override fun onPlayerError(error: PlaybackException) {
                TamixaLog.w("BrandIntro", "Intro video failed; skipping", error)
                finish()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            BrandIntroState.playing = false
        }
    }

    LaunchedEffect(firstFrameShown) {
        if (firstFrameShown) {
            launch { ringAlpha.animateTo(0f, tween(RING_FADE_MS)) }
            delay(APP_LOAD_DELAY_MS)
            startApp()
        }
    }

    // Slow phones can take a few seconds to start the decoder, so the length cap starts only once playback has begun.
    LaunchedEffect(started) {
        if (!started) {
            delay(START_TIMEOUT_MS)
            TamixaLog.w("BrandIntro", "Intro video did not start in time; skipping")
            finish()
        } else {
            delay(player.duration.coerceAtLeast(0L) + END_SLACK_MS)
            finish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha.value }
            .background(IntroGreen)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        if (!videoGone) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        // Launch green (not black) until the first video frame, which itself starts on green.
                        setShutterBackgroundColor(0xFF0D3B28.toInt())
                        this.player = player
                    }
                },
            )
        }
        // Loading ring: the launch screen's own animated ring (same drawable, size and place), so it simply carries on.
        // AnimatedVectorDrawable runs on the render thread, so it keeps spinning even while the UI thread is busy.
        if (ringAlpha.value > 0f) {
            AndroidView(
                modifier = Modifier.align(Alignment.Center).size(240.dp)
                    .graphicsLayer { this.alpha = ringAlpha.value },
                factory = { ctx ->
                    ImageView(ctx).apply {
                        setImageResource(R.drawable.splash_loader)
                        (drawable as? android.graphics.drawable.Animatable)?.start()
                    }
                },
            )
        }
    }
}
