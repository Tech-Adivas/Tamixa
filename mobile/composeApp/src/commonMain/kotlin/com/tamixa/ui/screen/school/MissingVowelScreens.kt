package com.tamixa.ui.screen.school

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.school.AnswerState
import com.tamixa.school.MissingVowelContent
import com.tamixa.school.MissingVowelGame
import com.tamixa.school.MissingVowelItem
import com.tamixa.school.MissingVowelLesson
import com.tamixa.school.TamilVowelsContent
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Topic 4 — விடுபட்ட எழுத்தை நிரப்புவோம் (approved design): six picture cards around the level's two vowel circles,
 * and a puzzle panel below: "[?] டு" with three letter tiles, hint, sound, Check and Next. Game rules live in
 * [MissingVowelGame]; this file only draws them.
 */

// Colours from the approved design.
private val Cream = Color(0xFFFFF4DF)
private val CreamDeep = Color(0xFFF6E3BE)
private val InkNavy = Color(0xFF1B2459)
private val SlotPurple = Color(0xFFB0249C)
private val TileGoldTop = Color(0xFFFFE27A)
private val TileGoldBottom = Color(0xFFF5B82E)
private val TileText = Color(0xFF6A1B9A)
private val CheckPurpleTop = Color(0xFFB04BF0)
private val CheckPurpleBottom = Color(0xFF7B1FC9)
private val VowelPink = Color(0xFFEC5FD2)
private val VowelBlue = Color(0xFF5CC8FF)
private val SelectGold = Color(0xFFFFC94A)
private val Correct = Color(0xFF3FB86B)
private val PanelBorder = Brush.linearGradient(listOf(Color(0xFF4FD8FF), Color(0xFF8F6BFF), Color(0xFFD45CF0)))

@OptIn(ExperimentalResourceApi::class)
private suspend fun loadLessonPicture(path: String): ImageBitmap? = try {
    Res.readBytes("${TamilVowelsContent.FOLDER}/$path").decodeToImageBitmap()
} catch (e: Exception) {
    null
}

// ---------- Topic card (on the topics page) ----------

