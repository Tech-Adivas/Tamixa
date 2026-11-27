package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.baloo_thambi2_variable
import com.tamixa.domain.Story
import com.tamixa.ui.components.book.tamilLetters
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val ListenOrange = Color(0xFFFFA51F)
private val ListenOrangeLight = Color(0xFFFFD36B)
private val ListenEdge = Color(0xFFD47C00)
private val ListenInk = Color(0xFF2B1A00)
private val PlayInk = Color(0xFF3A2300)
private val ScrimInk = Color(0xFF120A2A)

/** Per-story accent (scrim tint and soft shadow), the Royal toy-block colours first. */
internal val HomeCardAccents = listOf(
    Color(0xFF9B5DE5), Color(0xFFF15BB5), Color(0xFFFF6F91), Color(0xFF7B2CBF), Color(0xFF0091EA), Color(0xFF00A88F),
)

private val PileCardW = 158.dp
private val PileCardH = 206.dp
private val PileRowH = 262.dp
/** Gap between card centres when the pile is fully fanned out. */
private val FanStep = 150.dp
/** How far cards sit apart while gathered (they only peek out of the pile). */
private val PileStep = 8.dp
/** Finger travel that moves one story while dragging. */
private val DragSlot = 150.dp
private const val PileAutoAdvanceMs = 4_500L
/** Cards further than this from the top of the pile are not drawn. */
private const val PileVisible = 2.6f

/** Baloo Thambi 2 (Tamil display face, SIL OFL 1.1), bundled as a variable font in composeResources/font. */
@Composable
fun BalooThambiFont(): FontFamily = FontFamily(
    Font(Res.font.baloo_thambi2_variable, FontWeight.Bold),
    Font(Res.font.baloo_thambi2_variable, FontWeight.ExtraBold),
)

/**
 * Home "நீதிக் கதைகள்" row: the stories are always spread out wide in 3D with the chosen story in front, and the row
 * loops on by itself to the next story every few seconds (pausing while a finger is on it). Swipe to move through the
 * stories; tapping the front card or கேள் opens the story; tapping a side card brings it to the front.
 *
 * Position, fan and shine are read inside graphicsLayer / draw lambdas, so moving the pile does not recompose every frame;
 * everything is still with reduced motion (no fan from speed, no shine, instant moves).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanternStoryRow(
    stories: List<Story>,
    apiBaseUrl: String?,
    listenLabel: String,
    onOpen: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = stories.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val font = BalooThambiFont()
    val scope = rememberCoroutineScope()
    // Endless pile: the stories repeat around a ring of m cards, so swiping never runs out.
    val m = n * loopCopies(n)
    // Which card is on top (in cards, any real number); follows the finger, then springs to a whole card.
    val pos = remember(n) { Animatable(0f) }
    val top by remember(n) { derivedStateOf { loopIndex(pos.value, m) } }
    var touchTick by remember { mutableIntStateOf(0) }
    // Finger on the row: pause the auto-advance until it lifts.
    var holding by remember { mutableStateOf(false) }
    val shine: State<Float> = if (reduceMotion) remember { mutableFloatStateOf(-1f) } else {
        rememberInfiniteTransition(label = "pileShine").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2_800, easing = LinearEasing)), label = "pileShineSweep",
        )
    }

    fun settle(target: Float) {
        scope.launch {
            if (reduceMotion) pos.snapTo(target)
            else pos.animateTo(target, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
        }
    }

    // Moves on by itself; any touch restarts the wait, and it waits while a finger is on the pile.
    LaunchedEffect(n, touchTick, reduceMotion, holding) {
        if (reduceMotion || n < 2 || holding) return@LaunchedEffect
        while (true) {
            delay(PileAutoAdvanceMs)
            settle(kotlin.math.round(pos.value) + 1f)
        }
    }

    /** The row always stays fully spread out (1 = wide); kept as a function so the card layout stays unchanged. */
    fun fan(): Float = 1f

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PileRowH)
                // Watches the finger without taking the touch from the cards: down pauses the loop, all fingers up resumes it.
                .pointerInput(n) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        holding = true
                        touchTick++
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                        } while (event.changes.any { it.pressed })
                        holding = false
                    }
                }
                .pointerInput(n) {
                    val slot = DragSlot.toPx()
                    detectHorizontalDragGestures(
                        onDragEnd = { settle(kotlin.math.round(pos.value)) },
                        onDragCancel = { settle(kotlin.math.round(pos.value)) },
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
                    PileCard(
                        story = story,
                        index = i,
                        ring = m,
                        top = top,
                        accent = HomeCardAccents[(i % n) % HomeCardAccents.size],
                        pos = pos,
                        fan = ::fan,
                        shine = shine,
                        apiBaseUrl = apiBaseUrl,
                        font = font,
                        playLabel = listenLabel,
                        onClick = {
                            touchTick++
                            val off = loopOffset(i, pos.value, m)
                            if (abs(off) < 0.3f) onOpen(story) else settle(kotlin.math.round(pos.value + off))
                        },
                    )
                }
            }
        }
        // Chosen title (bounces in), its time and age, the Listen button and the dots.
        val selected = top % n
        val story = stories[selected]
        HomeStoryInfo(story, n, selected, font, listenLabel, Icons.Filled.Headphones, animate = !reduceMotion) { onOpen(story) }
    }
}

