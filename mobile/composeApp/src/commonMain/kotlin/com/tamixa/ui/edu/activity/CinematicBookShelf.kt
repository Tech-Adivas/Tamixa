package com.tamixa.ui.edu.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.platform.PlayClip
import com.tamixa.ui.edu.CompanionLine
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive

/**
 * How the library story's book-selection activity is shown: "cinematic" = the books appear inside the library scene
 * ([CinematicBookShelfFlow]); "legacy" = the usual activity card with Tamixa. Only activities marked
 * `config.presentation = "bookshelf"` use it; every other activity is unchanged.
 */
const val libraryBookSelectionStyle = "cinematic"

/** True when [activity] should play as the cinematic bookshelf (see [libraryBookSelectionStyle]). */
fun isCinematicBookSelection(activity: StoryActivity): Boolean =
    libraryBookSelectionStyle == "cinematic" &&
        activity.type == StoryActivityType.CHOICE &&
        bookPresentation(activity) in setOf("bookshelf", "desk_books") &&
        activity.configAs(ChoiceConfig.serializer())?.problems()?.isEmpty() == true

/** The activity's `config.presentation` (how it is staged in the story), or null. */
internal fun bookPresentation(activity: StoryActivity): String? =
    runCatching { activity.config?.get("presentation")?.jsonPrimitive?.content }.getOrNull()

private enum class ShelfStage { ENTER, PLAY, OPENING, LEAVING }

/**
 * A `choice` activity played as a moment of the story: the camera slowly moves in on the library picture, the books
 * slide onto two shelves, the question is heard (a small subtitle, no character or popup), the child taps a book —
 * it lifts; a wrong one settles back while the hint plays, the right one opens. Then the books leave, the camera
 * moves back out and [onDone] lets the narration continue. Same answer data, audio and result as the card version.
 */
