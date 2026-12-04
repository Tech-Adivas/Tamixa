package com.tamixa.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

/**
 * Shares the few cover clips a phone can play at once between the cards on screen. Each card that has a clip asks with
 * a priority (0 = the chosen card of a row, 1 = its neighbours, …); the [MAX] best requests play (ties go to whoever
 * asked first) and the rest show their still picture with the living-photo motion. Cards leaving the screen leave the
 * composition and give their place back.
 */
internal object CoverClipBudget {
    /** Clips playing at the same time across the whole screen (budget phones stutter beyond this). */
    const val MAX = 4

    class Request(val priority: Int, val order: Long)

    private var nextOrder = 0L
    val requests = mutableStateListOf<Request>()

    fun newRequest(priority: Int): Request = Request(priority, nextOrder++)

    fun isGranted(request: Request): Boolean =
        requests.sortedWith(compareBy<Request>({ it.priority }, { it.order })).take(MAX).any { it === request }
}

/** True while this card may play its cover clip. Pass null to not ask at all (no clip wanted). */
@Composable
internal fun rememberCoverClipGranted(priority: Int?): Boolean {
    val request = remember(priority) { priority?.let { CoverClipBudget.newRequest(it) } }
    DisposableEffect(request) {
        if (request != null) CoverClipBudget.requests.add(request)
        onDispose { if (request != null) CoverClipBudget.requests.remove(request) }
    }
    return request != null && CoverClipBudget.isGranted(request)
}

/**
 * "Living photo": a slow zoom and drift on a still cover so it never looks frozen. Each [seed] starts at its own point
 * of the cycle so neighbouring cards don't move in step. The motion is read only in graphicsLayer (no recomposition).
 */
@Composable
internal fun Modifier.livingPhoto(enabled: Boolean, seed: Int): Modifier {
    if (!enabled) return this
    val clock = rememberInfiniteTransition(label = "livingPhoto").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LivingPhotoCycleMs, easing = LinearEasing), RepeatMode.Restart),
        label = "livingPhotoClock",
    )
    val phase = remember(seed) { (abs(seed) % 1000) / 1000f }
    return this.graphicsLayer {
        // Triangle wave 0→1→0 with a smooth ease, offset by the card's own phase.
        val x = (clock.value + phase) % 1f
        val tri = 1f - abs(2f * x - 1f)
        val t = tri * tri * (3f - 2f * tri)
        val s = 1.06f + 0.07f * t
        scaleX = s
        scaleY = s
        translationX = (t - 0.5f) * 0.05f * size.width
        translationY = (0.5f - t) * 0.035f * size.height
    }
}

private const val LivingPhotoCycleMs = 16_000
