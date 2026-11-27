package com.tamixa.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import com.tamixa.composeapp.generated.resources.heritage_obj_family
import com.tamixa.composeapp.generated.resources.heritage_obj_puppets
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import com.tamixa.composeapp.generated.resources.noto_serif_tamil_variable
import com.tamixa.composeapp.generated.resources.playfair_display_italic_variable
import org.jetbrains.compose.resources.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.heritage_hero
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/*
 * Emerald Heritage home (approved 2026-11-25, "Heritage Cinematic" prototype): the explorer painting runs edge to edge
 * behind the header and greeting with a curved gold rim, today's adventure (the last unfinished story) sits over it,
 * and two floating 3D objects on gold portal rings sit just below (Stories & Perspectives and Family Circle). (The Popular Stories coverflow was removed on 2026-11-25.)
 * Colours come from TwilightPalette (GoldenColors in this theme). Static art: no infinite animations on Home.
 */

private val Gutter = 14.dp
private val GoldBrush get() = Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.goldInk, TwilightPalette.goldDeep))

@Composable
private fun display(size: Int, italic: Boolean = false, weight: FontWeight = FontWeight.Bold): TextStyle = TextStyle(
    fontFamily = TamixaTheme.fonts.display,
    fontWeight = weight,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    fontSize = size.sp,
    lineHeight = (size * 1.08f).sp,
)

@Composable
private fun Modifier.heritagePress(onClick: () -> Unit, interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "heritagePress")
    return this.scale(scale).clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
}

// ---------- Hero ----------

/**
 * Edge-to-edge hero. [title] / [progress] come from the last unfinished story (or a featured story); [onContinue]
 * opens it. The painting sits under the status bar; the header and greeting are drawn over it.
 */
@Composable
internal fun HeritageHero(
    childName: String?,
    streakDays: Int?,
    title: String,
    progress: Float?,
    onSearch: () -> Unit,
    onAvatar: () -> Unit,
    onContinue: () -> Unit,
) {
    val rim = TwilightPalette.gold
    val rimSoft = TwilightPalette.goldBright
    Box(
        Modifier
            .fillMaxWidth()
            .height(450.dp)
            .drawWithCache {
                val curve = 34.dp.toPx()
                val clip = Path().apply {
                    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height - curve)
                    quadraticTo(size.width / 2f, size.height + curve, 0f, size.height - curve); close()
                }
                val edge = Path().apply {
                    moveTo(0f, size.height - curve)
                    quadraticTo(size.width / 2f, size.height + curve, size.width, size.height - curve)
                }
                onDrawWithContent {
                    clipPath(clip) { this@onDrawWithContent.drawContent() }
                    drawPath(edge, rim, style = Stroke(2.dp.toPx()))
                    drawPath(edge, rimSoft.copy(alpha = 0.45f), style = Stroke(1.dp.toPx()), alpha = 1f)
                }
            },
    ) {
        Image(
            painter = painterResource(Res.drawable.heritage_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(-0.45f, -0.1f),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to TwilightPalette.glass.copy(alpha = 0.8f),
                    0.26f to TwilightPalette.glass.copy(alpha = 0.2f),
                    0.46f to Color.Transparent,
                    0.78f to TwilightPalette.glass.copy(alpha = 0.66f),
                    1f to TwilightPalette.glass.copy(alpha = 0.94f),
                ),
            ),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Header
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = TwilightPalette.goldInk, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Tamixa",
                    style = display(30, italic = true, weight = FontWeight.ExtraBold).copy(brush = GoldBrush),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, Strings.search(), tint = TwilightPalette.goldBright) }
                Image(
                    painter = painterResource(TamixaTheme.assets.avatarDefault),
                    contentDescription = Strings.profile(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(2.dp, TwilightPalette.gold, CircleShape)
                        .clickable(role = Role.Button, onClick = onAvatar),
                )
            }
            // Greeting + streak
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    TwilightStrings.heritageGreeting(childName),
                    style = display(21),
                    color = TwilightPalette.ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (streakDays != null && streakDays > 0) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(TwilightPalette.glass.copy(alpha = 0.7f))
                            .border(1.dp, TwilightPalette.gold.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(0xFFFF8A2A), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(TwilightStrings.streakDays(streakDays), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.ivory)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            // Today's adventure
            Column(Modifier.fillMaxWidth().padding(start = 120.dp, end = 18.dp, bottom = 46.dp), horizontalAlignment = Alignment.End) {
                Text(
                    TwilightStrings.todaysAdventure().uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black, letterSpacing = 1.6.sp),
                    color = TwilightPalette.goldBright,
                )
                Text(
                    title,
                    style = display(32, italic = true, weight = FontWeight.ExtraBold).copy(brush = GoldBrush, textAlign = TextAlign.End),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp).semantics { heading() },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (progress != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Box(Modifier.width(84.dp).height(6.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.2f))) {
                                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(50)).background(GoldBrush))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(TwilightStrings.percentDone((progress * 100).toInt()), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.ivory)
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    HeritageGoldButton(TwilightStrings.continueLabel(), onContinue)
                }
            }
        }
    }
}

