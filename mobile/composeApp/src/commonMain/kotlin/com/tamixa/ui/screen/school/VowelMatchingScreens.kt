package com.tamixa.ui.screen.school

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.school.ConnectResult
import com.tamixa.school.MatchPicture
import com.tamixa.school.MatchingGameState
import com.tamixa.school.MatchingLevel
import com.tamixa.school.MatchingProgressRepository
import com.tamixa.school.TamilVowelsContent
import com.tamixa.school.VowelLesson
import com.tamixa.school.MatchingCourse
import com.tamixa.school.VowelWord
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Topic 2 — எழுத்தையும் படத்தையும் இணைப்போம்: drag (or tap) from a letter to every picture whose word starts with it.
 * Logic lives in [MatchingGameState]; this file is the level list and the board.
 */

private val Gutter = 16.dp

/** Line / ring colour per letter on the board (first, second). */
private val LetterColors = listOf(Color(0xFFFF8FB1), Color(0xFF7FD3FF))

/** Loads a picture for a word on the board (Tamil vowels by default; the English course provides its own). */
internal val LocalMatchPictureLoader = androidx.compose.runtime.staticCompositionLocalOf<suspend (VowelWord) -> ImageBitmap?> {
    { word -> TamilVowelsContent.picture(word) }
}

private fun Modifier.matchGlass(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    this
        .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.5f), TwilightPalette.gold.copy(alpha = 0.1f))), shape)

@Composable
private fun MatchTopBar(title: String, subtitle: String?, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 4.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), tint = TwilightPalette.ivory)
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TwilightPalette.mist)
        }
        trailing()
    }
}

@Composable
private fun GoldPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier, outlined: Boolean = false) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .then(
                if (outlined) Modifier.background(TwilightPalette.glass).border(1.dp, TwilightPalette.gold.copy(alpha = 0.7f), shape)
                else Modifier.background(Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep))),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        val color = if (outlined) TwilightPalette.goldBright else TwilightPalette.goldText
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = color, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------- Topic card (shown on the Tamil topics page) ----------

