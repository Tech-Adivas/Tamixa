package com.tamixa.ui.components.book

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.catamaran_variable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One category = one spread of the book: [art] fills the left page, the right page carries [title] / [subtitle] and
 * the star button labelled [action].
 */
data class BookPageSpec(
    val title: String,
    val subtitle: String,
    val action: String,
    val art: DrawableResource,
    /** Icon on this category's bookmark tab at the book's right edge. */
    val tabIcon: ImageVector? = null,
    /** Colour of the bookmark tab. */
    val tabColor: Color = Color(0xFF2E5AA8),
)

// Book colours: royal-blue leather, gold, cream paper.
private val LeatherLight = Color(0xFF2453B8)
private val LeatherDark = Color(0xFF0E2A6E)
private val GoldLine = Color(0xFFE9C46A)
private val GoldDeep = Color(0xFFB8862B)
private val Paper = Color(0xFFFBF4E2)
private val PaperShade = Color(0xFFEADBB8)
private val PaperEdge = Color(0xFFD9C79E)
private val Ink = Color(0xFF14306B)
private val TitleInk = Color(0xFF4A1C10)
private val InkSoft = Color(0xFF5B4A2A)
private val Ribbon = Color(0xFFC0392B)
private val RibbonDark = Color(0xFF8E2219)
private val GoldPale = Color(0xFFFFF1B8)
private val GoldEngrave = Color(0xFF7A4F0C)

private class RibbonSpec(val x: Dp, val width: Dp, val height: Dp, val light: Color, val dark: Color)

/** Red and gold ribbons, just right of the spine ([RibbonSpec.x] from the book's centre). */
private val RibbonSpecs = listOf(
    RibbonSpec(10.dp, 14.dp, 26.dp, Ribbon, RibbonDark),
    RibbonSpec(27.dp, 11.dp, 20.dp, GoldLine, GoldDeep),
)

/** Ribbon sway period; divides the 60 s clock so the loop is seamless. */
private const val RibbonPeriodS = 60f / 19f

private const val AutoTurnDelayMs = 6_000L
private const val AutoTurnMs = 950

/** "Breathing": the book floats up by [BreathLift] and settles back once per [BreathPeriodS] (divides the 60 s clock). */
private val BreathLift = 10.dp
private const val BreathPeriodS = 60f / 18f

/** Room on the right of the book for the bookmark tabs. */
private val TabReach = 22.dp

/**
 * The home category carousel as an open storybook. Each [pages] entry is a spread (picture on the left page, title
 * and star button on the right); turning the right page reveals the next one.
 *
 * Page turn: a single progress f (0 = flat, 1 = turned) drives a lifted corner C that travels from the right page's
 * bottom-right corner over the spine to the left page's bottom-left (while dragging, C follows the finger). The fold
 * line is the perpendicular bisector of corner→C. The page's live UI is clipped to the part on the spine side of the
 * fold; the part beyond it is drawn as the back of the sheet (the next spread's left page) mirrored across the fold;
 * the next right page shows underneath, with shadows along the fold. All of it is ordinary Compose UI under
 * graphicsLayer clips / transforms, updated per frame without recomposition.
 *
 * Drag left = next, drag right = previous (vertical drags still scroll the home screen). The book also turns forward
 * by itself after 6 s without touches (after the last spread it turns on to the first), pauses while touched and
 * while off screen, and never auto-turns with reduced motion. [onOpen] gets the index of the spread whose star button
 * was tapped.
 */
