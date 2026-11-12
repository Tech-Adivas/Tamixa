package com.tamixa.ui.screen.memory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamixa.game.memory.MemoryBoardLayout
import com.tamixa.game.memory.MemoryEngine
import com.tamixa.game.memory.MemoryEvent
import com.tamixa.game.memory.MemoryGameState
import com.tamixa.game.memory.MemoryLevel
import com.tamixa.game.memory.MemoryLevels
import com.tamixa.game.memory.MemoryPhase
import com.tamixa.game.memory.MemoryProgressStore
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.ui.components.TamixaMascot
import com.tamixa.ui.screen.tangram.AnimatedStar
import com.tamixa.ui.screen.tangram.Confetti
import com.tamixa.ui.components.FrostedControlButton
import com.tamixa.ui.components.FrostedSurface
import com.tamixa.ui.components.FrostedUi
import com.tamixa.ui.screen.puzzle.FrostedPill
import com.tamixa.ui.screen.puzzle.PuzzleOverlay
import com.tamixa.ui.screen.puzzle.PuzzleProgressBar
import com.tamixa.ui.screen.puzzle.PuzzleScaffold
import com.tamixa.ui.screen.puzzle.StarRow
import com.tamixa.ui.strings.MemoryMatchStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val CARD_GAP_DP = 8f
/** Smallest comfortable touch target for small fingers. */
private const val MIN_CARD_DP = 58f
private const val MAX_CARD_DP = 150f
private const val CLOCK_TICK_MS = 1_000L
private const val PREVIEW_TICK_MS = 100L

/** A short message under the stats; [id] makes repeated texts restart their timer. */
private data class Banner(val text: String, val id: Int, val durationMs: Long = 1_600L)

internal fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

