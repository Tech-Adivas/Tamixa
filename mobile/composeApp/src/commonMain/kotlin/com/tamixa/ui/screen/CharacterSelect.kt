package com.tamixa.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamixa.network.ApiConfig
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Turntable angles drawn in Admin ("5. Character select 360°"): `poses.turn_0` (front) … `poses.turn_315`. */
private val TURN_ANGLES = (0 until 360 step 45).toList()

/** Idle greeting (waving hi / shaking feathers): `poses.hello_1..3` played in this order, then back to the front. */
private val GREETING_ORDER = listOf(1, 2, 3, 2, 3, 2, 1)

/** Layers behind a flat (no turntable) figure that give it thickness while it turns, like a stand-up figure. */
private const val EDGE_LAYERS = 6

private fun resolveUrl(raw: String?, apiBaseUrl: String?): String? = raw?.trim()?.takeIf { it.isNotBlank() }
    ?.let { apiBaseUrl?.let { base -> ApiConfig.resolveCoverUrl(base, it) } ?: it }

/**
 * Dark game-lobby backdrop for the character select step: drawn full screen (behind the top bar and the buttons), over
 * the app background, so the character stands in a dim hall under a spotlight.
 */
@Composable
fun CharacterSelectBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF0B0620).copy(alpha = 0.82f),
                0.55f to Color(0xFF1A0F3A).copy(alpha = 0.70f),
                1f to Color(0xFF05030F).copy(alpha = 0.92f),
            ),
        )
        // Vignette: the corners fall into darkness.
        drawRect(
            Brush.radialGradient(
                0f to Color.Transparent,
                0.65f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.65f),
                center = Offset(size.width / 2f, size.height * 0.45f),
                radius = maxOf(size.width, size.height) * 0.75f,
            ),
        )
    }
}

/**
 * Game-style character select: one character at a time, big and full body, standing free on a lit platform (no card or
 * frame). Drag the character to spin it round (it keeps spinning with the flick and then turns back to face the
 * child); swipe the stage, use the side arrows or tap a face in the roster for another character. The character shown
 * is the one chosen ([onSelect] follows [index]).
 *
 * With the 360° pictures (`poses.turn_*`) the spin flips through the 8 drawn angles. Without them the character's
 * picture turns as a thick stand-up figure, bright from every side.
 */