@Composable
fun StoryBook(
    pages: List<BookPageSpec>,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = pages.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val scope = rememberCoroutineScope()
    // Spread whose right page is turning (or lying flat when f = 0); grows forever, read modulo n.
    var base by remember { mutableIntStateOf(0) }
    // Turn progress (0 = flat, 1 = turned); plain state so a drag can change it and [base] in the same frame.
    var fv by remember { mutableFloatStateOf(0f) }
    // Corner height offset from the finger (px, 0 = on the natural arc).
    var liftV by remember { mutableFloatStateOf(0f) }
    // The running settle animation, cancelled when a new drag starts.
    val settleJob = remember { arrayOfNulls<Job>(1) }
    var dragging by remember { mutableStateOf(false) }
    var touching by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    val flat by remember { derivedStateOf { fv == 0f } }
    val animatePages = visible && !reduceMotion
    val clock: State<Float> = if (animatePages) {
        rememberInfiniteTransition(label = "bookClock").animateFloat(
            0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "bookClockValue",
        )
    } else remember { mutableFloatStateOf(0f) }

    fun idx(i: Int) = ((i % n) + n) % n

    suspend fun settle(target: Float) {
        coroutineScope {
            launch { animate(liftV, 0f, animationSpec = tween(300)) { v, _ -> liftV = v } }
            val dist = abs(target - fv)
            animate(fv, target, animationSpec = tween((180 + 520 * dist).toInt(), easing = FastOutSlowInEasing)) { v, _ -> fv = v }
        }
        if (target == 1f) {
            base += 1
            fv = 0f
        }
    }

    fun launchSettle(target: Float, after: () -> Unit = {}) {
        settleJob[0]?.cancel()
        settleJob[0] = scope.launch { try { settle(target) } finally { after() } }
    }

    // Bookmark tab tapped: flip quickly through the pages (shortest way) to that category.
    var jumping by remember { mutableStateOf(false) }
    fun goTo(target: Int) {
        if (dragging || jumping || fv != 0f || n < 2) return
        val cur = idx(base)
        if (target == cur) return
        val fwd = (target - cur + n) % n
        val back = n - fwd
        val steps = minOf(fwd, back)
        interactionTick++
        MemorySound.play(MemoryTone.PageTurn)
        settleJob[0]?.cancel()
        jumping = true
        settleJob[0] = scope.launch {
            try {
                repeat(steps) { k ->
                    val last = k == steps - 1
                    val spec = tween<Float>(if (last) 620 else 280, easing = if (last) FastOutSlowInEasing else LinearEasing)
                    if (fwd <= back) {
                        animate(0f, 1f, animationSpec = spec) { v, _ -> fv = v }
                        base += 1
                        fv = 0f
                    } else {
                        base -= 1
                        fv = 1f
                        animate(1f, 0f, animationSpec = spec) { v, _ -> fv = v }
                        fv = 0f
                    }
                }
            } finally {
                jumping = false
            }
        }
    }

    // Auto turn: restarts after every touch; stops off screen, while touched and with reduced motion.
    LaunchedEffect(interactionTick, visible, touching, reduceMotion, n) {
        if (!visible || touching || reduceMotion || n < 2) return@LaunchedEffect
        while (true) {
            delay(AutoTurnDelayMs)
            if (dragging || jumping || fv != 0f) continue
            animate(0f, 1f, animationSpec = tween(AutoTurnMs, easing = FastOutSlowInEasing)) { v, _ -> fv = v }
            base += 1
            fv = 0f
        }
    }

    // Which spread is open (derived, so dots / tabs recompose only when it changes).
    val shown by remember(n) { derivedStateOf { idx(base + if (fv >= 0.5f) 1 else 0) } }

    // Breathing: the book gently rises and settles; it eases to rest while a page is moving (and is off with
    // reduced motion or off screen, when the clock stops).
    val breathCalm by animateFloatAsState(
        if (animatePages && flat && !dragging && !jumping) 1f else 0f, tween(500), label = "breathCalm",
    )
    fun breathLift(): Float = breathCalm * (0.5f - 0.5f * cos(2f * PI.toFloat() * clock.value / BreathPeriodS))

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .onGloballyPositioned { visible = it.boundsInWindow().height > 1f },
        contentAlignment = Alignment.TopCenter,
    ) {
        val fanW = TabReach
        val bookW = (maxWidth - 14.dp - fanW).coerceAtMost(560.dp)
        val margin = 9.dp
        val bottomMargin = 15.dp
        val pageW = (bookW - margin * 2) / 2
        val pageH = pageW * 1.58f
        val coverH = pageH + margin + bottomMargin
        val coverTop = 0.dp
        val pagesTop = coverTop + margin
        val ribbonH = 26.dp
        val density = LocalDensity.current
        val pw = with(density) { pageW.toPx() }
        val ph = with(density) { pageH.toPx() }
        val pagesTopPx = with(density) { pagesTop.toPx() }
        val geometry = { fold(fv, liftV, pw, ph) }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .width(bookW + fanW)
                    .height(coverTop + coverH + ribbonH)
                    // Warm lamp light behind the open book and a soft shadow on the "table" under it.
                    .drawBehind { drawLampAndTable(bookW.toPx(), coverH.toPx(), breathLift()) }
                    .pointerInput(n) {
                        // Any touch pauses the auto turn; a plain tap mid-turn finishes it to the nearest side.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            touching = true
                            interactionTick++
                            do {
                                val event = awaitPointerEvent()
                            } while (event.changes.any { it.pressed })
                            touching = false
                            interactionTick++
                            if (!dragging && fv != 0f) launchSettle(if (fv > 0.5f) 1f else 0f)
                        }
                    }
                    .pointerInput(n, pw, ph, pagesTopPx) {
                        val tracker = VelocityTracker()
                        var startX = 0f
                        var startF = 0f
                        var decided = false
                        detectHorizontalDragGestures(
                            onDragStart = { pos ->
                                dragging = true
                                decided = false
                                startX = pos.x
                                tracker.resetTracking()
                                settleJob[0]?.cancel()
                            },
                            onDragEnd = {
                                val v = tracker.calculateVelocity().x
                                val target = when {
                                    v < -700f -> 1f
                                    v > 700f -> 0f
                                    fv > 0.5f -> 1f
                                    else -> 0f
                                }
                                launchSettle(target) { dragging = false }
                            },
                            onDragCancel = { launchSettle(if (fv > 0.5f) 1f else 0f) { dragging = false } },
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                if (!decided) {
                                    decided = true
                                    // Soft paper swish for a page the child turns (auto turns stay silent).
                                    MemorySound.play(MemoryTone.PageTurn)
                                    // Flat book + drag right = turn back: the previous spread's page starts turned.
                                    if (fv == 0f && dx > 0f) {
                                        base -= 1
                                        fv = 1f
                                    }
                                    startF = fv
                                }
                                val newF = (startF - (change.position.x - startX) / (2f * pw * 0.9f)).coerceIn(0f, 1f)
                                // The corner follows the finger's height (kept in the lower part of the page).
                                val fingerY = (change.position.y - pagesTopPx).coerceIn(ph * 0.45f, ph)
                                fv = newF
                                liftV = fingerY - arcY(newF, ph)
                            },
                        )
                    },
            ) {
                // The whole book floats with the breathing (the lamp glow and table shadow stay put).
                Box(Modifier.matchParentSize().graphicsLayer { translationY = -BreathLift.toPx() * breathLift() }) {
                // 1. Bookmark tabs on the right edge, one per category; the open one sticks out further.
                val slot = pageH * 0.92f / n
                for (i in 0 until n) {
                    val selected = i == shown
                    val visibleW = if (selected) TabReach else TabReach - 6.dp
                    BookTab(
                        icon = pages[i].tabIcon,
                        color = pages[i].tabColor,
                        selected = selected,
                        label = pages[i].title,
                        onClick = { goTo(i) },
                        modifier = Modifier
                            .offset(x = bookW - 12.dp + visibleW - TabReach, y = pagesTop + pageH * 0.04f + slot * i)
                            .width(TabReach + 12.dp)
                            .height(slot - 5.dp),
                    )
                }
                // 2. The book: leather cover, page block and the two open pages with the page curl.
                Box(
                    Modifier
                        .offset(y = coverTop)
                        .width(bookW)
                        .height(coverH)
                        .shadow(14.dp, RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(LeatherLight, LeatherDark)), RoundedCornerShape(14.dp))
                        .drawBehind { drawCover(margin.toPx(), pw, ph) }
                        .drawWithContent {
                            drawContent()
                            drawCoverCorners()
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier
                            .padding(top = margin)
                            .width(pageW * 2)
                            .height(pageH),
                    ) {
                        val cur = idx(base)
                        val next = idx(base + 1)
                        // 1. Left page of the current spread (flat).
                        key(cur, "L") {
                            BookPage(pages[cur], cur, n, left = true, interactive = false, clock, animatePages, pageW, pageH, onOpen = {})
                        }
                        // 2. Right page of the next spread, underneath the turning sheet.
                        Box(Modifier.offset(x = pageW)) {
                            key(next, "R-under") {
                                BookPage(pages[next], next, n, left = false, interactive = false, clock, animatePages, pageW, pageH, onOpen = {})
                            }
                        }
                        // 3. Shadow on the page being revealed, along the fold.
                        Canvas(Modifier.width(pageW * 2).height(pageH)) {
                            val g = geometry() ?: return@Canvas
                            clipPath(polygonPath(g.flap)) {
                                drawRect(
                                    Brush.linearGradient(
                                        listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent),
                                        start = g.mid, end = g.mid + g.normal * 28.dp.toPx(),
                                    ),
                                )
                            }
                        }
                        // 4. Right page of the current spread: the turning sheet's front, clipped at the fold.
                        Box(
                            Modifier
                                .offset(x = pageW)
                                .graphicsLayer {
                                    val g = geometry()
                                    if (g == null) {
                                        clip = false
                                    } else {
                                        clip = true
                                        shape = polygonShape(g.front.map { it - Offset(pw, 0f) })
                                    }
                                },
                        ) {
                            key(cur, "R") {
                                BookPage(pages[cur], cur, n, left = false, interactive = flat && !dragging, clock, animatePages, pageW, pageH) {
                                    onOpen(cur)
                                }
                            }
                        }
                        // 5. Shadow the lifted sheet casts on the pages below it.
                        Canvas(Modifier.width(pageW * 2).height(pageH)) {
                            val g = geometry() ?: return@Canvas
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent),
                                    start = g.mid, end = g.mid - g.normal * 22.dp.toPx(),
                                ),
                            )
                        }
                        // 6. Back of the turning sheet = the next spread's left page, mirrored across the fold.
                        Box(
                            Modifier
                                .graphicsLayer {
                                    val g = geometry()
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    if (g == null) {
                                        alpha = 0f
                                        clip = true
                                        shape = polygonShape(emptyList())
                                    } else {
                                        alpha = 1f
                                        rotationZ = g.backRotationDeg
                                        translationX = g.backTranslation.x
                                        translationY = g.backTranslation.y
                                        clip = true
                                        shape = polygonShape(g.flap.map { Offset(2f * pw - it.x, it.y) })
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    // Curl shading: darker along the fold, fading over the sheet.
                                    val g = geometry() ?: return@drawWithContent
                                    val m = Offset(2f * pw - g.mid.x, g.mid.y)
                                    val nn = Offset(-g.normal.x, g.normal.y)
                                    drawRect(
                                        Brush.linearGradient(
                                            listOf(Color.Black.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f), Color.Transparent),
                                            start = m, end = m + nn * (pw * 0.45f),
                                        ),
                                    )
                                },
                        ) {
                            key(next, "L-back") {
                                BookPage(pages[next], next, n, left = true, interactive = false, clock, animatePages, pageW, pageH, onOpen = {})
                            }
                        }
                        // 7. Gold sparkles twinkling along the fold while the page turns (not with reduced motion).
                        if (animatePages) {
                            Canvas(Modifier.width(pageW * 2).height(pageH)) {
                                val g = geometry() ?: return@Canvas
                                drawFoldSparkles(g, fv, clock.value, pw, ph)
                            }
                        }
                    }
                }
                // 3. Two silk ribbon bookmarks (red and gold) hanging out of the book, swaying a little.
                for ((k, rib) in RibbonSpecs.withIndex()) {
                    Canvas(
                        Modifier
                            .offset(x = bookW / 2 + rib.x, y = coverTop + coverH - 6.dp)
                            .width(rib.width)
                            .height(rib.height)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                if (animatePages) rotationZ = sin(2f * PI.toFloat() * clock.value / RibbonPeriodS + k * 1.7f) * 6f
                            },
                    ) { drawRibbon(rib.light, rib.dark) }
                }
                }
                // 4. Gold dust floating in the lamp light (in front of the book; off with reduced motion).
                if (animatePages) {
                    Canvas(Modifier.matchParentSize()) { drawGoldDust(clock.value) }
                }
            }
            Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(n) { i ->
                    Box(
                        Modifier
                            .height(6.dp)
                            .width(if (i == shown) 18.dp else 6.dp)
                            .background(if (i == shown) GoldLine else Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)),
                    )
                }
            }
        }
    }
}

