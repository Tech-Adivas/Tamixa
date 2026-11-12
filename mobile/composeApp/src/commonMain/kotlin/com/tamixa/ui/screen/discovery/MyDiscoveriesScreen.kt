package com.tamixa.ui.screen.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.discovery.DiscoveryProfile
import com.tamixa.discovery.DoYouKnowRepository
import com.tamixa.discovery.resolve
import com.tamixa.ui.screen.activities.ActivitiesScreen
import com.tamixa.ui.screen.activities.PressableCard
import com.tamixa.ui.screen.activities.creationDateLabel
import com.tamixa.ui.strings.DoYouKnowStrings
import com.tamixa.ui.theme.TamixaTheme

/** "Things I've discovered": a calm visual grid that grows naturally — no counts to chase, no streaks. */
@Composable
fun MyDiscoveriesScreen(repository: DoYouKnowRepository, onBack: () -> Unit, onOpen: (String) -> Unit) {
    var profile by remember { mutableStateOf<DiscoveryProfile?>(null) }
    LaunchedEffect(Unit) { profile = repository.profile() }
    val save by repository.save.collectAsState()
    val lang = DoYouKnowStrings.lang
    ActivitiesScreen(title = "📚 ${DoYouKnowStrings.myDiscoveries()}", subtitle = DoYouKnowStrings.myDiscoveriesSubtitle(), onBack = onBack) {
        val p = profile ?: return@ActivitiesScreen
        val items = remember(save, p.id) { repository.myDiscoveries(p.id) }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("✨\n${DoYouKnowStrings.noDiscoveriesYet()}", style = MaterialTheme.typography.titleMedium, color = TamixaTheme.colors.textOnBackground, textAlign = TextAlign.Center)
            }
            return@ActivitiesScreen
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.first.discoveryId }) { (history, d) ->
                val title = d.title.resolve(lang)
                PressableCard(onClick = { onOpen(d.id) }, description = title) {
                    Column {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1.2f).background(Brush.linearGradient(listOf(Color(0xFFEFE7FF), Color(0xFFD9ECFF)))),
                            contentAlignment = Alignment.Center,
                        ) { Text(d.illustration.emoji, fontSize = 56.sp) }
                        Column(Modifier.padding(10.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = TamixaTheme.colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${d.category.emoji} ${DoYouKnowStrings.category(d.category)}", style = MaterialTheme.typography.labelMedium, color = TamixaTheme.colors.textSecondary, maxLines = 1)
                            history.firstViewedAt?.let {
                                Text(DoYouKnowStrings.seen(creationDateLabel(it)), style = MaterialTheme.typography.labelSmall, color = TamixaTheme.colors.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
