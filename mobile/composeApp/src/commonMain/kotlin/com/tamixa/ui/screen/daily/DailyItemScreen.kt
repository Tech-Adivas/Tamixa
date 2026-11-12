package com.tamixa.ui.screen.daily

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.AgeBand
import com.tamixa.domain.DailyAgeBand
import com.tamixa.domain.DailyAnswer
import com.tamixa.domain.DailyCategories
import com.tamixa.domain.DailyItem
import com.tamixa.domain.DailyProgressRequest
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.game.rewards.TamixaGames
import com.tamixa.game.rewards.TamixaRewardRepository
import com.tamixa.network.ApiConfig
import com.tamixa.network.DailyContentApi
import com.tamixa.platform.rememberRhymeAudioPlayer
import com.tamixa.ui.components.RewardEarnedPanel
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.heritageCorners
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.puzzle.FantasyBackground
import com.tamixa.ui.screen.puzzle.HubCardStyle
import com.tamixa.ui.screen.puzzle.HubPanel
import com.tamixa.ui.screen.puzzle.HubSkeleton
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.catcher.CatcherHeroStyle
import com.tamixa.ui.screen.tangram.Confetti
import com.tamixa.ui.strings.DailyStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

/**
 * One Daily Discovery item. Thirukkural: the verified couplet (never AI-written), its meaning, an explanation for the
 * child's age, moral, example and today's small activity. Proverb: the sourced proverb, its meanings and a quick
 * question. Riddle: hint, reveal, then "did you guess it?". Brain teaser: multiple choice with hint and solution
 * steps. Tongue twister: pronunciation and practice. Correct answers earn shared Tamixa rewards; Listen plays
 * server narration (Tamil or English).
 */
