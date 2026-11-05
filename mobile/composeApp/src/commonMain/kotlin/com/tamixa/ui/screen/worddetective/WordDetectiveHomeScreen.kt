package com.tamixa.ui.screen.worddetective

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.GameAchievement
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.game.worddetective.AlbumEntry
import com.tamixa.game.worddetective.DetectiveCategory
import com.tamixa.game.worddetective.DetectiveLanguage
import com.tamixa.game.worddetective.DetectiveLevels
import com.tamixa.game.worddetective.DetectiveMode
import com.tamixa.game.worddetective.WordDetectiveCatalog
import com.tamixa.game.worddetective.WordDetectiveProgress
import com.tamixa.game.worddetective.WordDetectiveProgressStore
import com.tamixa.network.ApiConfig
import com.tamixa.network.RewardsApi
import com.tamixa.network.WordDetectiveApi
import com.tamixa.platform.PlatformBackHandler
import com.tamixa.platform.rememberRhymeAudioPlayer
import com.tamixa.ui.components.RewardBalanceChip
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.puzzle.FantasyBackground
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.HubCardStyle
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.puzzle.drawNeonBorder
import com.tamixa.ui.screen.puzzle.rememberLoop
import com.tamixa.ui.screen.rhyme.catcher.GlassChip
import com.tamixa.ui.screen.rhyme.catcher.GlassPanel
import com.tamixa.ui.screen.rhyme.catcher.Stars
import com.tamixa.ui.strings.RewardStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.WordDetectiveStrings
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private enum class Step { Home, Language, Mode, World, Levels, Album, Progress }

internal val modeEmoji = mapOf(
    DetectiveMode.WordHunter to "🔎",
    DetectiveMode.MysteryPicture to "🌑",
    DetectiveMode.PictureQuest to "🎨",
    DetectiveMode.AiDetective to "🎧",
)

/**
 * Word Detective home inside the Puzzle section: Play → language (English / தமிழ், one per session) → mode → world →
 * level. Also the Discovery Album and My Progress. Rewards shown are the shared Tamixa balance.
 */
