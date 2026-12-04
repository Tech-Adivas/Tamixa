package com.tamixa.ui.edu.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

/**
 * Library / everyday-information games: search a catalogue, find a place on a floor plan, pick a date on a calendar.
 * Spec: docs/specs/interactive-activities.md. Each shows its [hint] after [HINT_AFTER_TRIES] wrong tries.
 */
internal val libraryGames: List<ActivityGame> = listOf(CatalogueSearchGame, FloorPlanGame, CalendarDateGame)

private const val HINT_AFTER_TRIES = 2
private val Wrong = Color(0x33E5533D)
private val Gold = Color(0xFFF5C24C)

// ---------------------------------------------------------------- catalogue_search

/** One record of a (pretend) library catalogue. [keywords] also match a search (any language). */
@Serializable
data class CatalogueRecord(
    val id: String,
    val title: String,
    val author: String = "",
    val callNumber: String = "",
    val shelf: String = "",
    val status: String = "",
    val keywords: List<String> = emptyList(),
    val correct: Boolean = false,
)

/**
 * A working catalogue search: the child types a word (or taps a [suggestions] chip), matching [records] appear, and
 * the child picks the [CatalogueRecord.correct] one.
 */
@Serializable
data class CatalogueSearchConfig(
    val question: String = "",
    val placeholder: String = "",
    val suggestions: List<String> = emptyList(),
    val records: List<CatalogueRecord> = emptyList(),
    val emptyText: String = "",
    val noMatchText: String = "",
    val hint: String = "",
) {
    fun problems(): List<String> = buildList {
        if (records.size < 2) add("needs at least 2 catalogue records")
        if (records.none { it.correct }) add("mark the right book")
        if (records.any { it.title.isBlank() }) add("every record needs a title")
    }
}

/** Records matching [query]: every word of 2+ letters appears in the title, author, call number, shelf or keywords. */
internal fun searchCatalogue(records: List<CatalogueRecord>, query: String): List<CatalogueRecord> {
    val words = query.lowercase().split(' ', ',', '-').map { it.trim() }.filter { it.length >= 2 }
    if (words.isEmpty()) return emptyList()
    return records.filter { r ->
        val haystack = (listOf(r.title, r.author, r.callNumber, r.shelf) + r.keywords).joinToString(" ").lowercase()
        words.all { it in haystack }
    }
}

internal object CatalogueSearchGame : ActivityGame {
    override val type = StoryActivityType.CATALOGUE_SEARCH
    override fun isPlayable(activity: StoryActivity) = activity.configAs(CatalogueSearchConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.catalogueSearch()

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(CatalogueSearchConfig.serializer()) } ?: return
        var query by remember(activity) { mutableStateOf("") }
        var solved by remember(activity) { mutableStateOf<String?>(null) }
        var wrong by remember(activity) { mutableStateOf(setOf<String>()) }
        var tries by remember(activity) { mutableIntStateOf(0) }
        val results = remember(query, config) { searchCatalogue(config.records, query) }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (config.question.isNotBlank()) Title(config.question)
            OutlinedTextField(
                value = query,
                onValueChange = { if (solved == null) query = it.take(40) },
                singleLine = true,
                placeholder = { Text(config.placeholder.ifBlank { "🔍" }, color = Color.White.copy(alpha = 0.6f)) },
                leadingIcon = { Text("🔍", fontSize = 20.sp) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = Gold, unfocusedBorderColor = Color.White.copy(alpha = 0.5f), cursorColor = Gold,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (config.suggestions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    config.suggestions.forEach { s ->
                        Surface(
                            onClick = { if (solved == null) query = s },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        ) { Text(s, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) }
                    }
                }
            }
            when {
                query.trim().length < 2 -> Note(config.emptyText)
                results.isEmpty() -> Note(config.noMatchText)
            }
            results.forEachIndexed { index, r ->
                key(query, r.id) {
                    var shown by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { delay(60L * index); shown = true }
                    AnimatedVisibility(shown, enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { it / 3 }) {
                        RecordCard(r, solved == r.id, r.id in wrong) {
                            if (solved != null) return@RecordCard false
                            if (r.correct) { solved = r.id; callbacks.onSolved(null); true }
                            else { wrong = wrong + r.id; tries++; callbacks.onWrongTry(); false }
                        }
                    }
                }
            }
            if (tries >= HINT_AFTER_TRIES && solved == null) HintText(config.hint)
        }
    }
}

