package com.tamixa.ui.screen.daily

import androidx.compose.animation.core.animateFloat
import com.tamixa.ui.components.PastelChip
import com.tamixa.ui.components.pastelCard
import com.tamixa.ui.theme.TamixaPastel
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.AgeBand
import com.tamixa.domain.DailyAgeBand
import com.tamixa.domain.DailyCategories
import com.tamixa.domain.DailyItem
import com.tamixa.domain.DailyPackage
import com.tamixa.network.DailyContentApi
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.HubPalette
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.catcher.CatcherHeroStyle
import com.tamixa.ui.screen.rhyme.catcher.GlassChip
import com.tamixa.ui.screen.rhyme.catcher.GlassPanel
import com.tamixa.ui.screen.rhyme.catcher.Skeleton
import com.tamixa.ui.strings.DailyStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The Today screen's Tamil / English switch and age band, shared with the item screens (in memory for the session).
 * [version] changes when an item is completed so the dashboard refreshes its progress.
 */
class DailyDiscoverySettings {
    private val _language = MutableStateFlow<String?>(null)
    val language: StateFlow<String?> = _language.asStateFlow()
    private val _ageBand = MutableStateFlow<DailyAgeBand?>(null)
    val ageBand: StateFlow<DailyAgeBand?> = _ageBand.asStateFlow()
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    fun setLanguage(lang: String) { _language.value = if (lang == "ta") "ta" else "en" }
    fun setAgeBand(band: DailyAgeBand) { _ageBand.value = band }
    fun changed() { _version.value++ }

    companion object {
        /** Content is Tamil or English: Tamil for Tamil app language, English otherwise. */
        fun defaultLanguage(appLanguage: String) = if (appLanguage == "ta") "ta" else "en"
    }
}

internal object DailyStyle {
    val kuralGlow = Color(0xFFFBBF24)
    val proverbGlow = Color(0xFF34D399)
    val riddleGlow = Color(0xFF60A5FA)
    val teaserGlow = Color(0xFFC084FC)
    val twisterGlow = Color(0xFFF472B6)
    val done = Color(0xFF86EFAC)

    fun glow(category: String) = when (category) {
        DailyCategories.THIRUKKURAL -> kuralGlow
        DailyCategories.PROVERB -> proverbGlow
        DailyCategories.RIDDLE -> riddleGlow
        DailyCategories.BRAIN_TEASER -> teaserGlow
        DailyCategories.TONGUE_TWISTER -> twisterGlow
        else -> HubPalette.glowPurple
    }

    fun emoji(category: String) = when (category) {
        DailyCategories.THIRUKKURAL -> "📜"
        DailyCategories.PROVERB -> "🌳"
        DailyCategories.RIDDLE -> "❓"
        DailyCategories.TONGUE_TWISTER -> "👅"
        DailyCategories.WORD_OF_THE_DAY -> "🔤"
        DailyCategories.AFFIRMATION -> "💖"
        DailyCategories.BRAIN_TEASER -> "🧠"
        else -> "✨"
    }

    private val MONTHS_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val MONTHS_TA = listOf("ஜனவரி", "பிப்ரவரி", "மார்ச்", "ஏப்ரல்", "மே", "ஜூன்", "ஜூலை", "ஆகஸ்ட்", "செப்டம்பர்", "அக்டோபர்", "நவம்பர்", "டிசம்பர்")

    /** "2026-11-05" → "5 November 2026" / "5 நவம்பர் 2026". */
    fun date(iso: String, lang: String): String {
        val p = iso.split('-')
        val m = p.getOrNull(1)?.toIntOrNull() ?: return iso
        val d = p.getOrNull(2)?.toIntOrNull() ?: return iso
        return "$d ${(if (lang == "ta") MONTHS_TA else MONTHS_EN).getOrElse(m - 1) { "" }} ${p[0]}"
    }
}

/**
 * Fun & Learn → Today (Daily Discovery): today's date, progress and streak, the Tamil / English and age switches, the
 * Thirukkural of the day, and a card per enabled category. Content is generated once a day on the server; this screen
 * only reads it. Children never have to finish everything.
 */