@Composable
fun DailyItemScreen(
    itemId: Long,
    api: DailyContentApi,
    settings: DailyDiscoverySettings,
    rewards: TamixaRewardRepository,
    apiBaseUrl: String,
    appLanguage: String,
    storyAgeBand: AgeBand?,
    onTrack: (action: String, category: String, language: String?) -> Unit,
    onBack: () -> Unit,
) {
    val animate = !platformIsReduceMotionEnabled()
    val lowEnd = platformIsLowEndDevice()
    val scope = rememberCoroutineScope()
    val langSetting by settings.language.collectAsState()
    val bandSetting by settings.ageBand.collectAsState()
    val lang = langSetting ?: DailyDiscoverySettings.defaultLanguage(appLanguage)
    val band = bandSetting ?: DailyAgeBand.fromStoryBand(storyAgeBand)
    val s = DailyStrings(lang)

    var reload by remember { mutableIntStateOf(0) }
    var item by remember { mutableStateOf<DailyItem?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(itemId, reload) {
        failed = false
        item = runCatching { api.item(itemId) }.onFailure { println("DailyItem: load failed (${it::class.simpleName})") }.getOrNull()
        if (item == null) failed = true else onTrack("opened", item!!.category, lang)
    }

    // ---------------------------------------------------------------- narration
    var audioUrl by remember { mutableStateOf<String?>(null) }
    var audioKey by remember { mutableStateOf<String?>(null) }
    var audioLoading by remember { mutableStateOf<String?>(null) }
    var audioError by remember { mutableStateOf(false) }
    var playWhenReady by remember { mutableStateOf(false) }
    val player = rememberRhymeAudioPlayer(audioUrl)
    LaunchedEffect(player.isReady, playWhenReady, audioUrl) {
        if (playWhenReady && player.isReady) {
            player.seekTo(0)
            player.play()
            playWhenReady = false
        }
    }
    fun listen(part: String, language: String) {
        val it = item ?: return
        val key = "$part|$language"
        if (audioKey == key && audioUrl != null) {
            if (player.isPlaying) player.pause() else { player.seekTo(0); player.play() }
            return
        }
        if (player.isPlaying) player.pause()
        audioLoading = key
        audioError = false
        scope.launch {
            val a = runCatching { api.audio(it.id, language, part) }.onFailure { println("DailyItem: audio failed (${it::class.simpleName})") }.getOrNull()
            audioLoading = null
            val url = a?.let { r -> ApiConfig.resolveAudioUrl(apiBaseUrl, r.audioUrl) }
            if (url == null) { audioError = true; return@launch }
            audioKey = key
            audioUrl = url
            playWhenReady = true
            onTrack("audio", it.category, language)
        }
    }
    val playingKey = if (player.isPlaying) audioKey else null

    // ---------------------------------------------------------------- progress & favourite
    var completed by remember(item?.id) { mutableStateOf(item?.completed == true) }
    var favorite by remember(item?.id) { mutableStateOf(item?.favorite == true) }
    var celebrate by remember { mutableStateOf(false) }
    var rewardOutcome by remember { mutableStateOf<RewardOutcome?>(null) }
    fun complete(correct: Boolean?, attempts: Int) {
        val it = item ?: return
        val first = !completed
        completed = true
        scope.launch {
            runCatching { api.progress(it.id, DailyProgressRequest(completed = true, correct = correct, attempts = attempts, language = lang, ageBand = band.key)) }
                .onFailure { e -> println("DailyItem: progress failed (${e::class.simpleName})") }
            settings.changed()
        }
        if (first) {
            celebrate = true
            onTrack("completed", it.category, lang)
        }
    }
    /** Shared Tamixa rewards for a solved item: first try 3 stars, second 2, later 1. */
    fun reward(attempts: Int) {
        val it = item ?: return
        val stars = when (attempts) { 1 -> 3; 2 -> 2; else -> 1 }
        scope.launch { rewardOutcome = rewards.reportCompletion(TamixaGames.DAILY_DISCOVERY, "item-${it.id}", stars) }
    }
    fun answerQuiz(correct: Boolean, attempts: Int) {
        val it = item ?: return
        onTrack(if (correct) "answer_correct" else "answer_wrong", it.category, lang)
        if (correct) {
            complete(correct = attempts == 1, attempts = attempts)
            reward(attempts)
        }
    }
    fun revealQuiz() {
        val it = item ?: return
        onTrack("revealed", it.category, lang)
        complete(correct = false, attempts = 3)
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        FantasyBackground(animate = animate, lowEnd = lowEnd)
        Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 16.dp)) {
            TopBar(
                title = item?.let { s.shortCategory(it.category) } ?: s.title(),
                lang = lang,
                favorite = favorite,
                showFavorite = item != null,
                s = s,
                onBack = onBack,
                onLanguage = { settings.setLanguage(it); item?.let { i -> onTrack("language", i.category, it) } },
                onFavorite = {
                    val it = item ?: return@TopBar
                    favorite = !favorite
                    onTrack(if (favorite) "favorite" else "unfavorite", it.category, null)
                    scope.launch { runCatching { api.favorite(it.id, favorite) }.onFailure { favorite = !favorite } }
                },
            )
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                val it = item
                when {
                    failed && it == null -> HubPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.loadFailed(), color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 16.sp), textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Play3DButton(s.retry(), CatcherHeroStyle, { reload++ }, Modifier.width(220.dp))
                        }
                    }
                    it == null -> repeat(4) { HubSkeleton(Modifier.fillMaxWidth().height(90.dp)) }
                    it.category == DailyCategories.THIRUKKURAL -> KuralBody(
                        it, lang, band, s, completed, audioLoading, playingKey, audioError,
                        onListen = ::listen,
                        onDone = { complete(correct = null, attempts = 0) },
                    )
                    it.category == DailyCategories.PROVERB -> ProverbBody(
                        it, lang, band, s, completed, audioLoading, playingKey, audioError, rewardOutcome,
                        onListen = ::listen,
                        onAnswer = ::answerQuiz,
                        onRevealed = ::revealQuiz,
                    )
                    it.category == DailyCategories.RIDDLE -> RiddleBody(
                        it, lang, band, s, completed, audioLoading, playingKey, audioError, rewardOutcome,
                        onListen = ::listen,
                        onHint = { onTrack("hint", it.category, lang) },
                        onAnswer = ::answerQuiz,
                        onRevealed = ::revealQuiz,
                    )
                    it.category == DailyCategories.BRAIN_TEASER -> BrainTeaserBody(
                        it, lang, band, s, completed, audioLoading, playingKey, audioError, rewardOutcome,
                        onListen = ::listen,
                        onHint = { onTrack("hint", it.category, lang) },
                        onAnswer = ::answerQuiz,
                        onRevealed = ::revealQuiz,
                    )
                    it.category == DailyCategories.TONGUE_TWISTER -> TongueTwisterBody(
                        it, lang, band, s, completed, audioLoading, playingKey, audioError,
                        onListen = ::listen,
                        onDone = { complete(correct = null, attempts = 0) },
                    )
                    else -> HubPanel(Modifier.fillMaxWidth()) {
                        Text(s.preparing(), color = TamixaTheme.colors.textPrimary, modifier = Modifier.padding(20.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (celebrate && animate) Confetti(Modifier.fillMaxSize())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    title: String, lang: String, favorite: Boolean, showFavorite: Boolean, s: DailyStrings,
    onBack: () -> Unit, onLanguage: (String) -> Unit, onFavorite: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(onBack, s.back()) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TamixaTheme.colors.iconButtonIcon, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(10.dp))
        Text(
            title, color = TamixaTheme.colors.textOnBackground,
            style = TextStyle(fontFamily = TamixaTheme.fonts.display, fontSize = 18.sp, fontWeight = FontWeight.Bold),
            maxLines = 1, modifier = Modifier.weight(1f).semantics { heading() },
        )
        ThemedChip("த", selected = lang == "ta", onClick = { onLanguage("ta") })
        Spacer(Modifier.width(6.dp))
        ThemedChip("En", selected = lang == "en", onClick = { onLanguage("en") })
        if (showFavorite) {
            Spacer(Modifier.width(8.dp))
            RoundIcon(onFavorite, s.favorite()) {
                Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (favorite) Color(0xFFE11D48) else TamixaTheme.colors.iconButtonIcon, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundIcon(onClick: () -> Unit, description: String, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick, shape = CircleShape, color = TamixaTheme.colors.iconButtonFill,
        border = BorderStroke(if (TamixaTheme.isAncient) 2.dp else 1.dp, TamixaTheme.colors.iconButtonBorder),
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}

/** A titled glass section with one text; hidden when the text is missing. */
@Composable
private fun Section(title: String, text: String?, glow: Color, emphasize: Boolean = false) {
    if (text.isNullOrBlank()) return
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 22.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = glowInk(glow), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold))
            Text(text, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = if (emphasize) 18.sp else 16.sp, lineHeight = if (emphasize) 26.sp else 23.sp, fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal))
        }
    }
}

