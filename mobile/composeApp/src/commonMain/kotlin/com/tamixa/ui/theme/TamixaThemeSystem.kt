package com.tamixa.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.ancient_action_favorites
import com.tamixa.composeapp.generated.resources.ancient_action_history
import com.tamixa.composeapp.generated.resources.ancient_action_voice
import com.tamixa.composeapp.generated.resources.ancient_avatar_boy
import com.tamixa.composeapp.generated.resources.ancient_category_learn
import com.tamixa.composeapp.generated.resources.ancient_category_pov
import com.tamixa.composeapp.generated.resources.ancient_category_rhymes
import com.tamixa.composeapp.generated.resources.ancient_category_series
import com.tamixa.composeapp.generated.resources.ancient_category_tales
import com.tamixa.composeapp.generated.resources.ancient_explore_series
import com.tamixa.composeapp.generated.resources.ancient_explore_tales
import com.tamixa.composeapp.generated.resources.ancient_gopuram
import com.tamixa.composeapp.generated.resources.ancient_home_background
import com.tamixa.composeapp.generated.resources.ancient_home_children
import com.tamixa.composeapp.generated.resources.ancient_kural_pavilion
import com.tamixa.composeapp.generated.resources.ancient_logo_tamixa
import com.tamixa.composeapp.generated.resources.ancient_scene_background
import com.tamixa.composeapp.generated.resources.ancient_scroll
import com.tamixa.composeapp.generated.resources.az_activities
import com.tamixa.composeapp.generated.resources.az_learn_tamixa
import com.tamixa.composeapp.generated.resources.az_pov
import com.tamixa.composeapp.generated.resources.az_rhymes
import com.tamixa.composeapp.generated.resources.az_series
import com.tamixa.composeapp.generated.resources.az_tales
import com.tamixa.composeapp.generated.resources.cat_thirukkural
import com.tamixa.composeapp.generated.resources.home_avatar_default
import com.tamixa.composeapp.generated.resources.home_gift_box
import com.tamixa.composeapp.generated.resources.home_logo_tamixa
import com.tamixa.composeapp.generated.resources.home_mascot_pointing
import org.jetbrains.compose.resources.DrawableResource

/**
 * App-wide visual theme chosen by the user (Settings → Appearance). Persisted through
 * [com.tamixa.application.port.PreferencesPort.getThemeMode] using [storageKey].
 */
enum class TamixaThemeMode(val storageKey: String) {
    /** The Pastel Sky UI (default; existing users keep it after an update). */
    MODERN("modern"),

    /** Tamil heritage UI: emerald, warm ivory and restrained gold. */
    ANCIENT("ancient"),

    /** "Marutham" UI (storage key kept as twilight): deep green, amber and gold, matching the website home. */
    TWILIGHT("twilight"),

    /** "Emerald Heritage" UI (storage key kept as golden): emerald teal + metallic gold, cinematic Home (default since 2026-11-25). */
    GOLDEN("golden");

    companion object {
        /** Used when the user never picked a theme (new installs and users who kept the default). */
        val Default = GOLDEN
        fun fromStorageKey(key: String?): TamixaThemeMode = entries.firstOrNull { it.storageKey == key } ?: Default
    }
}

