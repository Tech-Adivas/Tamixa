package com.tamixa.ui.edu.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.ui.edu.FormDrop
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.random.Random

// ---------------------------------------------------------------- hidden object

/** Something hidden in the picture: a circle at ([x], [y]) with radius [r], all as fractions of the picture width/height. */
@Serializable
data class HiddenTarget(val id: String, val label: String = "", val x: Float = -1f, val y: Float = -1f, val r: Float = 0.08f)

@Serializable
data class HiddenObjectConfig(
    val targets: List<HiddenTarget> = emptyList(),
    /** True: find every target; false: finding any one solves it. */
    val findAll: Boolean = true,
    /** Picture width / height (so taps map onto it exactly); 0 = 4:5 portrait. */
    val imageAspect: Float = 0f,
    /**
     * Optional story environment: the search happens inside an explorable 2.5D scene, and each target is one of its
     * props (same id) instead of a circle on a flat picture.
     */
    val scene: com.tamixa.ui.edu.scene.SceneConfig? = null,
) {
    fun problems(): List<String> = buildList {
        if (targets.isEmpty()) add("no hidden targets")
        if (scene != null) {
            if (scene.layers.isEmpty()) add("the scene has no painted layers")
            val props = scene.props.map { it.id }.toSet()
            targets.forEach { t -> if (t.id !in props) add("target ${t.id}: no prop with that id in the scene") }
        } else {
            targets.forEach { t -> if (t.x !in 0f..1f || t.y !in 0f..1f || t.r !in 0.01f..0.5f) add("target ${t.id}: position or size outside the picture") }
        }
    }
}

class HiddenObjectState(val config: HiddenObjectConfig) {
    var found by mutableStateOf(setOf<String>())
        private set

    val isComplete: Boolean get() = if (config.findAll) found.size == config.targets.size else found.isNotEmpty()

    /** A tap at ([x], [y]) as fractions of the picture: a new target found, an already found one, or a miss. */
    fun tap(x: Float, y: Float, aspect: Float): FormDrop {
        // Distances in picture-width units, so a target's circle stays round on a non-square picture.
        val hit = config.targets.firstOrNull { t ->
            val dx = x - t.x
            val dy = (y - t.y) / aspect
            dx * dx + dy * dy <= t.r * t.r
        } ?: return FormDrop.WRONG
        if (hit.id in found) return FormDrop.IGNORED
        found = found + hit.id
        return FormDrop.CORRECT
    }
}

internal object HiddenObjectGame : ActivityGame {
    override val type = StoryActivityType.HIDDEN_OBJECT
    override fun isPlayable(activity: StoryActivity): Boolean {
        val config = activity.configAs(HiddenObjectConfig.serializer()) ?: return false
        return (config.scene != null || !activity.imageUrl.isNullOrBlank()) && config.problems().isEmpty()
    }
    override fun defaultInstruction() = ActivityStrings.hiddenObject()
    override fun isImmersive(activity: StoryActivity) = activity.configAs(HiddenObjectConfig.serializer())?.scene != null

