@file:OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)

package com.tamixa.ui.theme

import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.tamixaMaruthamBodyFont
import com.tamixa.composeapp.generated.resources.tamixaMaruthamDisplayFont
import com.tamixa.composeapp.generated.resources.tamixaMaruthamDisplayItalicFont
import com.tamixa.composeapp.generated.resources.tamixaUiSansFont
import org.jetbrains.compose.resources.FontResource
import org.jetbrains.compose.resources.Font

// ---- Tamixa Design System: Listen • Learn • Shine ----
// UNIQUE "Storybook Dusk" theme — differentiates from Duolingo (bright white), Spotify (blue),
// Moonlit (cold dark), generic purple gradients. Earthy terracotta + deep teal + warm cream.
// Research: audiobook apps → warmer palettes; kids apps → avoid cold; bedtime → warm undertones.

// Storybook Dusk palette (primary — distinctive, storytelling)
private val Terracotta = Color(0xFFC4625A)      // Warm accent: clay, storytelling, inviting
private val DeepTeal = Color(0xFF2D5A5A)       // Primary: calm, trust, bedtime
private val TealMuted = Color(0xFF3D6B6B)      // Lighter teal for surfaces
/** Shared mint end-stop for edu-story / Learn-lane gradients and accents. */
private val EduStoryMint = Color(0xFF5CBCA8)
private val WarmSand = Color(0xFFE8DCC8)        // Cream on dark: warm, not cold
private val WarmCharcoal = Color(0xFF141210)   // Deeper OLED-friendly base (modern depth)
private val WarmSurface = Color(0xFF2C2822)    // Lifted card tier — clearer layering vs bg
private val WarmSurfaceVariant = Color(0xFF3A342E)

// Legacy / fallback (kept for gradients, onboarding)
private val FigmaWarmOrange = Color(0xFFFF8A3D)
private val FigmaSkyBlue = Color(0xFF6EC3FF)
private val FigmaSoftPurple = Color(0xFF9D8CFF)
private val FigmaMintGreen = Color(0xFF7ED9C4)
private val FigmaLightBg = Color(0xFFF6F8FB)
private val TamixaBlue = Color(0xFF3B82F6)
private val TamixaPurple = Color(0xFF7C3AED)
private val TamixaYellow = Color(0xFFFFD84D)
private val WarmAmber = Color(0xFFEAB308)
private val TamixaOrange = Color(0xFFFF8A00)
private val TamixaPink = Color(0xFFFF4D8D)
private val TamixaIndigo = Color(0xFF4F46E5)

// Dark theme: warm charcoal base (Storybook Dusk — not cold blue/purple)
private val TamixaDarkBg = WarmCharcoal
private val TamixaSurface = WarmSurface
private val TamixaSurfaceVariant = WarmSurfaceVariant
private val TamixaBorder = Color(0xFF3A3630)
private val Cream = WarmSand
private val GrayText = Color(0xFFDDD8CE)       // Slightly brighter on dark — less “muddy” body text
private val LavenderGlow = Color(0xFFEDE8F5)  // Kept for tertiary
private val ErrorRed = Color(0xFFE57373)
private val OnError = Color(0xFF2D1520)

// Primary = Deep Teal; accent = Terracotta (Storybook Dusk)
private val NightSkyBg = TamixaDarkBg
private val NightSkySurface = TamixaSurface
private val NightSkySurfaceVariant = TamixaSurfaceVariant
private val OnNightSky = Cream
private val OnNightSkyVariant = WarmSand.copy(alpha = 0.9f)
private val StarAccent = Terracotta
private val CloudLight = WarmSand.copy(alpha = 0.6f)

// Light mode: warm cream (Storybook Dusk — not cold sky blue)
private val AppBgTop = Color(0xFFFDF8F5)      // warm cream
private val AppBgMid = Color(0xFFF5EDE4)      // warm sand
private val AppBgBottom = Color(0xFFEDE4D8)   // warm beige
private val AppHeading = Color(0xFF2C2520)    // warm charcoal
/** Slightly deeper than before — clearer hierarchy on cream (Vocal Image–style crisp readability). */
private val AppTextSecondary = Color(0xFF4A4238) // muted warm gray

// Light theme: starry night background uses cream text (titles/headings)
private val LightBg = AppBgTop
private val LightSurface = AppBgMid
private val LightSurfaceVariant = AppBgBottom
private val OnCream = AppHeading
private val OnSurfaceVariantLight = AppTextSecondary
/** Warm neutral stroke — avoids cool blue fringe on Storybook Dusk cream (cleaner, more “pro app”). */
private val OutlineLight = Color(0xFFC9B8A8)

