package com.tamixa.ui.components

import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TamixaThemeMode
import com.tamixa.ui.theme.verticalBrush
import org.jetbrains.compose.resources.painterResource

/*
 * Theme-aware building blocks shared by the tab screens (Home, Categories, Fun & Learn, Me).
 * They read [TamixaTheme] tokens, so the same call renders Pastel Sky (Modern) or Tamil heritage (Ancient).
 * Pair them with [ThemedScreenBackground] behind a transparent Scaffold.
 */

// ---------- Background ----------

/** Full-screen background for the active theme. [home] picks the Home artwork when the theme has one. */
@Composable
fun ThemedScreenBackground(
    modifier: Modifier = Modifier,
    home: Boolean = false,
    /**
     * For screens that put text directly on the background (lists, empty states, forms): Ancient deepens the painted
     * scene to emerald so that text stays readable. Modern is unaffected (its sky is already calm).
     */
    textScrim: Boolean = false,
) {
    val design = TamixaTheme
    when (design.mode) {
        TamixaThemeMode.MODERN -> PastelSkyBackground(modifier)
        TamixaThemeMode.ANCIENT -> HeritageSceneBackground(
            art = if (home) design.assets.homeBackground ?: design.assets.screenBackground else design.assets.screenBackground,
            modifier = modifier,
            emeraldWash = home,
            readabilityScrim = textScrim && !home,
        )
        TamixaThemeMode.TWILIGHT, TamixaThemeMode.GOLDEN -> TwilightBackground(modifier)
    }
}

// ---------- Cards ----------

/** Standard card surface: frosted white (Modern) or warm ivory with a gold rim and corner flourishes (Ancient). */
@Composable
fun Modifier.themedCard(shape: Shape = RoundedCornerShape(TamixaTheme.shapes.cardRadius)): Modifier {
    val c = TamixaTheme.colors
    val s = TamixaTheme.shapes
    return if (TamixaTheme.isAncient) {
        this
            .shadow(s.cardElevation, shape, ambientColor = c.cardShadow, spotColor = c.cardShadow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.cardFill)))
            .border(s.cardBorderWidth, Brush.verticalGradient(listOf(HeritagePalette.goldBright, c.cardBorder, HeritagePalette.goldDeep)), shape)
            .heritageCorners()
    } else {
        this
            .shadow(s.cardElevation, shape, ambientColor = c.cardShadow, spotColor = c.cardShadow)
            .clip(shape)
            .background(c.cardFill)
            .border(s.cardBorderWidth, c.cardBorder, shape)
    }
}

/** Small gold filigree curls in each corner (Ancient cards). Drawn over the content's corners only. */
fun Modifier.heritageCorners(color: Color = HeritagePalette.goldDeep, sizeDp: Dp = 22.dp): Modifier = drawWithContent {
    drawContent()
    val s = sizeDp.toPx()
    val inset = 7.dp.toPx()
    val w = 1.6.dp.toPx()
    fun curl(origin: Offset, sx: Float, sy: Float) {
        val path = Path().apply {
            moveTo(origin.x, origin.y + sy * s)
            cubicTo(origin.x, origin.y + sy * s * 0.35f, origin.x + sx * s * 0.35f, origin.y, origin.x + sx * s, origin.y)
            moveTo(origin.x + sx * s * 0.28f, origin.y + sy * s * 0.28f)
            cubicTo(origin.x + sx * s * 0.55f, origin.y + sy * s * 0.12f, origin.x + sx * s * 0.62f, origin.y + sy * s * 0.42f, origin.x + sx * s * 0.42f, origin.y + sy * s * 0.48f)
        }
        drawPath(path, color, style = Stroke(width = w))
        drawCircle(color, radius = w * 1.3f, center = Offset(origin.x + sx * s * 0.28f, origin.y + sy * s * 0.28f))
    }
    curl(Offset(inset, inset), 1f, 1f)
    curl(Offset(size.width - inset, inset), -1f, 1f)
    curl(Offset(inset, size.height - inset), 1f, -1f)
    curl(Offset(size.width - inset, size.height - inset), -1f, -1f)
}

// ---------- Buttons ----------

/** Round icon button used in headers (back, search, bell…). */
@Composable
fun ThemedCircleButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (ancient) c.iconButtonFill else c.iconButtonFill,
        border = BorderStroke(if (ancient) 2.dp else 1.dp, c.iconButtonBorder),
        shadowElevation = 4.dp,
        modifier = modifier.size(46.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = c.iconButtonIcon, modifier = Modifier.size(24.dp))
        }
    }
}

