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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.abacus.AbacusLevels
import com.tamixa.game.abacus.AbacusMotion
import com.tamixa.game.abacus.AbacusOp
import com.tamixa.game.abacus.AbacusProgressStore
import com.tamixa.game.abacus.AbacusRunKind
import com.tamixa.game.abacus.AbacusSave
import com.tamixa.game.abacus.AbacusTutorials
import com.tamixa.game.abacus.AccuracyDifficulty
import com.tamixa.game.abacus.Soroban
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.ui.components.Pip
import com.tamixa.ui.components.PipMood
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import com.tamixa.ui.strings.AbacusStrings

internal fun abacusToday(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** Where the home screen sends the player. */
class AbacusHomeActions(
    val onBack: () -> Unit,
    val onOpenLevel: (Int) -> Unit,
    val onLearn: () -> Unit,
    val onLevels: () -> Unit,
    val onModes: () -> Unit,
    val onStartMode: (AbacusRunKind) -> Unit,
    val onDaily: () -> Unit,
    val onProgress: () -> Unit,
    val onHowToPlay: () -> Unit,
    val onSettings: () -> Unit,
)

@Composable
fun AbacusHomeScreen(store: AbacusProgressStore, actions: AbacusHomeActions) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { actions.onBack() }
    val animate = abacusAnimate(save.settings)
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.gameTitle(), actions.onBack) {
                CircleIconButton(Icons.Filled.Settings, AbacusStrings.settings(), actions.onSettings)
            }
            Hero(save, animate)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${save.totalStars}/${AbacusLevels.MAX_STARS}", AbacusStrings.stars(), AbacusColors.yellow, Modifier.weight(1f))
                StatBox("${save.completedLevels}/${AbacusLevels.COUNT}", AbacusStrings.levels(), AbacusColors.turquoise, Modifier.weight(1f))
                StatBox(save.rank, AbacusStrings.rank(), AbacusColors.purple, Modifier.weight(1.3f).clickable(onClick = actions.onProgress))
            }
            val next = save.nextLevel
            AbacusButton(
                if (save.completedLevels == 0) AbacusStrings.startLearningLevel1() else AbacusStrings.continueLearningLevel(next),
                { actions.onOpenLevel(next) },
                Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusGhostButton(AbacusStrings.learnAbacus(), actions.onLearn, Modifier.weight(1f), color = AbacusColors.turquoise)
                AbacusGhostButton(AbacusStrings.selectLevel(), actions.onLevels, Modifier.weight(1f), color = AbacusColors.purple)
            }

            SectionTitle(AbacusStrings.gameModesSection())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("⏱", AbacusStrings.timeAttack(), AbacusStrings.bestValue(save.mode(AbacusRunKind.TIME_ATTACK).bestScore), AbacusColors.orange, Modifier.weight(1f)) { actions.onStartMode(AbacusRunKind.TIME_ATTACK) }
                ModeTile("🎯", AbacusStrings.accuracy(), AbacusStrings.bestPercent(save.mode(AbacusRunKind.ACCURACY).bestAccuracy), AbacusColors.turquoise, Modifier.weight(1f), actions.onModes)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("♾", AbacusStrings.endlessShort(), AbacusStrings.bestSolved(save.mode(AbacusRunKind.ENDLESS).mostCorrect), AbacusColors.purple, Modifier.weight(1f)) { actions.onStartMode(AbacusRunKind.ENDLESS) }
                val today = abacusToday()
                val done = save.dailyRecord(today.toString()) != null
                ModeTile("📅", AbacusStrings.dailyShort(), if (done) AbacusStrings.doneToday() else AbacusStrings.streakValue(save.dailyStreak(today)), AbacusColors.sky, Modifier.weight(1f), actions.onDaily)
            }

            SectionTitle(AbacusStrings.yourOperations())
            for (op in AbacusOp.entries) OpProgressCard(save, op) { actions.onLevels() }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusGhostButton(AbacusStrings.howToPlayButton(), actions.onHowToPlay, Modifier.weight(1f), color = AbacusColors.sky)
                AbacusGhostButton(AbacusStrings.myProgressButton(), actions.onProgress, Modifier.weight(1f), color = AbacusColors.orangeDeep)
            }
        }
    }
}