@Composable
fun CharacterSelectStage(
    characters: List<StoryCharacter>,
    index: Int,
    onIndexChange: (Int) -> Unit,
    selectedId: String?,
    onSelect: (String) -> Unit,
    apiBaseUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (characters.isEmpty()) return
    val count = characters.size
    val current = index.coerceIn(0, count - 1)
    var direction by remember { mutableStateOf(1) }
    val goTo: (Int) -> Unit = { target ->
        if (target != current) {
            direction = if (target > current) 1 else -1
            onIndexChange(target)
        }
    }
    val go: (Int) -> Unit = { step ->
        direction = step
        onIndexChange(((current + step) % count + count) % count)
    }
    // Like a game lobby: the character on the stage is the one you play.
    LaunchedEffect(current, characters) {
        val id = characters[current].id
        if (id != selectedId) onSelect(id)
    }
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    Box(
        modifier = modifier
            // Swipes on the stage (not on the character, who spins instead) change the character.
            .pointerInput(count) {
                if (count < 2) return@pointerInput
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (abs(total) > swipeThresholdPx) go(if (total < 0) 1 else -1) },
                    onHorizontalDrag = { change, dx -> change.consume(); total += dx },
                )
            },
    ) {
        Spotlight(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    (slideInHorizontally(tween(420)) { w -> w * direction / 2 } + fadeIn(tween(320)) +
                        scaleIn(tween(420), initialScale = 0.86f)) togetherWith
                        (slideOutHorizontally(tween(320)) { w -> -w * direction / 2 } + fadeOut(tween(220)) +
                            scaleOut(tween(320), targetScale = 0.86f))
                },
                label = "characterSelect",
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { i ->
                val character = characters[i]
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                    CharacterFigure(
                        character = character,
                        selected = character.id == selectedId,
                        apiBaseUrl = apiBaseUrl,
                        onTap = { onSelect(character.id) },
                        // Room for the side arrows; the figure keeps its shape inside this space.
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 40.dp),
                    )
                    CharacterNamePlate(character = character)
                }
            }
            Text(
                text = Strings.characterSelectTurnHint(),
                style = MaterialTheme.typography.labelLarge,
                color = TamixaColors.cream.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (count > 1) {
                CharacterRoster(
                    characters = characters,
                    current = current,
                    apiBaseUrl = apiBaseUrl,
                    onPick = goTo,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        if (count > 1) {
            StageArrow(left = true, onClick = { go(-1) }, modifier = Modifier.align(Alignment.CenterStart))
            StageArrow(left = false, onClick = { go(1) }, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** A soft cone of light from above onto the platform, slowly breathing. */
@Composable
private fun Spotlight(modifier: Modifier) {
    val pulse = rememberInfiniteTransition(label = "spotlight")
    val strength by pulse.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "spotStrength",
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val top = 0f
        val floorY = size.height * 0.66f
        val beam = Path().apply {
            moveTo(cx - size.width * 0.08f, top)
            lineTo(cx + size.width * 0.08f, top)
            lineTo(cx + size.width * 0.42f, floorY)
            lineTo(cx - size.width * 0.42f, floorY)
            close()
        }
        drawPath(
            beam,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.16f * strength),
                1f to TamixaColors.warmOrange.copy(alpha = 0.04f * strength),
                startY = top,
                endY = floorY,
            ),
        )
        // Warm halo behind the character.
        drawCircle(
            Brush.radialGradient(
                0f to TamixaColors.purple.copy(alpha = 0.45f * strength),
                1f to Color.Transparent,
                center = Offset(cx, size.height * 0.42f),
                radius = size.width * 0.55f,
            ),
            radius = size.width * 0.55f,
            center = Offset(cx, size.height * 0.42f),
        )
    }
}

/** Big game-style name with a short line about the character underneath. */
@Composable
private fun CharacterNamePlate(character: StoryCharacter) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 24.dp, end = 24.dp),
    ) {
        Text(
            text = character.name,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                shadow = Shadow(color = TamixaColors.warmOrange.copy(alpha = 0.7f), blurRadius = 18f),
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        character.about.trim().takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = TamixaColors.cream.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** Row of faces at the bottom (like a game roster): tap one to bring that character onto the stage. */
@Composable
private fun CharacterRoster(
    characters: List<StoryCharacter>,
    current: Int,
    apiBaseUrl: String?,
    onPick: (Int) -> Unit,
    modifier: Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        characters.forEachIndexed { i, character ->
            val active = i == current
            val scale by animateFloatAsState(if (active) 1.15f else 1f, label = "rosterScale")
            val face = remember(character, apiBaseUrl) {
                resolveUrl(character.imageUrl, apiBaseUrl)
                    ?: resolveUrl(character.poses["turn_0"], apiBaseUrl)
                    ?: resolveUrl(character.popImageUrl, apiBaseUrl)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape)
                    .background(TamixaColors.purple.copy(alpha = 0.9f))
                    .border(
                        width = if (active) 3.dp else 1.dp,
                        color = if (active) TamixaColors.warmOrange else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape,
                    )
                    .clickable(onClickLabel = character.name) { onPick(i) }
                    .semantics {
                        role = Role.Tab
                        selected = active
                        contentDescription = character.name
                    },
            ) {
                if (face != null) {
                    coil3.compose.AsyncImage(
                        model = face,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (active) 1f else 0.6f },
                    )
                } else {
                    Text(
                        text = character.name.trim().take(2),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun StageArrow(left: Boolean, onClick: () -> Unit, modifier: Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = 2.dp)
            .size(48.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
        ) {
            Icon(
                imageVector = if (left) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (left) Strings.characterSelectPrevious() else Strings.characterSelectNext(),
                tint = Color.White,
            )
        }
    }
}

/**
 * The character standing free on a lit platform, with a faint reflection on the floor. Drag to spin: a flick keeps it
 * turning, then it slows down, rests a moment and turns back to face the child. With the 360° pictures it flips through
 * the 8 drawn angles (and greets now and then while facing the front); without them the picture turns as a thick
 * stand-up figure. All turntable frames are stacked and only one is shown, so they load once and never flicker.
 */
@Composable
private fun CharacterFigure(
    character: StoryCharacter,
    selected: Boolean,
    apiBaseUrl: String?,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val turnUrls = remember(character, apiBaseUrl) { TURN_ANGLES.map { resolveUrl(character.poses["turn_$it"], apiBaseUrl) } }
    val helloUrls = remember(character, apiBaseUrl) { (1..3).map { resolveUrl(character.poses["hello_$it"], apiBaseUrl) } }
    // Without a turntable: a full-body cut-out spun as a stand-up figure — the front 360° frame (`turn_0`, drawn alone
    // in Admin as "Front full-body") or the pop-up picture — else the portrait (its edges fade into the stage).
    val cutout = remember(character, apiBaseUrl) { turnUrls[0] ?: resolveUrl(character.popImageUrl, apiBaseUrl) }
    val portrait = remember(character, apiBaseUrl) { resolveUrl(character.imageUrl, apiBaseUrl) }
    val flatUrl = cutout ?: portrait
    val flatIsCutout = cutout != null
    // Flipping through drawn angles needs at least two of them; only the front = the stand-up spin above.
    val hasTurntable = turnUrls.count { it != null } >= 2
    val hasGreeting = hasTurntable && helloUrls.all { it != null }

    val scope = rememberCoroutineScope()
    val angle = remember(character.id) { Animatable(0f) }
    var interacting by remember(character.id) { mutableStateOf(false) }
    var settleJob by remember(character.id) { mutableStateOf<Job?>(null) }
    var greetingFrame by remember(character.id) { mutableStateOf(0) }
    val density = LocalDensity.current
    // A drag across about the figure's width turns the character once round.
    val degreesPerPx = with(density) { 360f / 300.dp.toPx() }
    val velocityTracker = remember { VelocityTracker() }

    // Which angle picture is shown: the nearest drawn angle to the current turn.
    val turnIndex = run {
        val raw = ((angle.value / 45f).roundToInt() % 8 + 8) % 8
        if (turnUrls[raw] != null) raw else TURN_ANGLES.indices
            .filter { turnUrls[it] != null }
            .minByOrNull { minOf(abs(it - raw), 8 - abs(it - raw)) } ?: 0
    }
    val facingFront = !interacting && abs(angle.value % 360f) < 1f

    // Idle greeting while facing the front: wave hi / shake feathers, then rest a moment.
    LaunchedEffect(character.id, hasGreeting, facingFront) {
        greetingFrame = 0
        if (!hasGreeting || !facingFront) return@LaunchedEffect
        delay(700)
        while (true) {
            for (f in GREETING_ORDER) {
                greetingFrame = f
                delay(230)
            }
            greetingFrame = 0
            delay(2600)
        }
    }

    // Idle life: a breathing bob, and (flat figures) a slow sway so it reads as standing in space.
    val idle = rememberInfiniteTransition(label = "characterIdle")
    val bob by idle.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val sway by idle.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sway",
    )
    val swayAmount by animateFloatAsState(if (facingFront && !hasTurntable) 1f else 0f, tween(600), label = "swayAmount")
    val glow by animateFloatAsState(if (selected) 1f else 0f, label = "selectGlow")

    // The flick slows down; turntable figures stop on a drawn angle; after a rest it turns back to the front.
    fun settle(velocity: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            angle.animateDecay(velocity, exponentialDecay(frictionMultiplier = 1.6f))
            if (hasTurntable) angle.animateTo((angle.value / 45f).roundToInt() * 45f, spring())
            delay(2200)
            angle.animateTo((angle.value / 360f).roundToInt() * 360f, tween(900, easing = FastOutSlowInEasing))
            angle.snapTo(0f)
        }
    }

    val shown: String? = when {
        greetingFrame > 0 && hasGreeting -> helloUrls[greetingFrame - 1]
        hasTurntable -> turnUrls[turnIndex]
        else -> flatUrl
    }
    val frames = remember(turnUrls, helloUrls) { (turnUrls + helloUrls).filterNotNull().distinct() }
    // Turntable: a little turn between two drawn angles so the spin feels continuous.
    val inBetween = if (hasTurntable) (angle.value - (angle.value / 45f).roundToInt() * 45f) * 0.5f else 0f
    val flatAngle = angle.value + sway * swayAmount

    val figure: @Composable BoxScope.(Boolean) -> Unit = { reflection ->
        if (hasTurntable) {
            frames.forEach { url ->
                coil3.compose.AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        alpha = if (url == shown) 1f else 0f
                        rotationY = inBetween
                        cameraDistance = 14f * density.density
                    },
                )
            }
        } else if (flatUrl != null) {
            FlatTurningFigure(url = flatUrl, isCutout = flatIsCutout, angle = flatAngle, plain = reflection)
        } else if (!reflection) {
            FlatInitials(name = character.name, angle = flatAngle)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = listOf(character.name, character.about).filter { it.isNotBlank() }.joinToString(". ")
            }
            .pointerInput(character.id) { detectTapGestures(onTap = { onTap() }) }
            // Dragging the character spins it (and is not a swipe to the next character).
            .pointerInput(character.id) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        interacting = true
                        settleJob?.cancel()
                        velocityTracker.resetTracking()
                        scope.launch { angle.stop() }
                    },
                    onDragEnd = {
                        interacting = false
                        val v = -velocityTracker.calculateVelocity().x * degreesPerPx
                        settle(v.coerceIn(-1440f, 1440f))
                    },
                    onDragCancel = {
                        interacting = false
                        settle(0f)
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch { angle.snapTo(angle.value - dx * degreesPerPx) }
                    },
                )
            },
    ) {
        Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.aspectRatio(0.8f)) {
            LobbyPlatform(glow = glow, modifier = Modifier.fillMaxWidth().aspectRatio(3.2f))
            // Floor reflection: the figure mirrored under its feet, fading out.
            if (hasTurntable || flatIsCutout) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(bottom = 18.dp)
                        .graphicsLayer {
                            scaleY = -1f
                            translationY = size.height - bob * density.density
                            alpha = 0.28f
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(0.62f to Color.Transparent, 1f to Color.Black),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) { figure(true) }
            }
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    // The feet stand on the middle of the platform.
                    .padding(bottom = 18.dp)
                    .graphicsLayer { translationY = bob * density.density },
            ) { figure(false) }
        }
    }
}