/** Main call-to-action pill: violet (Modern) or glossy emerald with a gold rim (Ancient). */
@Composable
fun ThemedPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    contentPadding: Dp = 18.dp,
    minHeight: Dp = 38.dp,
    enabled: Boolean = true,
) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(TamixaTheme.shapes.buttonRadius)
    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .then(if (TamixaTheme.isAncient) Modifier.shadow(4.dp, shape) else Modifier)
            .clip(shape)
            .background(c.primaryButton.verticalBrush().takeIf { TamixaTheme.isAncient } ?: Brush.horizontalGradient(c.primaryButton))
            .then(if (c.primaryButtonBorder != Color.Transparent) Modifier.border(2.dp, c.primaryButtonBorder, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = contentPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = c.primaryButtonText, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = textStyle, color = c.primaryButtonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) {
            Spacer(Modifier.width(6.dp))
            Icon(trailingIcon, null, tint = c.primaryButtonText, modifier = Modifier.size(18.dp))
        }
    }
}

/** Secondary pill (Cancel…): white/violet (Modern) or ivory with a gold rim (Ancient). */
@Composable
fun ThemedSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    minHeight: Dp = 38.dp,
) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(TamixaTheme.shapes.buttonRadius)
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(c.secondaryButtonFill)
            .border(2.dp, c.secondaryButtonBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = textStyle, color = c.secondaryButtonText, maxLines = 1)
    }
}

// ---------- Headers ----------

/** How the Ancient theme frames a screen title (each tab in the reference has its own header). */
enum class HeritageHeaderStyle {
    /** Emerald banner hanging from the top with the wordmark, a large title and a subtitle (Categories). */
    Banner,
    /** Wordmark on top, title on an ivory plaque between laurels (Fun & Learn). */
    Plaque,
    /** Full-width emerald strip: back button, title on the left, wordmark centred (Me). */
    Strip,
}

/** Tab-screen header. Modern: back button + bold title. Ancient: one of the [HeritageHeaderStyle] frames. */
@Composable
fun ThemedPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    heritageStyle: HeritageHeaderStyle = HeritageHeaderStyle.Plaque,
    /** Show a close (X) button instead of the back arrow, for screens that dismiss rather than go back. */
    closeIcon: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (TamixaTheme.isAncient) {
        HeritagePageHeader(title, subtitle, onBack, heritageStyle, closeIcon, actions)
        return
    }
    val c = TamixaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            ThemedCircleButton(
                if (closeIcon) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                if (closeIcon) Strings.close() else Strings.back(),
                onBack,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = c.textOnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textOnBackgroundSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

@Composable
private fun HeritagePageHeader(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    style: HeritageHeaderStyle,
    closeIcon: Boolean,
    actions: @Composable RowScope.() -> Unit,
) {
    val c = TamixaTheme.colors
    val display = TamixaTheme.fonts.display
    val back: @Composable () -> Unit = {
        if (onBack != null) ThemedCircleButton(
            if (closeIcon) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
            if (closeIcon) Strings.close() else Strings.back(),
            onBack,
        )
    }
    when (style) {
        HeritageHeaderStyle.Banner -> {
            val shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp, topStart = 0.dp, topEnd = 0.dp)
            Box(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 46.dp)
                        .fillMaxWidth()
                        .shadow(10.dp, shape)
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(HeritagePalette.emeraldDeep, c.headerFill)))
                        .border(2.dp, c.headerBorder, shape)
                        .statusBarsPadding()
                        .padding(top = 4.dp, bottom = 14.dp, start = 12.dp, end = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HeritageWordmark(fontSize = 24.sp)
                    Text(
                        title,
                        style = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp),
                        color = c.headerText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = c.headerTextSoft,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
                Box(Modifier.statusBarsPadding().padding(start = 12.dp, top = 22.dp)) { back() }
                Row(
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 22.dp),
                    content = actions,
                )
            }
        }
        HeritageHeaderStyle.Plaque -> {
            Column(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 2.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeritageWordmark(fontSize = 26.sp)
                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.align(Alignment.CenterStart)) { back() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Laurel(mirrored = false)
                        val plaque = RoundedCornerShape(50)
                        Text(
                            title,
                            style = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 26.sp),
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .shadow(6.dp, plaque)
                                .clip(plaque)
                                .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.cardFill)))
                                .border(2.dp, Brush.verticalGradient(listOf(HeritagePalette.goldBright, HeritagePalette.goldDeep)), plaque)
                                .padding(horizontal = 26.dp, vertical = 6.dp)
                                .semantics { heading() },
                        )
                        Laurel(mirrored = true)
                    }
                    Row(Modifier.align(Alignment.CenterEnd), content = actions)
                }
            }
        }
        HeritageHeaderStyle.Strip -> {
            val shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 0.dp, topEnd = 0.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, shape)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(HeritagePalette.emeraldDeep, c.headerFill)))
                    .drawWithContent {
                        drawContent()
                        drawRect(HeritagePalette.goldBright, topLeft = Offset(0f, size.height - 3.dp.toPx()), size = Size(size.width, 3.dp.toPx()))
                    }
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 12.dp),
            ) {
                if (title.length <= 4) {
                    Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                        back()
                        Spacer(Modifier.width(12.dp))
                        Text(
                            title,
                            style = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp),
                            color = c.headerText,
                            maxLines = 1,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Box(Modifier.align(Alignment.Center).padding(start = 90.dp)) { HeritageWordmark(fontSize = 28.sp) }
                    Row(Modifier.align(Alignment.CenterEnd), content = actions)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        back()
                        Spacer(Modifier.width(12.dp))
                        Text(
                            title,
                            style = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = if (title.length > 12) 23.sp else 27.sp),
                            color = c.headerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                        Spacer(Modifier.width(8.dp))
                        HeritageWordmark(fontSize = 19.sp)
                    }
                }
            }
        }
    }
}

