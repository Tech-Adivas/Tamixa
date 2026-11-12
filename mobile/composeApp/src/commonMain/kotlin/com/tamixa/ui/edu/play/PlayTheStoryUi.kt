package com.tamixa.ui.edu.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.network.ApiConfig
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.edu.InteractiveChoice
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.edu.StoryEnding
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay

/** Choices that can be tapped in the picture (each has a usable [InteractiveChoice.area]). */
fun List<InteractiveChoice>.allHaveTapAreas(): Boolean = isNotEmpty() && all { it.area?.isValid == true }

/**
 * The decision moment of "Play the story". The character's inner thought ([thought], e.g. "shall I go and search for
 * the rain bell?") shows in a thought bubble with their picture, above the scene picture. Each option glows softly
 * over its object in the picture and says what it is (its [InteractiveChoice.label]); the child taps one and the story
 * continues with it. The picture is drawn uncropped so the areas ([InteractiveChoice.area]) line up on every screen.
 */
@Composable
fun DecisionPicture(
    imageUrl: String,
    choices: List<InteractiveChoice>,
    onChoice: (InteractiveChoice) -> Unit,
    /** The picture couldn't be loaded: the caller shows the choices another way so the child isn't stuck. */
    onImageFailed: () -> Unit,
    modifier: Modifier = Modifier,
    /** The character's inner question; null / blank hides the bubble. */
    thought: String? = null,
    /** Who is thinking (picture or first letter in the bubble). */
    thinker: StoryCharacter? = null,
    /** "Play as me": the child's cartoon instead of the character's picture. */
    thinkerOverride: Any? = null,
    apiBaseUrl: String? = null,
) {
    var answered by remember(choices) { mutableStateOf(false) }
    var pictureSize by remember(imageUrl) { mutableStateOf<Size?>(null) }
    val reduceMotion = platformIsReduceMotionEnabled()
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduceMotion) appear.animateTo(1f, tween(durationMillis = 450)) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = appear.value }
            .padding(vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        thought?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
            ThoughtBubble(text = text, thinker = thinker, apiBaseUrl = apiBaseUrl, override = thinkerOverride)
            Spacer(Modifier.size(16.dp))
        }
        val ratio = pictureSize?.takeIf { it.width > 0f && it.height > 0f }?.let { it.width / it.height } ?: (4f / 3f)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1f)) {
            coil3.compose.AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
                onState = { state ->
                    when (state) {
                        is coil3.compose.AsyncImagePainter.State.Success -> pictureSize = state.painter.intrinsicSize
                        is coil3.compose.AsyncImagePainter.State.Error -> onImageFailed()
                        else -> Unit
                    }
                },
            )
            // Options only once the picture's real shape is known (before that they could sit in the wrong place).
            if (pictureSize != null) {
                // Each option glows softly (a pulsing outline) over its object. Reduce motion: a steady outline.
                val glow = if (reduceMotion) {
                    0.75f
                } else {
                    androidx.compose.animation.core.rememberInfiniteTransition(label = "decisionGlow").animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
                        ),
                        label = "decisionGlowAlpha",
                    ).value
                }
                val glowShape = RoundedCornerShape(16.dp)
                choices.forEach { choice ->
                    val area = choice.area ?: return@forEach
                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .offset(x = maxWidth * area.x, y = maxHeight * area.y)
                            .size(width = maxWidth * area.w, height = maxHeight * area.h)
                            .background(TamixaColors.warmOrange.copy(alpha = 0.10f * glow), glowShape)
                            .border(5.dp, TamixaColors.warmOrange.copy(alpha = 0.35f * glow), glowShape)
                            .padding(3.dp)
                            .border(2.dp, Color.White.copy(alpha = 0.9f * glow), glowShape)
                            .clip(glowShape)
                            .semantics(mergeDescendants = true) { role = Role.Button }
                            .clickable(
                                enabled = !answered,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(color = Color.White),
                            ) {
                                answered = true
                                onChoice(choice)
                            },
                    ) {
                        // What this option is, in words (e.g. "ride out through the palace gate").
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, lineHeight = 18.sp),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            modifier = Modifier
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(12.dp))
                                .border(1.dp, TamixaColors.warmOrange.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Every choice has its own picture. */
fun List<InteractiveChoice>.allHaveImages(): Boolean = isNotEmpty() && all { !it.imageUrl.isNullOrBlank() }

/**
 * The decision moment of "Play the story", as a premium pop-up dialog. The story pauses behind a dim veil and a
 * glowing dialog pops up: the character in their thinking pose (`poses.thinking`, else their portrait) gently bobs and
 * tilts with thought dots, their inner question appears in a cloud, and the options slide out as two big cards —
 * each with its picture (or a coloured illustrated placeholder) and what it is in words. If the child
 * waits, the cards take turns to wiggle. The tapped card zooms with a ✓ while the other fades, then the story goes on.
 * Reduce motion: everything simply appears and the choice continues at once.
 */
@Composable
fun DecisionCards(
    choices: List<InteractiveChoice>,
    onChoice: (InteractiveChoice) -> Unit,
    thought: String?,
    thinker: StoryCharacter?,
    /** "Play as me": the child's cartoon (thinking) instead of the character's pictures. */
    thinkerOverride: Any? = null,
    apiBaseUrl: String?,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    var picked by remember(choices) { mutableStateOf<Int?>(null) }
    // Step by step: veil + dialog, then the thinking character, the thought, and the options one after the other.
    val veil = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val dialogIn = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val thinkerIn = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val optionsIn = remember(choices) { choices.map { Animatable(if (reduceMotion) 1f else 0f) } }
    LaunchedEffect(choices) {
        if (reduceMotion) return@LaunchedEffect
        veil.animateTo(1f, tween(durationMillis = 300))
        dialogIn.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
        thinkerIn.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        delay(200)
        optionsIn.forEach { a -> a.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) }
    }
    // The child is waiting: after a few seconds the cards take turns to wiggle ("tap me!").
    var nudge by remember(choices) { mutableStateOf(-1) }
    LaunchedEffect(choices, picked) {
        if (reduceMotion || picked != null || choices.size < 2) return@LaunchedEffect
        delay(DECISION_NUDGE_AFTER_MS)
        var i = 0
        while (picked == null) {
            nudge = i % choices.size
            delay(900)
            nudge = -1
            delay(1500)
            i++
        }
    }
    // After a tap: the chosen card celebrates for a moment, then the story continues.
    LaunchedEffect(picked) {
        val p = picked ?: return@LaunchedEffect
        if (!reduceMotion) delay(DECISION_CELEBRATE_MS)
        choices.getOrNull(p)?.let(onChoice)
    }
    val loop = androidx.compose.animation.core.rememberInfiniteTransition(label = "decision")
    val glow = if (reduceMotion) 0.75f else loop.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "glow",
    ).value
    val thinkingUrl = remember(thinker, apiBaseUrl) {
        (thinker?.poses?.get(THINKING_POSE)?.takeIf { it.isNotBlank() } ?: thinker?.imageUrl?.takeIf { it.isNotBlank() })
            ?.let { raw -> apiBaseUrl?.let { ApiConfig.resolveCoverUrl(it, raw) } ?: raw }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            // The paused story stays visible (the player blurs it) behind a light veil, a little darker at the
            // bottom so the floating options read well.
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.12f * veil.value), Color.Black.copy(alpha = 0.55f * veil.value)),
                ),
            )
            // Taps on the veil do nothing (the story is waiting for a decision).
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        // A little below the middle of the screen (not stuck to the bottom edge).
        contentAlignment = androidx.compose.ui.BiasAlignment(horizontalBias = 0f, verticalBias = 0.35f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = dialogIn.value.coerceIn(0f, 1f)
                    // Pops up from the bottom of the screen.
                    val s = 0.85f + 0.15f * dialogIn.value
                    scaleX = s
                    scaleY = s
                    translationY = (1f - dialogIn.value) * 120.dp.toPx()
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
        ) {
          // The thinking character ("… is thinking") pops up above the options. No thought box: the narration has
          // just said the question; screen readers still hear it.
          Box(
              modifier = Modifier
                  .fillMaxWidth()
                  .semantics(mergeDescendants = false) {
                      thought?.trim()?.takeIf { it.isNotEmpty() }?.let { contentDescription = it }
                  },
          ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    // No box behind: the options float over the blurred story.
                    .padding(top = DECISION_CHARACTER_HEIGHT + 10.dp)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                // Two compact cards side by side, not the full screen width.
                modifier = Modifier.fillMaxWidth(0.86f).widthIn(max = 380.dp).height(IntrinsicSize.Max),
            ) {
                choices.forEachIndexed { i, choice ->
                    val p = optionsIn.getOrNull(i)?.value ?: 1f
                    // Left option slides in from the left, right one from the right.
                    val fromX = when {
                        choices.size == 1 -> 0f
                        i < (choices.size - 1) / 2f -> -1f
                        i > (choices.size - 1) / 2f -> 1f
                        else -> 0f
                    }
                    val selection = when (picked) {
                        null -> 0f
                        i -> 1f
                        else -> -1f
                    }
                    val selectAnim by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = selection,
                        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(dampingRatio = 0.5f),
                        label = "select$i",
                    )
                    val wiggle by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (nudge == i) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium),
                        label = "nudge$i",
                    )
                    DecisionOptionCard(
                        choice = choice,
                        index = i,
                        apiBaseUrl = apiBaseUrl,
                        glow = glow,
                        chosen = picked == i,
                        enabled = picked == null && p > 0.9f,
                        onClick = { picked = i },
                        modifier = (if (choices.size == 1) Modifier.fillMaxWidth(0.62f) else Modifier.weight(1f))
                            .fillMaxHeight()
                            .graphicsLayer {
                                val faded = (-selectAnim).coerceAtLeast(0f)
                                val chosen = selectAnim.coerceAtLeast(0f)
                                alpha = p.coerceIn(0f, 1f) * (1f - 0.65f * faded)
                                val s = (0.4f + 0.6f * p) * (1f + 0.06f * chosen - 0.06f * faded + 0.04f * wiggle)
                                scaleX = s
                                scaleY = s
                                rotationZ = 3f * wiggle * (if (i % 2 == 0) -1f else 1f)
                                translationX = fromX * (1f - p) * size.width * 0.8f
                            },
                    )
                }
            }
            }
            ThinkingCharacter(
                pictureModel = thinkerOverride ?: thinkingUrl,
                name = thinker?.name,
                loop = loop,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = thinkerIn.value.coerceIn(0f, 1f)
                        val s = 0.5f + 0.5f * thinkerIn.value
                        scaleX = s
                        scaleY = s
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    },
            )
          }
        }
    }
}