/** One Memory Match level: preview, play, hints, pause menu, and the celebration when every pair is found. */
@Composable
fun MemoryGameScreen(
    levelNumber: Int,
    progressStore: MemoryProgressStore,
    /** Shared Tamixa rewards (one balance for every game). */
    rewards: com.tamixa.game.rewards.TamixaRewardRepository,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
    onShowLevels: () -> Unit,
) {
    val level = remember(levelNumber) { MemoryLevels.byNumber(levelNumber) ?: MemoryLevels.all.first() }
    var game by remember(level.number) { mutableStateOf(MemoryEngine.generateLevel(level)) }
    val progress by progressStore.progress.collectAsState()
    val soundOn = progress.soundOn
    val scope = rememberCoroutineScope()

    var showCompletion by remember(level.number) { mutableStateOf(false) }
    var earnedStars by remember(level.number) { mutableStateOf(1) }
    var rewardOutcome by remember(level.number) { mutableStateOf<com.tamixa.game.rewards.RewardOutcome?>(null) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var banner by remember { mutableStateOf<Banner?>(null) }
    var bannerSerial by remember { mutableStateOf(0) }
    fun showBanner(text: String, durationMs: Long = 1_600L) {
        bannerSerial += 1
        banner = Banner(text, bannerSerial, durationMs)
    }
    fun play(tone: MemoryTone) { if (soundOn) MemorySound.play(tone) }

    LaunchedEffect(Unit) { progressStore.loadProgress() }

    // Preview countdown (pauses with the game; a restart starts a fresh one).
    var previewLeftMs by remember(level.number, game.round) { mutableLongStateOf(level.previewMs) }
    LaunchedEffect(game.round, game.phase == MemoryPhase.Preview, game.paused) {
        if (game.phase != MemoryPhase.Preview || game.paused) return@LaunchedEffect
        val token = game.token
        while (previewLeftMs > 0) {
            delay(PREVIEW_TICK_MS)
            previewLeftMs = (previewLeftMs - PREVIEW_TICK_MS).coerceAtLeast(0)
        }
        game = MemoryEngine.endPreview(game, token)
        showBanner(MemoryMatchStrings.letsPlay(), 1_200L)
    }

    // Two different pictures turn back after a short look. Pausing holds them; a restart makes the timer stale.
    val mismatchShowing = game.phase is MemoryPhase.Mismatch
    LaunchedEffect(game.token, mismatchShowing, game.paused) {
        if (!mismatchShowing || game.paused) return@LaunchedEffect
        val token = game.token
        delay(MemoryEngine.MISMATCH_SHOW_MS)
        game = MemoryEngine.resolveMismatch(game, token)
    }

    val hintShowing = game.phase is MemoryPhase.Hinting
    LaunchedEffect(game.token, hintShowing, game.paused) {
        if (!hintShowing || game.paused) return@LaunchedEffect
        val token = game.token
        delay(MemoryEngine.HINT_SHOW_MS)
        game = MemoryEngine.endHint(game, token)
    }

    LaunchedEffect(game.round, game.clockRunning) {
        while (game.clockRunning) {
            delay(CLOCK_TICK_MS)
            game = MemoryEngine.tick(game, CLOCK_TICK_MS)
        }
    }

    // Sounds and friendly messages. A mismatch never plays a "wrong" sound.
    LaunchedEffect(game.eventSerial) {
        when (val e = game.lastEvent) {
            is MemoryEvent.Flipped -> play(MemoryTone.Flip)
            is MemoryEvent.Matched -> {
                play(MemoryTone.Match)
                showBanner(MemoryMatchStrings.praise(game.matchedPairs))
            }
            is MemoryEvent.Mismatched -> {
                play(MemoryTone.Flip)
                showBanner(MemoryMatchStrings.encouragement(game.moves))
            }
            is MemoryEvent.HintShown -> showBanner(MemoryMatchStrings.hintLook(), MemoryEngine.HINT_SHOW_MS)
            MemoryEvent.Completed -> play(MemoryTone.Complete)
            null -> Unit
        }
    }
    LaunchedEffect(banner) {
        val b = banner ?: return@LaunchedEffect
        delay(b.durationMs)
        if (banner?.id == b.id) banner = null
    }

    LaunchedEffect(game.round, game.isCompleted) {
        if (!game.isCompleted) return@LaunchedEffect
        earnedStars = progressStore.recordCompletion(level, game.moves, game.elapsedMs)
        rewardOutcome = null
        // The shared reward service decides what this completion earns (first time / new best only).
        launch { rewardOutcome = rewards.reportCompletion(com.tamixa.game.rewards.TamixaGames.MEMORY_MATCH, "level-${level.number}", earnedStars) }
        delay(900)
        showCompletion = true
    }

    val onRestart: () -> Unit = {
        showRestartConfirm = false
        showCompletion = false
        banner = null
        game = MemoryEngine.restartLevel(game)
    }
    val requestRestart: () -> Unit = {
        play(MemoryTone.Tap)
        // Nothing to lose yet → restart straight away; otherwise ask first.
        if (game.moves == 0 || game.isCompleted) onRestart() else showRestartConfirm = true
    }
    val onHint: () -> Unit = {
        play(MemoryTone.Tap)
        if (game.hintsLeft <= 0) showBanner(MemoryMatchStrings.noHintsLeft()) else game = MemoryEngine.useHint(game)
    }
    val toggleSound: () -> Unit = {
        val turnOn = !soundOn
        if (turnOn) MemorySound.play(MemoryTone.Tap)
        scope.launch { progressStore.setSoundOn(turnOn) }
    }
    val onPause: () -> Unit = { play(MemoryTone.Tap); game = MemoryEngine.pauseGame(game) }
    val onResume: () -> Unit = { play(MemoryTone.Tap); game = MemoryEngine.resumeGame(game) }

    // System back opens the pause menu (no accidental exits); from the menu it resumes.
    PlatformBackHandler {
        when {
            showCompletion -> onShowLevels()
            showRestartConfirm -> showRestartConfirm = false
            game.paused -> onResume()
            game.isCompleted -> onShowLevels()
            else -> onPause()
        }
    }

    Box(Modifier.fillMaxSize()) {
        PuzzleScaffold(
            title = MemoryMatchStrings.level(level.number),
            onBack = onBack,
            actions = {
                IconButton(onClick = onPause, enabled = !game.paused && !game.isCompleted) {
                    // Header text colour, so it reads on the transparent (Modern) and emerald (Ancient) header.
                    Icon(Icons.Filled.Pause, contentDescription = MemoryMatchStrings.pause(), tint = TamixaTheme.colors.headerText)
                }
            },
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Text(
                    "${MemoryMatchStrings.findPairs(level.pairs)} · ${MemoryMatchStrings.theme(level.theme)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = FrostedUi.onBackgroundSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                StatsRow(game)
                BannerLine(
                    text = when {
                        game.phase == MemoryPhase.Preview && previewLeftMs <= 1_000L -> MemoryMatchStrings.ready()
                        game.phase == MemoryPhase.Preview ->
                            "${MemoryMatchStrings.rememberPictures()}  ${(previewLeftMs + 999) / 1000}"
                        else -> banner?.text
                    },
                )
                Board(
                    game = game,
                    onCardTap = { id -> game = MemoryEngine.flipCard(game, id) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                Controls(
                    game = game,
                    soundOn = soundOn,
                    onRestart = requestRestart,
                    onHint = onHint,
                    onToggleSound = toggleSound,
                )
            }
        }

        if (game.paused) {
            PauseMenu(
                soundOn = soundOn,
                onResume = onResume,
                onRestart = requestRestart,
                onLevels = { play(MemoryTone.Tap); onShowLevels() },
                onToggleSound = toggleSound,
            )
        }

        AnimatedVisibility(showCompletion, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
            CompletionOverlay(
                level = level,
                moves = game.moves,
                elapsedMs = game.elapsedMs,
                stars = earnedStars,
                rewardOutcome = rewardOutcome,
                hasNext = level.number < MemoryLevels.count,
                onContinue = {
                    play(MemoryTone.Tap)
                    if (level.number < MemoryLevels.count) onOpenLevel(level.number + 1) else onShowLevels()
                },
                onReplay = { play(MemoryTone.Tap); onRestart() },
                onLevels = { play(MemoryTone.Tap); onShowLevels() },
            )
        }
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = FrostedUi.panel,
            title = { Text(MemoryMatchStrings.restartConfirmTitle(), color = FrostedUi.text, fontWeight = FontWeight.Bold) },
            text = { Text(MemoryMatchStrings.restartConfirmBody(), color = FrostedUi.textSoft) },
            confirmButton = {
                TextButton(onClick = onRestart) {
                    Text(MemoryMatchStrings.yesRestart(), color = FrostedUi.textHighlight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) {
                    Text(MemoryMatchStrings.keepPlaying(), color = FrostedUi.text)
                }
            },
        )
    }
}

@Composable
private fun StatsRow(game: MemoryGameState) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        PuzzleProgressBar(if (game.totalPairs == 0) 0f else game.matchedPairs / game.totalPairs.toFloat())
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatChip(Icons.Filled.Style, MemoryMatchStrings.pairsStat(game.matchedPairs, game.totalPairs), Modifier.weight(1.2f))
            StatChip(Icons.Filled.TouchApp, MemoryMatchStrings.movesStat(game.moves), Modifier.weight(1f))
            StatChip(Icons.Filled.Timer, formatClock(game.elapsedMs), Modifier.weight(1f))
            // Star outlook for the current number of moves (never below one).
            StarRow(earned = MemoryEngine.calculateStars(game.level, game.moves))
        }
    }
}

