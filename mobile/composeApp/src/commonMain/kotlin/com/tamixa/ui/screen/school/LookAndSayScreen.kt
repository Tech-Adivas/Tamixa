package com.tamixa.ui.screen.school

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.school.LocalSpeechServicesFactory
import com.tamixa.school.VocabularyAudioPlayer
import com.tamixa.school.VocabularyItem
import com.tamixa.school.VocabularyScene
import com.tamixa.school.VocabularyScenes
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.theme.TwilightPalette
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/*
 * Class 1 → English → Look and Say (Phase 1): the playground picture with six native word labels; tapping a label or
 * its speaker says the word. Scene data: [VocabularyScenes]; audio: [VocabularyAudioPlayer]. On-screen text is English
 * on purpose (English lesson). Object highlights/animations, progress and Replay All come in later phases.
 */

private const val TAG = "LookAndSay"
private val LabelCream = Color(0xFFFFF8EC)
private val LabelNavy = Color(0xFF0B2740)
private val SpeakerBlue = Color(0xFF2F8FE0)
private val LookTeal = Color(0xFF3CC9B4)

/** Topic card for [SchoolEnglishTopicsScreen]. */
@Composable
internal fun LookAndSayTopicCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .schoolGlass()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "Look and Say, explore and learn English words" }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(LookTeal, Color(0xFF1F7F86)))),
        ) {
            Icon(Icons.Filled.Visibility, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Look and Say", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TwilightPalette.ivory)
            Text("Explore and learn English words", style = MaterialTheme.typography.bodySmall, color = TwilightPalette.mist)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun LookAndSayScreen(onBack: () -> Unit, scene: VocabularyScene = VocabularyScenes.playground) {
    val speech = LocalSpeechServicesFactory.current()
    val scope = rememberCoroutineScope()
    val player = remember(speech) { VocabularyAudioPlayer(speech, scope, log = { TamixaLog.i(TAG, it) }) }
    DisposableEffect(player) { onDispose { player.stop() } }
    val playing by player.playing.collectAsState()
    val picture = rememberScenePicture(scene)

    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(bottom = 20.dp),
        ) {
            LetterPicturesTopBar(title = scene.title, subtitle = scene.subtitle, onBack = onBack)
            Spacer(Modifier.height(12.dp))
            // The picture keeps its aspect ratio; on wide screens it is capped so it never stretches.
            SceneView(
                scene = scene,
                picture = picture,
                playingId = playing,
                onWord = player::play,
                modifier = Modifier.padding(horizontal = SchoolGutter).widthIn(max = 600.dp).fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Tap the speaker to hear the word!",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.goldBright,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = SchoolGutter),
            )
            if (!player.available) {
                Text(
                    "Sound is not available on this device yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TwilightPalette.mist,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            BackToEnglishButton(onBack, Modifier.padding(horizontal = SchoolGutter).widthIn(max = 600.dp).fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun rememberScenePicture(scene: VocabularyScene): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, scene.backgroundAsset) {
        value = runCatching { Res.readBytes(scene.backgroundAsset).decodeToImageBitmap() }
            .onFailure { TamixaLog.w(TAG, "No scene picture ${scene.backgroundAsset}") }
            .getOrNull()
    }
    return bitmap
}

// ---------- Scene + label overlay ----------

@Composable
private fun SceneView(
    scene: VocabularyScene,
    picture: ImageBitmap?,
    playingId: String?,
    onWord: (VocabularyItem) -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .aspectRatio(scene.aspectRatio)
            .shadow(14.dp, shape)
            .clip(shape)
            .background(Color(0xFFBFE3F7))
            .border(2.dp, TwilightPalette.gold.copy(alpha = 0.6f), shape),
    ) {
        if (picture != null) {
            // Same aspect ratio as the box, so Fit fills it exactly and normalized positions line up.
            Image(picture, contentDescription = "A park with a kite, a tree, a swing, a bench and a water tank", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            CircularProgressIndicator(color = SpeakerBlue, modifier = Modifier.align(Alignment.Center).size(36.dp))
        }
        LabelOverlay(scene, playingId, onWord, Modifier.fillMaxSize())
    }
}

/**
 * Places each label centred on its normalized point, then nudges it inside the picture (with a small margin) so it is
 * never clipped on narrow screens.
 */
@Composable
private fun LabelOverlay(scene: VocabularyScene, playingId: String?, onWord: (VocabularyItem) -> Unit, modifier: Modifier) {
    Layout(
        modifier = modifier,
        content = {
            scene.items.forEachIndexed { index, item ->
                WordLabel(item, index, playing = item.id == playingId, onClick = { onWord(item) })
            }
        },
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val margin = 6.dp.roundToPx()
        val placeables = measurables.map { it.measure(Constraints(maxWidth = w - 2 * margin, maxHeight = h)) }
        layout(w, h) {
            placeables.forEachIndexed { i, p ->
                val pos = scene.items[i].labelPosition
                val x = (pos.x * w - p.width / 2f).toInt().coerceIn(margin, (w - p.width - margin).coerceAtLeast(margin))
                val y = (pos.y * h - p.height / 2f).toInt().coerceIn(margin, (h - p.height - margin).coerceAtLeast(margin))
                p.place(x, y)
            }
        }
    }
}

@Composable
private fun WordLabel(item: VocabularyItem, index: Int, playing: Boolean, onClick: () -> Unit) {
    // Gentle staggered entrance.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120L * index)
        enter.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    val border by animateColorAsState(if (playing) TwilightPalette.gold else SpeakerBlue.copy(alpha = 0.55f), tween(200), label = "labelBorder")
    val fill by animateColorAsState(if (playing) Color(0xFFFFF0C2) else LabelCream, tween(200), label = "labelFill")
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                val s = 0.6f + 0.4f * enter.value
                scaleX = s * if (playing) 1.08f else 1f
                scaleY = s * if (playing) 1.08f else 1f
            }
            .shadow(6.dp, shape)
            .clip(shape)
            .background(fill)
            .border(if (playing) 2.5.dp else 1.5.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${item.word}. Tap to hear the word." }
            .heightIn(min = 44.dp)
            .padding(start = 14.dp, end = 6.dp),
    ) {
        Text(item.word, color = LabelNavy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.width(6.dp))
        SpeakerIcon(playing)
    }
}

@Composable
private fun SpeakerIcon(playing: Boolean) {
    val pulse = rememberInfiniteTransition(label = "speaker")
    val wave by pulse.animateFloat(1f, 1.35f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "wave")
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp)) {
        if (playing) {
            // Small audio-wave ring while the word plays.
            Box(Modifier.size(30.dp).scale(wave).graphicsLayer { alpha = 0.35f }.border(2.dp, SpeakerBlue, CircleShape))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(30.dp).clip(CircleShape).background(if (playing) SpeakerBlue else SpeakerBlue.copy(alpha = 0.12f)),
        ) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = if (playing) Color.White else SpeakerBlue, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun BackToEnglishButton(onBack: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(TwilightPalette.glass)
            .border(1.dp, SpeakerBlue.copy(alpha = 0.6f), shape)
            .clickable(role = Role.Button, onClick = onBack),
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TwilightPalette.ivory, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text("Back to English", color = TwilightPalette.ivory, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}
