package com.tamixa.ui.screen.school

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.school.AlphabetLesson
import com.tamixa.school.AlphabetLetter
import com.tamixa.school.EnglishAlphabetContent
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.theme.TwilightPalette

/*
 * Class 1 → English → Alphabet Learning → Letters and Pictures: same page design as the Tamil எழுத்தும் படமும்
 * (shared components in LetterPicturesComponents.kt), driven by english/alphabet/content.json.
 * Phase 1: letter A, tap animations. Pronunciation (letter name and phonics sound, word audio) comes in Phase 2.
 */

@Composable
private fun rememberAlphabet(): Pair<Boolean, AlphabetLesson?> {
    val state by produceState<Pair<Boolean, AlphabetLesson?>>(true to null) { value = false to EnglishAlphabetContent.load() }
    return state
}

// ---------- English topics (Class 1) ----------

/** Class 1 → English: the English topics. For now one topic, Alphabet Learning. */
@Composable
fun SchoolEnglishTopicsScreen(grade: Int, onBack: () -> Unit, onOpenAlphabet: () -> Unit, onOpenWriting: () -> Unit, onOpenSpeaking: () -> Unit, onOpenLookAndSay: () -> Unit, onOpenMatching: () -> Unit) {
    val (loading, lesson) = rememberAlphabet()
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 24.dp),
        ) {
            LetterPicturesTopBar(title = SchoolStrings.english(), subtitle = SchoolStrings.className(grade), onBack = onBack)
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
                AlphabetTopicCard(lesson, onClick = onOpenAlphabet, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Match letters and pictures (same game as the Tamil topic): A B … Y Z + revision.
                MatchingTopicCard(
                    onClick = onOpenMatching,
                    modifier = Modifier.padding(horizontal = SchoolGutter),
                    levelCount = com.tamixa.school.EnglishMatching.course.count,
                )
                Spacer(Modifier.height(12.dp))
                // Topic 2: handwriting practice (same lesson as the Tamil topic).
                WritingTopicCard(onClick = onOpenWriting, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Topic 3: Speak & Complete ("A for …", the child says the word).
                SpeakTopicCard(onClick = onOpenSpeaking, modifier = Modifier.padding(horizontal = SchoolGutter))
                Spacer(Modifier.height(12.dp))
                // Look and Say: picture scene with tappable word labels.
                LookAndSayTopicCard(onClick = onOpenLookAndSay, modifier = Modifier.padding(horizontal = SchoolGutter))
            }
        }
    }
}

@Composable
private fun AlphabetTopicCard(lesson: AlphabetLesson, onClick: () -> Unit, modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .schoolGlass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${lesson.title}, ${lesson.subtitle}" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6FD3FF), Color(0xFF1E7FD9)))),
        ) {
            Text("Aa", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(lesson.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text(lesson.subtitle, style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

// ---------- One letter: A a + five pictures ----------

/** Letters and Pictures: one letter per page; Previous / Next move through the letters in the content. */
@Composable
fun EnglishLettersScreen(onBack: () -> Unit) {
    val (loading, lesson) = rememberAlphabet()
    var index by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            LetterPicturesTopBar(
                title = lesson?.title ?: SchoolStrings.english(),
                subtitle = lesson?.subtitle,
                onBack = onBack,
            )
            if (lesson == null || lesson.letters.isEmpty()) {
                SchoolLoadingOrError(loading)
                return@Column
            }
            val count = lesson.letters.size
            val current = index.coerceIn(0, count - 1)
            // Short horizontal slide between letters (forward = from the right).
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(260)) { it / 6 * dir } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 6 * dir } + fadeOut(tween(200)))
                },
                label = "letterPage",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                LetterPage(lesson.letters[page], letterAccentFor(page))
            }
            LetterPrevNextBar(
                previousLetter = lesson.letters.getOrNull(current - 1)?.upper,
                nextLetter = lesson.letters.getOrNull(current + 1)?.upper,
                position = current + 1,
                count = count,
                onPrevious = { index = current - 1 },
                onNext = { index = current + 1 },
            )
        }
    }
}

@Composable
private fun LetterPage(letter: AlphabetLetter, accent: Color) {
    // The picture the child tapped last (accent border + underlined first letter); cleared on a new page.
    var selected by rememberSaveable(letter.key) { mutableStateOf(-1) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SchoolGutter),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        LetterHeading(letter, accent)
        Spacer(Modifier.height(12.dp))
        LetterCard(
            accent = accent,
            pageKey = letter.key,
            description = SchoolStrings.letterLabel("${letter.upper} ${letter.lower}"),
            // Phase 2: say the letter name here (and its phonics sound separately).
            onTap = {},
            animateIn = true,
        ) { side ->
            // Uppercase dominant, lowercase a little smaller, on one baseline; shrinks if ever too wide.
            SchoolFitText(
                buildAnnotatedString {
                    append(letter.upper)
                    append(" ")
                    withStyle(SpanStyle(fontSize = (side.value * 0.36f).sp)) { append(letter.lower) }
                },
                style = TextStyle(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = (side.value * 0.48f).sp,
                    textAlign = TextAlign.Center,
                ),
                maxWidth = side * 0.84f,
            )
        }
        Spacer(Modifier.height(16.dp))
        PictureWordGrid(letter.words) { i, word, cardModifier ->
            PictureWordCard(
                word = word.word,
                prefix = letter.upper,
                accent = accent,
                description = word.word,
                imageKey = word.image,
                loadPicture = { EnglishAlphabetContent.picture(word) },
                modifier = cardModifier,
                // Phase 2: say the word here.
                onTap = { selected = i },
                highlighted = selected == i,
                pageKey = letter.key,
                appearDelayMs = 140 + i * 70,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** "Let's learn 'A'" with the quoted letter in the accent colour. */
@Composable
private fun LetterHeading(letter: AlphabetLetter, accent: Color) {
    val quoted = "'${letter.upper}'"
    val text = buildAnnotatedString {
        val at = letter.title.indexOf(quoted)
        if (at >= 0) {
            append(letter.title.substring(0, at))
            withStyle(SpanStyle(color = accent)) { append(quoted) }
            append(letter.title.substring(at + quoted.length))
        } else {
            append(letter.title)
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
