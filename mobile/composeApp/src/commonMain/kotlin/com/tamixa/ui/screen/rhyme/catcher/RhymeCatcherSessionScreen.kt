package com.tamixa.ui.screen.rhyme.catcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.RewardBalance
import com.tamixa.domain.RhymeDetail
import com.tamixa.domain.RhymeNarration
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.game.rhymecatcher.ActiveCatcherSession
import com.tamixa.game.rhymecatcher.CatcherBand
import com.tamixa.game.rhymecatcher.CatcherChallenge
import com.tamixa.game.rhymecatcher.CatcherNotice
import com.tamixa.game.rhymecatcher.CatcherPhase
import com.tamixa.game.rhymecatcher.CatcherResult
import com.tamixa.game.rhymecatcher.CatcherRhyme
import com.tamixa.game.rhymecatcher.CatcherSessionState
import com.tamixa.game.rhymecatcher.MicState
import com.tamixa.game.rhymecatcher.RhymeCatcherAdapter
import com.tamixa.game.rhymecatcher.RhymeCatcherEngine
import com.tamixa.game.rhymecatcher.RhymeCatcherProgressStore
import com.tamixa.network.ApiConfig
import com.tamixa.network.RhymeApi
import com.tamixa.network.RhymeSingingException
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.platform.rememberRhymeAudioPlayer
import com.tamixa.ui.components.RewardBalanceChip
import com.tamixa.ui.components.RewardEarnedPanel
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.edu.rememberVoiceAnswerRecorder
import com.tamixa.ui.screen.puzzle.FantasyBackground
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.HubCardStyle
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.HubPanel
import com.tamixa.ui.screen.puzzle.HubSkeleton
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.RhymeArt
import com.tamixa.ui.screen.tangram.AnimatedStar
import com.tamixa.ui.screen.tangram.Confetti
import com.tamixa.ui.strings.RhymeCatcherStrings
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

private const val MAX_RECORDING_MS = 10_000L
private const val MIN_RECORDING_MS = 600L
private const val SILENCE_AFTER_SPEECH_MS = 1_500L
private const val SPEECH_LEVEL = 0.08f
/** Extra audio after the hidden words in the "listen with me" clip. */
private const val CLIP_TAIL_MS = 250L
private const val CLIP_MAX_WAIT_MS = 20_000L
private const val TIMING_POLLS = 6
private const val TIMING_POLL_MS = 5_000L
/** A correct answer is celebrated for this long, then the rhyme continues by itself. */
private const val CELEBRATE_MS = 2_200L
/** When resuming a synced blank, play from a little before its line for context. */
private const val RESUME_CONTEXT_MS = 3_000L

private val SecondaryStyle = HubCardStyle(
    glass = emptyList(), glow = Color(0xFF93C5FD), accentText = Color.White,
    button = listOf(Color(0xFF93C5FD), Color(0xFF3B82F6), Color(0xFF1D4ED8)), buttonDepth = Color(0xFF1E3A8A),
    platform = Color(0xFF3B82F6), progress = emptyList(),
)


/**
 * Rhymes Catcher for one existing rhyme.
 *
 * 1. Teaching: the whole rhyme with all its lines and its own narration ("Listen and learn!").
 * 2. Sing along: the lyrics now hide 2–3 randomly chosen lines / phrases (fresh per session, fixed within it and saved
 *    so an interrupted session resumes with the same blanks). With real word timings the narration pauses exactly at
 *    each blank; without them the game says so and the child sings each blank without the audio stopping.
 * 3. At a blank: "Your turn!", a short countdown, the microphone records, the server transcribes and scores the real
 *    answer; ≥ 75 % continues, otherwise a clue or the line, a replay and another try — finishing together after a few.
 *    Without a microphone the child taps the missing words instead.
 * 4. Completion: the score, the child's best, and rewards confirmed by the shared Tamixa reward service.
 */