/** Semantic colour roles. Components ask for a role, never for a theme. */
@Immutable
data class TamixaColorTokens(
    /** Flat fallback behind the painted/drawn screen background. */
    val screenBackground: Color,
    /** Text drawn directly on the screen background (section titles, greeting). */
    val textOnBackground: Color,
    val textOnBackgroundSoft: Color,
    /** Text on cards / surfaces. */
    val textPrimary: Color,
    val textSecondary: Color,
    /** Small highlighted line on a card (e.g. "Kural 4 · chapter"). */
    val textHighlight: Color,
    /** Links such as "See all →". */
    val link: Color,
    val brand: Color,
    val brandSoft: Color,

    val cardFill: Color,
    val cardFillStrong: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    /** Inner panels on a card (verse box, settings rows). */
    val panelFill: Color,
    val panelBorder: Color,
    val divider: Color,

    val primaryButton: List<Color>,
    val primaryButtonText: Color,
    val primaryButtonBorder: Color,
    val secondaryButtonFill: Color,
    val secondaryButtonText: Color,
    val secondaryButtonBorder: Color,

    val chipFill: Color,
    val chipText: Color,
    val chipBorder: Color,
    val chipSelectedFill: Color,
    val chipSelectedText: Color,
    val chipSelectedBorder: Color,
    val chipMutedFill: Color,
    val chipMutedText: Color,

    val tabTrackFill: Color,
    val tabTrackBorder: Color,
    val tabSelected: List<Color>,
    val tabSelectedText: Color,
    val tabText: Color,

    val iconButtonFill: Color,
    val iconButtonBorder: Color,
    val iconButtonIcon: Color,
    /** Round badge behind list icons (Profile menu, Quick Actions). */
    val iconBadgeFill: Color,
    val iconBadgeBorder: Color,
    val iconBadgeIcon: Color,

    /** Banner header (Ancient) — Modern headers are transparent. */
    val headerFill: Color,
    val headerBorder: Color,
    val headerText: Color,
    val headerTextSoft: Color,

    val navBar: Color,
    val navBarBorder: Color,
    val navBubble: Color,
    val navBubbleBorder: Color,
    val navBubbleIcon: Color,
    val navIcon: Color,
    val navShadow: Color,

    val progressTrack: Color,
    val progressFill: Color,
    val inputFill: Color,
    val inputBorder: Color,
    val inputText: Color,
    val inputLabel: Color,
    val success: Color,
    val lockBadge: Color,
    val lockIcon: Color,
)

/** Shapes and stroke widths per theme. */
@Immutable
data class TamixaShapeTokens(
    val cardRadius: Dp,
    val tileRadius: Dp,
    val buttonRadius: Dp,
    val cardBorderWidth: Dp,
    val tileBorderWidth: Dp,
    val cardElevation: Dp,
)

/** Font roles. [display] is used for screen titles, section titles and the brand. */
@Immutable
data class TamixaFontTokens(
    val display: FontFamily?,
)

/**
 * Theme-dependent artwork. Layouts only read these roles, so swapping art means changing references here.
 * Ancient art lives in composeResources/drawable/ancient_*.webp (converted from the supplied PNGs).
 * Null entries fall back to code-drawn art or the theme's icon badge.
 */
@Immutable
data class TamixaAssets(
    val logo: DrawableResource?,
    /** Painted full-screen backgrounds (no UI baked in). Null = code-drawn background. */
    val homeBackground: DrawableResource?,
    val screenBackground: DrawableResource?,
    /** Home hero characters (transparent). */
    val homeHero: DrawableResource,
    val avatarDefault: DrawableResource,
    val giftBox: DrawableResource,
    val kuralArt: DrawableResource,
    /** True when [kuralArt] is the final wide scene art (pavilion) rather than a small icon placeholder. */
    val kuralArtIsScene: Boolean,
    val exploreTales: DrawableResource,
    val exploreRhymes: DrawableResource,
    val exploreSeries: DrawableResource,
    val explorePov: DrawableResource,
    val exploreLearn: DrawableResource,
    val exploreActivities: DrawableResource,
    /** Categories screen cards: rectangular scene art (null = placeholder icon on a drawn scene). */
    val categoryTalesScene: DrawableResource?,
    val categoryPovScene: DrawableResource?,
    val categorySeriesScene: DrawableResource?,
    val categoryLearnScene: DrawableResource?,
    val categoryRhymesScene: DrawableResource?,
    val actionVoice: DrawableResource?,
    val actionFavorites: DrawableResource?,
    val actionHistory: DrawableResource?,
    val scrollIcon: DrawableResource?,
    /** Small temple shown top-right of the Thirukkural card (Ancient only). */
    val kuralTemple: DrawableResource?,
)

/** Everything a screen needs to render in the active theme. Provided once at the app root. */
@Immutable
data class TamixaDesign(
    val mode: TamixaThemeMode,
    val colors: TamixaColorTokens,
    val shapes: TamixaShapeTokens,
    val fonts: TamixaFontTokens,
    val assets: TamixaAssets,
    /** True when the status/navigation bar icons should be light (dark top area). */
    val lightSystemBarIcons: Boolean,
)

val LocalTamixaDesign = staticCompositionLocalOf { tamixaDesign(TamixaThemeMode.MODERN, darkTheme = false) }

