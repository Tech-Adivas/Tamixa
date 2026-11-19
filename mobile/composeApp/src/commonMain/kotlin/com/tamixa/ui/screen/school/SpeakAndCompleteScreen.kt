package com.tamixa.ui.screen.school

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.school.LocalSpeechServicesFactory
import com.tamixa.school.RetryReason
import com.tamixa.school.SpeakAndCompleteController
import com.tamixa.school.SpeakPhase
import com.tamixa.school.SpeakState
import com.tamixa.school.SpeakingLesson
import com.tamixa.school.SpeakingLessons
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.theme.TwilightPalette
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/*
 * Class 1 → English → Speak & Complete (prototype: A for Apple). Renders [SpeakState] from
 * [SpeakAndCompleteController]; all narration, listening and answer checking live in the controller and the platform
 * [com.tamixa.school.SpeechServices]. On-screen text is English on purpose (this is the English lesson).
 */

private val SpeakPink = Color(0xFFFF8FB1)
private val SpeakBlue = Color(0xFF6FC3FF)
private val PicturePaper = Color(0xFFFFF8EC)
private const val TAG = "SpeakAndComplete"

/** Topic card for [SchoolEnglishTopicsScreen]. */
@Composable
internal fun SpeakTopicCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .schoolGlass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "Speak and Complete, A for …" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(SpeakPink, Color(0xFFB04A7A)))),
        ) {
            Icon(Icons.Filled.Mic, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Speak & Complete", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text("A for … — say the word!", style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun SpeakAndCompleteScreen(onBack: () -> Unit) {
    val lesson = SpeakingLessons.all.first()
    val speech = LocalSpeechServicesFactory.current()
    val scope = rememberCoroutineScope()
    val controller = remember(lesson, speech) {
        SpeakAndCompleteController(
            lesson = lesson,
            speech = speech,
            scope = scope,
            playReward = { MemorySound.play(MemoryTone.Complete) },
            log = { TamixaLog.i(TAG, it) },
        )
    }
    DisposableEffect(controller) { onDispose { controller.dispose() } }
    // Let the entrance animation settle before Tamixa speaks.
    LaunchedEffect(controller) {
        delay(600)
        controller.start()
    }
    val state by controller.state.collectAsState()
    val micLevel by controller.micLevel.collectAsState()
    val picture = rememberLessonPicture(lesson)

    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 20.dp),
        ) {
            LetterPicturesTopBar(
                title = "Speak & Complete",
                subtitle = "${SpeakingLessons.position(lesson)}/${SpeakingLessons.TOTAL_LETTERS}",
                onBack = onBack,
            )
            Spacer(Modifier.height(8.dp))
            if (state.phase == SpeakPhase.Completed) {
                CompletionCard(lesson, state, onPlayAgain = controller::restart, onBack = onBack, modifier = Modifier.padding(horizontal = SchoolGutter, vertical = 24.dp))
            } else {
                LetterCard(lesson, pulsing = state.narrating && state.phase == SpeakPhase.SpeakingPrompt)
                Spacer(Modifier.height(16.dp))
                PictureCard(picture, lesson, state)
                Spacer(Modifier.height(14.dp))
                PromptText(lesson, state)
                Spacer(Modifier.height(12.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.height(120.dp)) {
                    if (state.phase == SpeakPhase.Correct) StarReward() else MicIndicator(state.phase, micLevel)
                }
                StatusText(state)
                if (speech != null && !speech.hasMicPermission() && state.phase in setOf(SpeakPhase.Idle, SpeakPhase.SpeakingPrompt)) {
                    Text(
                        "Tamixa will ask to use the microphone to hear your answer. Nothing is recorded or saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TwilightPalette.mist,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = SchoolGutter * 2, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Actions(state, controller, modifier = Modifier.padding(horizontal = SchoolGutter))
            }
        }
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun rememberLessonPicture(lesson: SpeakingLesson): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, lesson.imageAsset) {
        value = runCatching { Res.readBytes(lesson.imageAsset).decodeToImageBitmap() }
            .onFailure { TamixaLog.w(TAG, "No picture for ${lesson.imageAsset}") }
            .getOrNull()
    }
    return bitmap
}

// ---------- Letter + picture ----------

@Composable
private fun LetterCard(lesson: SpeakingLesson, pulsing: Boolean) {
    val entrance = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    val pulse = rememberInfiniteTransition(label = "letterPulse")
    val pulseScale by pulse.animateFloat(1f, 1.05f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .scale(entrance.value * if (pulsing) pulseScale else 1f)
            .graphicsLayer { alpha = entrance.value.coerceIn(0f, 1f) }
            .shadow(16.dp, RoundedCornerShape(28.dp), spotColor = SpeakBlue)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(2.dp, Brush.linearGradient(listOf(SpeakBlue, SpeakPink)), RoundedCornerShape(28.dp))
            .padding(horizontal = 36.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Letter ${lesson.letter} ${lesson.lowercaseLetter}" },
    ) {
        Text(lesson.letter, color = TwilightPalette.goldBright, fontSize = 84.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif)
        Spacer(Modifier.width(18.dp))
        Text(lesson.lowercaseLetter, color = TwilightPalette.ivory, fontSize = 70.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
    }
}

@Composable
private fun PictureCard(picture: ImageBitmap?, lesson: SpeakingLesson, state: SpeakState) {
    val float = rememberInfiniteTransition(label = "float")
    val floatY by float.animateFloat(-6f, 6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "floatY")
    val bounce = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    val correct = state.phase == SpeakPhase.Correct
    LaunchedEffect(correct) {
        if (correct) {
            bounce.animateTo(1.18f, tween(180))
            bounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    // Gentle "try again" wiggle, once per miss.
    LaunchedEffect(state.phase, state.attempts) {
        if (state.phase == SpeakPhase.Retry && state.retryReason != RetryReason.Interrupted) {
            shake.animateTo(0f, keyframes { durationMillis = 420; -8f at 70; 8f at 160; -5f at 250; 4f at 330; 0f at 420 })
        }
    }
    val listening = state.phase == SpeakPhase.Listening
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(x = shake.value.dp, y = floatY.dp)
            .scale(bounce.value * if (listening) 1.04f else 1f)
            .size(190.dp)
            .shadow(14.dp, RoundedCornerShape(32.dp))
            .clip(RoundedCornerShape(32.dp))
            .background(PicturePaper)
            .border(if (correct || listening) 4.dp else 2.dp, if (correct) TwilightPalette.gold else if (listening) SpeakPink else SpeakBlue.copy(alpha = 0.6f), RoundedCornerShape(32.dp))
            // The word is not announced before the child answers.
            .semantics { contentDescription = if (state.answerRevealed) lesson.expectedWord else "A picture. What is it?" },
    ) {
        if (picture != null) Image(picture, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else CircularProgressIndicator(color = SpeakBlue, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun PromptText(lesson: SpeakingLesson, state: SpeakState) {
    AnimatedContent(
        targetState = state.answerRevealed,
        transitionSpec = { (fadeIn(tween(350)) + scaleIn(initialScale = 0.85f)) togetherWith fadeOut(tween(150)) },
        label = "prompt",
    ) { revealed ->
        Text(
            buildAnnotatedString {
                append("${lesson.letter} for ")
                if (revealed) withStyle(SpanStyle(color = SpeakPink)) { append(lesson.expectedWord) } else append("…")
                if (revealed) append("!")
            },
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.ivory,
            modifier = Modifier.semantics { heading() },
        )
    }
}

// ---------- Microphone + reward ----------

@Composable
private fun MicIndicator(phase: SpeakPhase, level: Float) {
    val listening = phase == SpeakPhase.Listening
    val processing = phase == SpeakPhase.Processing
    val rings = rememberInfiniteTransition(label = "micRings")
    val ring by rings.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "ring")
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
        if (listening) {
            // Two expanding rings; the voice level makes them a little bigger.
            listOf(ring, (ring + 0.5f) % 1f).forEach { p ->
                Box(
                    Modifier
                        .size(76.dp)
                        .scale(1f + p * (0.45f + level * 0.25f))
                        .graphicsLayer { alpha = (1f - p) * 0.55f }
                        .border(3.dp, SpeakPink, CircleShape),
                )
            }
        }
        if (processing) CircularProgressIndicator(color = SpeakBlue, strokeWidth = 4.dp, modifier = Modifier.size(92.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(
                    when {
                        listening -> Brush.linearGradient(listOf(SpeakPink, Color(0xFFD35D8C)))
                        processing -> Brush.linearGradient(listOf(SpeakBlue, Color(0xFF2F7FC1)))
                        else -> Brush.linearGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass))
                    },
                )
                .border(2.dp, if (listening || processing) Color.White.copy(alpha = 0.8f) else TwilightPalette.mist.copy(alpha = 0.3f), CircleShape),
        ) {
            Icon(
                Icons.Filled.Mic,
                contentDescription = if (listening) "Listening" else null,
                tint = if (listening || processing) Color.White else TwilightPalette.mist.copy(alpha = 0.6f),
                modifier = Modifier.size(38.dp),
            )
        }
    }
}

@Composable
private fun StarReward() {
    val pop = remember { Animatable(0f) }
    val sparkle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
        sparkle.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp).semantics { contentDescription = "Gold star" }) {
        // A brief ring of small sparkles moving out and fading.
        repeat(6) { i ->
            val angle = i * 60.0 * kotlin.math.PI / 180.0
            val r = 30f + sparkle.value * 26f
            Icon(
                Icons.Filled.Star,
                null,
                tint = TwilightPalette.goldBright,
                modifier = Modifier
                    .offset(x = (kotlin.math.cos(angle) * r).dp, y = (kotlin.math.sin(angle) * r).dp)
                    .size(12.dp)
                    .graphicsLayer { alpha = 1f - sparkle.value },
            )
        }
        Icon(Icons.Filled.Star, null, tint = TwilightPalette.gold, modifier = Modifier.size(72.dp).scale(pop.value))
    }
}

@Composable
private fun StatusText(state: SpeakState) {
    val text = when (state.phase) {
        SpeakPhase.Idle, SpeakPhase.SpeakingPrompt -> "Listen to Tamixa…"
        SpeakPhase.Listening -> SpeakingLessons.YOUR_TURN
        SpeakPhase.Processing -> "Let me think…"
        SpeakPhase.Correct -> "You said it!"
        SpeakPhase.Completed -> ""
        SpeakPhase.Retry -> when (state.retryReason) {
            RetryReason.Silence -> "Let's try again! Say it a little louder."
            RetryReason.PermissionDenied -> "Tamixa needs the microphone to hear you. Ask a grown-up to allow it."
            RetryReason.MicUnavailable -> "Speaking is not available on this device. You can still finish without your voice."
            RetryReason.ServiceError -> "Let's try again! Tamixa could not hear you that time."
            RetryReason.Interrupted -> "Paused. Tap Try again when you are ready."
            else -> SpeakingLessons.TRY_AGAIN
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = if (state.phase == SpeakPhase.Retry) Color(0xFFFFC2A0) else TwilightPalette.goldBright,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = SchoolGutter).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

// ---------- Buttons ----------

@Composable
private fun Actions(state: SpeakState, controller: SpeakAndCompleteController, modifier: Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        when {
            state.phase == SpeakPhase.Correct ->
                SpeakButton("Continue", Icons.AutoMirrored.Filled.ArrowForward, primary = true, onClick = controller::continueAfterSuccess)
            state.showFallback -> {
                SpeakButton("Hear the answer", Icons.AutoMirrored.Filled.VolumeUp, primary = false, onClick = controller::hearAnswer)
                if (state.retryReason != RetryReason.MicUnavailable) {
                    val label = if (state.retryReason == RetryReason.PermissionDenied) "Allow microphone" else "Try speaking again"
                    SpeakButton(label, Icons.Filled.Mic, primary = false, onClick = controller::retry)
                }
                SpeakButton("Continue without voice", Icons.AutoMirrored.Filled.ArrowForward, primary = true, onClick = controller::continueWithoutVoice)
            }
            state.phase == SpeakPhase.Retry ->
                SpeakButton("Try again", Icons.Filled.Mic, primary = true, onClick = controller::retry)
        }
        AnimatedVisibility(visible = state.phase != SpeakPhase.Listening && state.phase != SpeakPhase.Processing) {
            SpeakButton(
                if (state.phase == SpeakPhase.Correct) "Hear it again" else "Hear the question again",
                Icons.Filled.Refresh,
                primary = false,
                onClick = controller::replayPrompt,
            )
        }
    }
}

@Composable
private fun SpeakButton(text: String, icon: ImageVector, primary: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .then(
                if (primary) Modifier.background(Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep)))
                else Modifier.background(TwilightPalette.glass).border(1.dp, SpeakBlue.copy(alpha = 0.6f), shape),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        val color = if (primary) TwilightPalette.goldText else TwilightPalette.ivory
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

// ---------- Completion ----------

@Composable
private fun CompletionCard(lesson: SpeakingLesson, state: SpeakState, onPlayAgain: () -> Unit, onBack: () -> Unit, modifier: Modifier) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(pop.value)
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(28.dp), spotColor = TwilightPalette.gold)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(2.dp, TwilightPalette.gold.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
            .padding(22.dp),
    ) {
        Icon(
            if (state.recognizedByVoice) Icons.Filled.Star else Icons.Filled.MicOff,
            null,
            tint = if (state.recognizedByVoice) TwilightPalette.gold else TwilightPalette.mist,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            lesson.answerPhrase,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.ivory,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (state.recognizedByVoice) "Letter ${lesson.letter} complete. You said it yourself!" else "Letter ${lesson.letter} done. Next time, try saying it out loud!",
            style = MaterialTheme.typography.bodyLarge,
            color = TwilightPalette.mist,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        SpeakButton("Play again", Icons.Filled.Refresh, primary = false, onClick = onPlayAgain)
        Spacer(Modifier.height(10.dp))
        SpeakButton("Back to topics", Icons.AutoMirrored.Filled.ArrowForward, primary = true, onClick = onBack)
    }
}
