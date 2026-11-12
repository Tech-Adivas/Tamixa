package com.tamixa.ui.screen.activities

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.ActivityAnalytics
import com.tamixa.activities.ActivityCatalog
import com.tamixa.activities.ActivityEvent
import com.tamixa.activities.AiStatus
import com.tamixa.activities.CraftActivity
import com.tamixa.activities.Creation
import com.tamixa.activities.LocalizedText
import com.tamixa.activities.StepNarrator
import com.tamixa.activities.photo.CreationPhotoFlow
import com.tamixa.activities.photo.NoticingOutcome
import com.tamixa.activities.photo.SavePhotoResult
import com.tamixa.activities.photo.UploadDecision
import com.tamixa.activities.track
import com.tamixa.platform.isCameraCaptureAvailable
import com.tamixa.platform.rememberCameraCaptureLauncher
import com.tamixa.platform.rememberImagePickerLauncher
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.ActivitiesStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// ---------- You made it! ----------

/** Shown right after the last step. The creation and badge are already saved — no photo needed. */
@Composable
fun ActivityCompleteScreen(
    activity: CraftActivity,
    onSaveToCreations: () -> Unit,
    onShowCreation: () -> Unit,
    onClose: () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val lang = ActivitiesStrings.lang
    var savedPop by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        ActivitiesScreen(title = "", onBack = onClose, closeIcon = true) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Gap),
            ) {
                Text("🎉", fontSize = 64.sp)
                Text(
                    ActivitiesStrings.youMadeIt(),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                    color = TamixaTheme.colors.textOnBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                )
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ActivityArt(activity, Modifier.size(84.dp).clip(RoundedCornerShape(18.dp)), emojiSize = 46)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(activity.title.resolve(lang), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary)
                            Text(ActivitiesStrings.youFinished(), style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textSecondary)
                        }
                    }
                }
                InfoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BadgeMedal(activity.badge.icon, size = 84.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("🏅 ${ActivitiesStrings.newBadge()}", style = MaterialTheme.typography.labelLarge, color = TamixaTheme.colors.textSecondary)
                            Text(activity.badge.title.resolve(lang), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                BigButton(ActivitiesStrings.showMyCreation(), onClick = onShowCreation)
                SoftButton(ActivitiesStrings.saveToMyCreations(), onClick = {
                    if (savedPop) return@SoftButton
                    savedPop = true
                    scope.launch {
                        delay(if (reducedMotion) 300 else 900)
                        onSaveToCreations()
                    }
                })
                AnimatedVisibility(savedPop, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn()) {
                    Row(
                        Modifier.themedCard(RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🖼", fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(ActivitiesStrings.savedToCreations(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textPrimary)
                    }
                }
            }
        }
        ConfettiBurst(Modifier.fillMaxSize(), reducedMotion)
    }
}

// ---------- Optional photo ----------

private sealed interface PhotoStage {
    data object Choose : PhotoStage
    data object Saving : PhotoStage
    data object TryAgain : PhotoStage
    data object AskParent : PhotoStage
}

