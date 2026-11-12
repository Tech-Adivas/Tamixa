package com.tamixa.ui.screen.abacus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.abacus.AbacusAnswer
import com.tamixa.game.abacus.AbacusEnd
import com.tamixa.game.abacus.AbacusFeedback
import com.tamixa.game.abacus.AbacusLevels
import com.tamixa.game.abacus.AbacusMethod
import com.tamixa.game.abacus.AbacusOutcome
import com.tamixa.game.abacus.AbacusProgressStore
import com.tamixa.game.abacus.AbacusRun
import com.tamixa.game.abacus.AbacusRunKind
import com.tamixa.game.abacus.AbacusRuns
import com.tamixa.game.abacus.AbacusScoring
import com.tamixa.game.abacus.AccuracyDifficulty
import com.tamixa.game.abacus.Soroban
import com.tamixa.game.memory.MemoryTone
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.ui.components.OnAppBackground
import com.tamixa.ui.components.RewardEarnedPanel
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.components.Pip
import com.tamixa.ui.components.PipMood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.TimeSource
import com.tamixa.ui.strings.AbacusStrings

/** What to play. Parsed from the route: `level/<n>`, `time-attack/0`, `accuracy/<easy|medium|hard>-<0|1>`, `endless/0`, `daily/<official|practice>`. */
sealed interface AbacusSetup {
    data class Level(val level: Int) : AbacusSetup
    data object TimeAttack : AbacusSetup
    data class Accuracy(val difficulty: AccuracyDifficulty, val timed: Boolean) : AbacusSetup
    data object Endless : AbacusSetup
    data class Daily(val practice: Boolean) : AbacusSetup

    companion object {
        fun parse(mode: String, arg: String): AbacusSetup = when (AbacusRunKind.byKey(mode)) {
            AbacusRunKind.LEVEL -> Level((arg.toIntOrNull() ?: 1).coerceIn(1, AbacusLevels.COUNT))
            AbacusRunKind.TIME_ATTACK -> TimeAttack
            AbacusRunKind.ACCURACY -> Accuracy(AccuracyDifficulty.byKey(arg.substringBefore('-')), arg.endsWith("-1"))
            AbacusRunKind.ENDLESS -> Endless
            AbacusRunKind.DAILY -> Daily(arg == "practice")
            null -> TimeAttack
        }

        fun route(setup: AbacusSetup): Pair<String, String> = when (setup) {
            is Level -> "level" to "${setup.level}"
            TimeAttack -> "time-attack" to "0"
            is Accuracy -> "accuracy" to "${setup.difficulty.key}-${if (setup.timed) 1 else 0}"
            Endless -> "endless" to "0"
            is Daily -> "daily" to if (setup.practice) "practice" else "official"
        }
    }
}

/** Saves that must finish even when the screen is closing. */
private val abacusSaveScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private enum class Phase { Loading, Ready, Playing, Results }

