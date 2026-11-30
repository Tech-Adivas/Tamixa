package com.tamixa.ui.screen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tamixa_face
import com.tamixa.domain.GenerateStoryRequest
import com.tamixa.network.LimitReachedException
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.state.UiState
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import com.tamixa.util.TamixaConstants
import org.jetbrains.compose.resources.painterResource

/*
 * "Make your own story" (2026-11-30), opened from the Tamixa face in the bottom bar. The child (or parent) gives a
 * title, a main character and a kind of story; Tamixa writes a new Tamil story with the existing generator. With
 * "your voice, your avatar" on, the new story plays in the parent's recorded voice (and with their avatar when one is
 * uploaded). The generator takes a short idea of at most 200 characters, so title + character go inside that idea.
 */

/** Longest idea the backend accepts (GenerateStoryRequest.parentCustomPrompt, @Size(max = 200)). */
private const val IDEA_MAX_CHARS = 200

/** A kind of story: the label the child sees and the theme sent to the generator. */
private data class Genre(val label: () -> String, val theme: String)

private val GENRES = listOf(
    Genre(TwilightStrings::createGenreMagic, "fantasy"),
    Genre(TwilightStrings::createGenreAdventure, "adventure"),
    Genre(TwilightStrings::createGenreFunny, "funny"),
    Genre(TwilightStrings::createGenreMystery, "mystery"),
    Genre(TwilightStrings::createGenreFriendship, "friendship"),
    Genre(TwilightStrings::createGenreSpace, "space"),
    Genre(TwilightStrings::createGenreAnimals, "animals"),
)

/** Who the main character is; null words = the child types it. */
private data class CharacterKind(val label: () -> String, val words: (() -> String)?)

private val CHARACTER_KINDS = listOf(
    CharacterKind(TwilightStrings::createKindBoy, TwilightStrings::createKindBoyWords),
    CharacterKind(TwilightStrings::createKindGirl, TwilightStrings::createKindGirlWords),
    CharacterKind(TwilightStrings::createKindAnimal, TwilightStrings::createKindAnimalWords),
    CharacterKind(TwilightStrings::createKindRobot, TwilightStrings::createKindRobotWords),
    CharacterKind(TwilightStrings::createKindFairy, TwilightStrings::createKindFairyWords),
    CharacterKind(TwilightStrings::createKindOwn, null),
)

/** What the screen asks the app to make. */
data class CreateStoryChoice(val request: GenerateStoryRequest, val useMyVoice: Boolean)

