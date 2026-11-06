package com.tamixa.ui.screen.puzzle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemoryLevels
import com.tamixa.game.memory.MemoryProgressStore
import com.tamixa.game.tangram.TangramLevels
import com.tamixa.game.tangram.TangramProgressStore
import com.tamixa.ui.components.platformIsLowEndDevice
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.MemoryMatchStrings
import com.tamixa.ui.strings.PuzzleStrings
import com.tamixa.ui.strings.TangramStrings
import kotlinx.coroutines.delay

/**
 * The Tamixa games (Memory Match, Tangram, Word Detective), shown in the Fun & Learn tab: one glowing glass card per
 * game. Levels, completed counts and stars come live from each game's progress store.
 */
@Composable
fun PuzzleGameCards(
    memoryProgressStore: MemoryProgressStore,
    tangramProgressStore: TangramProgressStore,
    wordDetectiveProgressStore: com.tamixa.game.worddetective.WordDetectiveProgressStore,
    kindoraProgressStore: com.tamixa.game.kindora.KindoraProgressStore,
    onOpenKindora: () -> Unit,
    abacusProgressStore: com.tamixa.game.abacus.AbacusProgressStore,
    onOpenAbacus: () -> Unit,
    onOpenMemoryMatch: () -> Unit,
    onOpenTangram: () -> Unit,
    onOpenWordDetective: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val memory by memoryProgressStore.progress.collectAsState()
    val tangram by tangramProgressStore.progress.collectAsState()
    val detective by wordDetectiveProgressStore.progress.collectAsState()
    val kindora by kindoraProgressStore.save.collectAsState()
    val abacus by abacusProgressStore.save.collectAsState()
    LaunchedEffect(Unit) {
        kindoraProgressStore.load()
        abacusProgressStore.load()
        memoryProgressStore.loadProgress()
        tangramProgressStore.load()
        wordDetectiveProgressStore.load()
    }
    val animate = !platformIsReduceMotionEnabled()

    Column(
        modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // Kindora: Bot's Better World — 5 worlds, 20 levels, 60 stars.
        PremiumGameCard(
            style = com.tamixa.ui.screen.kindora.KindoraPlayStyle.copy(
                glass = listOf(Color(0xFF22D3EE).copy(alpha = 0.26f), Color(0xFF8B5CF6).copy(alpha = 0.30f), Color(0xFF0B1033).copy(alpha = 0.6f)),
            ),
            title = "Kindora",
            subtitle = "Bot's Better World",
            description = "Help Pip the robot make the world wonderful across 5 worlds and 20 adventures.",
            levelCount = com.tamixa.game.kindora.KindoraCatalog.LEVEL_COUNT,
            completed = kindora.completedLevels,
            stars = kindora.totalStars,
            entranceDelayMs = 0,
            animate = animate,
            onPlay = onOpenKindora,
            illustration = { _, _, size ->
                com.tamixa.ui.screen.kindora.Pip(com.tamixa.ui.screen.kindora.PipMood.Happy, size, animate, cosmetics = kindora.cosmetics)
            },
        )
        // Abacus Speed Maths: a Soroban game, 4 operations x 5 levels, 60 stars.
        PremiumGameCard(
            style = com.tamixa.ui.screen.kindora.KindoraPlayStyle.copy(
                glass = listOf(Color(0xFFFF9F1C).copy(alpha = 0.26f), Color(0xFF2EC4B6).copy(alpha = 0.28f), Color(0xFF14213D).copy(alpha = 0.6f)),
            ),
            title = "Abacus Speed Maths",
            subtitle = "Think Fast. Move Beads. Master Maths!",
            description = "Learn the Soroban and solve every question by moving its beads: 20 levels and 4 game modes.",
            levelCount = com.tamixa.game.abacus.AbacusLevels.COUNT,
            completed = abacus.completedLevels,
            stars = abacus.totalStars,
            entranceDelayMs = 40,
            animate = animate,
            onPlay = onOpenAbacus,
            illustration = { _, _, size ->
                com.tamixa.ui.screen.abacus.SorobanBoard(
                    com.tamixa.game.abacus.Soroban.of(138, rods = 3), onChange = null, animate = false,
                    modifier = Modifier.width(size), height = size * 0.8f, showLabels = false,
                )
            },
        )
        PremiumGameCard(
            style = MemoryHubStyle,
            title = MemoryMatchStrings.title(),
            subtitle = MemoryMatchStrings.subtitle(),
            description = MemoryMatchStrings.description(),
            levelCount = MemoryLevels.count,
            completed = memory.completedCount,
            stars = memory.totalStars,
            entranceDelayMs = 80,
            animate = animate,
            onPlay = onOpenMemoryMatch,
            illustration = { float, pulse, size -> MemoryMatchHubArt(float, pulse, size) },
        )
        PremiumGameCard(
            style = TangramHubStyle,
            title = TangramStrings.title(),
            subtitle = PuzzleStrings.tangramSubtitle(),
            description = TangramStrings.levelsIntro(),
            levelCount = TangramLevels.count,
            completed = tangram.completedCount,
            stars = tangram.totalStars,
            entranceDelayMs = 220,
            animate = animate,
            onPlay = onOpenTangram,
            illustration = { float, pulse, size -> TangramHubArt(float, pulse, size) },
        )
        // Word Detective: 12 levels in each of 10 worlds, in English and in Tamil.
        val wdStrings = com.tamixa.ui.strings.WordDetectiveStrings(
            if (com.tamixa.ui.strings.Strings.languageCode == "ta") com.tamixa.game.worddetective.DetectiveLanguage.Tamil
            else com.tamixa.game.worddetective.DetectiveLanguage.English,
        )
        val wdLevels = com.tamixa.game.worddetective.WordDetectiveCatalog.categories.size *
            com.tamixa.game.worddetective.DetectiveLevels.COUNT * com.tamixa.game.worddetective.DetectiveLanguage.entries.size
        PremiumGameCard(
            style = WordDetectiveHubStyle,
            title = "Word Detective · சொல் வேட்டை",
            subtitle = wdStrings.tagline(),
            description = wdStrings.description(),
            levelCount = wdLevels,
            completed = detective.levels.values.sumOf { m -> m.count { it.value > 0 } },
            stars = detective.levels.values.sumOf { m -> m.values.sum() },
            entranceDelayMs = 360,
            animate = animate,
            onPlay = onOpenWordDetective,
            illustration = { float, pulse, size -> WordDetectiveHubArt(float, pulse, size) },
        )
    }
}