@Composable
internal fun MissingVowelTopicCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
            .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.5f), TwilightPalette.gold.copy(alpha = 0.1f))), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${SchoolStrings.missingTitle()}, ${SchoolStrings.missingSubtitle()}" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFC59BFF), Color(0xFF6A1B9A)))),
        ) {
            Text("_அ", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(SchoolStrings.missingTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text(SchoolStrings.missingSubtitle(), style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

// ---------- Screen ----------

@Composable
fun MissingVowelScreen(onBack: () -> Unit) {
    val lesson by produceState<MissingVowelLesson?>(null) { value = MissingVowelContent.load() }
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        // All levels are open for now (saved progress / locking comes later); the child moves on with "Next level"
        // or by tapping a level dot.
        var levelIndex by remember { mutableStateOf(0) }
        val levels = lesson?.levels.orEmpty()
        val level = levels.getOrNull(levelIndex)
        if (level == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TwilightPalette.gold) }
        } else {
            val game = remember(level) { MissingVowelGame(level) }
            MissingVowelGameContent(
                game = game,
                levelCount = levels.size,
                onBack = onBack,
                onLevel = { n -> if (n in 1..levels.size) levelIndex = n - 1 },
            )
        }
    }
}

@Composable
private fun MissingVowelGameContent(game: MissingVowelGame, levelCount: Int, onBack: () -> Unit, onLevel: (Int) -> Unit) {
    var message by remember(game) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var hintOn by remember(game) { mutableStateOf(false) }
    var celebrate by remember(game) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Header(
            level = game.level.level,
            stars = game.completed.size,
            onBack = onBack,
            onReplay = { game.restart(); message = null; hintOn = false; celebrate = false },
        )
        ProgressRow(
            level = game.level.level,
            levelCount = levelCount,
            done = game.completed.size,
            question = game.questionIndex + 1,
            total = game.questionCount,
            onLevel = onLevel,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
        PictureArea(
            game = game,
            hintVowel = if (hintOn) game.selectedItem?.vowel else null,
            onPick = { i ->
                if (!game.select(i)) message = SchoolStrings.notYetPlayable() to false else { message = null; hintOn = false }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (celebrate) {
            LevelDoneCard(
                level = game.level.level,
                stars = game.completed.size,
                onPlayAgain = { game.restart(); message = null; hintOn = false; celebrate = false },
                onNextLevel = if (game.level.level < levelCount) ({ onLevel(game.level.level + 1) }) else null,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            )
        }
        }
        PuzzlePanel(
            game = game,
            message = message,
            onChoose = { game.choose(it); message = null },
            onHint = { hintOn = true; message = SchoolStrings.missingHint() to true },
            onCheck = {
                message = when (game.check()) {
                    AnswerState.Correct -> SchoolStrings.correctWord() to true
                    AnswerState.Wrong -> SchoolStrings.tryAgainGently() to false
                    AnswerState.Idle -> SchoolStrings.chooseLetterFirst() to false
                }
            },
            onNext = {
                hintOn = false
                when {
                    game.next() -> message = null
                    game.isFinished -> { celebrate = true; message = SchoolStrings.correctWord() to true }
                    else -> message = SchoolStrings.moreQuestionsSoon() to true
                }
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .shadow(8.dp, CircleShape, spotColor = Color(0xFF6B7CFF))
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF2B3A8C), Color(0xFF1A2466))))
            .border(1.5.dp, Color(0xFF7D8BFF).copy(alpha = 0.7f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun Header(level: Int, stars: Int, onBack: () -> Unit, onReplay: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), Color.White, onBack)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(SchoolStrings.level(level), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
            Text(SchoolStrings.missingTitle(), color = TwilightPalette.mist, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Simple reward counter (one star per completed word).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1A2466))
                .border(1.5.dp, Color(0xFF7D8BFF).copy(alpha = 0.6f), RoundedCornerShape(50))
                .semantics(mergeDescendants = true) { contentDescription = SchoolStrings.starsLabel(stars) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Filled.Star, null, tint = SelectGold, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            AnimatedContent(stars, transitionSpec = { scaleIn() + fadeIn() togetherWith fadeOut() }, label = "stars") {
                Text("$it", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        RoundIconButton(Icons.Filled.Refresh, SchoolStrings.replayLevel(), SelectGold, onReplay)
    }
}

@Composable
private fun ProgressRow(level: Int, levelCount: Int, done: Int, question: Int, total: Int, onLevel: (Int) -> Unit) {
    val fraction by animateFloatAsState(if (total == 0) 0f else done.toFloat() / total, label = "progress")
    // `question` is the 1-based question being played (stays put until Next).
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 76.dp, end = 14.dp, top = 2.dp, bottom = 4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(levelCount) { i ->
                // Small dot inside a larger touch target so a child can jump to a level.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = if (i + 1 == level) 28.dp else 16.dp, height = 28.dp)
                        .clickable(role = Role.Button) { onLevel(i + 1) }
                        .semantics {
                            contentDescription = SchoolStrings.level(i + 1)
                            selected = i + 1 == level
                        },
                ) {
                    Box(
                        Modifier
                            .size(width = if (i + 1 == level) 22.dp else 9.dp, height = 9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i + 1 <= level) SelectGold else Color.White.copy(alpha = 0.35f)),
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.15f))) {
            Box(Modifier.fillMaxWidth(fraction).height(9.dp).clip(RoundedCornerShape(50)).background(SelectGold))
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "${question.coerceIn(1, total)} / $total",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1A2466))
                .border(1.5.dp, Color(0xFF7D8BFF).copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )
    }
}