/** Builds the short idea the generator reads: title, main character, extra wish (cut to [IDEA_MAX_CHARS]). */
internal fun buildStoryIdea(title: String, characterName: String, characterWords: String, extra: String): String? {
    val parts = buildList {
        title.trim().takeIf { it.isNotEmpty() }?.let { add(TwilightStrings.createIdeaTitle(it)) }
        val who = listOf(characterName.trim(), characterWords.trim()).filter { it.isNotEmpty() }.joinToString(", ")
        if (who.isNotEmpty()) add(TwilightStrings.createIdeaHero(who))
        extra.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
    }
    return parts.joinToString(" ").take(IDEA_MAX_CHARS).trim().takeIf { it.isNotEmpty() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateStoryScreen(
    generateState: UiState<*>,
    hasMyVoice: Boolean,
    hasAvatar: Boolean,
    onCreate: (CreateStoryChoice) -> Unit,
    onSetUpVoice: () -> Unit,
    onUpgradeRequired: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var characterName by rememberSaveable { mutableStateOf("") }
    var kindIndex by rememberSaveable { mutableStateOf(0) }
    var ownKind by rememberSaveable { mutableStateOf("") }
    var genreIndex by rememberSaveable { mutableStateOf(0) }
    var extra by rememberSaveable { mutableStateOf("") }
    var useMyVoice by rememberSaveable { mutableStateOf(false) }
    val loading = generateState is UiState.Loading

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(TwilightPalette.navy, TwilightPalette.night)),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = Strings.back(), tint = TwilightPalette.ivory)
                }
            }
            // Header: the Tamixa face and the invitation.
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painterResource(Res.drawable.tamixa_face), contentDescription = null,
                    modifier = Modifier.size(76.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    TwilightStrings.createTitle(),
                    style = TextStyle(color = TwilightPalette.goldBright, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    TwilightStrings.createSubtitle(),
                    style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp, lineHeight = 18.sp),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(20.dp))

            CreateSection(TwilightStrings.createStepTitle()) {
                GoldField(title, { title = it.take(60) }, TwilightStrings.createTitleHint())
            }
            CreateSection(TwilightStrings.createStepCharacter()) {
                GoldField(characterName, { characterName = it.take(30) }, TwilightStrings.createCharacterNameHint())
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CHARACTER_KINDS.forEachIndexed { i, k -> GoldChip(k.label(), i == kindIndex) { kindIndex = i } }
                }
                if (CHARACTER_KINDS[kindIndex].words == null) {
                    Spacer(Modifier.height(10.dp))
                    GoldField(ownKind, { ownKind = it.take(50) }, TwilightStrings.createOwnKindHint())
                }
            }
            CreateSection(TwilightStrings.createStepGenre()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GENRES.forEachIndexed { i, g -> GoldChip(g.label(), i == genreIndex) { genreIndex = i } }
                }
            }
            CreateSection(TwilightStrings.createStepExtra()) {
                GoldField(extra, { extra = it.take(100) }, TwilightStrings.createExtraHint(), singleLine = false)
            }
            VoiceAvatarCard(
                useMyVoice = useMyVoice,
                hasMyVoice = hasMyVoice,
                hasAvatar = hasAvatar,
                onToggle = { useMyVoice = it },
                onSetUpVoice = onSetUpVoice,
            )
            Spacer(Modifier.height(18.dp))

            (generateState as? UiState.Error)?.takeIf { it.throwable !is LimitReachedException }?.let {
                Text(it.message, style = TextStyle(color = TwilightPalette.coral, fontSize = 13.sp), modifier = Modifier.padding(bottom = 10.dp))
            }
            CreateButton(enabled = !loading) {
                val kind = CHARACTER_KINDS[kindIndex]
                val words = kind.words?.invoke() ?: ownKind
                onCreate(
                    CreateStoryChoice(
                        request = GenerateStoryRequest(
                            age = TamixaConstants.DEFAULT_CHILD_AGE,
                            language = "ta",
                            theme = GENRES[genreIndex].theme,
                            childName = characterName.trim().ifBlank { Strings.listener() },
                            parentCustomPrompt = buildStoryIdea(title, characterName, words, extra),
                        ),
                        useMyVoice = useMyVoice && hasMyVoice,
                    ),
                )
            }
        }

        if (loading) MakingStoryOverlay()

        val err = generateState as? UiState.Error
        if (err?.throwable is LimitReachedException) {
            AlertDialog(
                onDismissRequest = onClearError,
                title = { Text(Strings.upgrade()) },
                text = { Text(Strings.storyLimitReachedUpgradeMessage()) },
                confirmButton = { TextButton(onClick = { onClearError(); onUpgradeRequired() }) { Text(Strings.upgrade()) } },
                dismissButton = { TextButton(onClick = onClearError) { Text(Strings.cancel()) } },
            )
        }
    }
}