private val NightSkyScheme = darkColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A3A),
    onPrimaryContainer = Color(0xFFE8F5F3),
    secondary = StarAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3D2B28),
    onSecondaryContainer = Color(0xFFFFE8E4),
    tertiary = CloudLight,
    onTertiary = OnNightSky,
    tertiaryContainer = TamixaSurfaceVariant,
    onTertiaryContainer = OnNightSkyVariant,
    error = ErrorRed,
    onError = OnError,
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = ErrorRed,
    background = TamixaDarkBg,
    onBackground = Cream,
    surface = TamixaSurface,
    onSurface = Cream,
    surfaceVariant = TamixaSurfaceVariant,
    onSurfaceVariant = OnNightSkyVariant,
    outline = Color(0xFF6B6358).copy(alpha = 0.55f),
    outlineVariant = Color(0xFF4A443C)
)

private val LightScheme = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = OnCream,
    secondary = Terracotta,
    onSecondary = Color(0xFF2D2310),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF2D2310),
    tertiary = TealMuted,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE5F2F0),
    onTertiaryContainer = Color(0xFF1E3D3D),
    error = ErrorRed,
    onError = OnError,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = LightBg,
    onBackground = OnCream,
    surface = LightSurface,
    onSurface = OnCream,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE7DED4)
)

private val DarkScheme = NightSkyScheme

// Modern M3-style radii — generous corners (2024+ product UI)
private val TamixaShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(36.dp)
)

/** Relative luminance (0–1) for light/dark detection. WCAG-style. */
internal fun Color.luminance(): Float =
    this.red * 0.299f + this.green * 0.587f + this.blue * 0.114f

/**
 * App-wide UI face: **Plus Jakarta Sans** (variable wght) from `composeResources/font/`.
 * SIL OFL 1.1 — [google/fonts ofl/plusjakartasans](https://github.com/google/fonts/tree/main/ofl/plusjakartasans).
 * [Font] is @Composable (resources); built each [TamixaTheme] recomposition (cheap at app root).
 */
@Composable
private fun tamixaFontFamily(resource: FontResource = tamixaUiSansFont): FontFamily = FontFamily(
    Font(resource, FontWeight.Normal, FontStyle.Normal),
    Font(resource, FontWeight.Medium, FontStyle.Normal),
    Font(resource, FontWeight.SemiBold, FontStyle.Normal),
    Font(resource, FontWeight.Bold, FontStyle.Normal),
    Font(resource, FontWeight.ExtraBold, FontStyle.Normal),
)

/**
 * Marutham heading face (Fraunces, upright + italic). Tamil glyphs are not in Fraunces or Nunito, so Tamil text
 * falls back to the system Tamil font exactly as it did with Plus Jakarta Sans.
 */
@Composable
private fun maruthamDisplayFamily(): FontFamily = FontFamily(
    Font(tamixaMaruthamDisplayFont, FontWeight.SemiBold, FontStyle.Normal),
    Font(tamixaMaruthamDisplayFont, FontWeight.Bold, FontStyle.Normal),
    Font(tamixaMaruthamDisplayFont, FontWeight.ExtraBold, FontStyle.Normal),
    Font(tamixaMaruthamDisplayItalicFont, FontWeight.SemiBold, FontStyle.Italic),
    Font(tamixaMaruthamDisplayItalicFont, FontWeight.Bold, FontStyle.Italic),
    Font(tamixaMaruthamDisplayItalicFont, FontWeight.ExtraBold, FontStyle.Italic),
)

// Design spec: cream text on dark, dark text on light surfaces
private fun tamixaTypography(fontFamily: FontFamily): Typography = Typography(
    // Tuned for Plus Jakarta Sans + dense mobile layouts: clear title/subtitle steps, lineHeight ≥ ~1.25× size.
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 52.sp,
        lineHeight = 60.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.15).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.1).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** Rare full-width heroes (onboarding). */
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** Login / OTP screen titles, secondary heroes. */
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.15).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** Dashboard greeting, player title — fits beside 56dp chrome. */
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.12).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** Section headers (glass rails), empty states. */
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.08).sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** App bar, list row titles, dialogs. */
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.02.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.04.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    /** Subtitle under headlines (paired with titleLarge / headline*). */
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.12.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.12.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.18.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.08.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.28.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.38.sp,
        platformStyle = TamixaCrispPlatformTextStyle
    )
)

/**
 * Root theme. [themeMode] selects the whole-app design (Modern = Pastel Sky, Ancient = Tamil heritage); screens read
 * it through [TamixaTheme.colors] / [TamixaTheme.assets] and the themed components, never by checking the mode.
 */
