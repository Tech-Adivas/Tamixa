package com.tamixa.ui.edu.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random

private val Ink = Color(0xFF1E1A17)

// ---------------------------------------------------------------- maze

/** A maze written as text rows: '#' wall, '.' path, 'S' start, 'G' goal (every row the same length). */
@Serializable
data class MazeConfig(val rows: List<String> = emptyList(), val player: String = "🧒", val goal: String = "⭐") {
    fun problems(): List<String> = buildList {
        if (rows.size < 3 || rows.any { it.length != rows.first().length } || rows.first().length < 3) add("rows must form a rectangle of at least 3×3")
        val all = rows.joinToString("")
        if (all.count { it == 'S' } != 1) add("needs exactly one start S")
        if (all.count { it == 'G' } != 1) add("needs exactly one goal G")
        if (all.any { it !in "#.SG" }) add("only # . S G are allowed")
        if (isEmpty() && !MazeState(this@MazeConfig).goalReachable()) add("the goal can't be reached from the start")
    }
}

enum class MazeMove { MOVED, BLOCKED, WON }

class MazeState(val config: MazeConfig) {
    private val rows = config.rows
    val height = rows.size
    val width = rows.firstOrNull()?.length ?: 0
    private fun find(c: Char): Pair<Int, Int> = rows.withIndex().firstNotNullOf { (r, row) -> row.indexOf(c).takeIf { it >= 0 }?.let { r to it } }
    val goal = find('G')
    var position by mutableStateOf(find('S'))
        private set
    val won: Boolean get() = position == goal

    fun isWall(r: Int, c: Int) = r !in 0 until height || c !in 0 until width || rows[r][c] == '#'

    fun move(dr: Int, dc: Int): MazeMove {
        if (won) return MazeMove.WON
        val (r, c) = position
        if (isWall(r + dr, c + dc)) return MazeMove.BLOCKED
        position = (r + dr) to (c + dc)
        return if (won) MazeMove.WON else MazeMove.MOVED
    }

    fun goalReachable(): Boolean {
        val seen = HashSet<Pair<Int, Int>>(); val queue = ArrayDeque(listOf(position)); seen += position
        while (queue.isNotEmpty()) {
            val (r, c) = queue.removeFirst()
            if (r to c == goal) return true
            for ((dr, dc) in listOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)) {
                val n = (r + dr) to (c + dc)
                if (!isWall(n.first, n.second) && seen.add(n)) queue.addLast(n)
            }
        }
        return false
    }
}

internal object MazeGame : ActivityGame {
    override val type = StoryActivityType.MAZE
    override fun isPlayable(activity: StoryActivity) = activity.configAs(MazeConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.maze()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(MazeConfig.serializer()) } ?: return
        val state = remember(activity) { MazeState(config) }
        var bumps by remember(activity) { mutableIntStateOf(0) }
        LaunchedEffect(state.won) { if (state.won) { delay(800); callbacks.onSolved(null) } }
        val go: (Int, Int) -> Unit = { dr, dc ->
            if (state.move(dr, dc) == MazeMove.BLOCKED) {
                bumps++
                // Every third bump is a wrong try (Tamixa encourages), so a few bumps don't nag.
                if (bumps % 3 == 0) callbacks.onWrongTry()
            }
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(state.width / state.height.toFloat(), matchHeightConstraintsFirst = true)
                    .pointerInput(activity) {
                        var total = Offset.Zero
                        detectDragGestures(
                            onDragStart = { total = Offset.Zero },
                            onDrag = { ch, d -> ch.consume(); total += d },
                            onDragEnd = {
                                if (abs(total.x) > abs(total.y)) go(0, if (total.x > 0) 1 else -1)
                                else go(if (total.y > 0) 1 else -1, 0)
                            },
                        )
                    },
            ) {
                val cellW = maxWidth / state.width
                val cellH = maxHeight / state.height
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width / state.width; val h = size.height / state.height
                    for (r in 0 until state.height) for (c in 0 until state.width) {
                        val wall = state.isWall(r, c)
                        drawRoundRect(
                            if (wall) Color(0xFF2F5D3A) else Color(0xFFFFF3D6),
                            Offset(c * w + 1, r * h + 1), Size(w - 2, h - 2), CornerRadius(w * 0.18f),
                        )
                    }
                }
                Text(config.goal, fontSize = (cellH.value * 0.6f).sp, modifier = Modifier.offset(cellW * state.goal.second, cellH * state.goal.first).size(cellW, cellH), textAlign = TextAlign.Center)
                Text(config.player, fontSize = (cellH.value * 0.6f).sp, modifier = Modifier.offset(cellW * state.position.second, cellH * state.position.first).size(cellW, cellH), textAlign = TextAlign.Center)
            }
            // Arrow pad.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ArrowButton("▲", "up") { go(-1, 0) }
                Row(horizontalArrangement = Arrangement.spacedBy(56.dp)) { ArrowButton("◀", "left") { go(0, -1) }; ArrowButton("▶", "right") { go(0, 1) } }
                ArrowButton("▼", "down") { go(1, 0) }
            }
        }
    }
}