/** "Want to show us what you made?" — camera / gallery / skip, local checks, and the grown-up gate when required. */
@Composable
fun ActivityPhotoScreen(
    creation: Creation,
    activity: CraftActivity,
    flow: CreationPhotoFlow,
    analytics: ActivityAnalytics,
    onNoticing: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    var stage by remember { mutableStateOf<PhotoStage>(PhotoStage.Choose) }
    val scope = rememberCoroutineScope()
    val photosAvailable = remember { isCameraCaptureAvailable() }
    LaunchedEffect(Unit) { analytics.track(ActivityEvent.PhotoOptionShown, activity.id) }

    fun handle(bytes: ByteArray?) {
        if (bytes == null) return // cancelled: stay on the choice
        analytics.track(ActivityEvent.PhotoTaken, activity.id)
        stage = PhotoStage.Saving
        scope.launch {
            when (val result = flow.savePhoto(creation.id, bytes)) {
                is SavePhotoResult.TryAgain -> stage = PhotoStage.TryAgain
                SavePhotoResult.CouldNotSave -> stage = PhotoStage.TryAgain
                is SavePhotoResult.Saved -> when (result.upload) {
                    UploadDecision.AskParent -> stage = PhotoStage.AskParent
                    UploadDecision.Upload, UploadDecision.NotAllowed -> onNoticing()
                }
            }
        }
    }
    val takePhoto = rememberCameraCaptureLauncher(::handle)
    val choosePhoto = rememberImagePickerLauncher { bytes, _ -> handle(bytes) }
    val skip = {
        analytics.track(ActivityEvent.PhotoSkipped, activity.id)
        onSkip()
    }

    ActivitiesScreen(title = activity.title.resolve(ActivitiesStrings.lang), onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            when (stage) {
                PhotoStage.Saving -> {
                    Spacer(Modifier.height(40.dp))
                    PulsingEmoji("📸")
                    Headline(ActivitiesStrings.savingPhoto())
                }
                PhotoStage.TryAgain -> {
                    Spacer(Modifier.height(24.dp))
                    Text("📸", fontSize = 64.sp)
                    Headline(ActivitiesStrings.betterLook())
                    Body(ActivitiesStrings.betterLookHint())
                    Spacer(Modifier.height(8.dp))
                    BigButton(ActivitiesStrings.tryAgain(), onClick = { stage = PhotoStage.Choose })
                    SoftButton(ActivitiesStrings.skip(), onClick = skip)
                }
                PhotoStage.Choose, PhotoStage.AskParent -> {
                    ActivityArt(activity, Modifier.size(120.dp).clip(RoundedCornerShape(28.dp)), emojiSize = 64)
                    Headline(ActivitiesStrings.wantToShow())
                    InfoCard {
                        TipRow("🪑", ActivitiesStrings.tipTable())
                        TipRow("🖼", ActivitiesStrings.tipFrame())
                        TipRow("☀️", ActivitiesStrings.tipBright())
                    }
                    if (photosAvailable) {
                        BigButton(ActivitiesStrings.takePhoto(), onClick = takePhoto)
                        SoftButton(ActivitiesStrings.choosePhoto(), onClick = choosePhoto)
                    } else {
                        Body(ActivitiesStrings.cameraUnavailable())
                    }
                    SoftButton(ActivitiesStrings.skip(), onClick = skip)
                }
            }
        }
    }

    if (stage == PhotoStage.AskParent) {
        ParentGateDialog(
            message = ActivitiesStrings.parentGateUploadInfo(),
            onApproved = { onNoticing() },
            onDeclined = {
                scope.launch {
                    flow.skipNoticing(creation.id)
                    onNoticing()
                }
            },
        )
    }
}

@Composable
private fun TipRow(emoji: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 24.sp)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = TamixaTheme.colors.textPrimary)
    }
}