@Composable
private fun ListenButton(label: String, key: String, loading: String?, playing: String?, s: DailyStrings, style: HubCardStyle, onClick: () -> Unit) {
    val text = when {
        loading == key -> s.audioPreparing()
        playing == key -> "⏸ ${s.stop()}"
        else -> "🔊 $label"
    }
    Play3DButton(text, style, onClick)
}

@Composable
private fun KuralBody(
    item: DailyItem, lang: String, band: DailyAgeBand, s: DailyStrings, completed: Boolean,
    audioLoading: String?, playing: String?, audioError: Boolean,
    onListen: (part: String, language: String) -> Unit, onDone: () -> Unit,
) {
    val k = item.kural
    val glow = DailyStyle.kuralGlow
    val kuralEnglish = if (lang == "en") item.plain("translationEn") else null
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 28.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EmojiBadge("📜", glow, 64)
            if (k != null) {
                Text(s.kuralNumber(k.number), color = glowInk(glow), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                Text(
                    s.chapter(k.chapterNumber, if (lang == "ta") k.chapterNameTa else k.chapterNameEn) + " · " + (if (lang == "ta") k.sectionNameTa else k.sectionNameEn),
                    color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center,
                )
                Box(
                    Modifier.fillMaxWidth()
                        .verseBox(glow)
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                ) {
                    // English mode shows the translation; the verified Tamil couplet stays right below it.
                    Text(
                        kuralEnglish ?: "${k.line1}\n${k.line2}", color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center,
                        style = TextStyle(fontSize = 22.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (kuralEnglish != null) OriginalBlock(s, glow, "${k.line1}\n${k.line2}", item.plain("transliteration"))
                ListenButton(s.listenCouplet(), "couplet|ta", audioLoading, playing, s, kuralButton) { onListen("couplet", "ta") }
            }
            if (audioError) Text(s.audioFailed(), color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp))
        }
    }
    Section(s.meaning(), item.text("meaning", lang), glow, emphasize = true)
    Section("${s.forYourAge()} · ${s.age(band)}", item.text("ageNotes.${band.key}", lang), Color(0xFF93C5FD))
    Section(s.explanation(), item.text("explanation", lang), glow)
    ListenButton(s.listenExplanation(), "explanation|$lang", audioLoading, playing, s, CatcherHeroStyle) { onListen("explanation", lang) }
    Section(s.moral(), item.text("moral", lang), DailyStyle.proverbGlow)
    Section(s.example(), item.text("example", lang), Color(0xFFF9A8D4))
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 22.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🌱 ${s.activity()}", color = glowInk(glow), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
            item.text("activity", lang)?.let { Text(it, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)) }
            if (completed) {
                Text(s.wellDone(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            } else {
                Play3DButton(s.didActivity(), kuralButton, onDone)
            }
        }
    }
    Note(s.kuralNote())
}

