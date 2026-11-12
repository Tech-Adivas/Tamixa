package com.tamixa.ui.screen.rhyme

import com.tamixa.ui.components.FrostedChip
import com.tamixa.ui.components.FrostedControlButton
import com.tamixa.ui.components.FrostedSurface
import com.tamixa.ui.components.FrostedUi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.RhymeSummary
import com.tamixa.network.ApiConfig
import com.tamixa.network.RhymeApi
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.RhymeStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TamixaDesignTokens

/** Categories → Rhymes: searchable, filterable grid of published rhymes (all content from the server). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RhymesLibraryScreen(
    rhymeApi: RhymeApi,
    apiBaseUrl: String,
    preferredLanguage: String,
    onBack: () -> Unit,
    /** "Just listen": the narration player (unchanged). */
    onOpenRhyme: (Long) -> Unit,
    /** Tapping a rhyme starts its Rhymes Catcher sing-along game. */
    onPlayRhyme: (Long) -> Unit,
    onOpenCatcher: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    var rhymes by remember { mutableStateOf<List<RhymeSummary>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reload) {
        failed = false
        rhymes = runCatching { rhymeApi.list() }
            .onFailure { println("Rhymes: list failed (${it::class.simpleName})") }
            .getOrNull()
            // Rhymes in the app language first; the rest stay available.
            ?.sortedBy { if (it.language == preferredLanguage) 0 else 1 }
        failed = rhymes == null
    }

    val all = rhymes.orEmpty()
    val categories = all.map { it.category }.distinct()
    val shown = all.filter { r ->
        (category == null || r.category == category) &&
            (query.isBlank() || r.title.contains(query.trim(), ignoreCase = true))
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TamixaScreenTopBar(title = RhymeStrings.title(), onBack = onBack, useTransparentBackground = true) },
        bottomBar = {
            TamixaBottomBar(
                selectedTab = TamixaTab.Library,
                onHome = onNavigateToHome,
                onLibrary = onNavigateToLibrary,
                onFunAndLearn = onNavigateToShortContent,
                onProfile = onNavigateToProfile,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(
                    start = TamixaDesignTokens.screenPadding,
                    end = TamixaDesignTokens.screenPadding,
                    top = TamixaDesignTokens.smallSpacing,
                    bottom = 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(
                            RhymeStrings.intro(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
                            color = FrostedUi.onBackground,
                        )
                        Text(RhymeStrings.spokenNote(), style = MaterialTheme.typography.bodySmall, color = FrostedUi.onBackgroundSoft)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }, key = "catcher") {
                    com.tamixa.ui.screen.rhyme.catcher.RhymesCatcherBanner(onOpenCatcher)
                }
                item(span = { GridItemSpan(maxLineSpan) }) { SearchField(query) { query = it } }
                if (categories.size > 1) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { FrostedChip(RhymeStrings.all(), category == null, { category = null }) }
                            items(categories) { c -> FrostedChip(RhymeStrings.category(c), category == c, { category = c }) }
                        }
                    }
                }
                when {
                    rhymes == null && !failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TamixaTheme.colors.brand)
                        }
                    }
                    failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        FrostedSurface(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(RhymeStrings.loadFailed(), color = FrostedUi.text, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(10.dp))
                                FrostedControlButton(
                                    Icons.Filled.Refresh, RhymeStrings.retry(), onClick = { reload++ },
                                    modifier = Modifier.fillMaxWidth(0.6f), primary = true,
                                )
                            }
                        }
                    }
                    shown.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        FrostedSurface(Modifier.fillMaxWidth()) {
                            Text(RhymeStrings.empty(), color = FrostedUi.textSoft, modifier = Modifier.padding(16.dp))
                        }
                    }
                    else -> items(shown, key = { it.id }) { r ->
                        RhymeCard(r, ApiConfig.resolveCoverUrl(apiBaseUrl, r.coverImageUrl), onPlay = { onPlayRhyme(r.id) }, onListen = { onOpenRhyme(r.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    FrostedSurface(Modifier.fillMaxWidth(), corner = 16.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = FrostedUi.textSoft)
            Spacer(Modifier.size(8.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(RhymeStrings.searchHint(), color = FrostedUi.textSoft.copy(alpha = 0.6f))
                BasicTextField(
                    value = value,
                    onValueChange = { onChange(it.take(60)) },
                    singleLine = true,
                    textStyle = TextStyle(color = FrostedUi.text, fontSize = 16.sp),
                    cursorBrush = SolidColor(TamixaTheme.colors.brand),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = RhymeStrings.searchHint() },
                )
            }
        }
    }
}

@Composable
private fun RhymeCard(rhyme: RhymeSummary, coverUrl: String?, onPlay: () -> Unit, onListen: () -> Unit) {
    FrostedSurface(
        Modifier.fillMaxWidth().semantics { contentDescription = "${rhyme.title}. ${com.tamixa.ui.strings.RhymeCatcherStrings.title()}" },
        corner = 22.dp,
        onClick = onPlay,
    ) {
        Column {
            RhymeArt(
                rhyme.category,
                coverUrl,
                Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(topStart = 21.dp, topEnd = 21.dp)),
            )
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    rhyme.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = FrostedUi.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    rhyme.firstLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = FrostedUi.textSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${RhymeStrings.category(rhyme.category)} · ${RhymeStrings.ages(rhyme.ageMin, rhyme.ageMax)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TamixaTheme.colors.chipText,
                    maxLines = 1,
                    modifier = Modifier
                        .background(TamixaTheme.colors.chipFill, RoundedCornerShape(50))
                        .border(1.dp, TamixaTheme.colors.chipBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
                Spacer(Modifier.height(8.dp))
                // The card plays the sing-along game; this keeps plain listening one tap away.
                Text(
                    "🎧 ${com.tamixa.ui.strings.RhymeCatcherStrings.justListen()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TamixaTheme.colors.secondaryButtonText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onListen)
                        .background(TamixaTheme.colors.secondaryButtonFill, RoundedCornerShape(50))
                        .border(1.dp, TamixaTheme.colors.secondaryButtonBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .semantics { contentDescription = "${com.tamixa.ui.strings.RhymeCatcherStrings.justListen()} ${rhyme.title}" },
                )
            }
        }
    }
}
