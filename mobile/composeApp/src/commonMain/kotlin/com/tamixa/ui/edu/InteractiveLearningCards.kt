package com.tamixa.ui.edu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.platform.PlayClip
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors

/** Dimmed full-screen layer that holds a card above the paused story (taps outside do nothing). */
@Composable
private fun StoryPauseLayer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LearningCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    buttonLabel: String,
    onButton: () -> Unit,
    /** The story character talking to the child (e.g. the alien), shown above the card's content. */
    asker: StoryCharacter? = null,
    apiBaseUrl: String? = null,
    body: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF2A2420),
        border = BorderStroke(2.dp, accent.copy(alpha = 0.8f)),
        modifier = Modifier.padding(20.dp).fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).background(accent.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            asker?.let { CharacterBadge(it, apiBaseUrl) }
            body()
            Button(
                onClick = onButton,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * "கற்றுக்கொள்ளலாம்": the story is paused and the narrator reads a short explanation (written in Admin) before the
 * child answers the question. [onAnswerNow] opens the answers.
 */
@Composable
fun InteractiveLearnCard(
    text: String,
    imageUrl: String?,
    audioUrl: String?,
    answerPrompt: String?,
    onAnswerNow: () -> Unit,
    asker: StoryCharacter? = null,
    apiBaseUrl: String? = null,
) {
    PlayClip(audioUrl)
    StoryPauseLayer {
        LearningCard(
            icon = Icons.Filled.Lightbulb,
            accent = TamixaColors.warmOrange,
            title = Strings.interactiveLearnTitle(),
            buttonLabel = answerPrompt?.trim()?.takeIf { it.isNotBlank() } ?: Strings.interactiveLearnAnswerNow(),
            onButton = onAnswerNow,
            asker = asker,
            apiBaseUrl = apiBaseUrl,
        ) {
            if (!imageUrl.isNullOrBlank()) {
                var failed by remember(imageUrl) { mutableStateOf(false) }
                if (!failed) {
                    coil3.compose.SubcomposeAsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f)),
                        onError = { failed = true },
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                color = Color.White.copy(alpha = 0.95f),
            )
        }
    }
}

/**
 * The story character's reply to the child's answer (spoken). Correct → continue the story; wrong → the gentle
 * correction, then [onContinue] asks the same question again.
 */
@Composable
fun InteractiveReplyCard(
    correct: Boolean,
    answerLabel: String,
    replyText: String?,
    audioUrl: String?,
    onContinue: () -> Unit,
    asker: StoryCharacter? = null,
    apiBaseUrl: String? = null,
    /** Wrong answer: picture of the danger scene (what goes wrong). */
    imageUrl: String? = null,
) {
    PlayClip(audioUrl)
    StoryPauseLayer {
        LearningCard(
            icon = if (correct) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            accent = if (correct) TamixaColors.mintGreen else Color(0xFFE5533D),
            // A wrong answer shows its danger scene: "அச்சச்சோ!", the answer the child picked, what went wrong.
            title = if (correct) answerLabel else Strings.interactiveDangerTitle(),
            buttonLabel = if (correct) Strings.interactiveReplyContinue() else Strings.interactiveReplyTryAgain(),
            onButton = onContinue,
            asker = asker,
            apiBaseUrl = apiBaseUrl,
        ) {
            if (!correct) {
                Text(
                    text = "“$answerLabel”",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.8f),
                )
                if (!imageUrl.isNullOrBlank()) {
                    var failed by remember(imageUrl) { mutableStateOf(false) }
                    if (!failed) {
                        coil3.compose.SubcomposeAsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.06f)),
                            onError = { failed = true },
                        )
                    }
                }
            }
            replyText?.trim()?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                    color = Color.White.copy(alpha = 0.95f),
                )
            }
        }
    }
}

/** A line spoken by the companion (Tamixa) or another character: text, its audio, and who says it. */
data class CompanionLine(val text: String, val audioUrl: String?, val speaker: StoryCharacter?)

/**
 * Tamixa's doubt between two scenes, comic style: Tamixa suddenly pops up from the bottom of the screen, her question
 * appears in a speech cloud (her voice), then the narrator's explanation slides in as a comic caption box, then
 * [onDone] continues the story. Moves to the explanation by itself when her line has played (or on tap).
 */
