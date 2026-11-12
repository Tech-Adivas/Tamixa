package com.tamixa.ui.screen.puzzle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.strings.HomeStrings

/** Home → Explore Educational Games → See all: every Tamixa game on the Pastel Sky background. */
@Composable
fun AllGamesScreen(
    onBack: () -> Unit,
    gamesContent: @Composable (Modifier) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Column(Modifier.fillMaxSize()) {
            ThemedPageHeader(title = HomeStrings.allGames(), onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                gamesContent(Modifier.padding(top = 8.dp))
            }
        }
    }
}
