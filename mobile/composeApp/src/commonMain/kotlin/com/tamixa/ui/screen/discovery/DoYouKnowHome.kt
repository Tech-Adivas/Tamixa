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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import com.tamixa.ui.screen.HomeDoYouKnowSlide
import com.tamixa.ui.screen.activities.rememberReducedMotion
import com.tamixa.ui.strings.DoYouKnowStrings
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

/**
 * Home "Do You Know?": [slide] is one page of the Today's Discovery carousel (null while loading / unavailable);
 * [review] is the 🧠 Remember? card shown under the carousel only when a review is due.
 */
class DoYouKnowHome(val slide: HomeDoYouKnowSlide?, val review: (@Composable () -> Unit)?)

/** Selection, scheduling and persistence live in [DoYouKnowRepository]; this only maps its state to the home UI. */
@Composable
fun rememberDoYouKnowHome(
    repository: DoYouKnowRepository,
    onOpen: (discoveryId: String) -> Unit,
    onMyDiscoveries: () -> Unit,
): DoYouKnowHome {
    var profile by remember { mutableStateOf<DiscoveryProfile?>(null) }
    var today by remember { mutableStateOf<TodayState>(TodayState.Loading) }
    var review by remember { mutableStateOf<Pair<DueReview, Discovery>?>(null) }
    LaunchedEffect(Unit) {
        val p = repository.profile()
        profile = p
        today = repository.today(p)
        review = repository.dueReview(p.id)?.also { repository.trackReviewShown(it.first) }
    }
    val lang = DoYouKnowStrings.lang
    val reduced = rememberReducedMotion()
    val slide = when (val s = today) {
        is TodayState.Ready -> {
            val d = s.discovery
            val v = d.version(s.ageGroup)
            // Before opening: a teaser only, so the fact is still a surprise. After: the title + the short fact.
            val title = if (s.opened) d.title.resolve(lang) else DoYouKnowStrings.doYouKnow()
            val body = if (s.opened) v.short.resolve(lang) else v.teaser.resolve(lang)
            HomeDoYouKnowSlide(
                chipLabel = DoYouKnowStrings.doYouKnow(),
                title = title,
                body = body,
                button = if (s.opened) DoYouKnowStrings.seeAgain() else DoYouKnowStrings.discover(),
                onOpen = { onOpen(d.id) },
                myDiscoveriesLabel = DoYouKnowStrings.myDiscoveries(),
                onMyDiscoveries = onMyDiscoveries,
                art = { m ->
                    DiscoveryReveal(
                        illustration = d.illustration,
                        template = d.animationTemplate,
                        revealed = s.opened,
                        reducedMotion = reduced,
                        description = DoYouKnowStrings.illustrationOf(if (s.opened) d.title.resolve(lang) else DoYouKnowStrings.doYouKnow()),
                        modifier = m,
                        subjectSize = 96.dp,
                    )
                },
            )
        }
        is TodayState.VolumeExplored -> HomeDoYouKnowSlide(
            chipLabel = DoYouKnowStrings.doYouKnow(),
            title = DoYouKnowStrings.volumeExplored(s.volume),
            body = DoYouKnowStrings.volumeExploredBody(),
            button = DoYouKnowStrings.myDiscoveries(),
            onOpen = onMyDiscoveries,
            myDiscoveriesLabel = DoYouKnowStrings.myDiscoveries(),
            onMyDiscoveries = null,
            art = { m -> Box(m, contentAlignment = Alignment.Center) { Text("🎉", fontSize = 64.sp) } },
        )
        TodayState.Loading, TodayState.Unavailable -> null
    }
    val r = review
    val p = profile
    val reviewCard: (@Composable () -> Unit)? = if (r != null && p != null) {
        {
            Box(Modifier.padding(horizontal = 16.dp)) {
                RememberCard(r.second, r.first, p.ageGroup, onAnswered = { correct -> repository.completeReview(p.id, r.first, correct) })
            }
        }
    } else null
    return DoYouKnowHome(slide, reviewCard)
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
