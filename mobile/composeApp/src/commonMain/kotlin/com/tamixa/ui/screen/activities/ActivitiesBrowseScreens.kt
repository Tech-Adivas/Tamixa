package com.tamixa.ui.screen.activities

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.ActivityAnalytics
import com.tamixa.activities.ActivityCatalog
import com.tamixa.activities.ActivityCategory
import com.tamixa.activities.ActivityEvent
import com.tamixa.activities.AdultHelp
import com.tamixa.activities.CraftActivity
import com.tamixa.activities.CraftMaterial
import com.tamixa.activities.Creation
import com.tamixa.activities.track
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.ThemedCircleButton
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.ThemedProgressBar
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.ActivitiesStrings
import com.tamixa.ui.theme.TamixaTheme

private val categoryTints = listOf(
    0xFFFFE6F0 to 0xFFFFD6E6, 0xFFE5F1FF to 0xFFD3E6FF, 0xFFFFF4D6 to 0xFFFFE9B8, 0xFFF0EBFF to 0xFFE3DAFF,
    0xFFE3F8EF to 0xFFCDEFE1, 0xFFE3F8EF to 0xFFD3E6FF, 0xFFE5F1FF to 0xFFE3DAFF, 0xFFFFEEE3 to 0xFFFFE0CC,
)

// ---------- Activities Home ----------

data class ActivitiesHomeActions(
    val onBack: () -> Unit,
    val onOpenActivity: (String) -> Unit,
    val onContinue: (String) -> Unit,
    val onOpenCategory: (ActivityCategory) -> Unit,
    val onMyCreations: () -> Unit,
    val onOpenCreation: (String) -> Unit,
    val onParentSettings: () -> Unit,
)

