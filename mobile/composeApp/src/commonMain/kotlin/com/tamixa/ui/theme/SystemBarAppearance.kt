package com.tamixa.ui.theme

import androidx.compose.runtime.Composable

/**
 * Sets status / navigation bar icon contrast for the active theme. [lightIcons] = true for dark top areas
 * (Ancient emerald header, Modern night). Android only; iOS keeps its default appearance.
 */
@Composable
expect fun SystemBarAppearance(lightIcons: Boolean)