@Composable
fun WordDetectiveHomeScreen(
    progressStore: WordDetectiveProgressStore,
    rewards: TamixaRewardRepository,
    rewardsApi: RewardsApi,
    detectiveApi: WordDetectiveApi,
    apiBaseUrl: String,
    onBack: () -> Unit,
    onPlay: (language: DetectiveLanguage, mode: DetectiveMode, categoryId: String, level: Int) -> Unit,
) {
    val animate = !platformIsReduceMotionEnabled()
    val lowEnd = platformIsLowEndDevice()
    val scope = rememberCoroutineScope()
    val progress by progressStore.progress.collectAsState()
    val balance by rewards.balance.collectAsState()
    var step by remember { mutableStateOf(Step.Home) }
    var language by remember { mutableStateOf<DetectiveLanguage?>(null) }
    var mode by remember { mutableStateOf(DetectiveMode.WordHunter) }
    var category by remember { mutableStateOf<DetectiveCategory?>(null) }
    var achievements by remember { mutableStateOf<List<GameAchievement>>(emptyList()) }

    LaunchedEffect(Unit) {
        val p = progressStore.load()
        if (language == null) language = DetectiveLanguage.fromCode(p.lastLanguage)
        rewards.refresh()
        // Levels finished on the family's other devices unlock here too.
        runCatching { rewardsApi.levels(TamixaGames.WORD_DETECTIVE) }.getOrNull()?.let { list ->
            progressStore.mergeServerLevels(list.associate { it.levelKey to it.bestStars })
        }
    }

    // Before a language is chosen, the home uses the remembered one or the app language.
    val uiLang = language ?: if (Strings.languageCode == "ta") DetectiveLanguage.Tamil else DetectiveLanguage.English
    val s = WordDetectiveStrings(uiLang)

    fun goBack() {
        step = when (step) {
            Step.Home -> { onBack(); Step.Home }
            Step.Language, Step.Album, Step.Progress -> Step.Home
            Step.Mode -> Step.Language
            Step.World -> Step.Mode
            Step.Levels -> Step.World
        }
    }
    PlatformBackHandler { goBack() }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        FantasyBackground(animate = animate, lowEnd = lowEnd)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopRow(title = s.title(), backLabel = s.back(), balance = balance, onBack = ::goBack)
            Spacer(Modifier.height(10.dp))
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (step) {
                    Step.Home -> HomeStep(s, animate, onPlay = { step = Step.Language }, onAlbum = { step = Step.Album }, onProgress = {
                        step = Step.Progress
                        scope.launch { achievements = runCatching { rewardsApi.summary().achievements }.getOrDefault(emptyList()) }
                    })
                    Step.Language -> LanguageStep(s, animate) { chosen ->
                        language = chosen
                        scope.launch { progressStore.setLanguage(chosen) }
                        step = Step.Mode
                    }
                    Step.Mode -> ModeStep(WordDetectiveStrings(language ?: uiLang)) { m -> mode = m; step = Step.World }
                    Step.World -> WorldStep(WordDetectiveStrings(language ?: uiLang), language ?: uiLang, progress) { c -> category = c; step = Step.Levels }
                    Step.Levels -> category?.let { c ->
                        LevelsStep(WordDetectiveStrings(language ?: uiLang), language ?: uiLang, c, progress) { level ->
                            onPlay(language ?: uiLang, mode, c.id, level)
                        }
                    }
                    Step.Album -> AlbumStep(uiLang, progress, detectiveApi, apiBaseUrl) { language = it }
                    Step.Progress -> ProgressStep(uiLang, progress, balance, achievements)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TopRow(title: String, backLabel: String, balance: com.tamixa.domain.RewardBalance?, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
            modifier = Modifier.size(48.dp).semantics { contentDescription = backLabel },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(title, style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        RewardBalanceChip(balance)
        trailing()
    }
}

@Composable
private fun HomeStep(s: WordDetectiveStrings, animate: Boolean, onPlay: () -> Unit, onAlbum: () -> Unit, onProgress: () -> Unit) {
    val pulse = rememberLoop(animate, durationMs = 2_200, reverse = true, still = 0.6f)
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawNeonBorder(DetectiveStyle.glow, 28.dp.toPx(), pulse.value) }
            .clip(shape)
            .background(Brush.linearGradient(DetectiveStyle.glass))
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.4f to Color.Transparent))
            .border(1.5.dp, Brush.linearGradient(listOf(DetectiveStyle.glow, DetectiveStyle.glow.copy(alpha = 0.35f), DetectiveStyle.glow)), shape),
    ) {
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            DetectiveMascot(size = 120.dp, state = MascotState.IDLE, animate = animate)
            Spacer(Modifier.height(8.dp))
            Text("Word Detective · சொல் வேட்டை", style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center)
            Text(s.tagline(), style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = DetectiveStyle.accentText, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(s.description(), style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp), color = HubPalette.textSoft, textAlign = TextAlign.Center)
        }
    }
    Play3DButton(s.play(), DetectiveStyle, onPlay)
    Play3DButton(s.album(), TamilCardStyle, onAlbum)
    Play3DButton(s.progress(), EnglishCardStyle, onProgress)
}

@Composable
private fun LanguageStep(s: WordDetectiveStrings, animate: Boolean, onChoose: (DetectiveLanguage) -> Unit) {
    Text(s.chooseLanguage(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    LanguageCard(
        style = EnglishCardStyle, letters = "A B C", title = WordDetectiveStrings.ENGLISH_CARD, subtitle = WordDetectiveStrings.ENGLISH_CARD_SUB,
        animate = animate, onClick = { onChoose(DetectiveLanguage.English) },
    )
    LanguageCard(
        style = TamilCardStyle, letters = "அ ஆ இ", title = WordDetectiveStrings.TAMIL_CARD, subtitle = WordDetectiveStrings.TAMIL_CARD_SUB,
        animate = animate, onClick = { onChoose(DetectiveLanguage.Tamil) },
    )
}

@Composable
private fun LanguageCard(style: HubCardStyle, letters: String, title: String, subtitle: String, animate: Boolean, onClick: () -> Unit) {
    val pulse = rememberLoop(animate, durationMs = 2_400, reverse = true, still = 0.6f)
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawNeonBorder(style.glow, 26.dp.toPx(), pulse.value) }
            .clip(shape)
            .background(Brush.linearGradient(style.glass))
            .border(1.5.dp, style.glow, shape)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = "$title. $subtitle" },
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(96.dp).background(Brush.linearGradient(style.button), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(letters, style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold), color = Color.White) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                Text(subtitle, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = style.accentText)
            }
            DetectiveMascot(size = 64.dp, state = MascotState.TALKING, animate = animate)
        }
    }
}