/**
 * One card of the pile. Gathered, cards sit almost on top of each other with small alternating tilts so the pile looks
 * hand-stacked; fanned, they spread sideways, sink back in depth, turn slightly and drop along a gentle curve.
 */
@Composable
private fun PileCard(
    story: Story,
    index: Int,
    ring: Int,
    top: Int,
    accent: Color,
    pos: Animatable<Float, *>,
    fan: () -> Float,
    shine: State<Float>,
    apiBaseUrl: String?,
    font: FontFamily,
    playLabel: String,
    onClick: () -> Unit,
) {
    val title = pileTitle(story)
    val outer = RoundedCornerShape(24.dp)
    val inner = RoundedCornerShape(20.dp)
    val isTop = index == top
    val tiltSign = if (index % 2 == 0) -1f else 1f
    Box(
        Modifier
            // Draw order follows the settled top card; ties during a move are hidden by the fan.
            .zIndex(100f - abs(loopOffset(index, top.toFloat(), ring)) * 10f)
            .width(PileCardW)
            .height(PileCardH)
            .graphicsLayer {
                val d = loopOffset(index, pos.value, ring)
                val a = abs(d)
                val sp = fan()
                val depth = a * (24f + 70f * sp) * density // how far back, in px
                val persp = 1000f * density
                val zScale = persp / (persp + depth)
                val base = if (a < 1f) 0.92f - 0.12f * a else 0.8f
                translationX = d * (PileStep.toPx() + (FanStep.toPx() - PileStep.toPx()) * sp) * zScale
                translationY = (-a * 7f * (1f - sp) + a * a * 9f * sp) * density
                rotationZ = tiltSign * min(a, 2f) * 4f * (1f - sp) + d * 5f * sp
                rotationY = -d * 14f * sp
                cameraDistance = 12f * density
                scaleX = base * zScale
                scaleY = base * zScale
                alpha = ((PileVisible - a) / 0.4f).coerceIn(0f, 1f) * loopEdgeAlpha(d, ring)
            }
            .drawBehind {
                // Soft coloured shadow under every card, and a warm gold glow behind the top one.
                val r = size.maxDimension * 0.62f
                drawOval(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent), Offset(size.width / 2, size.height * 0.92f), size.width * 0.7f),
                    topLeft = Offset(-size.width * 0.15f, size.height * 0.78f),
                    size = Size(size.width * 1.3f, size.height * 0.3f),
                )
                if (isTop) {
                    drawCircle(Brush.radialGradient(listOf(TwilightPalette.gold.copy(alpha = 0.45f), Color.Transparent), center, r), r, center)
                }
            }
            .clip(outer)
            .background(Color.White)
            .then(if (isTop) Modifier.border(3.dp, TwilightPalette.gold, outer) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = title }
            .padding(4.dp)
            .clip(inner)
            .drawWithContent {
                drawContent()
                // Cards lower in the pile are a touch darker.
                val a = min(abs(loopOffset(index, pos.value, ring)), 2f)
                if (a > 0.02f) drawRect(Color.Black.copy(alpha = a * 0.06f))
                // A light glint sweeps across the top card now and then.
                val s = shine.value
                if (isTop && s >= 0f) {
                    val p = ((s - 0.4f) / 0.35f).coerceIn(0f, 1f)
                    if (p in 0.001f..0.999f) {
                        val x = -size.width * 0.6f + p * size.width * 2.2f
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.5f), Color.Transparent),
                                start = Offset(x - size.width * 0.3f, 0f),
                                end = Offset(x + size.width * 0.3f, size.height * 0.4f),
                            ),
                        )
                    }
                }
            },
    ) {
        HomeStoryCardContent(story, isTop, accent, apiBaseUrl, font, playLabel, clipPriority = homeClipPriority(index, top, ring))
    }
}