/** A coloured ribbon tab sticking out of the book's right edge; tap to open that category's spread. */
@Composable
private fun BookTab(icon: ImageVector?, color: Color, selected: Boolean, label: String, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp)
    Box(
        modifier
            .shadow(if (selected) 5.dp else 2.dp, shape)
            .background(Brush.horizontalGradient(listOf(lerp(color, Color.Black, 0.35f), color)), shape)
            .border(if (selected) 1.5.dp else 0.75.dp, GoldLine.copy(alpha = if (selected) 1f else 0.6f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (icon != null) {
            Icon(
                icon, contentDescription = label,
                tint = if (selected) Color.White else Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(end = if (selected) 4.dp else 2.dp).size(if (selected) 14.dp else 12.dp),
            )
        }
    }
}

/** One page of a spread on cream paper: the category picture (left) or title, subtitle and star button (right). */
@Composable
private fun BookPage(
    spec: BookPageSpec,
    index: Int,
    count: Int,
    left: Boolean,
    interactive: Boolean,
    clock: State<Float>,
    animate: Boolean,
    width: Dp,
    height: Dp,
    onOpen: () -> Unit,
) {
    // Paper, darker towards the spine (the gutter), lighter at the outer edge.
    val paper = if (left) {
        Brush.horizontalGradient(0f to Paper, 0.8f to Paper, 1f to PaperShade)
    } else {
        Brush.horizontalGradient(0f to PaperShade, 0.2f to Paper, 1f to Paper)
    }
    Box(
        Modifier
            .width(width)
            .height(height)
            .background(paper)
            .drawBehind { drawPageFrame(left) },
    ) {
        if (left) {
            // The picture as a gold-framed plate, drifting very slowly so the page feels alive.
            val plate = RoundedCornerShape(10.dp)
            Box(Modifier.fillMaxSize().padding(start = 8.dp, end = 11.dp, top = 8.dp, bottom = 8.dp)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .shadow(4.dp, plate)
                        .clip(plate)
                        .border(1.5.dp, GoldLine, plate),
                ) {
                    key(spec.art) {
                        Image(
                            painterResource(spec.art),
                            contentDescription = spec.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = 1.1f
                                scaleY = 1.1f
                                if (animate) {
                                    val t = clock.value
                                    translationX = sin(t * 0.3f) * 6.dp.toPx()
                                    translationY = cos(t * 0.23f) * 3.dp.toPx()
                                }
                            },
                        )
                    }
                    // Soft light from above and a little depth at the foot of the picture.
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.08f), 0.35f to Color.Transparent,
                                0.8f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.2f),
                            ),
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val toyFont = ToyFont()
                // Title: each Tamil letter on its own coloured toy block (flip in when the page lands, then hop in turn).
                ToyBlockTitle(spec.title, toyFont, clock, animate)
                Spacer(Modifier.height(5.dp))
                // Gold flourish under the title.
                Canvas(Modifier.fillMaxWidth(0.62f).height(8.dp)) { drawFlourish() }
                Spacer(Modifier.height(5.dp))
                Text(
                    spec.subtitle,
                    style = TextStyle(
                        fontFamily = toyFont, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 17.sp,
                        color = Color(0xFF3A5A40), textAlign = TextAlign.Center,
                    ),
                    maxLines = 3,
                )
                Spacer(Modifier.height(14.dp))
                StarPlayButton(spec.action, interactive, clock, animate && interactive, onOpen)
                Spacer(Modifier.height(4.dp))
                Text(
                    spec.action,
                    color = Color(0xFFE76F51),
                    fontFamily = toyFont,
                    fontSize = if (spec.action.length > 12) 13.sp else 15.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Catamaran (Tamil display face, SIL OFL 1.1), bundled as a variable font in composeResources/font. */
@Composable
internal fun ToyFont(): FontFamily = FontFamily(
    Font(Res.font.catamaran_variable, FontWeight.ExtraBold),
    Font(Res.font.catamaran_variable, FontWeight.Black),
)

private val ToyColors = listOf(
    Color(0xFFE63946), Color(0xFFF4A261), Color(0xFF2A9D8F), Color(0xFF457B9D),
    Color(0xFF9B5DE5), Color(0xFFFF6F91), Color(0xFF3A86FF),
)

/** Splits a word into whole Tamil letters: a base character plus the vowel signs / virama that follow it. */
internal fun tamilLetters(word: String): List<String> {
    val out = mutableListOf<String>()
    val sb = StringBuilder()
    for (ch in word) {
        val joins = ch.category == CharCategory.NON_SPACING_MARK ||
            ch.category == CharCategory.COMBINING_SPACING_MARK ||
            ch.category == CharCategory.ENCLOSING_MARK ||
            ch == '\u200D' || ch == '\u200C'
        if (!joins && sb.isNotEmpty()) {
            out += sb.toString()
            sb.clear()
        }
        sb.append(ch)
    }
    if (sb.isNotEmpty()) out += sb.toString()
    return out
}

/**
 * The title as a row of toy blocks, one per letter (one row per word). Block size follows the longest word so every
 * title fits the page; colours run through [ToyColors] across the whole title.
 */
@Composable
private fun ToyBlockTitle(title: String, font: FontFamily, clock: State<Float>, animate: Boolean) {
    val words = remember(title) { title.split(' ').filter { it.isNotBlank() }.map { tamilLetters(it) } }
    if (words.isEmpty()) return
    val longest = words.maxOf { it.size }.coerceAtLeast(1)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gap = 4.dp
        val density = LocalDensity.current
        // Start from a square size set by the longest word; wide letters (vowel signs like ை, ோ) get wider blocks.
        // Measure the real letter widths and shrink everything evenly until every word's row fits the page.
        val startBlock = ((maxWidth - gap * (longest - 1)) / longest).coerceAtMost(40.dp)
        val scale = remember(title, maxWidth, font) {
            val startFont = with(density) { (startBlock * 0.5f).toSp() }
            val pad = with(density) { 8.dp.toPx() }
            val blockPx = with(density) { startBlock.toPx() }
            val gapPx = with(density) { gap.toPx() }
            val avail = with(density) { maxWidth.toPx() }
            val widths = words.map { w ->
                w.map { l ->
                    measurer.measure(l, TextStyle(fontFamily = font, fontWeight = FontWeight.Black, fontSize = startFont)).size.width.toFloat()
                }
            }
            var sc = 1f
            repeat(5) {
                val widest = widths.maxOf { ws -> ws.sumOf { maxOf(blockPx * sc, it * sc + pad).toDouble() }.toFloat() + gapPx * (ws.size - 1) }
                if (widest <= avail) return@repeat
                sc *= avail / widest
            }
            sc
        }
        val block = startBlock * scale
        val fontSize = with(density) { (startBlock * 0.5f * scale).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var index = 0
            words.forEach { letters ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    letters.forEach { letter ->
                        ToyBlock(letter, index++, block, fontSize, font, clock, animate)
                    }
                }
            }
        }
    }
}