@Composable
fun AbacusPlayScreen(
    store: AbacusProgressStore,
    rewards: TamixaRewardRepository,
    setup: AbacusSetup,
    onExit: () -> Unit,
    onOpenLevel: (Int) -> Unit,
    onReplay: () -> Unit,
) {
    val save by store.save.collectAsState()
    val settings = save.settings
    val animate = abacusAnimate(settings)
    val celebrate = abacusCelebrate(settings)
    val scope = rememberCoroutineScope()
    val today = remember { abacusToday().toString() }

    var phase by remember { mutableStateOf(Phase.Loading) }
    var run by remember { mutableStateOf<AbacusRun?>(null) }
    var resumable by remember { mutableStateOf<AbacusRun?>(null) }
    var board by remember { mutableStateOf(Soroban.empty()) }
    var paused by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AbacusFeedback?>(null) }
    var advancing by remember { mutableStateOf(false) }
    var showHow by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<AbacusOutcome?>(null) }
    var reward by remember { mutableStateOf<RewardOutcome?>(null) }
    var finishing by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }

    LaunchedEffect(setup) {
        val loaded = store.load()
        resumable = (setup as? AbacusSetup.Level)?.let { s -> loaded.suspended?.takeIf { it.level == s.level } }
        phase = Phase.Ready
    }

    suspend fun freshRun(): AbacusRun = when (setup) {
        is AbacusSetup.Level -> AbacusRuns.level(setup.level)
        AbacusSetup.TimeAttack -> AbacusRuns.timeAttack()
        is AbacusSetup.Accuracy -> AbacusRuns.accuracy(setup.difficulty, setup.timed)
        AbacusSetup.Endless -> AbacusRuns.endless()
        is AbacusSetup.Daily -> {
            val s = store.load()
            val practice = setup.practice || s.dailyRecord(today) != null
            AbacusRuns.daily(today, s.playerId, store.dailyStage(today), practice)
        }
    }

    fun begin(r: AbacusRun) {
        run = r; board = board.cleared(); feedback = null; showHow = false; showHint = false
        outcome = null; reward = null; finishing = false; paused = false; advancing = false
        phase = Phase.Playing
        abacusSfx(settings, MemoryTone.Tap)
    }

    fun finish(r: AbacusRun) {
        if (finishing) return
        finishing = true
        run = r
        abacusSfx(settings, if (r.end == AbacusEnd.COMPLETE || r.end == AbacusEnd.STOPPED) MemoryTone.Complete else MemoryTone.TryAgain)
        scope.launch {
            val result = store.record(r, today)
            outcome = result
            phase = Phase.Results
            if (r.kind == AbacusRunKind.LEVEL && result.stars > 0) {
                reward = rewards.reportCompletion(TamixaGames.ABACUS_SPEED_MATHS, "level-${r.level}", result.stars)
            }
        }
    }

    fun saveForLater() {
        val r = run ?: return
        if (phase == Phase.Playing && r.kind == AbacusRunKind.LEVEL && !r.ended && !finishing) abacusSaveScope.launch { store.suspendRun(r) }
    }

    fun pause() {
        if (phase != Phase.Playing || paused || finishing) return
        paused = true
        saveForLater()
    }

    // The clock: a monotonic time source, counted only while playing and not paused.
    LaunchedEffect(phase, paused) {
        if (phase != Phase.Playing || paused) return@LaunchedEffect
        val start = run ?: return@LaunchedEffect
        val base = start.elapsedMs
        val mark = TimeSource.Monotonic.markNow()
        var lastSave = base
        var lastTickSecond = -1L
        while (true) {
            delay(100)
            val current = run ?: break
            if (current.ended || finishing) break
            val now = base + mark.elapsedNow().inWholeMilliseconds
            val ticked = AbacusRuns.tick(current, now)
            run = ticked
            ticked.remainingMs?.let { left ->
                val second = left / 1000
                if (left in 1..10_000 && second != lastTickSecond) { lastTickSecond = second; abacusSfx(settings, MemoryTone.TimerTick) }
            }
            if (ticked.ended) { finish(ticked); break }
            if (ticked.kind == AbacusRunKind.LEVEL && now - lastSave >= 3_000) { lastSave = now; store.suspendRun(ticked) }
        }
    }

    OnAppBackground { pause() }
    val latestSave = rememberUpdatedState { saveForLater() }
    DisposableEffect(Unit) { onDispose { latestSave.value() } }

    PlatformBackHandler {
        when {
            phase == Phase.Playing && showHow -> showHow = false
            phase == Phase.Playing && !paused -> pause()
            phase == Phase.Playing -> { saveForLater(); onExit() }
            else -> onExit()
        }
    }

    fun submit() {
        val r = run ?: return
        if (advancing || paused || r.ended) return
        val (updated, fb) = AbacusRuns.submit(r, board.value)
        run = updated
        feedback = fb
        showHint = false
        when (fb) {
            is AbacusFeedback.Correct -> {
                abacusSfx(settings, MemoryTone.Match)
                advancing = true
                scope.launch {
                    if (celebrate) { pop.animateTo(1.12f, tween(140)); pop.animateTo(1f, tween(160)) }
                    delay(750)
                    val moved = AbacusRuns.next(run ?: updated)
                    run = moved
                    board = board.cleared()
                    feedback = null
                    advancing = false
                    if (moved.ended) finish(moved) else if (moved.kind == AbacusRunKind.LEVEL) store.suspendRun(moved)
                }
            }
            is AbacusFeedback.Wrong -> {
                abacusSfx(settings, MemoryTone.TryAgain)
                scope.launch {
                    if (animate) for (x in listOf(14f, -12f, 8f, -5f, 0f)) shake.animateTo(x, tween(55))
                }
                if (updated.ended) scope.launch { delay(2_200); finish(updated) }
            }
            AbacusFeedback.Ignored -> Unit
        }
    }

    fun skip() {
        val r = run ?: return
        val moved = AbacusRuns.skip(r)
        if (moved == r) return
        run = moved; board = board.cleared(); feedback = null; showHow = false; showHint = false
        if (moved.ended) finish(moved)
    }

    AbacusFrame {
        when (phase) {
            Phase.Loading -> Unit
            Phase.Ready -> ReadyScreen(
                setup = setup, save = save, resumable = resumable, animate = animate,
                onBack = onExit,
                onStart = { scope.launch { if (setup is AbacusSetup.Level) store.clearSuspended(); begin(freshRun()) } },
                onResume = { resumable?.let { begin(it) } },
            )
            Phase.Playing -> {
                val r = run ?: return@AbacusFrame
                AbacusPage {
                    PlayHeader(
                        r, settings.soundEffects,
                        onPause = { pause() },
                        onSound = { scope.launch { store.setSettings(settings.copy(soundEffects = !settings.soundEffects)) } },
                        animate = animate,
                    )
                    if (paused) {
                        PausePanel(
                            r, animate,
                            onResume = { paused = false },
                            onRestart = { scope.launch { if (r.kind == AbacusRunKind.LEVEL) store.clearSuspended(); begin(freshRun()) } },
                            onQuit = { saveForLater(); onExit() },
                        )
                        return@AbacusPage
                    }
                    val current = r.current ?: return@AbacusPage
                    QuestionCard(r, current, feedback, Modifier.offset { IntOffset(shake.value.roundToInt(), 0) }.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                    if (showHint && feedback == null) HintLine(current)
                    if (showHow) {
                        Text(AbacusStrings.clockKeepsRunning(), color = AbacusColors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        DemoPage(AbacusStrings.howToSolve(current.question.text), remember(current.question.id) { AbacusMethod.steps(current.question.op, current.question.a, current.question.b) }, settings, autoPlay = animate, height = 200.dp)
                        AbacusGhostButton(AbacusStrings.backToMyAbacus(), { showHow = false }, Modifier.fillMaxWidth())
                        return@AbacusPage
                    }
                    SorobanBoard(
                        board,
                        onChange = {
                            board = it
                            abacusSfx(settings, MemoryTone.Bead)
                            if (feedback is AbacusFeedback.Wrong) feedback = null
                        },
                        animate = animate, height = 236.dp, enabled = !advancing && !r.ended,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (settings.showReadout) Readout(board.value, Modifier.weight(1f), compact = true) else Box(Modifier.weight(1f))
                        if (current.wrongAttempts > 0 && r.kind != AbacusRunKind.ENDLESS) {
                            AbacusGhostButton(AbacusStrings.showMeHow(), { showHow = true }, color = AbacusColors.purple)
                        } else if (!showHint) {
                            AbacusGhostButton(AbacusStrings.hint(), { showHint = true }, color = AbacusColors.purple)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AbacusGhostButton(AbacusStrings.reset(), { board = board.cleared(); if (feedback is AbacusFeedback.Wrong) feedback = null }, Modifier.weight(1f), color = AbacusColors.sky, enabled = !advancing)
                        AbacusButton(AbacusStrings.submitAnswer(), { submit() }, Modifier.weight(1.6f), enabled = !advancing && !r.ended)
                    }
                    if (current.wrongAttempts > 0 && !current.done && r.kind != AbacusRunKind.ENDLESS) {
                        AbacusGhostButton(if (r.fixedLength && r.index == r.answers.lastIndex) AbacusStrings.finishWithoutIt() else AbacusStrings.nextQuestion(), { skip() }, Modifier.fillMaxWidth(), color = AbacusColors.muted)
                    }
                    if (r.kind == AbacusRunKind.ENDLESS) {
                        AbacusGhostButton(AbacusStrings.stopAndKeepScore(), { finish(AbacusRuns.stop(r)) }, Modifier.fillMaxWidth(), color = AbacusColors.purple, enabled = !advancing)
                    }
                }
            }
            Phase.Results -> {
                val r = run ?: return@AbacusFrame
                val o = outcome ?: return@AbacusFrame
                ResultsScreen(
                    r, o, reward, save, celebrate = celebrate, animate = animate,
                    onNext = { onOpenLevel(r.level + 1) },
                    onReplay = onReplay,
                    onHome = onExit,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Ready

@Composable
private fun ReadyScreen(
    setup: AbacusSetup,
    save: com.tamixa.game.abacus.AbacusSave,
    resumable: AbacusRun?,
    animate: Boolean,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit,
) {
    AbacusPage {
        val (title, lines) = when (setup) {
            is AbacusSetup.Level -> {
                val spec = AbacusLevels.level(setup.level)
                val best = save.best(setup.level)
                AbacusStrings.levelWithOp(setup.level, spec.op.title) to listOf(
                    AbacusStrings.introLevelRange(spec.difficulty, spec.range, spec.example),
                    AbacusStrings.introLevelQuestions(formatClock(spec.timeLimitSeconds * 1000L)),
                    AbacusStrings.introLevelSolve(),
                ) + if (best.plays > 0) listOf(AbacusStrings.introLevelBest(best.stars, best.score)) else emptyList()
            }
            AbacusSetup.TimeAttack -> AbacusStrings.timeAttack() to listOf(
                AbacusStrings.introTimeAttack1(),
                AbacusStrings.introTimeAttack2(),
                AbacusStrings.introBestSoFar(save.mode(AbacusRunKind.TIME_ATTACK).bestScore),
            )
            is AbacusSetup.Accuracy -> AbacusStrings.accuracyWithDifficulty(setup.difficulty.title) to listOf(
                AbacusStrings.introAccuracy1(),
                if (setup.timed) AbacusStrings.introAccuracyTimerOn() else AbacusStrings.introAccuracyNoTimer(),
                AbacusStrings.introBestAccuracySoFar(save.mode(AbacusRunKind.ACCURACY).bestAccuracy),
            )
            AbacusSetup.Endless -> AbacusStrings.endlessChallenge() to listOf(
                AbacusStrings.introEndless1(),
                AbacusStrings.introEndless2(),
                AbacusStrings.introMostSolvedSoFar(save.mode(AbacusRunKind.ENDLESS).mostCorrect),
            )
            is AbacusSetup.Daily -> {
                val official = !setup.practice && save.dailyRecord(abacusToday().toString()) == null
                (if (official) AbacusStrings.dailyAbacusChallenge() else AbacusStrings.dailyPractice()) to listOf(
                    AbacusStrings.introDaily1(),
                    if (official) AbacusStrings.introDailyOfficial() else AbacusStrings.introDailyPractice(),
                )
            }
        }
        AbacusTopBar(title, onBack)
        AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.orange) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Pip(PipMood.Excited, 96.dp, animate)
                Gap(6.dp)
                for (line in lines) BodyText(line, Modifier.fillMaxWidth().padding(vertical = 2.dp), color = AbacusColors.navy)
            }
        }
        if (resumable != null) {
            AbacusButton(
                AbacusStrings.continueRun(resumable.index + 1, formatClock(resumable.remainingMs ?: 0)),
                onResume, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)),
            )
            AbacusGhostButton(AbacusStrings.startAgainNewQuestions(), onStart, Modifier.fillMaxWidth())
        } else {
            AbacusButton(AbacusStrings.start(), onStart, Modifier.fillMaxWidth())
        }
        BodyText(AbacusStrings.clockStartsNote(), Modifier.fillMaxWidth(), size = 13)
    }
}

// ---------------------------------------------------------------- Playing

@Composable
private fun PlayHeader(r: AbacusRun, sound: Boolean, onPause: () -> Unit, onSound: () -> Unit, animate: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(Icons.Filled.Pause, AbacusStrings.pause(), onPause)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            val title = when (r.kind) {
                AbacusRunKind.LEVEL -> AbacusStrings.levelWithOp(r.level, AbacusLevels.opOf(r.level).title)
                else -> r.label
            }
            Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 17.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(
                if (r.fixedLength) AbacusStrings.correctSoFar(r.correct)
                else AbacusStrings.scoreLine(r.points, r.correct, r.streak),
                color = AbacusColors.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        TimerChip(r, animate)
        HGap(8.dp)
        CircleIconButton(if (sound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, if (sound) AbacusStrings.soundOn() else AbacusStrings.soundOff(), onSound)
    }
    if (r.fixedLength) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((i, a) in r.answers.withIndex()) {
                val color = when {
                    a.firstTry -> AbacusColors.green
                    a.solved -> AbacusColors.yellow
                    a.skipped -> AbacusColors.red
                    i == r.index -> AbacusColors.orange
                    else -> AbacusColors.locked.copy(alpha = 0.5f)
                }
                Box(Modifier.weight(1f).size(height = 8.dp, width = 1.dp).clip(RoundedCornerShape(50)).background(color))
            }
        }
    }
}

@Composable
private fun TimerChip(r: AbacusRun, animate: Boolean) {
    val left = r.remainingMs
    val low = left != null && r.limitMs != null && (left <= 15_000 || left <= r.limitMs / 7)
    val pulse = if (low && animate) {
        rememberInfiniteTransition(label = "timerPulse").animateFloat(1f, 1.12f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "timerPulseValue").value
    } else 1f
    Text(
        if (left != null) "⏱ ${formatClock(left)}" else "⏱ ${formatClock(r.elapsedMs)}",
        Modifier
            .graphicsLayer { scaleX = pulse; scaleY = pulse }
            .clip(RoundedCornerShape(50))
            .background(if (low) AbacusColors.red else TamixaTheme.colors.textPrimary)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = if (left != null) AbacusStrings.timeLeft(formatClock(left)) else AbacusStrings.timeElapsed(formatClock(r.elapsedMs)) },
        color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp,
    )
}

