package com.tamixa.ui.screen.rhyme.catcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.RhymeSummary
import com.tamixa.game.rhymecatcher.RhymeCatcherProgress
import com.tamixa.game.rhymecatcher.RhymeCatcherProgressStore
import com.tamixa.network.ApiConfig
import com.tamixa.network.RhymeApi
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.puzzle.FantasyBackground
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.puzzle.SparklingStar
import com.tamixa.ui.screen.puzzle.drawNeonBorder
import com.tamixa.ui.screen.puzzle.rememberLoop
import com.tamixa.ui.screen.rhyme.RhymeArt
import com.tamixa.ui.strings.RhymeCatcherStrings
import androidx.compose.ui.draw.drawBehind

/** Rhyme length from the existing data (line count) — shown as Short / Medium / Long; no invented difficulty. */
internal enum class RhymeLength { Short, Medium, Long }

internal fun lengthOf(lineCount: Int): RhymeLength = when {
    lineCount <= 4 -> RhymeLength.Short
    lineCount <= 8 -> RhymeLength.Medium
    else -> RhymeLength.Long
}

internal fun RhymeLength.label(): String = when (this) {
    RhymeLength.Short -> RhymeCatcherStrings.lengthShort()
    RhymeLength.Medium -> RhymeCatcherStrings.lengthMedium()
    RhymeLength.Long -> RhymeCatcherStrings.lengthLong()
}

/**
 * Rhymes Catcher home: every published rhyme from the existing Rhymes library (GET /api/v1/rhymes — the single
 * source of truth), so rhymes added, edited or unpublished by admins appear here automatically.
 */
