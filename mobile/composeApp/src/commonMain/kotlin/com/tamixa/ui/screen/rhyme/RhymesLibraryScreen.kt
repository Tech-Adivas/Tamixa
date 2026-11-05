package com.tamixa.ui.screen.rhyme

import androidx.compose.foundation.background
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
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaDesignTokens

/** Categories → Rhymes: searchable, filterable grid of published rhymes (all content from the server). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RhymesLibraryScreen(
    rhymeApi: RhymeApi,
    apiBaseUrl: String,
    preferredLanguage: String,
    onBack: () -> Unit,
    onOpenRhyme: (Long) -> Unit,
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
                            color = TamixaColors.cream,
                        )
                        Text(RhymeStrings.spokenNote(), style = MaterialTheme.typography.bodySmall, color = RhymeUi.textSoft)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) { SearchField(query) { query = it } }
                if (categories.size > 1) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { RhymeChip(RhymeStrings.all(), category == null, { category = null }) }
                            items(categories) { c -> RhymeChip(RhymeStrings.category(c), category == c, { category = c }) }
                        }
                    }
                }
                when {
                    rhymes == null && !failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TamixaColors.terracotta)
                        }
                    }
                    failed -> item(span = { GridItemSpan(maxLineSpan) }) {
                        RhymeSurface(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(RhymeStrings.loadFailed(), color = RhymeUi.text, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(10.dp))
                                RhymeControlButton(
                                    Icons.Filled.Refresh, RhymeStrings.retry(), onClick = { reload++ },
                                    modifier = Modifier.fillMaxWidth(0.6f), primary = true,
                                )
                            }
                        }
                    }
                    shown.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        RhymeSurface(Modifier.fillMaxWidth()) {
                            Text(RhymeStrings.empty(), color = RhymeUi.textSoft, modifier = Modifier.padding(16.dp))
                        }
                    }
                    else -> items(shown, key = { it.id }) { r ->
                        RhymeCard(r, ApiConfig.resolveCoverUrl(apiBaseUrl, r.coverImageUrl)) { onOpenRhyme(r.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    RhymeSurface(Modifier.fillMaxWidth(), corner = 16.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = RhymeUi.textSoft)
            Spacer(Modifier.size(8.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(RhymeStrings.searchHint(), color = RhymeUi.textSoft.copy(alpha = 0.6f))
                BasicTextField(
                    value = value,
                    onValueChange = { onChange(it.take(60)) },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(TamixaColors.cream),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = RhymeStrings.searchHint() },
                )
            }
        }
    }
}

@Composable
private fun RhymeCard(rhyme: RhymeSummary, coverUrl: String?, onClick: () -> Unit) {
    RhymeSurface(
        Modifier.fillMaxWidth().semantics { contentDescription = rhyme.title },
        corner = 22.dp,
        onClick = onClick,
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
                    color = RhymeUi.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    rhyme.firstLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = RhymeUi.textSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "${RhymeStrings.category(rhyme.category)} · ${RhymeStrings.ages(rhyme.ageMin, rhyme.ageMax)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .border(1.dp, RhymeUi.border, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}
