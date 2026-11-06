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
import com.tamixa.ui.screen.kindora.Pip
import com.tamixa.ui.screen.kindora.PipMood
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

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
            AbacusTopBar("Abacus Speed Maths", actions.onBack) {
                CircleIconButton(Icons.Filled.Settings, "Settings", actions.onSettings)
            }
            Hero(save, animate)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("${save.totalStars}/${AbacusLevels.MAX_STARS}", "Stars", AbacusColors.yellow, Modifier.weight(1f))
                StatBox("${save.completedLevels}/${AbacusLevels.COUNT}", "Levels", AbacusColors.turquoise, Modifier.weight(1f))
                StatBox(save.rank, "Rank", AbacusColors.purple, Modifier.weight(1.3f).clickable(onClick = actions.onProgress))
            }
            val next = save.nextLevel
            AbacusButton(
                if (save.completedLevels == 0) "Start Learning · Level 1" else "Continue Learning · Level $next",
                { actions.onOpenLevel(next) },
                Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusGhostButton("Learn Abacus", actions.onLearn, Modifier.weight(1f), color = AbacusColors.turquoise)
                AbacusGhostButton("Select Level", actions.onLevels, Modifier.weight(1f), color = AbacusColors.purple)
            }

            SectionTitle("Game modes")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("⏱", "Time Attack", "Best ${save.mode(AbacusRunKind.TIME_ATTACK).bestScore}", AbacusColors.orange, Modifier.weight(1f)) { actions.onStartMode(AbacusRunKind.TIME_ATTACK) }
                ModeTile("🎯", "Accuracy", "Best ${save.mode(AbacusRunKind.ACCURACY).bestAccuracy}%", AbacusColors.turquoise, Modifier.weight(1f), actions.onModes)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeTile("♾", "Endless", "Best ${save.mode(AbacusRunKind.ENDLESS).mostCorrect} solved", AbacusColors.purple, Modifier.weight(1f)) { actions.onStartMode(AbacusRunKind.ENDLESS) }
                val today = abacusToday()
                val done = save.dailyRecord(today.toString()) != null
                ModeTile("📅", "Daily", if (done) "Done today ✓" else "Streak ${save.dailyStreak(today)}", AbacusColors.sky, Modifier.weight(1f), actions.onDaily)
            }

            SectionTitle("Your operations")
            for (op in AbacusOp.entries) OpProgressCard(save, op) { actions.onLevels() }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AbacusGhostButton("How to play", actions.onHowToPlay, Modifier.weight(1f), color = AbacusColors.sky)
                AbacusGhostButton("My progress", actions.onProgress, Modifier.weight(1f), color = AbacusColors.orangeDeep)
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
                Text("ABACUS SPEED MATHS", color = AbacusColors.navy, fontSize = 22.sp, fontWeight = FontWeight.Black, lineHeight = 26.sp)
                Text("Think Fast. Move Beads. Master Maths!", color = AbacusColors.orangeDeep, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Pip(PipMood.Happy, 64.dp, animate)
        }
        Gap(10.dp)
        SorobanBoard(Soroban.of(shown), onChange = null, animate = animate, height = 150.dp, showLabels = false)
        Text(
            "The beads show $shown",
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
                    "Levels ${AbacusLevels.firstLevelOf(op)}–${AbacusLevels.firstLevelOf(op) + 4} · $done/5 done" + (best?.let { " · best ${formatDuration(it)}" } ?: ""),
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
            AbacusTopBar("How to Play", onBack)
            val steps = listOf(
                "1. Pick a level" to "Levels 1–5 are addition, 6–10 subtraction, 11–15 multiplication and 16–20 division. Finish a level to open the next one.",
                "2. Read the question" to "Each level has 10 new random questions and a countdown for all 10. The clock starts when you press Start.",
                "3. Move the beads" to "Work out the answer on the abacus. Tap a bead, or drag it towards the beam to count it. You cannot type answers: the abacus is your pencil.",
                "4. Submit" to "Press Submit Answer. The game reads the number from your beads.",
                "5. Wrong? Keep going" to "You will see the right answer and how to get it. Fix your beads for half points, or move to the next question.",
                "6. Earn stars" to "First-try answers give 100 points; fixed answers give 50. 90% first-try accuracy earns 3 stars, 70% earns 2, and finishing with any correct answer earns 1.",
                "Pause" to "The pause button stops the clock and hides the question.",
            )
            for ((title, text) in steps) {
                AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.sky) {
                    Text(title, color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    BodyText(text)
                }
            }
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.orange) {
                Text("Reading the abacus", color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 16.sp)
                BodyText("Orange heaven beads are worth 5, turquoise earth beads 1. Only beads touching the beam count. This abacus shows 38:")
                Gap(8.dp)
                SorobanBoard(Soroban.of(38), onChange = null, animate = false, height = 160.dp, showDigits = true, highlightRods = setOf(0, 1))
            }
            AbacusButton("Learn the Soroban step by step", onLearn, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)))
        }
    }
}