@Composable
fun InteractiveDoubtCard(
    doubt: CompanionLine,
    explanation: CompanionLine,
    apiBaseUrl: String?,
    onDone: () -> Unit,
) {
    var explaining by remember(doubt.text) { mutableStateOf(false) }
    if (!explaining) {
        PlayClip(doubt.audioUrl, onEnded = { explaining = true })
    } else {
        PlayClip(explanation.audioUrl)
    }
    val reduceMotion = com.tamixa.ui.components.platformIsReduceMotionEnabled()
    // Pop-in: Tamixa springs up from below, then her speech cloud grows out of her.
    val rise = remember(doubt.text) { androidx.compose.animation.core.Animatable(if (reduceMotion) 0f else 1f) }
    val cloud = remember(doubt.text) { androidx.compose.animation.core.Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(doubt.text) {
        if (reduceMotion) return@LaunchedEffect
        rise.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 300f))
        cloud.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 400f))
    }
    val tamixa = doubt.speaker
    val popUrl = remember(tamixa?.popImageUrl, tamixa?.imageUrl, apiBaseUrl) { tamixa?.popUrl(apiBaseUrl) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
      androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Tamixa stands bottom-left (46% of the width); her speech cloud sits just above her head so its tail points
        // at her, and the narrator's caption box goes at the top like a comic panel's caption.
        val tamixaHeight = maxWidth * 0.46f / 0.69f
        androidx.compose.animation.AnimatedVisibility(
            visible = explaining,
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { -it / 3 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 64.dp),
        ) {
            ComicCaptionBox(title = Strings.interactiveNarratorLabel(), text = explanation.text)
        }
        ComicSpeechCloud(
            text = doubt.text,
            speaker = tamixa?.name,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 96.dp + tamixaHeight * 0.9f)
                .graphicsLayer {
                    scaleX = 0.6f + 0.4f * cloud.value
                    scaleY = 0.6f + 0.4f * cloud.value
                    alpha = cloud.value.coerceIn(0f, 1f)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.15f, 1f)
                },
        )
      }
        if (popUrl != null) {
            var failed by remember(popUrl) { mutableStateOf(false) }
            if (!failed) {
                coil3.compose.SubcomposeAsyncImage(
                    model = popUrl,
                    contentDescription = tamixa?.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 96.dp)
                        .fillMaxWidth(0.46f)
                        .aspectRatio(0.69f)
                        .graphicsLayer { translationY = rise.value * size.height * 1.2f },
                    onError = { failed = true },
                )
            }
        }
        Button(
            onClick = { if (explaining) onDone() else explaining = true },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TamixaColors.yellow, contentColor = Color(0xFF2A2420)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 28.dp)
                .fillMaxWidth(0.52f)
                .heightIn(min = 54.dp),
        ) {
            Text(
                text = if (explaining) Strings.interactiveDoubtContinue() else Strings.interactiveDoubtTellMe(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** The character's full-body cut-out for comic pop-ups (falls back to its picture), resolved against the API. */
internal fun StoryCharacter.popUrl(apiBaseUrl: String?): String? =
    (popImageUrl.takeIf { it.isNotBlank() } ?: imageUrl.takeIf { it.isNotBlank() })
        ?.let { raw -> apiBaseUrl?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(it, raw) } ?: raw }

/** Comic speech cloud: white rounded bubble with a tail pointing down-left at the speaker. */
@Composable
internal fun ComicSpeechCloud(text: String, speaker: String?, modifier: Modifier = Modifier) {
    val bubble = Color.White
    val ink = Color(0xFF1E1A17)
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = bubble,
            border = BorderStroke(3.dp, ink),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                speaker?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TamixaColors.purple,
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp),
                    color = ink,
                )
            }
        }
        // The tail: a filled triangle with the same outline, overlapping the bubble's bottom edge.
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .padding(start = 44.dp)
                .size(width = 34.dp, height = 30.dp)
                .graphicsLayer { translationY = -3.dp.toPx() },
        ) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width * 0.12f, size.height)
                close()
            }
            drawPath(path, bubble)
            drawPath(path, ink, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
            // Hide the outline where the tail meets the bubble.
            drawLine(bubble, androidx.compose.ui.geometry.Offset(3.dp.toPx(), 0f), androidx.compose.ui.geometry.Offset(size.width - 3.dp.toPx(), 0f), strokeWidth = 4.dp.toPx())
        }
    }
}

/** Comic narration caption: the narrator's explanation in a yellow box with a small label. */
@Composable
private fun ComicCaptionBox(title: String, text: String) {
    val ink = Color(0xFF1E1A17)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFFFFE9A8),
        border = BorderStroke(3.dp, ink),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TamixaColors.terracotta,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
                color = ink,
            )
        }
    }
}

