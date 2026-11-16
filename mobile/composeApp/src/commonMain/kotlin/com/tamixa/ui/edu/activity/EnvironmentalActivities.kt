package com.tamixa.ui.edu.activity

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Story-embedded activities (library story): the activity's game is played inside a piece of the story world — a
 * computer monitor, a library map board, a paper form on the counter, a desk calendar, a project board — over the
 * scene picture with a gentle camera move, instead of a card with Tamixa. Chosen by the activity's
 * `config.presentation`; [libraryBookSelectionStyle] = "legacy" turns all of it off (the card is the fallback).
 * The games themselves (search, map, form, calendar, planets) and their answers are unchanged.
 */
internal val environmentPresentations = setOf(
    "monitor", "shelf_map", "counter_form", "desk_calendar", "project_board",
    // Rice story (விதையிலிருந்து உணவு வரை).
    "field_choice", "canal_gates", "crop_pick", "nursery_bed",
    // City story (குட்டி நகரத்தின் பெரிய சாகசம்).
    "traffic_signal", "road_steps", "city_map", "park_choice", "phone_dial", "lost_card", "waste_bins", "kit_pick", "paddy_rows", "growth_timeline", "rice_mill", "kitchen_plate",
)

internal fun isEnvironmentalActivity(activity: StoryActivity): Boolean =
    libraryBookSelectionStyle != "legacy" && bookPresentation(activity) in environmentPresentations

/** Camera move on the scene picture: zoom towards ([originX], [originY]) and an optional sideways pan. */
private class SceneLook(val zoom: Float, val originX: Float, val originY: Float, val pan: Float = 0f)

private fun lookOf(presentation: String?): SceneLook = when (presentation) {
    "monitor" -> SceneLook(1.35f, 0.55f, 0.45f)
    "shelf_map" -> SceneLook(1.18f, 0.5f, 0.5f, pan = -0.08f)
    "counter_form" -> SceneLook(1.25f, 0.5f, 0.75f)
    "desk_calendar" -> SceneLook(1.3f, 0.8f, 0.4f)
    "field_choice" -> SceneLook(1.15f, 0.5f, 0.55f, pan = 0.07f)
    "canal_gates" -> SceneLook(1.3f, 0.5f, 0.7f)
    "crop_pick" -> SceneLook(1.25f, 0.5f, 0.75f)
    "nursery_bed", "paddy_rows" -> SceneLook(1.3f, 0.5f, 0.8f)
    "growth_timeline" -> SceneLook(1.12f, 0.5f, 0.5f, pan = -0.06f)
    "rice_mill" -> SceneLook(1.3f, 0.6f, 0.55f)
    "kitchen_plate" -> SceneLook(1.3f, 0.45f, 0.6f)
    "traffic_signal" -> SceneLook(1.3f, 0.7f, 0.35f)
    "road_steps" -> SceneLook(1.2f, 0.5f, 0.75f)
    "city_map" -> SceneLook(1.15f, 0.5f, 0.5f, pan = 0.07f)
    "park_choice" -> SceneLook(1.2f, 0.4f, 0.6f, pan = -0.05f)
    "phone_dial" -> SceneLook(1.3f, 0.5f, 0.5f)
    "lost_card" -> SceneLook(1.25f, 0.5f, 0.7f)
    "waste_bins" -> SceneLook(1.25f, 0.6f, 0.7f)
    "kit_pick" -> SceneLook(1.2f, 0.5f, 0.6f)
    else -> SceneLook(1.2f, 0.5f, 0.6f)
}

private enum class EnvStage { ENTER, PLAY, SOLVED, LEAVING }

