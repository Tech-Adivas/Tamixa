package com.tamixa.ui.screen.memory

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemoryLevel
import com.tamixa.game.memory.MemoryLevels
import com.tamixa.game.memory.MemoryMatchProgress
import com.tamixa.game.memory.MemoryProgressStore
import com.tamixa.ui.components.FrostedUi
import com.tamixa.ui.screen.puzzle.MascotBubble
import com.tamixa.ui.screen.puzzle.PuzzleProgressBar
import com.tamixa.ui.screen.puzzle.PuzzleScaffold
import com.tamixa.ui.screen.puzzle.StarRow
import com.tamixa.ui.strings.MemoryMatchStrings
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme

/** 20-level grid: locked / open / completed with stars. Completed levels can always be replayed. */
@Composable
fun MemoryLevelSelectScreen(
    progressStore: MemoryProgressStore,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
) {
    val progress by progressStore.progress.collectAsState()
    LaunchedEffect(Unit) { progressStore.loadProgress() }

    PuzzleScaffold(title = MemoryMatchStrings.title(), onBack = onBack) {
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
            item(span = { GridItemSpan(maxLineSpan) }, key = "summary") { ProgressSummary(progress) }
            items(MemoryLevels.all, key = { it.number }) { level ->
                LevelTile(level, progress, onClick = { onOpenLevel(level.number) })
            }
        }
    }
}

@Composable
private fun ProgressSummary(progress: MemoryMatchProgress) {
    val total = MemoryLevels.count
    Column(Modifier.padding(bottom = 4.dp)) {
        MascotBubble(
            title = MemoryMatchStrings.levelsCompleted(progress.completedCount, total),
            body = if (progress.completedCount >= total) MemoryMatchStrings.allDone(progress.totalStars)
            else MemoryMatchStrings.starsAndNext(progress.totalStars, progress.highestUnlocked),
        )
        Spacer(Modifier.height(12.dp))
        PuzzleProgressBar(progress.completedCount / total.toFloat())
    }
}

/** Same look as the Categories tiles: translucent gradient, thin white border, round icon badge. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelTile(level: MemoryLevel, progress: MemoryMatchProgress, onClick: () -> Unit) {
    val unlocked = progress.isUnlocked(level.number)
    val result = progress.resultFor(level.number)
    val isCurrent = unlocked && result == null
    val shape = RoundedCornerShape(20.dp)
    val label = buildString {
        append(MemoryMatchStrings.level(level.number)).append(", ").append(MemoryMatchStrings.theme(level.theme))
        if (!unlocked) append(". ").append(MemoryMatchStrings.locked())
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
                    if (unlocked) Brush.linearGradient(MemoryColors.stageGradient(level.stage).map { it.copy(alpha = 0.92f) })
                    else Brush.linearGradient(listOf(FrostedUi.surface, FrostedUi.surface)),
                )
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${level.number}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) Color.White else FrostedUi.textSoft,
            )
            Box(
                Modifier.size(40.dp).background(if (unlocked) Color.White.copy(alpha = 0.22f) else TamixaTheme.colors.lockBadge, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) {
                    Text(level.theme.icon.glyph, fontSize = 22.sp)
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = TamixaTheme.colors.lockIcon, modifier = Modifier.size(22.dp))
                }
            }
            StarRow(earned = result?.stars ?: 0, size = 15.dp)
        }
    }
}
