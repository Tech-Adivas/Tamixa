package com.tamixa.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable

/**
 * Common app bar for the older screens. Renders the themed page header so every screen matches the selected theme:
 * Modern = round back button + bold title on the sky; Ancient = compact emerald strip with the gold wordmark.
 * [useTransparentBackground] is kept for source compatibility (both themes draw the header over the screen art).
 */
@Composable
fun TamixaScreenTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") useTransparentBackground: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    ThemedPageHeader(
        title = title,
        onBack = onClose ?: onBack,
        heritageStyle = HeritageHeaderStyle.Strip,
        closeIcon = onClose != null,
        actions = actions,
    )
}