@Composable
fun TamixaTheme(
    darkTheme: Boolean = false,
    themeMode: TamixaThemeMode = TamixaThemeMode.Default,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        TamixaThemeMode.ANCIENT -> HeritageScheme
        TamixaThemeMode.MODERN -> PastelScheme
        TamixaThemeMode.TWILIGHT -> MaruthamScheme
        TamixaThemeMode.GOLDEN -> GoldenScheme
    }
    // Twilight-family palette for the screens that read TwilightPalette directly (snapshot state: readers recompose).
    val twilightColors = if (themeMode == TamixaThemeMode.GOLDEN) GoldenColors else MaruthamColors
    if (TwilightPalette.current !== twilightColors) TwilightPalette.current = twilightColors
    val isMarutham = themeMode == TamixaThemeMode.TWILIGHT || themeMode == TamixaThemeMode.GOLDEN
    val fontFamily = if (isMarutham) tamixaFontFamily(tamixaMaruthamBodyFont) else tamixaFontFamily()
    val maruthamDisplay = if (isMarutham) maruthamDisplayFamily() else null
    val design = androidx.compose.runtime.remember(themeMode, darkTheme, maruthamDisplay) {
        val base = tamixaDesign(themeMode, darkTheme)
        if (maruthamDisplay != null) base.copy(fonts = base.fonts.copy(display = maruthamDisplay)) else base
    }
    SystemBarAppearance(lightIcons = design.lightSystemBarIcons)
    androidx.compose.runtime.CompositionLocalProvider(LocalTamixaDesign provides design) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = TamixaShapes,
            typography = tamixaTypography(fontFamily),
            content = content
        )
    }
}

/** Material scheme for the Ancient theme (screens not yet restyled still read sensible heritage colours). */
private val HeritageScheme = lightColorScheme(
    primary = HeritagePalette.green,
    onPrimary = HeritagePalette.ivory,
    primaryContainer = HeritagePalette.parchment,
    onPrimaryContainer = HeritagePalette.brown,
    secondary = HeritagePalette.goldDeep,
    onSecondary = Color.White,
    secondaryContainer = HeritagePalette.cream,
    onSecondaryContainer = HeritagePalette.brown,
    tertiary = HeritagePalette.terracotta,
    background = HeritagePalette.ivory,
    onBackground = HeritagePalette.brown,
    surface = HeritagePalette.cream,
    onSurface = HeritagePalette.brown,
    surfaceVariant = HeritagePalette.parchment,
    onSurfaceVariant = HeritagePalette.brownSoft,
    outline = HeritagePalette.gold,
    outlineVariant = HeritagePalette.gold.copy(alpha = 0.45f),
    error = Color(0xFFB3261E),
    surfaceContainerLowest = HeritagePalette.ivory,
    surfaceContainerLow = HeritagePalette.ivory,
    surfaceContainer = HeritagePalette.cream,
    surfaceContainerHigh = HeritagePalette.cream,
    surfaceContainerHighest = HeritagePalette.parchment,
    inverseSurface = HeritagePalette.emeraldDeep,
    inverseOnSurface = HeritagePalette.ivory,
)

/** Material scheme for the Twilight (Marutham) theme: gold accents, cream text on deep green glass. */
private val MaruthamScheme by lazy { twilightScheme(MaruthamColors) }
private val GoldenScheme by lazy { twilightScheme(GoldenColors) }

private fun twilightScheme(p: TwilightColors) = darkColorScheme(
    primary = p.ocean,
    onPrimary = p.goldText,
    primaryContainer = p.navyLight,
    onPrimaryContainer = p.ivory,
    secondary = p.teal,
    onSecondary = p.night,
    secondaryContainer = p.navyMid,
    onSecondaryContainer = p.ivory,
    tertiary = p.violet,
    onTertiary = p.ivory,
    background = p.navy,
    onBackground = p.ivory,
    surface = p.glass,
    onSurface = p.ivory,
    surfaceVariant = p.navyMid,
    onSurfaceVariant = p.mist,
    outline = p.ocean.copy(alpha = 0.35f),
    outlineVariant = p.mist.copy(alpha = 0.2f),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF450A0A),
    surfaceContainerLowest = p.night,
    surfaceContainerLow = p.navy,
    surfaceContainer = p.glass,
    surfaceContainerHigh = p.glassStrong,
    surfaceContainerHighest = p.navyLight,
    inverseSurface = p.ivory,
    inverseOnSurface = p.navy,
    scrim = Color.Black,
)

/** Material scheme for the Modern (Pastel Sky) theme: violet accents, ink text, white surfaces on the sky. */
private val PastelScheme = lightColorScheme(
    primary = TamixaPastel.violet,
    onPrimary = Color.White,
    primaryContainer = TamixaPastel.violetSoft,
    onPrimaryContainer = TamixaPastel.violetDeep,
    secondary = Color(0xFF3B82F6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBFF),
    onSecondaryContainer = TamixaPastel.ink,
    tertiary = Color(0xFFF97316),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE6D3),
    onTertiaryContainer = Color(0xFF7C2D12),
    background = TamixaPastel.skyMid,
    onBackground = TamixaPastel.ink,
    surface = Color.White,
    onSurface = TamixaPastel.ink,
    surfaceVariant = Color(0xFFF1ECFF),
    onSurfaceVariant = TamixaPastel.inkSoft,
    outline = Color(0xFFB9A6F5),
    outlineVariant = Color(0xFFE3DAFF),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBF9FF),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF7F3FF),
    surfaceContainerHighest = Color(0xFFF1ECFF),
    inverseSurface = TamixaPastel.ink,
    inverseOnSurface = Color.White,
    scrim = Color(0xFF1E1B4B),
)

