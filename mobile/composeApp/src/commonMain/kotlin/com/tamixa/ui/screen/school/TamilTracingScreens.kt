package com.tamixa.ui.screen.school

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import com.tamixa.school.TracingProgressRepository
import com.tamixa.school.CheckMode
import com.tamixa.school.HandwritingCheck
import com.tamixa.school.ShapeGrid
import com.tamixa.util.TamixaLog
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.school.TamilTracingLessons
import com.tamixa.school.TracingStage
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette

/*
 * Topic 3 — எழுதிப் பழகுவோம். Phase A: topic card, letter list and the lesson screen shell (stage stepper + writing
 * board). The hand demonstration (B), guided tracing (C), free writing (D) and completion/progress (E) plug into
 * [TracingBoard] per stage.
 */

private val Gutter = 16.dp

/** Bright paper for the writing board (contrast against the navy app). */
private val BoardPaper = Color(0xFFFFF8EC)
private val BoardRule = Color(0xFFB9D3EA)
private val GuideInk = Color(0xFF8A7A66)

private fun Modifier.writingGlass(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    this
        .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.5f), TwilightPalette.gold.copy(alpha = 0.1f))), shape)

@Composable
private fun WritingTopBar(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = Gutter, top = 4.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), tint = TwilightPalette.ivory)
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TwilightPalette.mist)
        }
    }
}

// ---------- Topic card ----------

