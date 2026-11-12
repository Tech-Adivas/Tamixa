package com.tamixa.ui.screen.discovery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.discovery.AgeGroup
import com.tamixa.discovery.ChoicePrompt
import com.tamixa.discovery.Discovery
import com.tamixa.discovery.DiscoveryProfile
import com.tamixa.discovery.DoYouKnowRepository
import com.tamixa.discovery.DueReview
import com.tamixa.discovery.TodayState
import com.tamixa.discovery.resolve
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.screen.activities.PressableCard
import com.tamixa.ui.screen.activities.rememberReducedMotion
import com.tamixa.ui.strings.DoYouKnowStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

/**
 * Home section: today's "Do You Know?" banner and, when one is due, a single 🧠 Remember? card under it.
 * Selection, scheduling and persistence live in [DoYouKnowRepository]; this only renders and forwards taps.
 */
@Composable
fun DoYouKnowHomeSection(
    repository: DoYouKnowRepository,
    onOpen: (discoveryId: String) -> Unit,
    onMyDiscoveries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var profile by remember { mutableStateOf<DiscoveryProfile?>(null) }
    var today by remember { mutableStateOf<TodayState>(TodayState.Loading) }
    var review by remember { mutableStateOf<Pair<DueReview, Discovery>?>(null) }
    LaunchedEffect(Unit) {
        val p = repository.profile()
        profile = p
        today = repository.today(p)
        review = repository.dueReview(p.id)?.also { repository.trackReviewShown(it.first) }
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DoYouKnowBanner(today, onOpen = onOpen, onMyDiscoveries = onMyDiscoveries)
        val r = review
        val p = profile
        if (r != null && p != null) {
            RememberCard(r.second, r.first, p.ageGroup, onAnswered = { correct -> repository.completeReview(p.id, r.first, correct) })
        }
    }
}

@Composable
private fun DoYouKnowBanner(state: TodayState, onOpen: (String) -> Unit, onMyDiscoveries: () -> Unit) {
    val lang = DoYouKnowStrings.lang
    val reduced = rememberReducedMotion()
    val shape = RoundedCornerShape(28.dp)
    val gradient = Brush.linearGradient(listOf(Color(0xFFEFE7FF), Color(0xFFD9ECFF), Color(0xFFFFF1DA)))
    when (state) {
        TodayState.Loading -> Box(
            Modifier.fillMaxWidth().height(172.dp).themedCard(shape).semantics { contentDescription = DoYouKnowStrings.loadingDiscovery() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(TamixaTheme.colors.progressTrack))
                Box(Modifier.width(180.dp).height(14.dp).clip(RoundedCornerShape(50)).background(TamixaTheme.colors.progressTrack))
            }
        }
        is TodayState.Ready -> {
            val d = state.discovery
            val v = d.version(state.ageGroup)
            val title = if (state.opened) d.title.resolve(lang) else v.teaser.resolve(lang)
            PressableCard(
                onClick = { onOpen(d.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                description = "${DoYouKnowStrings.openDiscovery()}: $title",
            ) {
                Box(Modifier.background(gradient)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip(if (state.opened) "✨ ${DoYouKnowStrings.todaysDiscovery()}" else "✨ ${DoYouKnowStrings.doYouKnow().uppercase()}")
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 22.sp),
                                color = Color(0xFF1E1B4B),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            CtaPill("${if (state.opened) DoYouKnowStrings.seeAgain() else DoYouKnowStrings.discover()} →")
                        }
                        DiscoveryReveal(
                            illustration = d.illustration,
                            template = d.animationTemplate,
                            revealed = state.opened,
                            reducedMotion = reduced,
                            description = DoYouKnowStrings.illustrationOf(if (state.opened) d.title.resolve(lang) else DoYouKnowStrings.doYouKnow()),
                            modifier = Modifier.size(124.dp),
                            subjectSize = 96.dp,
                        )
                    }
                }
            }
            MyDiscoveriesLink(onMyDiscoveries)
        }
        is TodayState.VolumeExplored -> {
            Column(
                Modifier.fillMaxWidth().themedCard(shape).background(gradient).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("🎉", fontSize = 40.sp)
                Text(DoYouKnowStrings.volumeExplored(state.volume), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF1E1B4B))
                Text(DoYouKnowStrings.volumeExploredBody(), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4B4870), textAlign = TextAlign.Center)
            }
            MyDiscoveriesLink(onMyDiscoveries)
        }
        TodayState.Unavailable -> Box(
            Modifier.fillMaxWidth().themedCard(shape).background(gradient).padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("✨ ${DoYouKnowStrings.somethingSurprising()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF1E1B4B))
        }
    }
}