@Composable
fun DailyDiscoveryContent(
    api: DailyContentApi,
    settings: DailyDiscoverySettings,
    appLanguage: String,
    storyAgeBand: AgeBand?,
    onOpenItem: (Long) -> Unit,
    onTrack: (action: String, category: String, language: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val langSetting by settings.language.collectAsState()
    val bandSetting by settings.ageBand.collectAsState()
    val version by settings.version.collectAsState()
    val lang = langSetting ?: DailyDiscoverySettings.defaultLanguage(appLanguage)
    val band = bandSetting ?: DailyAgeBand.fromStoryBand(storyAgeBand)
    val s = DailyStrings(lang)

    var reload by remember { mutableIntStateOf(0) }
    var pkg by remember { mutableStateOf<DailyPackage?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(reload, version) {
        failed = false
        pkg = runCatching { api.today() }
            .onFailure { println("DailyDiscovery: load failed (${it::class.simpleName})") }
            .getOrNull()
        if (pkg == null) failed = true
    }

    Column(modifier.widthIn(max = 600.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val p = pkg
        Header(p, s, lang)
        Controls(lang, band, s, onLanguage = {
            settings.setLanguage(it)
            onTrack("language", "ALL_ITEMS", it)
        }, onBand = { settings.setAgeBand(it) })
        when {
            failed && p == null -> LightPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.loadFailed(), color = TamixaPastel.ink, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Play3DButton(s.retry(), CatcherHeroStyle, { reload++ }, Modifier.width(220.dp))
                }
            }
            p == null -> repeat(3) { LightSkeleton(Modifier.fillMaxWidth().height(if (it == 0) 180.dp else 110.dp)) }
            p.items.isEmpty() -> LightPanel(Modifier.fillMaxWidth()) {
                Text(s.preparing(), color = TamixaPastel.ink, style = TextStyle(fontSize = 16.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(20.dp))
            }
            else -> {
                p.items.firstOrNull { it.category == DailyCategories.THIRUKKURAL }?.let { KuralHero(it, s, lang) { onOpenItem(it.id) } }
                p.items.filter { it.category != DailyCategories.THIRUKKURAL }.forEach { item ->
                    CategoryCard(item, s, lang) { onOpenItem(item.id) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Darker shade of each category glow, readable as text on the light cards. */
private fun inkFor(category: String): Color = when (category) {
    DailyCategories.THIRUKKURAL -> Color(0xFFB45309)
    DailyCategories.PROVERB -> Color(0xFF047857)
    DailyCategories.RIDDLE -> Color(0xFF1D4ED8)
    DailyCategories.BRAIN_TEASER -> Color(0xFF7E22CE)
    DailyCategories.TONGUE_TWISTER -> Color(0xFFBE185D)
    else -> TamixaPastel.violetDeep
}

/** Frosted white card with a soft accent rim (Pastel Sky version of the old glass panel). */
@Composable
private fun LightPanel(
    modifier: Modifier = Modifier,
    accent: Color = TamixaPastel.violet,
    corner: androidx.compose.ui.unit.Dp = 24.dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .pastelCard(shape)
            .border(2.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), Color.White, accent.copy(alpha = 0.45f))), shape),
        content = content,
    )
}

@Composable
private fun LightSkeleton(modifier: Modifier) {
    val a by androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton").animateFloat(
        0.35f, 0.7f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(800),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    Box(modifier.background(Color.White.copy(alpha = a), RoundedCornerShape(24.dp)))
}

@Composable
private fun Header(p: DailyPackage?, s: DailyStrings, lang: String) {
    LightPanel(Modifier.fillMaxWidth(), accent = DailyStyle.kuralGlow, corner = 26.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✨", fontSize = 28.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.title(), color = TamixaPastel.ink, style = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.semantics { heading() })
                    if (p != null) Text(DailyStyle.date(p.date, lang), color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 14.sp))
                }
            }
            if (p != null && p.total > 0) {
                // The streak sits beside the progress so the title keeps the full width (long Tamil titles).
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.progress(p.completed, p.total), color = TamixaPastel.ink, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    if (p.streakDays > 0) PastelChip(s.streak(p.streakDays))
                }
                GlowProgressBar(p.completed / p.total.toFloat(), listOf(Color(0xFFFDE68A), DailyStyle.kuralGlow), DailyStyle.kuralGlow)
            }
        }
    }
}

@Composable
private fun Controls(lang: String, band: DailyAgeBand, s: DailyStrings, onLanguage: (String) -> Unit, onBand: (DailyAgeBand) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.languageLabel(), color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold))
            PastelChip("தமிழ்", selected = lang == "ta", onClick = { onLanguage("ta") })
            PastelChip("English", selected = lang == "en", onClick = { onLanguage("en") })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.ageLabel(), color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold))
            DailyAgeBand.entries.forEach { b -> PastelChip(s.age(b), selected = b == band, onClick = { onBand(b) }) }
        }
    }
}

@Composable
private fun StatusChip(item: DailyItem, s: DailyStrings) {
    Text(
        if (item.completed) s.done() else s.notDone(),
        color = if (item.completed) Color(0xFF15803D) else TamixaPastel.inkSoft,
        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
    )
}