/** One coloured block: flips up onto the page (staggered by [index]) and then hops in turn every 4 s. */
@Composable
private fun ToyBlock(
    letter: String, index: Int, size: Dp, fontSize: TextUnit, font: FontFamily, clock: State<Float>, animate: Boolean,
    colors: List<Color> = ToyColors, hop: Dp = 12.dp, corner: Dp = 8.dp,
) {
    val flip = remember { Animatable(if (animate) -90f else 0f) }
    LaunchedEffect(Unit) {
        if (animate) {
            delay(120L + 150L * index)
            flip.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 260f))
        }
    }
    val shape = RoundedCornerShape(corner)
    val colour = colors[index % colors.size]
    Box(
        Modifier
            .widthIn(min = size)
            .height(size * 1.08f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                cameraDistance = 10f * density
                rotationX = flip.value
                alpha = ((flip.value + 90f) / 40f).coerceIn(0f, 1f)
                if (animate) {
                    val c = 4f
                    val phase = (((clock.value - index * 0.15f) % c) + c) % c / c
                    if (phase in 0.55f..0.7f) translationY = -hop.toPx() * sin(PI.toFloat() * (phase - 0.55f) / 0.15f)
                }
            }
            // Painted soft shadow under the block. A real .shadow() elevation here cost a Skia shadow pass per block on
            // every frame (≈45 moving blocks on Home), which made the whole screen stutter.
            .drawBehind {
                val r = CornerRadius(corner.toPx())
                val d = 1.dp.toPx()
                val s = this.size // (the block's `size: Dp` parameter shadows the draw size)
                drawRoundRect(Color.Black.copy(alpha = 0.10f), Offset(-d, d), Size(s.width + 2 * d, s.height + 2 * d), r)
                drawRoundRect(Color.Black.copy(alpha = 0.16f), Offset(0f, 2 * d), s, r)
            }
            // Block colour with a darker strip along the base (the block's lower edge).
            .background(
                Brush.verticalGradient(
                    0f to colour, 0.86f to colour,
                    0.86f to lerp(colour, Color.Black, 0.22f), 1f to lerp(colour, Color.Black, 0.22f),
                ),
                shape,
            )
            .padding(horizontal = 4.dp, vertical = 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter,
            style = TextStyle(
                fontFamily = font, fontWeight = FontWeight.Black, fontSize = fontSize, color = Color.White,
                shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 2f), 0f),
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Colour sets for the toy-block section headings on Home (one per row, so each row has its own look). */
internal object ToyPalettes {
    val Sunset = listOf(Color(0xFFE63946), Color(0xFFF4A261), Color(0xFFFFB703), Color(0xFFFB8500))
    val Royal = listOf(Color(0xFF9B5DE5), Color(0xFFF15BB5), Color(0xFFFF6F91), Color(0xFF7B2CBF))
    val Ocean = listOf(Color(0xFF2A9D8F), Color(0xFF3A86FF), Color(0xFF00B4D8), Color(0xFF457B9D))
    val Garden = listOf(Color(0xFF43AA8B), Color(0xFF90BE6D), Color(0xFFF9C74F), Color(0xFFF8961E))
}

/**
 * A section heading written on small coloured toy blocks, one per Tamil letter (letters are whole graphemes, so Tamil
 * stays joined). The blocks flip up one by one when the heading appears, then hop in turn every 4 s, like the
 * storybook title. Words wrap onto a new line as whole words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ToyBlockHeading(title: String, colors: List<Color>, modifier: Modifier = Modifier, block: Dp = 25.dp) {
    val animate = !platformIsReduceMotionEnabled()
    val clock: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "headingClock").animateFloat(
            0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "headingClockValue",
        )
    } else remember { mutableFloatStateOf(0f) }
    val font = ToyFont()
    val words = remember(title) { title.split(' ').filter { it.isNotBlank() }.map { tamilLetters(it) } }
    val fontSize = with(LocalDensity.current) { (block * 0.56f).toSp() }
    FlowRow(
        modifier.clearAndSetSemantics { contentDescription = title; heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        var index = 0
        words.forEach { letters ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                letters.forEach { letter ->
                    ToyBlock(letter, index++, block, fontSize, font, clock, animate, colors, hop = 6.dp, corner = 6.dp)
                }
            }
        }
    }
}

/** Glossy rounded gold star with a white play triangle (Tamixa star style): the page's tappable button. */
@Composable
private fun StarPlayButton(label: String, enabled: Boolean, clock: State<Float>, animate: Boolean, onClick: () -> Unit) {
    Canvas(
        Modifier
            .size(62.dp)
            .graphicsLayer {
                if (animate) {
                    // Hops up and lands once every 1.6 s (the toy-block title's rhythm).
                    val phase = (clock.value % 1.6f) / 1.6f
                    if (phase < 0.6f) translationY = -14.dp.toPx() * sin(PI.toFloat() * phase / 0.6f)
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
    ) {
        val c = Offset(size.width / 2f, size.height * 0.52f)
        val r = size.minDimension * 0.5f
        // Soft drop shadow on the paper.
        drawOval(Color.Black.copy(alpha = 0.18f), Offset(c.x - r * 0.7f, size.height - r * 0.22f), Size(r * 1.4f, r * 0.22f))
        val outer = roundedStar(c, r, r * 0.5f)
        drawPath(outer, Brush.verticalGradient(listOf(Color(0xFFFFC94A), Color(0xFFE08A00)), c.y - r, c.y + r))
        val inner = roundedStar(Offset(c.x, c.y + r * 0.02f), r * 0.84f, r * 0.42f)
        drawPath(
            inner,
            Brush.radialGradient(listOf(Color(0xFFFFF1A8), Color(0xFFFFC21A), Color(0xFFF5A000)), Offset(c.x, c.y - r * 0.25f), r),
        )
        // Gloss on the upper half.
        clipPath(inner) {
            drawOval(Color.White.copy(alpha = 0.28f), Offset(c.x - r * 0.55f, c.y - r * 0.85f), Size(r * 1.1f, r * 0.7f))
        }
        // Play triangle.
        val t = r * 0.3f
        val tri = Path().apply {
            moveTo(c.x - t * 0.75f, c.y - t)
            lineTo(c.x + t * 1.05f, c.y)
            lineTo(c.x - t * 0.75f, c.y + t)
            close()
        }
        drawPath(tri, Color(0xFFB86E00).copy(alpha = 0.35f), style = Stroke(r * 0.12f))
        drawPath(tri, Color.White)
    }
}

/** Five-pointed star with softly rounded tips. */
private fun roundedStar(c: Offset, outerR: Float, innerR: Float): Path {
    val pts = List(10) { i ->
        val rad = if (i % 2 == 0) outerR else innerR
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        Offset(c.x + cos(a) * rad, c.y + sin(a) * rad)
    }
    val path = Path()
    for (i in pts.indices) {
        val v = pts[i]
        val prev = pts[(i + 9) % 10]
        val next = pts[(i + 1) % 10]
        val k = if (i % 2 == 0) 0.24f else 0.12f
        val a = v + (prev - v) * k
        val b = v + (next - v) * k
        if (i == 0) path.moveTo(a.x, a.y) else path.lineTo(a.x, a.y)
        path.quadraticTo(v.x, v.y, b.x, b.y)
    }
    path.close()
    return path
}

/** Thin gold frame inside the page with small corner diamonds, leaving the gutter side open. */
private fun DrawScope.drawPageFrame(left: Boolean) {
    val inset = 6.dp.toPx()
    val gutter = 14.dp.toPx()
    val x0 = if (left) inset else gutter
    val x1 = size.width - if (left) gutter else inset
    val y0 = inset
    val y1 = size.height - inset
    val stroke = 1.dp.toPx()
    val gold = GoldDeep.copy(alpha = 0.55f)
    drawRect(gold, Offset(x0, y0), Size(x1 - x0, y1 - y0), style = Stroke(stroke))
    // Second, finer line just inside: a double rule, as in an old printed book.
    val g = 2.5.dp.toPx()
    drawRect(GoldDeep.copy(alpha = 0.3f), Offset(x0 + g, y0 + g), Size(x1 - x0 - 2 * g, y1 - y0 - 2 * g), style = Stroke(0.6.dp.toPx()))
    val d = 3.dp.toPx()
    for (p in listOf(Offset(x0, y0), Offset(x1, y0), Offset(x0, y1), Offset(x1, y1))) {
        val diamond = Path().apply {
            moveTo(p.x, p.y - d); lineTo(p.x + d, p.y); lineTo(p.x, p.y + d); lineTo(p.x - d, p.y); close()
        }
        drawPath(diamond, GoldLine)
    }
}

/**
 * Cover extras (Royal gold): leather grain and light, a gold stitch line, the page block under the open pages with a
 * gilded bottom edge, and curled gold corner pieces.
 */
private fun DrawScope.drawCover(m: Float, pw: Float, ph: Float) {
    // Leather: light from the top-left, darker towards the bottom-right, and a fine fixed grain.
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width * 0.2f, size.height * 0.15f), radius = size.width * 0.55f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.95f), radius = size.width * 0.6f,
        ),
    )
    for (i in 0 until LeatherGrainCount) {
        val p = Offset(sparkleHash(i, 7) * size.width, sparkleHash(i, 8) * size.height)
        val light = sparkleHash(i, 9) > 0.5f
        drawCircle(
            (if (light) Color.White else Color.Black).copy(alpha = if (light) 0.05f else 0.09f),
            (0.6f + sparkleHash(i, 10)).dp.toPx(), p,
        )
    }
    val inset = 3.dp.toPx()
    drawRoundRect(
        GoldLine.copy(alpha = 0.55f), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2),
        CornerRadius(11.dp.toPx()), style = Stroke(0.8.dp.toPx()),
    )
    // Gold stitching just inside the edge.
    val st = 5.5.dp.toPx()
    drawRoundRect(
        GoldLine.copy(alpha = 0.8f), Offset(st, st), Size(size.width - st * 2, size.height - st * 2),
        CornerRadius(9.dp.toPx()),
        style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
    )
    // Paper block: page edges peeking out at the sides, and a stack of edges under the pages that dips at the spine.
    val left = (size.width - 2f * pw) / 2f
    val bottom = m + ph
    val spineX = size.width / 2f
    val layers = 4
    for (i in layers downTo 1) {
        val d = i * 1.4.dp.toPx()
        val sag = 3.dp.toPx()
        val path = Path().apply {
            moveTo(left - d * 0.6f, m + d * 0.3f)
            lineTo(left - d * 0.6f, bottom + d)
            quadraticTo(spineX - pw * 0.5f, bottom + d + sag * 0.3f, spineX, bottom + d + sag)
            quadraticTo(spineX + pw * 0.5f, bottom + d + sag * 0.3f, left + 2f * pw + d * 0.6f, bottom + d)
            lineTo(left + 2f * pw + d * 0.6f, m + d * 0.3f)
            close()
        }
        // The outermost sheet edge is gilded, like a treasured book.
        val fill = if (i == layers) {
            Brush.horizontalGradient(
                0f to GoldDeep, 0.2f to GoldPale, 0.45f to GoldLine, 0.7f to GoldPale, 1f to GoldDeep,
                startX = left, endX = left + 2f * pw,
            )
        } else {
            SolidColor(if (i % 2 == 0) PaperEdge else Paper)
        }
        drawPath(path, fill)
    }
}