    /** In a scene each target is a prop, so the tray shows its picture; on a flat picture just its label. */
    override fun goals(activity: StoryActivity): List<ActivityGoal> {
        val config = activity.configAs(HiddenObjectConfig.serializer()) ?: return emptyList()
        val props = config.scene?.props.orEmpty().associateBy { it.id }
        return config.targets.map { t ->
            val prop = props[t.id]
            ActivityGoal(t.id, t.label.ifBlank { prop?.label.orEmpty() }, prop?.imageUrl)
        }
    }

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(HiddenObjectConfig.serializer()) } ?: return
        if (config.scene != null) { ImmersiveHiddenObject(config, config.scene, apiBaseUrl, callbacks); return }
        val state = remember(activity) { HiddenObjectState(config) }
        val aspect = config.imageAspect.takeIf { it > 0.2f } ?: 0.8f
        var miss by remember(activity) { mutableStateOf<Offset?>(null) }
        LaunchedEffect(miss) { if (miss != null) { delay(700); miss = null } }
        LaunchedEffect(state.isComplete) { if (state.isComplete) { delay(900); callbacks.onSolved(null) } }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (config.findAll && config.targets.size > 1) {
                Text(ActivityStrings.found(state.found.size, config.targets.size), color = TamixaColors.yellow, style = MaterialTheme.typography.titleSmall)
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                    .border(BorderStroke(2.dp, Color.White.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                    .pointerInput(activity) {
                        detectTapGestures { p ->
                            val x = p.x / size.width
                            val y = p.y / size.height
                            val r = state.tap(x, y, aspect)
                            com.tamixa.util.TamixaLog.i("InteractivePlayer", "hidden tap x=$x y=$y result=$r")
                            if (r == FormDrop.WRONG) { miss = Offset(x, y); callbacks.onWrongTry() }
                        }
                    },
            ) {
                coil3.compose.SubcomposeAsyncImage(
                    model = resolveActivityImage(apiBaseUrl, activity.imageUrl.orEmpty()),
                    contentDescription = activity.title,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
                Canvas(Modifier.fillMaxSize()) {
                    config.targets.filter { it.id in state.found }.forEach { t ->
                        val c = Offset(t.x * size.width, t.y * size.height)
                        drawCircle(TamixaColors.yellow, t.r * size.width, c, style = Stroke(5.dp.toPx()))
                        drawCircle(Color.White.copy(alpha = 0.25f), t.r * size.width, c)
                    }
                    miss?.let { drawCircle(Color(0xFFE5533D), 18.dp.toPx(), Offset(it.x * size.width, it.y * size.height), style = Stroke(4.dp.toPx())) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- coloring

/** A shape to paint; ([x], [y]) its centre and [size] its width as fractions of the picture (null = in a grid). */
@Serializable
data class ColorItem(val id: String, val shape: String = ActivityShapes.ROSE, val x: Float? = null, val y: Float? = null, val size: Float = 0.24f)

@Serializable
data class ColoringConfig(
    /** The colour every shape must get, e.g. "#E53935" (red). */
    val targetColor: String = "",
    /** Colours to choose from (should include [targetColor]). */
    val palette: List<String> = emptyList(),
    val items: List<ColorItem> = emptyList(),
    /** Colour the shapes start with. */
    val startColor: String = "#FFFFFF",
) {
    fun problems(): List<String> = buildList {
        val target = parseHexColor(targetColor)
        if (target == null) add("target colour is not a colour")
        if (palette.mapNotNull(::parseHexColor).size < 2) add("the palette needs at least 2 colours")
        if (target != null && palette.mapNotNull(::parseHexColor).none { it == target }) add("the palette doesn't contain the target colour")
        if (items.isEmpty()) add("nothing to colour")
    }
}

class ColoringState(val config: ColoringConfig) {
    private val target = parseHexColor(config.targetColor)
    private val start = parseHexColor(config.startColor) ?: Color.White
    var colors by mutableStateOf(config.items.associate { it.id to start })
        private set

    val isComplete: Boolean get() = target != null && config.items.all { colors[it.id] == target }

    /** Paints [itemId] with [color]: right colour, wrong colour (it shows, and must be repainted), or no change. */
    fun paint(itemId: String, color: Color): FormDrop {
        if (itemId !in colors || colors[itemId] == color) return FormDrop.IGNORED
        colors = colors + (itemId to color)
        return if (color == target) FormDrop.CORRECT else FormDrop.WRONG
    }
}

internal object ColoringGame : ActivityGame {
    override val type = StoryActivityType.COLOR_MATCHING
    override fun isPlayable(activity: StoryActivity) = activity.configAs(ColoringConfig.serializer())?.problems()?.isEmpty() == true
    override fun defaultInstruction() = ActivityStrings.coloring()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(ColoringConfig.serializer()) } ?: return
        val state = remember(activity) { ColoringState(config) }
        val palette = remember(config) { config.palette.mapNotNull(::parseHexColor) }
        var brush by remember(activity) { mutableStateOf<Color?>(null) }
        LaunchedEffect(state.isComplete) { if (state.isComplete) { delay(900); callbacks.onSolved(null) } }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFFFFF8E7).copy(alpha = 0.12f), RoundedCornerShape(16.dp))) {
                activity.imageUrl?.let { url ->
                    coil3.compose.SubcomposeAsyncImage(model = resolveActivityImage(apiBaseUrl, url), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                val n = config.items.size
                val cols = kotlin.math.ceil(kotlin.math.sqrt(n.toDouble())).toInt().coerceAtLeast(1)
                config.items.forEachIndexed { i, item ->
                    val cx = item.x ?: ((i % cols) + 0.5f) / cols
                    val cy = item.y ?: ((i / cols) + 0.5f) / kotlin.math.ceil(n / cols.toDouble()).toFloat()
                    val w = maxWidth * item.size.coerceIn(0.08f, 0.5f)
                    Box(
                        Modifier
                            .offset(maxWidth * cx - w / 2, maxHeight * cy - w / 2)
                            .size(w)
                            .semantics { contentDescription = item.id }
                            .clickable {
                                val c = brush ?: return@clickable
                                val r = state.paint(item.id, c)
                                com.tamixa.util.TamixaLog.i("InteractivePlayer", "paint ${item.id} result=$r")
                                if (r == FormDrop.WRONG) callbacks.onWrongTry()
                            },
                    ) { ShapeIcon(item.shape, state.colors[item.id] ?: Color.White, Modifier.fillMaxSize()) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                palette.forEach { c ->
                    Box(
                        Modifier
                            .size(if (brush == c) 58.dp else 50.dp)
                            .background(c, CircleShape)
                            .border(BorderStroke(if (brush == c) 4.dp else 2.dp, if (brush == c) TamixaColors.yellow else Color.White), CircleShape)
                            .clickable { brush = c },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- jigsaw

@Serializable
data class JigsawConfig(val rows: Int = 3, val cols: Int = 3, /** Picture width / height; 0 = square. */ val imageAspect: Float = 0f) {
    fun problems(): List<String> = buildList { if (rows !in 2..5 || cols !in 2..5) add("rows and columns must be 2 to 5") }
}

/** Tiles of a picture: [order][place] = the tile shown at that place. Starts shuffled; solved when every tile is home. */
class JigsawState(val rows: Int, val cols: Int, seed: Int = Random.nextInt()) {
    var order by mutableStateOf(shuffled(rows * cols, seed))
        private set

    val isSolved: Boolean get() = order.withIndex().all { (i, t) -> i == t }

    /** Swaps the tiles at places [a] and [b]; true when this put at least one of them home. */
    fun swap(a: Int, b: Int): Boolean {
        if (a == b || a !in order.indices || b !in order.indices) return false
        order = order.toMutableList().also { val t = it[a]; it[a] = it[b]; it[b] = t }
        return order[a] == a || order[b] == b
    }

    private companion object {
        /** A random order that isn't already solved (so there is always something to do). */
        fun shuffled(n: Int, seed: Int): List<Int> {
            val r = Random(seed)
            val solved = (0 until n).toList()
            var list: List<Int>
            do { list = solved.shuffled(r) } while (n > 1 && list == solved)
            return list
        }
    }
}

internal object JigsawGame : ActivityGame {
    override val type = StoryActivityType.JIGSAW_PUZZLE
    override fun isPlayable(activity: StoryActivity) =
        !activity.imageUrl.isNullOrBlank() && (activity.configAs(JigsawConfig.serializer()) ?: JigsawConfig()).problems().isEmpty()
    override fun defaultInstruction() = ActivityStrings.jigsaw()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(JigsawConfig.serializer()) ?: JigsawConfig() }
        val state = remember(activity) { JigsawState(config.rows, config.cols) }
        val aspect = config.imageAspect.takeIf { it > 0.2f } ?: 1f
        val url = resolveActivityImage(apiBaseUrl, activity.imageUrl.orEmpty())
        var picked by remember(activity) { mutableStateOf<Int?>(null) }
        LaunchedEffect(state.isSolved) { if (state.isSolved) { delay(1100); callbacks.onSolved(null) } }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Small preview of the finished picture to work towards.
            coil3.compose.SubcomposeAsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(width = 72.dp * aspect, height = 72.dp).border(BorderStroke(2.dp, Color.White), RoundedCornerShape(6.dp)))
            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(aspect, matchHeightConstraintsFirst = true)) {
                val boardW = maxWidth
                val boardH = maxHeight
                val tileW = boardW / config.cols
                val tileH = boardH / config.rows
                for (place in 0 until config.rows * config.cols) {
                    val tile = state.order[place]
                    val pr = place / config.cols; val pc = place % config.cols
                    val tr = tile / config.cols; val tc = tile % config.cols
                    Box(
                        Modifier
                            .offset(tileW * pc, tileH * pr)
                            .size(tileW, tileH)
                            .padding(if (state.isSolved) 0.dp else 1.5.dp)
                            .clipToBounds()
                            .border(BorderStroke(if (picked == place) 4.dp else 0.dp, TamixaColors.yellow))
                            .clickable(enabled = !state.isSolved) {
                                val first = picked
                                if (first == null) picked = place
                                else {
                                    state.swap(first, place)
                                    picked = null
                                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "jigsaw swap $first<->$place solved=${state.isSolved}")
                                }
                            },
                    ) {
                        // The whole picture, shifted so only this tile's part shows.
                        Box(Modifier.requiredSize(boardW, boardH).offset(-tileW * tc + (boardW - tileW) / 2, -tileH * tr + (boardH - tileH) / 2)) {
                            coil3.compose.SubcomposeAsyncImage(model = url, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

internal val pictureGames: List<ActivityGame> = listOf(HiddenObjectGame, ColoringGame, JigsawGame)

/**
 * Hidden object inside a story environment: the child explores the room (dragging to look around) and taps things;
 * a target prop is found (it rises and glows), any other prop wiggles (a wrong try). When the child is stuck the
 * flow raises the hint level: at 1 the remaining targets glow, at 2 the camera also glides to the next one.
 */
@Composable
private fun ImmersiveHiddenObject(
    config: HiddenObjectConfig,
    scene: com.tamixa.ui.edu.scene.SceneConfig,
    apiBaseUrl: String?,
    callbacks: ActivityCallbacks,
) {
    val props = remember(config) { com.tamixa.ui.edu.scene.ScenePropState() }
    val targets = remember(config) { config.targets.map { it.id }.toSet() }
    val complete = if (config.findAll) props.found.containsAll(targets) else props.found.isNotEmpty()
    LaunchedEffect(complete) { if (complete) { delay(1300); callbacks.onSolved(null) } }
    val hint = callbacks.hintLevel()
    LaunchedEffect(hint, props.found) {
        val left = targets - props.found
        props.highlighted = if (hint > 0) left else emptySet()
        if (hint >= 2) config.targets.firstOrNull { it.id in left }?.let { props.lookAt(it.id) }
    }
    com.tamixa.ui.edu.scene.StoryEnvironment(
        scene = scene,
        resolveUrl = { resolveActivityImage(apiBaseUrl, it) },
        props = props,
        onPropTap = { id ->
            when {
                complete || id in props.found -> {}
                id in targets -> {
                    props.found = props.found + id
                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive found $id")
                    callbacks.onProgress(props.found)
                }
                else -> {
                    props.wiggle(id)
                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive wrong prop $id")
                    callbacks.onWrongTry()
                }
            }
        },
        // Tapping empty space just looks around (no wrong try): only touching the wrong thing counts.
        onBackgroundTap = { },
        reduceMotion = com.tamixa.ui.components.platformIsReduceMotionEnabled(),
    )
}