@Composable
private fun Hero(save: AbacusSave, animate: Boolean) {
    var shown by remember { mutableIntStateOf(138) }
    LaunchedEffect(animate) {
        if (!animate) { shown = 138; return@LaunchedEffect }
        val demo = listOf(0, 1, 3, 5, 7, 9, 25, 138, 2026)
        var i = 0
        while (true) {
            shown = demo[i % demo.size]
            i++
            delay(1_400)
        }
    }
    AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.purple, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(AbacusStrings.gameTitleCaps(), color = AbacusColors.navy, fontSize = 22.sp, fontWeight = FontWeight.Black, lineHeight = 26.sp)
                Text(AbacusStrings.tagline(), color = AbacusColors.orangeDeep, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Pip(PipMood.Happy, 64.dp, animate)
        }
        Gap(10.dp)
        SorobanBoard(Soroban.of(shown), onChange = null, animate = animate, height = 150.dp, showLabels = false)
        Text(
            AbacusStrings.beadsShow(shown),
            Modifier.fillMaxWidth().padding(top = 6.dp),
            color = AbacusColors.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ModeTile(icon: String, title: String, detail: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    AbacusCard(modifier.heightIn(min = 104.dp), accent = color, onClick = onClick, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) { Text(icon, fontSize = 20.sp) }
        Gap(6.dp)
        Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
        Text(detail, color = AbacusColors.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OpProgressCard(save: AbacusSave, op: AbacusOp, onClick: () -> Unit) {
    val done = save.levelsCompleted(op)
    AbacusCard(Modifier.fillMaxWidth(), accent = opColor(op), onClick = onClick, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OpBadge(op)
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text(op.title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                val best = save.bestTime(op)
                Text(
                    best?.let { AbacusStrings.opLevelsDoneBest(AbacusLevels.firstLevelOf(op), AbacusLevels.firstLevelOf(op) + 4, done, formatDuration(it)) }
                        ?: AbacusStrings.opLevelsDone(AbacusLevels.firstLevelOf(op), AbacusLevels.firstLevelOf(op) + 4, done),
                    color = AbacusColors.muted, fontSize = 12.sp,
                )
                ThinProgress(done / 5f, opColor(op))
            }
            HGap(8.dp)
            Text("★ ${save.stars(op)}/15", color = AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}

// ---------------------------------------------------------------- How to play

@Composable
fun AbacusHowToPlayScreen(onBack: () -> Unit, onLearn: () -> Unit) {
    PlatformBackHandler { onBack() }
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.howToPlayTitle(), onBack)
            val steps = listOf(
                AbacusStrings.howStep1Title() to AbacusStrings.howStep1Text(),
                AbacusStrings.howStep2Title() to AbacusStrings.howStep2Text(),
                AbacusStrings.howStep3Title() to AbacusStrings.howStep3Text(),
                AbacusStrings.howStep4Title() to AbacusStrings.howStep4Text(),
                AbacusStrings.howStep5Title() to AbacusStrings.howStep5Text(),
                AbacusStrings.howStep6Title() to AbacusStrings.howStep6Text(),
                AbacusStrings.pause() to AbacusStrings.howPauseText(),
            )
            for ((title, text) in steps) {
                AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.sky) {
                    Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    BodyText(text)
                }
            }
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.orange) {
                Text(AbacusStrings.readingTheAbacus(), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                BodyText(AbacusStrings.readingTheAbacusText())
                Gap(8.dp)
                SorobanBoard(Soroban.of(38), onChange = null, animate = false, height = 160.dp, showDigits = true, highlightRods = setOf(0, 1))
            }
            AbacusButton(AbacusStrings.learnSorobanStepByStep(), onLearn, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)))
        }
    }
}

// ---------------------------------------------------------------- Learn hub

