package com.tamixa.ui.screen.rhyme

import com.tamixa.ui.components.FrostedChip
import com.tamixa.ui.components.FrostedControlButton
import com.tamixa.ui.components.FrostedSurface
import com.tamixa.ui.components.FrostedUi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamixa.domain.RhymeDetail
import com.tamixa.domain.RhymeLineTiming
import com.tamixa.domain.RhymeNarration
import com.tamixa.domain.VoiceProfile
import com.tamixa.network.ApiConfig
import com.tamixa.network.RhymeApi
import com.tamixa.network.RhymeNarrationException
import com.tamixa.network.VoiceApi
import com.tamixa.platform.rememberRhymeAudioPlayer
import com.tamixa.ui.strings.RhymeStrings
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TamixaDesignTokens
import androidx.compose.material3.Scaffold
import kotlinx.coroutines.launch

private val SPEEDS = listOf(0.75f, 1f, 1.25f)

/** Key for the narrator (no saved voice). */
private const val NARRATOR = -1L

/** One rhyme: lyrics with an approximate read-along highlight, voice choice, and playback controls. */
@Composable
fun RhymePlayerScreen(
    rhymeId: Long,
    rhymeApi: RhymeApi,
    voiceApi: VoiceApi,
    apiBaseUrl: String,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var rhyme by remember { mutableStateOf<RhymeDetail?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var voices by remember { mutableStateOf<List<VoiceProfile>>(emptyList()) }
    /** [NARRATOR] or a saved voice id. Defaults to the parent's first saved voice once voices load. */
    var selectedVoice by remember { mutableStateOf<Long?>(null) }
    val narrations = remember { mutableStateMapOf<Long, RhymeNarration>() }
    var preparing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var autoPlay by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(rhymeId, reload) {
        loadFailed = false
        rhyme = runCatching { rhymeApi.get(rhymeId) }.getOrNull()
        loadFailed = rhyme == null
    }
    LaunchedEffect(Unit) {
        voices = runCatching { voiceApi.list() }.getOrDefault(emptyList())
        if (selectedVoice == null) selectedVoice = voices.firstOrNull()?.id ?: NARRATOR
    }

    val voiceKey = selectedVoice ?: NARRATOR
    val narration = narrations[voiceKey]
    // Same link rewriting as story audio (e.g. a localhost server link → the emulator's 10.0.2.2 API host).
    val player = rememberRhymeAudioPlayer(narration?.audioUrl?.let { ApiConfig.resolveAudioUrl(apiBaseUrl, it) })

    LaunchedEffect(repeat) { player.setRepeat(repeat) }
    LaunchedEffect(speed, player.isReady) { player.setSpeed(speed) }
    LaunchedEffect(player.isReady, narration?.audioUrl) {
        if (player.isReady && autoPlay) {
            autoPlay = false
            player.play()
        }
    }
    LaunchedEffect(player.error) { if (player.error != null) error = RhymeStrings.narrationFailed() }

    fun requestAndPlay() {
        val id = voiceKey
        error = null
        if (narrations[id] != null) {
            if (player.isPlaying) player.pause() else player.play()
            return
        }
        preparing = true
        scope.launch {
            try {
                narrations[id] = rhymeApi.narration(rhymeId, id.takeIf { it != NARRATOR })
                autoPlay = true
            } catch (e: RhymeNarrationException) {
                error = when (e.status) {
                    402, 403 -> RhymeStrings.upgradeNeeded()
                    422 -> e.message
                    else -> RhymeStrings.narrationFailed()
                }
            } catch (e: Exception) {
                println("Rhymes: narration request failed (${e::class.simpleName})")
                error = RhymeStrings.narrationFailed()
            } finally {
                preparing = false
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = RhymeStrings.title(),
                onBack = { player.pause(); onBack() },
                useTransparentBackground = true,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
        AppScreenBackground(showStars = true, showClouds = true, animateStars = player.isPlaying)
        Column(Modifier.fillMaxSize().padding(horizontal = TamixaDesignTokens.screenPadding).navigationBarsPadding()) {
            val r = rhyme
            when {
                r == null && !loadFailed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TamixaTheme.colors.brand)
                }
                r == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FrostedControlButton(
                        Icons.Filled.Replay, RhymeStrings.retry(), onClick = { reload++ },
                        modifier = Modifier.fillMaxWidth(0.6f), primary = true,
                    )
                }
                else -> PlayerContent(
                    rhyme = r,
                    coverUrl = ApiConfig.resolveCoverUrl(apiBaseUrl, r.coverImageUrl),
                    voices = voices,
                    selectedVoice = voiceKey,
                    onSelectVoice = { v ->
                        if (v != voiceKey) {
                            player.pause()
                            selectedVoice = v
                            error = null
                        }
                    },
                    isPlaying = player.isPlaying,
                    preparing = preparing,
                    error = error,
                    positionMs = if (narration != null) player.positionMs else 0L,
                    durationMs = if (narration != null) {
                        player.durationMs.takeIf { it > 0 } ?: (narration.durationSeconds * 1000L)
                    } else 0L,
                    repeat = repeat,
                    speed = speed,
                    onPlayPause = { requestAndPlay() },
                    onReplay = {
                        if (narrations[voiceKey] != null) {
                            player.seekTo(0)
                            player.play()
                        } else requestAndPlay()
                    },
                    onToggleRepeat = { repeat = !repeat },
                    onSpeed = { speed = it },
                    onSeek = { player.seekTo(it) },
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerContent(
    rhyme: RhymeDetail,
    coverUrl: String?,
    voices: List<VoiceProfile>,
    selectedVoice: Long,
    onSelectVoice: (Long) -> Unit,
    isPlaying: Boolean,
    preparing: Boolean,
    error: String?,
    positionMs: Long,
    durationMs: Long,
    repeat: Boolean,
    speed: Float,
    onPlayPause: () -> Unit,
    onReplay: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSpeed: (Float) -> Unit,
    onSeek: (Long) -> Unit,
) {
    val current = RhymeLineTiming.lineIndexAt(rhyme.lines, positionMs, durationMs)
    val listState = rememberLazyListState()
    LaunchedEffect(current) { if (current >= 2) listState.animateScrollToItem((current - 2).coerceAtLeast(0)) }

    Column(Modifier.fillMaxSize()) {
        // Title + art
        Row(verticalAlignment = Alignment.CenterVertically) {
            val bounce by animateFloatAsState(if (isPlaying) 1.05f else 1f)
            RhymeArt(
                rhyme.category, coverUrl,
                Modifier.size(92.dp).scale(bounce).clip(RoundedCornerShape(22.dp)),
                iconSize = 40.dp, animate = isPlaying,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    rhyme.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = FrostedUi.onBackground,
                )
                Text(
                    "${RhymeStrings.category(rhyme.category)} · ${RhymeStrings.ages(rhyme.ageMin, rhyme.ageMax)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = FrostedUi.onBackground,
                )
                Text(RhymeStrings.spokenNote(), style = MaterialTheme.typography.labelSmall, color = FrostedUi.onBackgroundSoft)
            }
        }
        Spacer(Modifier.height(10.dp))

        // Voice choice: narrator + the parent's saved voices.
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
            item {
                FrostedChip(RhymeStrings.narrator(), selectedVoice == NARRATOR, { onSelectVoice(NARRATOR) })
            }
            items(voices.size) { i ->
                val v = voices[i]
                FrostedChip(RhymeStrings.myVoice(i + 1, voices.size), selectedVoice == v.id, { onSelectVoice(v.id) })
            }
        }
        Spacer(Modifier.height(10.dp))

        // Lyrics with read-along highlight.
        FrostedSurface(Modifier.fillMaxWidth().weight(1f), corner = 24.dp) {
            LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 14.dp), modifier = Modifier.fillMaxSize()) {
                itemsIndexed(rhyme.lines) { i, line ->
                    val verseGap = i > 0 && rhyme.lines[i - 1].verse != line.verse
                    val active = i == current
                    val bg by animateColorAsState(if (active) FrostedUi.highlight else Color.Transparent)
                    Text(
                        line.text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = if (active) FrostedUi.text else FrostedUi.textSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (verseGap) 14.dp else 2.dp, start = 12.dp, end = 12.dp)
                            .background(bg, RoundedCornerShape(12.dp))
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                    )
                }
                item {
                    Text(
                        "${RhymeStrings.source()}: ${rhyme.copyrightSource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostedUi.textSoft.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 16.dp, end = 16.dp),
                    )
                }
            }
        }

        // Status line
        when {
            preparing -> Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), color = TamixaTheme.colors.brand, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(RhymeStrings.preparing(), color = FrostedUi.onBackground, style = MaterialTheme.typography.bodyMedium)
            }
            error != null -> Text(
                error,
                color = FrostedUi.onBackground,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // Progress
        FrostedSurface(Modifier.fillMaxWidth().padding(top = 6.dp), corner = 18.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
        Slider(
            value = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
            onValueChange = { if (durationMs > 0) onSeek((it * durationMs).toLong()) },
            enabled = durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = TamixaTheme.colors.brand,
                activeTrackColor = TamixaTheme.colors.progressFill,
                inactiveTrackColor = TamixaTheme.colors.progressTrack,
            ),
            modifier = Modifier.fillMaxWidth().height(36.dp),
        )
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Text(clock(positionMs), color = FrostedUi.textSoft, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.weight(1f))
            Text(clock(durationMs), color = FrostedUi.textSoft, style = MaterialTheme.typography.labelMedium)
        }
        }
        }

        // Controls
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FrostedControlButton(
                Icons.Filled.Replay, RhymeStrings.replay(), onClick = onReplay,
                modifier = Modifier.weight(1f), enabled = !preparing,
            )
            FrostedControlButton(
                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                if (isPlaying) RhymeStrings.pause() else RhymeStrings.play(),
                onClick = onPlayPause, modifier = Modifier.weight(1.3f), primary = true, enabled = !preparing,
            )
            FrostedControlButton(
                if (repeat) Icons.Filled.RepeatOn else Icons.Filled.Repeat, RhymeStrings.repeat(),
                onClick = onToggleRepeat, modifier = Modifier.weight(1f), active = repeat,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(RhymeStrings.speed(), color = FrostedUi.onBackground, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(8.dp))
            SPEEDS.forEach { s ->
                FrostedChip("${s}x".replace(".0x", "x"), speed == s, { onSpeed(s) }, compact = true)
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