/**
 * Shared chrome (top/bottom bars) tied to the active [MaterialTheme] color scheme so light/dark
 * stay coherent instead of hard-coded charcoal everywhere.
 */
object TamixaChrome {
    /**
     * Top bar fill on starfield / dark screens — translucent “glass” so the sky shows through slightly
     * (modern docked header, not a flat slab).
     */
    @Composable
    fun barContainerColor(): Color = dockedChromeFill(variant = ChromeFillVariant.TopBar)

    /**
     * Floating bottom nav pill — same [ColorScheme] base as the top bar, slightly more opaque so
     * labels and taps stay readable over the starfield.
     */
    @Composable
    fun bottomBarContainerColor(): Color = dockedChromeFill(variant = ChromeFillVariant.BottomBar)

    /** Subtle rim for the floating bottom bar; matches light/dark starfield chrome. */
    @Composable
    fun chromeOutlineColor(): Color {
        val scheme = MaterialTheme.colorScheme
        return if (scheme.background.luminance() < 0.5f) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color(0xFF2C2520).copy(alpha = 0.12f)
        }
    }

    private enum class ChromeFillVariant { TopBar, BottomBar }

    @Composable
    private fun dockedChromeFill(variant: ChromeFillVariant): Color {
        val scheme = MaterialTheme.colorScheme
        val isDark = scheme.background.luminance() < 0.5f
        return when {
            !isDark && variant == ChromeFillVariant.TopBar ->
                scheme.surfaceContainer.copy(alpha = 0.96f)
            !isDark ->
                scheme.surface.copy(alpha = 0.98f)
            variant == ChromeFillVariant.TopBar ->
                scheme.surface.copy(alpha = 0.78f)
            else ->
                scheme.surface.copy(alpha = 0.88f)
        }
    }
}

// Design system: named colors for gradients, glows, components (aligned with admin/web)
// Use TamixaColors.cream / lavenderGlow only for text on dark (screen) backgrounds (e.g. headlines).
// For text inside cards, use TamixaContentColors.cardPrimary() / cardSecondary() so it stays visible in all themes.
object TamixaColors {
    // Figma wireframe palette
    val warmOrange: Color get() = FigmaWarmOrange
    val skyBlue: Color get() = FigmaSkyBlue
    val softPurple: Color get() = FigmaSoftPurple
    val mintGreen: Color get() = FigmaMintGreen
    val lightBackground: Color get() = FigmaLightBg
    val blue: Color get() = TamixaBlue
    val purple: Color get() = TamixaPurple
    val yellow: Color get() = TamixaYellow
    val accent: Color get() = Terracotta
    val terracotta: Color get() = Terracotta
    val deepTeal: Color get() = DeepTeal
    val orange: Color get() = TamixaOrange
    val pink: Color get() = TamixaPink
    val indigo: Color get() = TamixaIndigo
    /** Primary CTA / active tab: terracotta (Storybook Dusk — distinctive, warm) */
    val goldAccent: Color get() = Terracotta
    val goldAccentLight: Color get() = TamixaOrange
    val creamBackground: Color get() = TamixaDarkBg
    val creamSurface: Color get() = TamixaSurface
    val warmSurfaceVariant: Color get() = TamixaSurfaceVariant
    val yellowOrangePrimary: Color get() = WarmAmber
    val yellowOrangeSecondary: Color get() = TamixaOrange
    val nightSkyBg: Color get() = TamixaDarkBg
    val nightSkySurface: Color get() = TamixaSurface
    /** White rounded input surface for night sky screens */
    val inputSurface: Color get() = Color(0xFFFFFFFF)
    /** Text color on white inputs (dark for contrast) */
    val onInputSurface: Color get() = Color(0xFF2C2520)
    val nightSkySurfaceVariant: Color get() = TamixaSurfaceVariant
    /** Deeper warm charcoal for player chrome / docks; main tab bar uses [nightSkyBg] in [com.tamixa.ui.components.TamixaBottomBar]. */
    val bottomBarBackgroundDark: Color get() = Color(0xFF0F0D09)
    /**
     * Mid-tone anchor for light bottom nav — warm taupe between cream surfaces and shadows.
     */
    val bottomBarBackgroundLight: Color get() = Color(0xFFDDD3C8)
    val cream: Color get() = Cream
    val lavenderGlow: Color get() = LavenderGlow
    val grayText: Color get() = GrayText
    /** Alias for primary (design system purple) */
    val maroonPrimary: Color get() = TamixaPurple
    /** App background gradient — sky blue family */
    val appBgTop: Color get() = AppBgTop
    val appBgMid: Color get() = AppBgMid
    val appBgBottom: Color get() = AppBgBottom
    val appHeading: Color get() = AppHeading
    val appTextSecondary: Color get() = AppTextSecondary
    /** Mint accent from edu-story gradients — highlights on dark UIs, success-adjacent checks. */
    val eduStoryMint: Color get() = EduStoryMint
}