/** Curled gold corner pieces, drawn over the pages' corners like metal corner protectors. */
private fun DrawScope.drawCoverCorners() {
    val e = 2.dp.toPx()
    val s = 34.dp.toPx() / 60f
    for ((cx, cy) in listOf(e to e, size.width - e to e, e to size.height - e, size.width - e to size.height - e)) {
        drawCornerPiece(Offset(cx, cy), if (cx < size.width / 2f) 1f else -1f, if (cy < size.height / 2f) 1f else -1f, s)
    }
}

private const val LeatherGrainCount = 140

/**
 * One gold corner piece: a curved gold plate along both edges with an engraved curl and two studs. Drawn in a 60-unit
 * box from [corner], mirrored by [sx]/[sy] (±1) and scaled by [s] px per unit.
 */
private fun DrawScope.drawCornerPiece(corner: Offset, sx: Float, sy: Float, s: Float) {
    fun p(x: Float, y: Float) = Offset(corner.x + sx * x * s, corner.y + sy * y * s)
    val plate = Path().apply {
        val a = p(0f, 0f); moveTo(a.x, a.y)
        val b = p(58f, 0f); lineTo(b.x, b.y)
        val c1 = p(48f, 6f); val c2 = p(36f, 8f); val c3 = p(26f, 18f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
        val d1 = p(16f, 28f); val d2 = p(8f, 42f); val d3 = p(0f, 58f); cubicTo(d1.x, d1.y, d2.x, d2.y, d3.x, d3.y)
        close()
    }
    drawPath(plate, Color.Black.copy(alpha = 0.35f), style = Stroke(2.dp.toPx()))
    drawPath(plate, Brush.linearGradient(listOf(GoldPale, GoldLine, GoldDeep), start = p(0f, 0f), end = p(40f, 40f)))
    val curl = Path().apply {
        val a = p(9f, 9f); moveTo(a.x, a.y)
        val b1 = p(24f, 9f); val b2 = p(33f, 16f); val b3 = p(34f, 26f); cubicTo(b1.x, b1.y, b2.x, b2.y, b3.x, b3.y)
        val c1 = p(35f, 35f); val c2 = p(27f, 39f); val c3 = p(23f, 33f); cubicTo(c1.x, c1.y, c2.x, c2.y, c3.x, c3.y)
        val d1 = p(20f, 28f); val d2 = p(25f, 23f); val d3 = p(28f, 27f); cubicTo(d1.x, d1.y, d2.x, d2.y, d3.x, d3.y)
    }
    drawPath(curl, GoldEngrave, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    drawCircle(GoldPale, 2.2.dp.toPx(), p(62f, 4f))
    drawCircle(GoldPale, 2.2.dp.toPx(), p(4f, 62f))
}

/**
 * Twinkling gold sparkles scattered along the fold line of a turning page, drifting a little off the paper. They are
 * strongest mid-turn and fade out as the page lands ([f] = turn progress). Positions come from a fixed per-sparkle
 * hash, so nothing is allocated per frame beyond the star paths.
 */
private fun DrawScope.drawFoldSparkles(g: Fold, f: Float, time: Float, pw: Float, ph: Float) {
    val strength = sin(PI.toFloat() * f.coerceIn(0f, 1f))
    if (strength <= 0.02f) return
    val dir = Offset(-g.normal.y, g.normal.x) // along the fold
    val reach = ph * 1.2f
    for (i in 0 until SparkleCount) {
        val h1 = sparkleHash(i, 1)
        val h2 = sparkleHash(i, 2)
        val h3 = sparkleHash(i, 3)
        val along = (h1 - 0.5f) * reach
        val drift = (4.dp.toPx() + h2 * 22.dp.toPx()) * strength
        val p = g.mid + dir * along + g.normal * drift
        if (p.x < -8f || p.x > 2f * pw + 8f || p.y < -8f || p.y > ph + 8f) continue
        val twinkle = 0.5f + 0.5f * sin(time * (5f + 4f * h3) + h1 * 20f)
        val a = (strength * twinkle).coerceIn(0f, 1f)
        if (a < 0.05f) continue
        val r = (2.5f + 4f * h2).dp.toPx() * (0.6f + 0.4f * twinkle)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF3C4).copy(alpha = 0.55f * a), Color.Transparent), p, r * 2.2f),
            r * 2.2f, p,
        )
        val star = Path().apply {
            moveTo(p.x, p.y - r); lineTo(p.x + r * 0.22f, p.y - r * 0.22f)
            lineTo(p.x + r, p.y); lineTo(p.x + r * 0.22f, p.y + r * 0.22f)
            lineTo(p.x, p.y + r); lineTo(p.x - r * 0.22f, p.y + r * 0.22f)
            lineTo(p.x - r, p.y); lineTo(p.x - r * 0.22f, p.y - r * 0.22f)
            close()
        }
        drawPath(star, Color(0xFFFFE08A).copy(alpha = a))
        drawCircle(Color.White.copy(alpha = a), r * 0.22f, p)
    }
}

