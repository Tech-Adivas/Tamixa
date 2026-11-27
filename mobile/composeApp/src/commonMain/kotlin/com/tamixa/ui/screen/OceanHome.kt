package com.tamixa.ui.screen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tw_ico_gk
import com.tamixa.composeapp.generated.resources.tw_ico_learn
import com.tamixa.composeapp.generated.resources.tw_ico_play
import com.tamixa.composeapp.generated.resources.tw_ico_story
import com.tamixa.composeapp.generated.resources.tw_kids_listen
import com.tamixa.composeapp.generated.resources.tw_mascot
import com.tamixa.composeapp.generated.resources.tw_world_scene
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ocean Breeze Home (2026-11-23, picked by the user from the "Theme Studio Polished" prototype): a blue-to-aqua header
 * with the painted story world, sparkles and the waving 3D Tamixa star; the storybook below it; 3D category icons in
 * soft blob tiles; a daily star journey; and a bright continue card. Artwork: composeResources/drawable/tw_mascot,
 * tw_ico_*, tw_kids_listen, tw_world_scene (generated for Tamixa with the project's Gemini image model).
 */

private val OceanGutter = 20.dp
private val OceanButton get() = Brush.linearGradient(listOf(TwilightPalette.ocean, TwilightPalette.aqua))

@Composable
private fun Modifier.oceanPress(onClick: () -> Unit, label: String? = null): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, label = "oceanPress")
    return this.scale(s).clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick)
}