@Composable
fun RhymesCatcherHomeScreen(
    rhymeApi: RhymeApi,
    apiBaseUrl: String,
    progressStore: RhymeCatcherProgressStore,
    /** Shared Tamixa rewards: the hero shows the one family balance. */
    rewards: com.tamixa.game.rewards.TamixaRewardRepository,
    preferredLanguage: String,
    onBack: () -> Unit,
    onOpenRhyme: (Long) -> Unit,
) {
    var rhymes by remember { mutableStateOf<List<RhymeSummary>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var language by remember { mutableStateOf<String?>(null) }
    var length by remember { mutableStateOf<RhymeLength?>(null) }
    val progress by progressStore.progress.collectAsState()
    val animate = !platformIsReduceMotionEnabled()
    val lowEnd = platformIsLowEndDevice()

    val balance by rewards.balance.collectAsState()
    LaunchedEffect(Unit) {
        progressStore.load()
        rewards.refresh()
    }
    LaunchedEffect(reload) {
        failed = false
        rhymes = null
        rhymes = runCatching { rhymeApi.list() }
            .onFailure { println("RhymesCatcher: list failed (${it::class.simpleName})") }
            .getOrNull()
            ?.sortedBy { if (it.language == preferredLanguage) 0 else 1 }
        failed = rhymes == null
    }

    val all = rhymes.orEmpty()
    val categories = all.map { it.category }.distinct()
    val languages = all.map { it.language }.distinct()
    val shown = all.filter { r ->
        (category == null || r.category == category) &&
            (language == null || r.language == language) &&
            (length == null || lengthOf(r.lineCount) == length) &&
            (query.isBlank() || r.title.contains(query.trim(), ignoreCase = true))
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        FantasyBackground(animate = animate, lowEnd = lowEnd)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 158.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "top") { TopBar(onBack) }
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") { Header(animate) }
            item(span = { GridItemSpan(maxLineSpan) }, key = "hero") {
                // Only rhymes that are still in the library count (unpublished ones drop out automatically).
                val caught = all.count { (progress.recordFor(it.id)?.timesCompleted ?: 0) > 0 }
                HeroCard(balance, caught, all.size, animate)
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "search") {
                SearchField(query, onChange = { query = it })
            }
            if (categories.size > 1 || languages.size > 1 || all.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (categories.size > 1) {
                            FilterRow(
                                options = listOf(null) + categories,
                                selected = category,
                                label = { it?.replaceFirstChar { c -> c.uppercase() } ?: RhymeCatcherStrings.all() },
                                onSelect = { category = it },
                            )
                        }
                        if (languages.size > 1) {
                            FilterRow(
                                options = listOf(null) + languages,
                                selected = language,
                                label = { it?.uppercase() ?: RhymeCatcherStrings.all() },
                                onSelect = { language = it },
                            )
                        }
                        FilterRow(
                            options = listOf(null) + RhymeLength.entries,
                            selected = length,
                            label = { it?.label() ?: RhymeCatcherStrings.all() },
                            onSelect = { length = it },
                        )
                    }
                }
            }
            when {
                rhymes == null && !failed -> items(6, key = { "skeleton-$it" }) {
                    Skeleton(Modifier.fillMaxWidth().aspectRatio(0.7f))
                }
                failed -> item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                    MessagePanel(RhymeCatcherStrings.loadFailed(), action = RhymeCatcherStrings.retry()) { reload++ }
                }
                all.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    MessagePanel(RhymeCatcherStrings.emptyAll(), action = RhymeCatcherStrings.retry()) { reload++ }
                }
                shown.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }, key = "noMatch") {
                    MessagePanel(RhymeCatcherStrings.emptySearch(), action = null) {}
                }
                else -> items(shown, key = { it.id }) { r ->
                    RhymeSelectionCard(
                        rhyme = r,
                        coverUrl = ApiConfig.resolveCoverUrl(apiBaseUrl, r.coverImageUrl),
                        progress = progress,
                        styleIndex = (r.id % CatcherCardStyles.size).toInt(),
                        onPlay = { onOpenRhyme(r.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
            modifier = Modifier.size(48.dp).semantics { contentDescription = RhymeCatcherStrings.back() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(RhymeCatcherStrings.title(), style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold), color = Color.White)
    }
}

@Composable
private fun Header(animate: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        SparklingStar(animate = animate, size = 42.dp)
        Spacer(Modifier.width(6.dp))
        Text(
            RhymeCatcherStrings.header(),
            style = TextStyle(fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/** "Rhymes Catcher" hero: mascot, tagline, description and the child's totals. */
@Composable
private fun HeroCard(balance: com.tamixa.domain.RewardBalance?, caught: Int, rhymeCount: Int, animate: Boolean) {
    val pulse = rememberLoop(animate, durationMs = 2_200, reverse = true, still = 0.6f)
    val style = CatcherHeroStyle
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawNeonBorder(style.glow, 28.dp.toPx(), pulse.value) }
            .clip(shape)
            .background(Brush.linearGradient(style.glass))
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.4f to Color.Transparent))
            .border(1.5.dp, Brush.linearGradient(listOf(style.glow, style.glow.copy(alpha = 0.35f), style.glow)), shape),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SingingMascot(size = 104.dp, animate = animate)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(RhymeCatcherStrings.title(), style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Text(RhymeCatcherStrings.tagline(), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), color = style.accentText)
                    Spacer(Modifier.height(6.dp))
                    Text(RhymeCatcherStrings.description(), style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp), color = HubPalette.textSoft)
                }
            }
            Spacer(Modifier.height(14.dp))
            com.tamixa.ui.components.RewardBalanceChip(balance)
            if (rhymeCount > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    RhymeCatcherStrings.rhymesCaught(caught, rhymeCount),
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = HubPalette.textSoft,
                )
                Spacer(Modifier.height(6.dp))
                GlowProgressBar(caught / rhymeCount.toFloat(), style.progress, style.glow)
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    GlassPanel(Modifier.fillMaxWidth().height(52.dp), corner = 26.dp) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(RhymeCatcherStrings.search(), color = Color.White.copy(alpha = 0.55f), style = TextStyle(fontSize = 16.sp))
                }
                BasicTextField(
                    value = value,
                    onValueChange = { onChange(it.take(60)) },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 16.sp, color = Color.White),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = RhymeCatcherStrings.search() },
                )
            }
        }
    }
}