@Composable
fun RhymeCatcherSessionScreen(
    rhymeId: Long,
    rhymeApi: RhymeApi,
    apiBaseUrl: String,
    progressStore: RhymeCatcherProgressStore,
    /** Shared Tamixa rewards (one balance for every game). */
    rewards: TamixaRewardRepository,
    onBack: () -> Unit,
    onChooseAnother: () -> Unit,
    onBackToRhymes: () -> Unit,
) {
    val animate = !platformIsReduceMotionEnabled()
    val lowEnd = platformIsLowEndDevice()
    val scope = rememberCoroutineScope()
    val balance by rewards.balance.collectAsState()

    var reloadKey by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<RhymeDetail?>(null) }
    var narration by remember { mutableStateOf<RhymeNarration?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<CatcherSessionState?>(null) }
    /** The blank lines of this session once chosen (stable for the whole session). */
    var blankLines by remember { mutableStateOf<List<Int>?>(null) }
    var seed by remember { mutableIntStateOf(Random.nextInt()) }
    var resumable by remember { mutableStateOf<ActiveCatcherSession?>(null) }
    var result by remember { mutableStateOf<CatcherResult?>(null) }
    var rewardOutcome by remember { mutableStateOf<RewardOutcome?>(null) }

    LaunchedEffect(reloadKey) {
        loadFailed = false
        detail = null
        session = null
        val progress = progressStore.load()
        rewards.refresh()
        val d = runCatching { rhymeApi.get(rhymeId) }
            .onFailure { println("RhymeCatcher: rhyme $rhymeId failed (${it::class.simpleName})") }
            .getOrNull()
        if (d == null) { loadFailed = true; return@LaunchedEffect }
        // The rhyme's own narration (stock narrator). If it can't be narrated, the game runs in guided mode.
        narration = runCatching { rhymeApi.narration(rhymeId, null) }
            .onFailure { println("RhymeCatcher: narration $rhymeId failed (${it::class.simpleName})") }
            .getOrNull()
        resumable = progress.active?.takeIf { it.rhymeId == rhymeId && it.lyricsVersion == d.lyricsVersion && it.blankLines.isNotEmpty() }
        detail = d
    }

    // Build (or rebuild with fresh word timings) the gameplay view. Once chosen, the blank lines never change.
    LaunchedEffect(detail, narration, seed) {
        val d = detail ?: return@LaunchedEffect
        val avoid = progressStore.progress.value.lastBlankLines[rhymeId].orEmpty().toSet()
        val rhyme = RhymeCatcherAdapter.build(d, narration, seed = seed, avoidLines = avoid, fixedBlankLines = blankLines)
        if (blankLines == null) blankLines = rhyme.challenges.map { it.line }
        val current = session
        session = when {
            current == null || current.rhyme.rhymeId != rhyme.rhymeId || current.phase == CatcherPhase.Completed -> RhymeCatcherEngine.start(rhyme)
            current.isBeforeSinging() -> RhymeCatcherEngine.start(rhyme).copy(phase = current.phase)
            else -> current.copy(rhyme = rhyme)
        }
    }

    // Word timings are prepared once in the background on the server; ask again a few times while still learning.
    LaunchedEffect(narration?.timingStatus, detail) {
        if (narration?.timingStatus != "PENDING") return@LaunchedEffect
        repeat(TIMING_POLLS) {
            delay(TIMING_POLL_MS)
            if (session?.isBeforeSinging() == false) return@LaunchedEffect
            val n = runCatching { rhymeApi.narration(rhymeId, null) }.getOrNull() ?: return@repeat
            if (n.timingStatus != "PENDING") {
                narration = n
                return@LaunchedEffect
            }
        }
    }

    val s = session
    val audioUrl = s?.rhyme?.audioUrl?.let { ApiConfig.resolveAudioUrl(apiBaseUrl, it) }
    val player = rememberRhymeAudioPlayer(audioUrl)
    val hasAudio = audioUrl != null && player.error == null

    fun update(f: (CatcherSessionState) -> CatcherSessionState) { session = session?.let(f) }

    // Save the running session after every step so it can be resumed with the same blanks.
    LaunchedEffect(s?.phase, s?.outcomes) {
        val st = session ?: return@LaunchedEffect
        val lines = blankLines ?: return@LaunchedEffect
        val index = st.challengeIndex ?: return@LaunchedEffect
        progressStore.saveActive(ActiveCatcherSession(rhymeId, st.rhyme.lyricsVersion, seed, lines, index, st.outcomes), lines)
    }

    // --------------------------------------------------------------- audio choreography
    var clipEndMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(s?.phase) {
        val st = session ?: return@LaunchedEffect
        when (val p = st.phase) {
            CatcherPhase.Learning -> if (hasAudio) { player.seekTo(0); player.play() }
            is CatcherPhase.Approaching -> {
                val ch = st.rhyme.challenges[p.index]
                val pauseAt = ch.pauseAtMs ?: return@LaunchedEffect
                if (!player.isPlaying) player.play()
                // Stop exactly at the start of the missing words (real word timings, checked every 40 ms).
                while (true) {
                    val now = session ?: break
                    if (now.phase != p) break
                    if (player.positionMs >= pauseAt || player.ended) {
                        player.pause()
                        session = RhymeCatcherEngine.reachedPause(now)
                        break
                    }
                    delay(40)
                }
            }
            CatcherPhase.Finale -> {
                if (!player.isPlaying) player.play()
                while (session?.phase == CatcherPhase.Finale && !player.ended) delay(120)
                session = session?.let { RhymeCatcherEngine.finishFinale(it) }
            }
            is CatcherPhase.Challenge -> if (player.isPlaying) player.pause()
            else -> Unit
        }
    }
    LaunchedEffect(player.ended, s?.phase) {
        if (player.ended && session?.phase == CatcherPhase.Learning) session = session?.let { RhymeCatcherEngine.finishLearning(it) }
    }
    // "Listen with me": play the line up to the end of the hidden words, then stop.
    LaunchedEffect(clipEndMs) {
        val end = clipEndMs ?: return@LaunchedEffect
        var waited = 0L
        while (player.positionMs < end && waited < CLIP_MAX_WAIT_MS) {
            delay(40)
            waited += 40
            if (waited > 1_500 && !player.isPlaying) break
        }
        player.pause()
        clipEndMs = null
    }

    // --------------------------------------------------------------- microphone
    val recorder = rememberVoiceAnswerRecorder()
    var level by remember { mutableFloatStateOf(0f) }
    var recordedMs by remember { mutableLongStateOf(0L) }
    var stopRequested by remember { mutableStateOf(false) }
    var recordJob by remember { mutableStateOf<Job?>(null) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    var choicesMode by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            recordJob?.cancel()
            recorder?.cancel()
        }
    }

    fun listen(challenge: CatcherChallenge) {
        countdown = null
        val rec = recorder ?: return update { RhymeCatcherEngine.micError(it, CatcherNotice.MicUnavailable) }
        if (player.isPlaying) player.pause()
        if (!rec.start()) return update { RhymeCatcherEngine.micError(it, CatcherNotice.RecordingFailed) }
        stopRequested = false
        update { RhymeCatcherEngine.micListening(it) }
        recordJob = scope.launch {
            val started = TimeSource.Monotonic.markNow()
            var lastLoudMs = -1L
            while (true) {
                delay(100)
                val now = started.elapsedNow().inWholeMilliseconds
                recordedMs = now
                level = rec.level()
                if (level > SPEECH_LEVEL) lastLoudMs = now
                val silentAfterSinging = lastLoudMs >= 0 && now - lastLoudMs > SILENCE_AFTER_SPEECH_MS
                if (stopRequested || silentAfterSinging || now >= MAX_RECORDING_MS) break
            }
            level = 0f
            val total = started.elapsedNow().inWholeMilliseconds
            // Stop right away; the recorder deletes its temporary file. Nothing is kept on the device.
            val audio = rec.stop()
            if (audio == null) return@launch update { RhymeCatcherEngine.micError(it, CatcherNotice.RecordingFailed) }
            if (total < MIN_RECORDING_MS || lastLoudMs < 0) return@launch update { RhymeCatcherEngine.micError(it, CatcherNotice.Unclear) }
            update { RhymeCatcherEngine.micProcessing(it) }
            try {
                val res = rhymeApi.singAttempt(rhymeId, challenge.expectedText, audio)
                update { RhymeCatcherEngine.onResult(it, res) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: RhymeSingingException) {
                update { RhymeCatcherEngine.micError(it, if (e.status == 409) CatcherNotice.RhymeChanged else CatcherNotice.ListeningUnavailable) }
            } catch (e: Exception) {
                println("RhymeCatcher: sing attempt failed (${e::class.simpleName})")
                update { RhymeCatcherEngine.micError(it, CatcherNotice.NetworkError) }
            }
        }
    }

    fun onMic(challenge: CatcherChallenge) {
        val st = session ?: return
        countdown = null
        when (st.mic) {
            MicState.LISTENING -> stopRequested = true
            MicState.PROCESSING, MicState.REQUESTING_PERMISSION -> Unit
            else -> {
                val rec = recorder ?: return update { RhymeCatcherEngine.micError(it, CatcherNotice.MicUnavailable) }
                if (rec.hasPermission()) {
                    listen(challenge)
                } else {
                    // Ask for the microphone only now, when the child wants to sing.
                    update { RhymeCatcherEngine.micRequesting(it) }
                    rec.requestPermission { granted ->
                        if (granted) listen(challenge) else update { RhymeCatcherEngine.micError(it, CatcherNotice.MicDenied) }
                    }
                }
            }
        }
    }

    // "Your turn!": once the microphone is allowed, it opens by itself after a short countdown.
    LaunchedEffect(s?.phase, s?.mic, s?.lastResult, choicesMode) {
        val st = session ?: return@LaunchedEffect
        val ch = st.currentChallenge ?: return@LaunchedEffect
        if (st.phase !is CatcherPhase.Challenge || st.mic != MicState.READY || st.lastResult != null || choicesMode) {
            countdown = null
            return@LaunchedEffect
        }
        if (recorder?.hasPermission() != true) return@LaunchedEffect
        for (n in 3 downTo 1) {
            countdown = n
            delay(800)
        }
        countdown = null
        if (session?.phase == st.phase && session?.mic == MicState.READY) listen(ch)
    }

    fun playClip(ch: CatcherChallenge) {
        val start = ch.lineStartMs ?: return
        val end = ch.gapEndMs ?: return
        player.seekTo(start)
        player.play()
        clipEndMs = end + CLIP_TAIL_MS
    }

    fun goNext() {
        val st = session ?: return
        val ch = st.currentChallenge
        // Resume the narration from the hidden words, so the child hears them right after catching them.
        if (ch != null && ch.synced && hasAudio) ch.gapStartMs?.let { player.seekTo(it) }
        choicesMode = false
        update { RhymeCatcherEngine.next(it) }
    }

    // Correct answers are celebrated, then the rhyme continues by itself.
    LaunchedEffect(s?.lastResult) {
        val st = session ?: return@LaunchedEffect
        if (st.lastBand?.passed == true && st.phase is CatcherPhase.Challenge) {
            delay(CELEBRATE_MS)
            if (session?.lastResult == st.lastResult) goNext()
        }
    }

    LaunchedEffect(s?.phase) {
        val st = session ?: return@LaunchedEffect
        if (st.phase == CatcherPhase.Completed && result == null) {
            val r = progressStore.recordCompletion(st.rhyme.rhymeId, RhymeCatcherEngine.summary(st))
            result = r
            rewardOutcome = null
            // The shared reward service decides what this completion earns, against the original rhyme ID.
            rewardOutcome = rewards.reportCompletion(TamixaGames.RHYME_CATCHER, "rhyme-${st.rhyme.rhymeId}", r.stars)
        }
    }

    fun startSession(resume: ActiveCatcherSession?) {
        resumable = null
        if (resume == null) {
            update { RhymeCatcherEngine.startLearning(it) }
            return
        }
        val d = detail ?: return
        blankLines = resume.blankLines
        seed = resume.seed
        val rhyme = RhymeCatcherAdapter.build(d, narration, fixedBlankLines = resume.blankLines)
        // A synced blank is reached by playing the narration from a little before its line.
        rhyme.challenges.getOrNull(resume.challengeIndex)?.lineStartMs?.let { if (hasAudio) player.seekTo((it - RESUME_CONTEXT_MS).coerceAtLeast(0)) }
        session = RhymeCatcherEngine.resume(rhyme, resume.challengeIndex, resume.outcomes)
    }

    PlatformBackHandler {
        if (session?.isSinging() == true && player.isPlaying) player.pause() else onBack()
    }

    // --------------------------------------------------------------- UI
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        FantasyBackground(animate = animate, lowEnd = lowEnd)
        Column(
            Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SessionTopBar(title = s?.rhyme?.title ?: RhymeCatcherStrings.title(), session = s, balance = balance, onBack = onBack)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                when {
                    loadFailed -> InfoPanel(RhymeCatcherStrings.loadFailed(), RhymeCatcherStrings.retry()) { reloadKey++ }
                    s == null -> LoadingPanel(animate)
                    else -> when (val p = s.phase) {
                        CatcherPhase.Intro -> IntroPanel(
                            s.rhyme, apiBaseUrl, hasAudio, animate, resumable,
                            onStart = { startSession(null) },
                            onResume = { startSession(resumable) },
                        )
                        CatcherPhase.Learning, CatcherPhase.Learned -> TeachPanel(
                            s, player.positionMs, hasAudio, animate,
                            onSing = {
                                if (hasAudio) { player.pause(); player.seekTo(0) }
                                update { RhymeCatcherEngine.startSinging(RhymeCatcherEngine.finishLearning(it)) }
                            },
                        )
                        is CatcherPhase.Approaching, CatcherPhase.Finale, is CatcherPhase.Challenge -> {
                            PhaseBanner(
                                if (p is CatcherPhase.Challenge) RhymeCatcherStrings.yourTurn() else RhymeCatcherStrings.singAlong(),
                                highlight = p is CatcherPhase.Challenge,
                            )
                            if (!s.rhyme.synced || !hasAudio) {
                                Text(RhymeCatcherStrings.guidedReason(), color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center)
                            }
                            InteractiveLyrics(s, player.positionMs, animate)
                            if (p is CatcherPhase.Challenge) {
                                val ch = s.rhyme.challenges[p.index]
                                ChallengeArea(
                                    s = s,
                                    challenge = ch,
                                    level = level,
                                    recordedMs = recordedMs,
                                    countdown = countdown,
                                    choicesMode = choicesMode,
                                    canPlayClip = hasAudio && ch.synced,
                                    onMic = { onMic(ch) },
                                    onRetry = { choicesMode = false; update { RhymeCatcherEngine.retry(it) } },
                                    onListenWithMe = { playClip(ch) },
                                    onNext = ::goNext,
                                    onFinishTogether = {
                                        if (ch.synced && hasAudio) ch.gapStartMs?.let { player.seekTo(it) }
                                        choicesMode = false
                                        update { RhymeCatcherEngine.finishTogether(it) }
                                    },
                                    onPickInstead = { countdown = null; choicesMode = true; update { RhymeCatcherEngine.retry(it) } },
                                    onChoice = { picked -> update { RhymeCatcherEngine.onResult(it, RhymeCatcherEngine.choiceResult(it, picked)) } },
                                    onReload = { reloadKey++ },
                                )
                            }
                        }
                        CatcherPhase.Completed -> CompletionPanel(
                            s, result, rewardOutcome, animate,
                            onSingAgain = {
                                result = null
                                rewardOutcome = null
                                if (hasAudio) { player.pause(); player.seekTo(0) }
                                // A fresh session: new random blanks (avoiding this session's lines).
                                blankLines = null
                                seed = Random.nextInt()
                            },
                            onChooseAnother = onChooseAnother,
                            onBackToRhymes = onBackToRhymes,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (s != null && hasAudio && s.phase != CatcherPhase.Intro && s.phase != CatcherPhase.Completed) {
                AudioFooter(
                    positionMs = player.positionMs,
                    durationMs = player.durationMs,
                    isPlaying = player.isPlaying,
                    canToggle = s.phase !is CatcherPhase.Challenge,
                    onToggle = { if (player.isPlaying) player.pause() else player.play() },
                    onReplay = {
                        when (val p = s.phase) {
                            is CatcherPhase.Challenge -> s.rhyme.challenges[p.index].takeIf { it.synced }?.let(::playClip)
                            CatcherPhase.Learning, CatcherPhase.Learned -> {
                                player.seekTo(0)
                                player.play()
                                update { if (it.phase == CatcherPhase.Learned) RhymeCatcherEngine.startLearning(it) else it }
                            }
                            else -> s.currentChallenge?.lineStartMs?.let { player.seekTo((it - RESUME_CONTEXT_MS).coerceAtLeast(0)); player.play() }
                        }
                    },
                )
            }
        }
        if (s?.phase == CatcherPhase.Completed) Confetti(Modifier.fillMaxSize())
    }
}

private fun CatcherSessionState.isBeforeSinging(): Boolean =
    phase == CatcherPhase.Intro || phase == CatcherPhase.Learning || phase == CatcherPhase.Learned

private fun CatcherSessionState.isSinging(): Boolean =
    phase is CatcherPhase.Approaching || phase is CatcherPhase.Challenge || phase == CatcherPhase.Finale

// =================================================================================================
// Panels
// =================================================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionTopBar(title: String, session: CatcherSessionState?, balance: RewardBalance?, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = TamixaTheme.colors.iconButtonFill,
            border = BorderStroke(if (TamixaTheme.isAncient) 2.dp else 1.dp, TamixaTheme.colors.iconButtonBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.size(48.dp).semantics { contentDescription = RhymeCatcherStrings.back() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TamixaTheme.colors.iconButtonIcon, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textOnBackground, maxLines = 1)
            val idx = session?.challengeIndex
            val total = session?.rhyme?.challenges?.size ?: 0
            if (idx != null && total > 0) Text(RhymeCatcherStrings.challengeOf(idx + 1, total), style = TextStyle(fontSize = 12.sp), color = TamixaTheme.colors.textOnBackgroundSoft)
        }
        RewardBalanceChip(balance)
    }
}