internal fun tutorialTitle(id: String): String = when (id) {
    AbacusTutorials.BASICS -> AbacusStrings.tutorialBasicsTitle()
    else -> AbacusOp.byKey(id)?.let { AbacusStrings.tutorialOpTitle(it.title) } ?: id
}

internal fun tutorialDetail(id: String): String = when (id) {
    AbacusTutorials.BASICS -> AbacusStrings.tutorialBasicsDetail()
    "add" -> AbacusStrings.tutorialAddDetail()
    "sub" -> AbacusStrings.tutorialSubDetail()
    "mul" -> AbacusStrings.tutorialMulDetail()
    "div" -> AbacusStrings.tutorialDivDetail()
    else -> ""
}

@Composable
fun AbacusLearnScreen(store: AbacusProgressStore, onBack: () -> Unit, onOpenTutorial: (String) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.learnAbacus(), onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pip(PipMood.Teaching, 72.dp, abacusAnimate(save.settings))
                HGap(10.dp)
                BodyText(AbacusStrings.learnIntro(), Modifier.weight(1f), color = AbacusColors.navy)
            }
            for (id in AbacusTutorials.all) {
                val seen = id in save.tutorialsSeen
                val op = AbacusOp.byKey(id)
                AbacusCard(Modifier.fillMaxWidth(), accent = op?.let { opColor(it) } ?: AbacusColors.purple, onClick = { onOpenTutorial(id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (op != null) OpBadge(op) else Box(Modifier.size(44.dp).clip(CircleShape).background(AbacusColors.purple), contentAlignment = Alignment.Center) { Text("●", color = Color.White, fontSize = 20.sp) }
                        HGap(12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(tutorialTitle(id), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text(tutorialDetail(id), color = AbacusColors.muted, fontSize = 13.sp)
                        }
                        Text(if (seen) AbacusStrings.seen() else AbacusStrings.new(), color = if (seen) AbacusColors.green else AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Levels

@Composable
fun AbacusLevelsScreen(store: AbacusProgressStore, onBack: () -> Unit, onOpenLevel: (Int) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.selectLevel(), onBack) {
                Text("★ ${save.totalStars}/${AbacusLevels.MAX_STARS}", color = AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            for (op in AbacusOp.entries) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    OpBadge(op, 34.dp)
                    HGap(10.dp)
                    Text(AbacusStrings.worldTitle(op.ordinal + 1, op.title), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
                for (n in AbacusLevels.levelsOf(op)) LevelRow(save, n) { onOpenLevel(n) }
            }
        }
    }
}

@Composable
private fun LevelRow(save: AbacusSave, n: Int, onOpen: () -> Unit) {
    val spec = AbacusLevels.level(n)
    val unlocked = save.isUnlocked(n)
    val best = save.best(n)
    val color = opColor(spec.op)
    AbacusCard(
        Modifier.fillMaxWidth().semantics { contentDescription = if (unlocked) AbacusStrings.levelRowDescriptionUnlocked(n, spec.range, best.stars) else AbacusStrings.levelRowDescriptionLocked(n, spec.range) },
        accent = if (unlocked) color else AbacusColors.locked,
        onClick = if (unlocked) onOpen else null,
        padding = androidx.compose.foundation.layout.PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (unlocked) Brush.verticalGradient(listOf(color.copy(alpha = 0.8f), color)) else Brush.verticalGradient(listOf(AbacusColors.locked, AbacusColors.locked))),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) Text("$n", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                else Icon(Icons.Filled.Lock, null, tint = Color.White)
            }
            HGap(12.dp)
            Column(Modifier.weight(1f)) {
                Text("${spec.difficulty} · ${spec.range}", color = AbacusColors.navy, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text(
                    if (best.score > 0) AbacusStrings.levelRowExampleBest(spec.example, formatClock(spec.timeLimitSeconds * 1000L), best.score)
                    else AbacusStrings.levelRowExample(spec.example, formatClock(spec.timeLimitSeconds * 1000L)),
                    color = AbacusColors.muted, fontSize = 12.sp,
                )
                if (!unlocked) Text(AbacusStrings.finishLevelToOpen(n - 1), color = AbacusColors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (unlocked) StarRow(best.stars, size = 18.dp)
        }
    }
}

// ---------------------------------------------------------------- Modes

@Composable
fun AbacusModesScreen(
    store: AbacusProgressStore,
    onBack: () -> Unit,
    onStartTimeAttack: () -> Unit,
    onStartAccuracy: (AccuracyDifficulty, Boolean) -> Unit,
    onStartEndless: () -> Unit,
    onDaily: () -> Unit,
) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    var difficulty by remember(save.suggestedStage) {
        mutableStateOf(AccuracyDifficulty.entries.lastOrNull { save.suggestedStage >= it.stages.first } ?: AccuracyDifficulty.EASY)
    }
    var timed by remember { mutableStateOf(false) }
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.gameModesTitle(), onBack)
            ModeCard(AbacusStrings.timeAttackCardTitle(), AbacusStrings.timeAttackCardText(), AbacusColors.orange) {
                val m = save.mode(AbacusRunKind.TIME_ATTACK)
                Text(AbacusStrings.timeAttackStats(m.bestScore, m.mostCorrect, m.bestStreak), color = AbacusColors.muted, fontSize = 13.sp)
                AbacusButton(AbacusStrings.startTimeAttack(), onStartTimeAttack, Modifier.fillMaxWidth())
            }
            ModeCard(AbacusStrings.accuracyCardTitle(), AbacusStrings.accuracyCardText(), AbacusColors.turquoise) {
                val m = save.mode(AbacusRunKind.ACCURACY)
                Text(AbacusStrings.accuracyStats(m.bestAccuracy, m.bestScore), color = AbacusColors.muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (d in AccuracyDifficulty.entries) ChoicePill(d.title, d == difficulty, AbacusColors.turquoise, { difficulty = d }, Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(AbacusStrings.useATimer(), color = AbacusColors.navy, fontWeight = FontWeight.Bold)
                        Text(AbacusStrings.timerDetail(), color = AbacusColors.muted, fontSize = 12.sp)
                    }
                    Switch(timed, { timed = it }, colors = SwitchDefaults.colors(checkedTrackColor = AbacusColors.turquoise))
                }
                AbacusButton(AbacusStrings.startAccuracyChallenge(), { onStartAccuracy(difficulty, timed) }, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)))
            }
            ModeCard(AbacusStrings.endlessCardTitle(), AbacusStrings.endlessCardText(), AbacusColors.purple) {
                val m = save.mode(AbacusRunKind.ENDLESS)
                Text(AbacusStrings.endlessStats(m.mostCorrect, m.bestScore, m.bestStreak), color = AbacusColors.muted, fontSize = 13.sp)
                AbacusButton(AbacusStrings.startEndless(), onStartEndless, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.purple, Color(0xFF5B45D6)))
            }
            ModeCard(AbacusStrings.dailyCardTitle(), AbacusStrings.dailyCardText(), AbacusColors.sky) {
                AbacusButton(AbacusStrings.openTodaysChallenge(), onDaily, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.sky, Color(0xFF2A9DCC)))
            }
        }
    }
}