@Composable
private fun QuestionCard(r: AbacusRun, current: AbacusAnswer, feedback: AbacusFeedback?, modifier: Modifier) {
    val op = current.question.op
    AbacusCard(modifier.fillMaxWidth(), accent = opColor(op), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (r.fixedLength) AbacusStrings.questionOfCaps((r.index + 1).toString().padStart(2, '0'), r.answers.size) else AbacusStrings.questionCaps(r.index + 1),
                Modifier.weight(1f), color = AbacusColors.muted, fontWeight = FontWeight.Black, fontSize = 13.sp,
            )
            Text(op.title, color = opColor(op), fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Text(
            "${current.question.text} = ?",
            Modifier.fillMaxWidth(), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 38.sp, textAlign = TextAlign.Center,
        )
        val (text, color) = when (feedback) {
            is AbacusFeedback.Correct -> (if (feedback.firstTry) AbacusStrings.correctPoints(feedback.points) else AbacusStrings.correctNowPoints(feedback.points)) to AbacusColors.green
            is AbacusFeedback.Wrong -> (
                if (r.kind == AbacusRunKind.ENDLESS) AbacusStrings.wrongEndsRun(feedback.shown, current.question.explanation)
                else AbacusStrings.wrongSetFor(feedback.shown, current.question.explanation, feedback.expected, AbacusScoring.AFTER_CORRECTION)
                ) to AbacusColors.red
            else -> AbacusStrings.moveBeadsThenSubmit() to AbacusColors.muted
        }
        // Fixed room for the message, so the abacus below never jumps under the player's finger.
        Box(Modifier.fillMaxWidth().heightIn(min = 62.dp), contentAlignment = Alignment.Center) {
            Text(
                text, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                color = color, fontWeight = if (feedback == null) FontWeight.SemiBold else FontWeight.ExtraBold,
                fontSize = if (feedback == null) 14.sp else 15.sp, textAlign = TextAlign.Center, maxLines = 3,
            )
        }
    }
}

