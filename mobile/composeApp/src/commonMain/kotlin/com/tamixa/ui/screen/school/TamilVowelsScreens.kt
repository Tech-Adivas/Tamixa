package com.tamixa.ui.screen.school

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.school.TamilVowelsContent
import com.tamixa.school.Vowel
import com.tamixa.school.VowelLesson
import com.tamixa.school.VowelWord
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette

/*
 * Class 1 → தமிழ் → உயிரெழுத்துகள் → எழுத்தும் படமும்: one vowel at a time (big letter + five picture words),
 * Previous / Next between the 12 vowels. Data-driven from [TamilVowelsContent]; no narration, games or animation.
 */

private val Gutter = 16.dp

/** Soft accent per vowel (cycled), used for the letter glow and the first letter of each word. */
private val VowelAccents = listOf(
    Color(0xFFFF8FB1), Color(0xFF7FD3FF), Color(0xFF9BE58F), Color(0xFFFFD36E),
    Color(0xFFC59BFF), Color(0xFFFFA97A),
)

private fun accentFor(index: Int) = VowelAccents[index % VowelAccents.size]

private fun Modifier.glass(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    this
        .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.5f), TwilightPalette.gold.copy(alpha = 0.1f))), shape)

@Composable
private fun TopBar(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = Gutter, top = 4.dp)) {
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
private fun rememberLesson(): Pair<Boolean, VowelLesson?> {
    val state by produceState<Pair<Boolean, VowelLesson?>>(true to null) { value = false to TamilVowelsContent.load() }
    return state
}

@Composable
private fun LoadingOrError(loading: Boolean) {
    Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
        if (loading) {
            CircularProgressIndicator(color = TwilightPalette.gold)
        } else {
            Text(SchoolStrings.contentLoadFailed(), color = TwilightPalette.mist, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

// ---------- Tamil topics (Class 1) ----------

/** Class 1 → தமிழ்: the Tamil topics. For now one topic, உயிரெழுத்துகள். */
@Composable
fun SchoolTamilTopicsScreen(
    grade: Int,
    onBack: () -> Unit,
    onOpenVowels: () -> Unit,
    onOpenMatching: () -> Unit,
    onOpenWriting: () -> Unit,
    onOpenMissingVowel: () -> Unit,
) {
    val (loading, lesson) = rememberLesson()
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 24.dp),
        ) {
            TopBar(title = SchoolStrings.tamil(), subtitle = SchoolStrings.className(grade), onBack = onBack)
            Spacer(Modifier.height(16.dp))
            Text(
                SchoolStrings.topics(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                modifier = Modifier.padding(horizontal = Gutter).semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            if (lesson == null) {
                LoadingOrError(loading)
            } else {
                TopicCard(lesson, onClick = onOpenVowels, modifier = Modifier.padding(horizontal = Gutter))
                Spacer(Modifier.height(12.dp))
                // Topic 2: match letters to pictures.
                MatchingTopicCard(onClick = onOpenMatching, modifier = Modifier.padding(horizontal = Gutter))
                Spacer(Modifier.height(12.dp))
                // Topic 3: handwriting practice.
                WritingTopicCard(onClick = onOpenWriting, modifier = Modifier.padding(horizontal = Gutter))
                Spacer(Modifier.height(12.dp))
                // Topic 4: find the missing vowel.
                MissingVowelTopicCard(onClick = onOpenMissingVowel, modifier = Modifier.padding(horizontal = Gutter))
            }
        }
    }
}

@Composable
private fun TopicCard(lesson: VowelLesson, onClick: () -> Unit, modifier: Modifier) {
    val letters = lesson.vowels.map { it.letter }
    Column(
        modifier
            .fillMaxWidth()
            .glass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${lesson.title}, ${SchoolStrings.letterCount(letters.size)}" }
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFF8A5B), Color(0xFFD9481F)))),
            ) {
                Text("அ", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
                Text(
                    "${SchoolStrings.letterCount(letters.size)} · ${SchoolStrings.letterAndPicture()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TwilightPalette.mist,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(14.dp))
        // All 12 letters as a preview (two rows of six).
        letters.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                row.forEach { letter ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TwilightPalette.night.copy(alpha = 0.55f)),
                    ) {
                        Text(letter, color = accentFor(letters.indexOf(letter)), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------- One vowel: letter + five pictures ----------

/** எழுத்தும் படமும்: one vowel per page; Previous / Next move through all 12. */
@Composable
fun TamilVowelLearningScreen(onBack: () -> Unit) {
    val (loading, lesson) = rememberLesson()
    var index by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(title = lesson?.title ?: SchoolStrings.tamil(), subtitle = SchoolStrings.letterAndPicture(), onBack = onBack)
            if (lesson == null || lesson.vowels.isEmpty()) {
                LoadingOrError(loading)
                return@Column
            }
            val count = lesson.vowels.size
            val current = index.coerceIn(0, count - 1)
            val vowel = lesson.vowels[current]
            val accent = accentFor(current)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                VowelHeading(vowel, accent)
                Spacer(Modifier.height(12.dp))
                BigLetter(vowel.letter, accent)
                Spacer(Modifier.height(16.dp))
                WordPictures(vowel, accent)
                Spacer(Modifier.height(16.dp))
            }
            PrevNextBar(
                previousLetter = lesson.vowels.getOrNull(current - 1)?.letter,
                nextLetter = lesson.vowels.getOrNull(current + 1)?.letter,
                position = current + 1,
                count = count,
                onPrevious = { index = current - 1 },
                onNext = { index = current + 1 },
            )
        }
    }
}

/** "'அ' அறிவோம்" with the letter in the accent colour (like the textbook heading). */
@Composable
private fun VowelHeading(vowel: Vowel, accent: Color) {
    val quoted = "'${vowel.letter}'"
    val text = buildAnnotatedString {
        if (vowel.title.startsWith(quoted)) {
            withStyle(SpanStyle(color = accent)) { append(quoted) }
            append(vowel.title.removePrefix(quoted))
        } else {
            append(vowel.title)
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = TwilightPalette.ivory,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun BigLetter(letter: String, accent: Color) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Scales with the screen: ~46% of the width, within sensible limits.
        val side = (maxWidth * 0.46f).coerceIn(150.dp, 260.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(side)
                .shadow(18.dp, RoundedCornerShape(36.dp), spotColor = accent)
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.28f), TwilightPalette.glassStrong, TwilightPalette.glass),
                    ),
                )
                .border(2.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(36.dp)),
        ) {
            // Wide letters (ஔ) shrink so they stay inside the box.
            FitText(
                AnnotatedString(letter),
                style = TextStyle(color = Color.White, fontWeight = FontWeight.Black, fontSize = (side.value * 0.52f).sp),
                maxWidth = side * 0.82f,
            )
        }
    }
}