/** Picture (or first letter) and name of the character talking to the child. */
@Composable
fun CharacterBadge(character: StoryCharacter, apiBaseUrl: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val url = remember(character.imageUrl, apiBaseUrl) {
            character.imageUrl.takeIf { it.isNotBlank() }?.let { raw ->
                apiBaseUrl?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(it, raw) } ?: raw
            }
        }
        var failed by remember(url) { mutableStateOf(false) }
        val avatar = Modifier.size(48.dp).clip(CircleShape)
        if (url != null && !failed) {
            coil3.compose.SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = avatar.background(Color.White.copy(alpha = 0.1f)),
                onError = { failed = true },
            )
        } else {
            Box(modifier = avatar.background(TamixaColors.purple.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
                Text(
                    text = character.name.trim().let { n -> if (n.length > 1 && !n[1].isLetter()) n.take(2) else n.take(1) },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = character.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TamixaColors.yellow,
        )
    }
}

/**
 * Answer step of a learning question: who asks and the question, then the child **tells** the answer — the
 * microphone comes first when voice answers are on (parent setting) — with the answers to tap below as the fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveAnswerCard(
    asker: StoryCharacter?,
    question: String?,
    choices: List<InteractiveChoice>,
    voice: VoiceAnswerInput?,
    onChoice: (InteractiveChoice) -> Unit,
    apiBaseUrl: String?,
    /** After the second wrong answer: Tamixa's hint (text + her voice). */
    hint: CompanionLine? = null,
) {
    // A new order every time the question opens, so the child thinks about the answers, not their position.
    val shownChoices = remember(choices) { choices.shuffled() }
    var answered by remember(choices) { mutableStateOf(false) }
    var voiceSelected by remember(choices) { mutableStateOf<String?>(null) }
    val choose: (InteractiveChoice) -> Unit = { c ->
        if (!answered) {
            answered = true
            onChoice(c)
        }
    }
    StoryPauseLayer {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF2A2420),
            border = BorderStroke(2.dp, TamixaColors.yellow.copy(alpha = 0.8f)),
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                asker?.let { CharacterBadge(it, apiBaseUrl) }
                question?.trim()?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, lineHeight = 30.sp),
                        color = Color.White,
                    )
                }
                voice?.let { v ->
                    VoiceAnswerSection(
                        recorder = v.recorder,
                        choices = choices,
                        sendAnswer = v.send,
                        onSelecting = { voiceSelected = it?.id },
                        onChoice = choose,
                        answered = answered,
                    )
                    Text(
                        text = Strings.interactiveOrTapAnswer(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
                hint?.let { h ->
                    PlayClip(h.audioUrl)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TamixaColors.yellow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TamixaColors.yellow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            h.speaker?.let { CharacterBadge(it, apiBaseUrl) }
                            Text(
                                text = h.text,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                                color = Color.White,
                            )
                        }
                    }
                }
                shownChoices.forEach { c ->
                    Surface(
                        onClick = { choose(c) },
                        enabled = !answered,
                        shape = RoundedCornerShape(16.dp),
                        color = if (voiceSelected == c.id) TamixaColors.yellow.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = c.label,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/** End of a learning story: stars for questions answered right on the first try. */
@Composable
fun InteractiveStarsCard(
    correctFirstTry: Int,
    total: Int,
    message: String?,
    onDone: () -> Unit,
) {
    val text = message?.trim()?.takeIf { it.isNotBlank() }
        ?.replace("{count}", correctFirstTry.toString())
        ?.replace("{total}", total.toString())
        ?: Strings.interactiveStarsDefaultMessage(correctFirstTry, total)
    StoryPauseLayer {
        LearningCard(
            icon = Icons.Filled.Star,
            accent = TamixaColors.yellow,
            title = Strings.interactiveStarsTitle(),
            buttonLabel = Strings.interactiveStarsDone(),
            onButton = onDone,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(total.coerceIn(1, 10)) { i ->
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (i < correctFirstTry) TamixaColors.yellow else Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.size(if (total > 6) 30.dp else 40.dp),
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 26.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The learning-question layers of the story player (kept out of the player's very large composable): the
 * "கற்றுக்கொள்ளலாம்" box, the character's reply to an answer, and the stars at the end.
 */
@Composable
fun InteractiveLearningOverlays(
    graph: InteractiveStoryGraph?,
    currentSegment: InteractiveSegment?,
    apiBaseUrl: String,
    learnVisible: Boolean,
    replyChoice: InteractiveChoice?,
    starsVisible: Boolean,
    correctFirstTry: Int,
    onAnswerNow: () -> Unit,
    onReplyContinue: (InteractiveChoice) -> Unit,
    onStarsDone: () -> Unit,
    /** Answer step of a learning question is open (the player's answer popup for learning questions). */
    answerVisible: Boolean = false,
    voice: VoiceAnswerInput? = null,
    onAnswer: (InteractiveChoice) -> Unit = {},
    /** Tamixa's doubt after the current scene is open; [onDoubtDone] continues the story. */
    doubtVisible: Boolean = false,
    onDoubtDone: () -> Unit = {},
    /** Wrong answers so far to the current question (Tamixa's hint comes after the second). */
    wrongAnswers: Int = 0,
    /** Activity after the current scene is open; [onActivityDone] gets how it ended (stars, skipped). */
    activityVisible: Boolean = false,
    onActivityDone: (com.tamixa.ui.edu.activity.ActivityResult) -> Unit = {},
) {
    if (graph == null) return
    fun segment(id: String?) = id?.let { graph.segments[it] }
    fun audioOf(id: String?) = segment(id)?.audioUrl?.trim()?.takeIf { it.isNotBlank() }
        ?.let { com.tamixa.network.ApiConfig.resolveAudioUrl(apiBaseUrl, it) ?: it }
    fun line(id: String?, speaker: StoryCharacter?) =
        segment(id)?.text?.trim()?.takeIf { it.isNotBlank() }?.let { CompanionLine(it, audioOf(id), speaker) }
    val asker = graph.askerOf(currentSegment)
    if (doubtVisible || learnVisible || answerVisible || replyChoice != null || starsVisible || activityVisible) {
        LaunchedEffect(doubtVisible, learnVisible, answerVisible, replyChoice, starsVisible, activityVisible) {
            com.tamixa.util.TamixaLog.i(
                "InteractivePlayer",
                "overlay shown doubt=$doubtVisible learn=$learnVisible answer=$answerVisible " +
                    "reply=${replyChoice?.id} stars=$starsVisible activity=$activityVisible " +
                    "seg=${currentSegment?.text?.take(20)}",
            )
        }
    }
    if (activityVisible) {
        val handoffSegment = graph.activitySegmentOf(currentSegment)
        val activity = handoffSegment?.activity
        if (handoffSegment != null && activity != null) {
            // Tamixa voices every line; hidden (showTamixa = false) she still speaks, without her pop-up.
            val tamixa = graph.companion?.takeIf { activity.showTamixa }
            com.tamixa.ui.edu.activity.ActivityFlow(
                activity = activity,
                intro = CompanionLine(
                    text = handoffSegment.text.trim().ifBlank { Strings.interactiveActivityStart() },
                    audioUrl = audioOf(currentSegment?.activitySegmentId),
                    speaker = tamixa,
                ),
                retry = line(activity.retrySegmentId, tamixa),
                success = line(activity.doneSegmentId, tamixa),
                completion = line(activity.completionSegmentId, tamixa),
                apiBaseUrl = apiBaseUrl,
                onDone = onActivityDone,
                chapter = remember(graph, currentSegment) {
                    val sceneId = graph.segments.entries.firstOrNull { it.value === currentSegment }?.key
                    val total = graph.segments.values.count { it.kind == null }
                    sceneId?.takeIf { total > 1 }?.let { (graph.scenesBefore(it).size + 1).coerceAtMost(total) to total }
                },
            )
        } else {
            LaunchedEffect(currentSegment) { onActivityDone(com.tamixa.ui.edu.activity.ActivityResult(emptySet(), skipped = true)) }
        }
    }
    if (doubtVisible) {
        val doubt = line(currentSegment?.doubtSegmentId, graph.companion)
        val explanation = line(currentSegment?.explainSegmentId, null)
        if (doubt != null && explanation != null) {
            InteractiveDoubtCard(doubt = doubt, explanation = explanation, apiBaseUrl = apiBaseUrl, onDone = onDoubtDone)
        } else {
            LaunchedEffect(currentSegment) { onDoubtDone() }
        }
    }
    if (learnVisible) {
        val learn = segment(currentSegment?.learnSegmentId)
        InteractiveLearnCard(
            text = learn?.text.orEmpty(),
            imageUrl = learn?.imageUrl?.trim()?.takeIf { it.isNotBlank() }
                ?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(apiBaseUrl, it) },
            audioUrl = audioOf(currentSegment?.learnSegmentId),
            answerPrompt = currentSegment?.answerPrompt,
            onAnswerNow = onAnswerNow,
            asker = asker,
            apiBaseUrl = apiBaseUrl,
        )
    }
    if (answerVisible && currentSegment != null && currentSegment.choices.isNotEmpty()) {
        InteractiveAnswerCard(
            asker = asker,
            question = currentSegment.questionText(),
            choices = currentSegment.choices,
            voice = voice,
            onChoice = onAnswer,
            apiBaseUrl = apiBaseUrl,
            hint = if (wrongAnswers >= 2) line(currentSegment.hintSegmentId, graph.companion) else null,
        )
    }
    replyChoice?.let { ch ->
        InteractiveReplyCard(
            correct = ch.correct == true,
            answerLabel = ch.label,
            replyText = segment(ch.replySegmentId)?.text,
            audioUrl = audioOf(ch.replySegmentId),
            onContinue = { onReplyContinue(ch) },
            asker = asker,
            apiBaseUrl = apiBaseUrl,
            imageUrl = segment(ch.replySegmentId)?.imageUrl?.trim()?.takeIf { it.isNotBlank() }
                ?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(apiBaseUrl, it) },
        )
    }
    if (starsVisible) {
        InteractiveStarsCard(
            correctFirstTry = correctFirstTry,
            total = graph.learningQuestionCount,
            message = graph.reward?.message,
            onDone = onStarsDone,
        )
    }
}

/** State of learning questions in one story playback (one object keeps the story player small). */
class InteractiveLearningState {
    /** "கற்றுக்கொள்ளலாம்" box is open; [learnShownFor] is the scene it was last shown for (once per scene). */
    var learnVisible by mutableStateOf(false)
    var learnShownFor by mutableStateOf<String?>(null)
    /** The answer whose reply card is open. */
    var reply by mutableStateOf<InteractiveChoice?>(null)
    /** Questions answered right on the first try, and questions answered wrong at least once. */
    var firstTryCorrect by mutableStateOf(setOf<String>())
    var missed by mutableStateOf(setOf<String>())
    var starsVisible by mutableStateOf(false)
    var starsShown by mutableStateOf(false)
    /** Tamixa's doubt after a scene is open; [doubtShownFor] is the scene it was last shown for (once per scene). */
    var doubtVisible by mutableStateOf(false)
    var doubtShownFor by mutableStateOf<String?>(null)
    /** Wrong answers per question scene (Tamixa's hint after the second). */
    var wrongAnswers by mutableStateOf(mapOf<String, Int>())
    /** Teaching activity after a scene is open; [activityShownFor] is the scene it was last shown for (once per scene). */
    var activityVisible by mutableStateOf(false)
    var activityShownFor by mutableStateOf<String?>(null)

    /** Opens the teaching activity after scene [sceneId] (closing Tamixa's doubt, if it was open). */
    fun openActivity(sceneId: String) {
        doubtVisible = false
        activityShownFor = sceneId
        activityVisible = true
    }

    /** Activity segments finished in this or an earlier playback (saved progress); they aren't played again. */
    var completedActivities by mutableStateOf(setOf<String>())

    /** Records the activity after scene [sceneId] ([activitySegmentId]): its stars, and that it is finished. */
    fun activityDone(sceneId: String, activitySegmentId: String?, result: com.tamixa.ui.edu.activity.ActivityResult) {
        firstTryCorrect = firstTryCorrect + result.stars.map { activityStarKey(sceneId, it) }
        if (activitySegmentId != null) completedActivities = completedActivities + activitySegmentId
        activityVisible = false
    }

    /** True when the activity after [sceneId] should open: there is one, it hasn't been shown or finished yet. */
    fun shouldOpenActivity(sceneId: String, activitySegmentId: String?): Boolean =
        activitySegmentId != null && activityShownFor != sceneId && activitySegmentId !in completedActivities

    /** Records the child's answer to the learning question in scene [sceneId] and opens the reply. */
    fun answer(sceneId: String, choice: InteractiveChoice) {
        if (choice.correct == true) {
            if (sceneId !in missed) firstTryCorrect = firstTryCorrect + sceneId
        } else {
            missed = missed + sceneId
            wrongAnswers = wrongAnswers + (sceneId to (wrongAnswers[sceneId] ?: 0) + 1)
        }
        reply = choice
    }
}
