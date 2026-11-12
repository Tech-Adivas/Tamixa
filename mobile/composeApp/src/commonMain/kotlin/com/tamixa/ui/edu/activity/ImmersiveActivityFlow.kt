package com.tamixa.ui.edu.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.platform.PlayClip
import com.tamixa.ui.edu.CompanionLine
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.companion.CompanionCharacter
import com.tamixa.ui.edu.companion.CompanionMood
import com.tamixa.ui.edu.scene.ConfettiBurst
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Stage { INTRO, PLAY, SUCCESS, COMPLETION }

/** No progress for this long while searching: the companion thinks and the game shows a hint. */
private const val HINT_AFTER_MS = 12_000L

/** Highest hint level (1 = the targets glow, 2 = the camera also glides to one). */
private const val MAX_HINT = 2

private val Gold = Color(0xFFFFC94D)
private val GlassTop = Color(0xCC2A1E3A)
private val GlassBottom = Color(0xB31A1426)

/**
 * An activity played inside the story world: the game draws the full-screen environment and the companion lives in
 * it — she introduces the challenge (speaking, mouth moving while her line is audible), watches while the child
 * explores, encourages after a wrong try, thinks and hints when the child is stuck, and celebrates the find. One
 * companion voice at a time (a new line replaces the previous one), and the story narration stays paused throughout.
 *
 * Over the world sits a light HUD: where the child is in the story ([chapter]), the things to find (the game's
 * [ActivityGame.goals], ticked off as they are found), a hint button, a button to hear the companion again, and —
 * for optional activities after enough wrong tries — a skip button. Solving shows a star award.
 */