@Composable
private fun ModeCard(title: String, text: String, color: Color, content: @Composable () -> Unit) {
    AbacusCard(Modifier.fillMaxWidth(), accent = color) {
        Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp)
        BodyText(text)
        Gap(8.dp)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

// ---------------------------------------------------------------- Daily

@Composable
fun AbacusDailyScreen(store: AbacusProgressStore, onBack: () -> Unit, onPlay: (practice: Boolean) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    val today = abacusToday()
    val record = save.dailyRecord(today.toString())
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.dailyAbacusChallenge(), onBack)
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.sky) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(today.toString(), color = AbacusColors.muted, fontWeight = FontWeight.Bold)
                        Text(
                            if (record == null) AbacusStrings.dailyReady() else AbacusStrings.dailyDoneScore(record.score),
                            color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp,
                        )
                        BodyText(
                            if (record == null) AbacusStrings.dailyReadyDetail()
                            else AbacusStrings.dailyDoneDetail(record.correct, record.accuracy, formatDuration(record.timeMs)),
                        )
                    }
                    Pip(if (record == null) PipMood.Excited else PipMood.Celebrating, 68.dp, abacusAnimate(save.settings))
                }
                Gap(10.dp)
                if (record == null) AbacusButton(AbacusStrings.playTodaysChallenge(), { onPlay(false) }, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.sky, Color(0xFF2A9DCC)))
                else AbacusGhostButton(AbacusStrings.practiseTodaysQuestions(), { onPlay(true) }, Modifier.fillMaxWidth(), color = AbacusColors.sky)
            }
            StatGrid(
                listOf(
                    Triple("${save.dailyStreak(today)}", AbacusStrings.currentStreakDays(), AbacusColors.orange),
                    Triple("${save.longestDailyStreak}", AbacusStrings.longestStreak(), AbacusColors.purple),
                    Triple("${save.daily.size}", AbacusStrings.daysCompleted(), AbacusColors.turquoise),
                    Triple("${save.dailyBest}", AbacusStrings.personalBest(), AbacusColors.yellow),
                ),
            )
            SectionTitle(AbacusStrings.last14Days())
            DailyCalendar(save, today)
        }
    }
}