/**
 * Inside of a Home story card (shared by the moral-stories pile and the play-the-story orbit): the cover filling the
 * card, a scrim tinted with the story's accent, a white "N நிமி · age+" chip, the title and a gold play button.
 */
@Composable
internal fun BoxScope.HomeStoryCardContent(
    story: Story,
    isTop: Boolean,
    accent: Color,
    apiBaseUrl: String?,
    font: FontFamily,
    playLabel: String,
    clipPriority: Int? = if (isTop) 0 else null,
) {
    val title = pileTitle(story)
    // Chosen card and its neighbours play their clips (within the shared budget); the rest gently move.
    StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = clipPriority, livingPhoto = true)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0.42f to Color.Transparent, 1f to lerpColor(accent, ScrimInk, 0.7f).copy(alpha = 0.92f))),
    )
    Text(
        "${TwilightStrings.minutes(max(1, story.readingTimeMinutes.roundToInt()))} · ${story.age}+",
        style = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = ListenInk),
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.9f))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    )
    Row(
        Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 10.dp, end = 8.dp, bottom = 9.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            title,
            style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 17.sp, color = Color.White),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFFF6CF), TwilightPalette.gold, TwilightPalette.goldDeep)))
                .semantics { contentDescription = playLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = PlayInk, modifier = Modifier.size(20.dp))
        }
    }
}

/** Below a Home story row: the chosen title (bounces in), its time and age, a chunky orange button, and gold dots. */
@Composable
internal fun HomeStoryInfo(
    story: Story,
    count: Int,
    selected: Int,
    font: FontFamily,
    buttonLabel: String,
    buttonIcon: androidx.compose.ui.graphics.vector.ImageVector,
    animate: Boolean,
    onOpen: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                key(story.id) {
                    BouncingTitle(title = pileTitle(story), font = font, animate = animate, modifier = Modifier.fillMaxWidth())
                }
                Text(
                    "${TwilightStrings.minutes(max(1, story.readingTimeMinutes.roundToInt()))} · ${story.age}+",
                    style = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TwilightPalette.mist),
                )
            }
            Row(
                Modifier
                    .drawBehind {
                        // Chunky toy-button edge under the pill (painted, cheaper than a shadow).
                        drawRoundRect(ListenEdge, topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
                    }
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(ListenOrangeLight, ListenOrange)))
                    .clickable(role = Role.Button, onClickLabel = buttonLabel, onClick = onOpen)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(buttonIcon, contentDescription = null, tint = ListenInk, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel, style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = ListenInk))
            }
        }
        Spacer(Modifier.height(12.dp))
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
}

/** Cover clip priority for a card in a looping Home row: 0 = the chosen card, 1 = right beside it, else none. */
internal fun homeClipPriority(index: Int, chosen: Int, ring: Int): Int? =
    when (kotlin.math.round(abs(loopOffset(index, chosen.toFloat(), ring))).toInt()) {
        0 -> 0
        1 -> 1
        else -> null
    }

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

private fun pileTitle(story: Story): String =
    (story.title ?: story.theme).substringBefore(" — ").removePrefix("[டெமோ]").trim()

/**
 * The story title, each Tamil letter popping in after the one before. Words never split across lines (each word is
 * one unbreakable group in a FlowRow); the letters animate from a single progress value read in graphicsLayer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BouncingTitle(title: String, font: FontFamily, animate: Boolean, modifier: Modifier) {
    val words = remember(title) { title.split(' ').filter { it.isNotBlank() }.map { tamilLetters(it) } }
    val total = remember(words) { words.sumOf { it.size }.coerceAtLeast(1) }
    val progress = remember(title) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(title) { if (animate) progress.animateTo(1f, tween(140 + total * 45, easing = LinearEasing)) }
    val style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 24.sp, color = TwilightPalette.ivory)
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        var k = 0
        for (word in words) {
            Row {
                for (letter in word) {
                    val idx = k++
                    Text(
                        letter,
                        style = style,
                        modifier = Modifier.graphicsLayer {
                            // This letter's own 0..1 window inside the whole title's progress, with a little overshoot.
                            val p = (progress.value * (total + 3) - idx).coerceIn(0f, 1f)
                            val ease = 1f - (1f - p) * (1f - p)
                            alpha = p
                            translationY = (1f - ease) * -14.dp.toPx()
                            val s = 0.4f + 0.6f * ease + 0.12f * sin(PI.toFloat() * p)
                            scaleX = s
                            scaleY = s
                        },
                    )
                }
            }
        }
    }
}