/** A first nudge: the method's first bead move, never the answer. */
@Composable
private fun HintLine(current: AbacusAnswer) {
    val q = current.question
    val steps = remember(q.id) { AbacusMethod.steps(q.op, q.a, q.b) }
    val hint = steps.firstOrNull { it.rod >= 0 }?.caption ?: steps.first().caption
    Text(
        AbacusStrings.hintLine(hint),
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(TamixaTheme.colors.panelFill).padding(12.dp),
        color = TamixaTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun PausePanel(r: AbacusRun, animate: Boolean, onResume: () -> Unit, onRestart: () -> Unit, onQuit: () -> Unit) {
    AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.purple) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Pip(PipMood.Sleeping, 96.dp, animate)
            Text(AbacusStrings.paused(), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 28.sp)
            BodyText(
                listOfNotNull(
                    AbacusStrings.pausedClockStopped(),
                    r.remainingMs?.let { AbacusStrings.pausedTimeLeft(formatClock(it)) },
                    if (r.fixedLength) AbacusStrings.pausedQuestionOf(r.index + 1, r.answers.size) else null,
                ).joinToString(" "),
                Modifier.fillMaxWidth(), color = AbacusColors.navy,
            )
        }
    }
    AbacusButton(AbacusStrings.resume(), onResume, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)))
    AbacusGhostButton(AbacusStrings.restartNewQuestions(), onRestart, Modifier.fillMaxWidth())
    AbacusGhostButton(
        if (r.kind == AbacusRunKind.LEVEL) AbacusStrings.saveAndQuit() else AbacusStrings.quitNotSaved(),
        onQuit, Modifier.fillMaxWidth(), color = AbacusColors.red,
    )
}