/** Accessors for the active design, e.g. `TamixaTheme.colors.cardFill`. */
object TamixaTheme {
    val mode: TamixaThemeMode @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.mode
    val colors: TamixaColorTokens @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.colors
    val shapes: TamixaShapeTokens @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.shapes
    val fonts: TamixaFontTokens @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.fonts
    val assets: TamixaAssets @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.assets
    val isAncient: Boolean @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.mode == TamixaThemeMode.ANCIENT
    /** True for the Twilight-family designs (Marutham and Golden): they share the Twilight screens and [TwilightPalette]. */
    val isTwilight: Boolean @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.mode.let { it == TamixaThemeMode.TWILIGHT || it == TamixaThemeMode.GOLDEN }
    val isGolden: Boolean @Composable @ReadOnlyComposable get() = LocalTamixaDesign.current.mode == TamixaThemeMode.GOLDEN
}

fun List<Color>.verticalBrush(): Brush = if (size == 1) Brush.verticalGradient(listOf(first(), first())) else Brush.verticalGradient(this)

fun tamixaDesign(mode: TamixaThemeMode, darkTheme: Boolean): TamixaDesign = when (mode) {
    TamixaThemeMode.MODERN -> modernDesign(darkTheme)
    TamixaThemeMode.ANCIENT -> AncientDesign
    TamixaThemeMode.TWILIGHT -> TwilightDesign
    TamixaThemeMode.GOLDEN -> GoldenDesign
}

// ---------- Modern (Pastel Sky — values identical to the shipped UI) ----------

private fun modernDesign(night: Boolean): TamixaDesign {
    val p = TamixaPastel
    return TamixaDesign(
        mode = TamixaThemeMode.MODERN,
        colors = TamixaColorTokens(
            screenBackground = p.skyMid,
            textOnBackground = p.ink,
            textOnBackgroundSoft = p.inkSoft,
            textPrimary = p.ink,
            textSecondary = p.inkSoft,
            textHighlight = Color(0xFFB45309),
            link = p.violet,
            brand = p.violet,
            brandSoft = p.violetSoft,
            cardFill = p.cardFill,
            cardFillStrong = Color.White.copy(alpha = 0.9f),
            cardBorder = p.cardBorder,
            cardShadow = p.cardShadow,
            panelFill = Color.White.copy(alpha = 0.7f),
            panelBorder = Color.White,
            divider = p.violet.copy(alpha = 0.12f),
            primaryButton = listOf(Color(0xFF8B5CF6), p.violet),
            primaryButtonText = Color.White,
            primaryButtonBorder = Color.Transparent,
            secondaryButtonFill = Color.White.copy(alpha = 0.85f),
            secondaryButtonText = p.violetDeep,
            secondaryButtonBorder = p.violet.copy(alpha = 0.25f),
            chipFill = Color.White.copy(alpha = 0.85f),
            chipText = p.violetDeep,
            chipBorder = p.violet.copy(alpha = 0.25f),
            chipSelectedFill = p.violet,
            chipSelectedText = Color.White,
            chipSelectedBorder = p.violet,
            chipMutedFill = Color.White.copy(alpha = 0.85f),
            chipMutedText = p.violetDeep,
            tabTrackFill = p.cardFill,
            tabTrackBorder = p.cardBorder,
            tabSelected = listOf(Color(0xFF8B5CF6), p.violet),
            tabSelectedText = Color.White,
            tabText = p.inkSoft,
            iconButtonFill = Color.White.copy(alpha = 0.85f),
            iconButtonBorder = Color.White,
            iconButtonIcon = p.ink,
            iconBadgeFill = p.violetSoft,
            iconBadgeBorder = Color.Transparent,
            iconBadgeIcon = p.violet,
            headerFill = Color.Transparent,
            headerBorder = Color.Transparent,
            headerText = p.ink,
            headerTextSoft = p.inkSoft,
            navBar = if (night) p.navBarNight else p.navBarDay,
            navBarBorder = Color.Transparent,
            navBubble = if (night) p.navBubbleNight else p.navBubbleDay,
            navBubbleBorder = Color.Transparent,
            navBubbleIcon = if (night) p.navBarNight else Color.White,
            navIcon = if (night) Color.White.copy(alpha = 0.86f) else p.ink,
            navShadow = if (night) Color.Black.copy(alpha = 0.25f) else p.cardShadow.copy(alpha = 0.12f),
            progressTrack = p.violetSoft,
            progressFill = p.violet,
            inputFill = Color.White,
            inputBorder = p.violet.copy(alpha = 0.3f),
            inputText = p.ink,
            inputLabel = p.inkSoft,
            success = Color(0xFF15803D),
            lockBadge = Color.White.copy(alpha = 0.9f),
            lockIcon = p.violet,
        ),
        shapes = TamixaShapeTokens(
            cardRadius = 24.dp,
            tileRadius = 20.dp,
            buttonRadius = 50.dp,
            cardBorderWidth = 1.5.dp,
            tileBorderWidth = 1.5.dp,
            cardElevation = 8.dp,
        ),
        fonts = TamixaFontTokens(display = null),
        assets = TamixaAssets(
            logo = Res.drawable.home_logo_tamixa,
            homeBackground = null,
            screenBackground = null,
            homeHero = Res.drawable.home_mascot_pointing,
            avatarDefault = Res.drawable.home_avatar_default,
            giftBox = Res.drawable.home_gift_box,
            kuralArt = Res.drawable.cat_thirukkural,
            kuralArtIsScene = false,
            exploreTales = Res.drawable.az_tales,
            exploreRhymes = Res.drawable.az_rhymes,
            exploreSeries = Res.drawable.az_series,
            explorePov = Res.drawable.az_pov,
            exploreLearn = Res.drawable.az_learn_tamixa,
            exploreActivities = Res.drawable.az_activities,
            categoryTalesScene = null,
            categoryPovScene = null,
            categorySeriesScene = null,
            categoryLearnScene = null,
            categoryRhymesScene = null,
            actionVoice = null,
            actionFavorites = null,
            actionHistory = null,
            scrollIcon = null,
            kuralTemple = null,
        ),
        lightSystemBarIcons = night,
    )
}

