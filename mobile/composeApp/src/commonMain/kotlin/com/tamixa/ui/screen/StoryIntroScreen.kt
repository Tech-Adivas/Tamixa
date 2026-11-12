package com.tamixa.ui.screen

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaDesignTokens

/**
 * Character story (point of view / "Play the story"), before it starts, in two steps:
 * 1. the story: cover, title and summary, then "Next";
 * 2. character select ([CharacterSelectStage]): a game lobby, one character at a time on a lit stage; swipe, arrows or
 *    the roster for the next, drag to spin it round; the character on the stage is the one chosen. Then play as that
 *    character ([onPlay]) or as yourself ([onPlayAsMe]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryIntroScreen(
    story: Story,
    summary: String?,
    characters: List<StoryCharacter>,
    apiBaseUrl: String?,
    onPlay: (characterId: String) -> Unit,
    onBack: () -> Unit,
    /** "Play the story": endings found so far (e.g. "Endings found 2/5"); null hides it. */
    progressLine: String? = null,
    /** "Play the story": forget the remembered choices and endings; null hides the button. */
    onStartFresh: (() -> Unit)? = null,
    /** "Play as me" for the selected character (the child's picture drawn as them); null hides the button. */
    onPlayAsMe: ((characterId: String) -> Unit)? = null,
) {
    var selectedId by rememberSaveable(story.id) { mutableStateOf<String?>(null) }
    val selected = characters.firstOrNull { it.id == selectedId }
    /** 0 = the story, 1 = character select. */
    var step by rememberSaveable(story.id) { mutableIntStateOf(0) }
    var shownIndex by rememberSaveable(story.id) { mutableIntStateOf(0) }
    val onCharacterSelect = step == 1
    // Back from character select returns to the story first.
    if (onCharacterSelect) com.tamixa.platform.PlatformBackHandler { step = 0 }

    // Background behind the whole screen (incl. the start button), so the button never sits on a light strip.
    Box(modifier = Modifier.fillMaxSize()) {
    AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
    // Character select: the screen dims into a game lobby, the character under a spotlight.
    androidx.compose.animation.AnimatedVisibility(
        visible = onCharacterSelect,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut(),
    ) { CharacterSelectBackdrop() }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = story.title ?: story.theme,
                onBack = if (onCharacterSelect) ({ step = 0 }) else onBack,
                useTransparentBackground = true,
            )
        },
        bottomBar = {
            Column(modifier = Modifier.padding(horizontal = TamixaDesignTokens.screenPadding)) {
                if (!onCharacterSelect) {
                    PrimaryButton(
                        text = Strings.storyIntroNext(),
                        enabled = characters.isNotEmpty(),
                        trailingArrow = true,
                        onClick = { step = 1 },
                    )
                } else {
                    PrimaryButton(
                        text = selected?.let { Strings.storyIntroPlayAs(it.name) } ?: Strings.storyIntroPickCharacterFirst(),
                        enabled = selected != null,
                        leadingPlay = selected != null,
                        onClick = { selected?.let { onPlay(it.id) } },
                    )
                    // Or the child plays as themselves: their picture drawn as the chosen character.
                    if (onPlayAsMe != null && selected != null) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { onPlayAsMe(selected.id) },
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(2.dp, TamixaColors.warmOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .heightIn(min = 52.dp),
                        ) {
                            Text(
                                text = Strings.playAsMe(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!onCharacterSelect) {
                StoryStep(
                    story = story,
                    summary = summary,
                    apiBaseUrl = apiBaseUrl,
                    progressLine = progressLine,
                    onStartFresh = onStartFresh,
                )
            } else {
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Strings.storyIntroChooseCharacter(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = TamixaColors.cream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TamixaDesignTokens.screenPadding, vertical = 8.dp),
                    )
                    CharacterSelectStage(
                        characters = characters,
                        index = shownIndex,
                        onIndexChange = { shownIndex = it },
                        selectedId = selectedId,
                        onSelect = { selectedId = it },
                        apiBaseUrl = apiBaseUrl,
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
    }
}

/** Step 1: the story itself — cover, summary and (Play the story) how many endings were found. */
@Composable
private fun StoryStep(
    story: Story,
    summary: String?,
    apiBaseUrl: String?,
    progressLine: String?,
    onStartFresh: (() -> Unit)?,
) {
    // Fits on one screen, whatever the summary length: the cover shrinks to the space left, and the summary text
    // gets at most ~40% of the height (font steps down to fit; very long text scrolls inside its own area).
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val summaryMaxHeight = maxHeight * 0.4f
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = TamixaDesignTokens.screenPadding, vertical = TamixaDesignTokens.smallSpacing),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val text = summary?.trim()?.takeIf { it.isNotBlank() }
            GlowingSummaryBox(modifier = Modifier.weight(1f, fill = false)) {
                    // The cover sits inside the box, above the summary: 4:3 at full width, smaller when space is short.
                    StoryCoverImage(
                        story = story,
                        apiBaseUrl = apiBaseUrl,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
                    )
                    // Below the cover, left-aligned: story title, then "Story summary" and the summary text.
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).padding(top = 4.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = story.title?.takeIf { it.isNotBlank() } ?: story.theme,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 30.sp,
                            ),
                            color = TamixaColors.cream,
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        text?.let {
                            Text(
                                text = Strings.storyIntroAboutStory(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TamixaColors.warmOrange,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            FittedSummaryText(text = it, maxHeight = summaryMaxHeight)
                        }
                    }
                    progressLine?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TamixaColors.warmOrange,
                            textAlign = TextAlign.Center,
                        )
                    }
                    onStartFresh?.let { reset ->
                        androidx.compose.material3.TextButton(onClick = reset) {
                            Text(Strings.playStartFresh(), color = TamixaColors.cream)
                        }
                    }
            }
        }
    }
}