@Composable
private fun ProverbBody(
    item: DailyItem, lang: String, band: DailyAgeBand, s: DailyStrings, completed: Boolean,
    audioLoading: String?, playing: String?, audioError: Boolean, rewardOutcome: RewardOutcome?,
    onListen: (part: String, language: String) -> Unit,
    onAnswer: (correct: Boolean, attempts: Int) -> Unit,
    onRevealed: () -> Unit,
) {
    val glow = DailyStyle.proverbGlow
    val p = item.proverb
    val proverbEnglish = if (lang == "en") item.text("literal", "en") else null
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 28.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EmojiBadge("🌳", glow, 64)
            if (p != null) {
                Box(
                    Modifier.fillMaxWidth()
                        .verseBox(glow)
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                ) {
                    Text(
                        proverbEnglish ?: p.text, color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center,
                        style = TextStyle(fontSize = 23.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (proverbEnglish != null) OriginalBlock(s, glow, p.text, item.plain("transliteration"))
                else item.plain("transliteration")?.let { Text(it, color = HubPalette.textSoft, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center) }
                p.note?.let { Text("${s.glossary()}: $it", color = glowInk(glow), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center) }
            }
            ListenButton(s.listen(), "main|$lang", audioLoading, playing, s, proverbButton) { onListen("main", lang) }
            if (audioError) Text(s.audioFailed(), color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp))
        }
    }
    Section(s.meaning(), item.text("meaning", lang), glow, emphasize = true)
    Section("${s.forYourAge()} · ${s.age(band)}", item.text("ageNotes.${band.key}", lang), Color(0xFF93C5FD))
    if (lang != "en") Section(s.literal(), item.text("literal", lang), Color(0xFFC4B5FD))
    Section(s.englishEquivalent(), item.plain("englishEquivalent"), Color(0xFF93C5FD))
    Section(s.moral(), item.text("moral", lang), DailyStyle.kuralGlow)
    Section(s.example(), item.text("example", lang), Color(0xFFF9A8D4))
    Section(s.culturalContext(), item.text("culturalContext", lang), Color(0xFFFDBA74))
    item.choice("quiz", lang)?.let { QuizPanel(it, item.id, s, glow, completed, rewardOutcome, onAnswer, onRevealed) }
    Note(s.proverbNote(p?.source ?: ""))
}

/** English mode: the original Tamil text (and its romanised form) under the English translation. */
@Composable
private fun OriginalBlock(s: DailyStrings, glow: Color, tamil: String, transliteration: String?) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(s.originalTamil(), color = glowInk(glow), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold))
        Text(tamil, color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center, style = TextStyle(fontSize = 17.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold))
        transliteration?.let { Text(it, color = HubPalette.textSoft, style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), textAlign = TextAlign.Center) }
    }
}

