package com.tamixa.ui.edu.play

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.network.PlayTheStoryApi
import com.tamixa.platform.rememberImagePickerLauncher
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaDialogDefaults
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.koin.compose.koinInject
import kotlin.random.Random

/** A character drawn to look like the child's picture ("Play as me"). */
class PlayAsMeCartoon(val portrait: ByteArray, val thinking: ByteArray?)

/**
 * "Play as me" cartoons on this phone while the app runs, per story and character. Nothing is kept on the server, so
 * they are gone after the app restarts (the child makes a new one).
 */
class PlayAsMeStore {
    private val cartoons = MutableStateFlow<Map<Pair<Long, String>, PlayAsMeCartoon>>(emptyMap())

    fun get(storyId: Long, characterId: String): PlayAsMeCartoon? = cartoons.value[storyId to characterId]

    fun put(storyId: Long, characterId: String, cartoon: PlayAsMeCartoon) {
        cartoons.update { it + ((storyId to characterId) to cartoon) }
    }
}

private enum class PlayAsMeStep { GrownUp, Consent, Pick, Making, Preview, Failed }

/**
 * "Play as me": a grown-up check, the parent's consent (first time), the picture picker, "making your cartoon…",
 * then a preview of the child as [character]. [onReady] when they press Play; [onClose] to go back to the intro.
 */
@Composable
fun PlayAsMeFlow(
    storyId: Long,
    character: StoryCharacter,
    onReady: () -> Unit,
    onClose: () -> Unit,
) {
    val api: PlayTheStoryApi = koinInject()
    val store: PlayAsMeStore = koinInject()
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(PlayAsMeStep.GrownUp) }
    var consentNow by remember { mutableStateOf(false) }
    var cartoon by remember { mutableStateOf<PlayAsMeCartoon?>(null) }
    var failMessage by remember { mutableStateOf<String?>(null) }

    val pick = rememberImagePickerLauncher { bytes, mime ->
        if (bytes == null || bytes.isEmpty()) {
            step = PlayAsMeStep.Pick
            return@rememberImagePickerLauncher
        }
        step = PlayAsMeStep.Making
        scope.launch {
            when (val r = api.makeCartoon(storyId, character.id, bytes, mime, consent = consentNow)) {
                is PlayTheStoryApi.CartoonResult.Ready -> {
                    val made = PlayAsMeCartoon(r.portrait, r.thinking)
                    store.put(storyId, character.id, made)
                    cartoon = made
                    step = PlayAsMeStep.Preview
                }
                PlayTheStoryApi.CartoonResult.ConsentRequired -> step = PlayAsMeStep.Consent
                is PlayTheStoryApi.CartoonResult.Failed -> {
                    failMessage = r.message
                    step = PlayAsMeStep.Failed
                }
            }
        }
    }

    when (step) {
        PlayAsMeStep.GrownUp -> GrownUpCheck(
            onPassed = {
                scope.launch {
                    step = if (api.hasPlayAsMeConsent()) PlayAsMeStep.Pick else PlayAsMeStep.Consent
                }
            },
            onCancel = onClose,
        )
        PlayAsMeStep.Consent -> AlertDialog(
            onDismissRequest = onClose,
            shape = TamixaDialogDefaults.shape,
            title = { Text(Strings.playAsMeConsentTitle()) },
            text = { Text(Strings.playAsMeConsentMessage()) },
            confirmButton = {
                TextButton(onClick = {
                    consentNow = true
                    step = PlayAsMeStep.Pick
                }) { Text(Strings.playAsMeConsentAgree()) }
            },
            dismissButton = { TextButton(onClick = onClose) { Text(Strings.cancel()) } },
        )
        PlayAsMeStep.Pick -> AlertDialog(
            onDismissRequest = onClose,
            shape = TamixaDialogDefaults.shape,
            title = { Text(Strings.playAsMeTitle()) },
            text = { Text(Strings.playAsMePickHint(character.name)) },
            confirmButton = { TextButton(onClick = { pick() }) { Text(Strings.playAsMeChoosePicture()) } },
            dismissButton = { TextButton(onClick = onClose) { Text(Strings.cancel()) } },
        )
        PlayAsMeStep.Making -> MakingCartoon(character)
        PlayAsMeStep.Preview -> cartoon?.let { made ->
            CartoonPreview(
                character = character,
                cartoon = made,
                onPlay = onReady,
                onAnother = { step = PlayAsMeStep.Pick },
            )
        }
        PlayAsMeStep.Failed -> AlertDialog(
            onDismissRequest = onClose,
            shape = TamixaDialogDefaults.shape,
            title = { Text(Strings.playAsMeTitle()) },
            text = { Text(failMessage?.takeIf { it.isNotBlank() } ?: Strings.playAsMeFailed()) },
            confirmButton = { TextButton(onClick = { step = PlayAsMeStep.Pick }) { Text(Strings.playAsMeAnotherPicture()) } },
            dismissButton = { TextButton(onClick = onClose) { Text(Strings.cancel()) } },
        )
    }
}

/** "For grown-ups": a multiplication a young child can't answer alone, before a picture is chosen or sent. */
@Composable
private fun GrownUpCheck(onPassed: () -> Unit, onCancel: () -> Unit) {
    val a = remember { Random.nextInt(4, 10) }
    val b = remember { Random.nextInt(6, 10) }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        shape = TamixaDialogDefaults.shape,
        title = { Text(Strings.playAsMeGrownUpTitle()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(Strings.playAsMeGrownUpHint())
                Text("$a × $b = ?", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = answer,
                    onValueChange = { v -> answer = v.filter(Char::isDigit).take(3); wrong = false },
                    singleLine = true,
                    isError = wrong,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (answer.toIntOrNull() == a * b) onPassed() else wrong = true }) {
                Text(Strings.playAsMeNext())
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(Strings.cancel()) } },
    )
}

/** "Making your cartoon…": takes about half a minute to a minute. */
@Composable
private fun MakingCartoon(character: StoryCharacter) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val pulse = if (reduceMotion) 1f else rememberInfiniteTransition(label = "making").animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "makingPulse",
    ).value
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(TamixaColors.purple, Color(0xFF0B0F1E))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("🎨", fontSize = 64.sp, modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse })
            Text(
                Strings.playAsMeMaking(character.name),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Text(Strings.playAsMeMakingHint(), color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
            CircularProgressIndicator(color = TamixaColors.warmOrange)
        }
    }
}

/** The child as [character]: Play, or try another picture. */
@Composable
private fun CartoonPreview(character: StoryCharacter, cartoon: PlayAsMeCartoon, onPlay: () -> Unit, onAnother: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(TamixaColors.purple, Color(0xFF0B0F1E)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(24.dp).widthIn(max = 480.dp),
        ) {
            Box(
                Modifier
                    .size(240.dp)
                    .background(Brush.radialGradient(listOf(TamixaColors.warmOrange.copy(alpha = 0.7f), Color.Transparent)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                coil3.compose.AsyncImage(
                    model = cartoon.portrait,
                    contentDescription = character.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(200.dp).clip(CircleShape).border(3.dp, Color.White, CircleShape),
                )
            }
            Text(
                Strings.playTransformDefault(character.name),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onPlay,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TamixaColors.warmOrange, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(Strings.playAsMePlay(), fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onAnother, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(Strings.playAsMeAnotherPicture(), color = Color.White)
            }
        }
    }
}