@Composable
internal fun ImmersiveActivityFlow(
    activity: StoryActivity,
    game: ActivityGame,
    intro: CompanionLine,
    retry: CompanionLine?,
    success: CompanionLine?,
    completion: CompanionLine?,
    apiBaseUrl: String?,
    onDone: (ActivityResult) -> Unit,
    chapter: Pair<Int, Int>? = null,
) {
    val reduceMotion = com.tamixa.ui.components.platformIsReduceMotionEnabled()
    val scope = rememberCoroutineScope()
    var stage by remember(activity) { mutableStateOf(Stage.INTRO) }
    var wrongTries by remember(activity) { mutableIntStateOf(0) }
    var stars by remember(activity) { mutableStateOf<Set<String>>(emptySet()) }
    var hintLevel by remember(activity) { mutableIntStateOf(0) }
    var lastProgressAt by remember(activity) { mutableLongStateOf(0L) }
    var tick by remember(activity) { mutableLongStateOf(0L) }
    val goals = remember(activity) { runCatching { game.goals(activity) }.getOrDefault(emptyList()) }
    var done by remember(activity) { mutableStateOf<Set<String>>(emptySet()) }
    /** What the companion is saying now (one line at a time) and whether it is audible. */
    var line by remember(activity) { mutableStateOf<CompanionLine?>(intro) }
    /** The last thing she said, for the "hear again" button. */
    var lastLine by remember(activity) { mutableStateOf<CompanionLine?>(intro) }
    var lineKey by remember(activity) { mutableIntStateOf(0) }
    var speaking by remember(activity) { mutableStateOf(false) }
    var reacting by remember(activity) { mutableStateOf<CompanionMood?>(null) }
    val tamixa = intro.speaker
    val say: (CompanionLine?) -> Unit = { l -> line = l; lineKey++; if (l != null) lastLine = l }

    // Cinematic entrance: from dark, the camera pushes into the scene; leaving fades back to the story.
    val enter = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val finish: (ActivityResult) -> Unit = { r ->
        scope.launch {
            com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive done skipped=${r.skipped} stars=${r.stars.size}")
            if (!reduceMotion) enter.animateTo(0f, tween(450))
            onDone(r)
        }
    }
    val giveHint: (String) -> Unit = { why ->
        if (hintLevel < MAX_HINT) hintLevel++
        lastProgressAt = tick
        reacting = CompanionMood.THINKING
        com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive hint level=$hintLevel ($why)")
    }
    // Stuck while searching: think, then hint (the game reads hintLevel).
    androidx.compose.runtime.DisposableEffect(Unit) {
        com.tamixa.util.TamixaLog.d("InteractivePlayer", "immersive flow shown")
        onDispose { com.tamixa.util.TamixaLog.d("InteractivePlayer", "immersive flow gone") }
    }
    LaunchedEffect(stage) {
        com.tamixa.util.TamixaLog.d("InteractivePlayer", "immersive stage=$stage")
        if (stage != Stage.PLAY) return@LaunchedEffect
        lastProgressAt = tick
        while (true) {
            delay(1000); tick += 1000
            if (tick - lastProgressAt >= HINT_AFTER_MS && hintLevel < MAX_HINT) giveHint("idle")
        }
    }
    LaunchedEffect(reacting, lineKey) {
        if (reacting != null && reacting != CompanionMood.CELEBRATING) { delay(3200); reacting = null }
    }
    // Derived states (not plain values): they are read inside the subcomposed world/HUD lambdas, which must update
    // when they change — a captured plain value left the companion stuck in her intro pose.
    val mood by remember(activity) {
        derivedStateOf {
            when (stage) {
                Stage.INTRO -> CompanionMood.IDLE
                Stage.PLAY -> reacting ?: CompanionMood.LISTENING
                Stage.SUCCESS -> CompanionMood.CELEBRATING
                Stage.COMPLETION -> CompanionMood.IDLE
            }
        }
    }
    key(lineKey) {
        PlayClip(line?.audioUrl, onPlayingChange = { speaking = it })
    }
    val callbacks = remember(activity) {
        ActivityCallbacks(
            onWrongTry = {
                wrongTries++
                lastProgressAt = tick
                reacting = CompanionMood.ENCOURAGING
                say(retry ?: CompanionLine(Strings.interactiveActivityTryAgain(), null, tamixa))
                com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive wrong try #$wrongTries")
            },
            onSolved = { s ->
                if (stage == Stage.PLAY) {
                    stars = s ?: if (wrongTries == 0) setOf(ONE_STAR) else emptySet()
                    stage = Stage.SUCCESS
                    reacting = CompanionMood.CELEBRATING
                    say(success ?: CompanionLine(Strings.interactiveTeachDefaultPraise(), null, tamixa))
                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive solved wrong=$wrongTries stars=${stars.size}")
                }
            },
            onProgress = { d ->
                done = d
                lastProgressAt = tick
                hintLevel = 0
                reacting = CompanionMood.ENCOURAGING
                com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive progress ${d.size}/${goals.size}")
            },
            hintLevel = { hintLevel },
        )
    }
    val skippable by remember(activity) { derivedStateOf { !activity.required && activity.maxTries > 0 && wrongTries >= activity.maxTries } }
    // While the child plays, the companion steps back (smaller) so she covers less of the world.
    val companionScale by animateFloatAsState(if (stage == Stage.PLAY) 0.72f else 1f, tween(600), label = "companionScale")

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        val companionW = (maxWidth * 0.36f).coerceAtMost(220.dp)
        // The world.
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = enter.value
                val s = 1.12f - 0.12f * enter.value
                scaleX = s; scaleY = s
            },
        ) {
            game.Play(activity, apiBaseUrl, callbacks)
            // Before the child starts, the world is to look at, not to touch.
            if (stage != Stage.PLAY) Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { })
        }
        if (stage == Stage.SUCCESS) ConfettiBurst()

        // ---- HUD (top): story progress + help buttons, the things to find, the instruction.
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = enter.value }
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (chapter != null) ChapterChip(chapter.first, chapter.second)
                Spacer(Modifier.weight(1f))
                if (stage == Stage.PLAY && skippable) {
                    GlassPill(text = Strings.interactiveActivitySkip(), onClick = {
                        com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive skip after $wrongTries wrong tries")
                        finish(ActivityResult(emptySet(), skipped = true))
                    })
                }
                if (stage == Stage.PLAY) {
                    RoundGlassButton(Icons.Filled.Lightbulb, ActivityStrings.hint(), active = hintLevel > 0, reduceMotion = reduceMotion) { giveHint("button") }
                }
                RoundGlassButton(
                    Icons.AutoMirrored.Filled.VolumeUp, ActivityStrings.replayVoice(),
                    active = speaking, reduceMotion = reduceMotion, enabled = lastLine != null,
                ) {
                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive replay voice")
                    say(lastLine)
                }
            }
            AnimatedVisibility(
                visible = goals.isNotEmpty() && stage != Stage.INTRO,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut(),
            ) {
                GoalTray(goals, done, reduceMotion) { resolveActivityImage(apiBaseUrl, it) }
            }
            AnimatedVisibility(visible = stage == Stage.PLAY, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
                GlassPill(text = activity.instructions.trim().ifBlank { game.defaultInstruction() })
            }
        }

        // Star award when solved.
        AnimatedVisibility(
            visible = stage == Stage.SUCCESS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center).offset(y = (-48).dp),
        ) {
            StarAward(earned = stars.isNotEmpty(), reduceMotion = reduceMotion)
        }

        // The companion, standing in the bottom-left of the world, with her speech bubble.
        if (tamixa != null) {
            AnimatedVisibility(
                visible = enter.value > 0.3f,
                enter = slideInHorizontally(tween(700)) { -it } + fadeIn(),
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 4.dp, bottom = 8.dp),
            ) {
                CompanionCharacter(
                    character = tamixa,
                    mood = mood,
                    speaking = speaking,
                    resolveUrl = { resolveActivityImage(apiBaseUrl, it) },
                    modifier = Modifier
                        .size(width = companionW, height = companionW * 1.35f)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 1f)
                            scaleX = companionScale; scaleY = companionScale
                        },
                    reduceMotion = reduceMotion,
                )
            }
        }
        val shownW = companionW * companionScale
        val bubble = line?.text?.takeIf { it.isNotBlank() && (stage != Stage.PLAY || reacting == CompanionMood.ENCOURAGING || speaking) }
        AnimatedVisibility(
            visible = bubble != null,
            enter = fadeIn() + scaleIn(initialScale = 0.6f, transformOrigin = TransformOrigin(0f, 1f)),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = shownW * 0.62f, end = 14.dp, bottom = shownW * 1.05f + 8.dp),
        ) {
            SpeechBubble(text = bubble.orEmpty(), speaker = tamixa?.name)
        }

        // Big glowing action button (start / continue), bottom-right — never a plain card.
        val action: Pair<String, () -> Unit>? = when (stage) {
            Stage.INTRO -> activity.startLabel.trim().ifBlank { Strings.interactiveActivityStart() } to {
                com.tamixa.util.TamixaLog.i("InteractivePlayer", "immersive start")
                stage = Stage.PLAY; say(null)
            }
            Stage.SUCCESS -> Strings.interactiveDoubtContinue() to {
                if (completion != null) { stage = Stage.COMPLETION; say(completion) } else finish(ActivityResult(stars, skipped = false))
            }
            Stage.COMPLETION -> Strings.interactiveDoubtContinue() to { finish(ActivityResult(stars, skipped = false)) }
            Stage.PLAY -> null
        }
        if (action != null) {
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 26.dp)) {
                GlowButton(text = action.first, onClick = action.second, reduceMotion = reduceMotion)
            }
        }
    }
}

