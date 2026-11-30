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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayArrow
import com.tamixa.ui.strings.TwilightStrings

/*
 * Home story carousel under the Zoom From Wall hero (2026-11-27): published stories of one kind (கதையோடு விளையாடு,
 * எதிர் புதிர்) as a 3D cover carousel. The middle cover is big and lit; its neighbours peek in from both sides, turned
 * and dimmed. It glides to the next story every few seconds and pauses while the child drags it. Swipe position is read
 * in the layer only, so scrolling does not recompose the covers.
 */

private const val AUTO_ADVANCE_MS = 4200L

/** How a Home story row moves. */
internal enum class CarouselStyle {
    /** Middle cover big and lit, neighbours turned 28° and dimmed. */
    Coverflow,

    /**
     * "Round Theatre" (carousel gallery design 26, picked for கதை கேளு on 2026-11-28): the child stands in the middle of
     * a round stage and the stories curve around them in gold; side covers come nearer and turn inward, the chosen one
     * stands at the far centre, lit.
     */
    RoundTheatre,

    /**
     * "Window Parallax" (carousel gallery design 08, picked for சொல்லியடி on 2026-11-28): one big cover at a time with
     * the neighbours peeking in, turned and dimmed; while a cover moves, its picture slides the other way inside its
     * frame, like looking through a window.
     */
    WindowParallax,

    /**
     * "Momentum Tilt" (carousel gallery design 33, picked for every Home story row on 2026-11-29): a flat row of
     * covers that leans into the direction it moves, as if it had weight (up to 35°, by speed), then settles flat with
     * a spring; covers away from the middle step back and dim.
     */
    MomentumTilt,

    /**
     * "Spotlight Lift" (carousel gallery design 30, picked for every Home story row on 2026-11-29): a clean flat row
     * like a streaming app; the chosen cover grows to full size and lifts towards the child with a deep soft shadow
     * and a gold rim, while the others sit back smaller and dimmer.
     */
    SpotlightLift,

    /**
     * "Poster Row" (2026-11-30, user picked the Saved tab's தொடர்ந்து கேளுங்க look for every Home row): a plain swipeable
     * row of portrait covers with a thin gold rim, a small play badge in the top-right corner, and the title and length
     * underneath. No auto-advance and no 3D, so it reads calm and professional.
     */
    PosterRow,
}

