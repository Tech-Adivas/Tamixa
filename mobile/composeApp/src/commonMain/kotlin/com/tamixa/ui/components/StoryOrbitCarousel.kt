package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Orbit angle (degrees) between neighbouring cards: one step left/right of the centre. */
private const val StepDegrees = 60f

/** How much of the orbit angle becomes card rotation around Y (60° step → 30° turn). */
private const val TurnFactor = 0.5f

/** How far a card shrinks / darkens per unit of depth (depth = 1 − cos θ; one step → 0.5 → scale 0.84, 15 % shade). */
private const val ScaleDepth = 0.32f
private const val DimDepth = 0.30f

/** Side card centre, as a share of the carousel width: tucks the side card about halfway behind the centre card. */
private const val SideOffsetShare = 0.28f

/** Finger travel for one card, as a share of the width (kept separate so the overlap does not make swipes twitchy). */
private const val SwipeShare = 0.5f

/**
 * Story cards on a 3D circular orbit, driven by the finger. A single fractional [position] (0 = first card centred)
 * places every card: its offset from the centre d is an angle θ = d × 60° on a circle seen from the front, so
 * x ∝ sin θ, depth = 1 − cos θ (→ smaller, lower, a little darker, drawn behind) and the card turns −0.5 θ (±30° one step out) around Y
 * to face the middle. The same formula runs during the drag and the settle, so the movement is continuous.
 *
 * With three or more stories the orbit is an endless loop: the last story sits left of the first and the first right
 * of the last, so there is never an empty side. (Two stories cannot loop without one card showing on both sides, so
 * they stop at the ends instead.)
 *
 * Release settles on the nearest card with a soft spring (at most one card per swipe; a quick fling counts).
 * Tapping the centred card calls [onOpen]; tapping a side card only brings it to the centre.
 * With reduced motion the cards do not turn and settle without the spring.
 */