/** The item's main text in a large glowing card, with a Listen button for the "main" narration. */
@Composable
private fun HeroCard(
    emoji: String, text: String?, glow: Color, lang: String, s: DailyStrings, style: HubCardStyle,
    audioLoading: String?, playing: String?, audioError: Boolean, onListen: (part: String, language: String) -> Unit,
    below: @Composable () -> Unit = {},
) {
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 28.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EmojiBadge(emoji, glow, 64)
            if (!text.isNullOrBlank()) {
                Box(
                    Modifier.fillMaxWidth()
                        .verseBox(glow)
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                ) {
                    Text(text, color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center, style = TextStyle(fontSize = 21.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.fillMaxWidth())
                }
            }
            below()
            ListenButton(s.listen(), "main|$lang", audioLoading, playing, s, style) { onListen("main", lang) }
            if (audioError) Text(s.audioFailed(), color = HubPalette.textSoft, style = TextStyle(fontSize = 13.sp))
        }
    }
}

/** A hint kept hidden until the child asks for it. */
@Composable
private fun HintPanel(itemId: Long, hint: String?, s: DailyStrings, glow: Color, onHint: () -> Unit) {
    if (hint.isNullOrBlank()) return
    var shown by remember(itemId) { mutableStateOf(false) }
    if (shown) Section("💡 ${s.hint()}", hint, glow)
    else Play3DButton(s.showHint(), CatcherHeroStyle, { shown = true; onHint() })
}

/**
 * The child types an answer first; the answer and explanation appear only after a correct guess, or when they ask to
 * see it after at least one try. Re-opening a finished riddle starts from the question again.
 */