@Composable
internal fun StoryCarouselRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
    style: CarouselStyle = CarouselStyle.Coverflow,
) {
    if (stories.isEmpty()) return
    if (style == CarouselStyle.RoundTheatre) {
        RoundTheatreRow(title, stories, apiBaseUrl, onSeeAll, onOpen)
        return
    }
    if (style == CarouselStyle.WindowParallax) {
        WindowParallaxRow(title, stories, apiBaseUrl, onSeeAll, onOpen)
        return
    }
    if (style == CarouselStyle.MomentumTilt) {
        MomentumTiltRow(title, stories, apiBaseUrl, onSeeAll, onOpen)
        return
    }
    if (style == CarouselStyle.PosterRow) {
        PosterRow(title, stories, apiBaseUrl, onSeeAll, onOpen)
        return
    }
    if (style == CarouselStyle.SpotlightLift) {
        SpotlightLiftRow(title, stories, apiBaseUrl, onSeeAll, onOpen)
        return
    }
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

/** Round Theatre geometry (dp and degrees), from the gallery design. */
private object Theatre {
    const val STEP_DEG = 36f
    const val RADIUS = 230f
    const val DEPTH = 130f
    const val PERSPECTIVE = 900f
    const val TURN = 0.9f
    // Bigger covers (user, 2026-11-28).
    val coverW = 178.dp
    val coverH = 250.dp
}

/**
 * The child stands inside a round theatre and the stories stand around them: the chosen story at the far centre, lit,
 * with a gold rim and glow; the others curve round on both sides, nearer and turned inward, in the dark.
 * The pager only provides the swipe and the loop; each cover is moved from its pager place onto the curve in the layer
 * phase (perspective is simulated by scale), so scrolling does not recompose the covers' content.
 */
@Composable
private fun RoundTheatreRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val loop = if (stories.size > 1) 1000 else 1
    val start = if (stories.size > 1) (loop / 2) - (loop / 2) % stories.size else 0
    val pager = rememberPagerState(initialPage = start) { stories.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    if (!reduceMotion && stories.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    val gold = TwilightPalette.goldBright
    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        // No gold floor ring under the covers (removed at the user's request, 2026-11-28).
        BoxWithConstraints(Modifier.fillMaxWidth().height(Theatre.coverH + 24.dp).padding(top = 6.dp)) {
            val sidePad = ((maxWidth - Theatre.coverW) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = 3,
                modifier = Modifier.fillMaxSize(),
                key = { it },
            ) { page ->
                val story = stories[page % stories.size]
                val title2 = story.title?.takeIf { it.isNotBlank() } ?: story.theme
                // Nearer covers are drawn on top, but the chosen one always wins (it is the lit one in front of the curve).
                val dNow = page - (pager.currentPage + pager.currentPageOffsetFraction)
                Box(
                    Modifier.fillMaxSize()
                        .zIndex(if (abs(dNow) < 0.5f) 10f else 5f - abs(dNow))
                        .graphicsLayer {
                            val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                            val ad = abs(d)
                            val ang = d.coerceIn(-3f, 3f) * Theatre.STEP_DEG
                            val rad = ang * (kotlin.math.PI.toFloat() / 180f)
                            val c = kotlin.math.cos(rad)
                            val zDp = (1f - c) * Theatre.DEPTH - 30f
                            val persp = Theatre.PERSPECTIVE / (Theatre.PERSPECTIVE - zDp)
                            // Move the cover from its place in the pager row onto the curve.
                            val stride = size.width
                            translationX = (kotlin.math.sin(rad) * Theatre.RADIUS).dp.toPx() - d * stride
                            scaleX = 0.9f * persp
                            scaleY = 0.9f * persp
                            rotationY = -ang * Theatre.TURN
                            cameraDistance = 10f * density
                            alpha = (1.4f - ad * 0.42f).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier.fillMaxWidth().semantics { contentDescription = title2; role = Role.Button }
                            .clickable { onOpen(story) },
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(Theatre.coverH)
                                .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = gold, spotColor = gold)
                                .clip(RoundedCornerShape(18.dp))
                                .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), gold, TwilightPalette.goldDeep)), RoundedCornerShape(18.dp))
                                .background(TwilightPalette.navyMid),
                        ) {
                            StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null, livingPhoto = true)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xD9000000))))
                            // Stage lighting: covers away from the centre stand in the dark.
                            Box(
                                Modifier.fillMaxSize().graphicsLayer {
                                    val ad = abs(page - (pager.currentPage + pager.currentPageOffsetFraction))
                                    alpha = if (ad < 1f) ad * 0.35f else 0.4f
                                }.background(Color(0xFF020B0B)),
                            )
                            androidx.compose.material3.Text(
                                title2,
                                style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp),
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Window Parallax geometry (dp and degrees), from the gallery design. */
private object Window {
    val coverW = 196.dp
    val coverH = 270.dp
    const val SPACING = 176f
    const val DEPTH = 90f
    const val TURN = 18f
    const val PERSPECTIVE = 900f
    const val PARALLAX = 34f
}

/**
 * One big cover at a time for சொல்லியடி: the neighbours peek in from both sides, turned 18° and dimmed; while a cover
 * moves, its picture slides the other way inside the frame (parallax), so the cover feels like a window onto the story.
 * As in [RoundTheatreRow], the pager only provides the swipe and the loop; covers are placed in the layer phase.
 */