/** Frosted glass background shared by the HUD pieces. */
private fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape): Modifier =
    this
        .shadow(8.dp, shape)
        .background(Brush.verticalGradient(listOf(GlassTop, GlassBottom)), shape)
        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), shape)

/** Frosted pill for short guidance over the world. */
@Composable
private fun GlassPill(text: String, onClick: (() -> Unit)? = null) {
    Box(
        Modifier
            .glass(RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick).semantics { role = Role.Button } else Modifier)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
    }
}

/** Where the child is in the story: a book icon, "Scene 2 / 13" and a thin progress bar. */
@Composable
private fun ChapterChip(index: Int, total: Int) {
    val fraction = (index.toFloat() / total).coerceIn(0f, 1f)
    Row(
        Modifier.glass(RoundedCornerShape(50)).padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.AutoStories, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(ActivityStrings.chapter(index, total), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Box(Modifier.width(72.dp).height(4.dp).background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))) {
                Box(Modifier.fillMaxHeight().width(72.dp * fraction).background(Brush.horizontalGradient(listOf(Color(0xFFFFE27A), Color(0xFFFFB300))), RoundedCornerShape(50)))
            }
        }
    }
}

/** Round frosted icon button; [active] makes it glow (hint in use, voice playing). */
@Composable
private fun RoundGlassButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    reduceMotion: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "hudButton").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "hudButtonPulse",
    )
    val glow = if (!active) 0f else if (reduceMotion) 0.6f else pulse
    Box(
        Modifier
            .size(48.dp)
            .graphicsLayer { val s = 1f + 0.06f * glow; scaleX = s; scaleY = s }
            .shadow((6 + 10 * glow).dp, CircleShape, ambientColor = Gold, spotColor = Gold)
            .background(
                if (active) Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFF0A000)))
                else Brush.verticalGradient(listOf(GlassTop, GlassBottom)),
                CircleShape,
            )
            .border(BorderStroke(1.5.dp, Color.White.copy(alpha = if (active) 0.85f else 0.4f)), CircleShape)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button; contentDescription = label }
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Color(0xFF3A2200) else Color.White, modifier = Modifier.size(24.dp))
    }
}

