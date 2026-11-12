package com.tamixa.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import com.tamixa.network.ApiConfig
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.verticalBrush

/**
 * Point-of-view interactive story, before it starts: cover, title, summary and the characters written in Admin.
 * The child picks one and the story plays from that character's view ([onPlay] with its id).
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
) {
    var selectedId by rememberSaveable(story.id) { mutableStateOf<String?>(null) }
    val selected = characters.firstOrNull { it.id == selectedId }

    // Background behind the whole screen (incl. the start button), so the button never sits on a light strip.
    Box(modifier = Modifier.fillMaxSize()) {
    AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = story.title ?: story.theme,
                onBack = onBack,
                useTransparentBackground = true,
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TamixaDesignTokens.screenPadding, vertical = 12.dp),
            ) {
                ThemedPrimaryButton(
                    text = selected?.let { Strings.storyIntroPlayAs(it.name) } ?: Strings.storyIntroPickCharacterFirst(),
                    onClick = { selected?.let { onPlay(it.id) } },
                    enabled = selected != null,
                    icon = if (selected != null) Icons.Filled.PlayArrow else null,
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    minHeight = 56.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (selected != null) 1f else 0.55f),
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = TamixaDesignTokens.screenPadding, vertical = TamixaDesignTokens.smallSpacing),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StoryCoverImage(
                    story = story,
                    apiBaseUrl = apiBaseUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(20.dp)),
                )
                summary?.trim()?.takeIf { it.isNotBlank() }?.let { text ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .themedCard()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = Strings.storyIntroAboutStory(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TamixaTheme.colors.textHighlight,
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                            color = TamixaTheme.colors.textPrimary,
                        )
                    }
                }
                Text(
                    text = Strings.storyIntroChooseCharacter(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    fontFamily = TamixaTheme.fonts.display,
                    color = TamixaTheme.colors.textOnBackground,
                    modifier = Modifier.semantics { heading() },
                )
                characters.forEach { character ->
                    CharacterCard(
                        character = character,
                        selected = character.id == selectedId,
                        apiBaseUrl = apiBaseUrl,
                        onClick = { selectedId = character.id },
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CharacterCard(
    character: StoryCharacter,
    selected: Boolean,
    apiBaseUrl: String?,
    onClick: () -> Unit,
) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(TamixaTheme.shapes.tileRadius)
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) c.brandSoft.copy(alpha = 0.55f) else Color.Transparent,
        border = if (selected) BorderStroke(2.5.dp, c.brand) else null,
        modifier = Modifier
            .fillMaxWidth()
            .themedCard(shape)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = listOf(character.name, character.about).filter { it.isNotBlank() }.joinToString(". ")
            },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CharacterAvatar(character, apiBaseUrl)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (character.about.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = character.about,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = c.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = c.brand,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

/** Character picture from Admin, or the first letter of the name in a coloured circle. */
@Composable
private fun CharacterAvatar(character: StoryCharacter, apiBaseUrl: String?) {
    val url = remember(character.imageUrl, apiBaseUrl) {
        character.imageUrl.takeIf { it.isNotBlank() }?.let { raw ->
            apiBaseUrl?.let { ApiConfig.resolveCoverUrl(it, raw) } ?: raw
        }
    }
    var failed by rememberSaveable(url) { mutableStateOf(false) }
    val modifier = Modifier.size(64.dp).clip(CircleShape)
    if (url != null && !failed) {
        coil3.compose.SubcomposeAsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(TamixaTheme.colors.panelFill),
            onError = { failed = true },
        )
    } else {
        Box(
            modifier = modifier.background(TamixaTheme.colors.primaryButton.verticalBrush()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                // First grapheme-ish: Tamil letters with vowel signs are 2 chars, so take up to 2 when the 2nd combines.
                text = character.name.trim().let { n -> if (n.length > 1 && !n[1].isLetter()) n.take(2) else n.take(1) },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TamixaTheme.colors.primaryButtonText,
            )
        }
    }
}
