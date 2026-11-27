package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tamixa.domain.Story
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

private val PlaneCardW = 156.dp
private val PlaneCardH = 218.dp
private val PlaneRowH = 266.dp
/** Distance between neighbouring cards along the surface; also the finger travel that moves one story. */
private val PlaneStep = 168.dp
/** How far the display surface leans back (top away from the viewer). */
private const val PlaneLeanDeg = 16f
/** How far the surface is turned on the screen (right side higher). */
private const val PlaneTurnDeg = -5f
private const val PlaneAutoAdvanceMs = 4_500L
/** Cards further than this from the middle are faded out. */
private const val PlaneVisible = 2.6f
private val PlaneShadowTint = Color(0xFF1E5A82)

/** Smooth 0..1 ease (smoothstep) so lifting and dimming start and end gently. */
private fun ease(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Home "கதைக்களம்" row as a showcase plane: the stories lie on a gently tilted display surface (leaning back and turned a
 * little, right side higher) and the chosen one lifts up towards the viewer with a deeper shadow and full light, while
 * the rest rest on the surface, slightly smaller and softer. Swipe to slide along (follows the finger, then springs to
 * the nearest story); tap a side card to bring it to the middle, tap the middle card to open it. Slides on by itself
 * when untouched. Endless loop.
 *
 * Position is read inside graphicsLayer / draw lambdas, so sliding never recomposes per frame. With reduced motion it
 * does not auto-advance and settles without the spring.
 */
@Composable
fun ShowcasePlaneStoryRow(
    stories: List<Story>,
    apiBaseUrl: String?,
    onOpen: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = stories.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val font = BalooThambiFont()
    val scope = rememberCoroutineScope()
    val m = n * loopCopies(n)
    val pos = remember(n) { Animatable(0f) }
    val front by remember(n) { derivedStateOf { loopIndex(pos.value, m) } }
    var touchTick by remember { mutableIntStateOf(0) }

    fun settle(target: Float) {
        scope.launch {
            if (reduceMotion) pos.snapTo(target)
            else pos.animateTo(target, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow))
        }
    }

    LaunchedEffect(n, touchTick, reduceMotion) {
        if (reduceMotion || n < 2) return@LaunchedEffect
        while (true) {
            delay(PlaneAutoAdvanceMs)
            settle(round(pos.value) + 1f)
        }
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PlaneRowH)
                .drawBehind {
                    // A faint shadow of the display surface under the row, turned with it.
                    val w = size.width
                    val h = size.height
                    drawOval(
                        Brush.radialGradient(
                            listOf(PlaneShadowTint.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(w / 2f, h * 0.62f),
                            radius = w * 0.6f,
                        ),
                        topLeft = Offset(w * -0.05f, h * 0.48f),
                        size = Size(w * 1.1f, h * 0.3f),
                    )
                }
                .pointerInput(n) {
                    val slot = PlaneStep.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { touchTick++ },
                        onDragEnd = { settle(round(pos.value)) },
                        onDragCancel = { settle(round(pos.value)) },
                    ) { change, dx ->
                        change.consume()
                        scope.launch { pos.snapTo(pos.value - dx / slot) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            for (i in 0 until m) {
                val story = stories[i % n]
                key(i) {
                    PlaneCard(
                        story = story,
                        index = i,
                        ring = m,
                        front = front,
                        pos = pos,
                        apiBaseUrl = apiBaseUrl,
                        font = font,
                        onClick = {
                            touchTick++
                            val off = loopOffset(i, pos.value, m)
                            if (abs(off) < 0.3f) onOpen(story) else settle(round(pos.value + off))
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        PlaneDots(count = n, selected = front % n)
    }
}

/** One card on the surface. Its place, size, lift and light are read per frame from the row position. */
@Composable
private fun PlaneCard(
    story: Story,
    index: Int,
    ring: Int,
    front: Int,
    pos: Animatable<Float, *>,
    apiBaseUrl: String?,
    font: FontFamily,
    onClick: () -> Unit,
) {
    val turn = PlaneTurnDeg * PI.toFloat() / 180f
    val cosT = cos(turn)
    val sinT = sin(turn)
    val liftOf = { 1f - ease(min(abs(loopOffset(index, pos.value, ring)), 1f)) }
    Box(
        Modifier
            // Draw order follows the settled middle card.
            .zIndex(100f - abs(loopOffset(index, front.toFloat(), ring)) * 10f)
            .width(PlaneCardW)
            .height(PlaneCardH)
            .graphicsLayer {
                val d = loopOffset(index, pos.value, ring)
                val a = abs(d)
                val lift = 1f - ease(min(a, 1f))
                // Slide along the turned surface, lifting the middle card off it.
                val along = d * PlaneStep.toPx()
                translationX = along * cosT
                translationY = along * sinT - lift * 10.dp.toPx()
                rotationX = PlaneLeanDeg
                rotationZ = PlaneTurnDeg
                cameraDistance = 12f * density
                val s = (1f - 0.08f * (1f - lift)) * (1f + 0.07f * lift)
                scaleX = s
                scaleY = s
                alpha = ((PlaneVisible - a) / 0.4f).coerceIn(0f, 1f) * loopEdgeAlpha(d, ring)
            },
    ) {
        PictureBookStoryCard(
            story = story,
            isFront = index == front,
            apiBaseUrl = apiBaseUrl,
            font = font,
            onClick = onClick,
            lift = liftOf,
            clipPriority = homeClipPriority(index, front, ring),
        )
    }
}

/** Gold dots under the row: the chosen story is a long gold pill. */
@Composable
private fun PlaneDots(count: Int, selected: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val on = i == selected
            Box(
                Modifier
                    .height(6.dp)
                    .width(if (on) 22.dp else 6.dp)
                    .background(
                        if (on) Brush.horizontalGradient(listOf(TwilightPalette.gold, TwilightPalette.goldDeep))
                        else Brush.horizontalGradient(listOf(TwilightPalette.mist.copy(alpha = 0.3f), TwilightPalette.mist.copy(alpha = 0.3f))),
                        RoundedCornerShape(50),
                    ),
            )
        }
    }
}
