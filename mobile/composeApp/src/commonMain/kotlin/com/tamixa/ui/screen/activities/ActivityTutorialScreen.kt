package com.tamixa.ui.screen.activities

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.ActivityAnalytics
import com.tamixa.activities.ActivityEvent
import com.tamixa.activities.ActivityMediaRegistry
import com.tamixa.activities.CraftActivity
import com.tamixa.activities.StepNarrator
import com.tamixa.activities.TutorialState
import com.tamixa.activities.track
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.platform.CoverVideoSurface
import com.tamixa.platform.currentTimeMillis
import com.tamixa.ui.components.ThemedProgressBar
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.ActivitiesStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The step-by-step player. The child sets the pace: the animation loops, can be replayed, paused and heard again,
 * and only "I Did It!" moves on. Every step change is saved, so leaving and coming back resumes on the same step.
 */
@OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
@Composable
fun ActivityTutorialScreen(
    activity: CraftActivity,
    store: ActivitiesStore,
    narrator: StepNarrator,
    analytics: ActivityAnalytics,
    onClose: () -> Unit,
    onFinished: (creationId: String) -> Unit,
) {
    val lang = ActivitiesStrings.lang
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    var state by remember(activity.id) { mutableStateOf<TutorialState?>(null) }
    var celebrating by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(activity.id) {
        val progress = store.startOrResume(activity.id, currentTimeMillis())
        if (progress.currentStep == 0 && progress.startedAt == progress.lastOpenedAt) {
            val previouslyMade = store.save.value.creations.isNotEmpty()
            analytics.track(if (previouslyMade) ActivityEvent.NextActivityStarted else ActivityEvent.ActivityStarted, activity.id)
        }
        state = TutorialState.resume(activity.steps.size, progress.currentStep)
    }

    // Abandonment step for the funnel: reported once if the child leaves before finishing.
    val latest by rememberUpdatedState(state)
    DisposableEffect(activity.id) {
        onDispose {
            narrator.stop()
            latest?.let { if (!it.finished) analytics.track(ActivityEvent.TutorialLeft, activity.id, it.stepNumber) }
        }
    }

    val s = state
    val title = activity.title.resolve(lang)
    ActivitiesScreen(title = "${activity.icon} $title", onBack = onClose, closeIcon = true) {
        if (s == null) return@ActivitiesScreen
        val step = activity.steps[s.currentStep]

        // Speak each step once when it opens (and on "Hear Again"); never on a loop.
        LaunchedEffect(s.currentStep) { narrator.speak(step.voiceLine, lang) }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            val progress by animateFloatAsState(s.progress, tween(if (reducedMotion) 0 else 450), label = "progress")
            Text(
                ActivitiesStrings.stepOf(s.stepNumber, s.stepCount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TamixaTheme.colors.textOnBackground,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            ThemedProgressBar(progress, height = 14.dp)

            AnimatedContent(
                targetState = s.currentStep,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                    else {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(320)) { it * dir / 3 } + fadeIn(tween(320))) togetherWith
                            (slideOutHorizontally(tween(260)) { -it * dir / 3 } + fadeOut(tween(200)))
                    }
                },
                label = "step",
            ) { index ->
                val shown = activity.steps[index]
                Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .themedCard(RoundedCornerShape(TamixaTheme.shapes.cardRadius))
                            .semantics { contentDescription = ActivitiesStrings.tutorialAnimation(index + 1) },
                    ) {
                        val video = ActivityMediaRegistry.videoPath(shown.clip)
                        if (video != null) {
                            // Bundled clip: loops muted; "Show Me Again" restarts it.
                            key(s.replayToken) { CoverVideoSurface(Res.getUri(video), Modifier.fillMaxSize()) }
                        } else {
                            CraftSceneView(
                                scene = shown.scene,
                                replayToken = s.replayToken,
                                paused = s.paused,
                                durationMs = shown.optionalDurationMs,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                            )
                        }
                        if (video == null && !reducedMotion) {
                            SmallRoundButton(
                                icon = if (s.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                description = if (s.paused) ActivitiesStrings.play() else ActivitiesStrings.pause(),
                                onClick = { state = s.togglePause() },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                            )
                        }
                    }
                    Text(
                        shown.textInstruction.resolve(lang),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = TamixaTheme.colors.textOnBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ControlButton(Icons.AutoMirrored.Filled.ArrowBack, ActivitiesStrings.previous(), enabled = !s.isFirst, modifier = Modifier.weight(1f)) {
                    val next = s.previous()
                    state = next
                    scope.launch { store.setStep(activity.id, next.currentStep, currentTimeMillis()) }
                }
                ControlButton(Icons.Filled.Replay, ActivitiesStrings.showMeAgain(), modifier = Modifier.weight(1f)) { state = s.replay() }
                ControlButton(Icons.AutoMirrored.Filled.VolumeUp, ActivitiesStrings.hearAgain(), modifier = Modifier.weight(1f)) {
                    narrator.speak(step.voiceLine, lang)
                }
            }

            Box(contentAlignment = Alignment.Center) {
                IDidItButton(
                    enabled = !busy,
                    reducedMotion = reducedMotion,
                    onTap = {
                        busy = true
                        celebrating = true
                        scope.launch {
                            delay(if (reducedMotion) 150 else 550)
                            celebrating = false
                            analytics.track(ActivityEvent.TutorialStepCompleted, activity.id, s.stepNumber)
                            val next = s.iDidIt()
                            if (next.finished) {
                                narrator.stop()
                                state = next
                                val creation = store.complete(activity.id, currentTimeMillis())
                                analytics.track(ActivityEvent.ActivityCompleted, activity.id)
                                analytics.track(ActivityEvent.CreationSaved, activity.id)
                                busy = false
                                if (creation != null) onFinished(creation.id)
                            } else {
                                state = next
                                store.setStep(activity.id, next.currentStep, currentTimeMillis())
                                busy = false
                            }
                        }
                    },
                )
                androidx.compose.animation.AnimatedVisibility(celebrating, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(), exit = fadeOut()) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(TamixaTheme.colors.success),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun IDidItButton(enabled: Boolean, reducedMotion: Boolean, onTap: () -> Unit) {
    val bounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(Modifier.scale(bounce.value)) {
        BigButton(
            text = "${ActivitiesStrings.iDidIt()} ✓",
            enabled = enabled,
            onClick = {
                if (!reducedMotion) scope.launch {
                    bounce.animateTo(1.07f, tween(110))
                    bounce.animateTo(1f, spring(Spring.DampingRatioMediumBouncy))
                }
                onTap()
            },
            modifier = Modifier.heightIn(min = 64.dp),
        )
    }
}

@Composable
private fun ControlButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = TamixaTheme.colors
    Column(
        modifier
            .heightIn(min = 72.dp)
            .themedCard(RoundedCornerShape(TamixaTheme.shapes.tileRadius))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val tint = if (enabled) c.link else c.textSecondary.copy(alpha = 0.4f)
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) c.textPrimary else c.textSecondary.copy(alpha = 0.5f),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun SmallRoundButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.92f))
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = TamixaTheme.colors.link, modifier = Modifier.size(26.dp))
    }
}