/** Three pictures on top, the level's two vowel circles in the middle, three pictures below (as in the design). */
@Composable
private fun PictureArea(game: MissingVowelGame, hintVowel: String?, onPick: (Int) -> Unit, modifier: Modifier) {
    val float = rememberInfiniteTransition(label = "float")
    val phase by float.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "phase")
    // Correct answer: the other pictures and the vowel circles fade away while the answered picture slowly grows
    // into the centre; it glides back when the child moves on (Next / replay).
    val reveal by animateFloatAsState(
        if (game.answer == AnswerState.Correct) 1f else 0f,
        tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "reveal",
    )
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val pic = minOf(w * 0.215f, h * 0.24f)
        val vowel = pic * 1.05f
        // Screen-order positions (centre x, centre y) as fractions: four on top, one each side of the vowel circles,
        // four below.
        // Level 6 has only 7 pictures (ஔ has two words): three on top, one each side, two below.
        val spots = if (game.level.items.size <= 7) {
            listOf(
                0.2f to 0.14f, 0.5f to 0.12f, 0.8f to 0.14f,
                0.11f to 0.5f, 0.89f to 0.5f,
                0.33f to 0.86f, 0.67f to 0.86f,
            )
        } else {
            listOf(
                0.125f to 0.15f, 0.375f to 0.13f, 0.625f to 0.13f, 0.875f to 0.15f,
                0.11f to 0.5f, 0.89f to 0.5f,
                0.125f to 0.85f, 0.375f to 0.87f, 0.625f to 0.87f, 0.875f to 0.85f,
            )
        }
        val vowelSpots = listOf(0.36f to 0.5f, 0.64f to 0.5f)

        game.level.vowels.forEachIndexed { i, letter ->
            val (fx, fy) = vowelSpots.getOrElse(i) { 0.5f to 0.5f }
            VowelCircle(
                letter = letter,
                color = if (i == 0) VowelPink else VowelBlue,
                glow = hintVowel == letter,
                sizePx = vowel,
                center = Offset(fx * w, fy * h),
                fade = 1f - reveal,
            )
        }
        val middle = Offset(w / 2f, h / 2f)
        // Grown size: most of the picture area, as a multiple of the normal (selected = 1.1x) size.
        val grow = (minOf(w, h) * 0.72f) / (pic * 1.1f)
        game.level.items.forEachIndexed { i, item ->
            val (fx, fy) = spots.getOrElse(i) { 0.5f to 0.5f }
            val isSelected = game.selected == i
            val lift = sin(phase + i * 1.3f) * pic * 0.025f * (1f - reveal)
            val home = Offset(fx * w, fy * h + lift)
            PictureCard(
                item = item,
                sizePx = pic,
                center = if (isSelected) home + (middle - home) * reveal else home,
                // All pictures look the same until the answer is correct (no hint which picture is the answer);
                // only then does the answered picture get its gold ring and grow into the centre.
                selected = isSelected && game.answer == AnswerState.Correct,
                completed = i in game.completed,
                dimmed = false,
                zoom = if (isSelected) 1f + (grow - 1f) * reveal else 1f,
                fade = if (isSelected) 1f else 1f - reveal,
                showRays = reveal < 0.05f,
                onTap = { if (reveal < 0.5f || isSelected) onPick(i) },
            )
        }
    }
}

@Composable
private fun VowelCircle(letter: String, color: Color, glow: Boolean, sizePx: Float, center: Offset, fade: Float = 1f) {
    val density = LocalDensity.current
    val pulse by animateFloatAsState(if (glow) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "vowelGlow")
    val sizeDp = with(density) { sizePx.toDp() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - sizePx / 2).roundToInt(), (center.y - sizePx / 2).roundToInt()) }
            .size(sizeDp)
            .graphicsLayer { scaleX = pulse * (0.85f + 0.15f * fade); scaleY = scaleX; alpha = fade }
            .shadow(if (glow) 30.dp else 18.dp, CircleShape, ambientColor = color, spotColor = color)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF2A1F6E), Color(0xFF141A4A))))
            .border(if (glow) 6.dp else 4.dp, if (glow) SelectGold else color, CircleShape)
            .semantics { contentDescription = SchoolStrings.letterLabel(letter) },
    ) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Black, fontSize = with(density) { (sizePx * 0.34f).toSp() }, maxLines = 1)
    }
}

