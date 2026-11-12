package com.tamixa.ui.screen.abacus

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.abacus.AbacusMethod
import com.tamixa.game.abacus.AbacusProgressStore
import com.tamixa.game.abacus.AbacusSettings
import com.tamixa.game.abacus.AbacusStep
import com.tamixa.game.abacus.AbacusTutorialContent
import com.tamixa.game.abacus.BeadPart
import com.tamixa.game.abacus.Soroban
import com.tamixa.game.abacus.TutorialPage
import com.tamixa.game.memory.MemoryTone
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.components.Pip
import com.tamixa.ui.components.PipMood
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.tamixa.ui.strings.AbacusStrings

/**
 * A lesson: the Soroban basics or one operation. Pages explain with animated beads, play worked examples bead move
 * by bead move, and end with the player's own tries. No timer runs here. Finishing or skipping marks the lesson as
 * seen; it can always be replayed from Learn Abacus.
 */
@Composable
fun AbacusTutorialScreen(
    store: AbacusProgressStore,
    tutorialId: String,
    nextLevel: Int?,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val settings = save.settings
    val animate = abacusAnimate(settings)
    val pages = remember(tutorialId) { AbacusTutorialContent.pages(tutorialId) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var run by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    fun complete() = scope.launch {
        store.markTutorialSeen(tutorialId)
        onDone()
    }
    PlatformBackHandler { if (pageIndex > 0 && !finished) pageIndex-- else onBack() }

    AbacusFrame {
        AbacusPage {
            AbacusTopBar(tutorialTitle(tutorialId), onBack) {
                Text(
                    AbacusStrings.skip(),
                    Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { complete() }.padding(horizontal = 12.dp, vertical = 10.dp),
                    color = AbacusColors.purple, fontWeight = FontWeight.Black, fontSize = 16.sp,
                )
            }
            if (finished) {
                LessonComplete(tutorialId, nextLevel, animate, onReplay = { finished = false; pageIndex = 0; run++ }, onContinue = { complete() })
                return@AbacusPage
            }
            val page = pages[pageIndex]
            Text(AbacusStrings.stepOf(pageIndex + 1, pages.size), color = AbacusColors.muted, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            ThinProgress((pageIndex + 1f) / pages.size, AbacusColors.purple)
            key(pageIndex, run) {
                when (page) {
                    is TutorialPage.Explain -> ExplainPage(page, animate)
                    is TutorialPage.Demo -> DemoPage(page.title, page.steps, settings, autoPlay = animate)
                    is TutorialPage.Try -> TryPage(page, settings)
                    is TutorialPage.Practice -> PracticePage(page, settings)
                    is TutorialPage.FreePlay -> FreePlayPage(page, settings)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusGhostButton(AbacusStrings.previous(), { pageIndex-- }, Modifier.weight(1f), enabled = pageIndex > 0)
                val last = pageIndex == pages.lastIndex
                AbacusButton(
                    if (last) AbacusStrings.finish() else AbacusStrings.next(),
                    { abacusSfx(settings, MemoryTone.Tap); if (last) finished = true else pageIndex++ },
                    Modifier.weight(1f),
                    colors = listOf(AbacusColors.purple, Color(0xFF5B45D6)),
                )
            }
        }
    }
}

@Composable
private fun PipCard(title: String, text: String, mood: PipMood, animate: Boolean) {
    AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.purple, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Pip(mood, 58.dp, animate)
            HGap(10.dp)
            Column(Modifier.weight(1f)) {
                Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = AbacusColors.navy, fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
    }
}

@Composable
private fun ExplainPage(page: TutorialPage.Explain, animate: Boolean) {
    // Start from a clear board and move to the page's beads, so the player sees the beads travel.
    var shown by remember { mutableStateOf(Soroban.empty()) }
    LaunchedEffect(page) {
        if (animate) delay(450)
        shown = page.soroban
    }
    PipCard(page.title, page.text, PipMood.Teaching, animate)
    SorobanBoard(shown, onChange = null, animate = animate, highlightRods = page.rods, highlightPart = page.part, showDigits = true, height = 230.dp)
    Readout(shown.value)
}

/** Plays a worked example: one bead move per step, automatically or step by step. */
@Composable
internal fun DemoPage(title: String, steps: List<AbacusStep>, settings: AbacusSettings, autoPlay: Boolean, height: androidx.compose.ui.unit.Dp = 230.dp) {
    val animate = abacusAnimate(settings)
    var index by remember(steps) { mutableIntStateOf(0) }
    var playing by remember(steps) { mutableStateOf(autoPlay) }
    LaunchedEffect(playing, index) {
        if (!playing) return@LaunchedEffect
        if (index >= steps.lastIndex) { playing = false; return@LaunchedEffect }
        delay(if (steps[index].rod >= 0) 1_500 else 2_300)
        index++
        if (steps[index].rod >= 0) abacusSfx(settings, MemoryTone.Bead)
    }
    val step = steps[index]
    PipCard(title, step.caption, PipMood.Teaching, animate)
    SorobanBoard(
        step.soroban, onChange = null, animate = animate, height = height, showDigits = true,
        highlightRods = if (step.rod >= 0) setOf(step.rod) else emptySet(),
        highlightPart = step.part,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(AbacusStrings.moveOf(index + 1, steps.size), Modifier.weight(1f), color = AbacusColors.muted, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        step.tally?.let {
            Text(
                AbacusStrings.quotientSoFar(it),
                Modifier.clip(RoundedCornerShape(50)).background(AbacusColors.orange.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
                color = AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 14.sp,
            )
        }
        HGap(8.dp)
        Readout(step.soroban.value, compact = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AbacusGhostButton("◀", { playing = false; index = (index - 1).coerceAtLeast(0) }, Modifier.weight(1f), color = AbacusColors.sky, enabled = index > 0)
        AbacusGhostButton(
            when { playing -> AbacusStrings.pause(); index == steps.lastIndex -> AbacusStrings.replay(); else -> AbacusStrings.play() },
            {
                if (playing) playing = false
                else { if (index == steps.lastIndex) index = 0; playing = true }
            },
            Modifier.weight(1.4f), color = AbacusColors.sky,
        )
        AbacusGhostButton(
            "▶",
            { playing = false; index = (index + 1).coerceAtMost(steps.lastIndex); if (steps[index].rod >= 0) abacusSfx(settings, MemoryTone.Bead) },
            Modifier.weight(1f), color = AbacusColors.sky, enabled = index < steps.lastIndex,
        )
    }
}

@Composable
private fun TryPage(page: TutorialPage.Try, settings: AbacusSettings) {
    val animate = abacusAnimate(settings)
    var board by remember { mutableStateOf(Soroban.empty()) }
    val done = board.value == page.target
    LaunchedEffect(done) { if (done) abacusSfx(settings, MemoryTone.Match) }
    PipCard(page.title, if (done) AbacusStrings.brilliantAbacusShows(page.target) else page.text, if (done) PipMood.Celebrating else PipMood.Curious, animate)
    SorobanBoard(board, { board = it; abacusSfx(settings, MemoryTone.Bead) }, animate, height = 230.dp, showDigits = true)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Readout(board.value, Modifier.weight(1f), target = page.target)
        AbacusGhostButton(AbacusStrings.reset(), { board = board.cleared() }, color = AbacusColors.sky)
    }
}

@Composable
private fun PracticePage(page: TutorialPage.Practice, settings: AbacusSettings) {
    val animate = abacusAnimate(settings)
    var board by remember { mutableStateOf(Soroban.empty()) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var showHow by remember { mutableStateOf(false) }
    val question = "${page.a} ${page.op.symbol} ${page.b}"
    AbacusCard(Modifier.fillMaxWidth(), accent = opColor(page.op)) {
        Text(page.title.uppercase(), color = AbacusColors.muted, fontWeight = FontWeight.Black, fontSize = 13.sp)
        Text("$question = ?", Modifier.fillMaxWidth(), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 34.sp, textAlign = TextAlign.Center)
        val message = when (result) {
            true -> AbacusStrings.practiceCorrect(question, page.answer)
            false -> AbacusStrings.practiceNotYet(board.value)
            null -> AbacusStrings.practiceSolvePrompt()
        }
        Text(
            message, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            color = when (result) { true -> AbacusColors.green; false -> AbacusColors.red; null -> AbacusColors.muted },
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
    }
    if (showHow) {
        DemoPage(AbacusStrings.howToSolve(question), remember(page) { AbacusMethod.steps(page.op, page.a, page.b) }, settings, autoPlay = animate)
        AbacusGhostButton(AbacusStrings.backToMyAbacus(), { showHow = false }, Modifier.fillMaxWidth(), color = AbacusColors.purple)
        return
    }
    SorobanBoard(board, { board = it; if (result == false) result = null; abacusSfx(settings, MemoryTone.Bead) }, animate, height = 230.dp, enabled = result != true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (settings.showReadout) Readout(board.value, Modifier.weight(1f), compact = true) else Box(Modifier.weight(1f))
        AbacusGhostButton(AbacusStrings.reset(), { board = board.cleared(); result = null }, color = AbacusColors.sky)
        AbacusGhostButton(AbacusStrings.showMeHow(), { showHow = true }, color = AbacusColors.purple)
    }
    AbacusButton(
        AbacusStrings.check(),
        {
            val ok = board.value == page.answer
            result = ok
            abacusSfx(settings, if (ok) MemoryTone.Match else MemoryTone.TryAgain)
        },
        Modifier.fillMaxWidth(), enabled = result != true,
        colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)),
    )
}

@Composable
private fun FreePlayPage(page: TutorialPage.FreePlay, settings: AbacusSettings) {
    val animate = abacusAnimate(settings)
    var board by remember { mutableStateOf(Soroban.empty()) }
    PipCard(page.title, page.text, PipMood.Happy, animate)
    SorobanBoard(board, { board = it; abacusSfx(settings, MemoryTone.Bead) }, animate, height = 230.dp, showDigits = true)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Readout(board.value, Modifier.weight(1f))
        AbacusGhostButton(AbacusStrings.reset(), { board = board.cleared() }, color = AbacusColors.sky)
    }
}

@Composable
private fun LessonComplete(id: String, nextLevel: Int?, animate: Boolean, onReplay: () -> Unit, onContinue: () -> Unit) {
    AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.yellow) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Pip(PipMood.Celebrating, 110.dp, animate)
            Text(AbacusStrings.lessonComplete(), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 26.sp)
            BodyText(AbacusStrings.lessonFinished(tutorialTitle(id)), color = AbacusColors.navy)
        }
    }
    AbacusButton(if (nextLevel != null) AbacusStrings.startLevel(nextLevel) else AbacusStrings.done(), onContinue, Modifier.fillMaxWidth())
    AbacusGhostButton(AbacusStrings.replayLesson(), onReplay, Modifier.fillMaxWidth())
}

/** "The abacus shows 38", read from the beads. */
@Composable
internal fun Readout(value: Int, modifier: Modifier = Modifier, target: Int? = null, compact: Boolean = false) {
    val match = target != null && value == target
    Text(
        if (compact) "= $value" else AbacusStrings.abacusShows(value),
        modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (match) AbacusColors.green.copy(alpha = 0.16f) else TamixaTheme.colors.cardFillStrong)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        color = if (match) AbacusColors.green else TamixaTheme.colors.textPrimary,
        fontWeight = FontWeight.Black, fontSize = if (compact) 18.sp else 16.sp,
    )
}