// ---------------------------------------------------------------- Results

@Composable
private fun ResultsScreen(
    r: AbacusRun,
    o: AbacusOutcome,
    reward: RewardOutcome?,
    save: com.tamixa.game.abacus.AbacusSave,
    celebrate: Boolean,
    animate: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit,
) {
    AbacusPage {
        Gap(10.dp)
        val title = when (r.kind) {
            AbacusRunKind.LEVEL -> if (r.end == AbacusEnd.COMPLETE) AbacusStrings.levelCompletedCaps(r.level.toString().padStart(2, '0')) else AbacusStrings.timesUp()
            AbacusRunKind.TIME_ATTACK -> AbacusStrings.timeAttackFinished()
            AbacusRunKind.ACCURACY -> if (r.end == AbacusEnd.COMPLETE) AbacusStrings.accuracyComplete() else AbacusStrings.timesUp()
            AbacusRunKind.ENDLESS -> if (r.end == AbacusEnd.MISTAKE) AbacusStrings.runOver() else AbacusStrings.greatRun()
            AbacusRunKind.DAILY -> if (o.officialDaily) AbacusStrings.todaysChallengeDone() else AbacusStrings.practiceComplete()
        }
        val good = r.kind != AbacusRunKind.LEVEL || o.stars > 0
        AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.yellow) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Pip(if (good) PipMood.Celebrating else PipMood.Disappointed, 104.dp, animate)
                Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 26.sp, textAlign = TextAlign.Center)
                if (r.kind == AbacusRunKind.LEVEL) {
                    Gap(4.dp)
                    StarRow(o.stars, size = 40.dp, celebrate = celebrate)
                }
                Gap(4.dp)
                BodyText(message(r, o), Modifier.fillMaxWidth(), color = AbacusColors.navy)
            }
        }
        val items = buildList {
            if (r.fixedLength) add(Triple("${r.correct} / ${r.answers.size}", AbacusStrings.correct(), AbacusColors.green))
            else add(Triple("${r.correct}", AbacusStrings.correctAnswers(), AbacusColors.green))
            add(Triple("${r.accuracy}%", AbacusStrings.firstTryAccuracy(), AbacusColors.purple))
            add(Triple("${r.wrongAttempts}", AbacusStrings.wrongAttempts(), AbacusColors.red))
            add(Triple("${o.score}", AbacusStrings.score(), AbacusColors.orange))
            add(Triple(formatClock(r.elapsedMs), AbacusStrings.timeTaken(), AbacusColors.sky))
            when (r.kind) {
                AbacusRunKind.LEVEL -> add(Triple(o.previous?.let { "${it.stars}★ · ${it.score}" } ?: AbacusStrings.firstTryCaps(), AbacusStrings.previousBest(), AbacusColors.yellow))
                AbacusRunKind.DAILY -> add(Triple(AbacusStrings.daysCount(save.dailyStreak(abacusToday())), AbacusStrings.dailyStreak(), AbacusColors.yellow))
                else -> add(Triple("${r.bestStreak}", AbacusStrings.bestStreak(), AbacusColors.yellow))
            }
        }
        StatGrid(items)
        if (r.kind == AbacusRunKind.LEVEL) {
            val bonus = AbacusScoring.completionBonus(r) + AbacusScoring.speedBonus(r)
            if (bonus > 0) BodyText(AbacusStrings.bonusLine(AbacusScoring.completionBonus(r), AbacusScoring.speedBonus(r)), Modifier.fillMaxWidth(), size = 13)
            RewardEarnedPanel(reward, Modifier.fillMaxWidth())
        }
        if (r.kind != AbacusRunKind.LEVEL && r.kind != AbacusRunKind.DAILY) {
            val best = o.previousModeBest
            if (best != null && best.plays > 0) BodyText(if (o.newBest) AbacusStrings.newPersonalBest(best.bestScore) else AbacusStrings.personalBestValue(maxOf(best.bestScore, o.score)), Modifier.fillMaxWidth(), color = AbacusColors.orangeDeep)
        }
        when (r.kind) {
            AbacusRunKind.LEVEL -> {
                val canNext = r.level < AbacusLevels.COUNT && save.isUnlocked(r.level + 1)
                if (canNext) AbacusButton(AbacusStrings.nextLevel(), onNext, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AbacusGhostButton(AbacusStrings.replay(), onReplay, Modifier.weight(1f))
                    AbacusGhostButton(AbacusStrings.levels(), onHome, Modifier.weight(1f), color = AbacusColors.sky)
                }
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusButton(if (r.kind == AbacusRunKind.DAILY) AbacusStrings.practiseAgain() else AbacusStrings.playAgain(), onReplay, Modifier.weight(1f))
                AbacusGhostButton(AbacusStrings.done(), onHome, Modifier.weight(1f), color = AbacusColors.sky)
            }
        }
        SectionTitle(AbacusStrings.yourAnswers())
        AnswerReview(r)
    }
}

