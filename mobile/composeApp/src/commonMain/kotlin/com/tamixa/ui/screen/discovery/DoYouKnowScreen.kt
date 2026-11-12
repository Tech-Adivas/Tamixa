package com.tamixa.ui.screen.discovery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tamixa.activities.ActivityCatalog
import com.tamixa.activities.AdultHelp
import com.tamixa.discovery.AgeGroup
import com.tamixa.discovery.ClaimType
import com.tamixa.discovery.DiscoveryFlow
import com.tamixa.discovery.DiscoveryProfile
import com.tamixa.discovery.DiscoveryStage
import com.tamixa.discovery.DoYouKnowRepository
import com.tamixa.discovery.ExploreLink
import com.tamixa.discovery.NarrationService
import com.tamixa.discovery.Text
import com.tamixa.discovery.resolve
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.screen.activities.ActivitiesScreen
import com.tamixa.ui.screen.activities.BigButton
import com.tamixa.ui.screen.activities.ConfettiBurst
import com.tamixa.ui.screen.activities.InfoCard
import com.tamixa.ui.screen.activities.SoftButton
import com.tamixa.ui.screen.activities.dialogCard
import com.tamixa.ui.screen.activities.rememberReducedMotion
import com.tamixa.ui.strings.DoYouKnowStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

data class DoYouKnowActions(
    val onBack: () -> Unit,
    val onExplore: (ExploreLink) -> Unit,
    val onActivity: (activityId: String) -> Unit,
)

/**
 * One discovery, unfolding stage by stage for the child's age:
 *  4–6:  tell (reveal) → find / choose → feedback → explain → go further
 *  7–10: teaser → what do you think? (picture choices) → reveal → why → go further
 * Opening it saves it to My Discoveries and (first time) schedules the day-2 and day-7 Remember? reviews.
 */