/** Five pictures: 3 + 2 on phones, one row of 5 on wide screens. */
@Composable
private fun WordPictures(vowel: Vowel, accent: Color) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val perRow = if (maxWidth >= 600.dp) 5 else 3
        val gap = 10.dp
        val cardWidth: Dp = (maxWidth - gap * (perRow - 1)) / perRow
        Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            vowel.words.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { word -> WordCard(word, vowel.letter, accent, Modifier.width(cardWidth)) }
                }
            }
        }
    }
}

@Composable
private fun WordCard(word: VowelWord, letter: String, accent: Color, modifier: Modifier) {
    val picture by produceState<ImageBitmap?>(null, word.image) { value = TamilVowelsContent.picture(word) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .glass(RoundedCornerShape(18.dp))
            .semantics(mergeDescendants = true) { contentDescription = "${word.word}, ${word.meaning}" }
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
                // Placeholder until the artwork is added: the word's first letter and a picture icon.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Image, null, tint = Color(0xFFCBB89A), modifier = Modifier.size(28.dp))
                    Text(SchoolStrings.pictureComingSoon(), color = Color(0xFF9C8B70), fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // The vowel at the start of the word is highlighted (as in the textbook); long words shrink to one line
        // instead of breaking in the middle of a word.
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 28.dp).padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
            FitText(
                buildAnnotatedString {
                    if (word.word.startsWith(letter)) {
                        withStyle(SpanStyle(color = accent)) { append(letter) }
                        append(word.word.removePrefix(letter))
                    } else {
                        append(word.word)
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
private fun FitText(text: AnnotatedString, style: TextStyle, maxWidth: Dp) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fitted = remember(text, style, maxWidth) {
        val measured = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        val available = with(density) { maxWidth.toPx() }
        if (measured <= available || measured == 0) style else style.copy(fontSize = style.fontSize * (available / measured))
    }
    Text(text, style = fitted, maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
}

@Composable
private fun PrevNextBar(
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
            .padding(horizontal = Gutter, vertical = 10.dp),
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