// ---------- Ancient (Tamil heritage; colours sampled from the approved references) ----------

/** Raw Ancient palette. Screens should use [TamixaTheme.colors], not these. */
object HeritagePalette {
    val emerald = Color(0xFF024548)
    val emeraldDeep = Color(0xFF013A3D)
    val emeraldInk = Color(0xFF0B4F4A)
    val green = Color(0xFF0C8015)
    val greenLight = Color(0xFF2BA21E)
    val greenDeep = Color(0xFF015C15)
    val ivory = Color(0xFFFEF4DE)
    val cream = Color(0xFFFDEDCE)
    val parchment = Color(0xFFF9DEAB)
    val gold = Color(0xFFD4A247)
    val goldBright = Color(0xFFF2C14E)
    val goldDeep = Color(0xFFB07A26)
    val logoGold = Color(0xFFF5D873)
    val brown = Color(0xFF491908)
    val brownSoft = Color(0xFF6B4630)
    val terracotta = Color(0xFFB4441C)
    val mutedChip = Color(0xFFE4D1C2)
}

private val AncientDesign: TamixaDesign = run {
    val h = HeritagePalette
    TamixaDesign(
        mode = TamixaThemeMode.ANCIENT,
        colors = TamixaColorTokens(
            screenBackground = h.emerald,
            textOnBackground = h.ivory,
            textOnBackgroundSoft = h.ivory.copy(alpha = 0.85f),
            textPrimary = h.brown,
            textSecondary = h.brownSoft,
            textHighlight = h.terracotta,
            link = h.goldBright,
            brand = h.green,
            brandSoft = h.parchment,
            cardFill = h.cream,
            cardFillStrong = h.ivory,
            cardBorder = h.gold,
            cardShadow = Color.Black.copy(alpha = 0.35f),
            panelFill = Color(0xFFFAE6BA),
            panelBorder = h.gold,
            divider = h.gold.copy(alpha = 0.55f),
            primaryButton = listOf(h.greenLight, h.green, h.greenDeep),
            primaryButtonText = h.ivory,
            primaryButtonBorder = h.goldBright,
            secondaryButtonFill = h.ivory,
            secondaryButtonText = h.brown,
            secondaryButtonBorder = h.gold,
            chipFill = h.ivory,
            chipText = h.brown,
            chipBorder = h.gold,
            chipSelectedFill = h.green,
            chipSelectedText = h.ivory,
            chipSelectedBorder = h.goldBright,
            chipMutedFill = h.mutedChip,
            chipMutedText = h.brownSoft,
            tabTrackFill = h.cream,
            tabTrackBorder = h.gold,
            tabSelected = listOf(h.greenLight, h.green, h.greenDeep),
            tabSelectedText = h.ivory,
            tabText = h.brown,
            iconButtonFill = h.ivory,
            iconButtonBorder = h.gold,
            iconButtonIcon = h.emeraldInk,
            iconBadgeFill = h.parchment,
            iconBadgeBorder = h.gold,
            iconBadgeIcon = h.brown,
            headerFill = h.emerald,
            headerBorder = h.gold,
            headerText = h.ivory,
            headerTextSoft = h.ivory.copy(alpha = 0.9f),
            navBar = Color(0xFFFDF0D3),
            navBarBorder = h.gold,
            navBubble = Color(0xFF0B5E33),
            navBubbleBorder = h.goldBright,
            navBubbleIcon = h.ivory,
            navIcon = h.emeraldInk,
            navShadow = Color.Black.copy(alpha = 0.3f),
            progressTrack = Color(0xFFEDD4AB),
            progressFill = h.green,
            inputFill = h.ivory,
            inputBorder = h.gold,
            inputText = h.brown,
            inputLabel = h.brownSoft,
            success = h.green,
            lockBadge = h.emeraldDeep,
            lockIcon = h.goldBright,
        ),
        shapes = TamixaShapeTokens(
            cardRadius = 22.dp,
            tileRadius = 18.dp,
            buttonRadius = 50.dp,
            cardBorderWidth = 2.dp,
            tileBorderWidth = 2.dp,
            cardElevation = 10.dp,
        ),
        fonts = TamixaFontTokens(display = FontFamily.Serif),
        assets = TamixaAssets(
            logo = Res.drawable.ancient_logo_tamixa,
            homeBackground = Res.drawable.ancient_home_background,
            screenBackground = Res.drawable.ancient_scene_background,
            homeHero = Res.drawable.ancient_home_children,
            avatarDefault = Res.drawable.ancient_avatar_boy,
            giftBox = Res.drawable.home_gift_box,
            kuralArt = Res.drawable.ancient_kural_pavilion,
            kuralArtIsScene = true,
            exploreTales = Res.drawable.ancient_explore_tales,
            exploreRhymes = Res.drawable.az_rhymes,
            exploreSeries = Res.drawable.ancient_explore_series,
            explorePov = Res.drawable.az_pov,
            exploreLearn = Res.drawable.az_learn_tamixa,
            exploreActivities = Res.drawable.az_activities,
            categoryTalesScene = Res.drawable.ancient_category_tales,
            categoryPovScene = Res.drawable.ancient_category_pov,
            categorySeriesScene = Res.drawable.ancient_category_series,
            categoryLearnScene = Res.drawable.ancient_category_learn,
            categoryRhymesScene = Res.drawable.ancient_category_rhymes,
            actionVoice = Res.drawable.ancient_action_voice,
            actionFavorites = Res.drawable.ancient_action_favorites,
            actionHistory = Res.drawable.ancient_action_history,
            scrollIcon = Res.drawable.ancient_scroll,
            kuralTemple = Res.drawable.ancient_gopuram,
        ),
        lightSystemBarIcons = true,
    )
}