@Composable
private fun PictureCard(
    item: MissingVowelItem,
    sizePx: Float,
    center: Offset,
    selected: Boolean,
    completed: Boolean,
    dimmed: Boolean,
    zoom: Float,
    fade: Float,
    showRays: Boolean,
    onTap: () -> Unit,
) {
    val density = LocalDensity.current
    val picture by produceState<ImageBitmap?>(null, item.image) { value = loadLessonPicture(item.image) }
    val scale by animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "pickScale")
    val dim by animateFloatAsState(if (dimmed) 0.8f else 1f, label = "pickDim")
    val sizeDp = with(density) { sizePx.toDp() }
    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - sizePx / 2).roundToInt(), (center.y - sizePx / 2).roundToInt()) }
            .size(sizeDp)
            .graphicsLayer {
                scaleX = scale * zoom
                scaleY = scale * zoom
                alpha = dim * fade
            },
    ) {
        if (selected && showRays) SelectionRays(Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .shadow(if (selected) 26.dp else 10.dp, CircleShape, ambientColor = if (selected) SelectGold else Color.Black, spotColor = if (selected) SelectGold else Color.Black)
                .clip(CircleShape)
                .background(Cream)
                .border(if (selected) 6.dp else 4.dp, if (selected) SelectGold else if (completed) Correct else Color.White, CircleShape)
                .clickable(role = Role.Button, onClick = onTap)
                .semantics {
                    role = Role.Button
                    this.selected = selected
                    contentDescription = SchoolStrings.objectLabel(item.meaning) + if (completed) ", ${item.word}" else ""
                    onClick { onTap(); true }
                },
        ) {
            picture?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().scale(1.1f)) }
        }
        if (completed) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(with(density) { (sizePx * 0.28f).toDp() })
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Correct)
                    .border(2.dp, Color.White, CircleShape),
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.65f))
            }
        }
    }
}