/**
 * Summary text that fits in [maxHeight]: starts at 16sp and steps down to 13sp until it fits. Text still too long
 * at 13sp scrolls inside the area, so nothing is cut off. Hidden until the size is settled (no visible jumping).
 */
@Composable
private fun FittedSummaryText(text: String, maxHeight: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    var fontSize by androidx.compose.runtime.remember(text, maxHeight) { mutableStateOf(SUMMARY_MAX_SP) }
    var settled by androidx.compose.runtime.remember(text, maxHeight) { mutableStateOf(false) }
    val scrollable = settled && fontSize <= SUMMARY_MIN_SP
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.55f).sp,
            // Normal flowing text: each line filled before wrapping, even word spacing.
            lineBreak = androidx.compose.ui.text.style.LineBreak.Simple,
        ),
        color = TamixaColors.cream.copy(alpha = 0.92f),
        textAlign = TextAlign.Start,
        onTextLayout = { result ->
            if (settled) return@Text
            if (result.didOverflowHeight && fontSize > SUMMARY_MIN_SP) fontSize -= 1f else settled = true
        },
        modifier = modifier
            .heightIn(max = maxHeight)
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .drawWithContent { if (settled) drawContent() },
    )
}

private const val SUMMARY_MAX_SP = 16f
private const val SUMMARY_MIN_SP = 13f

/** The story summary in a softly pulsing, glowing box (warm orange to purple border and halo). */
@Composable
private fun GlowingSummaryBox(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "summaryGlow")
    val glow by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1800),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "glow",
    )
    val shape = RoundedCornerShape(24.dp)
    val border = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(TamixaColors.warmOrange.copy(alpha = glow), TamixaColors.purple.copy(alpha = glow)),
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            // Halo around the box.
            .glowShadow(glow, shape)
            .clip(shape)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF2B1F45).copy(alpha = 0.92f), Color(0xFF3A2238).copy(alpha = 0.92f)),
                ),
            )
            .border(2.dp, border, shape)
            .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 20.dp),
        content = content,
    )
}

private fun Modifier.glowShadow(glow: Float, shape: RoundedCornerShape): Modifier =
    shadow(
        elevation = (14f + 12f * glow).dp,
        shape = shape,
        ambientColor = TamixaColors.warmOrange,
        spotColor = TamixaColors.warmOrange,
    )

@Composable
private fun PrimaryButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    leadingPlay: Boolean = false,
    trailingArrow: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TamixaColors.warmOrange,
            contentColor = Color.White,
            disabledContainerColor = Color.White.copy(alpha = 0.18f),
            disabledContentColor = Color.White.copy(alpha = 0.85f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .heightIn(min = 56.dp),
    ) {
        if (leadingPlay) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingArrow) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}
