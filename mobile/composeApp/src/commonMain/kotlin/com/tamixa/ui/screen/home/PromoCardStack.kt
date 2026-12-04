package com.tamixa.ui.screen.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.promo_decision
import com.tamixa.composeapp.generated.resources.promo_kathai_kelu
import com.tamixa.composeapp.generated.resources.promo_new
import com.tamixa.composeapp.generated.resources.promo_rashomon
import com.tamixa.domain.Story
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlin.math.min

/*
 * "Card Stack" promo strip under the Home wall (promo gallery design, picked 2026-11-29): movie-shaped (16:9) cards
 * stacked one behind the other. Each card says what a kind of story is (small text on the left) next to one of its
 * pictures, which fills the whole card (a 16:9 banner drawn for the strip). Every few seconds the front card flies
 * off to the left and the next one comes forward; the child can swipe too. Positions are read in the layer only.
 */

private const val PROMO_ADVANCE_MS = 4500L

/** One promo card. */
internal data class PromoSlide(
    val tag: String,
    val title: String,
    val line: String,
    val accent: Color,
    val story: Story,
    /** 16:9 picture made for the strip; null = the story cover, cropped. */
    val banner: DrawableResource? = null,
    val onClick: () -> Unit,
)

/** The 16:9 banners drawn for the strip (Gemini, 2026-11-30), one per kind of story. */
internal object PromoBanners {
    val rashomon get() = Res.drawable.promo_rashomon
    val kathaiKelu get() = Res.drawable.promo_kathai_kelu
    val decision get() = Res.drawable.promo_decision

    /** The புதுசு banner is drawn for story 108 only; other new stories show their cover. */
    fun forNewStory(storyId: Long): DrawableResource? = if (storyId == 108L) Res.drawable.promo_new else null
}

@Composable
internal fun PromoCardStack(slides: List<PromoSlide>, apiBaseUrl: String?) {
    if (slides.isEmpty()) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val loop = if (slides.size > 1) 1000 else 1
    val start = if (slides.size > 1) (loop / 2) - (loop / 2) % slides.size else 0
    val pager = rememberPagerState(initialPage = start) { slides.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    if (!reduceMotion && slides.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(PROMO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp)) {
        Text(
            TwilightStrings.promoTitle(),
            style = TextStyle(color = TwilightPalette.goldBright, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 18.dp).semantics { heading() },
        )
        HorizontalPager(
            state = pager,
            // Top padding leaves room for the cards waiting behind, which peek out above the front one.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 4.dp),
            beyondViewportPageCount = 3,
            modifier = Modifier.fillMaxWidth(),
            key = { it },
        ) { page ->
            val slide = slides[page % slides.size]
            // The card leaving to the left stays on top; behind the front card, nearer ones win. Only the order matters,
            // so it is a whole step that changes when a card passes another, not on every frame of the slide (reading
            // the swipe position here directly recomposed every card on every frame and made the slide stutter).
            val z by remember(page) {
                derivedStateOf {
                    val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                    if (d < 0f) 100f else 50f - kotlin.math.floor(d)
                }
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    .zIndex(z)
                    .graphicsLayer {
                        val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                        val stride = size.width
                        if (d < 0f) {
                            translationX = d * stride * 1.15f - d * stride
                            rotationZ = d * 10f
                            alpha = (1f + d).coerceIn(0f, 1f)
                        } else {
                            translationX = -d * stride
                            translationY = -min(d, 3f) * 14.dp.toPx()
                            val s = 1f - min(d, 3f) * 0.06f
                            scaleX = s
                            scaleY = s
                            alpha = if (d > 2.8f) 0f else 1f
                        }
                    },
            ) {
                PromoCard(slide, apiBaseUrl, pager, page)
            }
        }
        PromoDots(pager, slides)
    }
}

@Composable
private fun PromoCard(slide: PromoSlide, apiBaseUrl: String?, pager: PagerState, page: Int) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxSize()
            .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .border(1.dp, slide.accent.copy(alpha = 0.45f), shape)
            .background(TwilightPalette.navyMid)
            .semantics { contentDescription = slide.title; role = Role.Button }
            .clickable(onClick = slide.onClick),
    ) {
        // The picture fills the whole card: a 16:9 banner drawn for the strip, or the story cover cropped to fit.
        if (slide.banner != null) {
            Image(
                painterResource(slide.banner), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
        } else {
            StoryCoverImage(slide.story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
        }
        // Dark on the left so the small text reads; the right side stays clear.
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(0f to Color(0xE6000000), 0.42f to Color(0x8C000000), 0.7f to Color.Transparent),
            ),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0x66000000))))
        // Small text on the left.
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxWidth(0.52f).padding(start = 14.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                slide.tag,
                style = TextStyle(color = slide.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(slide.accent.copy(alpha = 0.16f))
                    .border(1.dp, slide.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Text(
                slide.title,
                style = TextStyle(color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                slide.line,
                style = TextStyle(color = Color.White.copy(alpha = 0.78f), fontSize = 9.5.sp, lineHeight = 13.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "▶ " + TwilightStrings.promoListen(),
                style = TextStyle(color = Color(0xFF1A1200), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFE08A), TwilightPalette.goldBright)))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        // Cards waiting behind the front one are dimmed.
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                alpha = if (d > 0f) min(d, 2f) * 0.25f else 0f
            }.background(Color.Black),
        )
    }
}

@Composable
private fun PromoDots(pager: PagerState, slides: List<PromoSlide>) {
    val current = pager.currentPage % slides.size
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        slides.forEachIndexed { i, s ->
            val on = i == current
            Box(
                Modifier.padding(horizontal = 3.dp).height(5.dp).width(if (on) 16.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (on) s.accent else Color.White.copy(alpha = 0.3f)),
            )
        }
    }
}
