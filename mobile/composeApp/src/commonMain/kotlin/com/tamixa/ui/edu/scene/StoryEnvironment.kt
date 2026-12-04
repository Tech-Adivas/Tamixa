package com.tamixa.ui.edu.scene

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.sin

/** One painted layer of a scene; [depth] 0 = back wall, 1 = nearest foreground (moves most when the camera pans). */
@Serializable
data class SceneLayer(val imageUrl: String, val depth: Float = 0f)

/**
 * An object standing in the scene, drawn separately so it can move and be touched: centre ([x], [y]) and [width] as
 * fractions of the panorama. [motion]: "none", "float", "sway" or "glint" (a sparkle now and then).
 */
@Serializable
data class SceneProp(
    val id: String,
    val imageUrl: String,
    val x: Float,
    val y: Float,
    val width: Float = 0.08f,
    val motion: String = "none",
    val label: String = "",
)

/** A 2.5D story environment: a wide painted panorama in depth layers, with live props and light. */
@Serializable
data class SceneConfig(
    /** Panorama width ÷ height (the screen shows part of it; the child drags to look around). */
    val aspect: Float = 2.33f,
    val layers: List<SceneLayer> = emptyList(),
    val props: List<SceneProp> = emptyList(),
    val lightRays: Boolean = true,
)

/** Live state of a scene's props: which ones wiggle (a wrong guess), shine (a hint) or have been found. */
class ScenePropState {
    var found by mutableStateOf(setOf<String>())
    var highlighted by mutableStateOf(setOf<String>())
    /** Prop id → how many times it was poked (each change replays its wiggle). */
    var wiggles by mutableStateOf(mapOf<String, Int>())
    fun wiggle(id: String) { wiggles = wiggles + (id to (wiggles[id] ?: 0) + 1) }

    /** Prop the camera should glide to (a strong hint), with a counter so asking again glides again. */
    var lookTarget by mutableStateOf<Pair<String, Int>?>(null)
        private set
    fun lookAt(id: String) { lookTarget = id to ((lookTarget?.second ?: 0) + 1) }
}

/**
 * The story world as the screen: a panorama the child drags to look around, painted in depth layers that slide at
 * different speeds (parallax), with props that float, sway or glint, warm light rays and drifting dust, a slow
 * "breathing" camera, and a cinematic pan when the scene opens. Taps on a prop go to [onPropTap], taps elsewhere to
 * [onBackgroundTap] (fractions of the panorama). 2.5D: flat paintings arranged in depth, not a 3D scene.
 */
@Composable
fun StoryEnvironment(
    scene: SceneConfig,
    resolveUrl: (String) -> String?,
    props: ScenePropState,
    onPropTap: (String) -> Unit,
    onBackgroundTap: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()
        val panoW = maxOf(viewH * scene.aspect, viewW)
        val panoH = panoW / scene.aspect
        val maxPan = (panoW - viewW).coerceAtLeast(0f)
        val pan = remember(scene) { Animatable(0f) }
        val scope = rememberCoroutineScope()
        // Cinematic opening: the camera glides across the room to its middle.
        LaunchedEffect(scene, maxPan) {
            com.tamixa.util.TamixaLog.d("InteractivePlayer", "environment opening pan view=${viewW}x$viewH maxPan=$maxPan")
            pan.updateBounds(0f, maxPan)
            if (reduceMotion) pan.snapTo(maxPan / 2f)
            else { pan.snapTo(maxPan * 0.08f); pan.animateTo(maxPan / 2f, tween(4200, easing = FastOutSlowInEasing)) }
        }
        // Hint: centre the camera on the asked prop.
        LaunchedEffect(props.lookTarget, maxPan) {
            val prop = props.lookTarget?.first?.let { id -> scene.props.firstOrNull { it.id == id } } ?: return@LaunchedEffect
            val to = (prop.x * panoW - viewW / 2f).coerceIn(0f, maxPan)
            com.tamixa.util.TamixaLog.d("InteractivePlayer", "environment look at ${prop.id} pan=${pan.value}->$to")
            if (reduceMotion) pan.snapTo(to) else pan.animateTo(to, tween(1400, easing = FastOutSlowInEasing))
        }
        val t by rememberInfiniteTransition(label = "environment").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "environmentCycle",
        )
        val breathe = if (reduceMotion) 1f else 1.012f + 0.012f * sin(2 * PI.toFloat() * t)
        val density = androidx.compose.ui.platform.LocalDensity.current
        val panoWdp = with(density) { panoW.toDp() }
        val panoHdp = with(density) { panoH.toDp() }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = breathe; scaleY = breathe }
                .pointerInput(scene) {
                    detectHorizontalDragGestures { change, dx ->
                        change.consume()
                        scope.launch { pan.snapTo((pan.value - dx).coerceIn(0f, maxPan)) }
                    }
                }
                .pointerInput(scene) {
                    detectTapGestures { p -> onBackgroundTap(Offset((p.x + pan.value) / panoW, (p.y - (viewH - panoH) / 2f) / panoH)) }
                },
        ) {
            // Layers back to front; nearer layers slide further (parallax).
            scene.layers.sortedBy { it.depth }.forEach { layer ->
                val factor = 1f + 0.3f * layer.depth.coerceIn(0f, 1f)
                coil3.compose.AsyncImage(
                    model = resolveUrl(layer.imageUrl),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .requiredSize(panoWdp, panoHdp)
                        .graphicsLayer {
                            translationX = (panoW - viewW) / 2f - pan.value * factor + maxPan * (factor - 1f) / 2f
                        },
                )
                if (layer.depth == 0f && scene.lightRays && !reduceMotion) {
                    LightRays(t, Modifier.requiredSize(panoWdp, panoHdp).graphicsLayer { translationX = (panoW - viewW) / 2f - pan.value })
                }
                if (layer.depth == 0f) {
                    // Props live on the room's plane (they slide with the back layer).
                    Box(Modifier.requiredSize(panoWdp, panoHdp).graphicsLayer { translationX = (panoW - viewW) / 2f - pan.value }) {
                        scene.props.forEach { prop -> key(prop.id) { PropView(prop, panoWdp, panoHdp, props, resolveUrl, t, reduceMotion) { onPropTap(prop.id) } } }
                    }
                }
            }
        }
        com.tamixa.ui.components.AmbientStoryLight(reduceMotion)
    }
}

