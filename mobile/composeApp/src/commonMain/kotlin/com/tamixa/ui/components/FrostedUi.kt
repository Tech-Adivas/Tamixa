package com.tamixa.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import com.tamixa.ui.theme.TamixaColors

/**
 * Frosted look of the Stories library: translucent white surfaces with thin borders on the starry background,
 * teal → terracotta for primary / selected. Shared by Rhymes and the Puzzle games.
 */
internal object FrostedUi {
    val text = Color.White
    val textSoft = TamixaColors.cream.copy(alpha = 0.82f)
    val surface = Color.White.copy(alpha = 0.10f)
    val border = Color.White.copy(alpha = 0.22f)
    val borderStrong = Color.White.copy(alpha = 0.38f)
    val accent = listOf(TamixaColors.deepTeal.copy(alpha = 0.92f), TamixaColors.terracotta.copy(alpha = 0.85f))
    val highlight = TamixaColors.terracotta.copy(alpha = 0.38f)
    /** Stars, rewards and "matched" frames — warm amber that reads well on the dark starfield. */
    val star = Color(0xFFFFC857)
    /** Solid panel for dialogs / overlays on top of a dimmed screen (frosted would be too faint there). */
    val panel = TamixaColors.nightSkySurface
    /** Dim layer behind dialogs / overlays. */
    val scrim = Color.Black.copy(alpha = 0.55f)
}

/** Frosted card (white 10 % + thin white border), like the library's banners. */
@Composable
internal fun FrostedSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    if (onClick != null) {
        @OptIn(ExperimentalMaterial3Api::class)
        Surface(onClick = onClick, shape = shape, color = FrostedUi.surface, border = BorderStroke(1.dp, FrostedUi.border), modifier = modifier) {
            Box(content = content)
        }
    } else {
        Surface(shape = shape, color = FrostedUi.surface, border = BorderStroke(1.dp, FrostedUi.border), modifier = modifier) {
            Box(content = content)
        }
    }
}

/** Filter / choice chip in the library's segment style. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FrostedChip(label: String, selected: Boolean, onClick: () -> Unit, compact: Boolean = false) {
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (selected) FrostedUi.borderStrong else FrostedUi.border),
        modifier = Modifier
            .then(if (selected) Modifier.shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.2f)) else Modifier)
            .semantics { contentDescription = label },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) Color.White else FrostedUi.textSoft,
            maxLines = 1,
            modifier = Modifier
                .background(if (selected) Brush.horizontalGradient(FrostedUi.accent) else Brush.linearGradient(listOf(FrostedUi.surface, FrostedUi.surface)))
                .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = if (compact) 6.dp else 9.dp),
        )
    }
}

/** Player control: [primary] uses the teal → terracotta gradient, others are frosted. */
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
    @OptIn(ExperimentalMaterial3Api::class)
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (primary || active) FrostedUi.borderStrong else FrostedUi.border),
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.5f)
            // Shadow only under the solid primary button: under translucent fills it shows through as dark patches.
            .then(if (primary) Modifier.shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f)) else Modifier)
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
                        primary -> Brush.horizontalGradient(FrostedUi.accent)
                        active -> Brush.horizontalGradient(listOf(TamixaColors.terracotta.copy(alpha = 0.45f), TamixaColors.terracotta.copy(alpha = 0.3f)))
                        else -> Brush.linearGradient(listOf(FrostedUi.surface, FrostedUi.surface))
                    },
                )
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (primary) 32.dp else 26.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
        }
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TamixaColors.nightSkyBg,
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