/**
 * Glass card with a breathing neon border, a floating 3D illustration on a glowing platform, stats,
 * a glowing progress bar and a glossy 3D Play button. Slides and fades in on first show.
 */
@Composable
private fun PremiumGameCard(
    style: HubCardStyle,
    title: String,
    subtitle: String,
    description: String,
    levelCount: Int,
    completed: Int,
    stars: Int,
    entranceDelayMs: Int,
    animate: Boolean,
    onPlay: () -> Unit,
    illustration: @Composable (float: androidx.compose.runtime.State<Float>, pulse: androidx.compose.runtime.State<Float>, size: Dp) -> Unit,
) {
    val entrance = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) {
            delay(entranceDelayMs.toLong())
            entrance.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    val pulse = rememberLoop(animate, durationMs = 2_200, reverse = true, still = 0.6f)
    val float = rememberLoop(animate, durationMs = 2_600, reverse = true)
    val corner = 30.dp
    val shape = RoundedCornerShape(corner)
    val fraction = if (levelCount == 0) 0f else completed / levelCount.toFloat()

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entrance.value
                translationY = (1f - entrance.value) * 48.dp.toPx()
            }
            .drawBehind { drawNeonBorder(style.glow, corner.toPx(), pulse.value) }
            .clip(shape)
            .background(Brush.linearGradient(style.glass))
            // Glass sheen across the top.
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.35f to Color.Transparent))
            .border(1.5.dp, Brush.linearGradient(listOf(style.glow, style.glow.copy(alpha = 0.35f), style.glow)), shape),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Very narrow phones: illustration above the text instead of beside it.
            val stacked = maxWidth < 330.dp
            val artSize = if (stacked) 150.dp else 132.dp
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                if (stacked) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { illustration(float, pulse, artSize) }
                    Spacer(Modifier.height(8.dp))
                    CardText(title, subtitle, description, style)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        illustration(float, pulse, artSize)
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f)) { CardText(title, subtitle, description, style) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatChip("🧩 ${PuzzleStrings.levelsCount(levelCount)}")
                    Spacer(Modifier.width(8.dp))
                    StatChip("⭐ $stars")
                    Spacer(Modifier.width(10.dp))
                    Text(
                        MemoryMatchStrings.levelsCompleted(completed, levelCount),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = HubPalette.textSoft,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                // Starts empty and fills as the card arrives, then follows live progress.
                GlowProgressBar(fraction * entrance.value, style.progress, style.glow)
                Spacer(Modifier.height(16.dp))
                Play3DButton(
                    label = PuzzleStrings.play(),
                    style = style,
                    onClick = onPlay,
                    contentDescription = "${PuzzleStrings.play()} $title. ${PuzzleStrings.levelsCount(levelCount)}. $completed/$levelCount",
                )
            }
        }
    }
}

@Composable
private fun CardText(title: String, subtitle: String, description: String, style: HubCardStyle) {
    Column {
        Text(
            title,
            style = TextStyle(
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(style.glow.copy(alpha = 0.6f), Offset(0f, 0f), 14f),
            ),
            color = HubPalette.text,
        )
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), color = style.accentText)
        Spacer(Modifier.height(6.dp))
        Text(description, style = TextStyle(fontSize = 14.sp, lineHeight = 19.sp), color = HubPalette.textSoft)
    }
}

@Composable
private fun StatChip(text: String) {
    Text(
        text,
        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
        color = HubPalette.text,
        maxLines = 1,
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