@Composable
private fun Headline(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = TamixaTheme.colors.textOnBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading(); liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textOnBackgroundSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun PulsingEmoji(emoji: String) {
    val reduced = rememberReducedMotion()
    val scale = if (reduced) 1f else {
        val transition = rememberInfiniteTransition(label = "pulse")
        val s by transition.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
        s
    }
    Text(emoji, fontSize = 72.sp, modifier = Modifier.scale(scale))
}

/**
 * Grown-up check before a photo leaves the device. Uses a multiplication question (a common kids-app parent gate).
 * TODO(consent): replace with the account-level parent PIN / verified consent once that exists.
 */
@Composable
internal fun ParentGateDialog(message: String, onApproved: () -> Unit, onDeclined: () -> Unit) {
    var question by remember { mutableStateOf(newGateQuestion()) }
    Dialog(onDismissRequest = onDeclined) {
        Column(
            Modifier.fillMaxWidth().dialogCard().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            Text("🧑‍🤝‍🧑", fontSize = 40.sp)
            Text(ActivitiesStrings.askGrownUp(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TamixaTheme.colors.textSecondary, textAlign = TextAlign.Center)
            Text(ActivitiesStrings.parentGateQuestion(question.a, question.b), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                question.choices.forEach { choice ->
                    SoftButton(choice.toString(), onClick = {
                        if (choice == question.a * question.b) onApproved() else question = newGateQuestion()
                    }, modifier = Modifier.weight(1f))
                }
            }
            SoftButton(ActivitiesStrings.notNow(), onClick = onDeclined)
        }
    }
}

private data class GateQuestion(val a: Int, val b: Int, val choices: List<Int>)

private fun newGateQuestion(): GateQuestion {
    val a = Random.nextInt(6, 10)
    val b = Random.nextInt(6, 10)
    val answer = a * b
    val wrong = generateSequence { answer + listOf(-12, -7, -3, 3, 7, 12).random() }.distinct().take(2).toList()
    return GateQuestion(a, b, (wrong + answer).shuffled())
}

// ---------- Noticing ----------

data class NoticingActions(
    val onMyCreations: () -> Unit,
    val onMakeAnother: () -> Unit,
    val onTakeAnotherPhoto: () -> Unit,
    val onTryLater: () -> Unit,
)

/**
 * After a photo: "Looking at your creation…", then what the app noticed (visible details only), an authored bonus
 * idea and — when Maker Tips is on — one authored technique tip. Never a score.
 */
@Composable
fun ActivityNoticingScreen(
    creationId: String,
    store: ActivitiesStore,
    flow: CreationPhotoFlow,
    narrator: StepNarrator,
    analytics: ActivityAnalytics,
    actions: NoticingActions,
) {
    val save by store.save.collectAsState()
    val creation = save.creation(creationId) ?: return
    val activity = ActivityCatalog.find(creation.activityId) ?: return
    val lang = ActivitiesStrings.lang
    val reducedMotion = rememberReducedMotion()
    var showBadge by remember { mutableStateOf(false) }

    // Runs once per photo: only when a photo is waiting and noticing is allowed (NotRequested after savePhoto).
    LaunchedEffect(creation.id, creation.photoUri) {
        if (creation.photoUri != null && creation.aiStatus == AiStatus.NotRequested) {
            when (flow.notice(creation.id)) {
                NoticingOutcome.CouldNotLook -> analytics.track(ActivityEvent.AiFeedbackFailed, activity.id)
                else -> analytics.track(ActivityEvent.AiFeedbackCompleted, activity.id)
            }
        }
    }
    DisposableEffect(Unit) { onDispose { narrator.stop() } }

    val outcome = if (creation.photoUri != null && creation.aiStatus == AiStatus.NotRequested) NoticingOutcome.Looking else NoticingOutcome.from(creation)
    val title = activity.title.resolve(lang)
    val bonus = creation.bonusIdeaShown?.let { activity.bonusIdeas.getOrNull(it) }
    val tip = creation.makerTipShown?.takeIf { save.settings.makerTipsEnabled }?.let { activity.makerTips.getOrNull(it) }

    Box(Modifier.fillMaxSize()) {
        ActivitiesScreen(title = "", onBack = actions.onMyCreations, closeIcon = true) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Gap),
            ) {
                when (outcome) {
                    NoticingOutcome.Looking -> {
                        Spacer(Modifier.height(40.dp))
                        PulsingEmoji("🔍")
                        Headline(ActivitiesStrings.lookingAtCreation())
                    }
                    is NoticingOutcome.Noticed -> {
                        val lines = outcome.observations.map { ActivitiesStrings.iCanSee(it.feature) }.ifEmpty { listOf(ActivitiesStrings.whatACreation()) }
                        NoticingCard(
                            creation, activity, heading = ActivitiesStrings.youMadeA(title), lines = lines, bonus = bonus, tip = tip,
                            onReadAloud = { narrator.speak(LocalizedText(readAloudText(ActivitiesStrings.youMadeA(title), lines, bonus, tip)), lang) },
                        )
                        ResultButtons(
                            onBadge = { showBadge = true }, onMyCreations = actions.onMyCreations, onMakeAnother = actions.onMakeAnother,
                        )
                    }
                    NoticingOutcome.SavedWithoutLooking -> {
                        val lines = listOf(ActivitiesStrings.creationSavedParty())
                        NoticingCard(creation, activity, heading = ActivitiesStrings.youMadeA(title), lines = lines, bonus = bonus, tip = tip,
                            onReadAloud = { narrator.speak(LocalizedText(readAloudText(ActivitiesStrings.youMadeA(title), lines, bonus, tip)), lang) })
                        ResultButtons(onBadge = { showBadge = true }, onMyCreations = actions.onMyCreations, onMakeAnother = actions.onMakeAnother)
                    }
                    NoticingOutcome.LooksUnrelated -> {
                        Spacer(Modifier.height(16.dp))
                        Text("🎨", fontSize = 64.sp)
                        Headline(ActivitiesStrings.looksCreative())
                        Body(ActivitiesStrings.lookingFor(title))
                        Body(ActivitiesStrings.canYouShow(title))
                        BigButton(ActivitiesStrings.takeAnotherPhoto(), onClick = actions.onTakeAnotherPhoto)
                        SoftButton(ActivitiesStrings.skip(), onClick = actions.onMyCreations)
                    }
                    NoticingOutcome.ThanksForSharing -> {
                        Spacer(Modifier.height(16.dp))
                        Text("💛", fontSize = 64.sp)
                        Headline(ActivitiesStrings.thanksForSharing())
                        Body(ActivitiesStrings.creationSaved())
                        BigButton(ActivitiesStrings.myCreationsCta(), onClick = actions.onMyCreations)
                        SoftButton(ActivitiesStrings.makeAnother(), onClick = actions.onMakeAnother)
                    }
                    NoticingOutcome.CouldNotLook -> {
                        Spacer(Modifier.height(16.dp))
                        Text("☁️", fontSize = 64.sp)
                        Headline(ActivitiesStrings.oopsCouldNotLook())
                        Body(ActivitiesStrings.stillSaved())
                        BigButton(ActivitiesStrings.goToMyCreations(), onClick = actions.onMyCreations)
                        SoftButton(ActivitiesStrings.tryLater(), onClick = actions.onTryLater)
                    }
                }
            }
        }
        if (outcome is NoticingOutcome.Noticed || outcome == NoticingOutcome.SavedWithoutLooking) ConfettiBurst(Modifier.fillMaxSize(), reducedMotion)
    }
    if (showBadge) BadgeDialog(activity, onDismiss = { showBadge = false })
}

