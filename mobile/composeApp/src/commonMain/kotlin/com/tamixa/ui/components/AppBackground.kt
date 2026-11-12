package com.tamixa.ui.components

import androidx.compose.runtime.Composable

/** Calls [action] when the app goes to the background (screen off, home button, another app), e.g. to pause a game clock. */
@Composable
expect fun OnAppBackground(action: () -> Unit)