@Composable
fun <T> StoryOrbitCarousel(
    items: List<T>,
    onOpen: (T) -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 200.dp,
    cardHeight: Dp = 280.dp,
    /** Lay the cards out as a hand-held fan (on an arc around a point far below) instead of the 3D orbit. */
    fan: Boolean = false,
    card: @Composable (item: T, isCentre: Boolean, onTap: () -> Unit) -> Unit,
) {
    if (items.isEmpty()) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val scope = rememberCoroutineScope()
    // The centred card survives leaving the screen (opening a story and coming back) and rotation.
    var savedIndex by rememberSaveable { mutableIntStateOf(0) }
    val count = items.size
    val loop = count >= 3
    val last = (count - 1).toFloat()
    val position = remember { Animatable(savedIndex.coerceIn(0, items.lastIndex).toFloat()) }
    // If the list shrinks (e.g. language change), keep the centred card inside it (a loop wraps by itself).
    LaunchedEffect(count) {
        if (!loop && position.value > last) {
            position.snapTo(last)
            savedIndex = items.lastIndex
        }
    }
    val density = LocalDensity.current
    // Settles in ~450–500 ms with a small overshoot; no bounce-back loop.
    val settleSpec = if (reduceMotion) tween(180) else spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow * 1.1f)

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(cardHeight + if (fan) 34.dp else 16.dp), contentAlignment = Alignment.TopCenter) {
            // Side cards sit partly behind the centre card; about half of each shows (the outer edge may be clipped).
            val sideOffsetPx = with(density) { (maxWidth * SideOffsetShare).toPx() }
            val swipePx = with(density) { (maxWidth * SwipeShare).toPx() }
            val arcPx = with(density) { 4.dp.toPx() }
            val fanRadiusPx = with(density) { (cardHeight * FanPivotBelow).toPx() }
            val liftPx = with(density) { 12.dp.toPx() }
            // Where the drag started, so one swipe moves at most one card.
            val dragStart = remember { floatArrayOf(0f) }
            // True from the moment a drag is recognised until it has been handled: a finger lifted at the end of a
            // drag must never count as a tap (that would open the story under the finger).
            val dragging = remember { booleanArrayOf(false) }

            fun settleTo(target: Float, velocity: Float = 0f) {
                val t = if (loop) target else target.coerceIn(0f, last)
                savedIndex = wrapIndex(t.roundToInt(), count)
                scope.launch { position.animateTo(t, settleSpec, initialVelocity = velocity) }
            }

            val dragState = rememberDraggableState { deltaPx ->
                val step = -deltaPx / swipePx
                val p = position.value
                // Without a loop, the finger meets resistance past the first / last card.
                val resisted = if (!loop && ((p <= 0f && step < 0f) || (p >= last && step > 0f))) step * 0.3f else step
                scope.launch { position.snapTo(p + resisted) }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(cardHeight + if (fan) 34.dp else 16.dp)
                    .draggable(
                        dragState,
                        Orientation.Horizontal,
                        onDragStarted = {
                            dragging[0] = true
                            position.stop()
                            dragStart[0] = position.value.roundToInt().toFloat()
                        },
                        onDragStopped = { velocityPx ->
                            dragging[0] = false
                            val v = -velocityPx / swipePx // cards per second
                            val p = position.value
                            // A flick moves one card; only a very fast flick moves two, so a child never loses
                            // their place. A slow release just goes to the nearest card.
                            val reach = if (abs(v) > 6f) 2f else 1f
                            val target = when {
                                v > 1.2f -> maxOf(p.roundToInt().toFloat(), dragStart[0] + reach)
                                v < -1.2f -> minOf(p.roundToInt().toFloat(), dragStart[0] - reach)
                                else -> p.roundToInt().toFloat()
                            }.coerceIn(dragStart[0] - reach, dragStart[0] + reach)
                            settleTo(target, v)
                        },
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                items.forEachIndexed { index, item ->
                    val d = orbitOffset(index, position.value, count, loop)
                    // Only the centre card and its neighbours are composed (keeps images / clips to at most three).
                    // key: each card keeps its own state (tap handling, cover clip, entrance) as cards come and go.
                    if (abs(d) < (if (fan) FanVisible else 1.75f) && (!loop || abs(d) < count / 2f)) key(index) {
                        val isCentre = abs(d) < 0.5f
                        Box(
                            Modifier
                                .zIndex(-abs(d))
                                .graphicsLayer {
                                    if (fan) {
                                        // Hand-held fan: each card turns about a point far below the row, so cards
                                        // spread on an arc and tilt outwards; the chosen card stands straight and lifts.
                                        val f = fanTransform(d)
                                        translationX = sin(f.rad) * fanRadiusPx
                                        // Arc drop, plus the chosen card sitting liftPx higher than the rest.
                                        translationY = (1f - cos(f.rad)) * fanRadiusPx + liftPx * (1f - f.near)
                                        rotationZ = if (reduceMotion) 0f else f.rad * 180f / PI.toFloat()
                                        scaleX = f.scale
                                        scaleY = f.scale
                                        alpha = if (loop) f.alpha * ((count / 2f - abs(d)) / 0.3f).coerceIn(0f, 1f) else f.alpha
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                                        return@graphicsLayer
                                    }
                                    val t = orbitTransform(d, reduceMotion)
                                    translationX = t.x * sideOffsetPx
                                    translationY = t.depth * 2f * arcPx
                                    rotationY = t.rotationY
                                    scaleX = t.scale
                                    scaleY = t.scale
                                    // In a loop, the card passing round the back fades out before it changes sides.
                                    alpha = if (loop) t.alpha * ((count / 2f - abs(d)) / 0.3f).coerceIn(0f, 1f) else t.alpha
                                    cameraDistance = 14f * density.density
                                }
                                // Depth shade: cards further back on the orbit are a little darker.
                                .drawWithContent {
                                    drawContent()
                                    val shade = if (fan) (1f - fanTransform(d).near) * 0.28f else orbitTransform(d, reduceMotion).depth * DimDepth
                                    if (shade > 0.01f) drawRoundRect(Color.Black.copy(alpha = shade), cornerRadius = CornerRadius(20.dp.toPx()))
                                },
                        ) {
                            card(item, isCentre) {
                                if (dragging[0]) return@card
                                // Decide from where the card is now (not when it was last drawn).
                                val now = orbitOffset(index, position.value, count, loop)
                                if (abs(now) < 0.5f) onOpen(item) else settleTo((position.value + now).roundToInt().toFloat())
                            }
                        }
                    }
                }
            }
        }
        if (count > 1) OrbitDots(count = count, current = if (loop) wrapPosition(position.value, count) else position.value, loop = loop)
    }
}