/** Onboarding flow: glassy cards on starfield — high contrast, calm modern polish */
object OnboardingCardColors {
    /** Frosted light card — higher opacity so busy starfield doesn’t read as “dirty” behind UI */
    val cardBackground = Color.White.copy(alpha = 0.68f)
    /** Frame on frosted cards — Learn / edu-story forward (teal), pairs with terracotta labels. */
    val cardBorder = DeepTeal.copy(alpha = 0.38f)
    /** Default pill: warm white tint */
    val pillBackground = Color.White.copy(alpha = 0.62f)
    /** Text on cards and pills — strong contrast for elder readability */
    val onCardText = Color(0xFF252035)
    /** Label/title on cards — warm terracotta, inviting on frosted surfaces */
    val cardLabel = Color(0xFFC4625A)
    /** Section headlines on dark onboarding background */
    val onboardingHeadline = Color(0xFFF8F2E8)
    /** Section sublines */
    val onboardingSubline = Color(0xFFE8E0D8)
    /** Progress header: light frosted strip */
    val progressHeaderBackground = Color.White.copy(alpha = 0.55f)
    val progressHeaderText = Color(0xFF3D3552)
    val progressTrack = Terracotta.copy(alpha = 0.35f)
    /** Accent pills for variety (Storybook Dusk) */
    val pillWarmOrange = Terracotta.copy(alpha = 0.85f)
    val pillSoftPurple = DeepTeal.copy(alpha = 0.75f)
    val pillMint = Color(0xFF7ED9C4).copy(alpha = 0.85f)
    /** Learn / life-skills lane chips on onboarding (distinct from Fun pills). */
    val pillLearnLane = DeepTeal.copy(alpha = 0.88f)
    /** Progress chip on starfield */
    val progressChipFill = Color.White.copy(alpha = 0.10f)
    val progressChipBorder = Color.White.copy(alpha = 0.22f)
    val progressTrackDim = Color.White.copy(alpha = 0.14f)
}

/** Shared onboarding card elevation — lighter shadow = cleaner edges, less gray haze */
object OnboardingCardDefaults {
    val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    val cardShadowElevation = 8.dp
    val cardShadowAmbient = Color.Black.copy(alpha = 0.12f)
    val cardShadowSpot = Color.Black.copy(alpha = 0.07f)
}

/** Design spec tokens: card radii, spacing, elevation — premium HD feel, kid- and elder-friendly */
object TamixaDesignTokens {
    // ---- Spacing & Layout ----
    
    /** Screen edge padding — consistent on all screens */
    val screenPadding = 24.dp
    /** Extra bottom padding when screen has bottom nav — minimal gap above bar, consistent across app */
    val screenPaddingBottomWithNav = 0.dp
    /** Bottom inset when there is no bottom navigation */
    val screenPaddingBottomWithoutNav = 28.dp
    val headerPaddingHorizontal = 20.dp
    val headerPaddingVertical = 18.dp
    val contentPaddingHorizontal = 20.dp
    /** Vertical spacing between sections — clear hierarchy */
    val sectionSpacing = 24.dp
    val cardSpacing = 16.dp
    /** Compact spacing (e.g. list items, benefit rows, in-row gaps) — consistent professional look */
    val smallSpacing = 12.dp
    /** Padding inside cards — comfortable for touch and read */
    val cardContentPadding = 20.dp
    /** Vertical gap inside starfield hub blocks (dashboard carousels, library generate + filters). */
    val starfieldHubItemSpacing = 10.dp
    
    // ---- Border Radii ----
    