/**
 * A flat picture turned in 3D, bright from every side (only lightly shaded edge-on). A full-body cut-out stands free
 * like a thick stand-up figure ([EDGE_LAYERS] dark copies behind it give it an edge while it turns); a portrait (its
 * own background, often a round bust) is shown as a glowing round medallion ([PortraitMedallion]). [plain] draws it
 * without the edge layers (for the floor reflection).
 */
@Composable
private fun BoxScope.FlatTurningFigure(url: String, isCutout: Boolean, angle: Float, plain: Boolean) {
    val density = LocalDensity.current
    val a = ((angle % 360f) + 360f) % 360f
    val rad = a * PI.toFloat() / 180f
    // Stays bright all the way round (front and back); only a light shade while it is edge-on.
    val light = 0.86f + 0.14f * abs(cos(rad))
    val lit = remember(light) { ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(light, light, light, 1f) }) }
    val edgeStepPx = with(density) { 1.6.dp.toPx() } * sin(rad)
    if (!isCutout) {
        PortraitMedallion(url = url, angle = angle, lit = lit, edgeStepPx = edgeStepPx)
        return
    }
    val edge = remember { ColorFilter.tint(Color(0xFF241338), BlendMode.SrcIn) }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 10f * density.density
            },
    ) {
        if (!plain) {
            for (i in EDGE_LAYERS downTo 1) {
                CutoutImage(url = url, colorFilter = edge, modifier = Modifier.graphicsLayer { translationX = edgeStepPx * i })
            }
        }
        CutoutImage(url = url, colorFilter = lit, modifier = Modifier)
    }
}