@Composable
private fun MascotSays(text: String, animate: Boolean, mascotSize: Dp = 80.dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SingingMascot(size = mascotSize, animate = animate)
        Spacer(Modifier.width(10.dp))
        HubPanel(Modifier.weight(1f), glow = CatcherHeroStyle.glow, corner = 20.dp) {
            Text(
                text,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
                color = TamixaTheme.colors.textPrimary,
                modifier = Modifier.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun PhaseBanner(text: String, highlight: Boolean) {
    Text(
        text,
        style = TextStyle(fontSize = if (highlight) 22.sp else 19.sp, fontWeight = FontWeight.ExtraBold),
        color = if (highlight) TamixaTheme.colors.link else TamixaTheme.colors.textOnBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun LoadingPanel(animate: Boolean) {
    MascotSays(RhymeCatcherStrings.loading(), animate)
    repeat(4) { HubSkeleton(Modifier.fillMaxWidth().height(26.dp), corner = 13.dp) }
}

@Composable
private fun InfoPanel(text: String, action: String, onAction: () -> Unit) {
    HubPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Play3DButton(action, CatcherHeroStyle, onAction, Modifier.width(220.dp))
        }
    }
}

@Composable
private fun IntroPanel(
    rhyme: CatcherRhyme,
    apiBaseUrl: String,
    hasAudio: Boolean,
    animate: Boolean,
    resumable: ActiveCatcherSession?,
    onStart: () -> Unit,
    onResume: () -> Unit,
) {
    MascotSays(RhymeCatcherStrings.hello(), animate)
    RhymeArt(
        rhyme.category,
        ApiConfig.resolveCoverUrl(apiBaseUrl, rhyme.coverImageUrl),
        Modifier.fillMaxWidth().aspectRatio(1.9f).clip(RoundedCornerShape(24.dp)),
        iconSize = 60.dp,
        animate = animate,
    )
    ThemedChip(if (rhyme.synced && hasAudio) RhymeCatcherStrings.synced() else RhymeCatcherStrings.guided())
    if (!hasAudio) Text(RhymeCatcherStrings.noAudio(), color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center)
    if (resumable != null) {
        Play3DButton(RhymeCatcherStrings.continueSession(), CatcherHeroStyle, onResume)
        Play3DButton(RhymeCatcherStrings.startOver(), SecondaryStyle, onStart)
    } else {
        Play3DButton(if (hasAudio) RhymeCatcherStrings.listen() else RhymeCatcherStrings.listenAndLearn(), CatcherHeroStyle, onStart)
    }
}

/** Teaching: every line visible, the word being sung highlighted (real timings only). */
@Composable
private fun TeachPanel(s: CatcherSessionState, positionMs: Long, hasAudio: Boolean, animate: Boolean, onSing: () -> Unit) {
    PhaseBanner(RhymeCatcherStrings.listenAndLearn(), highlight = false)
    if (s.phase == CatcherPhase.Learned) MascotSays(RhymeCatcherStrings.inviteToSing(), animate, 70.dp)
    InteractiveLyrics(s, if (hasAudio) positionMs else -1, animate, teaching = true)
    Play3DButton(RhymeCatcherStrings.letsSing(), CatcherHeroStyle, onSing)
}

/**
 * The lyric card. While teaching, all lines. While singing, each chosen line is removed and replaced by a blank card:
 * the current one glows "🎤 YOUR TURN", later ones wait, caught ones show the line with a tick.
 */
@Composable
private fun InteractiveLyrics(s: CatcherSessionState, positionMs: Long, animate: Boolean, teaching: Boolean = false) {
    val rhyme = s.rhyme
    val currentWord = if (rhyme.synced && positionMs >= 0) rhyme.words.indexOfLast { it.startMs != null && it.startMs <= positionMs } else -1
    val currentIndex = s.challengeIndex
    val pulse = if (animate) {
        rememberInfiniteTransition(label = "blank").animateFloat(0.4f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "blankPulse").value
    } else 0.8f
    HubPanel(Modifier.fillMaxWidth(), glow = Color(0xFF93C5FD)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rhyme.lines.forEachIndexed { li, line ->
                if (li > 0 && rhyme.lines[li - 1].verse != line.verse) Spacer(Modifier.height(4.dp))
                val ch = if (teaching) null else rhyme.challenges.firstOrNull { it.line == li }
                val outcome = ch?.let { s.outcomes[it.index] }
                val done = outcome != null && (outcome.passed || outcome.assisted)
                val isCurrent = ch != null && ch.index == currentIndex && s.phase is CatcherPhase.Challenge
                val band = s.lastBand
                val revealCurrent = isCurrent && band != null && (band.passed || band == CatcherBand.PatientTeaching || s.offerGuidedFinish)
                if (ch == null || done || revealCurrent) {
                    Text(
                        buildAnnotatedString {
                            line.wordIndices.forEachIndexed { k, wi ->
                                if (k > 0) append(" ")
                                val w = rhyme.words[wi]
                                val inGap = ch != null && wi in ch.words
                                when {
                                    inGap -> withStyle(SpanStyle(color = TamixaTheme.colors.success, fontWeight = FontWeight.ExtraBold)) { append(w.text) }
                                    wi == currentWord -> withStyle(SpanStyle(color = TamixaTheme.colors.textHighlight, fontWeight = FontWeight.ExtraBold, background = TamixaTheme.colors.brandSoft)) { append(w.text) }
                                    else -> append(w.text)
                                }
                            }
                            if (done && outcome != null && !outcome.assisted) {
                                withStyle(SpanStyle(color = TamixaTheme.colors.success, fontWeight = FontWeight.Bold)) { append("  ✓ ${outcome.bestAccuracy}%") }
                            }
                        },
                        style = TextStyle(fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
                        color = TamixaTheme.colors.textPrimary,
                    )
                } else {
                    BlankCard(rhyme, ch, isCurrent, pulse)
                }
            }
        }
    }
}

/** A removed line / phrase: words before the gap (phrase blanks) and a glowing blank. */
@Composable
private fun BlankCard(rhyme: CatcherRhyme, ch: CatcherChallenge, isCurrent: Boolean, pulse: Float) {
    val line = rhyme.lines[ch.line]
    val before = line.wordIndices.filter { it < ch.words.first }.joinToString(" ") { rhyme.words[it].text }
    val glow = if (isCurrent) HubPalette.gold else TamixaTheme.colors.panelBorder
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (isCurrent) Brush.horizontalGradient(listOf(Color(0xFFD946EF).copy(alpha = 0.25f + 0.2f * pulse), Color(0xFF7C3AED).copy(alpha = 0.3f)))
                else Brush.horizontalGradient(listOf(TamixaTheme.colors.panelFill, TamixaTheme.colors.panelFill)),
                RoundedCornerShape(14.dp),
            )
            .border(if (isCurrent) 2.dp else 1.dp, glow.copy(alpha = if (isCurrent) 0.5f + 0.5f * pulse else 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { contentDescription = if (isCurrent) RhymeCatcherStrings.yourTurn() else RhymeCatcherStrings.somethingMissing() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (before.isNotEmpty()) Text("$before ", style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold), color = TamixaTheme.colors.textPrimary)
        Text(
            if (isCurrent) RhymeCatcherStrings.yourTurnBadge() else "♪ ______",
            style = TextStyle(fontSize = if (isCurrent) 17.sp else 18.sp, fontWeight = FontWeight.ExtraBold),
            color = if (isCurrent) TamixaTheme.colors.textHighlight else TamixaTheme.colors.textSecondary,
        )
        if (isCurrent) Text("  " + "_".repeat(8), style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textHighlight)
    }
}

@Composable
private fun ChallengeArea(
    s: CatcherSessionState,
    challenge: CatcherChallenge,
    level: Float,
    recordedMs: Long,
    countdown: Int?,
    choicesMode: Boolean,
    canPlayClip: Boolean,
    onMic: () -> Unit,
    onRetry: () -> Unit,
    onListenWithMe: () -> Unit,
    onNext: () -> Unit,
    onFinishTogether: () -> Unit,
    onPickInstead: () -> Unit,
    onChoice: (List<String>) -> Unit,
    onReload: () -> Unit,
) {
    val result = s.lastResult
    val band = s.lastBand
    val passed = band?.passed == true && result != null

    Text(RhymeCatcherStrings.challengeType(challenge.type), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textOnBackground)

    if (choicesMode && result == null) {
        ChoicePanel(s, challenge, onChoice)
    } else if (result == null) {
        // Microphone area: the visual focus at a blank.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MicButton(
                listening = s.mic == MicState.LISTENING,
                processing = s.mic == MicState.PROCESSING,
                enabled = s.mic != MicState.PROCESSING && s.mic != MicState.REQUESTING_PERMISSION,
                level = level,
                contentDescription = RhymeCatcherStrings.micButton(),
                onClick = onMic,
            )
            when {
                countdown != null -> Text(RhymeCatcherStrings.countdown(countdown), color = TamixaTheme.colors.link, style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold))
                s.mic == MicState.LISTENING -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(Color(0xFFFF4D6D), CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${RhymeCatcherStrings.recording()} ${recordedMs / 1000}s · ${RhymeCatcherStrings.tapToStop()}",
                            color = TamixaTheme.colors.textOnBackground, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                    LevelBars(level, active = true)
                }
                s.mic == MicState.PROCESSING -> Text(RhymeCatcherStrings.processing(), color = TamixaTheme.colors.textOnBackground, style = TextStyle(fontSize = 15.sp))
                s.mic == MicState.ERROR -> s.notice?.let { n ->
                    Text(RhymeCatcherStrings.notice(n), color = TamixaTheme.colors.textOnBackground, style = TextStyle(fontSize = 15.sp), textAlign = TextAlign.Center)
                    if (n == CatcherNotice.MicDenied) Text(RhymeCatcherStrings.micHelp(), color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center)
                    if (n == CatcherNotice.RhymeChanged) Play3DButton(RhymeCatcherStrings.reload(), SecondaryStyle, onReload, Modifier.width(220.dp))
                }
                else -> Text(RhymeCatcherStrings.tapToSing(), color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 15.sp))
            }
            // Accessible fallback (no microphone / can't listen right now): tap the words instead.
            if (s.mic != MicState.LISTENING && s.mic != MicState.PROCESSING) {
                Play3DButton(RhymeCatcherStrings.pickInstead(), SecondaryStyle, onPickInstead)
            }
        }
    }

    // The real result of the last attempt.
    AnimatedVisibility(result != null && band != null, enter = fadeIn(), exit = fadeOut()) {
        if (result != null && band != null) {
            ResultPanel(
                accuracy = result.accuracy,
                band = band,
                heard = result.heardText,
                words = result.words.map { it.expected to it.matched },
                expected = challenge.expectedText,
                passed = passed,
                canPlayClip = canPlayClip,
                offerGuidedFinish = s.offerGuidedFinish,
                onNext = onNext,
                onRetry = onRetry,
                onListenWithMe = onListenWithMe,
                onFinishTogether = onFinishTogether,
            )
        }
    }
}