@Composable
private fun WindowParallaxRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val loop = if (stories.size > 1) 1000 else 1
    val start = if (stories.size > 1) (loop / 2) - (loop / 2) % stories.size else 0
    val pager = rememberPagerState(initialPage = start) { stories.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    if (!reduceMotion && stories.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(850, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    val gold = TwilightPalette.goldBright
    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        BoxWithConstraints(Modifier.fillMaxWidth().height(Window.coverH + 30.dp).padding(top = 8.dp)) {
            val sidePad = ((maxWidth - Window.coverW) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize(),
                key = { it },
            ) { page ->
                val story = stories[page % stories.size]
                val title2 = story.title?.takeIf { it.isNotBlank() } ?: story.theme
                val dNow = page - (pager.currentPage + pager.currentPageOffsetFraction)
                Box(
                    Modifier.fillMaxSize()
                        .zIndex(10f - abs(dNow))
                        .graphicsLayer {
                            val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                            val ad = abs(d)
                            val near = ad.coerceAtMost(1f)
                            val zDp = -near * Window.DEPTH
                            val persp = Window.PERSPECTIVE / (Window.PERSPECTIVE - zDp)
                            translationX = (d * Window.SPACING).dp.toPx() - d * size.width
                            val s = (1.04f - near * 0.2f) * persp
                            scaleX = s
                            scaleY = s
                            rotationY = -d.coerceIn(-1.5f, 1.5f) * Window.TURN
                            cameraDistance = 10f * density
                            alpha = (1.3f - ad * 0.5f).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(Window.coverH)
                            .semantics { contentDescription = title2; role = Role.Button }
                            .clickable { onOpen(story) }
                            .shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = gold, spotColor = gold)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), gold, TwilightPalette.goldDeep)), RoundedCornerShape(20.dp))
                            .background(TwilightPalette.navyMid),
                    ) {
                        // The picture is a little wider than the frame and slides against the cover's movement.
                        StoryCoverImage(
                            story,
                            Modifier.fillMaxSize().graphicsLayer {
                                val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                                scaleX = 1.22f
                                scaleY = 1.22f
                                translationX = -(d.coerceIn(-1.5f, 1.5f) * Window.PARALLAX).dp.toPx()
                            },
                            apiBaseUrl = apiBaseUrl, clipPriority = null, livingPhoto = true,
                        )
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xE0000000))))
                        // Covers away from the middle sit back in shadow.
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                alpha = abs(page - (pager.currentPage + pager.currentPageOffsetFraction)).coerceAtMost(1f) * 0.4f
                            }.background(Color(0xFF020B0B)),
                        )
                        androidx.compose.material3.Text(
                            title2,
                            style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp),
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 11.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Momentum Tilt geometry (dp, degrees, pages per second), from the gallery design. */
private object Tilt {
    val coverW = 176.dp
    val coverH = 246.dp
    const val SPACING = 150f
    const val DEPTH = 70f
    const val PERSPECTIVE = 900f
    /** Degrees of lean per page-per-second of speed, and the most it leans. */
    const val LEAN_PER_SPEED = 20f
    const val MAX_LEAN = 35f
    const val SPREAD_TURN = 6f
}

/**
 * Every Home story row: a flat row of covers that leans into its movement. The row's speed (pages per second) is
 * measured every frame from the pager and smoothed; covers turn by it (up to [Tilt.MAX_LEAN]) and roll slightly, so a
 * swipe or the auto-glide feels like moving something with weight, and the row settles flat when it stops. As in
 * [RoundTheatreRow], the pager only provides the swipe and the loop; covers are placed in the layer phase.
 */