@Composable
private fun HeritageGoldButton(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .heritagePress(onClick, interaction)
            .shadow(10.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(50))
            .background(GoldBrush)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.PlayArrow, null, tint = TwilightPalette.goldText, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = display(16, weight = FontWeight.ExtraBold), color = TwilightPalette.goldText, maxLines = 1)
    }
}

// ---------- Two feature objects (floating 3D objects on a gold portal ring, approved 2026-11-25) ----------

internal data class HeritageFeature(
    val title: () -> String,
    /** The small caption under the title; null = title only (the கதைக்களம் choices). */
    val subtitle: (() -> String)?,
    /** A small gold pill above the title (e.g. "NEW"); null = none (the user removed all "புதிது" tags, 2026-11-27). */
    val tag: (() -> String)?,
    /** The floating 3D picture; when null, [icon] is drawn as a glowing gold medallion instead. */
    val art: DrawableResource?,
    val artWidth: Dp,
    /** Null = Family Circle (coming soon, like the bottom bar's Family button). */
    val destination: HomeDestination?,
    val icon: ImageVector? = null,
)

/** Stories & Perspectives (Rashomon-style POV stories, shown as bommalattam string puppets: one story, many voices) and Family Circle. The Immersive Experience (Open World game) item
 * was removed on 2026-11-25 and will come back when the game is ready. */
/** Lifts the 3D objects a little (about +14% light, slightly richer colour) so they pop on the dark teal. */
private val BrightObjectFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
    androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.12f) }.also { m ->
        m.timesAssign(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
            1.14f, 0f, 0f, 0f, 6f,
            0f, 1.14f, 0f, 0f, 6f,
            0f, 0f, 1.14f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
        )))
    },
)

private val perspectivesFeature = HeritageFeature(
    TwilightStrings::cardStories, TwilightStrings::cardStoriesSub, null,
    // Opens கதைக்களம்: a page with two choices, மாற்றி யோசி (Rashomon stories) and கதையோடு விளையாடு.
    Res.drawable.heritage_obj_puppets, 158.dp, HomeDestination.StoryArena,
)
private val familyFeature = HeritageFeature(
    TwilightStrings::cardFamily, TwilightStrings::cardFamilySub, null,
    Res.drawable.heritage_obj_family, 168.dp, HomeDestination.MyFamily,
)

/** Stories & Perspectives and Family Circle side by side under the hero, with no card boxes. */
@Composable
internal fun HeritageFeatureCards(onOpen: (HomeDestination) -> Unit) {
    var familySoon by remember { mutableStateOf(false) }
    val open: (HeritageFeature) -> Unit = { f -> f.destination?.let(onOpen) ?: run { familySoon = true } }
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 30.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HeritageFloatObject(perspectivesFeature, index = 0, modifier = Modifier.weight(1f)) { open(perspectivesFeature) }
        HeritageFloatObject(familyFeature, index = 1, modifier = Modifier.weight(1f)) { open(familyFeature) }
    }
    if (familySoon) {
        AlertDialog(
            onDismissRequest = { familySoon = false },
            title = { Text(TwilightStrings.comingSoonTitle()) },
            text = { Text(TwilightStrings.familyComingSoon()) },
            confirmButton = { TextButton(onClick = { familySoon = false }) { Text(Strings.close()) } },
        )
    }
}

/**
 * A free-standing 3D object floating over a glowing gold ring (open in the middle), with the NEW / SOON tag, title and
 * subtitle below. When Home opens it pops up (the second a moment later), then bobs gently while a faint ring of light
 * spreads out from the floor now and then. Motion is read in the layer / draw phase only (no recomposition) and is
 * switched off with the system reduced-motion setting.
 */