@Composable
private fun CutoutImage(url: String, colorFilter: ColorFilter?, modifier: Modifier) {
    coil3.compose.AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        colorFilter = colorFilter,
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * A portrait as a premium round medallion floating a little above the platform: a soft pulsing halo behind it, a
 * slowly turning orange–gold–purple ring, a glossy shine, and a coin-like edge while it is spun round.
 */
@Composable
private fun BoxScope.PortraitMedallion(url: String, angle: Float, lit: ColorFilter, edgeStepPx: Float) {
    val density = LocalDensity.current
    val shine = rememberInfiniteTransition(label = "medallion")
    val ringTurn by shine.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "ringTurn",
    )
    val pulse by shine.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloPulse",
    )
    val ringColors = remember {
        listOf(TamixaColors.warmOrange, Color(0xFFFFD27A), TamixaColors.purple, Color(0xFFFF8FB1), TamixaColors.warmOrange)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .align(Alignment.Center)
            .fillMaxWidth(0.8f)
            .aspectRatio(1f)
            // Floats a little above the platform.
            .graphicsLayer { translationY = -38f * density.density },
    ) {
        // Halo behind the medallion (stays still while it turns).
        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.45f; scaleY = 1.45f }) {
            drawCircle(
                Brush.radialGradient(
                    0f to TamixaColors.warmOrange.copy(alpha = 0.55f * pulse),
                    0.45f to TamixaColors.purple.copy(alpha = 0.35f * pulse),
                    1f to Color.Transparent,
                ),
            )
        }
        // The medallion itself turns like a coin.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = angle
                    cameraDistance = 10f * density.density
                },
        ) {
            // Coin edge, seen while it turns.
            for (i in EDGE_LAYERS downTo 1) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationX = edgeStepPx * i }
                        .clip(CircleShape)
                        .background(Color(0xFF8A4B1F).compositeOver(Color.Black.copy(alpha = 0.3f))),
                )
            }
            // Glowing ring.
            Canvas(Modifier.fillMaxSize()) {
                rotate(ringTurn) { drawCircle(Brush.sweepGradient(ringColors)) }
            }
            coil3.compose.AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = lit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A0F3A)),
            )
            // Glossy shine across the top.
            Canvas(Modifier.fillMaxSize().padding(5.dp).clip(CircleShape)) {
                drawRect(
                    Brush.linearGradient(
                        0f to Color.White.copy(alpha = 0.22f),
                        0.4f to Color.Transparent,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
            }
        }
    }
}