private const val SparkleCount = 14

/** Stable pseudo-random 0..1 for sparkle [i] (channel [k]). */
private fun sparkleHash(i: Int, k: Int): Float {
    var x = i * 374761393 + k * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65535f
}

/**
 * Warm glow of a reading lamp behind the book, and the book's soft shadow on the table below it. [lift] (0..1) is how
 * far the book has floated up: its shadow gets narrower and fainter.
 */
private fun DrawScope.drawLampAndTable(bookW: Float, coverH: Float, lift: Float) {
    val glowC = Offset(bookW / 2f, coverH * 0.4f)
    scale(scaleX = 1f, scaleY = 0.85f, pivot = glowC) {
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFFFC46B).copy(alpha = 0.42f), Color(0xFFFFB347).copy(alpha = 0.14f), Color.Transparent),
                center = glowC, radius = bookW * 0.82f,
            ),
            radius = bookW * 0.82f, center = glowC,
        )
    }
    val shadowC = Offset(bookW / 2f, coverH + 3.dp.toPx())
    scale(scaleX = 1f - 0.14f * lift, scaleY = 0.07f, pivot = shadowC) {
        drawCircle(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.7f * (1f - 0.45f * lift)), Color.Transparent), center = shadowC, radius = bookW * 0.58f),
            radius = bookW * 0.58f, center = shadowC,
        )
    }
}

