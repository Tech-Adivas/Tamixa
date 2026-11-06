package com.tamixa.ui.screen.kindora

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.kindora.KindoraAge
import com.tamixa.game.kindora.KindoraCatalog
import com.tamixa.game.kindora.KindoraCompletion
import com.tamixa.game.kindora.KindoraFeedback
import com.tamixa.game.kindora.KindoraLevels
import com.tamixa.game.kindora.KindoraProgressStore
import com.tamixa.game.kindora.KindoraPuzzle
import com.tamixa.game.kindora.KindoraScore
import com.tamixa.game.kindora.KindoraScoring
import com.tamixa.game.kindora.KindoraSettings
import com.tamixa.game.kindora.KindoraSuspended
import com.tamixa.game.kindora.SortEngine
import com.tamixa.game.kindora.SortScene
import com.tamixa.game.kindora.SortSpec
import com.tamixa.game.kindora.SortState
import com.tamixa.game.memory.MemoryTone
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.ui.components.RewardEarnedPanel
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.catcher.GlassPanel
import com.tamixa.ui.screen.rhyme.catcher.Stars
import com.tamixa.ui.screen.tangram.Confetti
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Phase { Preview, Play, Complete }

private fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"

/**
 * One Kindora level: preview (story, Pip, objective) → gameplay (validated interactions, hints, Pip reactions,
 * auto-saved state, pause menu) → completion (stars, Kindness & Knowledge, takeaway, shared reward) and, after a
 * world's fourth level, the world-complete celebration.
 */
@Composable
fun KindoraLevelScreen(
    level: Int,
    store: KindoraProgressStore,
    rewards: TamixaRewardRepository,
    onBack: () -> Unit,
    onShowLevels: (world: Int) -> Unit,
    onOpenLevel: (Int) -> Unit,
) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val scope = rememberCoroutineScope()
    val info = KindoraCatalog.level(level)
    val age = save.ageGroup ?: KindoraAge.EXPLORER
    val settings = save.settings
    val animate = kindoraAnimate(settings)
    val puzzle = remember(level, age) { KindoraLevels.puzzle(level, age) }

    var phase by remember(level) { mutableStateOf(Phase.Preview) }
    var paused by remember { mutableStateOf(false) }
    var sortState by remember(level, age) { mutableStateOf(SortState()) }
    var mood by remember(level) { mutableStateOf(PipMood.Happy) }
    var line by remember(level) { mutableStateOf(info.pipLine) }
    var completion by remember { mutableStateOf<KindoraCompletion?>(null) }
    var finalScore by remember { mutableStateOf(KindoraScore()) }
    var reward by remember { mutableStateOf<RewardOutcome?>(null) }
    var showWorld by remember { mutableStateOf(false) }

    val resumable = save.suspended?.takeIf { it.level == level && it.age == age.key && it.sort != null }

    fun persist(state: SortState) {
        scope.launch { store.suspend(KindoraSuspended(level, age.key, sort = state)) }
    }

    fun react(feedback: KindoraFeedback) {
        line = feedback.message
        mood = when (feedback) {
            is KindoraFeedback.Correct -> PipMood.Happy
            is KindoraFeedback.Incorrect -> PipMood.Thinking
            is KindoraFeedback.Info -> PipMood.Curious
            is KindoraFeedback.Solved -> PipMood.Celebrating
        }
        playSfx(settings, when (feedback) { is KindoraFeedback.Correct -> MemoryTone.Match; is KindoraFeedback.Solved -> MemoryTone.Complete; else -> MemoryTone.Flip })
        narrate(settings, feedback.message)
    }

    fun finish(score: KindoraScore) {
        finalScore = score
        scope.launch {
            val result = store.recordCompletion(level, score, age)
            completion = result
            phase = Phase.Complete
            showWorld = result.worldJustCompleted != null
            reward = rewards.reportCompletion(TamixaGames.KINDORA, "level-$level", result.stars)
        }
    }

    fun start(fresh: Boolean) {
        sortState = if (!fresh && resumable?.sort != null) resumable.sort else SortState()
        if (fresh) scope.launch { store.clearSuspended(level) }
        mood = PipMood.Helping
        line = info.challenge
        narrate(settings, info.challenge)
        phase = Phase.Play
    }

    PlatformBackHandler {
        when {
            phase == Phase.Play && !paused -> paused = true
            paused -> paused = false
            else -> onBack()
        }
    }

    KindoraFrame(settings, info.world) {
        when (phase) {
            Phase.Preview -> Preview(level, age, puzzle, resumable != null, settings, animate, save.cosmetics, onBack, onStart = ::start)
            Phase.Play -> when (puzzle) {
                is KindoraPuzzle.Sort -> PlayLayout(
                    level = level,
                    progress = SortEngine.progress(puzzle.spec, sortState),
                    starsNow = KindoraScoring.stars(sortState.score, age),
                    mood = mood, line = line, animate = animate, cosmetics = save.cosmetics,
                    instruction = info.challenge,
                    settings = settings,
                    onPause = { paused = true },
                    onHint = {
                        val (s, text) = SortEngine.hint(puzzle.spec, sortState)
                        sortState = s
                        mood = PipMood.Teaching
                        line = text
                        playSfx(settings, MemoryTone.Flip)
                        narrate(settings, text)
                        persist(s)
                    },
                ) {
                    SortBoard(puzzle.spec, puzzle.scene, sortState, age, animate) { tokenId, binId ->
                        val (next, feedback) = SortEngine.drop(puzzle.spec, sortState, tokenId, binId)
                        sortState = next
                        react(feedback)
                        if (feedback is KindoraFeedback.Solved) finish(next.score) else persist(next)
                        feedback
                    }
                }
                KindoraPuzzle.NotBuilt -> Unit
            }
            Phase.Complete -> completion?.let { c ->
                CompleteScreen(level, c, finalScore, reward, animate, save.cosmetics, settings,
                    onReplay = { completion = null; reward = null; start(fresh = true) },
                    onContinue = {
                        if (level < KindoraCatalog.LEVEL_COUNT && KindoraCatalog.level(level + 1).world == info.world) onOpenLevel(level + 1)
                        else onShowLevels(info.world)
                    },
                    onLevels = { onShowLevels(info.world) },
                )
            }
        }
        if (paused) PauseMenu(
            settings = settings,
            onResume = { paused = false },
            onRestart = { paused = false; start(fresh = true) },
            onSettings = { scope.launch { store.setSettings(it) } },
            onLevels = { paused = false; persist(sortState); onShowLevels(info.world) },
        )
        if (showWorld) completion?.worldJustCompleted?.let { w ->
            WorldCompleteOverlay(w, save.worldStars(w), animate, save.cosmetics) { showWorld = false }
        }
    }
}

