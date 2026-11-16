package com.tamixa.ui.screen.school

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Shared building blocks of the "letter + five pictures" pages (Class 1 Tamil எழுத்தும் படமும், Class 1 English
 * Letters and Pictures). Moved unchanged from the Tamil screen; the optional tap / entrance animations are off unless
 * a caller asks for them, so the Tamil page looks and behaves exactly as before.
 */

internal val SchoolGutter = 16.dp

/** Soft accent per letter (cycled), used for the letter glow and the first letter of each word. */
private val LetterAccents = listOf(
    Color(0xFFFF8FB1), Color(0xFF7FD3FF), Color(0xFF9BE58F), Color(0xFFFFD36E),
    Color(0xFFC59BFF), Color(0xFFFFA97A),
)

internal fun letterAccentFor(index: Int) = LetterAccents[index % LetterAccents.size]

internal fun Modifier.schoolGlass(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    this
        .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.5f), TwilightPalette.gold.copy(alpha = 0.1f))), shape)

@Composable
internal fun LetterPicturesTopBar(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = SchoolGutter, top = 4.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), tint = TwilightPalette.ivory)
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TwilightPalette.mist)
        }
    }
}

@Composable
internal fun SchoolLoadingOrError(loading: Boolean) {
    Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
        if (loading) {
            CircularProgressIndicator(color = TwilightPalette.gold)
        } else {
            Text(SchoolStrings.contentLoadFailed(), color = TwilightPalette.mist, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * The big letter card. [content] gets the card side so the letter can size itself. With [onTap] the card is tappable
 * (soft scale + brief border pulse); with [animateIn] it gently grows in when [pageKey] changes. Both off by default.
 */
@Composable
internal fun LetterCard(
    accent: Color,
    pageKey: Any? = null,
    description: String? = null,
    onTap: (() -> Unit)? = null,
    animateIn: Boolean = false,
    content: @Composable BoxScope.(side: Dp) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val tapScale = remember { Animatable(1f) }
    val pulse = remember { Animatable(0f) }
    val enter = remember(pageKey) { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(pageKey) { if (animateIn) enter.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Scales with the screen: ~46% of the width, within sensible limits.
        val side = (maxWidth * 0.46f).coerceIn(150.dp, 260.dp)
        val shape = RoundedCornerShape(36.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(side)
                .graphicsLayer {
                    val s = tapScale.value * (0.9f + 0.1f * enter.value)
                    scaleX = s
                    scaleY = s
                    alpha = enter.value
                }
                .shadow(18.dp, shape, spotColor = accent)
                .clip(shape)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), TwilightPalette.glassStrong, TwilightPalette.glass)))
                .border((2f + 4f * pulse.value).dp, accent.copy(alpha = 0.7f + 0.3f * pulse.value), shape)
                .then(
                    if (onTap != null) {
                        Modifier.clickable(role = Role.Button) {
                            onTap()
                            scope.launch {
                                tapScale.animateTo(1.06f, tween(140))
                                tapScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                            }
                            scope.launch {
                                pulse.snapTo(1f)
                                pulse.animateTo(0f, tween(900))
                            }
                        }
                    } else {
                        Modifier
                    },
                )
                .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        ) {
            content(side)
        }
    }
}

/** Five pictures: 3 + 2 on phones, one row of 5 on wide screens. */
@Composable
internal fun <T> PictureWordGrid(items: List<T>, card: @Composable (index: Int, item: T, modifier: Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = if (maxWidth >= 600.dp) 5 else 3
        val gap = 10.dp
        val cardWidth: Dp = (maxWidth - gap * (perRow - 1)) / perRow
        Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            items.chunked(perRow).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEachIndexed { i, item -> card(rowIndex * perRow + i, item, Modifier.width(cardWidth)) }
                }
            }
        }
    }
}

/**
 * One picture word: cream picture box + the word, its first letter(s) [prefix] in [accent]. Optional extras (off by
 * default): [onTap] makes it tappable with a gentle press / grow-and-return; [highlighted] gives it an accent border and
 * underlines the first letter; [appearDelayMs] fades it in after that delay (staggered entrance) for [pageKey].
 */