/** The things to find: greyed silhouettes that light up with a gold ring and a tick once found. */
@Composable
private fun GoalTray(goals: List<ActivityGoal>, done: Set<String>, reduceMotion: Boolean, resolveUrl: (String) -> String?) {
    Row(
        Modifier.glass(RoundedCornerShape(22.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        goals.forEach { g -> key(g.id) { GoalSlot(g, g.id in done, reduceMotion, resolveUrl) } }
        if (goals.size > 1) {
            Text(
                ActivityStrings.found(done.size, goals.size), color = Gold,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

private val greyscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun GoalSlot(goal: ActivityGoal, found: Boolean, reduceMotion: Boolean, resolveUrl: (String) -> String?) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(found) {
        if (!found || reduceMotion) return@LaunchedEffect
        pop.snapTo(1.45f)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 260f))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.widthIn(max = 84.dp).semantics { contentDescription = goal.label.ifBlank { goal.id } },
    ) {
        Box(
            Modifier
                .size(54.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .background(
                    if (found) Brush.radialGradient(listOf(Color(0xFFFFF3C4), Color(0x33FFC94D)))
                    else Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))),
                    CircleShape,
                )
                .border(BorderStroke(if (found) 2.5.dp else 1.dp, if (found) Gold else Color.White.copy(alpha = 0.35f)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val url = goal.imageUrl?.let(resolveUrl)
            if (url != null) {
                coil3.compose.AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (found) null else greyscale,
                    modifier = Modifier.size(40.dp).alpha(if (found) 1f else 0.55f),
                )
            } else {
                Text("?", color = Color.White, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            }
            if (found) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF43A047),
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(20.dp).background(Color.White, CircleShape),
                )
            }
        }
        if (goal.label.isNotBlank()) {
            Text(
                goal.label, color = if (found) Gold else Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

/** A big gold star springing in (or a softer one when the child needed retries), with a line under it. */
@Composable
private fun StarAward(earned: Boolean, reduceMotion: Boolean) {
    val scale = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val spin = remember { Animatable(if (reduceMotion) 0f else -40f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 200f)) }
        spin.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 120f))
    }
    val shine by rememberInfiniteTransition(label = "starShine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "starShinePulse",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(132.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value; rotationZ = spin.value }
                .background(Brush.radialGradient(listOf(Gold.copy(alpha = 0.55f + 0.25f * (if (reduceMotion) 0.5f else shine)), Color.Transparent)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Star, contentDescription = null,
                tint = if (earned) Color(0xFFFFC107) else Color(0xFFFFE9A8),
                modifier = Modifier.size(104.dp),
            )
        }
        Box(Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(
                if (earned) ActivityStrings.starEarned() else ActivityStrings.solved(),
                color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            )
        }
    }
}

/** Comic speech bubble attached to the companion (tail at the bottom-left, towards her). */
@Composable
private fun SpeechBubble(text: String, speaker: String?) {
    Column(
        Modifier
            .widthIn(max = 320.dp)
            .shadow(10.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 4.dp))
            .background(Color(0xFFFFFDF7), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 4.dp))
            .border(BorderStroke(2.5.dp, Color(0xFF3B2A4A)), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 4.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        speaker?.let { Text(it, color = TamixaColors.purple, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)) }
        Text(text, color = Color(0xFF241A2E), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 22.sp))
    }
}

/** A glossy, glowing, gently pulsing action button (start / continue). */
@Composable
private fun GlowButton(text: String, onClick: () -> Unit, reduceMotion: Boolean) {
    val pulse by rememberInfiniteTransition(label = "glowButton").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowPulse",
    )
    val glow = if (reduceMotion) 0.5f else pulse
    Box(
        Modifier
            .graphicsLayer { val s = 1f + 0.04f * glow; scaleX = s; scaleY = s }
            .shadow((10 + 10 * glow).dp, RoundedCornerShape(50), ambientColor = Color(0xFFFFC94D), spotColor = Color(0xFFFFB300))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFE27A), Color(0xFFFFB300), Color(0xFFF08A00))), RoundedCornerShape(50))
            .border(BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .heightIn(min = 56.dp)
            .padding(horizontal = 26.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color(0xFF3A2200), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
    }
}
