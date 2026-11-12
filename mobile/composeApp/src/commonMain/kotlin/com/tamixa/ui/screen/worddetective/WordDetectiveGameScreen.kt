package com.tamixa.ui.screen.worddetective

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.game.worddetective.Cell
import com.tamixa.game.worddetective.DetectiveEngine
import com.tamixa.game.worddetective.DetectiveLanguage
import com.tamixa.game.worddetective.DetectiveLevels
import com.tamixa.game.worddetective.DetectiveMode
import com.tamixa.game.worddetective.DetectiveSession
import com.tamixa.game.worddetective.PlacedWord
import com.tamixa.game.worddetective.PuzzleGenerator
import com.tamixa.game.worddetective.SelectionResult
import com.tamixa.game.worddetective.WordDetectiveCatalog
import com.tamixa.game.worddetective.WordDetectiveProgressStore
import com.tamixa.network.ApiConfig
import com.tamixa.network.WordDetectiveApi
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.platform.rememberRhymeAudioPlayer
import com.tamixa.ui.components.RewardEarnedPanel
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.puzzle.FantasyBackground
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.puzzle.PuzzleOverlay
import com.tamixa.ui.screen.puzzle.HubPanel
import com.tamixa.ui.theme.TamixaTheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import com.tamixa.ui.screen.tangram.AnimatedStar
import com.tamixa.ui.screen.tangram.Confetti
import com.tamixa.ui.screen.tangram.TangramPieceColors
import com.tamixa.ui.screen.tangram.drawGoldStar
import com.tamixa.ui.strings.WordDetectiveStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One Word Detective puzzle in one language: find the words, see each picture, hear it, learn about it. */
@Composable
fun WordDetectiveGameScreen(
    language: DetectiveLanguage,
    mode: DetectiveMode,
    categoryId: String,
    level: Int,
    progressStore: WordDetectiveProgressStore,
    rewards: TamixaRewardRepository,
    detectiveApi: WordDetectiveApi,
    apiBaseUrl: String,
    onBack: () -> Unit,
    onPlayLevel: (Int) -> Unit,
    onChooseCategory: () -> Unit,
    onBackToGames: () -> Unit,
) {
    val s = remember(language) { WordDetectiveStrings(language) }
    val animate = !platformIsReduceMotionEnabled()
    val lowEnd = platformIsLowEndDevice()
    val scope = rememberCoroutineScope()
    val category = remember(categoryId) { WordDetectiveCatalog.category(categoryId) }
    val balance by rewards.balance.collectAsState()

    var round by remember { mutableIntStateOf(0) }
    var session by remember(round) {
        mutableStateOf(category?.let { DetectiveEngine.start(language, mode, it, level, round) })
    }
    var selection by remember { mutableStateOf<List<Cell>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageSerial by remember { mutableIntStateOf(0) }
    var mascot by remember { mutableStateOf(MascotState.IDLE) }
    var reveal by remember { mutableStateOf<PlacedWord?>(null) }
    var paused by remember { mutableStateOf(false) }
    var showCompletion by remember(round) { mutableStateOf(false) }
    var rewardOutcome by remember(round) { mutableStateOf<RewardOutcome?>(null) }
    var earnedStars by remember(round) { mutableIntStateOf(1) }

    // One small player for pronunciations and spoken clues (real audio from the server; the game works without it).
    var audioUrl by remember { mutableStateOf<String?>(null) }
    var soundUnavailable by remember { mutableStateOf(false) }
    val player = rememberRhymeAudioPlayer(audioUrl?.let { ApiConfig.resolveAudioUrl(apiBaseUrl, it) })
    LaunchedEffect(player.isReady, audioUrl) { if (player.isReady && audioUrl != null) { player.seekTo(0); player.play() } }
    fun speak(text: String) {
        scope.launch {
            val url = detectiveApi.pronunciationUrl(text, language.code)
            soundUnavailable = url == null
            if (url != null) {
                if (url == audioUrl) { player.seekTo(0); player.play() } else audioUrl = url
            }
        }
    }

    fun say(text: String) {
        messageSerial++
        message = text
    }
    LaunchedEffect(messageSerial) {
        val serial = messageSerial
        delay(2_200)
        if (serial == messageSerial) { message = null; if (reveal == null) mascot = MascotState.IDLE }
    }

    LaunchedEffect(Unit) { progressStore.load(); rewards.refresh() }

    // AI Detective: the mascot reads each new riddle aloud.
    val current = session?.currentMystery
    LaunchedEffect(current?.word?.id, reveal == null) {
        if (mode == DetectiveMode.AiDetective && current != null && reveal == null) {
            mascot = MascotState.TALKING
            speak(if (language == DetectiveLanguage.Tamil) current.word.clueTa else current.word.clueEn)
        }
    }

    fun release(cells: List<Cell>) {
        val st = session ?: return
        if (cells.size < 2) return
        val (next, result) = DetectiveEngine.select(st, cells)
        session = next
        when (result) {
            is SelectionResult.Found -> {
                MemorySound.play(MemoryTone.Match)
                mascot = MascotState.DISCOVERING
                say(s.praise(next.foundIds.size))
                reveal = result.placed
                scope.launch { progressStore.discovered(language, categoryId, result.placed.word.id, com.tamixa.platform.currentTimeMillis()) }
                speak(language.word(result.placed.word))
            }
            is SelectionResult.AlreadyFound -> say(s.alreadyFound())
            SelectionResult.NoMatch -> { mascot = MascotState.THINKING; say(s.gentleMiss(next.misses)) }
        }
    }

    fun closeReveal() {
        reveal = null
        val st = session ?: return
        if (st.completed && !showCompletion) {
            mascot = MascotState.CELEBRATING
            MemorySound.play(MemoryTone.Complete)
            val stars = DetectiveEngine.stars(st)
            earnedStars = stars
            showCompletion = true
            rewardOutcome = null
            scope.launch {
                progressStore.levelCompleted(language, categoryId, level, stars)
                // The shared Tamixa reward service decides what this level earns.
                rewardOutcome = rewards.reportCompletion(TamixaGames.WORD_DETECTIVE, "${language.code}:$categoryId:$level", stars)
            }
        } else {
            mascot = MascotState.IDLE
        }
    }

    PlatformBackHandler {
        when {
            reveal != null -> closeReveal()
            paused -> paused = false
            showCompletion -> onBack()
            else -> paused = true
        }
    }

    val st = session
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        FantasyBackground(animate = animate, lowEnd = lowEnd)
        Column(
            Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopRow(
                title = "${category?.let { it.name(language) } ?: s.title()} · ${s.level(level)}",
                backLabel = s.back(), balance = balance, onBack = onBack,
            ) {
                IconButton(onClick = { paused = true }, modifier = Modifier.semantics { contentDescription = s.pause() }) {
                    Icon(Icons.Filled.Pause, contentDescription = null, tint = TamixaTheme.colors.textOnBackground)
                }
            }
            if (st == null) {
                Spacer(Modifier.height(30.dp))
                HubPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.loadFailed(), color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Play3DButton(s.retry(), DetectiveStyle, { round++ })
                    }
                }
                return@Column
            }
            Spacer(Modifier.height(6.dp))
            CluePanel(st, s, language, mode, mascot, animate, onListen = { c -> speak(c) })
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(s.wordsFound(st.foundIds.size, st.targets.size), color = TamixaTheme.colors.textOnBackground, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { GlowProgressBar(st.foundIds.size / st.targets.size.toFloat(), DetectiveStyle.progress, DetectiveStyle.glow) }
            }
            Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(visible = message != null, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        message.orEmpty(),
                        color = TamixaTheme.colors.textPrimary,
                        style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .background(TamixaTheme.colors.cardFillStrong, RoundedCornerShape(50))
                            .border(1.dp, TamixaTheme.colors.cardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            PuzzleGrid(
                session = st,
                selection = selection,
                tamil = language == DetectiveLanguage.Tamil,
                animate = animate,
                enabled = !paused && reveal == null && !showCompletion,
                onSelection = { selection = it },
                onRelease = { cells -> selection = emptyList(); release(cells) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Play3DButton(
                    "💡 ${s.hint()} (${st.hintsLeft})", EnglishCardStyle,
                    onClick = {
                        if (st.hintsLeft <= 0) say(s.noHints()) else {
                            session = DetectiveEngine.hint(st)
                            mascot = MascotState.GIVING_HINT
                            say(s.hintGiven())
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Magical picture reveal + knowledge card.
        reveal?.let { placed ->
            DiscoveryCard(placed, language, s, animate, soundUnavailable, onHear = { speak(language.word(placed.word)) }, onContinue = ::closeReveal)
        }

        if (paused) {
            PuzzleOverlay {
                DetectiveMascot(72.dp, MascotState.IDLE, animate)
                Text(s.paused(), color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                Play3DButton(s.resume(), DetectiveStyle, { paused = false })
                Play3DButton(s.restart(), TamilCardStyle, { paused = false; round++ })
                Play3DButton(s.backToLevels(), EnglishCardStyle, { paused = false; onBack() })
            }
        }

        AnimatedVisibility(showCompletion, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
            PuzzleOverlay(background = { Confetti(Modifier.fillMaxSize()) }) {
                DetectiveMascot(96.dp, MascotState.CELEBRATING, animate)
                Text(s.caseSolved(), color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold))
                Text("${category?.emoji.orEmpty()}  ${s.allFound(st?.targets?.size ?: 0)}", color = HubPalette.textSoft, style = TextStyle(fontSize = 16.sp), textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(3) { i -> AnimatedStar(earned = i < earnedStars, delayMs = 200L * i) } }
                RewardEarnedPanel(rewardOutcome, language = language.code)
                Play3DButton(s.playAgain(), DetectiveStyle, { round++ })
                if (level < DetectiveLevels.COUNT) Play3DButton(s.nextLevel(), TamilCardStyle, { onPlayLevel(level + 1) })
                Play3DButton(s.chooseCategory(), EnglishCardStyle, onChooseCategory)
                Play3DButton(s.backToGames(), com.tamixa.ui.screen.rhyme.catcher.CatcherHeroStyle, onBackToGames)
            }
        }
    }
}

/** What to look for, by mode: word list, pictures, a silhouette riddle, or a spoken riddle. */
@Composable
private fun CluePanel(
    st: DetectiveSession,
    s: WordDetectiveStrings,
    language: DetectiveLanguage,
    mode: DetectiveMode,
    mascot: MascotState,
    animate: Boolean,
    onListen: (String) -> Unit,
) {
    HubPanel(Modifier.fillMaxWidth(), glow = DetectiveStyle.glow, corner = 20.dp) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            when (mode) {
                DetectiveMode.WordHunter, DetectiveMode.PictureQuest -> {
                    Text(
                        if (mode == DetectiveMode.WordHunter) s.findWords() else s.findPictures(),
                        color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        st.targets.forEachIndexed { i, p ->
                            val found = p.word.id in st.foundIds
                            val color = TangramPieceColors[i % TangramPieceColors.size]
                            val label = when {
                                mode == DetectiveMode.PictureQuest && !found -> p.word.emoji
                                mode == DetectiveMode.PictureQuest -> "${p.word.emoji} ${language.word(p.word)}"
                                found -> "✓ ${language.word(p.word)}"
                                else -> language.word(p.word)
                            }
                            Text(
                                label,
                                color = TamixaTheme.colors.textPrimary,
                                style = TextStyle(fontSize = if (mode == DetectiveMode.PictureQuest && !found) 24.sp else 15.sp, fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier
                                    .background(if (found) color.copy(alpha = 0.55f) else TamixaTheme.colors.chipFill, RoundedCornerShape(50))
                                    .border(1.dp, if (found) color else TamixaTheme.colors.chipBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                DetectiveMode.MysteryPicture, DetectiveMode.AiDetective -> {
                    val target = st.currentMystery
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (mode == DetectiveMode.MysteryPicture && target != null) {
                            // The picture stays a shadow (never the word) until it is found.
                            Silhouette(target.word.emoji, 64.dp)
                        } else {
                            DetectiveMascot(64.dp, mascot, animate)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (mode == DetectiveMode.MysteryPicture) s.mysteryPrompt() else s.listenClue(),
                                color = DetectiveStyle.buttonDepth, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            )
                            if (target != null) {
                                val clue = if (language == DetectiveLanguage.Tamil) target.word.clueTa else target.word.clueEn
                                Text(clue, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold))
                            }
                        }
                        if (target != null) {
                            val clue = if (language == DetectiveLanguage.Tamil) target.word.clueTa else target.word.clueEn
                            IconButton(onClick = { onListen(clue) }, modifier = Modifier.semantics { contentDescription = s.listenClue() }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = TamixaTheme.colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The letter grid. Drag from the first tile across to the last; the selection snaps to a straight line. Found words
 * stay highlighted, a hint makes its tile glow. Touch and mouse both work; the grid never scrolls while selecting.
 */
@Composable
private fun PuzzleGrid(
    session: DetectiveSession,
    selection: List<Cell>,
    tamil: Boolean,
    animate: Boolean,
    enabled: Boolean,
    onSelection: (List<Cell>) -> Unit,
    onRelease: (List<Cell>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val puzzle = session.puzzle
    val n = puzzle.size
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth, maxHeight)
        val density = LocalDensity.current
        val sidePx = with(density) { side.toPx() }
        val cellPx = sidePx / n
        val cellDp = side / n
        var start by remember(puzzle) { mutableStateOf<Cell?>(null) }
        var current by remember(puzzle) { mutableStateOf<List<Cell>>(emptyList()) }
        fun cellAt(o: Offset): Cell? {
            val c = (o.x / cellPx).toInt()
            val r = (o.y / cellPx).toInt()
            return if (r in 0 until n && c in 0 until n) Cell(r, c) else null
        }
        val pulse = com.tamixa.ui.screen.puzzle.rememberLoop(animate, 900, reverse = true, still = 0.7f)

        Box(
            Modifier
                .size(side)
                // Play field: a self-contained night-sky board so the white letters and gold selection stay readable
                // on both themes' light backgrounds.
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(HubPalette.bgTop, HubPalette.bgMid, HubPalette.bgBottom)))
                .pointerInput(puzzle, enabled, sidePx) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { o ->
                            start = cellAt(o)
                            current = listOfNotNull(start)
                            onSelection(current)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val s0 = start ?: return@detectDragGestures
                            val c = cellAt(change.position) ?: return@detectDragGestures
                            val line = PuzzleGenerator.line(s0, c, n)
                            if (line != current) {
                                current = line
                                onSelection(line)
                            }
                        },
                        onDragEnd = { onRelease(current); start = null; current = emptyList() },
                        onDragCancel = { onSelection(emptyList()); start = null; current = emptyList() },
                    )
                },
        ) {
            // Found words, the live selection and the hint glow are drawn under the tiles.
            Canvas(Modifier.fillMaxSize()) {
                fun center(c: Cell) = Offset((c.col + 0.5f) * cellPx, (c.row + 0.5f) * cellPx)
                session.targets.forEachIndexed { i, p ->
                    if (p.word.id in session.foundIds) {
                        drawLine(
                            TangramPieceColors[i % TangramPieceColors.size].copy(alpha = 0.55f),
                            center(p.cells.first()), center(p.cells.last()),
                            strokeWidth = cellPx * 0.78f, cap = StrokeCap.Round,
                        )
                    }
                }
                if (selection.size >= 1) {
                    drawLine(HubPalette.gold.copy(alpha = 0.35f), center(selection.first()), center(selection.last()), strokeWidth = cellPx * 0.95f, cap = StrokeCap.Round)
                    drawLine(HubPalette.gold.copy(alpha = 0.75f), center(selection.first()), center(selection.last()), strokeWidth = cellPx * 0.7f, cap = StrokeCap.Round)
                }
                session.hintCell?.let { h ->
                    drawCircle(Color(0xFF8BE04E).copy(alpha = 0.35f + 0.45f * pulse.value), cellPx * 0.48f, center(h))
                }
            }
            Column {
                for (r in 0 until n) Row {
                    for (c in 0 until n) {
                        val cell = Cell(r, c)
                        val inSel = cell in selection
                        Box(
                            Modifier
                                .size(cellDp)
                                .padding(cellDp * 0.06f)
                                .background(Color.White.copy(alpha = if (inSel) 0.0f else 0.09f), RoundedCornerShape(cellDp * 0.22f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(cellDp * 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val sizeSp = with(density) { (cellDp * if (tamil) 0.36f else 0.46f).toSp() }
                            Text(
                                puzzle.tile(cell),
                                color = Color.White,
                                style = TextStyle(fontSize = sizeSp, lineHeight = sizeSp * 1.15f, fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Magical reveal: sparkles, the picture grows in, its name, pronunciation, a short description and a fun fact. */
@Composable
private fun DiscoveryCard(
    placed: PlacedWord,
    language: DetectiveLanguage,
    s: WordDetectiveStrings,
    animate: Boolean,
    soundUnavailable: Boolean,
    onHear: () -> Unit,
    onContinue: () -> Unit,
) {
    val grow = remember(placed.word.id) { Animatable(if (animate) 0.2f else 1f) }
    val sparkle = remember(placed.word.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(placed.word.id) {
        if (animate) {
            launch { grow.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 220f)) }
            sparkle.animateTo(1f, tween(900))
        }
    }
    val w = placed.word
    PuzzleOverlay {
        Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val t = sparkle.value
                if (t < 1f) for (i in 0 until 10) {
                    val a = i / 10f * 2f * PI.toFloat()
                    val r = size.minDimension * (0.2f + 0.3f * t)
                    drawGoldStar(center + Offset(cos(a) * r, sin(a) * r), size.minDimension * 0.05f * (1f - t * 0.5f), alpha = 1f - t)
                }
            }
            Text(w.emoji, fontSize = 104.sp, modifier = Modifier.graphicsLayer { scaleX = grow.value; scaleY = grow.value })
        }
        Text(language.word(w), color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center)
        Play3DButton("🔊 ${s.hear()}", EnglishCardStyle, onHear)
        if (soundUnavailable) Text(s.soundUnavailable(), color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center)
        Text(
            if (language == DetectiveLanguage.Tamil) w.descTa else w.descEn,
            color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 16.sp, lineHeight = 22.sp), textAlign = TextAlign.Center,
        )
        HubPanel(Modifier.fillMaxWidth(), glow = HubPalette.gold, corner = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text(s.didYouKnow(), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold))
                Text(if (language == DetectiveLanguage.Tamil) w.factTa else w.factEn, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp))
            }
        }
        Play3DButton(s.continueButton(), DetectiveStyle, onContinue)
    }
}