@Composable
private fun MomentumTiltRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val loop = if (stories.size > 1) 1000 else 1
    val start = if (stories.size > 1) (loop / 2) - (loop / 2) % stories.size else 0
    val pager = rememberPagerState(initialPage = start) { stories.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    if (!reduceMotion && stories.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(850, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    // The row's speed, measured each frame and smoothed; read only in the layer phase.
    val speed = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    if (!reduceMotion) {
        LaunchedEffect(pager) {
            var lastPos = pager.currentPage + pager.currentPageOffsetFraction
            var lastNs = androidx.compose.runtime.withFrameNanos { it }
            while (true) androidx.compose.runtime.withFrameNanos { now ->
                val pos = pager.currentPage + pager.currentPageOffsetFraction
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.1f)
                val v = ((pos - lastPos) / dt).coerceIn(-6f, 6f)
                speed.floatValue = speed.floatValue * 0.82f + v * 0.18f
                lastPos = pos
                lastNs = now
            }
        }
    }
    val gold = TwilightPalette.goldBright
    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        BoxWithConstraints(Modifier.fillMaxWidth().height(Tilt.coverH + 28.dp).padding(top = 8.dp)) {
            val sidePad = ((maxWidth - Tilt.coverW) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize(),
                key = { it },
            ) { page ->
                val story = stories[page % stories.size]
                val title2 = story.title?.takeIf { it.isNotBlank() } ?: story.theme
                val dNow = page - (pager.currentPage + pager.currentPageOffsetFraction)
                Box(
                    Modifier.fillMaxSize()
                        .zIndex(10f - abs(dNow))
                        .graphicsLayer {
                            val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                            val near = abs(d).coerceAtMost(1f)
                            val zDp = -abs(d).coerceAtMost(2f) * Tilt.DEPTH
                            val persp = Tilt.PERSPECTIVE / (Tilt.PERSPECTIVE - zDp)
                            translationX = (d * Tilt.SPACING).dp.toPx() - d * size.width
                            val s = (1f - near * 0.14f) * persp
                            scaleX = s
                            scaleY = s
                            val v = speed.floatValue
                            rotationY = (-v * Tilt.LEAN_PER_SPEED).coerceIn(-Tilt.MAX_LEAN, Tilt.MAX_LEAN) - d.coerceIn(-2f, 2f) * Tilt.SPREAD_TURN
                            rotationZ = (v * 2f).coerceIn(-4f, 4f)
                            cameraDistance = 10f * density
                            alpha = (1.4f - abs(d) * 0.4f).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(Tilt.coverH)
                            .semantics { contentDescription = title2; role = Role.Button }
                            .clickable { onOpen(story) }
                            .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = gold, spotColor = gold)
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), gold, TwilightPalette.goldDeep)), RoundedCornerShape(18.dp))
                            .background(TwilightPalette.navyMid),
                    ) {
                        StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null, livingPhoto = true)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xE0000000))))
                        // Covers away from the middle sit back a little darker.
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                alpha = abs(page - (pager.currentPage + pager.currentPageOffsetFraction)).coerceAtMost(1.5f) * 0.25f
                            }.background(Color(0xFF020B0B)),
                        )
                        androidx.compose.material3.Text(
                            title2,
                            style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 11.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Spotlight Lift geometry (dp), from the gallery design. */
private object Lift {
    val coverW = 168.dp
    val coverH = 236.dp
    /** Distance between cover centres. */
    const val SPACING = 140f
    /** Side covers are this much smaller than the lifted one. */
    const val SIDE_SCALE = 0.78f
    /** How far the lifted cover rises, in dp. */
    const val RISE = 14f
}

/**
 * Every Home story row: a clean flat row. The chosen cover is full size, lifted 14 dp with a long soft shadow and a
 * gold rim; the others are 78 % size, sit lower and dim. Nothing turns, so the row reads calm and premium. As in
 * [RoundTheatreRow], the pager only provides the swipe and the loop; covers are placed in the layer phase.
 */
@Composable
private fun SpotlightLiftRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val loop = if (stories.size > 1) 1000 else 1
    val start = if (stories.size > 1) (loop / 2) - (loop / 2) % stories.size else 0
    val pager = rememberPagerState(initialPage = start) { stories.size * loop }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    if (!reduceMotion && stories.size > 1) {
        LaunchedEffect(dragged, pager.currentPage) {
            if (dragged) return@LaunchedEffect
            delay(AUTO_ADVANCE_MS)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
    }
    val gold = TwilightPalette.goldBright
    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        BoxWithConstraints(Modifier.fillMaxWidth().height(Lift.coverH + 40.dp).padding(top = 14.dp)) {
            val sidePad = ((maxWidth - Lift.coverW) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pager,
                contentPadding = PaddingValues(horizontal = sidePad),
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize(),
                key = { it },
            ) { page ->
                val story = stories[page % stories.size]
                val title2 = story.title?.takeIf { it.isNotBlank() } ?: story.theme
                val dNow = page - (pager.currentPage + pager.currentPageOffsetFraction)
                val upNow = (1f - abs(dNow)).coerceIn(0f, 1f)
                Box(
                    Modifier.fillMaxSize()
                        .zIndex(10f - abs(dNow))
                        .graphicsLayer {
                            val d = page - (pager.currentPage + pager.currentPageOffsetFraction)
                            val up = (1f - abs(d)).coerceIn(0f, 1f)
                            translationX = (d * Lift.SPACING).dp.toPx() - d * size.width
                            translationY = ((1f - up) * Lift.RISE).dp.toPx()
                            val s = Lift.SIDE_SCALE + (1f - Lift.SIDE_SCALE) * up
                            scaleX = s
                            scaleY = s
                            alpha = (1.4f - abs(d) * 0.35f).coerceIn(0f, 1f)
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(Lift.coverH)
                            .semantics { contentDescription = title2; role = Role.Button }
                            .clickable { onOpen(story) }
                            // The long soft shadow and gold glow only on the lifted cover.
                            .shadow((4f + 24f * upNow).dp, RoundedCornerShape(18.dp), ambientColor = Color.Black, spotColor = if (upNow > 0.5f) gold else Color.Black)
                            .clip(RoundedCornerShape(18.dp))
                            .border((1f + 1.5f * upNow).dp, Brush.verticalGradient(listOf(Color(0xFFFFF1B8), gold, TwilightPalette.goldDeep)), RoundedCornerShape(18.dp))
                            .background(TwilightPalette.navyMid),
                    ) {
                        StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null, livingPhoto = true)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xE0000000))))
                        // Covers not in the spotlight sit back dimmer.
                        Box(
                            Modifier.fillMaxSize().graphicsLayer {
                                val up = (1f - abs(page - (pager.currentPage + pager.currentPageOffsetFraction))).coerceIn(0f, 1f)
                                alpha = (1f - up) * 0.5f
                            }.background(Color(0xFF020B0B)),
                        )
                        androidx.compose.material3.Text(
                            title2,
                            style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 11.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

private val PosterCoverWidth = 132.dp
private val PosterCoverHeight = 176.dp

/** A flat row of portrait covers like the Saved tab's continue row; see [CarouselStyle.PosterRow]. */
@Composable
private fun PosterRow(
    title: String,
    stories: List<Story>,
    apiBaseUrl: String?,
    onSeeAll: (() -> Unit)?,
    onOpen: (Story) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        CarouselHeader(title, onSeeAll)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(stories, key = { it.id }) { story -> PosterCard(story, apiBaseUrl, onClick = { onOpen(story) }) }
        }
    }
}