private const val THINKING_POSE = "thinking"
/** How tall the thinking character block (picture + tag) is. */
private val DECISION_CHARACTER_HEIGHT = 168.dp
private const val DECISION_NUDGE_AFTER_MS = 5_000L
private const val DECISION_CELEBRATE_MS = 650L

/** Card accents, by option position: warm orange, sky blue, then gold / teal for more options. */
private val optionAccents = listOf(
    Color(0xFFFF8A3D),
    Color(0xFF4FC3F7),
    Color(0xFFFFC94D),
    Color(0xFF4DD0A8),
)

/**
 * The character thinking: their picture in a gold ring on a soft pulsing halo, gently bobbing and tilting, with
 * thought dots rising one after the other and a name tag below.
 */
@Composable
private fun ThinkingCharacter(
    pictureModel: Any?,
    name: String?,
    loop: androidx.compose.animation.core.InfiniteTransition,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val bob = if (reduceMotion) 0f else loop.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "bob",
    ).value
    val tilt = if (reduceMotion) 0f else loop.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            tween(durationMillis = 2300, easing = FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "tilt",
    ).value
    // 0..3: how many thought dots are showing (rises one by one, then starts again).
    val dots = if (reduceMotion) 3f else loop.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(tween(durationMillis = 1800)),
        label = "dots",
    ).value
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(modifier = Modifier.size(width = 180.dp, height = 138.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(136.dp)
                    .graphicsLayer {
                        translationY = bob * 5.dp.toPx()
                        rotationZ = tilt * 4f
                    }
                    .background(
                        Brush.radialGradient(
                            listOf(TamixaColors.goldAccent.copy(alpha = 0.55f), TamixaColors.warmOrange.copy(alpha = 0.18f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            ) {
                val face = Modifier
                    .size(110.dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .background(TamixaColors.purple)
                    .border(4.dp, Brush.linearGradient(listOf(TamixaColors.goldAccent, TamixaColors.warmOrange)), CircleShape)
                if (pictureModel != null) {
                    coil3.compose.AsyncImage(model = pictureModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = face)
                } else {
                    val n = name?.trim().orEmpty()
                    val initial = if (n.length > 1 && !n[1].isLetter()) n.take(2) else n.take(1)
                    Box(face, contentAlignment = Alignment.Center) {
                        Text(initial.ifEmpty { "🤔" }, color = Color.White, style = MaterialTheme.typography.displaySmall)
                    }
                }
            }
            // Thought dots rising from the head, top right.
            listOf(Triple(7.dp, 128.dp, 26.dp), Triple(13.dp, 142.dp, 12.dp), Triple(19.dp, 158.dp, 0.dp))
                .forEachIndexed { i, (dotSize, x, y) ->
                    val shown = (dots - i).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .offset(x = x, y = y)
                            .size(dotSize)
                            .graphicsLayer {
                                alpha = shown
                                scaleX = 0.5f + 0.5f * shown
                                scaleY = 0.5f + 0.5f * shown
                            }
                            .background(Color.White, CircleShape),
                    )
                }
        }
        // "Arulvendhan is thinking…" (just "thinking…" without a name).
        run {
            Text(
                text = "🤔 " + Strings.playIsThinking(name?.trim()?.takeIf { it.isNotEmpty() }),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                color = Color(0xFF2A1A05),
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .background(Brush.horizontalGradient(listOf(TamixaColors.goldAccent, TamixaColors.warmOrange)), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * One option: its picture (a soft colour wash until it loads) and what it is in words, with a
 * numbered badge in the option's colour and a soft glow. A chosen card shows a ✓. A missing or failed picture leaves
 * the colour wash and the words, so the child is never stuck.
 */
@Composable
private fun DecisionOptionCard(
    choice: InteractiveChoice,
    index: Int,
    apiBaseUrl: String?,
    glow: Float,
    chosen: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = optionAccents[index % optionAccents.size]
    // Cards glow in turn (one bright while the other dims), so the eye moves between them.
    val myGlow = if (index % 2 == 0) glow else 1.35f - glow
    val shape = RoundedCornerShape(22.dp)
    val url = remember(choice.imageUrl, apiBaseUrl) {
        choice.imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let { raw -> apiBaseUrl?.let { ApiConfig.resolveCoverUrl(it, raw) } ?: raw }
    }
    var failed by remember(url) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .shadow((6f + 10f * myGlow).dp, shape, ambientColor = accent, spotColor = accent)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xD92A2142), Color(0xE61A1428))))
            .border(if (chosen) 4.dp else 2.dp, accent.copy(alpha = if (chosen) 1f else 0.45f + 0.55f * myGlow), shape)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(color = accent),
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), TamixaColors.purple))),
        ) {
            if (url != null && !failed) {
                coil3.compose.AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { failed = true },
                )
            }
            // Number badge, top left.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(8.dp)
                    .size(26.dp)
                    .shadow(4.dp, CircleShape)
                    .background(accent, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            ) {
                Text("${index + 1}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            if (chosen) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(52.dp)
                        .shadow(8.dp, CircleShape)
                        .background(Color(0xFF2EBD6B), CircleShape)
                        .border(3.dp, Color.White, CircleShape),
                ) {
                    Text("✓", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp)
                }
            }
        }
        // Just the picture and the decision in words.
        Text(
            text = choice.label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
            color = Color.White,
            maxLines = 7,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}


