package com.tamixa.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tamixa.network.ShortContentResponseDto
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedSegmentedTabs
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaCardColors
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaContentColors
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaPastel
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.viewmodel.ShortContentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortContentScreen(
    shortContentViewModel: ShortContentViewModel,
    onBack: () -> Unit,
    languageCode: String = com.tamixa.util.TamixaConstants.DEFAULT_LANGUAGE,
    onNavigateToHome: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToShortContent: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    /** The Tamixa games (Memory Match, Tangram, Word Detective); shown as the first tab when provided. */
    gamesContent: (@Composable (Modifier) -> Unit)? = null,
    /** Daily Discovery (Fun & Learn → Today); shown as the first tab when provided. */
    todayContent: (@Composable (Modifier) -> Unit)? = null,
    todayLabel: String = "Today",
) {
    val items by shortContentViewModel.items.collectAsState()
    val types by shortContentViewModel.types.collectAsState()
    val loading by shortContentViewModel.loading.collectAsState()
    val error by shortContentViewModel.error.collectAsState()

    var selectedType by remember {
        mutableStateOf(if (todayContent != null) TODAY_TAB else if (gamesContent != null) GAMES_TAB else "RIDDLE")
    }
    val revealedIds = remember { mutableStateMapOf<Long, Boolean>() }

    LaunchedEffect(Unit) {
        if (todayContent == null) shortContentViewModel.loadTypes()
    }
    LaunchedEffect(types) {
        if (types.isNotEmpty() && selectedType != GAMES_TAB && selectedType != TODAY_TAB && selectedType !in types) {
            selectedType = types.first()
        }
    }
    LaunchedEffect(selectedType, languageCode) {
        if (selectedType != GAMES_TAB && selectedType != TODAY_TAB) shortContentViewModel.loadList(selectedType, languageCode)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                ThemedPageHeader(
                    title = Strings.funAndLearn(),
                    onBack = onBack,
                )
            },
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.FunAndLearn,
                    onHome = onNavigateToHome,
                    onLibrary = onNavigateToLibrary,
                    onFunAndLearn = onNavigateToShortContent,
                    onProfile = onNavigateToProfile
                )
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp)
                ) {
                    // With Daily Discovery, Fun & Learn is Today + Games only; the old list tabs are not shown.
                    val listTypes = if (todayContent != null) emptyList() else types
                    val tabs = listOfNotNull(TODAY_TAB.takeIf { todayContent != null }, GAMES_TAB.takeIf { gamesContent != null }) + listTypes
                    if (tabs.isNotEmpty()) {
                        val labels = tabs.map { type ->
                            when (type) {
                                TODAY_TAB -> todayLabel
                                GAMES_TAB -> com.tamixa.ui.strings.PuzzleStrings.gamesTab()
                                else -> Strings.shortContentTypeLabel(type)
                            }
                        }
                        if (tabs.size <= 3) {
                            ThemedSegmentedTabs(
                                tabs = labels,
                                selectedIndex = tabs.indexOf(selectedType).coerceAtLeast(0),
                                onSelect = { selectedType = tabs[it] },
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                tabs.forEachIndexed { i, type ->
                                    ThemedChip(labels[i], selected = type == selectedType, onClick = { selectedType = type })
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    when {
                        selectedType == TODAY_TAB && todayContent != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                todayContent(Modifier.padding(top = 8.dp))
                            }
                        }
                        selectedType == GAMES_TAB && gamesContent != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                gamesContent(Modifier.padding(top = 8.dp))
                            }
                        }
                        loading && items.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = TamixaColors.goldAccent)
                            }
                        }
                        error != null && items.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = error.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TamixaTheme.colors.textSecondary
                                )
                                Spacer(Modifier.height(16.dp))
                                TextButton(onClick = { shortContentViewModel.loadList(selectedType, languageCode) }) {
                                    Text(Strings.retry(), color = TamixaColors.goldAccent)
                                }
                            }
                        }
                        items.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = TamixaDesignTokens.screenPadding),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = Strings.noShortContentYet(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    ),
                                    color = TamixaTheme.colors.textPrimary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = Strings.noShortContentHint(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TamixaTheme.colors.textSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                        else -> {
                            @OptIn(ExperimentalMaterial3Api::class)
                            PullToRefreshBox(
                                isRefreshing = loading,
                                onRefresh = { shortContentViewModel.loadList(selectedType, languageCode) }
                            ) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = TamixaDesignTokens.screenPaddingBottomWithNav),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(items) { item ->
                                        ShortContentItemCard(
                                            item = item,
                                            isRevealed = revealedIds[item.id] == true,
                                            onTap = {
                                                if (item.answer != null) {
                                                    revealedIds[item.id] = !(revealedIds[item.id] ?: false)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Fun & Learn tab key for the games (not a short-content type from the server). */
private const val GAMES_TAB = "GAMES"

/** Fun & Learn tab key for Daily Discovery. */
private const val TODAY_TAB = "TODAY"

@Composable
private fun ShortContentItemCard(
    item: ShortContentResponseDto,
    isRevealed: Boolean,
    onTap: () -> Unit
) {
    val hasAnswer = item.answer != null && item.answer.isNotBlank()
    Card(
        onClick = { if (hasAnswer) onTap() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge),
        colors = TamixaCardColors.surface(),
        elevation = CardDefaults.cardElevation(defaultElevation = TamixaDesignTokens.cardElevation)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TamixaDesignTokens.cardContentPadding)
        ) {
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodyLarge,
                color = TamixaContentColors.cardPrimary()
            )
            if (hasAnswer) {
                if (isRevealed) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${Strings.answer()}: ${item.answer}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TamixaColors.goldAccent
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = Strings.tapToRevealAnswer(),
                        style = MaterialTheme.typography.labelMedium,
                        color = TamixaContentColors.cardSecondary()
                    )
                }
            }
        }
    }
}