@Composable
internal fun EnvironmentalActivityFlow(
    activity: StoryActivity,
    game: ActivityGame,
    intro: CompanionLine,
    retry: CompanionLine?,
    success: CompanionLine?,
    apiBaseUrl: String?,
    onDone: (ActivityResult) -> Unit,
) {
    val presentation = bookPresentation(activity)
    // The scene picture is the backdrop here; the game itself plays without it (no second copy inside the object).
    val gameActivity = remember(activity) { activity.copy(imageUrl = null) }
    val look = remember(presentation) { lookOf(presentation) }
    var stage by remember(activity) { mutableStateOf(EnvStage.ENTER) }
    var wrongTries by remember(activity) { mutableIntStateOf(0) }
    var stars by remember(activity) { mutableStateOf<Set<String>>(emptySet()) }
    var line by remember(activity) { mutableStateOf<CompanionLine?>(intro) }
    var lineKey by remember(activity) { mutableIntStateOf(0) }
    // True while a voice line is audible: a hint that is still playing is not restarted by the next wrong try
    // (restarting builds a new audio player each time, which made quick wrong drops stutter).
    var voicePlaying by remember(activity) { mutableStateOf(false) }
    val say: (CompanionLine?) -> Unit = { l -> if (!(l === line && voicePlaying)) { line = l; lineKey++ } }
    val scope = rememberCoroutineScope()

    val focus by animateFloatAsState(
        if (stage == EnvStage.PLAY || stage == EnvStage.SOLVED) 1f else 0f,
        tween(1300, easing = FastOutSlowInEasing),
        label = "envCamera",
    )
    val objectIn by animateFloatAsState(
        if (stage == EnvStage.PLAY || stage == EnvStage.SOLVED) 1f else 0f,
        tween(800, delayMillis = if (stage == EnvStage.PLAY) 300 else 0, easing = FastOutSlowInEasing),
        label = "envObject",
    )
    LaunchedEffect(activity) {
        com.tamixa.util.TamixaLog.i("InteractivePlayer", "environment start type=${activity.type} presentation=$presentation")
        delay(400)
        stage = EnvStage.PLAY
    }
    LaunchedEffect(stage) {
        when (stage) {
            // Safety net when the praise has no audio (or it fails).
            EnvStage.SOLVED -> {
                delay(if (success?.audioUrl.isNullOrBlank()) 3000 else 14_000)
                if (stage == EnvStage.SOLVED) stage = EnvStage.LEAVING
            }
            EnvStage.LEAVING -> {
                delay(1300)
                onDone(ActivityResult(stars, skipped = false))
            }
            else -> Unit
        }
    }
    key(lineKey) {
        PlayClip(
            line?.audioUrl,
            onEnded = { if (stage == EnvStage.SOLVED) scope.launch { delay(700); stage = EnvStage.LEAVING } },
            onPlayingChange = { voicePlaying = it },
        )
    }
    val callbacks = remember(activity) {
        ActivityCallbacks(
            onWrongTry = {
                wrongTries++
                com.tamixa.util.TamixaLog.i("InteractivePlayer", "environment wrong try #$wrongTries")
                say(retry)
            },
            onSolved = { gameStars ->
                if (stage == EnvStage.PLAY) {
                    stars = gameStars ?: if (wrongTries == 0) setOf(ONE_STAR) else emptySet()
                    com.tamixa.util.TamixaLog.i("InteractivePlayer", "environment solved wrong=$wrongTries stars=${stars.size}")
                    stage = EnvStage.SOLVED
                    say(success)
                }
            },
        )
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF2A1B10))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        val width = maxWidth
        activity.imageUrl?.let { resolveActivityImage(apiBaseUrl, it) }?.let { picture ->
            coil3.compose.AsyncImage(
                model = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val s = 1f + (look.zoom - 1f) * focus
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(look.originX, look.originY)
                    translationX = look.pan * focus * size.width
                },
            )
        }
        // Warm light towards the bottom so the object reads clearly (no dark full-screen overlay).
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color.Transparent, 0.5f to Color(0x332A1B10), 1f to Color(0xBB2A1B10)),
            ),
        )
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                val solved = stage == EnvStage.SOLVED || stage == EnvStage.LEAVING
                when (presentation) {
                    "monitor" -> MonitorObject(objectIn, solved) { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "shelf_map" -> MapBoardObject(objectIn, width.value, "🗺️  நூலக வரைபடம் · Library Map") { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "city_map" -> MapBoardObject(objectIn, width.value, "🗺️  குட்டி நகர வரைபடம்") { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "counter_form" -> CounterFormObject(objectIn, solved, "நூலகம்\n✔ LIB\n05-08-2026") { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "lost_card" -> CounterFormObject(objectIn, solved, "குட்டி\nநகரம்\n✔ பாதுகாப்பு") { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "traffic_signal" -> TrafficSignalObject(gameActivity, objectIn, callbacks)
                    "phone_dial" -> PhoneDialObject(gameActivity, objectIn, callbacks)
                    "park_choice" -> FieldChoiceObject(gameActivity, objectIn, callbacks)
                    "kit_pick" -> CropPickObject(gameActivity, objectIn, callbacks)
                    "road_steps", "waste_bins" ->
                        FarmBoardObject(presentation.orEmpty(), objectIn, solved) { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "desk_calendar" -> DeskCalendarObject(objectIn) { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    "field_choice" -> FieldChoiceObject(gameActivity, objectIn, callbacks)
                    "canal_gates" -> CanalGatesObject(gameActivity, objectIn, callbacks)
                    "crop_pick" -> CropPickObject(gameActivity, objectIn, callbacks)
                    "nursery_bed", "paddy_rows", "growth_timeline", "rice_mill", "kitchen_plate" ->
                        FarmBoardObject(presentation.orEmpty(), objectIn, solved) { game.Play(gameActivity, apiBaseUrl, callbacks) }
                    else -> ProjectBoardObject(objectIn, solved) { game.Play(gameActivity, apiBaseUrl, callbacks) }
                }
            }
            Subtitle(line?.text?.takeIf { stage != EnvStage.LEAVING })
        }
    }
}

@Composable
private fun Subtitle(text: String?) {
    Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.Center) {
        if (!text.isNullOrBlank()) {
            Text(
                text, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.background(Color(0x99000000), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** The library computer: a monitor fades up and "switches on"; the catalogue runs on its screen. */
@Composable
private fun MonitorObject(shown: Float, solved: Boolean, content: @Composable () -> Unit) {
    val power by animateFloatAsState(if (shown > 0.6f) 1f else 0f, tween(500), label = "monitorPower")
    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = shown
            val s = 0.86f + 0.14f * shown
            scaleX = s
            scaleY = s
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .shadow(14.dp, RoundedCornerShape(18.dp))
                .background(Color(0xFF2B303A), RoundedCornerShape(18.dp))
                .padding(10.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF0F2236), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF3B6FE0).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(12.dp)
                    .graphicsLayer { alpha = power },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📚  நூலக கணினி · Library Catalogue", color = Color(0xFF9CC3FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (solved) Text("✔", color = Color(0xFF6EE7B7), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF3B6FE0).copy(alpha = 0.4f)))
                Box(Modifier.padding(top = 8.dp)) { content() }
            }
        }
        // Monitor stand.
        Box(Modifier.width(26.dp).height(22.dp).background(Color(0xFF3A3F4A)))
        Box(Modifier.width(120.dp).height(8.dp).background(Color(0xFF3A3F4A), RoundedCornerShape(4.dp)))
    }
}

/** The library map on a wooden board, sliding in from the side as the camera pans along the shelves. */
@Composable
private fun MapBoardObject(shown: Float, widthDp: Float, title: String, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = (1f - shown) * widthDp * density * 0.9f
                alpha = shown
                rotationZ = (1f - shown) * 4f
            }
            .shadow(14.dp, RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF7A5232), Color(0xFF4E321C))), RoundedCornerShape(14.dp))
            .border(3.dp, Color(0xFFB38A55), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Column {
            Text(
                title, color = Color(0xFFFFE7A3), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally).background(Color(0xFF8C6A2E), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Box(Modifier.padding(top = 8.dp)) { content() }
        }
    }
}