@Composable
private fun RecordCard(r: CatalogueRecord, solved: Boolean, wasWrong: Boolean, onPick: () -> Boolean) {
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Surface(
        onClick = { if (!onPick()) scope.launch { shakeOnce(shake) } },
        shape = RoundedCornerShape(16.dp),
        color = when { solved -> TamixaColors.mintGreen.copy(alpha = 0.4f); wasWrong -> Wrong; else -> Color.White.copy(alpha = 0.12f) },
        border = BorderStroke(2.dp, if (solved) TamixaColors.mintGreen else Color.White.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value },
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("📘", fontSize = 30.sp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                if (r.author.isNotBlank()) Text(r.author, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                val place = listOf(r.callNumber, r.shelf).filter { it.isNotBlank() }.joinToString("  ·  ")
                if (place.isNotBlank()) Text(place, color = Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            if (r.status.isNotBlank()) {
                Text(
                    r.status, color = Color.White, fontSize = 12.sp,
                    modifier = Modifier.background(TamixaColors.mintGreen.copy(alpha = 0.35f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- floor_plan

/** One area of the floor plan, as fractions (0..1) of the plan's width/height. */
@Serializable
data class FloorZone(
    val id: String,
    val label: String,
    val emoji: String = "",
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val color: String = "",
)

/**
 * A room seen from above with labelled areas; the child taps the [answerId] area. A marker ([walkerEmoji]) walks from
 * [startX],[startY] to the right area once found.
 */
@Serializable
data class FloorPlanConfig(
    val question: String = "",
    val zones: List<FloorZone> = emptyList(),
    val answerId: String = "",
    val walkerEmoji: String = "🧒",
    val startX: Float = 0.5f,
    val startY: Float = 0.95f,
    val aspect: Float = 1f,
    val hint: String = "",
) {
    fun problems(): List<String> = buildList {
        if (zones.size < 2) add("needs at least 2 areas")
        if (zones.none { it.id == answerId }) add("the right area is not one of the areas")
        if (zones.any { it.w <= 0f || it.h <= 0f || it.x !in 0f..1f || it.y !in 0f..1f }) add("an area is outside the plan")
    }
}

internal object FloorPlanGame : ActivityGame {
    override val type = StoryActivityType.FLOOR_PLAN
    override fun isPlayable(activity: StoryActivity) = activity.configAs(FloorPlanConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.floorPlan()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(FloorPlanConfig.serializer()) } ?: return
        var solved by remember(activity) { mutableStateOf(false) }
        var wrong by remember(activity) { mutableStateOf(setOf<String>()) }
        var tries by remember(activity) { mutableIntStateOf(0) }
        val target = config.zones.first { it.id == config.answerId }
        val walker by animateOffsetAsState(
            targetValue = if (solved) Offset(target.x + target.w / 2f, target.y + target.h / 2f) else Offset(config.startX, config.startY),
            animationSpec = tween(900),
            label = "floorWalker",
        )
        LaunchedEffect(solved) { if (solved) { delay(1100); callbacks.onSolved(null) } }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (config.question.isNotBlank()) Title(config.question)
            BoxWithConstraints(
                Modifier.fillMaxWidth().aspectRatio(config.aspect.coerceIn(0.5f, 2f))
                    .background(Color(0xFF6B4A2F), RoundedCornerShape(18.dp))
                    .border(3.dp, Color(0xFF3E2A1A), RoundedCornerShape(18.dp)),
            ) {
                val pw = maxWidth
                val ph = maxHeight
                config.zones.forEach { z ->
                    key(z.id) {
                        val shake = remember { Animatable(0f) }
                        val scope = rememberCoroutineScope()
                        val isAnswer = solved && z.id == config.answerId
                        val glow = if (isAnswer) pulse() else 0f
                        Surface(
                            onClick = {
                                if (solved) return@Surface
                                if (z.id == config.answerId) solved = true
                                else { wrong = wrong + z.id; tries++; callbacks.onWrongTry(); scope.launch { shakeOnce(shake) } }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = when { isAnswer -> TamixaColors.mintGreen.copy(alpha = 0.55f + 0.25f * glow); z.id in wrong -> Wrong; else -> zoneColor(z.color) },
                            border = BorderStroke(if (isAnswer) 3.dp else 1.5.dp, if (isAnswer) TamixaColors.mintGreen else Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .offset(x = pw * z.x, y = ph * z.y)
                                .size(width = pw * z.w, height = ph * z.h)
                                .graphicsLayer { translationX = shake.value },
                        ) {
                            Column(Modifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                if (z.emoji.isNotBlank()) Text(z.emoji, fontSize = 20.sp)
                                Text(z.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 15.sp)
                            }
                        }
                    }
                }
                Text(
                    config.walkerEmoji, fontSize = 26.sp,
                    modifier = Modifier.offset(x = pw * walker.x - 14.dp, y = ph * walker.y - 18.dp),
                )
            }
            if (tries >= HINT_AFTER_TRIES && !solved) HintText(config.hint)
        }
    }
}

private fun zoneColor(hex: String): Color =
    hex.removePrefix("#").takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color(0xFF000000 or it) }?.copy(alpha = 0.85f)
        ?: Color(0xFF2E4A6B).copy(alpha = 0.85f)

// ---------------------------------------------------------------- calendar_date

/**
 * One month of a calendar; [markedDay] (e.g. the borrow date) is shown, the child taps [answerDay]. On the right day
 * [explanation] is shown before the activity ends. The dates are the story's, never the phone's.
 */
@Serializable
data class CalendarDateConfig(
    val question: String = "",
    val year: Int = 0,
    val month: Int = 0,
    val monthLabel: String = "",
    val markedDay: Int = 0,
    val markedEmoji: String = "📘",
    val answerDay: Int = 0,
    val explanation: String = "",
    /** Short weekday names from Sunday. */
    val weekdays: List<String> = listOf("ஞா", "தி", "செ", "பு", "வி", "வெ", "ச"),
    val hint: String = "",
) {
    fun problems(): List<String> = buildList {
        if (year !in 1900..2100 || month !in 1..12) add("year/month are not a real month")
        else if (answerDay !in 1..daysInMonth(year, month)) add("the right day is not in the month")
        if (weekdays.size != 7) add("needs 7 weekday names")
    }
}

internal fun daysInMonth(year: Int, month: Int): Int =
    LocalDate(year, month, 1).plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).dayOfMonth

/** Empty cells before day 1 in a week that starts on Sunday. */
internal fun leadingBlanks(year: Int, month: Int): Int = LocalDate(year, month, 1).dayOfWeek.isoDayNumber % 7

internal object CalendarDateGame : ActivityGame {
    override val type = StoryActivityType.CALENDAR_DATE
    override fun isPlayable(activity: StoryActivity) = activity.configAs(CalendarDateConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.calendarDate()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(CalendarDateConfig.serializer()) } ?: return
        var solved by remember(activity) { mutableStateOf(false) }
        var wrong by remember(activity) { mutableStateOf(setOf<Int>()) }
        var tries by remember(activity) { mutableIntStateOf(0) }
        val blanks = remember(config) { leadingBlanks(config.year, config.month) }
        val days = remember(config) { daysInMonth(config.year, config.month) }
        LaunchedEffect(solved) { if (solved) { delay(if (config.explanation.isBlank()) 900 else 3200); callbacks.onSolved(null) } }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (config.question.isNotBlank()) Title(config.question)
            Column(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(18.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    config.monthLabel.ifBlank { "${config.month} / ${config.year}" },
                    color = Color(0xFFB3261E), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth()) {
                    config.weekdays.forEach { d ->
                        Text(d, Modifier.weight(1f), textAlign = TextAlign.Center, color = Color(0xFF5A5A5A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                val cells = List(blanks) { 0 } + (1..days).toList()
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { day -> DayCell(day, config, solved, day in wrong, Modifier.weight(1f)) {
                            if (solved || day == 0) return@DayCell false
                            if (day == config.answerDay) { solved = true; true }
                            else { wrong = wrong + day; tries++; callbacks.onWrongTry(); false }
                        } }
                        repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
            if (solved && config.explanation.isNotBlank()) {
                Text(
                    config.explanation, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().background(TamixaColors.mintGreen.copy(alpha = 0.3f), RoundedCornerShape(14.dp)).padding(12.dp),
                )
            }
            if (tries >= HINT_AFTER_TRIES && !solved) HintText(config.hint)
        }
    }
}

@Composable
private fun DayCell(day: Int, config: CalendarDateConfig, solved: Boolean, wasWrong: Boolean, modifier: Modifier, onPick: () -> Boolean) {
    if (day == 0) { Box(modifier.aspectRatio(1f)); return }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val isAnswer = solved && day == config.answerDay
    val marked = day == config.markedDay
    val glow = if (isAnswer) pulse() else 0f
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer { translationX = shake.value; scaleX = 1f + 0.08f * glow; scaleY = 1f + 0.08f * glow }
            .background(
                when { isAnswer -> TamixaColors.mintGreen; wasWrong -> Color(0xFFF6C7C0); marked -> Color(0xFFFFE7A3); else -> Color(0xFFF1F3F8) },
                RoundedCornerShape(10.dp),
            )
            .border(if (marked) 2.dp else 0.dp, if (marked) Color(0xFFE0A100) else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable { if (!onPick()) scope.launch { shakeOnce(shake) } },
        contentAlignment = Alignment.Center,
    ) {
        Text(day.toString(), color = if (isAnswer) Color.White else Color(0xFF222222), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (marked) Text(config.markedEmoji, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(1.dp))
    }
}

// ---------------------------------------------------------------- shared

@Composable
private fun Title(text: String) =
    Text(text, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)

@Composable
private fun Note(text: String) {
    if (text.isNotBlank()) Text(text, color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
}

@Composable
private fun HintText(text: String) {
    if (text.isBlank()) return
    Text(
        "💡 $text", color = Color.White, fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).background(Gold.copy(alpha = 0.25f), RoundedCornerShape(14.dp)).padding(12.dp),
    )
}

@Composable
private fun pulse(): Float {
    val p by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pulseValue",
    )
    return p
}

private suspend fun shakeOnce(shake: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>) {
    repeat(3) { shake.animateTo(10f, tween(50)); shake.animateTo(-10f, tween(50)) }
    shake.animateTo(0f, tween(50))
}