@Composable
internal fun HeritageFloatObject(feature: HeritageFeature, index: Int, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val reduceMotion = com.tamixa.ui.components.platformIsReduceMotionEnabled()
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        delay(150L * index)
        appear.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 220f))
    }
    val idle = if (reduceMotion) null else rememberInfiniteTransition(label = "heritageFloat")
    val bob = idle?.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(900 * index)),
        label = "heritageBob",
    )
    val ripple = idle?.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart, StartOffset(1300 * index)),
        label = "heritageRipple",
    )
    val gold = TwilightPalette.goldInk
    val champ = TwilightPalette.goldBright
    Column(
        modifier.heritagePress(onClick, interaction),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .drawBehind {
                    // Soft spotlight behind the object so it reads brighter on the teal.
                    drawCircle(
                        Brush.radialGradient(
                            listOf(TwilightPalette.navyLight.copy(alpha = 0.9f), champ.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.55f),
                            radius = size.width * 0.62f,
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width / 2f, size.height * 0.55f),
                    )
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Gold portal ring on the floor (grows in with the object; a faint outer ring spreads out).
            Box(
                Modifier
                    .padding(bottom = 2.dp)
                    .width(150.dp)
                    .height(40.dp)
                    .graphicsLayer {
                        val a = appear.value.coerceIn(0f, 1f)
                        alpha = a; scaleX = 0.4f + 0.6f * a; scaleY = 0.4f + 0.6f * a
                    }
                    .drawBehind {
                        val w = size.width; val h = size.height
                        // soft glow inside the ring
                        drawOval(Brush.radialGradient(listOf(champ.copy(alpha = 0.32f), gold.copy(alpha = 0.12f), Color.Transparent), center = center, radius = w / 2f))
                        // glow halo + crisp ring
                        drawOval(gold.copy(alpha = 0.55f), style = Stroke(8.dp.toPx()))
                        drawOval(champ, style = Stroke(2.dp.toPx()))
                        // spreading ring of light
                        val p = ripple?.value ?: 0f
                        if (ripple != null) {
                            val s = 0.85f + 0.4f * p
                            val rw = w * s; val rh = h * s
                            drawOval(
                                gold.copy(alpha = 0.6f * (1f - p)),
                                topLeft = Offset((w - rw) / 2f, (h - rh) / 2f),
                                size = Size(rw, rh),
                                style = Stroke(1.dp.toPx()),
                            )
                        }
                    },
            )
            // The object (or the gold icon medallion), floating just above the ring.
            val floatModifier = Modifier
                    .padding(bottom = 18.dp)
                    .width(feature.artWidth)
                    .graphicsLayer {
                        val a = appear.value
                        val b = bob?.value ?: 0f
                        alpha = a.coerceIn(0f, 1f)
                        translationY = (1f - a) * 60.dp.toPx() - b * 10.dp.toPx()
                        val sc = 0.7f + 0.3f * a
                        scaleX = sc; scaleY = sc
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        shadowElevation = 0f
                    }
            if (feature.art != null) {
                Image(
                    painter = painterResource(feature.art),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = BrightObjectFilter,
                    modifier = floatModifier,
                )
            } else {
                Box(floatModifier.padding(bottom = 22.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(112.dp)
                            .shadow(14.dp, CircleShape, ambientColor = champ, spotColor = champ)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(TwilightPalette.navyLight, TwilightPalette.navy)))
                            .border(3.dp, GoldBrush, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        feature.icon?.let { Icon(it, contentDescription = null, tint = champ, modifier = Modifier.size(60.dp)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        feature.tag?.let { tag ->
            Text(
                tag(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                color = TwilightPalette.goldText,
                modifier = Modifier
                    .shadow(4.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(GoldBrush)
                    .padding(horizontal = 9.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(5.dp))
        }
        val title = feature.title()
        val subtitle = feature.subtitle?.invoke()
        Text(
            title,
            style = storybookTitle(title).copy(
                brush = GoldBrush,
                textAlign = TextAlign.Center,
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.8f), Offset(0f, 2f), 6f),
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = (if (subtitle.isTamil()) {
                    TextStyle(fontFamily = tamilSerif(), fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 16.sp)
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                }).copy(textAlign = TextAlign.Center),
                color = TwilightPalette.ivory.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp),
            )
        }
    }
}

// ---------- Card fonts ("Storybook Italic", approved 2026-11-25) ----------

/** True when the text is Tamil script (U+0B80–U+0BFF), so it gets the Tamil serif instead of the Latin italic. */
private fun String.isTamil(): Boolean = any { it in '஀'..'௿' }

/** Playfair Display Italic for English card titles (SIL OFL, google/fonts ofl/playfairdisplay). */
@Composable
private fun storybookItalic(): FontFamily = FontFamily(
    Font(Res.font.playfair_display_italic_variable, FontWeight.Bold, FontStyle.Italic),
    Font(Res.font.playfair_display_italic_variable, FontWeight.ExtraBold, FontStyle.Italic),
)

/** Noto Serif Tamil for Tamil card text (SIL OFL, google/fonts ofl/notoseriftamil). */
@Composable
private fun tamilSerif(): FontFamily = FontFamily(
    Font(Res.font.noto_serif_tamil_variable, FontWeight.SemiBold),
    Font(Res.font.noto_serif_tamil_variable, FontWeight.Bold),
)

/** Card title style: book-cover italic in English, formal serif in Tamil (Tamil glyphs are not in Playfair). */
@Composable
private fun storybookTitle(text: String): TextStyle =
    if (text.isTamil()) {
        TextStyle(fontFamily = tamilSerif(), fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 21.sp)
    } else {
        TextStyle(fontFamily = storybookItalic(), fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, fontSize = 19.sp, lineHeight = 21.sp)
    }

// ---------- Section header ----------

@Composable
internal fun HeritageSectionHeader(title: String, onSeeAll: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 70.dp, top = 22.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = TwilightPalette.gold, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, style = display(19), color = TwilightPalette.ivory, modifier = Modifier.weight(1f).semantics { heading() }, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (onSeeAll != null) {
            Row(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onSeeAll).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(HomeStrings.seeAll(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = TwilightPalette.goldInk)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.goldInk, modifier = Modifier.size(16.dp))
            }
        }
    }
}