    val dialogRadius = 28.dp
    val buttonRadius = 28.dp
    val inputRadius = 20.dp
    /** Card corner radius: list/content cards — consistent professional look */
    val cardRadius = 18.dp
    /** List rows / compact cards — between default and large feature cards */
    val cardRadiusMedium = 20.dp
    /** Large feature cards (e.g. profile menu, settings sections) */
    val cardRadiusLarge = 22.dp
    /** Carousel/poster cards */
    val carouselCardRadius = 18.dp
    /** Corner radius for player hero illustration frame (cards may use [cardRadius] or [carouselCardRadius]) */
    val storyIllustrationFrameRadius = 18.dp
    /** Full-width home hero: flat top, rounded bottom (aligned with illustration frame). */
    val heroBannerShape: androidx.compose.foundation.shape.RoundedCornerShape
        get() = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = storyIllustrationFrameRadius,
            bottomEnd = storyIllustrationFrameRadius,
        )
    
    // ---- Elevation & Shadows ----
    
    val cardElevation = 6.dp
    val cardElevationHover = 10.dp
    /** List row cards: soft shadow (ambient / spot) — use with [listCardShadowElevation] */
    val listCardShadowElevation = 5.dp
    val listCardShadowAmbient = Color.Black.copy(alpha = 0.055f)
    val listCardShadowSpot = Color.Black.copy(alpha = 0.04f)
    /** Poster / carousel cards: slightly deeper shadow */
    val carouselCardShadowElevation = 8.dp
    val carouselCardShadowAmbient = Color.Black.copy(alpha = 0.075f)
    val carouselCardShadowSpot = Color.Black.copy(alpha = 0.055f)
    /** Soft glow for primary CTA (gold) */
    val buttonShadowElevation = 8.dp
    val fabShadowElevation = 12.dp
    
    // ---- Dimensions ----
    
    /** Min touch target (accessibility); use for icon buttons and list rows */
    val minTouchTargetSize = 48.dp
    /** Full-width hero art on story player — consistent height across devices */
    val storyIllustrationHeroHeight = 264.dp
    
    // ---- Motion Tokens ----
    
    /**
     * Animation duration for quick UI feedback (button press, ripple, toggle).
     * Follows 4dp/8dp grid system: 100ms base unit.
     */
    val motionDurationInstant = 100
    
    /**
     * Animation duration for standard transitions (screen enter/exit, card expand/collapse).
     * 300ms provides smooth, noticeable motion without feeling sluggish.
     */
    val motionDurationStandard = 300
    
    /**
     * Animation duration for emphasized transitions (onboarding steps, major state changes).
     * 500ms creates a more deliberate, premium feel for important moments.
     */
    val motionDurationEmphasized = 500
    
    /**
     * Animation duration for long-running animations (loading spinners, progress indicators).
     * 1000ms (1 second) for continuous or looping animations.
     */
    val motionDurationLong = 1000
    
    /**
     * Standard easing for enter animations (elements appearing on screen).
     * Deceleration curve: starts fast, ends slow for natural entrance.
     * Cubic bezier: (0.0, 0.0, 0.2, 1.0) - Material Design standard decelerate.
     */
    val motionEasingEnter = androidx.compose.animation.core.CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
    
    /**
     * Standard easing for exit animations (elements leaving screen).
     * Acceleration curve: starts slow, ends fast for natural exit.
     * Cubic bezier: (0.4, 0.0, 1.0, 1.0) - Material Design standard accelerate.
     */
    val motionEasingExit = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)
    
    /**
     * Standard easing for bidirectional animations (expand/collapse, slide).
     * Symmetric curve: smooth acceleration and deceleration.
     * Cubic bezier: (0.4, 0.0, 0.2, 1.0) - Material Design standard.
     */
    val motionEasingStandard = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)
    
    /**
     * Emphasized easing for important transitions (onboarding, major state changes).
     * More pronounced curve for premium, deliberate feel.
     * Cubic bezier: (0.0, 0.0, 0.0, 1.0) - Sharp deceleration.
     */
    val motionEasingEmphasized = androidx.compose.animation.core.CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)
    
    /**
     * Stagger delay for sequential entrance animations (onboarding cards, list items).
     * 120ms between elements creates a smooth cascade effect without feeling slow.
     * Follows 4dp/8dp grid system: 120ms = 100ms base + 20ms offset.
     */
    val motionStaggerDelay = 120
    
    /**
     * Check if reduce motion is preferred (accessibility).
     * When true, animations should be disabled or significantly reduced.
     * Implementation note: This should be read from system accessibility settings.
     * For now, defaults to false. Implement platform-specific checks in actual/expect.
     */
    val motionReduceMotionPreferred: Boolean = false
    
    // ---- Accessibility Tokens ----
    
    /**
     * Focus ring width for keyboard navigation and accessibility.
     * 3dp provides clear visual indication without overwhelming the UI.
     * Follows 4dp/8dp grid system (rounded to nearest grid value).
     */
    val accessibilityFocusRingWidth = 3.dp
    
    /**
     * Focus ring color for light theme.
     * Deep teal with high opacity for clear visibility on light backgrounds.
     */
    val accessibilityFocusRingColorLight = DeepTeal.copy(alpha = 0.85f)
    
    /**
     * Focus ring color for dark theme.
     * Edu-story mint with high opacity for clear visibility on dark backgrounds.
     */
    val accessibilityFocusRingColorDark = EduStoryMint.copy(alpha = 0.90f)
    
    /**
     * Minimum contrast ratio for normal text (WCAG 2.1 AA).
     * 4.5:1 ensures readability for users with visual impairments.
     */
    val accessibilityMinContrastNormal = 4.5f
    
    /**
     * Minimum contrast ratio for large text (WCAG 2.1 AA).
     * 3.0:1 for text >= 18pt regular or >= 14pt bold.
     */
    val accessibilityMinContrastLarge = 3.0f
    
    /**
     * High contrast mode multiplier for text colors.
     * When high contrast is enabled, text opacity is increased by this factor.
     * 1.15 provides 15% boost without oversaturating colors.
     */
    val accessibilityHighContrastMultiplier = 1.15f
    
    /**
     * Minimum touch target size for interactive elements (WCAG 2.1 AA).
     * 48dp ensures comfortable tapping for users with motor impairments.
     * Applies to buttons, icons, list items, and all tappable elements.
     */
    val accessibilityMinTouchTarget = 48.dp
    
    /**
     * Recommended touch target size for primary actions.
     * 56dp provides extra comfort for important CTAs and frequently used controls.
     */
    val accessibilityRecommendedTouchTarget = 56.dp
    
    /**
     * Spacing between adjacent touch targets to prevent accidental taps.
     * 8dp minimum gap reduces mis-taps for users with motor impairments.
     * Follows 4dp/8dp grid system.
     */
    val accessibilityTouchTargetSpacing = 8.dp
    
    /**
     * Check if high contrast mode is enabled (accessibility).
     * When true, UI should use higher contrast colors and bolder borders.
     * Implementation note: This should be read from system accessibility settings.
     * For now, defaults to false. Implement platform-specific checks in actual/expect.
     */
    val accessibilityHighContrastEnabled: Boolean = false
}

