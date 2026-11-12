package com.tamixa.ui.screen.activities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.tamixa.activities.ActivitiesStore
import com.tamixa.activities.ActivityCatalog
import com.tamixa.activities.UploadPermission
import com.tamixa.activities.photo.CreationPhotoFlow
import com.tamixa.platform.currentTimeMillis
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.ActivitiesStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

/** Every finished craft, newest first. The gallery is the star; badges sit in a small strip above it. */
@Composable
fun MyCreationsScreen(
    store: ActivitiesStore,
    onBack: () -> Unit,
    onOpenCreation: (String) -> Unit,
    onMakeSomething: () -> Unit,
) {
    LaunchedEffect(Unit) { store.load() }
    val save by store.save.collectAsState()
    val reducedMotion = rememberReducedMotion()
    ActivitiesScreen(title = "🖼 ${ActivitiesStrings.myCreations()}", onBack = onBack) {
        if (save.creations.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(Gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Gap, Alignment.CenterVertically),
            ) {
                Text("🎨", fontSize = 72.sp)
                Text(ActivitiesStrings.noCreationsYet(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textOnBackground, textAlign = TextAlign.Center)
                BigButton(ActivitiesStrings.makeSomething(), onClick = onMakeSomething)
            }
            return@ActivitiesScreen
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(Gap),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            if (save.badges.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "badges") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🏅 ${ActivitiesStrings.badges()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textOnBackground)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ActivityCatalog.all.filter { it.badge.id in save.badges }, key = { it.badge.id }) { a ->
                                BadgeMedal(a.badge.icon, size = 44.dp)
                            }
                        }
                    }
                }
            }
            items(save.creations, key = { it.id }) { c ->
                val activity = ActivityCatalog.find(c.activityId) ?: return@items
                // A just-saved creation pops into the gallery.
                val fresh = !reducedMotion && currentTimeMillis() - c.completedAt < 15_000
                val pop = remember(c.id) { Animatable(if (fresh) 0.6f else 1f) }
                LaunchedEffect(c.id) { if (fresh) pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
                CreationTile(c, activity, onClick = { onOpenCreation(c.id) }, modifier = Modifier.scale(pop.value))
            }
        }
    }
}