/** Topic 2 card for [SchoolTamilTopicsScreen]. */
@Composable
internal fun MatchingTopicCard(onClick: () -> Unit, modifier: Modifier = Modifier, levelCount: Int = MatchingLevel.COUNT) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .matchGlass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${SchoolStrings.matchingTitle()}, ${SchoolStrings.levelCount(levelCount)}" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF7FD3FF), Color(0xFF1565C0)))),
        ) {
            Icon(Icons.Filled.Link, null, tint = Color.White, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(SchoolStrings.matchingTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text(SchoolStrings.levelCount(levelCount), style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

// ---------- Level list ----------

/** Topic 2 home: the seven levels (locked until the previous one is done; completed ones can be replayed). */
@Composable
fun VowelMatchingScreen(repository: MatchingProgressRepository, onBack: () -> Unit, onOpenLevel: (Int) -> Unit) {
    LaunchedEffect(Unit) { repository.load() }
    val progress by repository.progress.collectAsState()
    MatchingLevelList(
        course = MatchingCourse.TamilVowels,
        isUnlocked = progress::isUnlocked,
        isCompleted = progress::isCompleted,
        onBack = onBack,
        onOpenLevel = onOpenLevel,
    )
}

/** Level list shared by the Tamil and English matching topics; [isAvailable] false shows "Soon" (e.g. pictures missing). */
@Composable
internal fun MatchingLevelList(
    course: MatchingCourse,
    isUnlocked: (Int) -> Boolean,
    isCompleted: (Int) -> Boolean,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
    isAvailable: (Int) -> Boolean = { true },
) {
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 24.dp)) {
            MatchTopBar(title = SchoolStrings.matchingTitle(), subtitle = SchoolStrings.className(1), onBack = onBack)
            Text(
                SchoolStrings.matchingHint(),
                style = MaterialTheme.typography.bodyMedium,
                color = TwilightPalette.mist,
                modifier = Modifier.padding(horizontal = Gutter, vertical = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            (1..course.count).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 6.dp)) {
                    row.forEach { n ->
                        LevelTile(
                            course = course,
                            number = n,
                            unlocked = isUnlocked(n) && isAvailable(n),
                            completed = isCompleted(n),
                            soon = !isAvailable(n),
                            onClick = { onOpenLevel(n) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LevelTile(course: MatchingCourse, number: Int, unlocked: Boolean, completed: Boolean, soon: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val pair = course.lettersOf(number)
    val letters = pair?.joinToString("  ") ?: SchoolStrings.revision()
    val state = when {
        completed -> SchoolStrings.completed()
        soon -> SchoolStrings.comingSoon()
        !unlocked -> SchoolStrings.locked()
        else -> null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .heightIn(min = 120.dp)
            .matchGlass()
            .clickable(enabled = unlocked, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = listOfNotNull(SchoolStrings.level(number), letters, state).joinToString(", ")
                if (!unlocked) disabled()
            }
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(SchoolStrings.level(number), color = TwilightPalette.mist, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(6.dp))
            when {
                completed -> Box(Modifier.size(20.dp).clip(CircleShape).background(Color(0xFF66BB6A)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                soon -> Text(SchoolStrings.comingSoon(), color = TwilightPalette.goldBright.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                !unlocked -> Icon(Icons.Filled.Lock, null, tint = TwilightPalette.mist.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            letters,
            color = if (unlocked) TwilightPalette.ivory else TwilightPalette.mist.copy(alpha = 0.45f),
            fontSize = if (pair != null) 34.sp else 18.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

// ---------- The board ----------

/** One level: letters in the middle row, pictures above and below; draw lines from letters to pictures. */
@Composable
fun VowelMatchingLevelScreen(
    levelNumber: Int,
    repository: MatchingProgressRepository,
    onBack: () -> Unit,
    onLevels: () -> Unit,
    onNextLevel: (Int) -> Unit,
) {
    MatchingLevelHost(
        course = MatchingCourse.TamilVowels,
        levelNumber = levelNumber,
        loadLesson = { TamilVowelsContent.load() },
        onLevelCompleted = { repository.markCompleted(levelNumber) },
        onBack = onBack,
        onLevels = onLevels,
        onNextLevel = onNextLevel,
    )
}

/**
 * One level of any [MatchingCourse]: loads the lesson (letters + words in [VowelLesson] form) and runs the board.
 * [revisionLetters] picks the letters the revision level may use from the loaded lesson (default: all of the course).
 */
@Composable
internal fun MatchingLevelHost(
    course: MatchingCourse,
    levelNumber: Int,
    loadLesson: suspend () -> VowelLesson?,
    onLevelCompleted: suspend () -> Unit,
    onBack: () -> Unit,
    onLevels: () -> Unit,
    onNextLevel: (Int) -> Unit,
    revisionLetters: ((VowelLesson) -> List<String>)? = null,
) {
    val lesson by produceState<VowelLesson?>(null) { value = loadLesson() }
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        val loaded = lesson
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TwilightPalette.gold) }
        } else {
            // A fresh game (new shuffle) whenever the level changes or is replayed.
            var playId by remember { mutableStateOf(0) }
            val state = remember(levelNumber, playId) {
                val allowed = revisionLetters?.invoke(loaded)
                val level = if (allowed != null) course.level(levelNumber, revisionLetters = allowed) else course.level(levelNumber)
                MatchingGameState(level, loaded)
            }
            MatchingLevelContent(
                state = state,
                course = course,
                onBack = onBack,
                onLevelCompleted = onLevelCompleted,
                onPlayAgain = { playId++ },
                onLevels = onLevels,
                onNextLevel = { onNextLevel(levelNumber + 1) },
            )
        }
    }
}

@Composable
private fun MatchingLevelContent(
    state: MatchingGameState,
    course: MatchingCourse,
    onBack: () -> Unit,
    onLevelCompleted: suspend () -> Unit,
    onPlayAgain: () -> Unit,
    onLevels: () -> Unit,
    onNextLevel: () -> Unit,
) {
    var feedback by remember(state) { mutableStateOf<Pair<String, Boolean>?>(null) }
    val levelDone = state.isLevelComplete
    LaunchedEffect(state, levelDone) { if (levelDone) onLevelCompleted() }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val level = state.level
        MatchTopBar(
            title = SchoolStrings.level(level.number) + if (level.isRevision) " · ${SchoolStrings.revision()}" else "",
            subtitle = SchoolStrings.matchingTitle(),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { state.resetRound(); feedback = null }) {
                    Icon(Icons.Filled.Refresh, SchoolStrings.resetBoard(), tint = TwilightPalette.gold)
                }
            },
        )
        // Progress: level dots + matched count (+ round for the revision level).
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(course.count) { i ->
                    Box(
                        Modifier
                            .size(width = if (i + 1 == level.number) 18.dp else 8.dp, height = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i + 1 <= level.number) TwilightPalette.gold else TwilightPalette.mist.copy(alpha = 0.3f)),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            val total = state.round.pictures.size
            val done = state.round.pictures.count { it.id in state.matches }
            Text(
                (if (state.roundCount > 1) SchoolStrings.round(state.roundIndex + 1, state.roundCount) + " · " else "") + SchoolStrings.matchedCount(done, total),
                color = TwilightPalette.mist,
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp)) {
            MatchingBoard(state = state, onFeedback = { feedback = it }, modifier = Modifier.fillMaxSize())
            if (state.isRoundComplete) {
                CompletionCard(
                    levelNumber = level.number,
                    levelDone = levelDone,
                    hasNextLevel = level.number < course.count,
                    onNextRound = { state.nextRound(); feedback = null },
                    onNextLevel = onNextLevel,
                    onPlayAgain = onPlayAgain,
                    onLevels = onLevels,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        // Feedback line (gentle; wrong tries are never counted).
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Gutter, vertical = 6.dp), contentAlignment = Alignment.Center) {
            val (text, positive) = feedback ?: (SchoolStrings.matchingHint() + "\n" + SchoolStrings.matchingTapHint() to null)
            Text(
                text,
                color = when (positive) {
                    true -> Color(0xFF9BE58F)
                    false -> Color(0xFFFFD36E)
                    else -> TwilightPalette.mist
                },
                style = if (positive == null) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Board geometry in px: letter and picture circles, all placed by us so hit tests and lines use the same numbers. */
private class BoardNode(val id: String, val center: Offset, val radius: Float)

private class BoardLayout(val letters: List<BoardNode>, val pictures: List<BoardNode>, val pictureRadius: Float, val letterRadius: Float, val labelHeight: Float)

private fun layoutBoard(width: Float, height: Float, letterIds: List<String>, pictureIds: List<String>, dp: Float): BoardLayout {
    val label = 22f * dp
    val gap = 26f * dp
    val pad = 6f * dp
    // Pictures: top row ceil(n/2), bottom row the rest. Letters are 1.25× a picture.
    val topCount = ceil(pictureIds.size / 2f).toInt().coerceAtLeast(1)
    val bottomCount = (pictureIds.size - topCount).coerceAtLeast(1)
    val perRow = maxOf(topCount, bottomCount)
    val byWidth = width / (perRow + 0.6f)
    val byHeight = (height - 2 * label - 2 * gap - 2 * pad) / 3.25f
    val d = min(min(byWidth, byHeight), 120f * dp).coerceAtLeast(48f * dp)
    val l = d * 1.25f
    val usedHeight = 2 * d + l + 2 * label + 2 * gap + 2 * pad
    val top = ((height - usedHeight) / 2f).coerceAtLeast(0f) + pad
    val topY = top + d / 2
    val midY = topY + d / 2 + label + gap + l / 2
    val bottomY = midY + l / 2 + gap + d / 2

    fun rowX(i: Int, count: Int) = width * (i + 0.5f) / count
    val pictures = pictureIds.mapIndexed { i, id ->
        if (i < topCount) BoardNode(id, Offset(rowX(i, topCount), topY), d / 2)
        else BoardNode(id, Offset(rowX(i - topCount, pictureIds.size - topCount), bottomY), d / 2)
    }
    val letters = letterIds.mapIndexed { i, id -> BoardNode(id, Offset(width * (if (letterIds.size == 1) 0.5f else 0.25f + 0.5f * i), midY), l / 2) }
    return BoardLayout(letters, pictures, d / 2, l / 2, label)
}

private fun List<BoardNode>.hit(p: Offset, slack: Float = 1.15f): BoardNode? =
    filter { (it.center - p).getDistance() <= it.radius * slack }.minByOrNull { (it.center - p).getDistance() }

@Composable
private fun MatchingBoard(state: MatchingGameState, onFeedback: (Pair<String, Boolean>) -> Unit, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val round = state.round
    val letterColor: (String) -> Color = { l -> LetterColors[round.letters.indexOfFirst { it.letter == l }.coerceAtLeast(0) % LetterColors.size] }
    var dragFrom by remember(round) { mutableStateOf<String?>(null) }
    var dragPoint by remember(round) { mutableStateOf(Offset.Zero) }
    var retractLine by remember(round) { mutableStateOf<Triple<Offset, Offset, Color>?>(null) }
    val retract = remember(round) { Animatable(0f) }
    var wrongPicture by remember(round) { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val layout = remember(round, wPx, hPx) {
            layoutBoard(wPx, hPx, round.letters.map { it.letter }, round.pictures.map { it.id }, density.density)
        }
        val letterCenter = { l: String -> layout.letters.first { it.id == l }.center }

        // Shared by drag-release and tap-to-connect.
        fun attempt(letter: String, picture: MatchPicture, releasePoint: Offset?) {
            val result = state.connect(letter, picture.id)
            when (result) {
                ConnectResult.Correct -> onFeedback(SchoolStrings.correct(picture.word.word, letter) to true)
                ConnectResult.AlreadyMatched -> onFeedback(SchoolStrings.alreadyMatched() to false)
                ConnectResult.Wrong -> {
                    onFeedback(SchoolStrings.tryAgain() to false)
                    wrongPicture = picture.id
                    scope.launch { delay(650); if (wrongPicture == picture.id) wrongPicture = null }
                }
                ConnectResult.Unknown -> Unit
            }
            state.selectedLetter = null
            // A wrong (or already-matched) drag line slides back to its letter.
            if (releasePoint != null && result != ConnectResult.Correct) {
                retractToLetter(letter, releasePoint, letterCenter, letterColor, scope, retract) { retractLine = it }
            }
        }

        fun tapLetter(letter: String) {
            state.selectedLetter = if (state.selectedLetter == letter) null else letter
        }

        fun tapPicture(picture: MatchPicture) {
            val letter = state.selectedLetter ?: return
            attempt(letter, picture, releasePoint = null)
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(round, layout) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val startLetter = layout.letters.hit(down.position)?.id
                        val startPicture = layout.pictures.hit(down.position)?.id
                        var position = down.position
                        var dragging = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            position = change.position
                            if (!dragging && (position - down.position).getDistance() > viewConfiguration.touchSlop) dragging = true
                            if (dragging && startLetter != null) {
                                dragFrom = startLetter
                                dragPoint = position
                                change.consume()
                            }
                        }
                        if (dragging && startLetter != null) {
                            dragFrom = null
                            val target = layout.pictures.hit(position)?.let { n -> round.pictures.first { it.id == n.id } }
                            if (target != null) {
                                attempt(startLetter, target, releasePoint = position)
                            } else {
                                retractToLetter(startLetter, position, letterCenter, letterColor, scope, retract) { retractLine = it }
                            }
                        } else if (!dragging) {
                            when {
                                startLetter != null -> tapLetter(startLetter)
                                startPicture != null -> tapPicture(round.pictures.first { it.id == startPicture })
                            }
                        }
                    }
                },
        ) {
            ConnectionCanvas(
                matches = state.matches.map { (pictureId, letter) ->
                    Triple(letterCenter(letter), layout.pictures.first { it.id == pictureId }.center, letterColor(letter))
                },
                active = dragFrom?.let { Triple(letterCenter(it), dragPoint, letterColor(it)) },
                retracting = retractLine?.let { (from, to, c) -> Triple(from, from + (to - from) * retract.value, c) },
            )
            layout.pictures.forEach { node ->
                val picture = round.pictures.first { it.id == node.id }
                val matchedLetter = state.matches[picture.id]
                PictureNode(
                    picture = picture,
                    node = node,
                    labelHeight = layout.labelHeight,
                    ringColor = matchedLetter?.let(letterColor),
                    wrong = wrongPicture == picture.id,
                    canConnect = state.selectedLetter != null && matchedLetter == null,
                    onActivate = { tapPicture(picture) },
                )
            }
            layout.letters.forEach { node ->
                LetterNode(
                    letter = node.id,
                    node = node,
                    color = letterColor(node.id),
                    selected = state.selectedLetter == node.id,
                    onActivate = { tapLetter(node.id) },
                )
            }
        }
    }
}

private fun retractToLetter(
    letter: String,
    from: Offset,
    letterCenter: (String) -> Offset,
    letterColor: (String) -> Color,
    scope: kotlinx.coroutines.CoroutineScope,
    retract: Animatable<Float, *>,
    setLine: (Triple<Offset, Offset, Color>?) -> Unit,
) {
    setLine(Triple(letterCenter(letter), from, letterColor(letter)))
    scope.launch {
        retract.snapTo(1f)
        retract.animateTo(0f, tween(320))
        setLine(null)
    }
}

/** All lines on the board: kept (correct) lines, the line under the finger, and a wrong line sliding back. */
@Composable
private fun ConnectionCanvas(
    matches: List<Triple<Offset, Offset, Color>>,
    active: Triple<Offset, Offset, Color>?,
    retracting: Triple<Offset, Offset, Color>?,
) {
    Canvas(Modifier.fillMaxSize()) {
        val w = 6.dp.toPx()
        matches.forEach { (a, b, c) ->
            drawLine(c.copy(alpha = 0.35f), a, b, strokeWidth = w * 2.2f, cap = StrokeCap.Round)
            drawLine(c, a, b, strokeWidth = w, cap = StrokeCap.Round)
        }
        active?.let { (a, b, c) ->
            drawLine(c.copy(alpha = 0.9f), a, b, strokeWidth = w, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 2.5f, w * 1.6f)))
            drawCircle(c, radius = w * 1.6f, center = b)
        }
        retracting?.let { (a, b, c) -> drawLine(c.copy(alpha = 0.6f), a, b, strokeWidth = w, cap = StrokeCap.Round) }
    }
}

@Composable
private fun nodeModifier(node: BoardNode): Modifier {
    val density = LocalDensity.current
    val size = with(density) { (node.radius * 2).toDp() }
    return Modifier
        .offset { IntOffset((node.center.x - node.radius).roundToInt(), (node.center.y - node.radius).roundToInt()) }
        .size(size)
}

@Composable
private fun LetterNode(letter: String, node: BoardNode, color: Color, selected: Boolean, onActivate: () -> Unit) {
    val density = LocalDensity.current
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(selected) { pulse.animateTo(if (selected) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = nodeModifier(node)
            .scale(pulse.value)
            .shadow(if (selected) 22.dp else 12.dp, CircleShape, spotColor = color)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.35f), TwilightPalette.glassStrong, TwilightPalette.glass)))
            .border(if (selected) 4.dp else 3.dp, if (selected) TwilightPalette.goldBright else color, CircleShape)
            .semantics {
                role = Role.Button
                this.selected = selected
                contentDescription = SchoolStrings.letterLabel(letter)
                onClick { onActivate(); true }
            },
    ) {
        Text(
            letter,
            color = Color.White,
            fontWeight = FontWeight.Black,
            // Wide letters (ஐ, ஔ) stay inside the circle at this size.
            fontSize = with(density) { (node.radius * 0.78f).toSp() },
            maxLines = 1,
        )
    }
}

@Composable
private fun PictureNode(
    picture: MatchPicture,
    node: BoardNode,
    labelHeight: Float,
    ringColor: Color?,
    wrong: Boolean,
    canConnect: Boolean,
    onActivate: () -> Unit,
) {
    val density = LocalDensity.current
    val loadPicture = LocalMatchPictureLoader.current
    val bitmap by produceState<ImageBitmap?>(null, picture.word.image) { value = loadPicture(picture.word) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wrong) {
        if (wrong) {
            for (x in listOf(10f, -8f, 6f, -4f, 0f)) shake.animateTo(x, tween(60))
        }
    }
    val border = when {
        ringColor != null -> ringColor
        wrong -> Color(0xFFFFD36E)
        canConnect -> TwilightPalette.goldBright
        else -> Color.White.copy(alpha = 0.55f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = nodeModifier(node)
            .offset { IntOffset(shake.value.roundToInt(), 0) }
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(Color(0xFFFFF6E8))
            .border(if (ringColor != null) 5.dp else 3.dp, border, CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = picture.word.word + if (ringColor != null) ", ${SchoolStrings.completed()}" else ""
                onClick { onActivate(); true }
            },
    ) {
        val b = bitmap
        if (b != null) {
            Image(b, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().scale(1.12f))
        } else {
            Text(picture.word.word.take(1), color = Color(0xFF9C8B70), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (ringColor != null) {
        // Matched: a tick badge and the word under the picture.
        val badge = with(density) { (node.radius * 0.5f).toDp() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset((node.center.x + node.radius * 0.45f).roundToInt(), (node.center.y - node.radius).roundToInt()) }
                .size(badge)
                .clip(CircleShape)
                .background(ringColor),
        ) {
            Icon(Icons.Filled.Check, null, tint = TwilightPalette.night, modifier = Modifier.size(badge * 0.7f))
        }
        val labelWidth = with(density) { (node.radius * 2.6f).toDp() }
        Text(
            picture.word.word,
            color = TwilightPalette.ivory,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .offset { IntOffset((node.center.x - node.radius * 1.3f).roundToInt(), (node.center.y + node.radius + labelHeight * 0.1f).roundToInt()) }
                .width(labelWidth),
        )
    }
}

@Composable
private fun CompletionCard(
    levelNumber: Int,
    levelDone: Boolean,
    hasNextLevel: Boolean,
    onNextRound: () -> Unit,
    onNextLevel: () -> Unit,
    onPlayAgain: () -> Unit,
    onLevels: () -> Unit,
    modifier: Modifier,
) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(pop.value)
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(28.dp), spotColor = TwilightPalette.gold)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(2.dp, TwilightPalette.gold.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
            .padding(20.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            listOf(34.dp, 48.dp, 34.dp).forEach { s -> Icon(Icons.Filled.Star, null, tint = TwilightPalette.gold, modifier = Modifier.size(s)) }
        }
        Spacer(Modifier.height(10.dp))
        val title = when {
            !levelDone -> SchoolStrings.roundDone()
            hasNextLevel -> SchoolStrings.levelDone(levelNumber)
            else -> SchoolStrings.allLevelsDone()
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.ivory,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(16.dp))
        if (!levelDone) {
            GoldPill(SchoolStrings.nextRound(), Icons.AutoMirrored.Filled.ArrowForward, onNextRound, Modifier.fillMaxWidth())
        } else {
            if (hasNextLevel) {
                GoldPill(SchoolStrings.nextLevel(), Icons.AutoMirrored.Filled.ArrowForward, onNextLevel, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
            }
            // Full-width buttons so Tamil labels are never cut off.
            GoldPill(SchoolStrings.playAgain(), Icons.Filled.Refresh, onPlayAgain, Modifier.fillMaxWidth(), outlined = true)
            Spacer(Modifier.height(10.dp))
            GoldPill(SchoolStrings.allLevels(), null, onLevels, Modifier.fillMaxWidth(), outlined = true)
        }
    }
}