@Composable
private fun CreateSection(label: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(TwilightPalette.glass.copy(alpha = 0.85f))
            .border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(
            label,
            style = TextStyle(color = TwilightPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun GoldField(value: String, onChange: (String) -> Unit, hint: String, singleLine: Boolean = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, style = TextStyle(fontSize = 13.sp)) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        shape = RoundedCornerShape(14.dp),
        textStyle = TextStyle(color = TwilightPalette.ivory, fontSize = 15.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TwilightPalette.goldBright,
            unfocusedBorderColor = TwilightPalette.goldLine.copy(alpha = 0.4f),
            cursorColor = TwilightPalette.goldBright,
            focusedPlaceholderColor = TwilightPalette.mist.copy(alpha = 0.7f),
            unfocusedPlaceholderColor = TwilightPalette.mist.copy(alpha = 0.7f),
            focusedContainerColor = TwilightPalette.night.copy(alpha = 0.4f),
            unfocusedContainerColor = TwilightPalette.night.copy(alpha = 0.4f),
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    )
}

@Composable
private fun GoldChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        label,
        style = TextStyle(
            color = if (selected) TwilightPalette.goldInk else TwilightPalette.ivory,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        ),
        modifier = Modifier.clip(shape)
            .then(
                if (selected) {
                    Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFFFE08A), TwilightPalette.goldBright)))
                } else {
                    Modifier.background(TwilightPalette.night.copy(alpha = 0.45f))
                        .border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.4f), shape)
                },
            )
            .semantics { this.selected = selected; role = Role.RadioButton }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun VoiceAvatarCard(
    useMyVoice: Boolean,
    hasMyVoice: Boolean,
    hasAvatar: Boolean,
    onToggle: (Boolean) -> Unit,
    onSetUpVoice: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(1.dp, TwilightPalette.goldBright.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                TwilightStrings.createVoiceTitle(),
                style = TextStyle(color = TwilightPalette.goldBright, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                when {
                    !hasMyVoice -> TwilightStrings.createVoiceNotSetUp()
                    hasAvatar -> TwilightStrings.createVoiceAndAvatarHint()
                    else -> TwilightStrings.createVoiceOnlyHint()
                },
                style = TextStyle(color = TwilightPalette.mist, fontSize = 12.sp, lineHeight = 16.sp),
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        if (hasMyVoice) {
            Switch(
                checked = useMyVoice,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TwilightPalette.goldInk,
                    checkedTrackColor = TwilightPalette.goldBright,
                    uncheckedTrackColor = TwilightPalette.night,
                    uncheckedBorderColor = TwilightPalette.goldLine,
                ),
                modifier = Modifier.semantics { contentDescription = TwilightStrings.createVoiceTitle() },
            )
        } else {
            Text(
                TwilightStrings.createVoiceSetUp(),
                style = TextStyle(color = TwilightPalette.goldInk, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.clip(RoundedCornerShape(50)).background(TwilightPalette.goldBright)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onSetUpVoice)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun CreateButton(enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(54.dp)
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFE08A), TwilightPalette.goldBright, TwilightPalette.goldDeep)))
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "✨ " + TwilightStrings.createButton(),
            style = TextStyle(color = TwilightPalette.goldInk, fontSize = 17.sp, fontWeight = FontWeight.Bold),
        )
    }
}

/** While the story is being written: the Tamixa face inside a turning gold ring. */
@Composable
private fun MakingStoryOverlay() {
    val reduceMotion = platformIsReduceMotionEnabled()
    val spin = rememberInfiniteTransition(label = "making")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ring")
    val bob by spin.animateFloat(-4f, 4f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "bob")
    val gold = TwilightPalette.goldBright
    Box(
        Modifier.fillMaxSize().background(Color(0xE6000F0F)).clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                Box(
                    Modifier.size(150.dp).graphicsLayer { rotationZ = if (reduceMotion) 0f else angle }.drawBehind {
                        drawArc(
                            Brush.sweepGradient(listOf(Color.Transparent, gold)),
                            startAngle = 0f, sweepAngle = 300f, useCenter = false,
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    },
                )
                Image(
                    painterResource(Res.drawable.tamixa_face), contentDescription = null,
                    modifier = Modifier.size(96.dp).graphicsLayer { translationY = if (reduceMotion) 0f else bob.dp.toPx() },
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                TwilightStrings.createMaking(),
                style = TextStyle(color = gold, fontSize = 17.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                TwilightStrings.createMakingHint(),
                style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, start = 40.dp, end = 40.dp),
            )
        }
    }
}