// ---------- Twilight (Marutham: deep green, amber and gold, as on the website home) ----------

/** One Twilight-family colour set. The names come from the first (night) design and are kept so every screen follows. */
@Immutable
class TwilightColors(
    val night: Color,
    val navy: Color,
    val navyMid: Color,
    val navyLight: Color,
    val glass: Color,
    val glassStrong: Color,
    val gold: Color,
    val goldBright: Color,
    val goldDeep: Color,
    val goldText: Color,
    val goldInk: Color,
    val ivory: Color,
    val mist: Color,
    val teal: Color,
    val ocean: Color,
    val aqua: Color,
    val coral: Color,
    val bandStart: Color,
    val bandMid: Color,
    val bandEnd: Color,
    val violet: Color,
    val amber: Color,
    val amberLight: Color,
    val maroon: Color,
    val goldLine: Color,
)

/** Marutham: deep green, amber and gold with cream text (matches web/src/pages/maruthamHome.css). */
val MaruthamColors = TwilightColors(
    night = Color(0xFF07110A),
    navy = Color(0xFF0D1A10),
    navyMid = Color(0xFF12261A),
    navyLight = Color(0xFF1C3A26),
    glass = Color(0xFF152B1D),
    glassStrong = Color(0xFF1B3524),
    gold = Color(0xFFE9B25A),
    goldBright = Color(0xFFFFD98A),
    goldDeep = Color(0xFFC08A35),
    goldText = Color(0xFF2B1A00),
    goldInk = Color(0xFFF0C46E),
    ivory = Color(0xFFFBF3E2),
    mist = Color(0xFFCFC5AE),
    teal = Color(0xFF5FA36B),
    ocean = Color(0xFFE9B25A),
    aqua = Color(0xFFFFD98A),
    coral = Color(0xFFD9733A),
    bandStart = Color(0xFF3A1D0E),
    bandMid = Color(0xFF7A1F12),
    bandEnd = Color(0xFFE9B25A),
    violet = Color(0xFF7A1F12),
    amber = Color(0xFF3A1D0E),
    amberLight = Color(0xFF5A2E14),
    maroon = Color(0xFF7A1F12),
    goldLine = Color(0x8CE9B25A),
)