@Composable
private fun DailyCalendar(save: AbacusSave, today: LocalDate) {
    val days = (13 downTo 0).map { LocalDate.fromEpochDays(today.toEpochDays() - it) }
    AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.sky, padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        for (week in days.chunked(7)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (day in week) {
                    val done = save.dailyRecord(day.toString()) != null
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { contentDescription = if (done) AbacusStrings.dayDone("$day") else AbacusStrings.dayNotPlayed("$day") }) {
                        Text(day.dayOfWeek.name.take(2).lowercase().replaceFirstChar { it.uppercase() }, color = AbacusColors.muted, fontSize = 11.sp)
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(
                                when {
                                    done -> AbacusColors.turquoise
                                    day == today -> AbacusColors.yellow.copy(alpha = 0.5f)
                                    else -> AbacusColors.locked.copy(alpha = 0.35f)
                                },
                            ),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (done) "✓" else "${day.dayOfMonth}", color = if (done) Color.White else AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Progress

@Composable
fun AbacusProgressScreen(store: AbacusProgressStore, onBack: () -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    val today = abacusToday()
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.myProgressTitle(), onBack)
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.purple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(AbacusStrings.rank(), color = AbacusColors.muted, fontWeight = FontWeight.Bold)
                        Text(save.rank, color = AbacusColors.purple, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    }
                    Pip(PipMood.Celebrating, 64.dp, abacusAnimate(save.settings))
                }
            }
            SectionTitle(AbacusStrings.overall())
            StatGrid(
                listOf(
                    Triple("${save.completedLevels}/${AbacusLevels.COUNT}", AbacusStrings.levelsCompleted(), AbacusColors.turquoise),
                    Triple("${save.totalStars}/${AbacusLevels.MAX_STARS}", AbacusStrings.stars(), AbacusColors.yellow),
                    Triple("${save.totalAttempted}", AbacusStrings.questionsAttempted(), AbacusColors.sky),
                    Triple("${save.totalFirstTry}", AbacusStrings.correctFirstTry(), AbacusColors.green),
                    Triple("${save.accuracy}%", AbacusStrings.overallAccuracy(), AbacusColors.purple),
                    Triple(formatDuration(save.practiceMs), AbacusStrings.practiceTime(), AbacusColors.orange),
                    Triple("${save.totalScore}", AbacusStrings.totalScore(), AbacusColors.orangeDeep),
                    Triple("${save.totalSolved}", AbacusStrings.questionsSolved(), AbacusColors.turquoise),
                ),
            )
            SectionTitle(AbacusStrings.byOperation())
            for (op in AbacusOp.entries) {
                val stats = save.opStats(op)
                AbacusCard(Modifier.fillMaxWidth(), accent = opColor(op), padding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OpBadge(op, 38.dp)
                        HGap(10.dp)
                        Text(op.title, Modifier.weight(1f), color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text("★ ${save.stars(op)}/15", color = AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                    Gap(8.dp)
                    StatGrid(
                        listOf(
                            Triple("${save.levelsCompleted(op)}/5", AbacusStrings.levels(), opColor(op)),
                            Triple("${stats.solved}", AbacusStrings.solved(), opColor(op)),
                            Triple("${stats.accuracy}%", AbacusStrings.accuracy(), opColor(op)),
                            Triple(save.bestTime(op)?.let { formatDuration(it) } ?: "–", AbacusStrings.bestLevelTime(), opColor(op)),
                        ),
                    )
                }
            }
            SectionTitle(AbacusStrings.gameModesSection())
            val ta = save.mode(AbacusRunKind.TIME_ATTACK)
            val ac = save.mode(AbacusRunKind.ACCURACY)
            val en = save.mode(AbacusRunKind.ENDLESS)
            StatGrid(
                listOf(
                    Triple("${ta.bestScore}", AbacusStrings.timeAttackBestScore(), AbacusColors.orange),
                    Triple("${ta.mostCorrect} · ${ta.bestStreak}", AbacusStrings.timeAttackMostCorrectStreak(), AbacusColors.orange),
                    Triple("${ac.bestAccuracy}%", AbacusStrings.accuracyBest(), AbacusColors.turquoise),
                    Triple("${ac.bestScore}", AbacusStrings.accuracyBestScore(), AbacusColors.turquoise),
                    Triple("${en.mostCorrect}", AbacusStrings.endlessMostSolved(), AbacusColors.purple),
                    Triple("${en.bestScore} · ${en.bestStreak}", AbacusStrings.endlessBestScoreStreak(), AbacusColors.purple),
                ),
            )
            SectionTitle(AbacusStrings.dailyChallengeSection())
            StatGrid(
                listOf(
                    Triple("${save.daily.size}", AbacusStrings.daysCompleted(), AbacusColors.sky),
                    Triple("${save.dailyStreak(today)}", AbacusStrings.currentStreak(), AbacusColors.sky),
                    Triple("${save.longestDailyStreak}", AbacusStrings.longestStreak(), AbacusColors.sky),
                    Triple("${save.dailyBest}", AbacusStrings.personalBest(), AbacusColors.sky),
                ),
            )
        }
    }
}