/** The character's inner thought, with their picture: what they are wondering before the child decides. */
@Composable
private fun ThoughtBubble(text: String, thinker: StoryCharacter?, apiBaseUrl: String?, override: Any? = null) {
    val url = remember(thinker?.imageUrl, apiBaseUrl) {
        thinker?.imageUrl?.takeIf { it.isNotBlank() }?.let { raw -> apiBaseUrl?.let { ApiConfig.resolveCoverUrl(it, raw) } ?: raw }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(thinker?.name, text).joinToString(": ") },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(52.dp).clip(CircleShape).background(TamixaColors.purple),
        ) {
            if (override != null || url != null) {
                coil3.compose.AsyncImage(model = override ?: url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                val name = thinker?.name?.trim().orEmpty()
                val initial = if (name.length > 1 && !name[1].isLetter()) name.take(2) else name.take(1)
                Text(initial.ifEmpty { "💭" }, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        // Little thought-bubble dots between the face and the cloud.
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
            Box(Modifier.size(6.dp).background(Color.White, CircleShape))
            Spacer(Modifier.size(3.dp))
            Box(Modifier.size(10.dp).background(Color.White, CircleShape))
        }
        Text(
            text = "💭 $text",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
            color = Color(0xFF2A2140),
            modifier = Modifier
                .weight(1f)
                .background(Color.White, RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

/**
 * The child turns into [character]: the picture grows inside a glowing ring while the narrator's line
 * ([StoryCharacter.transformText], or "Now you are …!") is shown. Tap to skip; ends by itself.
 */
@Composable
fun TransformationOverlay(
    character: StoryCharacter,
    apiBaseUrl: String?,
    /** "Play as me": the child's cartoon instead of the character's picture. */
    pictureOverride: Any? = null,
    onDone: () -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val grow = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var finished by remember { mutableStateOf(false) }
    val finish = { if (!finished) { finished = true; onDone() } }
    LaunchedEffect(character.id) {
        if (!reduceMotion) grow.animateTo(1f, tween(durationMillis = 1400, easing = FastOutSlowInEasing))
        delay(if (reduceMotion) 2600 else 1400)
        finish()
    }
    val line = character.transformText.trim().ifEmpty { Strings.playTransformDefault(character.name) }
    val url = remember(character.imageUrl, apiBaseUrl) {
        character.imageUrl.takeIf { it.isNotBlank() }?.let { raw -> apiBaseUrl?.let { ApiConfig.resolveCoverUrl(it, raw) } ?: raw }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(TamixaColors.purple, Color(0xFF0B0F1E))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() }
            .semantics { contentDescription = line },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        val s = 0.4f + 0.6f * grow.value
                        scaleX = s
                        scaleY = s
                        rotationZ = (1f - grow.value) * -25f
                        alpha = 0.3f + 0.7f * grow.value
                    }
                    .background(
                        Brush.radialGradient(listOf(TamixaColors.warmOrange.copy(alpha = 0.9f), Color.Transparent)),
                        CircleShape,
                    ),
            ) {
                val inner = Modifier.size(170.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f))
                if (pictureOverride != null || url != null) {
                    coil3.compose.AsyncImage(model = pictureOverride ?: url, contentDescription = null, contentScale = ContentScale.Crop, modifier = inner)
                } else {
                    Box(inner, contentAlignment = Alignment.Center) {
                        // First letter; Tamil letters with a vowel sign are 2 chars (same rule as the story intro).
                        val initial = character.name.trim().let { n -> if (n.length > 1 && !n[1].isLetter()) n.take(2) else n.take(1) }
                        Text(initial, color = Color.White, style = MaterialTheme.typography.displaySmall)
                    }
                }
            }
            Spacer(Modifier.size(28.dp))
            Text(
                text = line,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 32.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = grow.value },
            )
        }
    }
}