@Composable
private fun PosterCard(story: Story, apiBaseUrl: String?, onClick: () -> Unit) {
    val gold = TwilightPalette.goldBright
    val shape = RoundedCornerShape(14.dp)
    val name = story.title?.takeIf { it.isNotBlank() } ?: story.theme
    Column(
        Modifier.width(PosterCoverWidth)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
    ) {
        Box(
            Modifier.width(PosterCoverWidth).height(PosterCoverHeight)
                .clip(shape)
                .border(1.dp, gold.copy(alpha = 0.6f), shape)
                .background(TwilightPalette.navyMid),
        ) {
            StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.6f))))
            CornerPlayBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        androidx.compose.material3.Text(
            name,
            style = TextStyle(color = TwilightPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp),
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (story.readingTimeMinutes > 0) {
            androidx.compose.material3.Text(
                TwilightStrings.minutes(kotlin.math.ceil(story.readingTimeMinutes).toInt()),
                style = TextStyle(color = TwilightPalette.mist, fontSize = 11.sp),
            )
        }
    }
}

/** Small round play badge for a cover's top-right corner (decorative: the whole card is the touch target). */
@Composable
internal fun CornerPlayBadge(modifier: Modifier = Modifier) {
    val gold = TwilightPalette.goldBright
    Box(
        modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)).border(1.5.dp, gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = gold, modifier = Modifier.size(19.dp))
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
