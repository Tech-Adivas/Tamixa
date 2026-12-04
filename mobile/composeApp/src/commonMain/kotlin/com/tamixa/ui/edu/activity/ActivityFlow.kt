package com.tamixa.ui.edu.activity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.platform.PlayClip
import com.tamixa.ui.edu.CharacterBadge
import com.tamixa.ui.edu.CompanionLine
import com.tamixa.ui.edu.CompanionSays
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay

private enum class ActivityStage { INTRO, PLAY, SUCCESS, COMPLETION }

/** How an activity ended: the stars it gave (relative keys) and whether the child skipped it. */
data class ActivityResult(val stars: Set<String>, val skipped: Boolean)

/**
 * One activity between two narration segments, the same for every game type: Tamixa introduces the challenge
 * ([intro]), the child starts the game of the activity's type, Tamixa encourages after a wrong try ([retry]) and
 * praises when it's solved ([success], then optional [completion]); [onDone] continues the story. The narration is
 * paused by the player for the whole activity.
 */
@Composable
fun ActivityFlow(
    activity: StoryActivity,
    intro: CompanionLine,
    retry: CompanionLine?,
    success: CompanionLine?,
    completion: CompanionLine?,
    apiBaseUrl: String?,
    onDone: (ActivityResult) -> Unit,
    /** Where the child is in the story (scene number, scenes in all), for the immersive HUD; null = not shown. */
    chapter: Pair<Int, Int>? = null,
) {
    val game = remember(activity.type) { ActivityRegistry.game(activity.type) }
    var stage by remember(activity) { mutableStateOf(ActivityStage.INTRO) }
    var wrongTries by remember(activity) { mutableIntStateOf(0) }
    var stars by remember(activity) { mutableStateOf<Set<String>>(emptySet()) }
    /** Retry bubble shown for a moment after a wrong try (its number restarts Tamixa's line). */
    var retryShownFor by remember(activity) { mutableIntStateOf(0) }
    val tamixa = intro.speaker
    LaunchedEffect(activity) {
        com.tamixa.util.TamixaLog.i("InteractivePlayer", "activity start type=${activity.type} known=${game != null}")
    }
    if (game == null) {
        // Not in this app version (or misconfigured): the story just continues.
        LaunchedEffect(activity) { onDone(ActivityResult(emptySet(), skipped = true)) }
        return
    }
    if (isCinematicBookSelection(activity)) {
        // Library story: the books appear inside the scene instead of a card with Tamixa (legacy = the card below).
        CinematicBookShelfFlow(activity, intro, retry, success, apiBaseUrl, onDone)
        return
    }
    if (isEnvironmentalActivity(activity)) {
        // Library story: the game is played inside a piece of the scene (monitor, map, counter, calendar, board).
        EnvironmentalActivityFlow(activity, game, intro, retry, success, apiBaseUrl, onDone)
        return
    }
    if (game.isImmersive(activity)) {
        // The game is a full story environment: the companion lives inside it (no card, no dark overlay).
        ImmersiveActivityFlow(activity, game, intro, retry, success, completion, apiBaseUrl, onDone, chapter)
        return
    }
    // The story (paused by the player) fades into the background first, then the activity appears over it.
    val dim = remember(activity) { androidx.compose.animation.core.Animatable(0f) }
    var shown by remember(activity) { mutableStateOf(false) }
    LaunchedEffect(activity) {
        dim.animateTo(0.82f, androidx.compose.animation.core.tween(durationMillis = 550))
    }
    LaunchedEffect(activity) {
        delay(320)
        shown = true
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = dim.value)) }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(450)) + scaleIn(initialScale = 0.9f, animationSpec = tween(450)),
        ) {
        // Each step (Tamixa's intro → the game → praise) cross-fades into the next.
        AnimatedContent(
            targetState = stage,
            transitionSpec = { (fadeIn(tween(380)) + scaleIn(initialScale = 0.96f, animationSpec = tween(380))) togetherWith fadeOut(tween(220)) },
            label = "activityStage",
        ) { shownStage ->
        when (shownStage) {
            ActivityStage.INTRO -> {
                PlayClip(intro.audioUrl)
                CompanionSays(
                    line = intro,
                    apiBaseUrl = apiBaseUrl,
                    buttonLabel = activity.startLabel.trim().ifBlank { Strings.interactiveActivityStart() },
                    onButton = { stage = ActivityStage.PLAY },
                )
            }
            ActivityStage.PLAY -> {
                val canSkip = !activity.required && activity.maxTries > 0 && wrongTries >= activity.maxTries
                Column(
                    modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        tamixa?.let { CharacterBadge(it, apiBaseUrl) }
                        if (canSkip) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                TextButton(onClick = { onDone(ActivityResult(emptySet(), skipped = true)) }) {
                                    Text(Strings.interactiveActivitySkip(), color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                    Text(
                        text = activity.instructions.trim().ifBlank { game.defaultInstruction() },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    if (activity.title.isNotBlank() && activity.type != com.tamixa.ui.edu.StoryActivityType.FILL_FORM) {
                        Text(
                            text = activity.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TamixaColors.yellow,
                        )
                    }
                    // The bank-slip form sits as a smaller card in the middle, with the story dimmed around it.
                    val isForm = activity.type == com.tamixa.ui.edu.StoryActivityType.FILL_FORM
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isForm) 0.92f else 1f)
                            .align(Alignment.CenterHorizontally)
                            .weight(1f),
                    ) {
                        // Built once per activity: the game keeps its own state until it is solved.
                        val callbacks = remember(activity) {
                            ActivityCallbacks(
                                onWrongTry = {
                                    wrongTries++
                                    retryShownFor = wrongTries
                                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "activity wrong try ${activity.type} #$wrongTries")
                                },
                                onSolved = { gameStars ->
                                    if (stage == ActivityStage.PLAY) {
                                        stars = gameStars ?: if (wrongTries == 0) setOf(ONE_STAR) else emptySet()
                                        com.tamixa.util.TamixaLog.i("InteractivePlayer", "activity solved ${activity.type} wrong=$wrongTries")
                                        stage = ActivityStage.SUCCESS
                                    }
                                },
                            )
                        }
                        game.Play(activity, apiBaseUrl, callbacks)
                    }
                }
                if (retryShownFor > 0) {
                    RetryBubble(
                        line = retry ?: CompanionLine(Strings.interactiveActivityTryAgain(), null, tamixa),
                        tryNumber = retryShownFor,
                        onHidden = { if (retryShownFor == it) retryShownFor = 0 },
                    )
                }
            }
            ActivityStage.SUCCESS -> {
                val line = success ?: CompanionLine(Strings.interactiveTeachDefaultPraise(), null, tamixa)
                PlayClip(line.audioUrl)
                CompanionSays(
                    line = line,
                    apiBaseUrl = apiBaseUrl,
                    buttonLabel = Strings.interactiveDoubtContinue(),
                    onButton = {
                        if (completion != null) stage = ActivityStage.COMPLETION
                        else onDone(ActivityResult(stars, skipped = false))
                    },
                )
            }
            ActivityStage.COMPLETION -> {
                val line = completion ?: return@AnimatedContent
                PlayClip(line.audioUrl)
                CompanionSays(
                    line = line,
                    apiBaseUrl = apiBaseUrl,
                    buttonLabel = Strings.interactiveDoubtContinue(),
                    onButton = { onDone(ActivityResult(stars, skipped = false)) },
                )
            }
        }
        }
        }
    }
}

/** Star key of an activity that gives a single star. */
const val ONE_STAR = "solved"

/** Tamixa's encouragement after a wrong try: her line (spoken once per try) in a bubble at the bottom for a moment. */
@Composable
private fun RetryBubble(line: CompanionLine, tryNumber: Int, onHidden: (Int) -> Unit) {
    key(tryNumber) { PlayClip(line.audioUrl) }
    LaunchedEffect(tryNumber) {
        delay(3_000)
        onHidden(tryNumber)
    }
    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(3.dp, Color(0xFF1E1A17)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                line.speaker?.let {
                    Text(it.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TamixaColors.purple)
                }
                Text(
                    line.text,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF1E1A17),
                )
            }
        }
    }
}