/** Fallback without the microphone: tap the missing words in order (plus a couple of words from other lines). */
@Composable
private fun ChoicePanel(s: CatcherSessionState, challenge: CatcherChallenge, onCheck: (List<String>) -> Unit) {
    val rhyme = s.rhyme
    val options = remember(challenge.index, rhyme.rhymeId) {
        val clean = { t: String -> t.trim(',', '.', '!', '?', ';', ':', '"') }
        val answer = challenge.words.map { clean(rhyme.words[it].text) }
        val answerKeys = challenge.words.map { rhyme.words[it].key }.toSet()
        val distractors = rhyme.words.filter { it.key !in answerKeys && it.key.length > 2 }
            .map { clean(it.text) }.distinctBy { it.lowercase() }.shuffled().take(2)
        (answer + distractors).shuffled()
    }
    var picked by remember(challenge.index) { mutableStateOf<List<Int>>(emptyList()) }
    HubPanel(Modifier.fillMaxWidth(), glow = CatcherHeroStyle.glow) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(RhymeCatcherStrings.pickWords(), color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold))
            Text(
                picked.joinToString(" ") { options[it] }.ifEmpty { "…" },
                color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, w ->
                    ThemedChip(w, selected = i in picked, onClick = { if (i !in picked) picked = picked + i })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Play3DButton(RhymeCatcherStrings.clear(), SecondaryStyle, { picked = emptyList() }, Modifier.weight(1f))
                Play3DButton(RhymeCatcherStrings.check(), CatcherHeroStyle, { if (picked.isNotEmpty()) onCheck(picked.map { options[it] }) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResultPanel(
    accuracy: Int,
    band: CatcherBand,
    heard: String,
    words: List<Pair<String, Boolean>>,
    expected: String,
    passed: Boolean,
    canPlayClip: Boolean,
    offerGuidedFinish: Boolean,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onListenWithMe: () -> Unit,
    onFinishTogether: () -> Unit,
) {
    val style = if (band.passed) CatcherCardStyles[2] else CatcherCardStyles[1]
    HubPanel(Modifier.fillMaxWidth(), glow = style.glow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$accuracy%", style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold), color = if (band.passed) TamixaTheme.colors.success else TamixaTheme.colors.textHighlight)
            Text(RhymeCatcherStrings.band(band), style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center)
            GlowProgressBar(accuracy / 100f, style.progress, style.glow)
            // Each expected word: caught or still to learn (no red crosses).
            Text(
                buildAnnotatedString {
                    words.forEachIndexed { i, (w, ok) ->
                        if (i > 0) append("  ")
                        withStyle(SpanStyle(color = if (ok) TamixaTheme.colors.success else TamixaTheme.colors.textHighlight, fontWeight = FontWeight.ExtraBold)) { append(if (ok) "✓ $w" else "♪ $w") }
                    }
                },
                style = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
                textAlign = TextAlign.Center,
            )
            if (heard.isNotBlank()) Text(RhymeCatcherStrings.heard(heard), color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center)
            if (passed) {
                Play3DButton(RhymeCatcherStrings.next(), CatcherHeroStyle, onNext)
            } else {
                // 50–74 %: a clue. Below 50 %: the line itself, to learn from.
                if (band == CatcherBand.GuidedRetry) {
                    val clue = expected.split(Regex("\\s+")).take(2).joinToString(" ")
                    Text(RhymeCatcherStrings.hintStartsWith(clue), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                } else {
                    Text(RhymeCatcherStrings.expectedIs(expected), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                }
                if (canPlayClip) Play3DButton(RhymeCatcherStrings.singWithMe(), SecondaryStyle, onListenWithMe)
                Play3DButton(RhymeCatcherStrings.singAgainTry(), CatcherHeroStyle, onRetry)
                if (offerGuidedFinish) {
                    Text(RhymeCatcherStrings.revealed(), color = HubPalette.textSoft, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center)
                    Play3DButton(RhymeCatcherStrings.finishTogether(), CatcherCardStyles[0], onFinishTogether)
                }
            }
        }
    }
}

/** Audio progress with pause / resume and replay. */
@Composable
private fun AudioFooter(positionMs: Long, durationMs: Long, isPlaying: Boolean, canToggle: Boolean, onToggle: () -> Unit, onReplay: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onToggle,
            enabled = canToggle,
            modifier = Modifier.semantics { contentDescription = if (isPlaying) RhymeCatcherStrings.pause() else RhymeCatcherStrings.resume() },
        ) {
            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = if (canToggle) TamixaTheme.colors.textOnBackground else TamixaTheme.colors.textOnBackground.copy(alpha = 0.4f))
        }
        Box(Modifier.weight(1f)) {
            GlowProgressBar(if (durationMs > 0) positionMs / durationMs.toFloat() else 0f, CatcherHeroStyle.progress, CatcherHeroStyle.glow)
        }
        Text(
            " ${RhymeCatcherStrings.duration((positionMs / 1000).toInt())}/${RhymeCatcherStrings.duration((durationMs / 1000).toInt())}",
            color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 12.sp),
        )
        IconButton(onClick = onReplay, modifier = Modifier.semantics { contentDescription = RhymeCatcherStrings.replay() }) {
            Icon(Icons.Filled.Replay, contentDescription = null, tint = TamixaTheme.colors.textOnBackground)
        }
    }
}