/** Shared styling for dialogs: shape and surface for kid + parent appeal. */
object TamixaDialogDefaults {
    val shape get() = androidx.compose.foundation.shape.RoundedCornerShape(TamixaDesignTokens.dialogRadius)
}

object TamixaGradients {
    /** Primary CTA: Figma warm orange gradient */
    val primaryButton = listOf(FigmaWarmOrange, Color(0xFFFF6B35))
    /** Splash / hero: Figma sky blue → soft purple */
    val splashBackground = listOf(FigmaSkyBlue, FigmaSoftPurple, Color(0xFF8B7FD4))
    /**
     * Onboarding: professional, powerful, impactful, entertaining.
     * Deep navy → rich indigo → royal violet → deep plum with subtle warmth.
     * Premium jewel tones that feel cinematic and memorable.
     */
    val onboardingBackground = listOf(
        Color(0xFF0a0a14),
        Color(0xFF12101e),
        Color(0xFF1a1628),
        Color(0xFF25203a),
        Color(0xFF2d2448),
        Color(0xFF2a2342),
        Color(0xFF1f182e)
    )
    /** Reward / accent: Terracotta → warm coral */
    val rewardButton = listOf(Terracotta, Color(0xFFD47A6F))
    /** Alias for screens that expect a dark background list */
    val lightBackgroundWithAccent: List<Color> get() = nightSkyBackground
    /** Storybook Dusk: warm charcoal gradient (no cold blue) */
    val nightSkyBackground = listOf(
        Color(0xFF0E0C0A),
        TamixaDarkBg,
        Color(0xFF1C1815)
    )
    val imageOverlay = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.3f),
        Color.Black.copy(alpha = 0.85f)
    )
    /** App background gradient — warm cream (Storybook Dusk) */
    val appBackground = listOf(
        Color(0xFFFDF8F5),
        Color(0xFFF5EDE4),
        Color(0xFFEDE4D8)
    )
    fun appBackgroundBrush() = Brush.verticalGradient(appBackground)
    /** Primary button gradient brush (Figma warm orange) */
    fun primaryButtonBrush() = Brush.linearGradient(primaryButton)

    /**
     * “Storybook playbook” shelf frame — terracotta → teal → mint edge (chunky kid-app energy, not Duolingo green).
     */
    fun storybookShelfFrameBrush(): Brush = Brush.linearGradient(
        colorStops = arrayOf(
            0f to Terracotta.copy(alpha = 0.98f),
            0.48f to DeepTeal.copy(alpha = 0.88f),
            1f to EduStoryMint.copy(alpha = 0.92f)
        ),
        start = Offset.Zero,
        end = Offset(1080f, 520f)
    )

    /**
     * Onboarding editorial cards — Learn / edu-story forward (teal spine energy, still warm).
     */
    fun onboardingEduStoryFrameBrush(): Brush = Brush.linearGradient(
        colorStops = arrayOf(
            0f to DeepTeal.copy(alpha = 0.96f),
            0.42f to Terracotta.copy(alpha = 0.82f),
            1f to EduStoryMint.copy(alpha = 0.9f)
        ),
        start = Offset.Zero,
        end = Offset(920f, 480f)
    )

    /** Splash: strong bottom wash so launch feels branded and alive immediately. */
    fun splashStorybookVignetteBrush(): Brush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            0.5f to Color.Transparent,
            0.78f to Terracotta.copy(alpha = 0.26f),
            1f to DeepTeal.copy(alpha = 0.32f)
        )
    )

    /** Onboarding: soft top atmosphere — wider fade, less “flat header band”. */
    fun onboardingTopAtmosphereBrush(): Brush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Terracotta.copy(alpha = 0.11f),
            0.28f to DeepTeal.copy(alpha = 0.06f),
            0.55f to Color.Transparent,
            1f to Color.Transparent
        ),
        startY = 0f,
        endY = 1400f
    )
    /** Splash gradient brush */
    fun splashBackgroundBrush() = Brush.verticalGradient(splashBackground)
    /** Reward / star gradient brush */
    val yellowOrangeButton = listOf(WarmAmber, TamixaOrange)
    fun yellowOrangeButtonBrush() = Brush.verticalGradient(yellowOrangeButton)
}