/** The Thirukkural of the day, shown first with its verified couplet. */
@Composable
private fun KuralHero(item: DailyItem, s: DailyStrings, lang: String, onOpen: () -> Unit) {
    val k = item.kural
    val accentInk = inkFor(item.category)
    LightPanel(Modifier.fillMaxWidth().clickable(onClick = onOpen).semantics { contentDescription = s.category(item.category) }, accent = DailyStyle.kuralGlow, corner = 28.dp) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(DailyStyle.emoji(item.category), DailyStyle.kuralGlow)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.category(item.category), color = TamixaPastel.ink, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold))
                    if (k != null) Text(
                        "${s.kuralNumber(k.number)} · ${if (lang == "ta") k.chapterNameTa else k.chapterNameEn}",
                        color = accentInk, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    )
                    // Under the title (not beside it) so long Tamil titles keep the full width.
                    StatusChip(item, s)
                }
            }
            if (k != null) {
                val english = if (lang == "en") item.plain("translationEn") else null
                Box(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFFFFF4D6), Color(0xFFFFE9B8))), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        english ?: "${k.line1}\n${k.line2}",
                        color = TamixaPastel.ink,
                        style = TextStyle(fontSize = 19.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (english != null) Text(
                    "${k.line1}\n${k.line2}", color = TamixaPastel.inkSoft, textAlign = TextAlign.Center,
                    style = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.fillMaxWidth(),
                )
            }
            item.text("meaning", lang)?.let { Text(it, color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp), maxLines = 3) }
            if (item.fromEarlierDay) Text(s.fromEarlierDay(), color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 12.sp))
            Play3DButton(s.open(), kuralButton, onOpen)
        }
    }
}

@Composable
private fun CategoryCard(item: DailyItem, s: DailyStrings, lang: String, onOpen: () -> Unit) {
    val glow = DailyStyle.glow(item.category)
    val preview = when (item.category) {
        DailyCategories.PROVERB -> item.proverb?.text
        DailyCategories.RIDDLE, DailyCategories.BRAIN_TEASER -> item.text("question", lang) ?: item.text("title", lang)
        DailyCategories.TONGUE_TWISTER -> item.text("twister", lang) ?: item.text("title", lang)
        else -> item.text("title", lang)
    }
    LightPanel(Modifier.fillMaxWidth().clickable(onClick = onOpen).semantics { contentDescription = s.category(item.category) }, accent = glow, corner = 24.dp) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(DailyStyle.emoji(item.category), glow)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.category(item.category), color = TamixaPastel.ink, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold))
                preview?.let { Text(it, color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), maxLines = 2) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(item, s)
                    if (item.fromEarlierDay) Text(s.fromEarlierDay(), color = TamixaPastel.inkSoft, style = TextStyle(fontSize = 12.sp))
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("›", color = inkFor(item.category), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun EmojiBadge(emoji: String, glow: Color, size: Int = 52) {
    Box(
        Modifier.size(size.dp).background(Brush.radialGradient(listOf(glow.copy(alpha = 0.55f), glow.copy(alpha = 0.12f))), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = (size * 0.48f).sp) }
}

internal val kuralButton = CatcherHeroStyle.copy(
    glow = DailyStyle.kuralGlow,
    button = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)),
    buttonDepth = Color(0xFF78350F),
    accentText = Color(0xFFFDE68A),
)

internal val riddleButton = CatcherHeroStyle.copy(
    glow = DailyStyle.riddleGlow,
    button = listOf(Color(0xFFBFDBFE), Color(0xFF3B82F6), Color(0xFF1D4ED8)),
    buttonDepth = Color(0xFF1E3A8A),
    accentText = Color(0xFFBFDBFE),
)

internal val teaserButton = CatcherHeroStyle.copy(
    glow = DailyStyle.teaserGlow,
    button = listOf(Color(0xFFE9D5FF), Color(0xFFA855F7), Color(0xFF7E22CE)),
    buttonDepth = Color(0xFF581C87),
    accentText = Color(0xFFE9D5FF),
)

internal val twisterButton = CatcherHeroStyle.copy(
    glow = DailyStyle.twisterGlow,
    button = listOf(Color(0xFFFBCFE8), Color(0xFFEC4899), Color(0xFFBE185D)),
    buttonDepth = Color(0xFF831843),
    accentText = Color(0xFFFBCFE8),
)

internal val proverbButton = CatcherHeroStyle.copy(
    glow = DailyStyle.proverbGlow,
    button = listOf(Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF047857)),
    buttonDepth = Color(0xFF064E3B),
    accentText = Color(0xFFA7F3D0),
)
