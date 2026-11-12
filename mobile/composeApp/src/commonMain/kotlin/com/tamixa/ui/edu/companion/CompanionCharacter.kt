package com.tamixa.ui.edu.companion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.tamixa.ui.edu.StoryCharacter
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** What the companion is doing; each mood has its pose and its own idle motion. */
enum class CompanionMood { IDLE, LISTENING, THINKING, ENCOURAGING, CELEBRATING }

/**
 * Pose names in [StoryCharacter.poses] (picture URL per pose). "_talk" frames are the same picture with the mouth open,
 * used while the companion's line is audible; any missing pose falls back to idle, then to the pop-up picture.
 */
object CompanionPose {
    const val IDLE = "idle"
    const val IDLE_TALK = "idle_talk"
    const val LISTEN = "listen"
    const val THINK = "think"
    const val ENCOURAGE = "encourage"
    const val ENCOURAGE_TALK = "encourage_talk"
    const val CHEER = "cheer"
    const val CHEER_CLOSED = "cheer_closed"
}

/** The two frames (mouth closed / mouth open) a mood shows; equal when the pose has no talking frame. */
internal fun StoryCharacter.framesFor(mood: CompanionMood): Pair<String, String> {
    val fallback = poses[CompanionPose.IDLE] ?: popImageUrl.ifBlank { imageUrl }
    fun pose(name: String) = poses[name]?.takeIf { it.isNotBlank() }
    return when (mood) {
        CompanionMood.IDLE -> (pose(CompanionPose.IDLE) ?: fallback).let { it to (pose(CompanionPose.IDLE_TALK) ?: it) }
        CompanionMood.LISTENING -> (pose(CompanionPose.LISTEN) ?: fallback).let { it to (pose(CompanionPose.IDLE_TALK) ?: it) }
        CompanionMood.THINKING -> (pose(CompanionPose.THINK) ?: fallback).let { it to it }
        CompanionMood.ENCOURAGING -> (pose(CompanionPose.ENCOURAGE) ?: fallback).let { it to (pose(CompanionPose.ENCOURAGE_TALK) ?: it) }
        // The cheer picture has an open mouth; while speaking it alternates with its closed-mouth frame.
        CompanionMood.CELEBRATING -> (pose(CompanionPose.CHEER_CLOSED) ?: pose(CompanionPose.CHEER) ?: fallback)
            .let { it to (pose(CompanionPose.CHEER) ?: it) }
    }
}

/**
 * The companion as a living 2D character: her pose follows [mood]; she breathes and sways when idle, leans in when
 * listening, bobs when thinking, nods when encouraging and jumps when celebrating; a little hop marks every mood
 * change. While [speaking] (her line is audible) her mouth moves between the closed and open frames — timed flaps
 * while audio plays, not phoneme-accurate lip sync. Every frame is loaded up front and switched by alpha, so pose
 * and mouth changes never flicker.
 */
@Composable
fun CompanionCharacter(
    character: StoryCharacter,
    mood: CompanionMood,
    speaking: Boolean,
    resolveUrl: (String) -> String?,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val allFrames = remember(character) {
        CompanionMood.entries.flatMap { character.framesFor(it).toList() }.filter { it.isNotBlank() }.distinct()
            .mapNotNull { raw -> resolveUrl(raw)?.let { raw to it } }.toMap()
    }
    val (closed, open) = character.framesFor(mood)
    // Mouth: random short flaps while speaking (looks like talking; it isn't driven by the words).
    var mouthOpen by remember { mutableStateOf(false) }
    LaunchedEffect(speaking, mood) {
        if (!speaking || closed == open) { mouthOpen = false; return@LaunchedEffect }
        val r = Random(mood.ordinal)
        while (true) {
            mouthOpen = !mouthOpen
            delay(if (mouthOpen) 90L + r.nextLong(110) else 70L + r.nextLong(140))
        }
    }
    val shown = if (mouthOpen) open else closed

    // A hop on every mood change.
    val hop = remember { Animatable(0f) }
    LaunchedEffect(mood) {
        com.tamixa.util.TamixaLog.d("InteractivePlayer", "companion mood=$mood frame=${closed.substringAfterLast('/')}")
        if (reduceMotion) return@LaunchedEffect
        hop.snapTo(1f)
        hop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 380f))
    }
    // The cycle is read only while drawing (not in composition), so the idle motion doesn't recompose every frame.
    val cycle = rememberInfiniteTransition(label = "companion").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (mood == CompanionMood.CELEBRATING) 700 else 3200, easing = LinearEasing), RepeatMode.Restart),
        label = "companionCycle",
    )
    Box(
        modifier = modifier.graphicsLayer {
            val wave = sin(2 * PI.toFloat() * cycle.value)
            val motion = if (reduceMotion) Motion() else when (mood) {
                CompanionMood.IDLE -> Motion(scaleY = 1f + 0.012f * wave, rotation = 1.2f * wave)
                CompanionMood.LISTENING -> Motion(scaleY = 1f + 0.01f * wave, rotation = -3f + 1.5f * wave, dy = -2f * wave)
                CompanionMood.THINKING -> Motion(rotation = 2.5f * wave, dy = -4f * kotlin.math.abs(wave))
                CompanionMood.ENCOURAGING -> Motion(scaleY = 1f + 0.02f * kotlin.math.abs(wave), rotation = 2f * wave)
                CompanionMood.CELEBRATING -> Motion(dy = -36f * kotlin.math.abs(wave), scaleY = 1f + 0.05f * (1f - kotlin.math.abs(wave)))
            }
            transformOrigin = TransformOrigin(0.5f, 1f)
            rotationZ = motion.rotation
            scaleY = motion.scaleY * (1f + 0.08f * hop.value)
            scaleX = 1f - 0.04f * hop.value
            translationY = (motion.dy - 18f * hop.value) * density
        },
        contentAlignment = Alignment.BottomCenter,
    ) {
        allFrames.forEach { (raw, url) ->
            coil3.compose.AsyncImage(
                model = url,
                contentDescription = if (raw == shown) character.name else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (raw == shown) 1f else 0f },
            )
        }
        if (mood == CompanionMood.THINKING && !reduceMotion) ThinkingBubbles { cycle.value }
    }
}

private data class Motion(val scaleY: Float = 1f, val rotation: Float = 0f, val dy: Float = 0f)

/** Little "?" bubbles rising beside the head while thinking. */
@Composable
private fun ThinkingBubbles(cycle: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val t = cycle()
        repeat(3) { i ->
            val p = (t + i / 3f) % 1f
            val c = Offset(size.width * (0.78f + 0.06f * i), size.height * (0.32f - 0.22f * p))
            drawCircle(Color.White.copy(alpha = 0.85f * (1f - p)), size.width * (0.025f + 0.015f * i), c)
        }
    }
}