@Composable
private fun PropView(
    prop: SceneProp,
    panoW: androidx.compose.ui.unit.Dp,
    panoH: androidx.compose.ui.unit.Dp,
    state: ScenePropState,
    resolveUrl: (String) -> String?,
    t: Float,
    reduceMotion: Boolean,
    onTap: () -> Unit,
) {
    val size = panoW * prop.width
    val found = prop.id in state.found
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(state.wiggles[prop.id]) {
        if (state.wiggles[prop.id] == null) return@LaunchedEffect
        repeat(3) { wiggle.animateTo(12f, tween(60)); wiggle.animateTo(-12f, tween(60)) }
        wiggle.animateTo(0f, spring())
    }
    val lift = remember { Animatable(0f) }
    LaunchedEffect(found) { if (found) lift.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 120f)) }
    val phase = (prop.id.hashCode() % 100) / 100f
    val w = sin(2 * PI.toFloat() * (t * 3 + phase))
    val idle = if (reduceMotion || found) 0f else w
    Box(
        Modifier
            .offset(panoW * prop.x - size / 2, panoH * prop.y - size / 2)
            .size(size)
            .graphicsLayer {
                translationY = (if (prop.motion == "float") 6f * idle else 0f) * density - lift.value * 40f * density
                rotationZ = (if (prop.motion == "sway") 4f * idle else 0f) + wiggle.value
                val s = 1f + 0.55f * lift.value
                scaleX = s; scaleY = s
            }
            .semantics { contentDescription = prop.label.ifBlank { prop.id } }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTap),
    ) {
        if (found || prop.id in state.highlighted) Glow(t, strong = found)
        coil3.compose.AsyncImage(model = resolveUrl(prop.imageUrl), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        if (prop.motion == "glint" && !reduceMotion) Glint(t, phase)
    }
}

/** Warm halo behind a found (or hinted) prop. */
@Composable
private fun Glow(t: Float, strong: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val pulse = 0.75f + 0.25f * sin(2 * PI.toFloat() * t * 8)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE08A).copy(alpha = (if (strong) 0.9f else 0.55f) * pulse), Color.Transparent), center, size.minDimension * 0.85f),
            radius = size.minDimension * 0.85f,
        )
    }
}

/** A four-pointed sparkle that flashes on the prop now and then. */
@Composable
private fun Glint(t: Float, phase: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val p = ((t * 4 + phase) % 1f)
        if (p > 0.18f) return@Canvas
        val a = sin(PI.toFloat() * p / 0.18f)
        val c = Offset(size.width * 0.62f, size.height * 0.38f)
        val r = size.minDimension * 0.32f * a
        val path = Path().apply {
            moveTo(c.x, c.y - r); lineTo(c.x + r * 0.18f, c.y - r * 0.18f); lineTo(c.x + r, c.y); lineTo(c.x + r * 0.18f, c.y + r * 0.18f)
            lineTo(c.x, c.y + r); lineTo(c.x - r * 0.18f, c.y + r * 0.18f); lineTo(c.x - r, c.y); lineTo(c.x - r * 0.18f, c.y - r * 0.18f); close()
        }
        drawPath(path, Color.White.copy(alpha = 0.95f * a))
        drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.5f * a), r * 0.35f, c)
    }
}

/** Soft warm beams of light slanting across the room, slowly brightening and fading. */
@Composable
private fun LightRays(t: Float, modifier: Modifier) {
    Canvas(modifier) {
        listOf(0.18f, 0.46f, 0.74f).forEachIndexed { i, x ->
            val a = 0.10f + 0.07f * sin(2 * PI.toFloat() * (t + i * 0.33f))
            val top = size.width * x
            val path = Path().apply {
                moveTo(top, 0f); lineTo(top + size.width * 0.06f, 0f)
                lineTo(top + size.width * 0.16f, size.height); lineTo(top + size.width * 0.04f, size.height); close()
            }
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE9B0).copy(alpha = a), Color.Transparent)))
        }
    }
}

/** Confetti burst for celebrations (drawn over the scene). */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val pieces = remember {
        val r = kotlin.random.Random(7)
        List(46) { Triple(r.nextFloat(), r.nextFloat() * 0.6f + 0.4f, listOf(0xFFFFD54F, 0xFFE57373, 0xFF81C784, 0xFF64B5F6, 0xFFBA68C8)[r.nextInt(5)]) }
    }
    Canvas(modifier.fillMaxSize()) {
        val p = progress.value
        pieces.forEachIndexed { i, (x, speed, color) ->
            val y = -0.05f + p * speed * 1.2f
            val sway = 0.03f * sin(2 * PI.toFloat() * (p * 3 + i * 0.1f))
            val alpha = (1f - p).coerceIn(0f, 1f)
            drawRect(
                Color(color).copy(alpha = alpha),
                topLeft = Offset((x + sway) * size.width, y * size.height),
                size = androidx.compose.ui.geometry.Size(10.dp.toPx(), 6.dp.toPx()),
            )
        }
        if (p < 0.4f) drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.35f * (1 - p / 0.4f)), size.minDimension * (0.2f + p), center, style = Stroke(6.dp.toPx()))
    }
}