@Composable
private fun <T> FilterRow(options: List<T?>, selected: T?, label: (T?) -> String, onSelect: (T?) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> GlassChip(label(o), selected = o == selected, onClick = { onSelect(o) }) }
    }
}

@Composable
private fun MessagePanel(text: String, action: String?, onAction: () -> Unit) {
    GlassPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🎵", fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            Text(text, color = Color.White, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                Play3DButton(action, CatcherHeroStyle, onAction, Modifier.width(200.dp))
            }
        }
    }
}

/** One existing rhyme: its own cover / art, title, category, length, completion, best score, stars and Play. */
@Composable
private fun RhymeSelectionCard(rhyme: RhymeSummary, coverUrl: String?, progress: RhymeCatcherProgress, styleIndex: Int, onPlay: () -> Unit) {
    val style = CatcherCardStyles[styleIndex]
    val record = progress.recordFor(rhyme.id)
    val done = (record?.timesCompleted ?: 0) > 0
    GlassPanel(Modifier.fillMaxWidth(), glow = style.glow) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Box {
                RhymeArt(
                    rhyme.category,
                    coverUrl,
                    Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(16.dp)),
                    iconSize = 38.dp,
                )
                Text(
                    if (done) "✓ ${RhymeCatcherStrings.caught()}" else RhymeCatcherStrings.new(),
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(if (done) Color(0xFF16A34A).copy(alpha = 0.9f) else style.buttonDepth.copy(alpha = 0.9f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                rhyme.title,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 20.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${rhyme.category.replaceFirstChar { it.uppercase() }} · ${rhyme.language.uppercase()} · ${RhymeCatcherStrings.ages(rhyme.ageMin, rhyme.ageMax)}",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = style.accentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Real duration once the narration exists (otherwise the line count); synced = pauses exactly at blanks.
            Text(
                listOfNotNull(
                    rhyme.durationSeconds?.let { "⏱ ${RhymeCatcherStrings.duration(it)}" } ?: RhymeCatcherStrings.lines(rhyme.lineCount),
                    if (rhyme.timingStatus == "READY") RhymeCatcherStrings.synced() else RhymeCatcherStrings.guided(),
                ).joinToString(" · "),
                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = HubPalette.textSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Stars(record?.stars ?: 0, size = 15.dp)
                Spacer(Modifier.weight(1f))
                if (record != null && done) {
                    Text(
                        RhymeCatcherStrings.bestScore(record.bestScore),
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = HubPalette.textSoft,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Play3DButton(RhymeCatcherStrings.play(), style, onPlay, contentDescription = "${RhymeCatcherStrings.play()} ${rhyme.title}")
        }
    }
}

/** Entry card at the top of the Rhymes library: opens Rhymes Catcher. */
@Composable
fun RhymesCatcherBanner(onOpen: () -> Unit) {
    val animate = !platformIsReduceMotionEnabled()
    val pulse = rememberLoop(animate, durationMs = 2_200, reverse = true, still = 0.6f)
    val style = CatcherHeroStyle
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .drawBehind { drawNeonBorder(style.glow, 24.dp.toPx(), pulse.value) }
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2A1260), Color(0xFF6D28D9), Color(0xFFBE185D))))
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.45f to Color.Transparent))
            .border(1.5.dp, Brush.linearGradient(listOf(style.glow, style.glow.copy(alpha = 0.35f), style.glow)), shape),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SingingMascot(size = 76.dp, animate = animate)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(RhymeCatcherStrings.title(), style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Text(RhymeCatcherStrings.tagline(), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp), color = style.accentText)
                }
            }
            Spacer(Modifier.height(10.dp))
            Play3DButton(RhymeCatcherStrings.heroOpen(), style, onOpen, contentDescription = "${RhymeCatcherStrings.title()}. ${RhymeCatcherStrings.tagline()}")
        }
    }
}
