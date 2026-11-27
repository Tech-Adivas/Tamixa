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

@Composable
private fun rememberLesson(): Pair<Boolean, VowelLesson?> {
    val state by produceState<Pair<Boolean, VowelLesson?>>(true to null) { value = false to TamilVowelsContent.load() }
    return state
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
            LetterPicturesTopBar(title = SchoolStrings.tamil(), subtitle = SchoolStrings.className(grade), onBack = onBack)
            Spacer(Modifier.height(16.dp))
            Text(
                SchoolStrings.topics(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                modifier = Modifier.padding(horizontal = SchoolGutter).semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            if (lesson == null) {
                SchoolLoadingOrError(loading)
            } else {
                TopicCard(lesson, onClick = onOpenVowels, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Topic 2: match letters to pictures.
                MatchingTopicCard(onClick = onOpenMatching, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Topic 3: handwriting practice.
                WritingTopicCard(onClick = onOpenWriting, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Topic 4: find the missing vowel.
                MissingVowelTopicCard(onClick = onOpenMissingVowel, modifier = Modifier.padding(horizontal = SchoolGutter))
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
            .schoolGlass()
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
                        Text(letter, color = letterAccentFor(letters.indexOf(letter)), fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
            LetterPicturesTopBar(title = lesson?.title ?: SchoolStrings.tamil(), subtitle = SchoolStrings.letterAndPicture(), onBack = onBack)
            if (lesson == null || lesson.vowels.isEmpty()) {
                SchoolLoadingOrError(loading)
                return@Column
            }
            val count = lesson.vowels.size
            val current = index.coerceIn(0, count - 1)
            val vowel = lesson.vowels[current]
            val accent = letterAccentFor(current)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = SchoolGutter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                VowelHeading(vowel, accent)
                Spacer(Modifier.height(12.dp))
                LetterCard(accent) { side ->
                    // Wide letters (ஔ) shrink so they stay inside the box.
                    SchoolFitText(
                        AnnotatedString(vowel.letter),
                        style = TextStyle(color = Color.White, fontWeight = FontWeight.Black, fontSize = (side.value * 0.52f).sp),
                        maxWidth = side * 0.82f,
                    )
                }
                Spacer(Modifier.height(16.dp))
                PictureWordGrid(vowel.words) { _, word, cardModifier ->
                    PictureWordCard(
                        word = word.word,
                        prefix = vowel.letter,
                        accent = accent,
                        description = "${word.word}, ${word.meaning}",
                        imageKey = word.image,
                        loadPicture = { TamilVowelsContent.picture(word) },
                        modifier = cardModifier,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            LetterPrevNextBar(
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