@Composable
private fun ArrowButton(symbol: String, name: String, onClick: () -> Unit) {
    Box(
        Modifier.size(56.dp).background(TamixaColors.yellow, CircleShape).border(BorderStroke(2.dp, Ink), CircleShape)
            .semantics { contentDescription = name }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, fontSize = 22.sp, color = Ink) }
}

// ---------------------------------------------------------------- memory

@Serializable
data class MemoryCard(val id: String, val emoji: String = "", val label: String = "", val imageUrl: String = "")

@Serializable
data class MemoryConfig(val pairs: List<MemoryCard> = emptyList()) {
    fun problems(): List<String> = buildList {
        if (pairs.size !in 2..8) add("use 2 to 8 pairs")
        if (pairs.map { it.id }.toSet().size != pairs.size) add("two pairs share an id")
        if (pairs.any { it.emoji.isBlank() && it.label.isBlank() && it.imageUrl.isBlank() }) add("every card needs an emoji, label or picture")
    }
}

enum class MemoryFlip { FIRST, MATCH, MISMATCH, IGNORED }

/** A shuffled deck with every card twice; [faceUp] are the (at most two) cards turned over now. */
class MemoryState(val config: MemoryConfig, seed: Int = Random.nextInt()) {
    val deck: List<String> = (config.pairs.map { it.id } + config.pairs.map { it.id }).shuffled(Random(seed))
    var faceUp by mutableStateOf(listOf<Int>())
        private set
    var matched by mutableStateOf(setOf<String>())
        private set
    val isComplete: Boolean get() = matched.size == config.pairs.size

    fun flip(index: Int): MemoryFlip {
        if (index !in deck.indices || deck[index] in matched || index in faceUp || faceUp.size >= 2) return MemoryFlip.IGNORED
        faceUp = faceUp + index
        if (faceUp.size == 1) return MemoryFlip.FIRST
        val (a, b) = faceUp
        return if (deck[a] == deck[b]) {
            matched = matched + deck[a]
            faceUp = emptyList()
            MemoryFlip.MATCH
        } else MemoryFlip.MISMATCH
    }

    /** Turns a mismatched pair back over. */
    fun hide() { faceUp = emptyList() }
}