// ======================================================================================================= preview

@Composable
private fun Preview(
    level: Int, age: KindoraAge, puzzle: KindoraPuzzle, canResume: Boolean, settings: KindoraSettings, animate: Boolean,
    cosmetics: List<Int>, onBack: () -> Unit, onStart: (fresh: Boolean) -> Unit,
) {
    val info = KindoraCatalog.level(level)
    LaunchedEffect(level) { narrate(settings, "${info.title}. ${info.story} ${info.pipLine}") }
    Column(Modifier.fillMaxSize()) {
        KindoraTopBar("Level $level", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                WorldScene(info.world, animate, Modifier.fillMaxSize())
                Text(info.emoji, fontSize = 64.sp, modifier = Modifier.align(Alignment.Center).offset(y = (-20).dp))
            }
            Text(info.title, color = Color.White, style = TextStyle(fontSize = ksp(25), fontWeight = FontWeight.Black), textAlign = TextAlign.Center)
            Text("${KindoraCatalog.world(info.world).title} · ${age.modeName}", color = worldAccent(info.world), style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold))
            GlassPanel(Modifier.widthIn(max = 560.dp).fillMaxWidth(), glow = worldAccent(info.world)) {
                Text(info.story, color = Color.White, style = TextStyle(fontSize = ksp(16), lineHeight = ksp(23)), modifier = Modifier.padding(14.dp))
            }
            PipSays(PipMood.Curious, info.pipLine, animate, Modifier.widthIn(max = 560.dp), cosmetics = cosmetics)
            GlassPanel(Modifier.widthIn(max = 560.dp).fillMaxWidth(), glow = KindoraPalette.gold) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🎯 Objective", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
                    Text(info.objective, color = Color.White, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.Bold))
                    Text("🧩 ${info.challenge}", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(14)))
                }
            }
            Box(Modifier.widthIn(max = 560.dp)) {
                if (puzzle is KindoraPuzzle.NotBuilt) {
                    GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.orange) {
                        Text("Pip is still building this level's puzzle. It will be playable soon!", color = Color.White, modifier = Modifier.padding(14.dp))
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canResume) {
                        Play3DButton("Resume where I stopped", KindoraCyanStyle, { onStart(false) })
                        Play3DButton("Start over", KindoraVioletStyle, { onStart(true) }, showIcon = false)
                    } else Play3DButton(info.startLabel, KindoraPlayStyle, { onStart(true) })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ======================================================================================================= play layout

@Composable
private fun PlayLayout(
    level: Int, progress: Float, starsNow: Int, mood: PipMood, line: String, animate: Boolean, cosmetics: List<Int>,
    instruction: String, settings: KindoraSettings, onPause: () -> Unit, onHint: () -> Unit, board: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // Header.
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton("Pause", onPause) { Icon(Icons.Filled.Pause, null, tint = Color.White) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Level $level · ${KindoraCatalog.level(level).title}", color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold), maxLines = 1)
                GlowProgressBar(progress, listOf(Color(0xFFA5F3FC), KindoraPalette.leaf), KindoraPalette.leaf)
            }
            Spacer(Modifier.width(10.dp))
            Stars(starsNow, 18.dp)
        }
        // Objective area: Pip reacts.
        Box(Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
            PipSays(mood, line, animate, pipSize = 72.dp, cosmetics = cosmetics)
        }
        Spacer(Modifier.height(8.dp))
        // Game environment.
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) { board() }
        // Bottom: hint, narration, instruction.
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(150.dp)) { Play3DButton("💡 Hint", KindoraVioletStyle, onHint, contentDescription = "Hint", showIcon = false) }
            Spacer(Modifier.width(10.dp))
            Text(instruction, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)), modifier = Modifier.weight(1f), maxLines = 3)
            if (settings.narration) RoundButton("Read aloud", { narrate(settings, "$line. $instruction") }) { Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = Color.White) }
        }
    }
}