@Composable
private fun CompletionPanel(
    s: CatcherSessionState,
    result: CatcherResult?,
    rewardOutcome: RewardOutcome?,
    animate: Boolean,
    onSingAgain: () -> Unit,
    onChooseAnother: () -> Unit,
    onBackToRhymes: () -> Unit,
) {
    val summary = RhymeCatcherEngine.summary(s)
    MascotSays(RhymeCatcherStrings.allDone(), animate, 96.dp)
    HubPanel(Modifier.fillMaxWidth(), glow = CatcherHeroStyle.glow, corner = 28.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(RhymeCatcherStrings.totalScore(), color = HubPalette.textSoft, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold))
            Text("${summary.score}%", color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.ExtraBold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val stars = result?.stars ?: 0
                repeat(3) { i -> AnimatedStar(earned = i < stars, delayMs = 250L * i) }
            }
            StatRow(RhymeCatcherStrings.wordsCaughtLabel(), RhymeCatcherStrings.wordsCaught(summary.correctWords, summary.totalWords))
            StatRow(RhymeCatcherStrings.challengesLabel(), "${summary.challengesPassed} / ${summary.challengeCount}")
            if (result != null) {
                Text(
                    if (result.beatPersonalBest) RhymeCatcherStrings.newBest() else RhymeCatcherStrings.personalBest(result.personalBest),
                    color = TamixaTheme.colors.textHighlight,
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                )
                RewardEarnedPanel(rewardOutcome)
            }
        }
    }
    Play3DButton(RhymeCatcherStrings.singAgain(), CatcherHeroStyle, onSingAgain)
    Play3DButton(RhymeCatcherStrings.chooseAnother(), CatcherCardStyles[0], onChooseAnother)
    Play3DButton(RhymeCatcherStrings.backToRhymes(), SecondaryStyle, onBackToRhymes)
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = HubPalette.textSoft, style = TextStyle(fontSize = 15.sp), modifier = Modifier.weight(1f))
        Text(value, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
    }
}