@Composable
fun DoYouKnowScreen(
    discoveryId: String,
    repository: DoYouKnowRepository,
    narrator: NarrationService,
    actions: DoYouKnowActions,
) {
    val save by repository.save.collectAsState()
    val discovery = save.cachedContent[discoveryId] ?: return
    var profile by remember { mutableStateOf<DiscoveryProfile?>(null) }
    LaunchedEffect(discoveryId) {
        val p = repository.profile()
        profile = p
        repository.markViewed(p.id, discoveryId)
    }
    DisposableEffect(Unit) { onDispose { narrator.stop() } }
    val p = profile ?: return
    val age = p.ageGroup
    val v = discovery.version(age)
    val lang = DoYouKnowStrings.lang
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val question = v.question
    val stages = remember(discovery.id, age) { DiscoveryFlow.stages(age, discovery.interactionType, question != null) }
    var reached by remember(discovery.id) { mutableStateOf(0) }
    var picked by remember(discovery.id) { mutableStateOf<Int?>(null) }
    var askAdult by remember { mutableStateOf(false) }
    val current = stages[reached]
    fun at(stage: DiscoveryStage) = stages.indexOf(stage).let { it >= 0 && it <= reached }
    fun advance() {
        if (reached < stages.lastIndex) reached++
        if (stages[reached] == DiscoveryStage.GoFurther) repository.track("daily_discovery_completed", discovery.id)
    }
    val revealed = at(DiscoveryStage.Tell) || at(DiscoveryStage.Reveal)

    // Voice first: the youngest hear the discovery as soon as it is shown.
    LaunchedEffect(discovery.id, current) {
        if (age == AgeGroup.Age4to6 && current == DiscoveryStage.Tell) narrator.play(v.short, lang)
    }

    val narration: Text = when (current) {
        DiscoveryStage.Teaser -> v.teaser.mergedWith(question?.prompt)
        DiscoveryStage.Choose -> question?.prompt ?: v.short
        DiscoveryStage.Tell, DiscoveryStage.Reveal -> v.short
        DiscoveryStage.Explain, DiscoveryStage.GoFurther -> v.voice
    }

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        ActivitiesScreen(
            title = "✨ ${DoYouKnowStrings.doYouKnow()}",
            onBack = actions.onBack,
            closeIcon = true,
            actions = {
                ThemedPrimaryButton(
                    text = DoYouKnowStrings.tellMe(),
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    onClick = { narrator.replay(narration, lang) },
                    minHeight = 48.dp,
                    contentPadding = 14.dp,
                )
            },
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Stage A / C: illustration — silhouette until revealed.
                DiscoveryReveal(
                    illustration = discovery.illustration,
                    template = discovery.animationTemplate,
                    revealed = revealed,
                    reducedMotion = reduced,
                    description = DoYouKnowStrings.illustrationOf(if (revealed) discovery.title.resolve(lang) else DoYouKnowStrings.doYouKnow()),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.25f).themedCard(RoundedCornerShape(TamixaTheme.shapes.cardRadius)),
                    subjectSize = 150.dp,
                )

                if (at(DiscoveryStage.Teaser)) {
                    BigText(v.teaser.resolve(lang))
                    if (current == DiscoveryStage.Teaser) {
                        if (DiscoveryStage.Choose in stages) BigButton(DoYouKnowStrings.whatDoYouThink(), onClick = ::advance)
                        else BigButton(DoYouKnowStrings.revealIt(), onClick = ::advance)
                    }
                }
                if (at(DiscoveryStage.Tell)) {
                    BigText("${discovery.illustration.emoji} ${v.short.resolve(lang)}")
                    if (current == DiscoveryStage.Tell) BigButton(DoYouKnowStrings.next(), onClick = ::advance)
                }
                if (at(DiscoveryStage.Choose) && question != null) {
                    Text(question.prompt.resolve(lang), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textOnBackground)
                    PictureChoices(question, picked) { i ->
                        if (picked != null) return@PictureChoices
                        picked = i
                        scope.launch {
                            beat(reduced, 900)
                            advance()
                        }
                    }
                    picked?.let { pick ->
                        val answer = question.choices[question.correctIndex].label.resolve(lang)
                        val right = pick == question.correctIndex
                        val feedback = when {
                            age == AgeGroup.Age4to6 && right -> DoYouKnowStrings.youFoundIt()
                            age == AgeGroup.Age4to6 -> DoYouKnowStrings.lookHere(answer)
                            right -> DoYouKnowStrings.yesItIs(answer)
                            else -> DoYouKnowStrings.goodGuess(answer)
                        }
                        Text(
                            "${if (right) "✨" else "👉"} $feedback",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = TamixaTheme.colors.textOnBackground,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
                if (at(DiscoveryStage.Reveal)) {
                    BigText(v.short.resolve(lang))
                    if (current == DiscoveryStage.Reveal) BigButton(DoYouKnowStrings.whyTitle(), onClick = ::advance)
                }
                AnimatedVisibility(at(DiscoveryStage.Explain), enter = fadeIn() + expandVertically()) {
                    InfoCard {
                        Text("💡 ${DoYouKnowStrings.whyTitle()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.link)
                        Text(v.detail.resolve(lang), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp), color = TamixaTheme.colors.textPrimary)
                        if (discovery.claimType == ClaimType.ScientistsThink) {
                            Text("🔬 ${DoYouKnowStrings.scientistsThink()}", style = MaterialTheme.typography.labelLarge, color = TamixaTheme.colors.textSecondary)
                        }
                        discovery.asOf?.takeIf { discovery.claimType == ClaimType.CountOrRecord }?.let {
                            Text("📅 ${DoYouKnowStrings.asOf(it.toString())}", style = MaterialTheme.typography.labelLarge, color = TamixaTheme.colors.textSecondary)
                        }
                        if (current == DiscoveryStage.Explain) BigButton(DoYouKnowStrings.next(), onClick = ::advance)
                    }
                }
                if (at(DiscoveryStage.GoFurther)) {
                    val explore = ExploreLink.fromKey(discovery.relatedExploreId)
                    val activity = discovery.relatedActivityId?.let(ActivityCatalog::find)
                    if (explore != null) {
                        BigButton("🧭 ${DoYouKnowStrings.exploreMore()}", onClick = {
                            repository.track("explore_more_tapped", discovery.id)
                            actions.onExplore(explore)
                        })
                    }
                    if (activity != null) {
                        val go = {
                            repository.track("related_activity_tapped", discovery.id)
                            actions.onActivity(activity.id)
                        }
                        SoftButton("🎨 ${DoYouKnowStrings.tryIt()}: ${activity.icon} ${activity.title.resolve(lang)}", onClick = {
                            if (activity.safety.adultHelp == AdultHelp.Required) askAdult = true else go()
                        })
                        if (askAdult) AdultHelpDialog(onGo = { askAdult = false; go() }, onDismiss = { askAdult = false })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Text("📚", fontSize = 20.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(DoYouKnowStrings.savedToDiscoveries(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textOnBackground)
                    }
                    SoftButton(DoYouKnowStrings.done(), onClick = actions.onBack)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        // Gentle celebration once the answer is shown.
        if (at(DiscoveryStage.Explain) && picked == question?.correctIndex && question != null) ConfettiBurst(Modifier.fillMaxSize(), reduced)
    }
}

private fun Text.mergedWith(other: Text?): Text =
    if (other == null) this else (keys + other.keys).associateWith { "${this.resolve(it)} ${other.resolve(it)}" }

@Composable
private fun BigText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = TamixaTheme.colors.textOnBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading(); liveRegion = LiveRegionMode.Polite },
    )
}

/** The activity's existing safety indicator: a grown-up should join before a "required" activity. */
@Composable
private fun AdultHelpDialog(onGo: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().dialogCard().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("🧑‍🤝‍🧑", fontSize = 40.sp)
            Text(DoYouKnowStrings.adultHelpNeeded(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary, textAlign = TextAlign.Center)
            Text(DoYouKnowStrings.askGrownUpFirst(), style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textSecondary)
            BigButton(DoYouKnowStrings.letsGo(), onClick = onGo)
            SoftButton(DoYouKnowStrings.notNow(), onClick = onDismiss)
        }
    }
}