private fun message(r: AbacusRun, o: AbacusOutcome): String = when (r.kind) {
    AbacusRunKind.LEVEL -> when {
        r.end != AbacusEnd.COMPLETE -> AbacusStrings.levelTimeUpMessage(r.answered)
        o.stars == 3 -> AbacusStrings.levelThreeStars()
        o.stars == 2 -> AbacusStrings.levelTwoStars()
        o.stars == 1 -> AbacusStrings.levelOneStar()
        else -> AbacusStrings.levelNoStars()
    }
    AbacusRunKind.TIME_ATTACK -> AbacusStrings.timeAttackMessage(r.correct)
    AbacusRunKind.ACCURACY -> if (r.end == AbacusEnd.COMPLETE) AbacusStrings.accuracyMessage(r.firstTryCorrect) else AbacusStrings.accuracyTimeUpMessage(r.answered)
    AbacusRunKind.ENDLESS -> if (r.end == AbacusEnd.MISTAKE) AbacusStrings.endlessMistakeMessage(r.correct) else AbacusStrings.endlessMessage(r.correct)
    AbacusRunKind.DAILY -> if (o.officialDaily) AbacusStrings.dailyOfficialMessage(o.score) else AbacusStrings.dailyPracticeMessage()
}

@Composable
private fun AnswerReview(r: AbacusRun) {
    AbacusCard(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        for ((i, a) in r.answers.withIndex()) {
            val (mark, color, note) = when {
                a.firstTry -> Triple("✓", AbacusColors.green, AbacusStrings.reviewFirstTry())
                a.solved -> Triple("✓", AbacusColors.orangeDeep, AbacusStrings.reviewAfterFixing())
                a.skipped || a.wrongAttempts > 0 -> Triple("✗", AbacusColors.red, AbacusStrings.reviewAnswer(a.question.answer))
                else -> Triple("–", AbacusColors.muted, AbacusStrings.reviewNotReached())
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Text(mark, color = color, fontWeight = FontWeight.Black)
                }
                HGap(10.dp)
                Text("${i + 1}. ${a.question.text}" + if (a.done) " = ${a.question.answer}" else "", Modifier.weight(1f), color = AbacusColors.navy, fontWeight = FontWeight.Bold)
                Text(note, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
