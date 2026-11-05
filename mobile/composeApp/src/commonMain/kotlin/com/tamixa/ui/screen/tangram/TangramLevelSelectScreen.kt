package com.tamixa.ui.screen.tangram

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.tamixa.ui.strings.TangramStrings
import com.tamixa.ui.theme.TamixaColors

internal fun TangramDifficulty.gradient(): List<Color> = when (this) {
    TangramDifficulty.Easy -> listOf(TamixaColors.mintGreen, TamixaColors.deepTeal)
    TangramDifficulty.Beginner -> listOf(TamixaColors.skyBlue, TamixaColors.blue)
    TangramDifficulty.Intermediate -> listOf(TamixaColors.softPurple, TamixaColors.purple)
    TangramDifficulty.Advanced -> listOf(TamixaColors.warmOrange, TamixaColors.terracotta)
    TangramDifficulty.Master -> listOf(TamixaColors.pink, TamixaColors.indigo)
}

/** Level grid grouped by stage: locked / open / completed with stars; any completed level can be replayed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TangramLevelSelectScreen(
    progressStore: TangramProgressStore,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
) {
    val progress by progressStore.progress.collectAsState()
    LaunchedEffect(Unit) { progressStore.load() }
    val levels = TangramLevels.all

    Box(Modifier.fillMaxSize()) {
        StorybookBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) { StorybookBackButton(onBack, contentDescription = "Back") }
                WoodenSignTitle(TangramStrings.title(), Modifier.align(Alignment.Center))
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 74.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WizardFox(Modifier.size(76.dp))
                        SpeechBubble(
                            title = TangramStrings.levelsIntro(),
                            body = TangramStrings.starsSummary(progress.totalStars, progress.completedCount, levels.size),
                            highlightBody = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                TangramDifficulty.entries.forEach { stage ->
                    val stageLevels = levels.filter { it.difficulty == stage }
                    if (stageLevels.isEmpty()) return@forEach
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header-${stage.name}") {
                        Box(Modifier.padding(top = 10.dp)) {
                            CreamPill("${TangramStrings.difficulty(stage)} · ${stageLevels.first().number}–${stageLevels.last().number}")
                        }
                    }
                    items(stageLevels, key = { it.number }) { level ->
                        LevelTile(level, progress, onClick = { onOpenLevel(level.number) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelTile(level: TangramLevel, progress: TangramProgress, onClick: () -> Unit) {
    val unlocked = progress.isUnlocked(level.number)
    val result = progress.resultFor(level.number)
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
        border = BorderStroke(if (result != null) 3.dp else 2.dp, if (result != null) StorybookColors.gold else Color.White.copy(alpha = 0.7f)),
        shadowElevation = if (unlocked) 6.dp else 0.dp,
        modifier = Modifier.aspectRatio(0.82f).semantics { contentDescription = label },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (unlocked) Brush.linearGradient(level.difficulty.gradient())
                    else Brush.linearGradient(listOf(Color(0xFFD9D2E6), Color(0xFFB9AECB))),
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${level.number}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )
            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                if (unlocked) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawLevelThumbnail(level, Rect(0f, 0f, size.width, size.height), Color.White)
                    }
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(3) { i ->
                    val earned = result != null && i < result.stars
                    Icon(
                        if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = if (earned) StorybookColors.goldLight else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