/** The borrowing slip slides across the counter; when it is complete the library stamp comes down on it. */
@Composable
private fun CounterFormObject(shown: Float, solved: Boolean, stampText: String, content: @Composable () -> Unit) {
    val stamp by animateFloatAsState(if (solved) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "stamp")
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .graphicsLayer {
                    translationY = (1f - shown) * 900f
                    rotationZ = -3f * (1f - shown)
                    alpha = shown
                },
        ) {
            content()
            if (stamp > 0.01f) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(96.dp)
                        .graphicsLayer {
                            val s = 2.2f - 1.2f * stamp
                            scaleX = s
                            scaleY = s
                            rotationZ = -14f
                            alpha = stamp.coerceIn(0f, 1f)
                        }
                        .border(4.dp, Color(0xCCC0392B), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stampText, color = Color(0xCCC0392B), fontSize = 12.sp, lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // The counter top the slip lies on.
        Box(
            Modifier.fillMaxWidth().height(18.dp).padding(top = 6.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF9A6A3E), Color(0xFF5E3B1E))), RoundedCornerShape(4.dp)),
        )
    }
}

/** A desk calendar that flips open from its binding rings. */
@Composable
private fun DeskCalendarObject(shown: Float, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().graphicsLayer {
            rotationX = -80f * (1f - shown)
            transformOrigin = TransformOrigin(0.5f, 0f)
            cameraDistance = 16f * density
            alpha = shown
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Binding rings.
        Row(horizontalArrangement = Arrangement.spacedBy(70.dp)) {
            repeat(3) { Box(Modifier.size(width = 10.dp, height = 22.dp).background(Color(0xFFB0B4BC), RoundedCornerShape(5.dp))) }
        }
        Box(
            Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(16.dp))
                .background(Color(0xFF5E3B1E), RoundedCornerShape(16.dp))
                .padding(10.dp),
        ) { content() }
    }
}

/** Arjun's project: a dark chart-paper board unrolls on the table; when finished it glows like a completed project. */
@Composable
private fun ProjectBoardObject(shown: Float, solved: Boolean, content: @Composable () -> Unit) {
    val glow by animateFloatAsState(if (solved) 1f else 0f, tween(900), label = "boardGlow")
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = 0.05f + 0.95f * shown
                alpha = shown
            }
            .shadow(16.dp, RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF14204A), Color(0xFF0B1230))), RoundedCornerShape(16.dp))
            .border(if (solved) 4.dp else 2.dp, Color(0xFFF5C24C).copy(alpha = 0.35f + 0.65f * glow), RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Column {
            Text(
                if (solved) "✨ சூரிய குடும்பம் — ப்ராஜெக்ட் ரெடி!" else "☀️ சூரிய குடும்பம் — அர்ஜுனின் ப்ராஜெக்ட்",
                color = Color(0xFFFFE7A3), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Box(Modifier.padding(top = 8.dp)) { content() }
        }
    }
}