// ======================================================================================================= sort board

/**
 * Litter (or sea rubbish) on the scene and the bins below. Drag a thing onto a bin, or tap it and then tap a bin.
 * Right: it snaps into the bin with a sparkle. Wrong: it shakes and stays so the child can try again.
 */
@Composable
private fun SortBoard(
    spec: SortSpec, scene: SortScene, state: SortState, age: KindoraAge, animate: Boolean,
    onDrop: (tokenId: String, binId: String) -> KindoraFeedback,
) {
    val binBounds = remember { mutableStateMapOf<String, Rect>() }
    var selected by remember { mutableStateOf<String?>(null) }
    val shakes = remember { mutableStateMapOf<String, Animatable<Float, AnimationVector1D>>() }
    val pulses = remember { mutableStateMapOf<String, Animatable<Float, AnimationVector1D>>() }
    val scope = rememberCoroutineScope()
    val big = age == KindoraAge.TODDLER
    val tokenSize = if (big) 88.dp else if (spec.tokens.size > 8) 64.dp else 74.dp

    fun handle(tokenId: String, binId: String) {
        val feedback = onDrop(tokenId, binId)
        selected = null
        if (feedback is KindoraFeedback.Incorrect) scope.launch {
            val a = shakes.getOrPut(tokenId) { Animatable(0f) }
            a.snapTo(0f); a.animateTo(1f, tween(450))
        } else scope.launch {
            val p = pulses.getOrPut(binId) { Animatable(0f) }
            p.snapTo(1f); p.animateTo(0f, tween(600))
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Scene with the items.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(Color.Black.copy(alpha = 0.15f), RoundedCornerShape(24.dp))) {
            WorldScene(if (scene == SortScene.OCEAN) 2 else 1, animate, Modifier.matchParentSize(), healed = SortEngine.progress(spec, state))
            val remaining = SortEngine.remaining(spec, state)
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            val tokenPx = with(density) { tokenSize.toPx() }
            val cols = if (spec.tokens.size <= 4) spec.tokens.size.coerceAtLeast(1) else 4
            spec.tokens.forEachIndexed { index, token -> if (token in remaining) key(token.id) {
                // Deterministic scattered spots across the scene.
                val col = index % cols
                val row = index / cols
                val rows = (spec.tokens.size + cols - 1) / cols
                val jx = ((index * 37) % 11 - 5) / 100f
                val jy = ((index * 53) % 9 - 4) / 100f
                val x = ((col + 0.5f) / cols + jx) * w - tokenPx / 2
                val y = ((row + 0.5f) / rows * 0.85f + 0.05f + jy) * h - tokenPx / 2
                var drag by remember(token.id) { mutableStateOf(Offset.Zero) }
                var start by remember(token.id) { mutableStateOf(Rect.Zero) }
                val shake = shakes[token.id]?.value ?: 0f
                Column(
                    Modifier
                        .offset { IntOffset((x.coerceIn(0f, w - tokenPx) + drag.x + shakeOffset(shake, 24f)).roundToInt(), (y.coerceIn(0f, h - tokenPx) + drag.y).roundToInt()) }
                        .onGloballyPositioned { start = it.boundsInRoot() }
                        .pointerInput(token.id) {
                            detectDragGestures(
                                onDragStart = { selected = token.id },
                                onDragEnd = {
                                    val center = start.center
                                    val hit = binBounds.entries.firstOrNull { it.value.contains(center) }?.key
                                    drag = Offset.Zero
                                    if (hit != null) handle(token.id, hit)
                                },
                                onDragCancel = { drag = Offset.Zero },
                            ) { change, amount -> change.consume(); drag += amount }
                        }
                        .clickable(role = Role.Button) { selected = if (selected == token.id) null else token.id }
                        .semantics { contentDescription = "${token.label}. Tap, then tap a bin." }
                        .graphicsLayer { val s = if (selected == token.id) 1.12f else 1f; scaleX = s; scaleY = s },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(tokenSize)
                            .background(Brush.radialGradient(listOf(Color.White, Color(0xFFE0F2FE))), CircleShape)
                            .border(if (selected == token.id) 4.dp else 2.dp, if (selected == token.id) KindoraPalette.gold else Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text(token.emoji, fontSize = (tokenSize.value * 0.48f).sp) }
                    if (!big) Text(
                        token.label, color = Color.White, style = TextStyle(fontSize = ksp(11), fontWeight = FontWeight.Bold), maxLines = 1,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            } }
        }
        Spacer(Modifier.height(10.dp))
        // Bins.
        val perRow = when { spec.bins.size <= 3 -> spec.bins.size; spec.bins.size == 4 -> 4; else -> 3 }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.bins.chunked(perRow).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { bin ->
                        val color = Color(bin.colorArgb)
                        val count = state.placed.count { it.value == bin.id }
                        val pulse = pulses[bin.id]?.value ?: 0f
                        Column(
                            Modifier.weight(1f)
                                .height(if (big) 120.dp else 92.dp)
                                .onGloballyPositioned { binBounds[bin.id] = it.boundsInRoot() }
                                .graphicsLayer { val s = 1f + 0.08f * pulse; scaleX = s; scaleY = s }
                                .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.6f))), RoundedCornerShape(18.dp))
                                .border(if (selected != null) 3.dp else 2.dp, if (pulse > 0f) KindoraPalette.gold else Color.White.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button) { selected?.let { handle(it, bin.id) } }
                                .semantics { contentDescription = "${bin.label} bin, $count inside" }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Text(bin.emoji, fontSize = if (big) 40.sp else 28.sp)
                            Text(bin.label, color = Color.White, style = TextStyle(fontSize = ksp(12), fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, maxLines = 2)
                            if (count > 0) Text("✓ $count", color = Color.White, style = TextStyle(fontSize = ksp(12), fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

// ======================================================================================================= pause

@Composable
private fun PauseMenu(
    settings: KindoraSettings, onResume: () -> Unit, onRestart: () -> Unit,
    onSettings: (KindoraSettings) -> Unit, onLevels: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = onResume), contentAlignment = Alignment.Center) {
        GlassPanel(Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth().clickable(enabled = false) {}, glow = KindoraPalette.cyan, corner = 28.dp) {
            Column(Modifier.background(KindoraPalette.navy.copy(alpha = 0.9f)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paused", color = Color.White, style = TextStyle(fontSize = ksp(24), fontWeight = FontWeight.Black))
                Text("Your puzzle is saved.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
                Play3DButton("Resume", KindoraPlayStyle, onResume)
                Play3DButton("Restart level", KindoraVioletStyle, onRestart, showIcon = false)
                SettingRow("Sound effects", "Chimes and reward sounds", settings.soundEffects) { onSettings(settings.copy(soundEffects = it)) }
                SettingRow("Narration", "Pip reads aloud", settings.narration) { onSettings(settings.copy(narration = it)) }
                SettingRow("Reduced motion", "Fewer animations", settings.reducedMotion) { onSettings(settings.copy(reducedMotion = it)) }
                SettingRow("Easier reading", "Larger text", settings.largeText) { onSettings(settings.copy(largeText = it)) }
                Play3DButton("Level selection", KindoraCyanStyle, onLevels, showIcon = false)
            }
        }
    }
}

// ======================================================================================================= complete

@Composable
private fun CompleteScreen(
    level: Int, c: KindoraCompletion, score: KindoraScore, reward: RewardOutcome?, animate: Boolean, cosmetics: List<Int>,
    settings: KindoraSettings, onReplay: () -> Unit, onContinue: () -> Unit, onLevels: () -> Unit,
) {
    val info = KindoraCatalog.level(level)
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        playSfx(settings, MemoryTone.Complete)
        narrate(settings, "Level complete! ${info.takeaway}")
        if (animate) burst.animateTo(1f, tween(900)) else burst.snapTo(1f)
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Pip(PipMood.Celebrating, 170.dp, animate, cosmetics = cosmetics)
            Text("Level complete!", color = Color.White, style = TextStyle(fontSize = ksp(28), fontWeight = FontWeight.Black))
            Text(info.title, color = KindoraPalette.cyan, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.semantics { contentDescription = "${c.stars} of 3 stars" }) {
                repeat(3) { i ->
                    val shown = (burst.value * 3f - i).coerceIn(0f, 1f)
                    Text(if (i < c.stars) "⭐" else "☆", fontSize = 46.sp, color = Color.White, modifier = Modifier.graphicsLayer { scaleX = 0.4f + 0.6f * shown; scaleY = 0.4f + 0.6f * shown; alpha = 0.3f + 0.7f * shown })
                }
            }
            if (!c.firstCompletion && !c.newBestStars) Text("Replay finished — your best result is kept.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
            GlassPanel(Modifier.widthIn(max = 520.dp).fillMaxWidth(), glow = KindoraPalette.coral) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("💗 Kindness & Knowledge: +${c.kindnessKnowledge}", color = KindoraPalette.coral, style = TextStyle(fontSize = ksp(17), fontWeight = FontWeight.ExtraBold))
                    Text("${plural(score.helpfulActions, "helpful action")} · ${plural(score.corrections, "mistake")} fixed · ${plural(score.hintsUsed, "hint")}", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
                }
            }
            GlassPanel(Modifier.widthIn(max = 520.dp).fillMaxWidth(), glow = KindoraPalette.leaf) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🌱 What we learned", color = KindoraPalette.leaf, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                    Text(info.takeaway, color = Color.White, style = TextStyle(fontSize = ksp(16), lineHeight = ksp(22)))
                }
            }
            RewardEarnedPanel(reward, Modifier.widthIn(max = 520.dp))
            if (level < KindoraCatalog.LEVEL_COUNT) {
                val next = KindoraCatalog.level(level + 1)
                Text("Next: Level ${next.number} · ${next.title} is unlocked!", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
            }
            Box(Modifier.widthIn(max = 520.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Play3DButton("Continue", KindoraPlayStyle, onContinue)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { Play3DButton("Replay", KindoraVioletStyle, onReplay, showIcon = false) }
                        Box(Modifier.weight(1f)) { Play3DButton("Levels", KindoraCyanStyle, onLevels, showIcon = false) }
                    }
                }
            }
        }
        if (animate) Confetti(Modifier.fillMaxSize())
    }
}

// ======================================================================================================= world complete

/** The world heals (its scene brightens from grey to full colour), stars, summary and Pip's new cosmetic. */
@Composable
private fun WorldCompleteOverlay(world: Int, stars: Int, animate: Boolean, cosmetics: List<Int>, onClose: () -> Unit) {
    val info = KindoraCatalog.world(world)
    val heal = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) { if (animate) heal.animateTo(1f, tween(1800)) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
        GlassPanel(Modifier.padding(20.dp).widthIn(max = 460.dp).fillMaxWidth(), glow = worldAccent(world), corner = 30.dp) {
            Column(
                Modifier.background(KindoraPalette.navy.copy(alpha = 0.92f)).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("World $world restored!", color = Color.White, style = TextStyle(fontSize = ksp(24), fontWeight = FontWeight.Black))
                Box(Modifier.fillMaxWidth().height(160.dp).graphicsLayer { alpha = 0.4f + 0.6f * heal.value }) {
                    WorldScene(world, animate, Modifier.fillMaxSize(), healed = heal.value)
                }
                Text("⭐ $stars / 12 stars", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(18), fontWeight = FontWeight.ExtraBold))
                Text(info.summary, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(14)), textAlign = TextAlign.Center)
                Pip(PipMood.Celebrating, 120.dp, animate, cosmetics = cosmetics)
                Text("New for Pip: ${info.cosmeticName}!", color = worldAccent(world), style = TextStyle(fontSize = ksp(17), fontWeight = FontWeight.ExtraBold))
                if (world < KindoraCatalog.WORLD_COUNT) Text("World ${world + 1} · ${KindoraCatalog.world(world + 1).title} is now open!", color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                Play3DButton("Hooray!", KindoraPlayStyle, onClose, showIcon = false)
            }
        }
        if (animate) Confetti(Modifier.fillMaxSize())
    }
}