@Composable
internal fun PictureWordCard(
    word: String,
    prefix: String,
    accent: Color,
    description: String,
    imageKey: String,
    loadPicture: suspend () -> ImageBitmap?,
    modifier: Modifier,
    onTap: (() -> Unit)? = null,
    highlighted: Boolean = false,
    pageKey: Any? = null,
    appearDelayMs: Int? = null,
) {
    val picture by produceState<ImageBitmap?>(null, imageKey) { value = loadPicture() }
    val scope = rememberCoroutineScope()
    val bump = remember { Animatable(1f) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.96f else 1f, label = "wordPress")
    val enter = remember(pageKey) { Animatable(if (appearDelayMs != null) 0f else 1f) }
    LaunchedEffect(pageKey) {
        if (appearDelayMs != null) {
            delay(appearDelayMs.toLong())
            enter.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
    }
    val density = LocalDensity.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                val s = press * bump.value
                scaleX = s
                scaleY = s
                alpha = enter.value
                translationY = (1f - enter.value) * with(density) { 14.dp.toPx() }
            }
            .schoolGlass(shape)
            .then(if (highlighted) Modifier.border(2.dp, accent, shape) else Modifier)
            .then(
                if (onTap != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                        onTap()
                        scope.launch {
                            bump.animateTo(1.08f, tween(180, easing = FastOutSlowInEasing))
                            bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow))
                        }
                    }
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFF6E8)),
        ) {
            val bitmap = picture
            if (bitmap != null) {
                Image(bitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                // Placeholder until the artwork is added: a picture icon.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Image, null, tint = Color(0xFFCBB89A), modifier = Modifier.size(28.dp))
                    Text(SchoolStrings.pictureComingSoon(), color = Color(0xFF9C8B70), fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // The first letter of the word is highlighted (as in the textbook); long words shrink to one line instead of
        // breaking in the middle of a word.
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 28.dp).padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
            SchoolFitText(
                buildAnnotatedString {
                    if (prefix.isNotEmpty() && word.startsWith(prefix)) {
                        withStyle(SpanStyle(color = accent, textDecoration = if (highlighted) TextDecoration.Underline else null)) { append(prefix) }
                        append(word.removePrefix(prefix))
                    } else {
                        append(word)
                    }
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = TwilightPalette.ivory),
                maxWidth = maxWidth - 4.dp,
            )
        }
    }
}

/** One line of text, scaled down (never up) so it fits [maxWidth]. */
@Composable
internal fun SchoolFitText(text: AnnotatedString, style: TextStyle, maxWidth: Dp) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fitted = remember(text, style, maxWidth) {
        val measured = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        val available = with(density) { maxWidth.toPx() }
        if (measured <= available || measured == 0) style else style.copy(fontSize = style.fontSize * (available / measured))
    }
    Text(text, style = fitted, maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
}

/** Previous / position / Next bar. A null label disables that side (first / last page). */
@Composable
internal fun LetterPrevNextBar(
    previousLetter: String?,
    nextLetter: String?,
    position: Int,
    count: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(TwilightPalette.night.copy(alpha = 0.6f))
            .padding(horizontal = SchoolGutter, vertical = 10.dp),
    ) {
        NavButton(
            label = SchoolStrings.previous(),
            letter = previousLetter,
            forward = false,
            onClick = onPrevious,
            modifier = Modifier.weight(1f),
        )
        Text(
            "$position / $count",
            color = TwilightPalette.mist,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        NavButton(
            label = SchoolStrings.next(),
            letter = nextLetter,
            forward = true,
            onClick = onNext,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NavButton(label: String, letter: String?, forward: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val enabled = letter != null
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .then(
                if (enabled) {
                    Modifier.background(Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep)))
                } else {
                    Modifier.background(TwilightPalette.glass).border(1.dp, TwilightPalette.mist.copy(alpha = 0.2f), shape)
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = if (letter != null) "$label: $letter" else label }
            .padding(horizontal = 12.dp),
    ) {
        val color = if (enabled) TwilightPalette.goldText else TwilightPalette.mist.copy(alpha = 0.4f)
        if (!forward) Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            if (letter != null) "$label $letter" else label,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        if (forward) Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = color, modifier = Modifier.size(20.dp))
    }
}
