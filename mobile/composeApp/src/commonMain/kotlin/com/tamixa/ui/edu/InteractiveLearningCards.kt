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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
) {
    PlayClip(audioUrl)
    StoryPauseLayer {
        LearningCard(
            icon = Icons.Filled.Lightbulb,
            accent = TamixaColors.warmOrange,
            title = Strings.interactiveLearnTitle(),
            buttonLabel = answerPrompt?.trim()?.takeIf { it.isNotBlank() } ?: Strings.interactiveLearnAnswerNow(),
            onButton = onAnswerNow,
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
) {
    PlayClip(audioUrl)
    StoryPauseLayer {
        LearningCard(
            icon = if (correct) Icons.Filled.CheckCircle else Icons.Filled.AutoStories,
            accent = if (correct) TamixaColors.mintGreen else TamixaColors.warmOrange,
            title = answerLabel,
            buttonLabel = if (correct) Strings.interactiveReplyContinue() else Strings.interactiveReplyTryAgain(),
            onButton = onContinue,
        ) {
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
) {
    if (graph == null) return
    fun segment(id: String?) = id?.let { graph.segments[it] }
    fun audioOf(id: String?) = segment(id)?.audioUrl?.trim()?.takeIf { it.isNotBlank() }
        ?.let { com.tamixa.network.ApiConfig.resolveAudioUrl(apiBaseUrl, it) ?: it }
    if (learnVisible) {
        val learn = segment(currentSegment?.learnSegmentId)
        InteractiveLearnCard(
            text = learn?.text.orEmpty(),
            imageUrl = learn?.imageUrl?.trim()?.takeIf { it.isNotBlank() }
                ?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(apiBaseUrl, it) },
            audioUrl = audioOf(currentSegment?.learnSegmentId),
            answerPrompt = currentSegment?.answerPrompt,
            onAnswerNow = onAnswerNow,
        )
    }
    replyChoice?.let { ch ->
        InteractiveReplyCard(
            correct = ch.correct == true,
            answerLabel = ch.label,
            replyText = segment(ch.replySegmentId)?.text,
            audioUrl = audioOf(ch.replySegmentId),
            onContinue = { onReplyContinue(ch) },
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

    /** Records the child's answer to the learning question in scene [sceneId] and opens the reply. */
    fun answer(sceneId: String, choice: InteractiveChoice) {
        if (choice.correct == true) {
            if (sceneId !in missed) firstTryCorrect = firstTryCorrect + sceneId
        } else {
            missed = missed + sceneId
        }
        reply = choice
    }
}