internal object MemoryGame : ActivityGame {
    override val type = StoryActivityType.MEMORY_GAME
    override fun isPlayable(activity: StoryActivity) = activity.configAs(MemoryConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.memory()

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(MemoryConfig.serializer()) } ?: return
        val state = remember(activity) { MemoryState(config) }
        val cards = remember(config) { config.pairs.associateBy { it.id } }
        LaunchedEffect(state.faceUp) { if (state.faceUp.size == 2) { delay(900); state.hide() } }
        LaunchedEffect(state.isComplete) { if (state.isComplete) { delay(700); callbacks.onSolved(null) } }
        val cols = if (state.deck.size <= 6) 3 else 4
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            FlowRow(maxItemsInEachRow = cols, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.deck.forEachIndexed { i, id ->
                    val open = i in state.faceUp || id in state.matched
                    val card = cards.getValue(id)
                    Surface(
                        onClick = {
                            val r = state.flip(i)
                            if (r == MemoryFlip.MISMATCH) callbacks.onWrongTry()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = when { id in state.matched -> TamixaColors.mintGreen.copy(alpha = 0.35f); open -> Color.White; else -> TamixaColors.purple },
                        border = BorderStroke(2.dp, if (open) Ink else Color.White.copy(alpha = 0.6f)),
                        modifier = Modifier.size(width = 78.dp, height = 96.dp).semantics { contentDescription = "card ${i + 1}" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (open) PieceFace(BoardPiece(card.id, card.label, card.emoji, imageUrl = card.imageUrl), 70.dp, apiBaseUrl, framed = false)
                            else Text("?", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- choice

@Serializable
data class ChoiceOption(val id: String, val label: String = "", val emoji: String = "", val imageUrl: String = "", val correct: Boolean = false)

@Serializable
data class ChoiceConfig(val question: String = "", val options: List<ChoiceOption> = emptyList()) {
    fun problems(): List<String> = buildList {
        if (options.size < 2) add("needs at least 2 options")
        if (options.none { it.correct }) add("mark the right option")
        if (options.any { it.label.isBlank() && it.emoji.isBlank() && it.imageUrl.isBlank() }) add("every option needs a label, emoji or picture")
    }
}

internal object ChoiceGame : ActivityGame {
    override val type = StoryActivityType.CHOICE
    override fun isPlayable(activity: StoryActivity) = activity.configAs(ChoiceConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.choice()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
        val shown = remember(activity) { config.options.shuffled() }
        OptionList(config.question, activity.imageUrl, apiBaseUrl, shown.map { OptionView(it.id, it.label, it.emoji, it.imageUrl) }) { id ->
            if (config.options.first { it.id == id }.correct) { callbacks.onSolved(null); true } else { callbacks.onWrongTry(); false }
        }
    }
}

// ---------------------------------------------------------------- counting

@Serializable
data class CountingConfig(
    val emoji: String = "⭐",
    val count: Int = 0,
    val question: String = "",
    /** Numbers to choose from; empty = the answer and its neighbours. */
    val options: List<Int> = emptyList(),
) {
    fun problems(): List<String> = buildList {
        if (count !in 1..20) add("count must be 1 to 20")
        if (emoji.isBlank()) add("needs an emoji to count")
        if (options.isNotEmpty() && count !in options) add("the options don't include the answer")
    }

    val choices: List<Int> get() = options.ifEmpty { listOf(count - 1, count, count + 1).filter { it >= 0 } }
}

internal object CountingGame : ActivityGame {
    override val type = StoryActivityType.COUNTING
    override fun isPlayable(activity: StoryActivity) = activity.configAs(CountingConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.counting()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(CountingConfig.serializer()) } ?: return
        // Items scattered (fixed per activity) over a soft panel.
        val spots = remember(activity) {
            val r = Random(activity.hashCode())
            List(config.count) { Offset(0.1f + r.nextFloat() * 0.8f, 0.1f + r.nextFloat() * 0.8f) }
        }
        val numbers = remember(activity) { config.choices.shuffled() }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.4f).background(Color(0xFFFFF3D6), RoundedCornerShape(16.dp))) {
                spots.forEach { p -> Text(config.emoji, fontSize = 34.sp, modifier = Modifier.offset(maxWidth * p.x - 20.dp, maxHeight * p.y - 20.dp)) }
            }
            OptionList(config.question, null, apiBaseUrl, numbers.map { OptionView(it.toString(), it.toString(), "", "") }) { id ->
                if (id.toInt() == config.count) { callbacks.onSolved(null); true } else { callbacks.onWrongTry(); false }
            }
        }
    }
}

private data class OptionView(val id: String, val label: String, val emoji: String, val imageUrl: String)

/** Question and answer buttons; a wrong answer shakes and stays tappable, the right one turns green. */
@Composable
private fun OptionList(question: String, imageUrl: String?, apiBaseUrl: String?, options: List<OptionView>, onPick: (String) -> Boolean) {
    var solved by remember(options) { mutableStateOf<String?>(null) }
    var wrong by remember(options) { mutableStateOf(setOf<String>()) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (question.isNotBlank()) Text(question, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
        imageUrl?.let { u ->
            coil3.compose.SubcomposeAsyncImage(model = resolveActivityImage(apiBaseUrl, u), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        }
        options.forEach { o ->
            key(o.id) {
                val shake = remember { Animatable(0f) }
                val scope = rememberCoroutineScope()
                Surface(
                    onClick = {
                        if (solved != null) return@Surface
                        if (onPick(o.id)) solved = o.id
                        else {
                            wrong = wrong + o.id
                            scope.launch { repeat(3) { shake.animateTo(10f, tween(50)); shake.animateTo(-10f, tween(50)) }; shake.animateTo(0f, tween(50)) }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = when { solved == o.id -> TamixaColors.mintGreen.copy(alpha = 0.4f); o.id in wrong -> Color(0x33E5533D); else -> Color.White.copy(alpha = 0.12f) },
                    border = BorderStroke(2.dp, if (solved == o.id) TamixaColors.mintGreen else Color.White.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).graphicsLayer { translationX = shake.value },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (o.imageUrl.isNotBlank()) coil3.compose.SubcomposeAsyncImage(model = resolveActivityImage(apiBaseUrl, o.imageUrl), contentDescription = null, modifier = Modifier.size(56.dp))
                        if (o.emoji.isNotBlank()) Text(o.emoji, fontSize = 30.sp)
                        Text(o.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
            }
        }
    }
}

internal val puzzleGames: List<ActivityGame> = listOf(MazeGame, MemoryGame, ChoiceGame, CountingGame)
