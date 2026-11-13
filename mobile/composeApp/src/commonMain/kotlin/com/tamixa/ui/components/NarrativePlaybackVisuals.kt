package com.tamixa.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.tamixa.network.NarrativeSceneVisual
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun narrativeLayerWorthShowing(scenes: List<NarrativeSceneVisual>): Boolean {
    if (scenes.isEmpty()) return false
    if (scenes.size > 1) return true
    val s = scenes.first()
    return !s.illustrationUrl.isNullOrBlank() || !s.backgroundHint.isNullOrBlank()
}

fun activeNarrativeScene(progress: Float, scenes: List<NarrativeSceneVisual>): NarrativeSceneVisual? {
    if (scenes.isEmpty()) return null
    val ordered = scenes.sortedWith(compareBy({ it.startProgress }, { it.sceneIndex }))
    var active = ordered.first()
    for (s in ordered) {
        if (progress + 0.0001f >= s.startProgress) active = s
        else break
    }
    return active
}

/**
 * How far the narration is through [shot] (0 at its start, 1 when the next shot starts or the narration ends), so a
 * picture's camera move is paced by the story and stops while it is paused.
 */
fun narrativeShotProgress(progress: Float, shot: NarrativeSceneVisual, scenes: List<NarrativeSceneVisual>): Float {
    val end = scenes.map { it.startProgress }.filter { it > shot.startProgress }.minOrNull() ?: 1f
    val length = end - shot.startProgress
    if (length <= 0.0001f) return 1f
    return ((progress - shot.startProgress) / length).coerceIn(0f, 1f)
}

@Composable
fun NarrativeSceneOverlay(
    progress: Float,
    scenes: List<NarrativeSceneVisual>,
    apiBaseUrl: String?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (!narrativeLayerWorthShowing(scenes)) return
    val active = activeNarrativeScene(progress, scenes) ?: return
    val resolve = { raw: String? ->
        raw?.trim()?.takeIf { it.isNotEmpty() }?.let {
            when {
                // Same handling as covers: absolute backend URLs (e.g. localhost) are normalized to the app's API host.
                apiBaseUrl != null -> com.tamixa.network.ApiConfig.resolveCoverUrl(apiBaseUrl, it)
                it.startsWith("http://") || it.startsWith("https://") -> it
                else -> null
            }
        }
    }
    val illustration = resolve(active.illustrationUrl)
    PreloadNextIllustration(scenes, active, resolve)
    Box(modifier = modifier.fillMaxSize()) {
        if (!illustration.isNullOrBlank()) {
            Crossfade(
                targetState = illustration,
                // Slow, gentle change: picture-book frames continue from each other, so a long dissolve reads as one
                // moving picture rather than a slideshow.
                animationSpec = tween(if (reduceMotion) 300 else PICTURE_DISSOLVE_MS),
                modifier = Modifier.fillMaxSize(),
                label = "narrativeIllustration"
            ) { url ->
                StableIllustration(url)
            }
            AmbientStoryLight(reduceMotion = reduceMotion)
        }
        val wash = backgroundHintWash(active.backgroundHint)
        if (wash != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(wash)
            )
        }
    }
}

/** Starts downloading the next different picture early so it is ready when its shot begins. */
@Composable
private fun PreloadNextIllustration(
    scenes: List<NarrativeSceneVisual>,
    active: NarrativeSceneVisual,
    resolve: (String?) -> String?,
) {
    val current = resolve(active.illustrationUrl)
    val next = scenes.sortedBy { it.startProgress }
        .filter { it.startProgress > active.startProgress }
        .firstNotNullOfOrNull { resolve(it.illustrationUrl)?.takeIf { url -> url != current } }
        ?: return
    val context = coil3.compose.LocalPlatformContext.current
    LaunchedEffect(next) {
        coil3.SingletonImageLoader.get(context).enqueue(coil3.request.ImageRequest.Builder(context).data(next).build())
    }
}

/** The whole picture, still and fully visible (no zoom, pan or blur), changing only by a soft crossfade. */
@Composable
private fun StableIllustration(url: String) {
    coil3.compose.SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        loading = { Box(Modifier.fillMaxSize()) },
        error = { Box(Modifier.fillMaxSize()) },
    )
}

/**
 * A little life on top of the picture: a soft vignette that draws the eye to the middle, and a few specks of warm
 * light drifting slowly upwards, like dust in sunlight. Reduced motion keeps only the vignette.
 */
@Composable
internal fun AmbientStoryLight(reduceMotion: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.32f)),
                center = center,
                radius = maxOf(size.width, size.height) * 0.75f,
            )
        )
    }
    if (reduceMotion) return
    val phase by rememberInfiniteTransition(label = "storyLight").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = LIGHT_CYCLE_MS, easing = LinearEasing)),
        label = "storyLightPhase",
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val unit = size.minDimension
        repeat(LIGHT_SPECKS) { i ->
            // Fixed pseudo-random start per speck; each rises at its own speed and sways a little.
            val seedX = fraction(i * 0.6180339f + 0.13f)
            val seedY = fraction(i * 0.7548776f + 0.41f)
            val speed = 0.6f + fraction(i * 0.5698403f) * 0.8f
            val y = fraction(seedY - phase * speed)
            val sway = sin(2f * PI.toFloat() * (phase * speed * 2f + seedX)) * 0.025f
            val twinkle = 0.55f + 0.45f * sin(2f * PI.toFloat() * (phase * 3f * speed + seedY))
            // Fade in at the bottom and out at the top, so specks never pop in or out.
            val edgeFade = (minOf(y, 1f - y) * 6f).coerceIn(0f, 1f)
            drawCircle(
                color = Color(0xFFFFF1CC).copy(alpha = (0.10f + 0.22f * twinkle) * edgeFade),
                radius = unit * (0.004f + 0.006f * fraction(i * 0.3819660f + 0.7f)),
                center = Offset((seedX + sway) * size.width, y * size.height),
            )
        }
    }
}

private fun fraction(v: Float): Float = v - kotlin.math.floor(v)

/** Short crossfade from one picture to the next, so two pictures are never seen on top of each other for long. */
private const val PICTURE_DISSOLVE_MS = 600
/** One full rise of the light specks. */
private const val LIGHT_CYCLE_MS = 30_000
private const val LIGHT_SPECKS = 14

private fun backgroundHintWash(hint: String?): Brush? {
    val h = hint?.lowercase()?.trim() ?: return null
    val (a, b) = when {
        "forest" in h || "adventure" in h -> Color(0xFF2E4A3A) to Color(0xFF1A2E24)
        "garden" in h || "nature" in h -> Color(0xFF3D5C3A) to Color(0xFF2A4028)
        "village" in h || "home" in h || "cozy" in h -> Color(0xFF5C4A3A) to Color(0xFF3D3228)
        "beach" in h || "sea" in h || "ocean" in h -> Color(0xFF2A4A5C) to Color(0xFF1A3344)
        "night" in h || "star" in h || "moon" in h -> Color(0xFF2A2A48) to Color(0xFF141428)
        "meadow" in h || "animal" in h -> Color(0xFF4A5A38) to Color(0xFF2F3A24)
        else -> return null
    }
    return Brush.verticalGradient(
        colors = listOf(
            a.copy(alpha = 0.38f),
            Color.Transparent,
            b.copy(alpha = 0.32f)
        )
    )
}
