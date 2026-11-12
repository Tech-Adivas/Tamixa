package com.tamixa.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamixa.network.ChildVocabularyDto
import com.tamixa.network.VocabularyProgressDto
import com.tamixa.network.VocabularyWordDto
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.ThemedProgressBar
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.*

private val masteryColors = @Composable { level: Int ->
    when (level) {
        3 -> TamixaTheme.colors.textHighlight
        2 -> androidx.compose.ui.graphics.Color(0xFF2E7D32)
        1 -> androidx.compose.ui.graphics.Color(0xFF1565C0)
        else -> TamixaTheme.colors.textSecondary
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    progress: VocabularyProgressDto?,
    learnedWords: List<ChildVocabularyDto>,
    suggestions: List<VocabularyWordDto>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onMarkLearned: (wordId: Long) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.vocabularyTitle(),
                onBack = onBack,
                useTransparentBackground = true
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TamixaTheme.colors.textOnBackground)
                }
                error != null -> Column(
                    Modifier.fillMaxSize().padding(TamixaDesignTokens.screenPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TamixaTheme.colors.textOnBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onRetry) { Text(Strings.retry(), color = TamixaTheme.colors.link) }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(TamixaDesignTokens.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.cardSpacing),
                    contentPadding = PaddingValues(bottom = TamixaDesignTokens.screenPaddingBottomWithNav)
                ) {
                    // Progress card
                    progress?.let { p ->
                        item {
                            Box(modifier = Modifier.fillMaxWidth().themedCard()) {
                                Column(Modifier.padding(TamixaDesignTokens.cardContentPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(Strings.vocabularyProgress(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TamixaTheme.colors.textPrimary)
                                    ThemedProgressBar(progress = p.progressPercentage / 100f)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(Strings.vocabularyWordsLearned(p.wordsLearned), style = MaterialTheme.typography.bodySmall, color = TamixaTheme.colors.textSecondary)
                                        Text(Strings.vocabularyWordsMastered(p.wordsMastered), style = MaterialTheme.typography.bodySmall, color = TamixaTheme.colors.textHighlight)
                                    }
                                }
                            }
                        }
                    }

                    // Learned words
                    if (learnedWords.isNotEmpty()) {
                        item {
                            Text(Strings.vocabularyMyWords(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TamixaTheme.colors.textOnBackground)
                        }
                        items(learnedWords) { cv ->
                            Box(modifier = Modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaDesignTokens.cardRadiusMedium))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(TamixaDesignTokens.cardContentPadding),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(cv.word, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = TamixaTheme.colors.textPrimary)
                                        Text(cv.definition, style = MaterialTheme.typography.bodySmall, color = TamixaTheme.colors.textSecondary, maxLines = 2)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = masteryColors(cv.masteryLevel).copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = Strings.vocabularyMasteryLabel(cv.masteryLevel),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = masteryColors(cv.masteryLevel)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Suggestions
                    if (suggestions.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(Strings.vocabularySuggestedWords(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TamixaTheme.colors.textOnBackground)
                        }
                        items(suggestions) { word ->
                            Box(modifier = Modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaDesignTokens.cardRadiusMedium))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(TamixaDesignTokens.cardContentPadding),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(word.word, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = TamixaTheme.colors.textPrimary)
                                        Text(word.definition, style = MaterialTheme.typography.bodySmall, color = TamixaTheme.colors.textSecondary, maxLines = 2)
                                    }
                                    TextButton(onClick = { onMarkLearned(word.id) }) {
                                        Text(Strings.vocabularyLearnAction(), color = TamixaTheme.colors.brand, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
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