/** Blue-to-aqua header: brand row, greeting, big question, waving mascot and the search bar. */
@Composable
internal fun OceanHomeHeader(
    childName: String?,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit,
) {
    val reduce = platformIsReduceMotionEnabled()
    val anim = rememberInfiniteTransition(label = "oceanHeader")
    val shift by anim.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "bandShift")
    val wave by anim.animateFloat(-1f, 1f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "mascotWave")
    val twinkle by anim.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "twinkle")
    val shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(318.dp)
            .shadow(16.dp, shape, ambientColor = TwilightPalette.ocean, spotColor = TwilightPalette.ocean)
            .clip(shape),
    ) {
        val w = constraints.maxWidth.toFloat()
        val s = if (reduce) 0.5f else shift
        // Moving band: the gradient's start and end slide slowly, which reads as the colours drifting.
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    listOf(TwilightPalette.bandStart, TwilightPalette.bandMid, TwilightPalette.bandEnd),
                    start = Offset(-w * 0.4f + w * 0.5f * s, 0f),
                    end = Offset(w * 1.1f + w * 0.3f * s, w * 0.9f),
                ),
            ),
        )
        // The painted story world, faded into the band from the bottom.
        Image(
            painterResource(Res.drawable.tw_world_scene),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.BottomCenter)
                .graphicsLayer { alpha = 0.34f; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // Fade the picture's top edge into the band so no line shows.
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color.Black), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to TwilightPalette.bandStart.copy(alpha = 0.55f), 0.55f to Color.Transparent),
            ),
        )
        // Soft light circles and twinkling sparkles (drawn only; nothing recomposes).
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.32f), Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.05f), radius = size.width * 0.45f),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.95f, size.height * 0.05f),
            )
            if (!reduce) {
                val spots = listOf(0.08f to 0.22f, 0.36f to 0.10f, 0.58f to 0.30f, 0.20f to 0.55f, 0.74f to 0.16f, 0.48f to 0.62f)
                spots.forEachIndexed { i, (fx, fy) ->
                    val p = ((twinkle + i * 0.17f) % 1f)
                    val a = sin(p * PI).toFloat()
                    drawPath(sparkle(Offset(size.width * fx, size.height * fy), (5 + (i % 3) * 2).dp.toPx() * (0.5f + a * 0.5f)), Color.White.copy(alpha = a))
                }
            }
        }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenu) { Icon(Icons.Outlined.Menu, Strings.settings(), tint = Color.White) }
                Text("Tamixa", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                Icon(Icons.Filled.Star, null, tint = TwilightPalette.coral, modifier = Modifier.padding(start = 3.dp).size(20.dp))
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                        .clickable(onClickLabel = HomeStrings.notifications(), onClick = onNotifications),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Notifications, HomeStrings.notifications(), tint = Color.White, modifier = Modifier.size(22.dp))
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 11.dp).size(9.dp).clip(CircleShape).background(TwilightPalette.coral).border(1.5.dp, Color.White, CircleShape))
                }
                Spacer(Modifier.width(10.dp))
                Image(
                    painter = painterResource(TamixaTheme.assets.avatarDefault),
                    contentDescription = Strings.profile(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(3.dp, Brush.sweepGradient(listOf(TwilightPalette.coral, Color.White, TwilightPalette.coral)), CircleShape)
                        .clickable(onClickLabel = Strings.profile(), onClick = onAvatar),
                )
            }
            Column(Modifier.padding(start = OceanGutter, end = 140.dp, top = 6.dp)) {
                Text(TwilightStrings.hello(childName), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White.copy(alpha = 0.92f))
                Text(
                    TwilightStrings.heroQuestion(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 31.sp),
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        // The Tamixa star waves from the right of the greeting.
        Image(
            painterResource(Res.drawable.tw_mascot),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 62.dp, end = 10.dp)
                .size(124.dp)
                .graphicsLayer {
                    rotationZ = if (reduce) 0f else wave * 7f
                    translationY = if (reduce) 0f else -kotlin.math.abs(wave) * 6.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 0.9f)
                },
        )
        // Search bar (opens the search screen).
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = OceanGutter, end = OceanGutter, bottom = 58.dp)
                .fillMaxWidth()
                .height(54.dp)
                .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .clickable(onClickLabel = Strings.search(), onClick = onSearch)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = TwilightPalette.mist, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(TwilightStrings.searchHint(), style = MaterialTheme.typography.bodyMedium, color = TwilightPalette.mist, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(OceanButton), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Mic, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun sparkle(c: Offset, r: Float): Path = Path().apply {
    for (k in 0 until 8) {
        val a = -PI / 2 + k * PI / 4
        val rad = if (k % 2 == 0) r else r * 0.34f
        val x = c.x + (cos(a) * rad).toFloat()
        val y = c.y + (sin(a) * rad).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private data class OceanCategory(val label: () -> String, val art: DrawableResource, val tint: Color, val destination: HomeDestination)

private val OceanCategories = listOf(
    OceanCategory(TwilightStrings::moralStories, Res.drawable.tw_ico_story, Color(0xFF0091EA), HomeDestination.Tales),
    OceanCategory(TwilightStrings::play, Res.drawable.tw_ico_play, Color(0xFF00B5A6), HomeDestination.PlayTheStory),
    OceanCategory(TwilightStrings::learn, Res.drawable.tw_ico_learn, Color(0xFFFF7A59), HomeDestination.SchoolClasses),
    OceanCategory(TwilightStrings::generalKnowledge, Res.drawable.tw_ico_gk, Color(0xFFF5A524), HomeDestination.GeneralKnowledge),
).filterNot { com.tamixa.ui.SchoolClassesFeature.hides(it.destination) }

/** Soft, slightly uneven blob outline for the category tiles (each tile gets its own wobble). */
private fun blobShape(seed: Int) = GenericShape { size, _ ->
    val n = 64
    for (i in 0..n) {
        val a = i / n.toFloat() * 2 * PI
        val wobble = 1f + 0.05f * sin(3 * a + seed).toFloat() + 0.03f * cos(5 * a + seed * 2).toFloat()
        val x = size.width / 2 + (cos(a) * size.width / 2 * wobble * 0.96f).toFloat()
        val y = size.height / 2 + (sin(a) * size.height / 2 * wobble * 0.96f).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Four category shortcuts with the glossy 3D icons floating in soft blob tiles. */
@Composable
internal fun OceanCategoryRow(onOpen: (HomeDestination) -> Unit) {
    val reduce = platformIsReduceMotionEnabled()
    val bob by rememberInfiniteTransition(label = "catBob").animateFloat(0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "catBobT")
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        OceanCategories.forEachIndexed { i, c ->
            val shape = remember(i) { blobShape(i * 7 + 3) }
            Column(
                Modifier.width(84.dp).oceanPress({ onOpen(c.destination) }, c.label()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(width = 76.dp, height = 74.dp)
                        .shadow(10.dp, shape, ambientColor = c.tint, spotColor = c.tint)
                        .clip(shape)
                        .background(Brush.radialGradient(listOf(Color.White, c.tint.copy(alpha = 0.33f)), center = Offset(60f, 50f), radius = 260f))
                        .border(2.dp, c.tint.copy(alpha = 0.4f), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(c.art),
                        contentDescription = null,
                        modifier = Modifier.size(60.dp).graphicsLayer {
                            translationY = if (reduce) 0f else sin(((bob + i * 0.25f) % 1f) * 2 * PI).toFloat() * 3.dp.toPx()
                        },
                    )
                }
                Text(
                    c.label(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 15.sp),
                    color = TwilightPalette.ivory,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/**
 * Daily star journey: five stops on a winding path; [done] stops are filled with stars and the mascot stands on the
 * next one. [done] comes from real activity (stories finished recently), never a made-up number.
 */
@Composable
internal fun StarJourney(done: Int) {
    val reduce = platformIsReduceMotionEnabled()
    val hop by rememberInfiniteTransition(label = "journey").animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "hop")
    val d = done.coerceIn(0, 5)
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = OceanGutter, vertical = 8.dp)
            .shadow(12.dp, shape, ambientColor = TwilightPalette.ocean, spotColor = TwilightPalette.ocean.copy(alpha = 0.3f))
            .clip(shape)
            .background(Color.White)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(TwilightStrings.starJourney(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Star, null, tint = TwilightPalette.gold, modifier = Modifier.size(18.dp))
            Text("$d/5", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.ocean, modifier = Modifier.padding(start = 3.dp))
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(70.dp)) {
            val wPx = constraints.maxWidth.toFloat()
            val xs = listOf(0.04f, 0.27f, 0.5f, 0.73f, 0.96f)
            val ys = listOf(0.68f, 0.38f, 0.56f, 0.34f, 0.62f)
            Canvas(Modifier.fillMaxSize()) {
                val path = Path().apply {
                    xs.forEachIndexed { i, fx ->
                        val p = Offset(size.width * fx, size.height * ys[i])
                        if (i == 0) moveTo(p.x, p.y) else {
                            val prev = Offset(size.width * xs[i - 1], size.height * ys[i - 1])
                            val mid = (prev.x + p.x) / 2
                            cubicTo(mid, prev.y, mid, p.y, p.x, p.y)
                        }
                    }
                }
                drawPath(path, TwilightPalette.navyLight, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                if (d > 0) {
                    val reached = Path().apply {
                        for (i in 0..(d.coerceAtMost(4))) {
                            val p = Offset(size.width * xs[i], size.height * ys[i])
                            if (i == 0) moveTo(p.x, p.y) else {
                                val prev = Offset(size.width * xs[i - 1], size.height * ys[i - 1])
                                val mid = (prev.x + p.x) / 2
                                cubicTo(mid, prev.y, mid, p.y, p.x, p.y)
                            }
                        }
                    }
                    drawPath(reached, Brush.horizontalGradient(listOf(TwilightPalette.ocean, TwilightPalette.aqua)), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            xs.forEachIndexed { i, fx ->
                val filled = i < d
                Box(
                    Modifier
                        .offset(x = with(androidx.compose.ui.platform.LocalDensity.current) { (wPx * fx).toDp() } - 15.dp, y = 70.dp * ys[i] - 15.dp)
                        .size(30.dp)
                        .shadow(if (filled) 6.dp else 0.dp, CircleShape, spotColor = TwilightPalette.gold)
                        .clip(CircleShape)
                        .background(if (filled) TwilightPalette.gold else Color.White)
                        .border(3.dp, if (filled) Color.White else TwilightPalette.navyLight, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (filled) Icon(Icons.Filled.Star, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    else Text("${i + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.mist)
                }
            }
            if (d < 5) {
                val fx = xs[d]
                Image(
                    painterResource(Res.drawable.tw_mascot),
                    contentDescription = null,
                    modifier = Modifier
                        .offset(x = with(androidx.compose.ui.platform.LocalDensity.current) { (wPx * fx).toDp() } - 20.dp, y = 70.dp * ys[d] - 52.dp)
                        .size(40.dp)
                        .graphicsLayer { translationY = if (reduce) 0f else -hop * 5.dp.toPx() },
                )
            }
        }
    }
}

/** Bright continue card: the listening children on the left, title, progress and a round play button. */
@Composable
internal fun OceanContinueCard(title: String, subtitle: String, progress: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = OceanGutter)
            .height(122.dp)
            .oceanPress(onClick, title),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .shadow(12.dp, shape, ambientColor = TwilightPalette.ocean, spotColor = TwilightPalette.ocean.copy(alpha = 0.3f))
                .clip(shape)
                .background(Color.White),
        )
        Image(
            painterResource(Res.drawable.tw_kids_listen),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomStart,
            modifier = Modifier.align(Alignment.BottomStart).width(128.dp).fillMaxHeight().padding(top = 8.dp),
        )
        Column(Modifier.fillMaxSize().padding(start = 132.dp, end = 74.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.Center) {
            Text(subtitle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.ocean, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 20.sp), color = TwilightPalette.ivory, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(TwilightPalette.navyMid)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0.04f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(OceanButton))
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(50.dp)
                .shadow(10.dp, CircleShape, spotColor = TwilightPalette.ocean)
                .clip(CircleShape)
                .background(OceanButton)
                .semantics { contentDescription = title },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
    }
}