/** The three short gold strokes above the selected picture (from the design). */
@Composable
private fun SelectionRays(modifier: Modifier) {
    val glow = rememberInfiniteTransition(label = "rays")
    val a by glow.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "raysAlpha")
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        listOf(-62f, -48f, -34f).forEach { deg ->
            val rad = deg * PI.toFloat() / 180f
            val from = c + Offset(cos(rad), sin(rad)) * (r * 1.12f)
            val to = c + Offset(cos(rad), sin(rad)) * (r * 1.32f)
            drawLine(SelectGold.copy(alpha = a), from, to, strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/** Small celebration after the last question of a level. */
@Composable
private fun LevelDoneCard(level: Int, stars: Int, onPlayAgain: () -> Unit, onNextLevel: (() -> Unit)?, modifier: Modifier) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    val shape = RoundedCornerShape(28.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(pop.value)
            .fillMaxWidth()
            .shadow(24.dp, shape, spotColor = SelectGold)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF243380), Color(0xFF151D55))))
            .border(2.dp, PanelBorder, shape)
            .padding(22.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            listOf(34.dp, 48.dp, 34.dp).forEach { s -> Icon(Icons.Filled.Star, null, tint = SelectGold, modifier = Modifier.size(s)) }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            SchoolStrings.levelDone(level),
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        Text(SchoolStrings.starsLabel(stars), color = TwilightPalette.mist, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        if (onNextLevel != null) {
            PillButton(
                text = SchoolStrings.nextLevel(),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                iconTint = SelectGold,
                style = PillStyle.Purple,
                enabled = true,
                onClick = onNextLevel,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }
        PillButton(
            text = SchoolStrings.playAgain(),
            icon = Icons.Filled.Refresh,
            iconTint = SelectGold,
            style = if (onNextLevel != null) PillStyle.Outline else PillStyle.Purple,
            enabled = true,
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------- Bottom puzzle panel ----------

@Composable
private fun PuzzlePanel(
    game: MissingVowelGame,
    message: Pair<String, Boolean>?,
    onChoose: (String) -> Unit,
    onHint: () -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier,
) {
    val item = game.selectedItem
    val shape = RoundedCornerShape(30.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .shadow(20.dp, shape, ambientColor = Color(0xFF8F6BFF), spotColor = Color(0xFF8F6BFF))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2766), Color(0xFF121A4D))))
            .border(2.dp, PanelBorder, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        // Instruction strip + sound.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(48.dp))
            Text(
                message?.first ?: SchoolStrings.completeTheWord(),
                color = when (message?.second) {
                    true -> Color(0xFF1E7A43)
                    false -> Color(0xFFB2471F)
                    else -> InkNavy
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Cream, CreamDeep)))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            Spacer(Modifier.width(8.dp))
            // Sound: wired to narration in the polish phase (shown now to match the design).
            RoundIconButton(Icons.AutoMirrored.Filled.VolumeUp, SchoolStrings.soundLabel(), Color.White) {}
        }
        Spacer(Modifier.height(12.dp))
        WordSlot(item = item, chosen = game.chosen, answer = game.answer)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
            game.level.choices.forEach { letter ->
                LetterTile(
                    letter = letter,
                    picked = game.chosen == letter,
                    enabled = item != null && game.answer != AnswerState.Correct,
                    onClick = { onChoose(letter) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            PillButton(
                text = SchoolStrings.hintLabel(),
                icon = Icons.Filled.Lightbulb,
                iconTint = SelectGold,
                style = PillStyle.Outline,
                enabled = item != null && game.answer != AnswerState.Correct,
                onClick = onHint,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            PillButton(
                text = SchoolStrings.checkAnswer(),
                icon = Icons.Filled.Check,
                iconTint = CheckPurpleBottom,
                style = PillStyle.Purple,
                enabled = game.chosen != null && game.answer != AnswerState.Correct,
                onClick = onCheck,
                modifier = Modifier.weight(1.55f),
                trailingIconInCircle = true,
            )
            Spacer(Modifier.width(8.dp))
            PillButton(
                text = SchoolStrings.nextLabel(),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                iconTint = Color.White,
                style = PillStyle.Outline,
                enabled = game.answer == AnswerState.Correct,
                onClick = onNext,
                trailingIcon = true,
                modifier = Modifier.weight(1.1f),
            )
        }
    }
}

/** "[?] டு" — the slot for the missing vowel, then the rest of the word. Shakes when wrong; shows the word when right. */
@Composable
private fun WordSlot(item: MissingVowelItem?, chosen: String?, answer: AnswerState) {
    val shake = remember { Animatable(0f) }
    val sparkle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(answer) {
        when (answer) {
            AnswerState.Wrong -> for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(55))
            AnswerState.Correct -> {
                sparkle.snapTo(0f)
                sparkle.animateTo(1f, tween(900))
            }
            AnswerState.Idle -> Unit
        }
    }
    val pulse by animateFloatAsState(if (answer == AnswerState.Correct) 1.06f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "wordPulse")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth(0.82f)
            .heightIn(min = 92.dp)
            .scale(pulse)
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Cream, CreamDeep)))
            .border(2.dp, if (answer == AnswerState.Correct) Correct else Color.White.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = when {
                    item == null -> SchoolStrings.missingSubtitle()
                    answer == AnswerState.Correct -> item.word
                    else -> "${chosen ?: "?"} ${item.rest}"
                }
            }
            .padding(vertical = 10.dp),
    ) {
        if (item == null) {
            Text(SchoolStrings.missingSubtitle(), color = InkNavy, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        } else if (answer == AnswerState.Correct) {
            // Completed: the whole word as one piece of text (no gap where the slot was).
            FitWordText(item.word)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(shake.value.roundToInt(), 0) }
                        .size(width = 76.dp, height = 72.dp),
                ) {
                    if (answer != AnswerState.Correct) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRoundRect(
                                SlotPurple,
                                cornerRadius = CornerRadius(14.dp.toPx()),
                                style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                            )
                        }
                    }
                    AnimatedContent(
                        targetState = chosen,
                        transitionSpec = { (scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.4f) + fadeIn()) togetherWith fadeOut() },
                        label = "slotLetter",
                    ) { letter ->
                        Text(
                            letter ?: "?",
                            color = when {
                                letter == null -> SlotPurple
                                answer == AnswerState.Correct -> InkNavy
                                else -> TileText
                            },
                            fontSize = if (letter == null) 40.sp else 50.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                FitWordText(item.rest)
            }
            // Brief gold sparkle around the completed word.
            if (sparkle.value in 0.01f..0.99f) {
                Canvas(Modifier.matchParentSize()) {
                    val t = sparkle.value
                    listOf(0.12f to 0.25f, 0.88f to 0.3f, 0.2f to 0.8f, 0.82f to 0.78f, 0.5f to 0.12f).forEachIndexed { i, (fx, fy) ->
                        val r = (6 + i % 3 * 3).dp.toPx() * (1f - t)
                        drawCircle(SelectGold.copy(alpha = 1f - t), radius = r, center = Offset(fx * size.width, fy * size.height - t * 18.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterTile(letter: String, picked: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else if (picked) 1.04f else 1f, spring(dampingRatio = 0.5f), label = "tile")
    val shape = RoundedCornerShape(22.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 76.dp)
            .scale(scale)
            .alpha(if (enabled || picked) 1f else 0.6f)
            .shadow(if (picked) 16.dp else 8.dp, shape, spotColor = if (picked) SelectGold else Color.Black)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(TileGoldTop, TileGoldBottom)))
            .border(if (picked) 4.dp else 2.dp, if (picked) Color.White else Color(0xFFFFF0B8), shape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = SchoolStrings.letterLabel(letter)
                selected = picked
                if (!enabled) disabled()
            },
    ) {
        Text(letter, color = TileText, fontSize = 40.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

/**
 * Word text on one line that shrinks until it fits the space it gets, so long words (ஒட்டகச்சிவிங்கி,
 * உருளைக்கிழங்கு) are never cut off on a narrow phone. Short words stay at [maxSize]. Not drawn until it fits,
 * so the child never sees a clipped word flash.
 */
@Composable
private fun FitWordText(text: String, maxSize: TextUnit = 50.sp, minSize: TextUnit = 18.sp) {
    var size by remember(text, maxSize) { mutableStateOf(maxSize) }
    var fits by remember(text, maxSize) { mutableStateOf(false) }
    Text(
        text,
        color = InkNavy,
        fontSize = size,
        fontWeight = FontWeight.Black,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.drawWithContent { if (fits) drawContent() },
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && size.value > minSize.value) {
                size = (size.value * 0.9f).coerceAtLeast(minSize.value).sp
            } else {
                fits = true
            }
        },
    )
}

private enum class PillStyle { Outline, Purple }

@Composable
private fun PillButton(
    text: String,
    icon: ImageVector,
    iconTint: Color,
    style: PillStyle,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: Boolean = false,
    trailingIconInCircle: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .then(
                if (style == PillStyle.Purple) {
                    Modifier
                        .shadow(if (enabled) 14.dp else 0.dp, shape, spotColor = CheckPurpleTop)
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(CheckPurpleTop, CheckPurpleBottom)))
                        .border(1.5.dp, Color(0xFFE2B6FF), shape)
                } else {
                    Modifier
                        .clip(shape)
                        .background(Color(0xFF1A2466))
                        .border(1.5.dp, Color(0xFF7D8BFF).copy(alpha = 0.7f), shape)
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
    ) {
        if (!trailingIcon && !trailingIconInCircle) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
        }
        // Tamil labels shrink a little to fit instead of being cut off.
        BoxWithConstraints(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val base = TextStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            val style = remember(text, maxWidth) {
                val needed = measurer.measure(text, base, maxLines = 1, softWrap = false).size.width
                val room = with(density) { maxWidth.toPx() }
                if (needed <= room || needed == 0) base else base.copy(fontSize = (15f * room / needed).coerceAtLeast(10f).sp)
            }
            Text(text, style = style, maxLines = 1, softWrap = false)
        }
        if (trailingIcon) {
            Spacer(Modifier.width(6.dp))
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        if (trailingIconInCircle) {
            Spacer(Modifier.width(8.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White)) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
        }
    }
}