@Composable
internal fun CinematicBookShelfFlow(
    activity: StoryActivity,
    intro: CompanionLine,
    retry: CompanionLine?,
    success: CompanionLine?,
    apiBaseUrl: String?,
    onDone: (ActivityResult) -> Unit,
) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    // "desk_books": the books lie in one row on a desk (classroom); "bookshelf": two rows on library shelves.
    val onDesk = bookPresentation(activity) == "desk_books"
    var stage by remember(activity) { mutableStateOf(ShelfStage.ENTER) }
    var wrongTries by remember(activity) { mutableIntStateOf(0) }
    var lifted by remember(activity) { mutableStateOf<String?>(null) }
    var opened by remember(activity) { mutableStateOf<String?>(null) }
    var line by remember(activity) { mutableStateOf<CompanionLine?>(intro) }
    var lineKey by remember(activity) { mutableIntStateOf(0) }
    var voicePlaying by remember(activity) { mutableStateOf(false) }
    // A hint that is still playing is not restarted by the next wrong try.
    val say: (CompanionLine?) -> Unit = { l -> if (!(l === line && voicePlaying)) { line = l; lineKey++ } }
    val scope = rememberCoroutineScope()

    // Camera: in while the books are out, back to the plain story view at the end.
    val camera by animateFloatAsState(
        targetValue = if (stage == ShelfStage.ENTER || stage == ShelfStage.LEAVING) 1f else 1.22f,
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label = "shelfCamera",
    )
    val booksIn by animateFloatAsState(
        targetValue = if (stage == ShelfStage.PLAY || stage == ShelfStage.OPENING) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "booksIn",
    )
    LaunchedEffect(activity) {
        com.tamixa.util.TamixaLog.i("InteractivePlayer", "cinematic bookshelf start books=${config.options.size}")
        delay(450)
        stage = ShelfStage.PLAY
    }
    LaunchedEffect(stage) {
        if (stage == ShelfStage.LEAVING) {
            delay(1300)
            onDone(ActivityResult(if (wrongTries == 0) setOf(ONE_STAR) else emptySet(), skipped = false))
        }
    }

    // One voice line at a time; the right answer's praise ends the moment once it has been heard.
    key(lineKey) {
        PlayClip(
            line?.audioUrl,
            onEnded = { if (stage == ShelfStage.OPENING) scope.launch { delay(400); stage = ShelfStage.LEAVING } },
            onPlayingChange = { voicePlaying = it },
        )
    }
    // Safety net when the praise has no audio (or it fails): don't keep the child waiting.
    LaunchedEffect(stage) {
        if (stage == ShelfStage.OPENING) {
            delay(if (success?.audioUrl.isNullOrBlank()) 2200 else 12_000)
            if (stage == ShelfStage.OPENING) stage = ShelfStage.LEAVING
        }
    }

    val onPick: (ChoiceOption) -> Unit = pick@{ option ->
        if (stage != ShelfStage.PLAY || lifted != null) return@pick
        lifted = option.id
        com.tamixa.util.TamixaLog.i("InteractivePlayer", "cinematic bookshelf pick ${option.id} correct=${option.correct}")
        scope.launch {
            delay(450)
            if (option.correct) {
                opened = option.id
                stage = ShelfStage.OPENING
                say(success)
            } else {
                wrongTries++
                say(retry)
                delay(350)
                lifted = null
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF2A1B10))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        // The library scene itself, with a slow camera move towards the shelves.
        val picture = activity.imageUrl?.let { resolveActivityImage(apiBaseUrl, it) }
        if (picture != null) {
            coil3.compose.AsyncImage(
                model = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = camera
                    scaleY = camera
                    transformOrigin = if (onDesk) TransformOrigin(0.5f, 0.8f) else TransformOrigin(0.5f, 0.62f)
                },
            )
        }
        // Warm lamplight towards the bottom, so the books read clearly (no dark overlay).
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color(0x332A1B10),
                    1f to Color(0xCC2A1B10),
                ),
            ),
        )
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            val rows = config.options.chunked(if (onDesk) config.options.size.coerceAtLeast(1) else 2)
            rows.forEachIndexed { r, row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    row.forEachIndexed { c, option ->
                        val index = r * 2 + c
                        BookOnShelf(
                            option = option,
                            index = index,
                            enter = booksIn,
                            lifted = lifted == option.id,
                            opened = opened == option.id,
                            dimmed = opened != null && opened != option.id,
                            onTap = { onPick(option) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                // The wooden shelf the books stand on (a broad desk top in the classroom).
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (onDesk) 40.dp else 14.dp)
                        .graphicsLayer { alpha = booksIn }
                        .shadow(6.dp, RoundedCornerShape(3.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF9A6A3E), Color(0xFF5E3B1E))), RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.height(14.dp))
            }
            // Compact subtitle of what is being said.
            val text = line?.text?.takeIf { it.isNotBlank() }
            Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                if (text != null && stage != ShelfStage.LEAVING) {
                    Text(
                        text,
                        color = Color.White,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .background(Color(0x99000000), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

private val coverColors = listOf(
    Color(0xFF1F4E8C) to Color(0xFF14335E),
    Color(0xFF2E7D4F) to Color(0xFF1B5235),
    Color(0xFFB8642A) to Color(0xFF7E3F14),
    Color(0xFF8E2F45) to Color(0xFF5E1C2C),
)

/** One illustrated book: cover with spine, title, author and number; lifts when picked, opens when right. */
@Composable
private fun BookOnShelf(
    option: ChoiceOption,
    index: Int,
    enter: Float,
    lifted: Boolean,
    opened: Boolean,
    dimmed: Boolean,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val lines = option.label.split('\n').map { it.trim() }.filter { it.isNotBlank() }
    val title = lines.firstOrNull().orEmpty()
    val details = lines.drop(1).joinToString("\n")
    val (top, bottom) = coverColors[index % coverColors.size]
    val lift by animateFloatAsState(if (lifted || opened) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "lift")
    val cover = remember { Animatable(0f) }
    LaunchedEffect(opened) { if (opened) cover.animateTo(-150f, tween(900, easing = FastOutSlowInEasing)) }
    // Each book arrives a little after the one before, sliding up from below the shelf.
    val arrive = ((enter * 1.6f) - index * 0.2f).coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier
            .aspectRatio(0.72f)
            .graphicsLayer {
                translationY = (1f - arrive) * 260f - lift * 36f
                alpha = arrive * (if (dimmed) 0.45f else 1f)
                val s = 1f + 0.1f * lift
                scaleX = s
                scaleY = s
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTap),
    ) {
        // Pages, seen when the cover swings open.
        Box(
            Modifier.fillMaxSize().shadow(10.dp, RoundedCornerShape(6.dp))
                .background(Color(0xFFFFF7E6), RoundedCornerShape(6.dp))
                .padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                Text("☀️ 🪐 🌍", fontSize = 18.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                repeat(5) { Box(Modifier.fillMaxWidth(if (it % 2 == 0) 0.9f else 0.7f).height(3.dp).background(Color(0x33000000))) }
            }
            if (opened) Text("⭐", fontSize = 28.sp, modifier = Modifier.align(Alignment.BottomCenter))
        }
        // The cover, hinged on its spine.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = cover.value
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    cameraDistance = 14f * density
                    alpha = if (cover.value < -95f) 0f else 1f
                }
                .shadow(if (lifted) 16.dp else 8.dp, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(Brush.verticalGradient(listOf(top, bottom)), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)),
        ) {
            // Spine.
            Box(Modifier.fillMaxHeight().width(10.dp).background(Color.Black.copy(alpha = 0.28f)))
            Column(
                Modifier.fillMaxSize().padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    title,
                    color = Color(0xFFFFF3D6),
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(option.emoji.ifBlank { "📘" }, fontSize = 26.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    details,
                    color = Color(0xFFF5C24C),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                )
            }
        }
    }
}