/** No picture at all: the initials, big and glowing, turning like the stand-up figure. */
@Composable
private fun BoxScope.FlatInitials(name: String, angle: Float) {
    val density = LocalDensity.current
    Text(
        text = name.trim().take(2),
        style = MaterialTheme.typography.displayLarge.copy(
            fontWeight = FontWeight.Black,
            shadow = Shadow(color = TamixaColors.warmOrange, blurRadius = 24f),
        ),
        color = Color.White,
        modifier = Modifier
            .align(Alignment.Center)
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 10f * density.density
                scaleX = 1.6f
                scaleY = 1.6f
            },
    )
}

/**
 * Lobby platform under the character's feet: a soft shadow, a lit oval and a ring that turns bright orange when the
 * character is chosen ([glow] 0..1), with a slowly orbiting spark.
 */
@Composable
private fun LobbyPlatform(glow: Float, modifier: Modifier) {
    val pulse = rememberInfiniteTransition(label = "platform")
    val ring by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ring",
    )
    val orbit by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "orbit",
    )
    Canvas(modifier = modifier) {
        val accent = TamixaColors.warmOrange
        // Light pool on the floor.
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.10f + 0.10f * glow).compositeOver(accent.copy(alpha = 0.25f + 0.45f * glow)),
                    Color.Transparent,
                ),
                center = center,
                radius = size.width / 2f,
            ),
        )
        // Contact shadow under the feet.
        val shadowW = size.width * 0.42f
        val shadowH = size.height * 0.32f
        drawOval(
            color = Color.Black.copy(alpha = 0.5f),
            topLeft = Offset(center.x - shadowW / 2f, center.y - shadowH / 2f),
            size = Size(shadowW, shadowH),
        )
        // Ring: faint when not chosen, bright and pulsing when chosen.
        val ringW = size.width * 0.78f
        val ringH = size.height * 0.62f
        drawOval(
            color = if (glow > 0f) accent.copy(alpha = (0.35f + 0.65f * glow) * (if (glow > 0.5f) ring else 1f))
            else Color.White.copy(alpha = 0.22f),
            topLeft = Offset(center.x - ringW / 2f, center.y - ringH / 2f),
            size = Size(ringW, ringH),
            style = Stroke(width = (2f + 3f * glow) * density),
        )
        // A spark running round the ring.
        val spark = Offset(center.x + cos(orbit) * ringW / 2f, center.y + sin(orbit) * ringH / 2f)
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.9f * (0.4f + 0.6f * glow)), Color.Transparent),
                center = spark,
                radius = 10f * density,
            ),
            radius = 10f * density,
            center = spark,
        )
    }
}