/**
 * Brand wordmark. Uses the theme's logo artwork when present; the Ancient theme falls back to a gold serif
 * "Tamixa" with a lotus until `ancient_logo_tamixa.png` is supplied.
 */
@Composable
fun HeritageWordmark(modifier: Modifier = Modifier, fontSize: TextUnit = 28.sp) {
    val logo = TamixaTheme.assets.logo
    if (logo != null) {
        Image(
            painterResource(logo),
            contentDescription = "Tamixa",
            modifier = modifier.height((fontSize.value * 1.9f).dp),
        )
        return
    }
    Column(modifier.semantics { contentDescription = "Tamixa" }, horizontalAlignment = Alignment.CenterHorizontally) {
        Lotus(Modifier.size(width = (fontSize.value * 0.9f).dp, height = (fontSize.value * 0.45f).dp))
        Text(
            "Tamixa",
            style = TextStyle(
                fontFamily = TamixaTheme.fonts.display,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = fontSize * 1.05f,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFF1B8), HeritagePalette.logoGold, HeritagePalette.goldDeep)),
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 3f), 6f),
            ),
        )
    }
}

/** Five-petal gold lotus above the wordmark. */
@Composable
private fun Lotus(modifier: Modifier) {
    Canvas(modifier) {
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFE9A0), HeritagePalette.goldDeep))
        val cx = size.width / 2
        val base = size.height
        val petal = { angle: Float, len: Float, wid: Float ->
            rotate(angle, pivot = Offset(cx, base)) {
                val p = Path().apply {
                    moveTo(cx, base)
                    quadraticTo(cx - wid, base - len * 0.55f, cx, base - len)
                    quadraticTo(cx + wid, base - len * 0.55f, cx, base)
                }
                drawPath(p, gold)
            }
        }
        val h = size.height
        petal(-62f, h * 0.75f, h * 0.22f)
        petal(62f, h * 0.75f, h * 0.22f)
        petal(-30f, h * 0.92f, h * 0.26f)
        petal(30f, h * 0.92f, h * 0.26f)
        petal(0f, h, h * 0.3f)
    }
}

/** Gold laurel sprig beside a plaque title. */
@Composable
fun Laurel(mirrored: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 38.dp, height = 26.dp)) {
        scale(if (mirrored) -1f else 1f, 1f) {
            val gold = Brush.verticalGradient(listOf(Color(0xFFFFE9A0), HeritagePalette.goldDeep))
            val stem = Path().apply {
                moveTo(size.width * 0.05f, size.height * 0.62f)
                quadraticTo(size.width * 0.5f, size.height * 0.5f, size.width, size.height * 0.55f)
            }
            drawPath(stem, gold, style = Stroke(1.6.dp.toPx()))
            for (i in 0 until 4) {
                val x = size.width * (0.18f + i * 0.2f)
                leaf(Offset(x, size.height * 0.56f), up = true, len = size.height * 0.42f, brush = gold)
                leaf(Offset(x + size.width * 0.06f, size.height * 0.6f), up = false, len = size.height * 0.36f, brush = gold)
            }
        }
    }
}