@Composable
private fun MyDiscoveriesLink(onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("📚", fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        Text("${DoYouKnowStrings.myDiscoveries()} →", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.link)
    }
}

@Composable
internal fun Chip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = Color(0xFF5B21B6),
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.85f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun CtaPill(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        color = Color.White,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(TamixaTheme.colors.primaryButton))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// ---------- Remember? ----------

/** ~5-second review: picture choices, immediate gentle feedback, then the fact. Never "wrong" or a score. */
@Composable
private fun RememberCard(discovery: Discovery, review: DueReview, ageGroup: AgeGroup, onAnswered: suspend (Boolean) -> Unit) {
    val lang = DoYouKnowStrings.lang
    val scope = rememberCoroutineScope()
    var picked by remember(review) { mutableStateOf<Int?>(null) }
    val q = discovery.reviewQuestion
    Column(
        Modifier.fillMaxWidth().themedCard(RoundedCornerShape(24.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("🧠 ${DoYouKnowStrings.remember().uppercase()}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.link)
        Text(q.prompt.resolve(lang), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textPrimary)
        PictureChoices(q, picked, compact = true) { i ->
            if (picked == null) {
                picked = i
                scope.launch { onAnswered(i == q.correctIndex) }
            }
        }
        val p = picked
        AnimatedVisibility(p != null, enter = fadeIn() + scaleIn(spring(Spring.DampingRatioMediumBouncy))) {
            if (p != null) {
                val answer = q.choices[q.correctIndex]
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text(
                        if (p == q.correctIndex) "${DoYouKnowStrings.thatsIt()} ${answer.emoji}" else "${DoYouKnowStrings.almost(answer.label.resolve(lang))} ${answer.emoji}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = TamixaTheme.colors.textPrimary,
                    )
                    Text(discovery.version(ageGroup).short.resolve(lang), style = MaterialTheme.typography.bodyLarge, color = TamixaTheme.colors.textSecondary)
                }
            }
        }
    }
}

/**
 * Large picture choices. After a pick the right answer gets a ✓ badge (shape + text, not colour alone); a different pick
 * is simply dimmed — no shake, no red.
 */
@Composable
internal fun PictureChoices(prompt: ChoicePrompt, picked: Int?, compact: Boolean = false, onPick: (Int) -> Unit) {
    val lang = DoYouKnowStrings.lang
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        prompt.choices.forEachIndexed { i, c ->
            val isAnswer = picked != null && i == prompt.correctIndex
            val dim = picked != null && !isAnswer
            val shape = RoundedCornerShape(22.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = if (compact) 92.dp else 124.dp)
                    .clip(shape)
                    .background(if (isAnswer) Color(0xFFE6F8EE) else Color.White.copy(alpha = if (dim) 0.55f else 0.95f))
                    .border(if (isAnswer) 3.dp else 1.5.dp, if (isAnswer) TamixaTheme.colors.success else TamixaTheme.colors.cardBorder, shape)
                    .clickable(enabled = picked == null, role = Role.Button, onClickLabel = c.label.resolve(lang)) { onPick(i) }
                    .padding(8.dp)
                    .semantics { contentDescription = c.label.resolve(lang) + if (isAnswer) " ✓" else "" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Text(c.emoji, fontSize = if (compact) 40.sp else 56.sp, modifier = Modifier.padding(4.dp))
                    if (isAnswer) Text("✓", fontSize = 16.sp, color = Color.White, modifier = Modifier.clip(CircleShape).background(TamixaTheme.colors.success).padding(horizontal = 6.dp))
                }
                Text(
                    c.label.resolve(lang),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TamixaTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