/** Golden slot = "Emerald Heritage" (approved 2026-11-25): emerald teal surfaces, metallic gold accents and warm cream text. */
// The greens are the original Emerald greens mixed with 20% black (user's pick, 2026-11-28), so the covers and gold
// stand out more: night 001A1A, navy 003B3B, navyMid 005454, navyLight 0B6A66, glass 002827, glassStrong 003535 before.
val GoldenColors = TwilightColors(
    night = Color(0xFF001515),
    navy = Color(0xFF002F2F),
    navyMid = Color(0xFF004343),
    navyLight = Color(0xFF095552),
    glass = Color(0xFF00201F),
    glassStrong = Color(0xFF002A2A),
    gold = Color(0xFFD4A34B),
    goldBright = Color(0xFFFFF1B8),
    goldDeep = Color(0xFF956329),
    goldText = Color(0xFF3A2206),
    goldInk = Color(0xFFF6C65B),
    ivory = Color(0xFFFBE9D2),
    mist = Color(0xFFD9CBB4),
    teal = Color(0xFF4FB3A6),
    ocean = Color(0xFFF6C65B),
    aqua = Color(0xFFFFF1B8),
    coral = Color(0xFFE0864A),
    bandStart = Color(0xFF003B3B),
    bandMid = Color(0xFF005454),
    bandEnd = Color(0xFFD4A34B),
    violet = Color(0xFF7A4F1C),
    amber = Color(0xFF3E2408),
    amberLight = Color(0xFF7A4F1C),
    maroon = Color(0xFF7A4F1C),
    goldLine = Color(0x99D4A34B),
)

/**
 * Raw Twilight palette for the active Twilight-family design (Marutham or Golden). [TamixaTheme] sets [current]; it is
 * snapshot state, so composables that read a colour recompose when the theme changes. Screens should prefer
 * [TamixaTheme.colors].
 */
object TwilightPalette {
    var current: TwilightColors by mutableStateOf(MaruthamColors)
        internal set
    val night: Color get() = current.night
    val navy: Color get() = current.navy
    val navyMid: Color get() = current.navyMid
    val navyLight: Color get() = current.navyLight
    val glass: Color get() = current.glass
    val glassStrong: Color get() = current.glassStrong
    val gold: Color get() = current.gold
    val goldBright: Color get() = current.goldBright
    val goldDeep: Color get() = current.goldDeep
    val goldText: Color get() = current.goldText
    val goldInk: Color get() = current.goldInk
    val ivory: Color get() = current.ivory
    val mist: Color get() = current.mist
    val teal: Color get() = current.teal
    val ocean: Color get() = current.ocean
    val aqua: Color get() = current.aqua
    val coral: Color get() = current.coral
    val bandStart: Color get() = current.bandStart
    val bandMid: Color get() = current.bandMid
    val bandEnd: Color get() = current.bandEnd
    val violet: Color get() = current.violet
    val amber: Color get() = current.amber
    val amberLight: Color get() = current.amberLight
    val maroon: Color get() = current.maroon
    val goldLine: Color get() = current.goldLine
}

private val TwilightDesign: TamixaDesign = twilightFamilyDesign(MaruthamColors, TamixaThemeMode.TWILIGHT)
private val GoldenDesign: TamixaDesign = twilightFamilyDesign(GoldenColors, TamixaThemeMode.GOLDEN)

