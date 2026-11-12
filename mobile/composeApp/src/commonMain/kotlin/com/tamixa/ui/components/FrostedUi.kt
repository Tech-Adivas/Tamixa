package com.tamixa.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.verticalBrush

/**
 * Theme-aware surfaces for the Rhymes and Puzzle game screens (historically a frosted-glass look on the night sky).
 * Every role reads [TamixaTheme], so the same call renders a frosted white card (Modern / Pastel Sky) or an ivory,
 * gold-rimmed card (Ancient). [star] and [scrim] are constants so they can be used inside draw lambdas.
 */
internal object FrostedUi {
    /** Text / icons on a frosted surface. */
    val text: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textPrimary
    val textSoft: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textSecondary
    /** Text drawn directly on the screen background (no card behind it). */
    val onBackground: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textOnBackground
    val onBackgroundSoft: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textOnBackgroundSoft
    val surface: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.cardFill
    val border: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.cardBorder
    val borderStrong: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.brand
    val accent: List<Color> @Composable @ReadOnlyComposable get() = TamixaTheme.colors.primaryButton
    /** Selected / "current" row behind [text] (e.g. the line being sung). */
    val highlight: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.brandSoft
    /** Highlighted words on a surface (e.g. a reward line). */
    val textHighlight: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textHighlight
    /** Stars, rewards and "matched" frames: warm amber (art colour, same in both themes). */
    val star = Color(0xFFFFC857)
    /** Empty star outline on a surface. */
    val starEmpty: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textSecondary.copy(alpha = 0.45f)
    /** Solid panel for dialogs / overlays on top of a dimmed screen. */
    val panel: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.cardFillStrong
    /** Dim layer behind dialogs / overlays. */
    val scrim = Color.Black.copy(alpha = 0.55f)
}

/** Themed card surface ([themedCard]); clickable when [onClick] is set. */
@Composable
internal fun FrostedSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .themedCard(shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}

/** Filter / choice chip using the theme's chip roles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FrostedChip(label: String, selected: Boolean, onClick: () -> Unit, compact: Boolean = false) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (TamixaTheme.isAncient) 1.5.dp else 1.dp, if (selected) c.chipSelectedBorder else c.chipBorder),
        modifier = Modifier
            .then(if (selected) Modifier.shadow(4.dp, shape, ambientColor = c.cardShadow, spotColor = c.cardShadow) else Modifier)
            .semantics { contentDescription = label },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) c.chipSelectedText else c.chipText,
            maxLines = 1,
            modifier = Modifier
                .background(if (selected) Brush.horizontalGradient(c.primaryButton) else Brush.linearGradient(listOf(c.chipFill, c.chipFill)))
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 6.dp else 9.dp),
        )
    }
}

/** Player control: [primary] = theme primary button, [active] = soft brand fill, others = secondary button. */
@Composable
internal fun FrostedControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    active: Boolean = false,
    enabled: Boolean = true,
    /** Small count in the top-right corner (e.g. hints left). */
    badge: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "press")
    val shape = RoundedCornerShape(20.dp)
    val c = TamixaTheme.colors
    val contentColor = when {
        primary -> c.primaryButtonText
        active -> c.textPrimary
        else -> c.secondaryButtonText
    }
    val borderColor = when {
        primary -> if (c.primaryButtonBorder == Color.Transparent) c.primaryButton.last() else c.primaryButtonBorder
        active -> c.brand
        else -> c.secondaryButtonBorder
    }
    @OptIn(ExperimentalMaterial3Api::class)
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (TamixaTheme.isAncient) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.5f)
            // Shadow only under the solid primary button: under translucent fills it shows through as dark patches.
            .then(if (primary) Modifier.shadow(8.dp, shape, ambientColor = c.cardShadow, spotColor = c.cardShadow) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = if (badge != null) "$label, $badge" else label
            },
    ) {
        Box {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    when {
                        primary -> if (TamixaTheme.isAncient) c.primaryButton.verticalBrush() else Brush.horizontalGradient(c.primaryButton)
                        active -> Brush.linearGradient(listOf(c.brandSoft, c.brandSoft))
                        else -> Brush.linearGradient(listOf(c.secondaryButtonFill, c.secondaryButtonFill))
                    },
                )
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(if (primary) 32.dp else 26.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = contentColor, maxLines = 1)
        }
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF3B2A05),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(FrostedUi.star, RoundedCornerShape(50))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        }
    }
}