// ---------------------------------------------------------------- Learn hub

internal fun tutorialTitle(id: String): String = when (id) {
    AbacusTutorials.BASICS -> "Soroban basics"
    else -> AbacusOp.byKey(id)?.let { "${it.title} on the abacus" } ?: id
}

internal fun tutorialDetail(id: String): String = when (id) {
    AbacusTutorials.BASICS -> "Beads, the beam, place value, and your first numbers"
    "add" -> "Adding beads, 5's friends, 10's friends and carrying"
    "sub" -> "Taking beads away, complements and borrowing"
    "mul" -> "Repeated addition and partial products in their places"
    "div" -> "Equal groups, dividend, divisor and quotient"
    else -> ""
}

@Composable
fun AbacusLearnScreen(store: AbacusProgressStore, onBack: () -> Unit, onOpenTutorial: (String) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    PlatformBackHandler { onBack() }
    AbacusFrame {
        AbacusPage {
            AbacusTopBar("Learn Abacus", onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pip(PipMood.Teaching, 72.dp, abacusAnimate(save.settings))
                HGap(10.dp)
                BodyText("Hi, I'm Pip! I'll show you every bead move. You can replay any lesson here whenever you like.", Modifier.weight(1f), color = AbacusColors.navy)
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
                        Text(if (seen) "✓ Seen" else "New", color = if (seen) AbacusColors.green else AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 13.sp)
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
            AbacusTopBar("Select Level", onBack) {
                Text("★ ${save.totalStars}/${AbacusLevels.MAX_STARS}", color = AbacusColors.orangeDeep, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            for (op in AbacusOp.entries) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    OpBadge(op, 34.dp)
                    HGap(10.dp)
                    Text("World ${op.ordinal + 1} · ${op.title}", color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp)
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
        Modifier.fillMaxWidth().semantics { contentDescription = "Level $n, ${spec.range}, ${if (unlocked) "${best.stars} stars" else "locked"}" },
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
                    "e.g. ${spec.example} · 10 questions · ${formatClock(spec.timeLimitSeconds * 1000L)}" +
                        if (best.score > 0) " · best ${best.score}" else "",
                    color = AbacusColors.muted, fontSize = 12.sp,
                )
                if (!unlocked) Text("Finish level ${n - 1} to open", color = AbacusColors.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
            AbacusTopBar("Game Modes", onBack)
            ModeCard("⏱ Time Attack", "Solve as many questions as you can in 60 seconds. All four operations, getting harder as you go.", AbacusColors.orange) {
                val m = save.mode(AbacusRunKind.TIME_ATTACK)
                Text("Best score ${m.bestScore} · most correct ${m.mostCorrect} · best streak ${m.bestStreak}", color = AbacusColors.muted, fontSize = 13.sp)
                AbacusButton("Start Time Attack", onStartTimeAttack, Modifier.fillMaxWidth())
            }
            ModeCard("🎯 Accuracy Challenge", "10 mixed questions. Take your time and aim for every answer right first time.", AbacusColors.turquoise) {
                val m = save.mode(AbacusRunKind.ACCURACY)
                Text("Best accuracy ${m.bestAccuracy}% · best score ${m.bestScore}", color = AbacusColors.muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (d in AccuracyDifficulty.entries) ChoicePill(d.title, d == difficulty, AbacusColors.turquoise, { difficulty = d }, Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Use a timer", color = AbacusColors.navy, fontWeight = FontWeight.Bold)
                        Text("3 minutes for all 10 (off by default)", color = AbacusColors.muted, fontSize = 12.sp)
                    }
                    Switch(timed, { timed = it }, colors = SwitchDefaults.colors(checkedTrackColor = AbacusColors.turquoise))
                }
                AbacusButton("Start Accuracy Challenge", { onStartAccuracy(difficulty, timed) }, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.turquoise, Color(0xFF16A394)))
            }
            ModeCard("♾ Endless Challenge", "Questions keep getting harder until your first wrong answer. Stop whenever you like.", AbacusColors.purple) {
                val m = save.mode(AbacusRunKind.ENDLESS)
                Text("Most solved ${m.mostCorrect} · best score ${m.bestScore} · longest streak ${m.bestStreak}", color = AbacusColors.muted, fontSize = 13.sp)
                AbacusButton("Start Endless", onStartEndless, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.purple, Color(0xFF5B45D6)))
            }
            ModeCard("📅 Daily Abacus Challenge", "10 fresh questions every day, the same all day. One official score a day; practise as often as you like.", AbacusColors.sky) {
                AbacusButton("Open today's challenge", onDaily, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.sky, Color(0xFF2A9DCC)))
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
            AbacusTopBar("Daily Abacus Challenge", onBack)
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.sky) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(today.toString(), color = AbacusColors.muted, fontWeight = FontWeight.Bold)
                        Text(
                            if (record == null) "Today's 10 questions are ready" else "Done today! Score ${record.score}",
                            color = AbacusColors.navy, fontWeight = FontWeight.Black, fontSize = 18.sp,
                        )
                        BodyText(
                            if (record == null) "All four operations. Your first finished try is your official score for today."
                            else "${record.correct}/10 correct · ${record.accuracy}% first try · ${formatDuration(record.timeMs)}. Practise the same questions again; it won't change today's score.",
                        )
                    }
                    Pip(if (record == null) PipMood.Excited else PipMood.Celebrating, 68.dp, abacusAnimate(save.settings))
                }
                Gap(10.dp)
                if (record == null) AbacusButton("Play today's challenge", { onPlay(false) }, Modifier.fillMaxWidth(), colors = listOf(AbacusColors.sky, Color(0xFF2A9DCC)))
                else AbacusGhostButton("Practise today's questions", { onPlay(true) }, Modifier.fillMaxWidth(), color = AbacusColors.sky)
            }
            StatGrid(
                listOf(
                    Triple("${save.dailyStreak(today)}", "Current streak (days)", AbacusColors.orange),
                    Triple("${save.longestDailyStreak}", "Longest streak", AbacusColors.purple),
                    Triple("${save.daily.size}", "Days completed", AbacusColors.turquoise),
                    Triple("${save.dailyBest}", "Personal best", AbacusColors.yellow),
                ),
            )
            SectionTitle("Last 14 days")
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics { contentDescription = "$day ${if (done) "done" else "not played"}" }) {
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
            AbacusTopBar("My Progress", onBack)
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.purple) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Rank", color = AbacusColors.muted, fontWeight = FontWeight.Bold)
                        Text(save.rank, color = AbacusColors.purple, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    }
                    Pip(PipMood.Celebrating, 64.dp, abacusAnimate(save.settings))
                }
            }
            SectionTitle("Overall")
            StatGrid(
                listOf(
                    Triple("${save.completedLevels}/${AbacusLevels.COUNT}", "Levels completed", AbacusColors.turquoise),
                    Triple("${save.totalStars}/${AbacusLevels.MAX_STARS}", "Stars", AbacusColors.yellow),
                    Triple("${save.totalAttempted}", "Questions attempted", AbacusColors.sky),
                    Triple("${save.totalFirstTry}", "Correct first try", AbacusColors.green),
                    Triple("${save.accuracy}%", "Overall accuracy", AbacusColors.purple),
                    Triple(formatDuration(save.practiceMs), "Practice time", AbacusColors.orange),
                    Triple("${save.totalScore}", "Total score", AbacusColors.orangeDeep),
                    Triple("${save.totalSolved}", "Questions solved", AbacusColors.turquoise),
                ),
            )
            SectionTitle("By operation")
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
                            Triple("${save.levelsCompleted(op)}/5", "Levels", opColor(op)),
                            Triple("${stats.solved}", "Solved", opColor(op)),
                            Triple("${stats.accuracy}%", "Accuracy", opColor(op)),
                            Triple(save.bestTime(op)?.let { formatDuration(it) } ?: "–", "Best level time", opColor(op)),
                        ),
                    )
                }
            }
            SectionTitle("Game modes")
            val ta = save.mode(AbacusRunKind.TIME_ATTACK)
            val ac = save.mode(AbacusRunKind.ACCURACY)
            val en = save.mode(AbacusRunKind.ENDLESS)
            StatGrid(
                listOf(
                    Triple("${ta.bestScore}", "Time Attack best score", AbacusColors.orange),
                    Triple("${ta.mostCorrect} · ${ta.bestStreak}", "Time Attack most correct · streak", AbacusColors.orange),
                    Triple("${ac.bestAccuracy}%", "Accuracy best", AbacusColors.turquoise),
                    Triple("${ac.bestScore}", "Accuracy best score", AbacusColors.turquoise),
                    Triple("${en.mostCorrect}", "Endless most solved", AbacusColors.purple),
                    Triple("${en.bestScore} · ${en.bestStreak}", "Endless best score · streak", AbacusColors.purple),
                ),
            )
            SectionTitle("Daily challenge")
            StatGrid(
                listOf(
                    Triple("${save.daily.size}", "Days completed", AbacusColors.sky),
                    Triple("${save.dailyStreak(today)}", "Current streak", AbacusColors.sky),
                    Triple("${save.longestDailyStreak}", "Longest streak", AbacusColors.sky),
                    Triple("${save.dailyBest}", "Personal best", AbacusColors.sky),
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
            AbacusTopBar("Settings", onBack)
            AbacusCard(Modifier.fillMaxWidth()) {
                ToggleRow("Sound effects", "Bead clicks, right and wrong answers, timer ticks", s.soundEffects) {
                    scope.launch { store.setSettings(s.copy(soundEffects = it)) }
                }
                ToggleRow("Show the number under the abacus", "Turn off for extra practice reading the beads", s.showReadout) {
                    scope.launch { store.setSettings(s.copy(showReadout = it)) }
                }
            }
            AbacusCard(Modifier.fillMaxWidth()) {
                Text("Animation", color = AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Gentle keeps bead movement but calms celebrations. Off stops all motion. Your phone's reduce-motion setting is always respected.", color = AbacusColors.muted, fontSize = 13.sp)
                Gap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (m in AbacusMotion.entries) ChoicePill(m.title, s.motion == m, AbacusColors.purple, { scope.launch { store.setSettings(s.copy(motion = m)) } }, Modifier.weight(1f))
                }
            }
            AbacusCard(Modifier.fillMaxWidth(), accent = AbacusColors.locked) {
                Text("Background music", color = AbacusColors.navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Not available yet: the app has no music track. Sound effects work.", color = AbacusColors.muted, fontSize = 13.sp)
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