/** A thin gold rule with a small wave and a ring in the middle, used under the page title. */
private fun DrawScope.drawFlourish() {
    val w = size.width
    val cy = size.height / 2f
    val r = size.height * 0.32f
    val waveW = size.height * 2.2f
    val color = GoldDeep.copy(alpha = 0.75f)
    val stroke = Stroke(1.dp.toPx(), cap = StrokeCap.Round)
    drawLine(color, Offset(0f, cy), Offset(w / 2f - waveW, cy), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w / 2f + waveW, cy), Offset(w, cy), stroke.width, StrokeCap.Round)
    val wave = Path().apply {
        moveTo(w / 2f - waveW, cy)
        cubicTo(w / 2f - waveW * 0.6f, cy - size.height * 0.5f, w / 2f - waveW * 0.3f, cy - size.height * 0.5f, w / 2f - r, cy)
        moveTo(w / 2f + r, cy)
        cubicTo(w / 2f + waveW * 0.3f, cy + size.height * 0.5f, w / 2f + waveW * 0.6f, cy + size.height * 0.5f, w / 2f + waveW, cy)
    }
    drawPath(wave, color, style = stroke)
    drawCircle(color, r, Offset(w / 2f, cy), style = stroke)
    drawCircle(GoldLine, r * 0.4f, Offset(w / 2f, cy))
}

/**
 * Specks of gold dust drifting and twinkling in the lamp light. Positions come from the fixed per-speck hash and the
 * 60 s [time] clock, so nothing is allocated per frame.
 */
private fun DrawScope.drawGoldDust(time: Float) {
    val tau = 2f * PI.toFloat()
    for (i in 0 until GoldDustCount) {
        val h1 = sparkleHash(i, 11)
        val h2 = sparkleHash(i, 12)
        val h3 = sparkleHash(i, 13)
        // Whole cycles per 60 s, so the loop has no jump.
        val sx = (2 + (h3 * 4).toInt()) * tau / 60f
        val sy = (3 + (h1 * 4).toInt()) * tau / 60f
        val p = Offset(
            h1 * size.width + sin(time * sx + h2 * 9f) * 14.dp.toPx(),
            h2 * size.height * 0.9f + cos(time * sy + h3 * 7f) * 10.dp.toPx(),
        )
        val twinkle = 0.5f + 0.5f * sin(time * (8 + (h2 * 6).toInt()) * tau / 60f + h1 * 20f)
        val r = (0.8f + 1.4f * h3).dp.toPx()
        drawCircle(Color(0xFFFFE27A).copy(alpha = 0.22f * twinkle), r * 3.2f, p)
        drawCircle(Color(0xFFFFF6C8).copy(alpha = 0.85f * twinkle), r, p)
    }
}