/**
 * Global card colors so text is always visible. Use these instead of ad-hoc containerColor
 * so contentColor is set and cards stay consistent across the app.
 */
object TamixaCardColors {
    @Composable
    fun surface() = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    @Composable
    fun primaryContainer() = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
    @Composable
    fun secondaryContainer() = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    )
    @Composable
    fun surfaceVariant() = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    @Composable
    fun errorContainer() = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    )
}

/**
 * Use for text on cards so it stays visible. Prefer these over TamixaColors.cream/lavenderGlow
 * inside cards, since those are for text on dark (screen) backgrounds only.
 */
object TamixaContentColors {
    @Composable
    fun cardPrimary() = MaterialTheme.colorScheme.onSurface
    @Composable
    fun cardSecondary() = MaterialTheme.colorScheme.onSurfaceVariant
    @Composable
    fun onPrimaryContainer() = MaterialTheme.colorScheme.onPrimaryContainer
    @Composable
    fun onSecondaryContainer() = MaterialTheme.colorScheme.onSecondaryContainer
    @Composable
    fun onErrorContainer() = MaterialTheme.colorScheme.onErrorContainer
}

/** Design system colors for components (admin/web aligned) */
object TamixaDesignColors {
    val blue = TamixaBlue
    val purple = TamixaPurple
    val yellow = TamixaYellow
    val accent = Terracotta
    val orange = TamixaOrange
    val pink = TamixaPink
    val indigo = TamixaIndigo
    val cream = Cream
    val lavenderGlow = LavenderGlow
    val softBlue = TamixaBlue
    val softGold = Terracotta
}

/**
 * Pastel Sky — the light kid-friendly design system (Home redesign, Phase 1). Lavender/sky background,
 * frosted white cards, violet primary, soft per-tile tints. New screens adopt these tokens as they are migrated.
 */
object TamixaPastel {
    // Sampled from the approved mock: saturated sky blue at the top, soft sky blue below, lavender corner.
    val skyTop = Color(0xFFB4D6FD)
    val skyMid = Color(0xFFD3E9FE)
    val skyBottom = Color(0xFFC7E4FE)
    val lavenderCorner = Color(0xFFEAD8FE)
    val cloud = Color(0xFFFFFFFF)

    /** Primary violet (buttons, links, selected tab). */
    val violet = Color(0xFF7C3AED)
    val violetDeep = Color(0xFF5B21B6)
    val violetSoft = Color(0xFFE9DDFF)

    /** Headline / body text on pastel surfaces. */
    val ink = Color(0xFF1E1B4B)
    val inkSoft = Color(0xFF4B4870)

    val cardFill = Color.White.copy(alpha = 0.78f)
    val cardBorder = Color.White.copy(alpha = 0.95f)
    val cardShadow = Color(0xFF6D5BD0).copy(alpha = 0.18f)

    /** Bottom nav: day = white bar + Tamixa blue bubble; night = black bar + lavender bubble. */
    val navBarDay = Color.White
    val navBubbleDay = Color(0xFF3B82F6)
    val navBarNight = Color(0xFF0E0E12)
    val navBubbleNight = Color(0xFFC4B5FD)

    val sunshine = Color(0xFFFFD43B)
    val sunshineDeep = Color(0xFFF5B400)

    /** Tile tints (Explore Categories / A–Z), top → bottom of each soft gradient. */
    val tintYellow = listOf(Color(0xFFFFF4D6), Color(0xFFFFE9B8))
    val tintPink = listOf(Color(0xFFFFE6F0), Color(0xFFFFD6E6))
    val tintLavender = listOf(Color(0xFFF0EBFF), Color(0xFFE3DAFF))
    val tintMint = listOf(Color(0xFFE3F8EF), Color(0xFFCDEFE1))
    val tintSky = listOf(Color(0xFFE5F1FF), Color(0xFFD3E6FF))
    val tintPeach = listOf(Color(0xFFFFEEE3), Color(0xFFFFE0CC))

    fun skyBrush(): Brush = Brush.verticalGradient(0f to skyTop, 0.18f to skyMid, 0.55f to Color(0xFFCCE6FD), 1f to skyBottom)
    fun violetButtonBrush(): Brush = Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), violet))
    fun challengeBrush(): Brush = Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF9F67FF), Color(0xFFB794FF)))
    fun sunshineBrush(): Brush = Brush.verticalGradient(listOf(sunshine, sunshineDeep))
}
