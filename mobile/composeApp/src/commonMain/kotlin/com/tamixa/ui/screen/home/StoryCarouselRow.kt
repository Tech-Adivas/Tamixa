package com.tamixa.ui.screen.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.HomeStrings
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.heading
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlin.math.abs

/*
 * Home story carousel under the Zoom From Wall hero (2026-11-27): published stories of one kind (கதையோடு விளையாடு,
 * எதிர் புதிர்) as a 3D cover carousel. The middle cover is big and lit; its neighbours peek in from both sides, turned
 * and dimmed. It glides to the next story every few seconds and pauses while the child drags it. Swipe position is read
 * in the layer only, so scrolling does not recompose the covers.
 */

private const val AUTO_ADVANCE_MS = 4200L

@Composable
internal fun StoryCarouselRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    if (stories.isEmpty()) return
    val reduceMotion = platformIsReduceMotionEnabled()
    // Many virtual pages so the carousel can keep gliding forward and loop; starts on the first story.
    val loop = if (stories.size > 1) 1000 else 1
    val start = if (stories.size > 1) (loop / 2) - (loop / 2) % stories.size else 0
    val pager = rememberPagerState(initialPage = start) { stories.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()

    if (!reduceMotion && stories.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(750))
        }
    }

    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 78.dp),
            pageSpacing = (-14).dp,
            modifier = Modifier.fillMaxWidth().height(286.dp).padding(top = 8.dp),
            key = { it },
        ) { page ->
            val story = stories[page % stories.size]
            val title2 = story.title?.takeIf { it.isNotBlank() } ?: story.theme
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val off = (pager.currentPage - page) + pager.currentPageOffsetFraction
                    val a = abs(off).coerceIn(0f, 1f)
                    scaleX = 1f - 0.16f * a
                    scaleY = 1f - 0.16f * a
                    alpha = 1f - 0.35f * a
                    rotationY = (off * 28f).coerceIn(-28f, 28f)
                    cameraDistance = 12f * density
                    translationY = 10.dp.toPx() * a
                },
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier.fillMaxWidth().semantics { contentDescription = title2; role = Role.Button }
                        .clickable { onOpen(story) },
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(230.dp)
                            .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = TwilightPalette.goldBright, spotColor = TwilightPalette.goldBright)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.5.dp, TwilightPalette.goldBright.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                            .background(TwilightPalette.navyMid),
                    ) {
                        StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null, livingPhoto = true)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0xCC000000))))
                    }
                    androidx.compose.material3.Text(
                        title2,
                        style = TextStyle(color = TwilightPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 19.sp),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
                    )
                }
            }
        }
    }
}

/** One-line gold section title with a small "see all" link; the title gets all the room it needs. */
@Composable
private fun CarouselHeader(title: String, onSeeAll: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 22.dp).clip(RoundedCornerShape(2.dp)).background(TwilightPalette.goldBright))
        androidx.compose.material3.Text(
            title,
            style = TextStyle(color = TwilightPalette.ivory, fontSize = 19.sp, fontWeight = FontWeight.Bold),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 10.dp).semantics { heading() },
        )
        if (onSeeAll != null) {
            // A round gold arrow (48 dp touch target) instead of the "see all" word, so long Tamil titles fit on one line.
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onSeeAll)
                    .semantics { contentDescription = HomeStrings.seeAll() },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(50)).border(1.5.dp, TwilightPalette.goldBright, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.goldBright, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