private const val GoldDustCount = 12

/** Silk ribbon bookmark with a V-cut end ([dark] edges, [light] middle). */
private fun DrawScope.drawRibbon(light: Color, dark: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, h)
        lineTo(w / 2f, h - w * 0.55f)
        lineTo(0f, h)
        close()
    }
    drawPath(path, Brush.horizontalGradient(listOf(dark, light, dark)))
    drawLine(Color.White.copy(alpha = 0.18f), Offset(w * 0.35f, 0f), Offset(w * 0.35f, h - w * 0.5f), 1.dp.toPx())
}

private fun DrawScope.drawGoldStar(center: Offset, r: Float) {
    val path = Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        val p = Offset(center.x + cos(a) * rad, center.y + sin(a) * rad)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, GoldLine)
}

// ---------- Page-curl geometry (book coordinates: left page x 0..pw, right page pw..2pw, y 0..ph) ----------

/** Height of the lifted corner on its natural path for progress [f]: it rises a little mid-turn. */
internal fun arcY(f: Float, ph: Float): Float = ph - sin(PI.toFloat() * f) * ph * 0.16f

/**
 * Fold state for progress [f]; null when the page lies flat.
 * [front]: part of the right page still lying on the spine side (shown as is). [flap]: the part beyond the fold
 * (lifted; the next page shows there). [mid]/[normal]: a point on the fold and its unit normal pointing at the flap.
 * [backRotationDeg]/[backTranslation]: how to place the back face (the next left page) so it lies on the reflected
 * flap — reflecting across the spine and then across the fold is a rotation plus a shift.
 */
internal class Fold(
    val front: List<Offset>,
    val flap: List<Offset>,
    val mid: Offset,
    val normal: Offset,
    val backRotationDeg: Float,
    val backTranslation: Offset,
)

internal fun fold(f: Float, liftPx: Float, pw: Float, ph: Float): Fold? {
    if (f <= 0.0005f) return null
    val corner = Offset(2f * pw, ph)
    // Lifted corner on its arc (plus the finger's height), kept within reach of the spine like real paper.
    var c = Offset(pw + pw * cos(PI.toFloat() * f), arcY(f, ph) + liftPx)
    val spineBottom = Offset(pw, ph)
    val d = c - spineBottom
    val len = sqrt(d.x * d.x + d.y * d.y)
    if (len > pw) c = spineBottom + d * (pw / len)
    // ...and within a page diagonal of the spine's top, so the sheet never pokes out above the book.
    val spineTop = Offset(pw, 0f)
    val diag = sqrt(pw * pw + ph * ph)
    val dt = c - spineTop
    val lenTop = sqrt(dt.x * dt.x + dt.y * dt.y)
    if (lenTop > diag) c = spineTop + dt * (diag / lenTop)
    // ...and low enough that the flap's top corner, mirrored across the fold, stays on the page. Sliding the corner
    // down to the bottom edge makes the fold vertical (mirrored top corner exactly at y = 0), so a safe height exists.
    if (mirroredTopY(c, corner, pw) < 0f) {
        var safe = 1f
        var unsafe = 0f
        repeat(16) {
            val t = (safe + unsafe) / 2f
            if (mirroredTopY(Offset(c.x, c.y + (ph - c.y) * t), corner, pw) < 0f) unsafe = t else safe = t
        }
        c = Offset(c.x, c.y + (ph - c.y) * safe)
    }
    val oc = corner - c
    val ocLen = sqrt(oc.x * oc.x + oc.y * oc.y)
    if (ocLen < 0.5f) return null
    val normal = oc / ocLen
    val mid = (corner + c) / 2f
    val rect = listOf(Offset(pw, 0f), Offset(2f * pw, 0f), Offset(2f * pw, ph), Offset(pw, ph))
    val front = clipHalfPlane(rect, mid, normal, keepPositive = false)
    val flap = clipHalfPlane(rect, mid, normal, keepPositive = true)
    // T = reflect(fold) ∘ reflect(spine). Linear part A = (I − 2nnᵀ)·diag(−1, 1); translation = T(0, 0).
    val a00 = -(1f - 2f * normal.x * normal.x)
    val a10 = -(-2f * normal.x * normal.y)
    val rotation = atan2(a10, a00) * 180f / PI.toFloat()
    val origin = reflect(Offset(2f * pw, 0f), mid, normal) // S(0,0) = (2pw, 0), then across the fold
    return Fold(front, flap, mid, normal, rotation, origin)
}

/** Height of the right page's top-outer corner (2pw, 0) after folding the bottom corner onto [c]. */
private fun mirroredTopY(c: Offset, corner: Offset, pw: Float): Float {
    val oc = corner - c
    val len = sqrt(oc.x * oc.x + oc.y * oc.y)
    if (len < 0.5f) return 0f
    return reflect(Offset(2f * pw, 0f), (corner + c) / 2f, oc / len).y
}

private fun reflect(p: Offset, m: Offset, n: Offset): Offset {
    val dist = (p.x - m.x) * n.x + (p.y - m.y) * n.y
    return Offset(p.x - 2f * dist * n.x, p.y - 2f * dist * n.y)
}

/** Sutherland–Hodgman clip of a convex polygon by the half-plane (p − m)·n ≥ 0 (or ≤ 0). */
internal fun clipHalfPlane(poly: List<Offset>, m: Offset, n: Offset, keepPositive: Boolean): List<Offset> {
    if (poly.isEmpty()) return poly
    val sign = if (keepPositive) 1f else -1f
    fun side(p: Offset) = ((p.x - m.x) * n.x + (p.y - m.y) * n.y) * sign
    val out = ArrayList<Offset>(poly.size + 2)
    for (i in poly.indices) {
        val a = poly[i]
        val b = poly[(i + 1) % poly.size]
        val sa = side(a)
        val sb = side(b)
        if (sa >= 0f) out += a
        if ((sa >= 0f) != (sb >= 0f)) {
            val t = sa / (sa - sb)
            out += Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        }
    }
    return out
}

private fun polygonPath(points: List<Offset>) = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

private fun polygonShape(points: List<Offset>) = GenericShape { _, _ ->
    if (points.isEmpty()) {
        moveTo(0f, 0f); lineTo(0f, 0f); close()
    } else {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }
}