@Composable
private fun StatChip(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(FrostedUi.surface, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = FrostedUi.textSoft, modifier = Modifier.size(15.dp))
        Spacer(Modifier.size(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = FrostedUi.text,
            maxLines = 1,
        )
    }
}

/** Fixed-height line for preview countdown / praise, so the board never jumps. */
@Composable
private fun BannerLine(text: String?) {
    Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(text != null, enter = fadeIn(), exit = fadeOut()) {
            FrostedSurface(corner = 50.dp) {
                Text(
                    text.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = FrostedUi.text,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** The card grid, sized by [MemoryBoardLayout]; large levels scroll instead of shrinking cards. */
@Composable
private fun Board(game: MemoryGameState, onCardTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val tint = remember(game.level.theme) { MemoryColors.faceTint(game.level.theme) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val fit = remember(game.level.number, maxWidth, maxHeight) {
            MemoryBoardLayout.fit(
                cardCount = game.level.cardCount,
                logicalRows = game.level.rows,
                logicalColumns = game.level.columns,
                width = maxWidth.value,
                height = maxHeight.value,
                gap = CARD_GAP_DP,
                minCard = MIN_CARD_DP,
                maxCard = MAX_CARD_DP,
            )
        }
        val cardSize = fit.cardSize.dp
        val scroll = rememberScrollState()
        Column(
            modifier = if (fit.scrolls) Modifier.fillMaxSize().verticalScroll(scroll).padding(vertical = 4.dp) else Modifier,
            verticalArrangement = Arrangement.spacedBy(CARD_GAP_DP.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            game.cards.chunked(fit.columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP_DP.dp)) {
                    row.forEach { card ->
                        // Keyed by round so a restart resets every card's animation state.
                        key(game.round, card.id) {
                            val face = game.isShowingFace(card)
                            MemoryCardView(
                                glyph = card.picture.glyph,
                                tint = tint,
                                size = cardSize,
                                showFace = face,
                                matched = card.isMatched,
                                hinted = game.isHinted(card.id),
                                mismatched = game.isMismatched(card.id),
                                contentDescription = MemoryMatchStrings.cardDescription(
                                    position = card.id + 1,
                                    picture = if (face) card.picture.glyph else null,
                                    matched = card.isMatched,
                                ),
                                onClick = { onCardTap(card.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Controls(
    game: MemoryGameState,
    soundOn: Boolean,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onToggleSound: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FrostedControlButton(
            Icons.Filled.Refresh, MemoryMatchStrings.restart(), onRestart, Modifier.weight(1f),
            enabled = !game.paused && game.phase != MemoryPhase.Preview,
        )
        FrostedControlButton(
            Icons.Filled.Lightbulb, MemoryMatchStrings.hint(), onHint, Modifier.weight(1f),
            primary = true,
            // Off while comparing, during preview / hint, when paused and once every pair is found.
            enabled = !game.paused && game.phase == MemoryPhase.Playing,
            badge = game.hintsLeft.toString(),
        )
        FrostedControlButton(
            if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            if (soundOn) MemoryMatchStrings.soundOn() else MemoryMatchStrings.soundOff(),
            onToggleSound, Modifier.weight(1f),
            active = soundOn,
        )
    }
}

@Composable
private fun PauseMenu(
    soundOn: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onLevels: () -> Unit,
    onToggleSound: () -> Unit,
) {
    PuzzleOverlay {
        TamixaMascot(size = 72.dp)
        Text(
            MemoryMatchStrings.paused(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = FrostedUi.text,
            textAlign = TextAlign.Center,
        )
        FrostedControlButton(Icons.Filled.PlayArrow, MemoryMatchStrings.resume(), onResume, Modifier.fillMaxWidth(), primary = true)
        FrostedControlButton(Icons.Filled.Refresh, MemoryMatchStrings.restartLevel(), onRestart, Modifier.fillMaxWidth())
        FrostedControlButton(Icons.Filled.GridView, MemoryMatchStrings.returnToLevels(), onLevels, Modifier.fillMaxWidth())
        FrostedControlButton(
            if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            MemoryMatchStrings.soundSetting(soundOn), onToggleSound, Modifier.fillMaxWidth(),
            active = soundOn,
        )
    }
}

@Composable
private fun CompletionOverlay(
    level: MemoryLevel,
    rewardOutcome: com.tamixa.game.rewards.RewardOutcome?,
    moves: Int,
    elapsedMs: Long,
    stars: Int,
    hasNext: Boolean,
    onContinue: () -> Unit,
    onReplay: () -> Unit,
    onLevels: () -> Unit,
) {
    val bounce by rememberInfiniteTransition(label = "mascot").animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "mascotBounce",
    )
    PuzzleOverlay(background = { Confetti(Modifier.fillMaxSize()) }) {
        TamixaMascot(
            size = 84.dp,
            emoji = "🥳",
            modifier = Modifier.graphicsLayer { translationY = -10f * bounce * density },
        )
        Text(
            MemoryMatchStrings.amazing(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = FrostedUi.text,
        )
        Text(
            if (hasNext) MemoryMatchStrings.matchedAll() else MemoryMatchStrings.champion(),
            style = MaterialTheme.typography.titleMedium,
            color = FrostedUi.textSoft,
            textAlign = TextAlign.Center,
        )
        FrostedPill(MemoryMatchStrings.level(level.number), strong = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i -> AnimatedStar(earned = i < stars, delayMs = 200L * i) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatChip(Icons.Filled.TouchApp, "${MemoryMatchStrings.moves()}: $moves")
            StatChip(Icons.Filled.Timer, "${MemoryMatchStrings.time()}: ${formatClock(elapsedMs)}")
        }
        com.tamixa.ui.components.RewardEarnedPanel(rewardOutcome)
        Spacer(Modifier.height(4.dp))
        FrostedControlButton(
            Icons.Filled.PlayArrow,
            if (hasNext) MemoryMatchStrings.continueNext() else MemoryMatchStrings.allLevels(),
            onContinue, Modifier.fillMaxWidth(),
            primary = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            FrostedControlButton(Icons.Filled.Replay, MemoryMatchStrings.replay(), onReplay, Modifier.weight(1f))
            if (hasNext) {
                FrostedControlButton(Icons.Filled.GridView, MemoryMatchStrings.allLevels(), onLevels, Modifier.weight(1f))
            }
        }
    }
}