@Composable
private fun RiddleBody(
    item: DailyItem, lang: String, band: DailyAgeBand, s: DailyStrings, completed: Boolean,
    audioLoading: String?, playing: String?, audioError: Boolean, rewardOutcome: RewardOutcome?,
    onListen: (part: String, language: String) -> Unit,
    onHint: () -> Unit,
    onAnswer: (correct: Boolean, attempts: Int) -> Unit,
    onRevealed: () -> Unit,
) {
    val glow = DailyStyle.riddleGlow
    var input by remember(item.id) { mutableStateOf("") }
    var attempts by remember(item.id) { mutableIntStateOf(0) }
    var solved by remember(item.id) { mutableStateOf(false) }
    var revealed by remember(item.id) { mutableStateOf(false) }
    var lastWrong by remember(item.id) { mutableStateOf(false) }
    val accepted = remember(item.id) { item.acceptedAnswers() }
    val finished = solved || revealed
    HeroCard("❓", item.text("question", lang), glow, lang, s, riddleButton, audioLoading, playing, audioError, onListen) {
        if (!finished) Text(s.riddleThink(), color = glowInk(glow), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold))
    }
    if (!finished) HintPanel(item.id, item.text("hint", lang), s, glow, onHint)
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 22.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!finished) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(60); lastWrong = false },
                    singleLine = true,
                    placeholder = { Text(s.typeAnswer(), color = TamixaTheme.colors.inputLabel) },
                    textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TamixaTheme.colors.inputText),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TamixaTheme.colors.brand, unfocusedBorderColor = TamixaTheme.colors.inputBorder,
                        cursorColor = TamixaTheme.colors.brand, focusedTextColor = TamixaTheme.colors.inputText, unfocusedTextColor = TamixaTheme.colors.inputText,
                        focusedContainerColor = TamixaTheme.colors.inputFill, unfocusedContainerColor = TamixaTheme.colors.inputFill,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (lastWrong) Text(s.notQuite(), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Play3DButton(s.check(), riddleButton, {
                    if (input.isBlank()) return@Play3DButton
                    attempts++
                    val correct = DailyAnswer.matches(input, accepted)
                    if (correct) solved = true else lastWrong = true
                    onAnswer(correct, attempts)
                })
                // The answer can be revealed only after the child has tried at least once.
                if (attempts >= 1) Play3DButton(s.showAnswer(), CatcherHeroStyle, { revealed = true; onRevealed() })
                if (completed && attempts == 0) Text(s.done(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 13.sp))
            } else {
                if (input.isNotBlank()) Text(s.yourAnswer(input.trim()), color = HubPalette.textSoft, style = TextStyle(fontSize = 15.sp))
                if (solved) {
                    Text(s.correct(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    RewardEarnedPanel(rewardOutcome)
                } else {
                    Text(s.riddleWellDone(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
    }
    if (finished) {
        Section(s.answer(), item.text("answer", lang), DailyStyle.done, emphasize = true)
        Section(s.whyAnswer(), item.text("explanation", lang), glow)
        Section("${s.forYourAge()} · ${s.age(band)}", item.text("ageNotes.${band.key}", lang), Color(0xFF93C5FD))
    }
    Note(s.aiNote())
}

@Composable
private fun BrainTeaserBody(
    item: DailyItem, lang: String, band: DailyAgeBand, s: DailyStrings, completed: Boolean,
    audioLoading: String?, playing: String?, audioError: Boolean, rewardOutcome: RewardOutcome?,
    onListen: (part: String, language: String) -> Unit,
    onHint: () -> Unit,
    onAnswer: (correct: Boolean, attempts: Int) -> Unit,
    onRevealed: () -> Unit,
) {
    val glow = DailyStyle.teaserGlow
    // Steps (which give the answer away) appear only after this visit's correct answer or "show the answer".
    var finished by remember(item.id) { mutableStateOf(false) }
    HeroCard(item.plain("emoji") ?: "🧠", item.text("title", lang), glow, lang, s, teaserButton, audioLoading, playing, audioError, onListen)
    if (!finished) HintPanel(item.id, item.text("hint", lang), s, glow, onHint)
    item.choice("", lang)?.let {
        QuizPanel(
            it, item.id, s, glow, completed, rewardOutcome,
            onAnswer = { correct, attempts -> if (correct) finished = true; onAnswer(correct, attempts) },
            onRevealed = { finished = true; onRevealed() },
            buttonStyle = teaserButton,
            title = "🧠 ${s.category(DailyCategories.BRAIN_TEASER)}",
        )
    }
    if (finished) {
        val steps = item.texts("steps", lang)
        if (steps.isNotEmpty()) Section(s.howToSolve(), steps.mapIndexed { i, step -> "${i + 1}. $step" }.joinToString("\n"), glow)
        Section("${s.forYourAge()} · ${s.age(band)}", item.text("ageNotes.${band.key}", lang), Color(0xFF93C5FD))
    }
    Note(s.aiNote())
}

@Composable
private fun TongueTwisterBody(
    item: DailyItem, lang: String, band: DailyAgeBand, s: DailyStrings, completed: Boolean,
    audioLoading: String?, playing: String?, audioError: Boolean,
    onListen: (part: String, language: String) -> Unit, onDone: () -> Unit,
) {
    val glow = DailyStyle.twisterGlow
    HeroCard("👅", item.text("twister", lang), glow, lang, s, twisterButton, audioLoading, playing, audioError, onListen) {
        Text(s.practiceSteps(), color = glowInk(glow), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
    }
    Section(s.pronunciation(), item.text("pronunciation", lang), glow)
    Section("${s.forYourAge()} · ${s.age(band)}", item.text("ageNotes.${band.key}", lang), Color(0xFF93C5FD))
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 22.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🎯 ${s.practice()}", color = glowInk(glow), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
            item.text("practice", lang)?.let { Text(it, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)) }
            if (completed) {
                Text(s.twisterWellDone(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            } else {
                Play3DButton(s.saidIt(), twisterButton, onDone)
            }
        }
    }
    Note(s.aiNote())
}

@Composable
private fun QuizPanel(
    choice: com.tamixa.domain.DailyChoice,
    itemId: Long,
    s: DailyStrings,
    glow: Color,
    alreadyDone: Boolean,
    rewardOutcome: RewardOutcome?,
    onAnswer: (correct: Boolean, attempts: Int) -> Unit,
    onRevealed: () -> Unit,
    buttonStyle: HubCardStyle = proverbButton,
    title: String = "❓ ${s.quiz()}",
) {
    var picked by remember(itemId) { mutableStateOf<Int?>(null) }
    var attempts by remember(itemId) { mutableIntStateOf(0) }
    var solved by remember(itemId) { mutableStateOf(false) }
    var revealed by remember(itemId) { mutableStateOf(false) }
    var lastWrong by remember(itemId) { mutableStateOf(false) }
    HubPanel(Modifier.fillMaxWidth(), glow = glow, corner = 24.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = glowInk(glow), style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
            Text(choice.question, color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold))
            choice.options.forEachIndexed { i, option ->
                val isAnswer = (solved || revealed) && i == choice.correctIndex
                OptionRow(option, selected = picked == i, highlight = isAnswer, enabled = !solved && !revealed) { picked = i; lastWrong = false }
            }
            when {
                solved -> {
                    Text(s.correct(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    RewardEarnedPanel(rewardOutcome)
                }
                revealed -> Text(s.answerWas(choice.options[choice.correctIndex]), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold))
                else -> {
                    if (lastWrong) Text(s.tryAgain(), color = TamixaTheme.colors.textHighlight, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Play3DButton(s.check(), buttonStyle, {
                        val choiceIndex = picked ?: return@Play3DButton
                        attempts++
                        val correct = choiceIndex == choice.correctIndex
                        if (correct) solved = true else lastWrong = true
                        onAnswer(correct, attempts)
                    })
                    if (attempts >= 2) Play3DButton(s.showAnswer(), CatcherHeroStyle, { revealed = true; onRevealed() })
                }
            }
            if (alreadyDone && !solved && !revealed && attempts == 0) Text(s.done(), color = TamixaTheme.colors.success, style = TextStyle(fontSize = 13.sp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionRow(text: String, selected: Boolean, highlight: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = TamixaTheme.colors
    val border = when {
        highlight -> c.success
        selected -> c.brand
        else -> c.panelBorder
    }
    Surface(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(16.dp),
        color = if (highlight) c.success.copy(alpha = 0.14f) else if (selected) c.brandSoft else c.panelFill,
        border = BorderStroke(if (selected || highlight) 2.dp else 1.dp, border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            (if (highlight) "✓ " else if (selected) "● " else "○ ") + text,
            color = TamixaTheme.colors.textPrimary, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = TamixaTheme.colors.textOnBackgroundSoft, style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
}

/**
 * Readable ink for a category glow on a light card: a deeper shade of the glow (Modern) or the heritage
 * highlight / success colour (Ancient).
 */
@Composable
private fun glowInk(glow: Color): Color {
    val c = TamixaTheme.colors
    if (glow == DailyStyle.done) return c.success
    if (TamixaTheme.isAncient) return c.textHighlight
    return when (glow) {
        DailyStyle.kuralGlow -> Color(0xFFB45309)
        DailyStyle.proverbGlow -> Color(0xFF047857)
        DailyStyle.riddleGlow, Color(0xFF93C5FD) -> Color(0xFF1D4ED8)
        DailyStyle.teaserGlow -> Color(0xFF7E22CE)
        DailyStyle.twisterGlow, Color(0xFFF9A8D4) -> Color(0xFFBE185D)
        Color(0xFFC4B5FD) -> Color(0xFF6D28D9)
        Color(0xFFFDBA74) -> Color(0xFFC2410C)
        else -> c.textHighlight
    }
}

/** The verse / main-text box inside a card: soft glow tint (Modern) or a gold-rimmed parchment panel (Ancient). */
@Composable
private fun Modifier.verseBox(glow: Color): Modifier {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(20.dp)
    return if (TamixaTheme.isAncient) {
        this.background(Brush.verticalGradient(listOf(c.cardFillStrong, c.panelFill)), shape).border(2.dp, c.panelBorder, shape).heritageCorners()
    } else {
        this.background(Brush.verticalGradient(listOf(glow.copy(alpha = 0.2f), glow.copy(alpha = 0.06f))), shape)
    }
}