private fun twilightFamilyDesign(t: TwilightColors, mode: TamixaThemeMode): TamixaDesign = run {
    TamixaDesign(
        mode = mode,
        colors = TamixaColorTokens(
            screenBackground = t.navy,
            textOnBackground = t.ivory,
            textOnBackgroundSoft = t.mist,
            textPrimary = t.ivory,
            textSecondary = t.mist,
            textHighlight = t.goldInk,
            link = t.goldInk,
            brand = t.gold,
            brandSoft = t.navyLight,
            cardFill = t.glass.copy(alpha = 0.92f),
            cardFillStrong = t.glassStrong,
            cardBorder = t.goldLine,
            cardShadow = Color.Black.copy(alpha = 0.45f),
            panelFill = t.navyMid,
            panelBorder = t.gold.copy(alpha = 0.25f),
            divider = t.mist.copy(alpha = 0.18f),
            primaryButton = listOf(t.goldBright, t.gold, t.goldDeep),
            primaryButtonText = t.goldText,
            primaryButtonBorder = t.goldBright,
            secondaryButtonFill = t.navyMid,
            secondaryButtonText = t.goldInk,
            secondaryButtonBorder = t.gold.copy(alpha = 0.7f),
            chipFill = t.navyMid,
            chipText = t.ivory,
            chipBorder = t.gold.copy(alpha = 0.35f),
            chipSelectedFill = t.maroon,
            chipSelectedText = t.ivory,
            chipSelectedBorder = t.gold,
            chipMutedFill = t.navyMid,
            chipMutedText = t.mist,
            tabTrackFill = t.navyMid,
            tabTrackBorder = t.gold.copy(alpha = 0.3f),
            tabSelected = listOf(t.maroon, t.amberLight),
            tabSelectedText = t.ivory,
            tabText = t.mist,
            iconButtonFill = Color.Transparent,
            iconButtonBorder = Color.Transparent,
            iconButtonIcon = t.ivory,
            iconBadgeFill = t.navyLight,
            iconBadgeBorder = t.gold.copy(alpha = 0.4f),
            iconBadgeIcon = t.goldInk,
            headerFill = Color.Transparent,
            headerBorder = Color.Transparent,
            headerText = t.ivory,
            headerTextSoft = t.mist,
            navBar = t.navyMid.copy(alpha = 0.92f),
            navBarBorder = t.goldLine,
            navBubble = t.maroon,
            navBubbleBorder = t.gold,
            navBubbleIcon = t.ivory,
            navIcon = t.ivory,
            navShadow = Color.Black.copy(alpha = 0.5f),
            progressTrack = t.navyLight,
            progressFill = t.gold,
            inputFill = t.navyMid,
            inputBorder = t.gold.copy(alpha = 0.4f),
            inputText = t.ivory,
            inputLabel = t.mist,
            success = Color(0xFF5FC27A),
            lockBadge = t.navyMid,
            lockIcon = t.goldInk,
        ),
        shapes = TamixaShapeTokens(
            cardRadius = 22.dp,
            tileRadius = 18.dp,
            buttonRadius = 50.dp,
            cardBorderWidth = 1.dp,
            tileBorderWidth = 1.dp,
            cardElevation = 10.dp,
        ),
        fonts = TamixaFontTokens(display = FontFamily.Serif),
        assets = TamixaAssets(
            logo = Res.drawable.home_logo_tamixa,
            homeBackground = null,
            screenBackground = null,
            homeHero = Res.drawable.home_mascot_pointing,
            avatarDefault = Res.drawable.home_avatar_default,
            giftBox = Res.drawable.home_gift_box,
            kuralArt = Res.drawable.cat_thirukkural,
            kuralArtIsScene = false,
            exploreTales = Res.drawable.az_tales,
            exploreRhymes = Res.drawable.az_rhymes,
            exploreSeries = Res.drawable.az_series,
            explorePov = Res.drawable.az_pov,
            exploreLearn = Res.drawable.az_learn_tamixa,
            exploreActivities = Res.drawable.az_activities,
            categoryTalesScene = null,
            categoryPovScene = null,
            categorySeriesScene = null,
            categoryLearnScene = null,
            categoryRhymesScene = null,
            actionVoice = null,
            actionFavorites = null,
            actionHistory = null,
            scrollIcon = null,
            kuralTemple = null,
        ),
        lightSystemBarIcons = true,
    )
}