private fun readAloudText(heading: String, lines: List<String>, bonus: LocalizedText?, tip: LocalizedText?): String =
    buildList {
        add(heading.lowercase().replaceFirstChar { it.uppercase() })
        addAll(lines)
        bonus?.let { add("${ActivitiesStrings.bonusIdea().removePrefix("✨ ")} ${it.resolve(ActivitiesStrings.lang)}") }
        tip?.let { add("${ActivitiesStrings.makerTip().removePrefix("🛠 ")}. ${it.resolve(ActivitiesStrings.lang)}") }
    }.joinToString(". ")

private val observationMarks = listOf("🟢", "🟠")

@Composable
private fun NoticingCard(
    creation: Creation,
    activity: CraftActivity,
    heading: String,
    lines: List<String>,
    bonus: LocalizedText?,
    tip: LocalizedText?,
    onReadAloud: () -> Unit,
) {
    val c = TamixaTheme.colors
    val lang = ActivitiesStrings.lang
    InfoCard {
        Box(Modifier.fillMaxWidth()) {
            if (creation.photoUri != null) {
                AsyncImage(
                    model = creation.photoUri,
                    contentDescription = ActivitiesStrings.photoOf(activity.title.resolve(lang)),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(20.dp)),
                )
            } else {
                ActivityArt(activity, Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)), hero = true, emojiSize = 80)
            }
        }
        Text("${activity.icon}  $heading", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = c.textPrimary, modifier = Modifier.semantics { heading() })
        lines.forEachIndexed { i, line ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (lines.size == 1 && creation.observations.isEmpty()) "✨" else observationMarks[i % observationMarks.size], fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text(line, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
            }
        }
        if (bonus != null) {
            Spacer(Modifier.height(4.dp))
            Text(ActivitiesStrings.bonusIdea(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.link)
            Text(bonus.resolve(lang) + "!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
        }
        if (tip != null) {
            Spacer(Modifier.height(4.dp))
            Text(ActivitiesStrings.makerTip(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.link)
            Text(tip.resolve(lang), style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
        }
        Row(
            Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftButton(ActivitiesStrings.readAloud(), onClick = onReadAloud, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = c.link, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun ResultButtons(onBadge: () -> Unit, onMyCreations: () -> Unit, onMakeAnother: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SoftButton(ActivitiesStrings.myBadge(), onClick = onBadge, modifier = Modifier.weight(1f))
        SoftButton(ActivitiesStrings.myCreationsCta(), onClick = onMyCreations, modifier = Modifier.weight(1f))
    }
    BigButton(ActivitiesStrings.makeAnother(), onClick = onMakeAnother)
}

@Composable
internal fun BadgeDialog(activity: CraftActivity, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().dialogCard().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            BadgeMedal(activity.badge.icon, size = 120.dp)
            Text(activity.badge.title.resolve(ActivitiesStrings.lang), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black), color = TamixaTheme.colors.textPrimary)
            BigButton(ActivitiesStrings.ok(), onClick = onDismiss)
        }
    }
}