private fun DrawScope.leaf(at: Offset, up: Boolean, len: Float, brush: Brush) {
    val dir = if (up) -1f else 1f
    val tip = Offset(at.x - len * 0.55f, at.y + dir * len)
    val p = Path().apply {
        moveTo(at.x, at.y)
        quadraticTo(at.x - len * 0.05f, at.y + dir * len * 0.7f, tip.x, tip.y)
        quadraticTo(at.x - len * 0.6f, at.y + dir * len * 0.2f, at.x, at.y)
    }
    drawPath(p, brush)
}

/** Section title with a leading icon and an optional "See all →" style link. */
@Composable
fun ThemedSectionHeader(
    title: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        leading()
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = if (ancient) {
                TextStyle(
                    fontFamily = TamixaTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 4f),
                )
            } else {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            },
            color = c.textOnBackground,
            modifier = Modifier.weight(1f).semantics { heading() },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onAction).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.link,
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.link, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ---------- Tabs, chips, progress ----------

/** Segmented pill tabs. Modern: violet pill in a frosted capsule. Ancient: emerald pill in an ivory, gold-rimmed capsule. */
@Composable
fun ThemedSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    val track = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (ancient) {
                    Modifier
                        .shadow(6.dp, track)
                        .clip(track)
                        .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.tabTrackFill)))
                        .border(2.dp, Brush.verticalGradient(listOf(HeritagePalette.goldBright, HeritagePalette.goldDeep)), track)
                } else {
                    Modifier.themedCard(track)
                },
            )
            .padding(if (ancient) 4.dp else 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .then(
                        when {
                            selected && ancient -> Modifier
                                .background(c.tabSelected.verticalBrush())
                                .border(2.dp, HeritagePalette.goldBright, RoundedCornerShape(50))
                            selected -> Modifier.background(Brush.horizontalGradient(c.tabSelected))
                            else -> Modifier
                        },
                    )
                    .clickable(role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = if (ancient) 11.dp else 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = if (ancient) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) c.tabSelectedText else c.tabText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Small rounded chip (status / count / filter). [muted] = "Coming soon" style. */
@Composable
fun ThemedChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    muted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    val shape = RoundedCornerShape(50)
    val fill = when {
        selected -> c.chipSelectedFill
        muted -> c.chipMutedFill
        else -> c.chipFill
    }
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = if (ancient) 14.sp else MaterialTheme.typography.labelMedium.fontSize),
        color = when {
            selected -> c.chipSelectedText
            muted -> c.chipMutedText
            else -> c.chipText
        },
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .then(if (ancient && selected) Modifier.background(c.primaryButton.verticalBrush()) else Modifier.background(fill))
            .border(
                if (ancient) 1.5.dp else 1.dp,
                when {
                    selected -> c.chipSelectedBorder
                    muted && ancient -> HeritagePalette.mutedChip
                    else -> c.chipBorder
                },
                shape,
            )
            .then(
                if (onClick != null) {
                    // Screen readers announce it as a button and whether it is the selected choice.
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { this.selected = selected }
                } else Modifier,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Rounded progress track (Daily Discovery). */
@Composable
fun ThemedProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 12.dp) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(c.progressTrack)
            .then(if (TamixaTheme.isAncient) Modifier.border(1.dp, HeritagePalette.gold.copy(alpha = 0.6f), shape) else Modifier),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(shape)
                .background(if (TamixaTheme.isAncient) c.primaryButton.verticalBrush() else Brush.horizontalGradient(listOf(c.progressFill, c.progressFill))),
        )
    }
}

/** Round badge behind a list icon (Profile menu / Quick Actions). Ancient = gold ring. */
@Composable
fun ThemedIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    fill: Color? = null,
    iconTint: Color? = null,
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    Box(
        modifier
            .size(size)
            .then(if (ancient) Modifier.shadow(3.dp, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(fill ?: c.iconBadgeFill)
            .then(
                if (ancient) Modifier.border(3.dp, Brush.verticalGradient(listOf(Color(0xFFFFE9A0), HeritagePalette.goldDeep)), CircleShape)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = iconTint ?: c.iconBadgeIcon, modifier = Modifier.size(size * 0.55f))
    }
}