/** One creation: photo or art, date, badge, what was noticed, the bonus idea and (when on) the maker tip. */
@Composable
fun CreationDetailsScreen(
    creationId: String,
    store: ActivitiesStore,
    flow: CreationPhotoFlow,
    onBack: () -> Unit,
    onAddPhoto: () -> Unit,
    onMakeAgain: (String) -> Unit,
) {
    val save by store.save.collectAsState()
    val creation = save.creation(creationId)
    val activity = creation?.let { ActivityCatalog.find(it.activityId) }
    // Still loading, or just deleted (deleting already navigates back).
    if (creation == null || activity == null) return
    val c = TamixaTheme.colors
    val lang = ActivitiesStrings.lang
    val title = activity.title.resolve(lang)
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var showBadge by remember { mutableStateOf(false) }
    ActivitiesScreen(title = "${activity.icon} $title", subtitle = creationDateLabel(creation.completedAt), onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).themedCard(RoundedCornerShape(TamixaTheme.shapes.cardRadius))) {
                ActivityArt(activity, Modifier.fillMaxSize(), hero = true, emojiSize = 120)
                if (creation.photoUri != null) {
                    AsyncImage(creation.photoUri, ActivitiesStrings.photoOf(title), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BadgeMedal(activity.badge.icon, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(activity.badge.title.resolve(lang), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, modifier = Modifier.weight(1f))
                    SoftButton(ActivitiesStrings.myBadge(), onClick = { showBadge = true }, modifier = Modifier.width(140.dp))
                }
            }
            if (creation.observations.isNotEmpty() && !creation.photoLooksUnrelated) {
                InfoCard {
                    creation.observations.forEachIndexed { i, o ->
                        Text("${if (i == 0) "🟢" else "🟠"}  ${ActivitiesStrings.iCanSee(o.feature)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                    }
                }
            }
            val bonus = creation.bonusIdeaShown?.let { activity.bonusIdeas.getOrNull(it) }
            val tip = creation.makerTipShown?.takeIf { save.settings.makerTipsEnabled }?.let { activity.makerTips.getOrNull(it) }
            if (bonus != null || tip != null) {
                InfoCard {
                    if (bonus != null) {
                        Text(ActivitiesStrings.bonusIdea(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.link)
                        Text(bonus.resolve(lang) + "!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                    }
                    if (tip != null) {
                        Text(ActivitiesStrings.makerTip(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.link)
                        Text(tip.resolve(lang), style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                    }
                }
            }
            if (creation.photoUri == null) BigButton(ActivitiesStrings.addPhoto(), onClick = onAddPhoto)
            SoftButton(ActivitiesStrings.makeItAgain(), onClick = { onMakeAgain(activity.id) })
            SoftButton(ActivitiesStrings.deleteCreation(), onClick = { confirmDelete = true })
        }
    }
    if (showBadge) BadgeDialog(activity, onDismiss = { showBadge = false })
    if (confirmDelete) {
        ConfirmDialog(
            title = ActivitiesStrings.deleteCreation(),
            message = ActivitiesStrings.deleteCreationConfirm(),
            confirm = ActivitiesStrings.delete(),
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    flow.deleteCreation(creationId)
                    onBack()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/**
 * Grown-up controls for Activities: photo sharing (Never / Ask every time / Always), Maker Tips, where photos are kept,
 * and deleting photos. Opens behind the same grown-up check used before uploads.
 */
@Composable
fun ActivitySettingsScreen(store: ActivitiesStore, flow: CreationPhotoFlow, onBack: () -> Unit, onMessage: (String) -> Unit) {
    LaunchedEffect(Unit) { store.load() }
    val save by store.save.collectAsState()
    var unlocked by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = TamixaTheme.colors
    ActivitiesScreen(title = ActivitiesStrings.parentSettingsTitle(), onBack = onBack) {
        if (!unlocked) return@ActivitiesScreen
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Gutter).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            InfoCard {
                Text(ActivitiesStrings.uploadPermissionTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text(ActivitiesStrings.uploadPermissionSummary(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UploadPermission.entries.forEach { p ->
                        ThemedChip(
                            ActivitiesStrings.uploadPermission(p),
                            selected = save.settings.uploadPermission == p,
                            onClick = { scope.launch { store.setUploadPermission(p) } },
                        )
                    }
                }
            }
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ActivitiesStrings.makerTipsTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                        Text(ActivitiesStrings.makerTipsSummary(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                    Switch(checked = save.settings.makerTipsEnabled, onCheckedChange = { on -> scope.launch { store.setMakerTipsEnabled(on) } })
                }
            }
            InfoCard {
                Text(ActivitiesStrings.photoRetentionTitle(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.textPrimary)
                Text(ActivitiesStrings.photoRetentionBody(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Spacer(Modifier.height(4.dp))
                SoftButton(ActivitiesStrings.deleteAllPhotos(), onClick = { confirmDeleteAll = true })
            }
        }
    }
    if (!unlocked) {
        ParentGateDialog(message = ActivitiesStrings.parentSettings(), onApproved = { unlocked = true }, onDeclined = onBack)
    }
    if (confirmDeleteAll) {
        ConfirmDialog(
            title = ActivitiesStrings.deleteAllPhotos(),
            message = ActivitiesStrings.deleteAllPhotosConfirm(),
            confirm = ActivitiesStrings.delete(),
            onConfirm = {
                confirmDeleteAll = false
                scope.launch {
                    flow.deleteAllPhotos()
                    onMessage(ActivitiesStrings.photosDeleted())
                }
            },
            onDismiss = { confirmDeleteAll = false },
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().dialogCard().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(Gap),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary)
            Text(message, style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftButton(ActivitiesStrings.cancel(), onClick = onDismiss, modifier = Modifier.weight(1f))
                BigButton(confirm, onClick = onConfirm, modifier = Modifier.weight(1f))
            }
        }
    }
}
