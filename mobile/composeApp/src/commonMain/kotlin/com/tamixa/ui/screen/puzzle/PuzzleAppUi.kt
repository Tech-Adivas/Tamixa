package com.tamixa.ui.screen.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.FrostedSurface
import com.tamixa.ui.components.FrostedUi
import com.tamixa.ui.components.TamixaMascot
import com.tamixa.ui.components.TamixaScreenTopBar

/**
 * Puzzle screens use the app's own chrome: transparent [TamixaScreenTopBar] with a back arrow over the
 * starry [AppScreenBackground], exactly like the Categories and Rhymes screens.
 */
@Composable
internal fun PuzzleScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TamixaScreenTopBar(title = title, onBack = onBack, useTransparentBackground = true, actions = actions) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            content()
        }
    }
}

/** Small frosted label (level number, stats). */
@Composable
internal fun FrostedPill(text: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = FrostedUi.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(if (strong) FrostedUi.highlight else FrostedUi.surface, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/** Tamixa mascot with a frosted speech bubble (title + one line). */
@Composable
internal fun MascotBubble(title: String, body: String, modifier: Modifier = Modifier, mascotSize: Dp = 64.dp, highlightBody: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        // mascotSize = 0.dp shows the bubble alone (e.g. when a big mascot is drawn separately).
        if (mascotSize > 0.dp) {
            TamixaMascot(size = mascotSize)
            Spacer(Modifier.size(10.dp))
        }
        FrostedSurface(Modifier.weight(1f), corner = 18.dp) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = FrostedUi.text,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (highlightBody) FontWeight.Bold else FontWeight.Normal),
                    color = if (highlightBody) FrostedUi.star else FrostedUi.textSoft,
                )
            }
        }
    }
}

/** Thin progress bar in the app's colours. */
@Composable
internal fun PuzzleProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        color = FrostedUi.star,
        trackColor = FrostedUi.surface,
        modifier = modifier.fillMaxWidth().height(8.dp),
    )
}

@Composable
internal fun StarRow(earned: Int, size: Dp = 16.dp, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(3) { i ->
            Icon(
                if (i < earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (i < earned) FrostedUi.star else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(size),
            )
        }
    }
}

/** Dims the screen, swallows taps, and shows [content] in a solid app panel (pause menu, celebration). */
@Composable
internal fun PuzzleOverlay(
    background: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(FrostedUi.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        background()
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = FrostedUi.panel,
            border = BorderStroke(1.dp, FrostedUi.borderStrong),
            shadowElevation = 12.dp,
            modifier = Modifier.padding(24.dp).widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                // Scrolls on small phones so no button is ever cut off.
                Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}