/** Explore → Activities landing: continue creating, categories, easy picks, a peek at My Creations. */
@Composable
fun ActivitiesHomeScreen(store: ActivitiesStore, actions: ActivitiesHomeActions) {
    // Show the list only once saved progress is read: a "Continue Creating" card inserted later would land above
    // the visible items (the list keeps its scroll anchor) and the child would never see it.
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { store.load(); loaded = true }
    val save by store.save.collectAsState()
    ActivitiesScreen(
        title = ActivitiesStrings.homeHeadline(),
        subtitle = ActivitiesStrings.homeSubtitle(),
        onBack = actions.onBack,
        actions = { ThemedCircleButton(Icons.Filled.ManageAccounts, ActivitiesStrings.parentSettings(), actions.onParentSettings) },
    ) {
        if (!loaded) return@ActivitiesScreen
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 28.dp)) {
            val running = save.inProgress
            val runningActivity = running?.let { ActivityCatalog.find(it.activityId) }
            if (running != null && runningActivity != null) {
                item(key = "continue") {
                    SectionTitle(ActivitiesStrings.continueCreating(), "✋")
                    ContinueCard(runningActivity, running.currentStep, onClick = { actions.onContinue(runningActivity.id) })
                }
            }
            item(key = "categories") {
                SectionTitle(ActivitiesStrings.exploreActivities(), "🎨")
                CategoryGrid(onOpen = actions.onOpenCategory)
            }
            item(key = "easy") {
                SectionTitle(ActivitiesStrings.easyToMake(), "🌟")
                LazyRow(contentPadding = PaddingValues(horizontal = Gutter), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    items(ActivityCatalog.easyPicks + ActivityCatalog.all.filterNot { it.easyPick }, key = { it.id }) { a ->
                        ActivityCard(a, onClick = { actions.onOpenActivity(a.id) }, modifier = Modifier.width(172.dp))
                    }
                }
            }
            item(key = "creations") {
                SectionTitle(
                    ActivitiesStrings.myCreations(), "🖼",
                    actionLabel = ActivitiesStrings.seeAll().takeIf { save.creations.isNotEmpty() },
                    onAction = actions.onMyCreations,
                )
                if (save.creations.isEmpty()) {
                    InfoCard(Modifier.padding(horizontal = Gutter)) {
                        Text(ActivitiesStrings.noCreationsYet(), style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textSecondary)
                    }
                } else {
                    LazyRow(contentPadding = PaddingValues(horizontal = Gutter), horizontalArrangement = Arrangement.spacedBy(Gap)) {
                        items(save.creations.take(8), key = { it.id }) { c ->
                            val a = ActivityCatalog.find(c.activityId) ?: return@items
                            CreationTile(c, a, onClick = { actions.onOpenCreation(c.id) }, modifier = Modifier.width(120.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueCard(activity: CraftActivity, currentStep: Int, onClick: () -> Unit) {
    val c = TamixaTheme.colors
    val total = activity.steps.size
    val title = activity.title.resolve(ActivitiesStrings.lang)
    PressableCard(onClick = onClick, modifier = Modifier.padding(horizontal = Gutter).fillMaxWidth(), description = "${ActivitiesStrings.continueCta()} $title") {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ActivityArt(activity, Modifier.size(92.dp).clip(RoundedCornerShape(18.dp)), emojiSize = 48)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ActivitiesStrings.stepOf(currentStep + 1, total), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = c.textSecondary)
                ThemedProgressBar((currentStep + 1f) / total, height = 10.dp)
                ThemedPrimaryButton(ActivitiesStrings.continueCta() + " →", onClick = onClick, minHeight = 44.dp)
            }
        }
    }
}

@Composable
private fun CategoryGrid(onOpen: (ActivityCategory) -> Unit) {
    val c = TamixaTheme.colors
    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(Gap)) {
        ActivityCategory.entries.chunked(2).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                row.forEachIndexed { i, cat ->
                    val count = ActivityCatalog.inCategory(cat).size
                    val name = ActivitiesStrings.category(cat)
                    PressableCard(onClick = { onOpen(cat) }, modifier = Modifier.weight(1f).height(76.dp), description = name) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            EmojiTile(cat.emoji, categoryTints[(rowIndex * 2 + i) % categoryTints.size], 50.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (count > 0) ActivitiesStrings.activitiesCount(count) else ActivitiesStrings.comingSoon(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Gallery card: the photo when there is one, otherwise the activity art; title + date. */
@Composable
internal fun CreationTile(creation: Creation, activity: CraftActivity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TamixaTheme.colors
    val title = activity.title.resolve(ActivitiesStrings.lang)
    PressableCard(onClick = onClick, modifier = modifier, description = title) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                ActivityArt(activity, Modifier.fillMaxSize(), emojiSize = 44)
                if (creation.photoUri != null) {
                    AsyncImage(
                        model = creation.photoUri,
                        contentDescription = ActivitiesStrings.photoOf(title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(creationDateLabel(creation.completedAt), style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1)
            }
        }
    }
}

// ---------- Category ----------

@Composable
fun ActivityCategoryScreen(category: ActivityCategory, onBack: () -> Unit, onOpenActivity: (String) -> Unit) {
    val activities = ActivityCatalog.inCategory(category)
    ActivitiesScreen(title = "${category.emoji} ${ActivitiesStrings.category(category)}", onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(Gutter),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            if (activities.isEmpty()) {
                InfoCard {
                    Text(category.emoji, fontSize = 48.sp)
                    Text(ActivitiesStrings.comingSoon(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary)
                }
            }
            activities.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    row.forEach { a -> ActivityCard(a, onClick = { onOpenActivity(a.id) }, modifier = Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ---------- Details ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityDetailsScreen(activity: CraftActivity, analytics: ActivityAnalytics, onBack: () -> Unit, onStart: () -> Unit) {
    LaunchedEffect(activity.id) { analytics.track(ActivityEvent.ActivityOpened, activity.id) }
    val c = TamixaTheme.colors
    val lang = ActivitiesStrings.lang
    val title = activity.title.resolve(lang)
    ActivitiesScreen(title = title, onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            Box(Modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaTheme.shapes.cardRadius))) {
                ActivityArt(activity, Modifier.fillMaxWidth().height(200.dp), hero = true, emojiSize = 110)
            }
            Text(
                "${activity.icon} $title",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = c.textOnBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(activity.tagline.resolve(lang), style = MaterialTheme.typography.bodyLarge, color = c.textOnBackgroundSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                FactTile("🎂", ActivitiesStrings.age(), "${activity.ageBand.min}–${activity.ageBand.max}", Modifier.weight(1f))
                FactTile("⏱", ActivitiesStrings.time(), ActivitiesStrings.minutes(activity.durationMin), Modifier.weight(1f))
                FactTile("⭐", ActivitiesStrings.level(), ActivitiesStrings.difficulty(activity.difficulty), Modifier.weight(1f))
            }
            InfoCard {
                Text(ActivitiesStrings.skills(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activity.skills.forEach { ThemedChip(it.resolve(lang)) }
                }
            }
            InfoCard {
                Text(ActivitiesStrings.safety(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                if (activity.safety.scissors) SafetyRow("✂️", ActivitiesStrings.scissors())
                if (activity.safety.glue) SafetyRow("🧴", ActivitiesStrings.glue())
                SafetyRow(if (activity.safety.adultHelp == AdultHelp.None) "👍" else "🧑‍🤝‍🧑", ActivitiesStrings.adultHelp(activity.safety.adultHelp))
            }
            BigButton(ActivitiesStrings.letsMakeIt(), onClick = onStart)
        }
    }
}

@Composable
private fun FactTile(emoji: String, label: String, value: String, modifier: Modifier) {
    val c = TamixaTheme.colors
    Column(
        modifier.themedCard(RoundedCornerShape(TamixaTheme.shapes.tileRadius)).padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 22.sp)
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.textSecondary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, maxLines = 1)
    }
}

@Composable
private fun SafetyRow(emoji: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = TamixaTheme.colors.textPrimary)
    }
}

// ---------- Materials ----------

@Composable
fun ActivityMaterialsScreen(
    activity: CraftActivity,
    analytics: ActivityAnalytics,
    onBack: () -> Unit,
    onReady: () -> Unit,
    onChooseAnother: () -> Unit,
) {
    var missing by remember(activity.id) { mutableStateOf(setOf<String>()) }
    ActivitiesScreen(title = ActivitiesStrings.getReady(), subtitle = activity.title.resolve(ActivitiesStrings.lang), onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            Text(ActivitiesStrings.getReadyHint(), style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textOnBackgroundSoft)
            activity.materials.forEach { m ->
                MaterialCard(m, activity.tint, isMissing = m.id in missing, onToggle = { missing = if (m.id in missing) missing - m.id else missing + m.id })
            }
            Spacer(Modifier.height(4.dp))
            BigButton(ActivitiesStrings.iHaveEverything(), onClick = {
                analytics.track(ActivityEvent.MaterialsCompleted, activity.id)
                onReady()
            })
            SoftButton(ActivitiesStrings.chooseAnother(), onClick = onChooseAnother)
        }
    }
}

@Composable
private fun MaterialCard(material: CraftMaterial, tint: Pair<Long, Long>, isMissing: Boolean, onToggle: () -> Unit) {
    val c = TamixaTheme.colors
    val lang = ActivitiesStrings.lang
    val name = material.item.resolve(lang)
    PressableCard(onClick = onToggle, modifier = Modifier.fillMaxWidth(), description = name) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiTile(material.pictureIcon, tint, 72.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                    if (material.optional) {
                        Spacer(Modifier.height(4.dp))
                        ThemedChip(ActivitiesStrings.optional(), muted = true)
                    }
                }
                if (material.substitutes.isNotEmpty()) Text(if (isMissing) "▲" else "?", fontSize = 20.sp, color = c.link)
            }
            AnimatedVisibility(isMissing && material.substitutes.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ActivitiesStrings.dontHave(name), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                    Text(ActivitiesStrings.youCanUse(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    material.substitutes.forEach { s ->
                        Text("• ${s.resolve(lang)}", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    }
                }
            }
        }
    }
}