// ---------------------------------------------------------------- Settings

@Composable
fun AbacusSettingsScreen(store: AbacusProgressStore, onBack: () -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val s = save.settings
    AbacusFrame {
        AbacusPage {
            AbacusTopBar(AbacusStrings.settings(), onBack)
            AbacusCard(Modifier.fillMaxWidth()) {
                ToggleRow(AbacusStrings.soundEffects(), AbacusStrings.soundEffectsDetail(), s.soundEffects) {
                    scope.launch { store.setSettings(s.copy(soundEffects = it)) }
                }
                ToggleRow(AbacusStrings.showReadout(), AbacusStrings.showReadoutDetail(), s.showReadout) {
                    scope.launch { store.setSettings(s.copy(showReadout = it)) }
                }
            }
            AbacusCard(Modifier.fillMaxWidth()) {
                Text(AbacusStrings.animation(), color = AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(AbacusStrings.animationDetail(), color = AbacusColors.muted, fontSize = 13.sp)
                Gap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (m in AbacusMotion.entries) ChoicePill(m.title, s.motion == m, AbacusColors.purple, { scope.launch { store.setSettings(s.copy(motion = m)) } }, Modifier.weight(1f))
                }
            }
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.locked) {
                Text(AbacusStrings.backgroundMusic(), color = AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(AbacusStrings.backgroundMusicDetail(), color = AbacusColors.muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(detail, color = AbacusColors.muted, fontSize = 13.sp)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = AbacusColors.turquoise))
    }
}