/** Topic 3 card for [SchoolTamilTopicsScreen]. */
@Composable
internal fun WritingTopicCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .writingGlass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${SchoolStrings.writingTitle()}, ${SchoolStrings.writingSubtitle()}" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF9BE58F), Color(0xFF2E7D32)))),
        ) {
            Icon(Icons.Filled.Draw, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(SchoolStrings.writingTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text(SchoolStrings.writingSubtitle(), style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

// ---------- Letter list ----------

/** Topic 3 home: the 12 vowels; letters without a lesson yet show "Soon". */
@Composable
fun TracingLettersScreen(repository: TracingProgressRepository, onBack: () -> Unit, onOpenLetter: (String) -> Unit) {
    LaunchedEffect(Unit) { repository.load() }
    val progress by repository.progress.collectAsState()
    TracingLetterGrid(
        sections = listOf(TracingLetterSection(null, TamilTracingLessons.LETTERS)),
        perRow = 3,
        isAvailable = TamilTracingLessons::isAvailable,
        isCompleted = progress::isCompleted,
        onBack = onBack,
        onOpenLetter = onOpenLetter,
    )
}

/** A titled group of letters on the letter grid (title null = no heading). */
internal data class TracingLetterSection(val title: String?, val letters: List<String>)

/** Letter grid shared by the Tamil and English handwriting topics. */
@Composable
internal fun TracingLetterGrid(
    sections: List<TracingLetterSection>,
    perRow: Int,
    isAvailable: (String) -> Boolean,
    isCompleted: (String) -> Boolean,
    onBack: () -> Unit,
    onOpenLetter: (String) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 24.dp)) {
            WritingTopBar(title = SchoolStrings.writingTitle(), subtitle = SchoolStrings.writingSubtitle(), onBack = onBack)
            Text(
                SchoolStrings.chooseLetter(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                modifier = Modifier.padding(horizontal = Gutter, vertical = 12.dp),
            )
            sections.forEach { section ->
                if (section.title != null) {
                    Text(
                        section.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TwilightPalette.goldBright,
                        modifier = Modifier.padding(start = Gutter, end = Gutter, top = 14.dp, bottom = 4.dp).semantics { heading() },
                    )
                }
                section.letters.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 6.dp)) {
                        row.forEach { letter ->
                            val available = isAvailable(letter)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .writingGlass()
                                    .clickable(enabled = available, role = Role.Button) { onOpenLetter(letter) }
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = if (available) SchoolStrings.letterLabel(letter) else "${SchoolStrings.letterLabel(letter)}, ${SchoolStrings.comingSoon()}"
                                        if (!available) disabled()
                                    }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    letter,
                                    color = if (available) TwilightPalette.ivory else TwilightPalette.mist.copy(alpha = 0.4f),
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                )
                                if (!available) {
                                    Text(SchoolStrings.comingSoon(), color = TwilightPalette.goldBright.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                                } else if (isCompleted(letter)) {
                                    Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF66BB6A)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Check, SchoolStrings.completed(), tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        // Keep tiles the same size on a short last row.
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

// ---------- Lesson shell ----------

/** One letter's handwriting lesson: Watch, then Trace the dotted letter (checked against its shape). */
@Composable
fun TamilTracingScreen(letter: String, repository: TracingProgressRepository, onBack: () -> Unit, onLetters: () -> Unit) {
    val scope = rememberCoroutineScope()
    TracingLessonScreen(letter, onCompleted = { scope.launch { repository.markCompleted(letter) } }, onBack = onBack, onLetters = onLetters)
}

/** Watch → Trace lesson shared by the Tamil and English handwriting topics; [onCompleted] runs when the trace passes. */
@Composable
internal fun TracingLessonScreen(letter: String, onCompleted: () -> Unit, onBack: () -> Unit, onLetters: () -> Unit) {
    var stageName by rememberSaveable(letter) { mutableStageName(TracingStage.Watch) }
    var finished by rememberSaveable(letter) { androidx.compose.runtime.mutableStateOf(false) }
    val stage = TracingStage.valueOf(stageName)
    // The letter's shape as a small grid, drawn exactly like the dotted guide (same font, size and centring).
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Letter size on the board as a share of its side: smaller for wide letters (ஐ, ஔ) so they fit.
    val letterSize = remember(letter, density) { letterSizeFraction(letter, measurer, density) }
    val letterShape = remember(letter, density, letterSize) { renderLetterShape(letter, letterSize, measurer, density) }
    // Gentle "not yet" message after a check that did not pass; cleared when the child writes again.
    var notYet by remember(letter) { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // Finger ink for tracing (kept while switching stages).
    val traceInk = remember(letter) { InkState() }
    val ink = if (stage == TracingStage.Trace) traceInk else null
    LaunchedEffect(stage, ink?.strokes?.size) { notYet = null }

    /** True when the ink looks like the letter; otherwise shows a gentle hint. */
    fun inkMatches(target: InkState, mode: CheckMode, hint: String): Boolean {
        val strokes = target.strokes.map { st -> st.map { it.x to it.y } }
        val score = HandwritingCheck.score(letterShape, strokes, mode)
        TamixaLog.d("TamilTracing", "Shape check $mode: precision=${score.precision} coverage=${score.coverage} passed=${score.passed}")
        if (!score.passed) notYet = hint
        return score.passed
    }
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            WritingTopBar(title = "'$letter' ${SchoolStrings.writingTitle()}", subtitle = SchoolStrings.stepOf(stage.ordinal + 1, TracingStage.entries.size), onBack = onBack)
            StageStepper(current = stage, onSelect = { stageName = it.name }, modifier = Modifier.padding(horizontal = Gutter, vertical = 8.dp))
            Text(
                notYet ?: when (stage) {
                    TracingStage.Watch -> SchoolStrings.stageWatchHint()
                    TracingStage.Trace -> SchoolStrings.stageTraceHint()
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (notYet != null) Color(0xFFFFB27A) else TwilightPalette.goldBright,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 6.dp),
            )
            // The board takes the remaining height, square, centred.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp), contentAlignment = Alignment.Center) {
                val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                TracingBoard(letter = letter, letterSize = letterSize, stage = stage, ink = ink, modifier = Modifier.size(side))
            }
            if (ink != null) {
                // Board tools: Undo the last stroke, or Retry from a clean board.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter)) {
                    BoardTool(SchoolStrings.undo(), Icons.AutoMirrored.Filled.Undo, enabled = ink.strokes.isNotEmpty(), onClick = ink::undo, modifier = Modifier.weight(1f))
                    BoardTool(SchoolStrings.retry(), Icons.Filled.Refresh, enabled = ink.strokes.isNotEmpty(), onClick = ink::clear, modifier = Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 12.dp)) {
                if (stage == TracingStage.Watch) {
                    StageButton(
                        text = SchoolStrings.continueStep(),
                        enabled = true,
                        onClick = { stageName = TracingStage.Trace.name },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    // Finish only when the trace follows the dotted letter (shape check); otherwise a gentle error.
                    StageButton(
                        text = SchoolStrings.finishPractice(),
                        enabled = traceInk.strokes.isNotEmpty(),
                        onClick = {
                            if (inkMatches(traceInk, CheckMode.InPlace, SchoolStrings.traceNotYet())) {
                                finished = true
                                onCompleted()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (finished) {
            Box(
                // The dimmed backdrop swallows taps so the board and buttons behind it can't be pressed.
                Modifier
                    .fillMaxSize()
                    .background(TwilightPalette.night.copy(alpha = 0.6f))
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                WritingDoneCard(
                    onReplay = {
                        traceInk.clear()
                        stageName = TracingStage.Watch.name
                        finished = false
                    },
                    onLetters = onLetters,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun WritingDoneCard(onReplay: () -> Unit, onLetters: () -> Unit, modifier: Modifier) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(pop.value)
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(28.dp), spotColor = TwilightPalette.gold)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(2.dp, TwilightPalette.gold.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
            .padding(22.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            listOf(34.dp, 48.dp, 34.dp).forEach { s -> Icon(Icons.Filled.Star, null, tint = TwilightPalette.gold, modifier = Modifier.size(s)) }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            SchoolStrings.writingDone(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.ivory,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(18.dp))
        StageButton(text = SchoolStrings.backToLetters(), enabled = true, onClick = onLetters, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        BoardTool(SchoolStrings.replay(), Icons.Filled.Refresh, enabled = true, onClick = onReplay, modifier = Modifier.fillMaxWidth())
    }
}

private fun mutableStageName(stage: TracingStage) = androidx.compose.runtime.mutableStateOf(stage.name)

@Composable
private fun StageStepper(current: TracingStage, onSelect: (TracingStage) -> Unit, modifier: Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        TracingStage.entries.forEach { s ->
            val active = s == current
            val done = s.ordinal < current.ordinal
            val label = when (s) {
                TracingStage.Watch -> SchoolStrings.stageWatch()
                TracingStage.Trace -> SchoolStrings.stageTrace()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) TwilightPalette.gold else TwilightPalette.glass)
                    .border(1.dp, if (active || done) TwilightPalette.gold else TwilightPalette.mist.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .clickable(role = Role.Tab) { onSelect(s) }
                    .semantics { selected = active }
                    .padding(horizontal = 6.dp),
            ) {
                // Order is shown by position (and "படி n / 3" in the top bar), so the label gets the whole pill.
                Text(
                    label,
                    color = if (active) TwilightPalette.goldText else TwilightPalette.ivory,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StageButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .then(
                if (enabled) Modifier.background(Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep)))
                else Modifier.background(TwilightPalette.glass).border(1.dp, TwilightPalette.mist.copy(alpha = 0.2f), shape),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        val color = if (enabled) TwilightPalette.goldText else TwilightPalette.mist.copy(alpha = 0.4f)
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = color, modifier = Modifier.size(20.dp))
    }
}

/**
 * The writing board: paper with four-line handwriting guides and the letter. Phase A shows the letter as a dotted
 * visual guide only (font outline, NOT stroke data); later phases draw the hand demo, tracing and free writing here.
 */
@Composable
private fun TracingBoard(letter: String, letterSize: Float, stage: TracingStage, ink: InkState?, modifier: Modifier) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(BoardPaper)
            .border(3.dp, TwilightPalette.gold.copy(alpha = 0.7f), RoundedCornerShape(28.dp)),
    ) {
        val side = maxWidth
        // Four-line handwriting guides.
        Canvas(Modifier.fillMaxSize()) {
            val ys = listOf(0.22f, 0.40f, 0.62f, 0.80f)
            ys.forEachIndexed { i, f ->
                val y = size.height * f
                drawLine(
                    if (i == 1 || i == 2) BoardRule else BoardRule.copy(alpha = 0.6f),
                    Offset(size.width * 0.06f, y),
                    Offset(size.width * 0.94f, y),
                    strokeWidth = if (i == 2) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    pathEffect = if (i == 1) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null,
                )
            }
        }
        run {
            Text(
                letter,
                style = TextStyle(
                    color = GuideInk,
                    fontSize = (side.value * letterSize).sp,
                    fontWeight = FontWeight.Normal,
                    drawStyle = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 16f), 0f), cap = androidx.compose.ui.graphics.StrokeCap.Round),
                ),
                maxLines = 1,
            )
        }
        if (ink != null) InkLayer(ink, color = TraceInk, modifier = Modifier.fillMaxSize())
    }
}

/** The guide letter's usual font size as a share of the board side (also used for the shape grid). */
private const val LETTER_SIZE = 0.62f
/** Wide letters are shrunk so they span at most this share of the board. */
private const val MAX_LETTER_WIDTH = 0.8f
private const val SHAPE_GRID = 96

/** Draws the letter into a SHAPE_GRID x SHAPE_GRID grid, sized and centred like the board's guide letter. */
private fun renderLetterShape(letter: String, letterSize: Float, measurer: TextMeasurer, density: Density): ShapeGrid {
    val n = SHAPE_GRID
    // A board n px wide is n / density dp, so the guide's (side.dp * letterSize).sp becomes this size.
    val layout = measureLetter(letter, letterSize, measurer, density)
    val bitmap = ImageBitmap(n, n)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bitmap), Size(n.toFloat(), n.toFloat())) {
        drawRect(Color.White)
        drawText(layout, topLeft = Offset((n - layout.size.width) / 2f, (n - layout.size.height) / 2f))
    }
    val pixels = IntArray(n * n)
    bitmap.readPixels(pixels)
    val grid = ShapeGrid(n)
    for (i in pixels.indices) if ((pixels[i] and 0xFF) < 150) grid.cells[i] = true
    return grid
}

private fun measureLetter(letter: String, letterSize: Float, measurer: TextMeasurer, density: Density) = measurer.measure(
    AnnotatedString(letter),
    style = TextStyle(color = Color.Black, fontSize = (SHAPE_GRID * letterSize / density.density).sp),
    density = density,
)

/** [LETTER_SIZE], reduced for letters wider than [MAX_LETTER_WIDTH] of the board. */
private fun letterSizeFraction(letter: String, measurer: TextMeasurer, density: Density): Float {
    val width = measureLetter(letter, LETTER_SIZE, measurer, density).size.width.toFloat()
    val limit = SHAPE_GRID * MAX_LETTER_WIDTH
    return if (width > limit) LETTER_SIZE * limit / width else LETTER_SIZE
}

private val TraceInk = Color(0xFF1E88E5)

/**
 * Finger strokes on the board, stored in normalized 0..1 board coordinates so they scale with the board
 * (rotation / different screens). Each stroke is one finger-down to finger-up.
 */
class InkState {
    val strokes = mutableStateListOf<List<Offset>>()
    /** Stroke being drawn now. */
    var current by mutableStateOf<List<Offset>>(emptyList())

    fun undo() { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
    fun clear() { strokes.clear(); current = emptyList() }
}

@Composable
private fun InkLayer(ink: InkState, color: Color, modifier: Modifier) {
    Canvas(
        modifier
            .pointerInput(ink) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    fun norm(p: Offset) = Offset((p.x / w).coerceIn(0f, 1f), (p.y / h).coerceIn(0f, 1f))
                    val points = ArrayList<Offset>(128)
                    points.add(norm(down.position))
                    ink.current = points.toList()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        // Skip tiny moves (about 1.5 px) to keep the path light.
                        val p = norm(change.position)
                        val last = points.last()
                        if (kotlin.math.abs(p.x - last.x) * w + kotlin.math.abs(p.y - last.y) * h > 1.5f) {
                            points.add(p)
                            ink.current = points.toList()
                        }
                        change.consume()
                    }
                    // A tap leaves a dot; a stroke keeps its points.
                    ink.strokes.add(if (points.size == 1) listOf(points[0], points[0]) else points.toList())
                    ink.current = emptyList()
                }
            },
    ) {
        val width = (size.minDimension * 0.028f).coerceAtLeast(6.dp.toPx())
        val style = Stroke(width = width, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        fun draw(points: List<Offset>) {
            if (points.isEmpty()) return
            val first = points[0]
            if (points.size == 1 || (points.size == 2 && points[0] == points[1])) {
                drawCircle(color, radius = width / 2, center = Offset(first.x * size.width, first.y * size.height))
                return
            }
            val path = Path()
            path.moveTo(first.x * size.width, first.y * size.height)
            // Smooth: quadratic curves through midpoints.
            for (i in 1 until points.size) {
                val a = points[i - 1]
                val b = points[i]
                path.quadraticTo(a.x * size.width, a.y * size.height, (a.x + b.x) / 2 * size.width, (a.y + b.y) / 2 * size.height)
            }
            val last = points.last()
            path.lineTo(last.x * size.width, last.y * size.height)
            drawPath(path, color, style = style)
        }
        ink.strokes.forEach { draw(it) }
        draw(ink.current)
    }
}

@Composable
private fun BoardTool(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(TwilightPalette.glass)
            .border(1.dp, if (enabled) TwilightPalette.gold.copy(alpha = 0.7f) else TwilightPalette.mist.copy(alpha = 0.2f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        val color = if (enabled) TwilightPalette.goldBright else TwilightPalette.mist.copy(alpha = 0.4f)
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