/**
 * End of a run: the ending found, how many of the story's endings the child has found, and the shared moments —
 * whose side of each the child has heard — with "play as …" for the characters not played yet.
 */
@Composable
fun PlayEndingCard(
    ending: StoryEnding?,
    endingsFound: Int,
    endingsTotal: Int,
    moments: List<MomentViews>,
    progress: PlayProgress,
    currentCharacterId: String?,
    otherCharacters: List<StoryCharacter>,
    onPlayAs: (characterId: String) -> Unit,
    onPlayAgain: () -> Unit,
    onDone: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E2A32),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(16.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🌟", fontSize = 40.sp)
                Text(
                    text = ending?.title?.takeIf { it.isNotBlank() } ?: Strings.playEndingFound(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                if (endingsTotal > 0) {
                    Text(
                        text = Strings.playEndingsFound(endingsFound.coerceAtMost(endingsTotal), endingsTotal),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TamixaColors.warmOrange,
                    )
                }
                if (moments.isNotEmpty()) {
                    Text(
                        text = Strings.playMomentsTitle(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    moments.forEach { m -> MomentRow(m, progress, currentCharacterId, onPlayAs) }
                }
                otherCharacters.forEach { c ->
                    Button(
                        onClick = { onPlayAs(c.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TamixaColors.warmOrange, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(Strings.storyIntroPlayAs(c.name), fontWeight = FontWeight.Bold) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onPlayAgain, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text(Strings.playAgain(), color = Color.White)
                    }
                    OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text(Strings.playDone(), color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MomentRow(
    views: MomentViews,
    progress: PlayProgress,
    currentCharacterId: String?,
    onPlayAs: (String) -> Unit,
) {
    val seen = progress.momentsSeen[views.moment.id].orEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (views.moment.title.isNotBlank()) {
            Text(views.moment.title, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        views.characters.forEach { c ->
            val wasSeen = c.id in seen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = c.id != currentCharacterId) { onPlayAs(c.id) }
                    .padding(horizontal = 6.dp),
            ) {
                Text(if (wasSeen) "👁️" else "❔", fontSize = 18.sp)
                Spacer(Modifier.size(8.dp))
                Text(c.name, color = Color.White, modifier = Modifier.weight(1f))
                Text(
                    if (wasSeen) Strings.playMomentSeen() else Strings.playMomentNotSeen(),
                    color = if (wasSeen) TamixaColors.mintGreen else Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