/** [i] folded into 0 until [n]. */
private fun wrapIndex(i: Int, n: Int): Int = ((i % n) + n) % n

/** [p] folded into [0, n). */
private fun wrapPosition(p: Float, n: Int): Float = ((p % n) + n) % n

/**
 * How many steps card [index] is from the centre at [position]: in a loop the shortest way round the circle
 * (−n/2 … n/2), otherwise the plain difference.
 */
private fun orbitOffset(index: Int, position: Float, n: Int, loop: Boolean): Float {
    val raw = index - position
    if (!loop) return raw
    val half = n / 2f
    return raw - n * kotlin.math.floor((raw + half) / n)
}

/** Most dots shown at once; longer lists show a sliding window whose outer dots shrink (there is more that way). */
private const val MaxDots = 7

/**
 * Pagination that follows the finger: the active dot is a gold pill, its width blending between neighbouring dots
 * while dragging. With more than [MaxDots] stories only a window around the current one shows.
 */
@Composable
private fun OrbitDots(count: Int, current: Float, loop: Boolean) {
    val centre = if (loop) wrapIndex(current.roundToInt(), count) else current.roundToInt().coerceIn(0, count - 1)
    val first = (centre - MaxDots / 2).coerceIn(0, (count - MaxDots).coerceAtLeast(0))
    val lastShown = minOf(count - 1, first + MaxDots - 1)
    Row(
        Modifier.padding(top = 8.dp).height(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in first..lastShown) {
            val gap = abs(current - i).let { if (loop) minOf(it, count - it) else it }
            val closeness = (1f - gap).coerceIn(0f, 1f) // 1 = this card is centred
            val edge = count > MaxDots && ((i == first && first > 0) || (i == lastShown && lastShown < count - 1))
            val dot = if (edge) 4.dp else 6.dp
            Box(
                Modifier
                    .height(dot)
                    .width(dot + 12.dp * closeness)
                    .background(
                        androidx.compose.ui.graphics.lerp(Color.White.copy(alpha = 0.35f), Color(0xFFF5C24C), closeness),
                        RoundedCornerShape(50),
                    ),
            )
        }
    }
}

/** Where a card [d] steps from the centre sits on the orbit (x in units of the side offset). */
private data class OrbitTransform(val x: Float, val depth: Float, val rotationY: Float, val scale: Float, val alpha: Float)

private fun orbitTransform(d: Float, reduceMotion: Boolean): OrbitTransform {
    val theta = d.coerceIn(-1.5f, 1.5f) * StepDegrees
    val rad = theta * PI.toFloat() / 180f
    val stepRad = StepDegrees * PI.toFloat() / 180f
    val x = sin(rad) / sin(stepRad) // ±1 at one step, bunching towards the back of the circle beyond that
    val depth = 1f - cos(rad) // 0 at the centre, 0.5 one step out
    return OrbitTransform(
        x = x,
        depth = depth,
        rotationY = if (reduceMotion) 0f else -theta * TurnFactor,
        scale = 1f - ScaleDepth * depth,
        alpha = (1f - (abs(d) - 1.2f).coerceAtLeast(0f) * 1.8f).coerceIn(0f, 1f),
    )
}

/** Fan: degrees between neighbouring cards, pivot distance below the card (in card heights), cards composed each side. */
private const val FanStepDegrees = 11f
private const val FanPivotBelow = 3.2f
private const val FanVisible = 2.6f

/** Where a card [d] steps from the chosen one sits in the fan: its angle round the pivot, size and light. */
private data class FanTransform(val rad: Float, val scale: Float, val alpha: Float, val near: Float)

private fun fanTransform(d: Float): FanTransform {
    val a = abs(d)
    val near = (1f - a).coerceIn(0f, 1f) // 1 = the chosen card
    return FanTransform(
        rad = d * FanStepDegrees * PI.toFloat() / 180f,
        scale = if (a < 1f) 1f - 0.16f * a else 0.84f - 0.06f * (a - 1f),
        alpha = ((FanVisible - a) / 0.5f).coerceIn(0f, 1f),
        near = near,
    )
}