@Composable
private fun ModeStep(s: WordDetectiveStrings, onChoose: (DetectiveMode) -> Unit) {
    Text(s.chooseMode(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    val styles = listOf(DetectiveStyle, EnglishCardStyle, TamilCardStyle, com.tamixa.ui.screen.rhyme.catcher.CatcherHeroStyle)
    DetectiveMode.entries.forEachIndexed { i, m ->
        GlassPanel(Modifier.fillMaxWidth().clickable { onChoose(m) }.semantics(mergeDescendants = true) { role = Role.Button }, glow = styles[i].glow) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).background(Brush.linearGradient(styles[i].button), CircleShape), contentAlignment = Alignment.Center) {
                    Text(modeEmoji.getValue(m), fontSize = 28.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.modeName(m), style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                    Text(s.modeDescription(m), style = TextStyle(fontSize = 14.sp), color = HubPalette.textSoft)
                }
            }
        }
    }
}

internal fun DetectiveCategory.name(language: DetectiveLanguage) = if (language == DetectiveLanguage.Tamil) nameTa else nameEn

@Composable
private fun WorldStep(s: WordDetectiveStrings, language: DetectiveLanguage, progress: WordDetectiveProgress, onChoose: (DetectiveCategory) -> Unit) {
    Text(s.chooseWorld(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    val categories = WordDetectiveCatalog.categories
    categories.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEachIndexed { col, c ->
                val index = row * 2 + col
                val unlocked = progress.isCategoryUnlocked(language, index, categories)
                val done = progress.completedLevels(language, c.id)
                val style = listOf(EnglishCardStyle, TamilCardStyle, DetectiveStyle)[index % 3]
                GlassPanel(
                    Modifier
                        .weight(1f)
                        .clickable(enabled = unlocked) { onChoose(c) }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "${c.name(language)}. ${s.levelsDone(done, DetectiveLevels.COUNT)}" + if (unlocked) "" else ". ${s.locked()}"
                        },
                    glow = if (unlocked) style.glow else Color.White.copy(alpha = 0.3f),
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(72.dp).background(Brush.radialGradient(listOf(style.glow.copy(alpha = 0.55f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
                            if (unlocked) Text(c.emoji, fontSize = 40.sp)
                            else Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(30.dp))
                        }
                        Text(c.name(language), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold), color = Color.White, textAlign = TextAlign.Center, maxLines = 2)
                        Text(s.levelsDone(done, DetectiveLevels.COUNT), style = TextStyle(fontSize = 12.sp), color = HubPalette.textSoft)
                        Spacer(Modifier.height(6.dp))
                        GlowProgressBar(done / DetectiveLevels.COUNT.toFloat(), style.progress, style.glow)
                        if (!unlocked) Text(s.unlockHint(), style = TextStyle(fontSize = 11.sp), color = HubPalette.textSoft, textAlign = TextAlign.Center)
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun LevelsStep(s: WordDetectiveStrings, language: DetectiveLanguage, category: DetectiveCategory, progress: WordDetectiveProgress, onChoose: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(category.emoji, fontSize = 34.sp)
        Spacer(Modifier.width(10.dp))
        Text("${category.name(language)} · ${s.chooseLevel()}", style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
    }
    (1..DetectiveLevels.COUNT).chunked(4).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { level ->
                val unlocked = progress.isLevelUnlocked(language, category.id, level)
                val stars = progress.stars(language, category.id, level)
                val cfg = DetectiveLevels.config(level)
                GlassPanel(
                    Modifier
                        .weight(1f)
                        .aspectRatio(0.8f)
                        .clickable(enabled = unlocked) { onChoose(level) }
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = s.level(level) + if (unlocked) ". $stars/3 ⭐" else ". ${s.locked()}"
                        },
                    glow = if (stars > 0) HubPalette.gold else if (unlocked) DetectiveStyle.glow else Color.White.copy(alpha = 0.25f),
                    corner = 18.dp,
                ) {
                    Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        Text("$level", style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold), color = if (unlocked) Color.White else HubPalette.textSoft)
                        if (unlocked) Text("${cfg.size}×${cfg.size}", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = DetectiveStyle.accentText)
                        else Icon(Icons.Filled.Lock, contentDescription = null, tint = HubPalette.textSoft, modifier = Modifier.size(20.dp))
                        Stars(stars, size = 13.dp)
                    }
                }
            }
        }
    }
}

internal fun formatDate(epochMs: Long): String = runCatching {
    val d = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    "${d.dayOfMonth.toString().padStart(2, '0')}/${d.monthNumber.toString().padStart(2, '0')}/${d.year}"
}.getOrDefault("")

