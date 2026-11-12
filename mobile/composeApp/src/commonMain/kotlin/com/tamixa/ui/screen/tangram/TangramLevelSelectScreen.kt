package com.tamixa.ui.screen.tangram

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.game.tangram.TangramDifficulty
import com.tamixa.game.tangram.TangramLevel
import com.tamixa.game.tangram.TangramLevels
import com.tamixa.game.tangram.TangramProgress
import com.tamixa.game.tangram.TangramProgressStore
import com.tamixa.ui.components.FrostedUi
import com.tamixa.ui.screen.puzzle.FrostedPill
import com.tamixa.ui.screen.puzzle.MascotBubble
import com.tamixa.ui.screen.puzzle.PuzzleProgressBar
import com.tamixa.ui.screen.puzzle.PuzzleScaffold
import com.tamixa.ui.screen.puzzle.StarRow
import com.tamixa.ui.strings.TangramStrings
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TamixaDesignTokens

internal fun TangramDifficulty.gradient(): List<Color> = when (this) {
    TangramDifficulty.Easy -> listOf(TamixaColors.deepTeal, TamixaColors.mintGreen)
    TangramDifficulty.Beginner -> listOf(TamixaColors.blue, TamixaColors.deepTeal)
    TangramDifficulty.Intermediate -> listOf(TamixaColors.purple, TamixaColors.blue)
    TangramDifficulty.Advanced -> listOf(TamixaColors.warmOrange, TamixaColors.terracotta)
    TangramDifficulty.Master -> listOf(TamixaColors.purple, TamixaColors.terracotta)
}

/** Level grid grouped by stage: locked / open / completed with stars; any completed level can be replayed. */
@Composable
fun TangramLevelSelectScreen(
    progressStore: TangramProgressStore,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
) {
    val progress by progressStore.progress.collectAsState()
    LaunchedEffect(Unit) { progressStore.load() }
    val levels = TangramLevels.all

    PuzzleScaffold(title = TangramStrings.title(), onBack = onBack) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 76.dp),
            contentPadding = PaddingValues(
                start = TamixaDesignTokens.screenPadding,
                end = TamixaDesignTokens.screenPadding,
                top = TamixaDesignTokens.smallSpacing,
                bottom = 32.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "summary") {
                Column {
                    MascotBubble(
                        title = TangramStrings.levelsIntro(),
                        body = TangramStrings.starsSummary(progress.totalStars, progress.completedCount, levels.size),
                    )
                    Spacer(Modifier.height(12.dp))
                    PuzzleProgressBar(progress.completedCount / levels.size.toFloat())
                }
            }
            TangramDifficulty.entries.forEach { stage ->
                val stageLevels = levels.filter { it.difficulty == stage }
                if (stageLevels.isEmpty()) return@forEach
                item(span = { GridItemSpan(maxLineSpan) }, key = "header-${stage.name}") {
                    Box(Modifier.padding(top = 10.dp)) {
                        FrostedPill("${TangramStrings.difficulty(stage)} · ${stageLevels.first().number}–${stageLevels.last().number}")
                    }
                }
                items(stageLevels, key = { it.number }) { level ->
                    LevelTile(level, progress, onClick = { onOpenLevel(level.number) })
                }
            }
        }
    }
}

/** Same look as the Categories tiles: translucent gradient, thin white border. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelTile(level: TangramLevel, progress: TangramProgress, onClick: () -> Unit) {
    val unlocked = progress.isUnlocked(level.number)
    val result = progress.resultFor(level.number)
    val isCurrent = unlocked && result == null
    val shape = RoundedCornerShape(20.dp)
    val label = buildString {
        append(TangramStrings.level(level.number))
        if (!unlocked) append(". ").append(TangramStrings.locked())
        result?.let { append(". ").append("${it.stars}/3 ⭐") }
    }
    Surface(
        onClick = onClick,
        enabled = unlocked,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            if (isCurrent || result != null) 2.dp else 1.dp,
            when {
                result != null -> FrostedUi.star.copy(alpha = 0.8f)
                isCurrent -> FrostedUi.borderStrong
                else -> FrostedUi.border
            },
        ),
        modifier = Modifier
            .aspectRatio(0.8f)
            .semantics { contentDescription = label }
            .then(if (unlocked) Modifier.shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f)) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (unlocked) Brush.linearGradient(level.difficulty.gradient().map { it.copy(alpha = 0.92f) })
                    else Brush.linearGradient(listOf(FrostedUi.surface, FrostedUi.surface)),
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${level.number}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) Color.White else FrostedUi.textSoft,
            )
            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                if (unlocked) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawLevelThumbnail(level, Rect(0f, 0f, size.width, size.height), Color.White)
                    }
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = TamixaTheme.colors.lockIcon, modifier = Modifier.size(24.dp))
                }
            }
            StarRow(earned = result?.stars ?: 0, size = 15.dp)
        }
    }
}