@Composable
private fun AlbumStep(language: DetectiveLanguage, progress: WordDetectiveProgress, api: WordDetectiveApi, apiBaseUrl: String, onLanguage: (DetectiveLanguage) -> Unit) {
    val s = WordDetectiveStrings(language)
    val scope = rememberCoroutineScope()
    var playUrl by remember { mutableStateOf<String?>(null) }
    val player = rememberRhymeAudioPlayer(playUrl?.let { ApiConfig.resolveAudioUrl(apiBaseUrl, it) })
    LaunchedEffect(player.isReady, playUrl) { if (player.isReady && playUrl != null) { player.seekTo(0); player.play() } }

    Text(s.album(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassChip(WordDetectiveStrings.ENGLISH_CARD, selected = language == DetectiveLanguage.English, onClick = { onLanguage(DetectiveLanguage.English) })
        GlassChip(WordDetectiveStrings.TAMIL_CARD, selected = language == DetectiveLanguage.Tamil, onClick = { onLanguage(DetectiveLanguage.Tamil) })
    }
    val entries = progress.albumFor(language)
    Text(s.wordsInAlbum(entries.size), style = TextStyle(fontSize = 14.sp), color = HubPalette.textSoft)
    if (entries.isEmpty()) {
        GlassPanel(Modifier.fillMaxWidth()) { Text(s.albumEmpty(), color = Color.White, modifier = Modifier.padding(18.dp), textAlign = TextAlign.Center) }
    }
    entries.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { e -> AlbumCard(e, language, s, Modifier.weight(1f)) { word -> scope.launch { playUrl = null; playUrl = api.pronunciationUrl(word, language.code) } } }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun AlbumCard(e: AlbumEntry, language: DetectiveLanguage, s: WordDetectiveStrings, modifier: Modifier, onHear: (String) -> Unit) {
    val category = WordDetectiveCatalog.category(e.categoryId)
    val word = category?.words?.firstOrNull { it.id == e.wordId } ?: return
    val text = language.word(word)
    GlassPanel(modifier, glow = HubPalette.gold) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(word.emoji, fontSize = 46.sp)
            Text(text, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
            Text(category.name(language), style = TextStyle(fontSize = 12.sp), color = DetectiveStyle.accentText)
            Text(s.discoveredOn(formatDate(e.firstFoundAt)), style = TextStyle(fontSize = 11.sp), color = HubPalette.textSoft)
            Text(s.foundTimes(e.timesFound), style = TextStyle(fontSize = 11.sp), color = HubPalette.textSoft)
            IconButton(onClick = { onHear(text) }, modifier = Modifier.semantics { contentDescription = "${s.hear()} $text" }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun ProgressStep(language: DetectiveLanguage, progress: WordDetectiveProgress, balance: com.tamixa.domain.RewardBalance?, achievements: List<GameAchievement>) {
    val s = WordDetectiveStrings(language)
    Text(s.progress(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
    RewardBalanceChip(balance, language = language.code)
    DetectiveLanguage.entries.forEach { lang ->
        GlassPanel(Modifier.fillMaxWidth(), glow = if (lang == DetectiveLanguage.Tamil) TamilCardStyle.glow else EnglishCardStyle.glow) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (lang == DetectiveLanguage.Tamil) WordDetectiveStrings.TAMIL_CARD else WordDetectiveStrings.ENGLISH_CARD, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                Text(WordDetectiveStrings(lang).wordsInAlbum(progress.albumFor(lang).size), style = TextStyle(fontSize = 13.sp), color = HubPalette.textSoft)
                WordDetectiveCatalog.categories.forEach { c ->
                    val done = progress.completedLevels(lang, c.id)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${c.emoji} ${c.name(lang)}", style = TextStyle(fontSize = 13.sp), color = Color.White, modifier = Modifier.width(150.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.weight(1f)) { GlowProgressBar(done / DetectiveLevels.COUNT.toFloat(), DetectiveStyle.progress, DetectiveStyle.glow) }
                        Text(" $done/${DetectiveLevels.COUNT}", style = TextStyle(fontSize = 12.sp), color = HubPalette.textSoft)
                    }
                }
            }
        }
    }
    if (achievements.isNotEmpty()) {
        Text(s.achievements(), style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
        achievements.forEach { a ->
            Text(
                (if (a.earned) "🏅 " else "🔒 ") + RewardStrings.achievement(a.type, a.title, language.code),
                style = TextStyle(fontSize = 15.sp, fontWeight = if (a.earned) FontWeight.Bold else FontWeight.Normal),
                color = if (a.earned) Color.White else HubPalette.textSoft,
            )
        }
    }
}
