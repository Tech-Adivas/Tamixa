package com.tamixa.ui.edu.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.edu.StoryActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Farm environments for the rice story (விதையிலிருந்து உணவு வரை). Answers come from the activity's choice / board
// config; every wrong try and the solve go through the same [ActivityCallbacks] as the card games.

private val Cream = Color(0xFFFFF3D6)
private val Gold = Color(0xFFF5C24C)
private val Green = Color(0xFF2FB58E)
private val WrongRed = Color(0xFFE5533D)

private suspend fun Animatable<Float, androidx.compose.animation.core.AnimationVector1D>.shake() {
    repeat(3) { animateTo(9f, tween(50)); animateTo(-9f, tween(50)) }
    animateTo(0f, tween(50))
}

@Composable
private fun Header(text: String, modifier: Modifier = Modifier) {
    Text(
        text, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().background(Color(0x99000000), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

// ---------------------------------------------------------------- field_choice (activity 1)

/** Three field plots side by side along the path; the camera pans past them, the child taps the right one. */
@Composable
internal fun FieldChoiceObject(activity: StoryActivity, shown: Float, callbacks: ActivityCallbacks) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    var chosen by remember(activity) { mutableStateOf<String?>(null) }
    var wrong by remember(activity) { mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (config.question.isNotBlank()) Header("🌾 ${config.question}")
        config.options.forEachIndexed { i, o ->
            key(o.id) {
                val shake = remember { Animatable(0f) }
                val arrive = ((shown * 1.6f) - i * 0.25f).coerceIn(0f, 1f)
                val focus by animateFloatAsState(if (chosen == o.id) 1f else 0f, tween(700, easing = FastOutSlowInEasing), label = "plotFocus")
                val faded = chosen != null && chosen != o.id
                val (top, bottom) = when (o.emoji) {
                    "🏜️" -> Color(0xFFC9A56B) to Color(0xFF9C7A45)
                    "🪨" -> Color(0xFF8D8A80) to Color(0xFF5F5C55)
                    else -> Color(0xFF6B4A2B) to Color(0xFF3F6E3A)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 92.dp)
                        .graphicsLayer {
                            translationX = (1f - arrive) * 900f + shake.value
                            alpha = arrive * (if (faded) 0.4f else 1f)
                            scaleX = 1f + 0.05f * focus
                            scaleY = 1f + 0.05f * focus
                        }
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(top, bottom)), RoundedCornerShape(16.dp))
                        .border(
                            if (chosen == o.id) 3.dp else 1.dp,
                            when { chosen == o.id -> Gold; o.id in wrong -> WrongRed; else -> Color.White.copy(alpha = 0.3f) },
                            RoundedCornerShape(16.dp),
                        )
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (chosen != null) return@clickable
                            if (o.correct) {
                                chosen = o.id
                                scope.launch { delay(800); callbacks.onSolved(null) }
                            } else {
                                wrong = wrong + o.id
                                callbacks.onWrongTry()
                                scope.launch { shake.shake() }
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(o.emoji, fontSize = 40.sp)
                    Text(o.label, color = Color.White, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (chosen == o.id) Text("✔", color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- canal_gates (activity 3)

/** The canal splits into three channels with a gate each; opening a gate sends water down to that place. */
@Composable
internal fun CanalGatesObject(activity: StoryActivity, shown: Float, callbacks: ActivityCallbacks) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    var open by remember(activity) { mutableStateOf<String?>(null) }
    var done by remember(activity) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ripple by rememberInfiniteTransition(label = "water").animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "waterRipple")
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = shown; translationY = (1f - shown) * 200f },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (config.question.isNotBlank()) Header("💧 ${config.question}")
        // The main canal from the lake.
        Box(
            Modifier.fillMaxWidth().height(34.dp).background(
                Brush.horizontalGradient(listOf(Color(0xFF2E7DBA), Color(0xFF5BB2E8), Color(0xFF2E7DBA)), startX = ripple * 300f),
                RoundedCornerShape(10.dp),
            ),
            contentAlignment = Alignment.Center,
        ) { Text("ஏரி வாய்க்கால்  💧", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        Row(Modifier.fillMaxWidth().height(280.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            config.options.forEach { o ->
                key(o.id) {
                    val water = remember { Animatable(0f) }
                    val shake = remember { Animatable(0f) }
                    val reached = open == o.id && water.value > 0.95f
                    Column(Modifier.weight(1f).fillMaxHeight().graphicsLayer { translationX = shake.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                        // The gate.
                        Box(
                            Modifier
                                .size(width = 64.dp, height = 40.dp)
                                .shadow(4.dp, RoundedCornerShape(8.dp))
                                .background(if (open == o.id) Color(0xFF8C6A2E) else Color(0xFF5E3B1E), RoundedCornerShape(8.dp))
                                .border(2.dp, Gold.copy(alpha = if (open == null && !done) 0.9f else 0.3f), RoundedCornerShape(8.dp))
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    if (open != null || done) return@clickable
                                    open = o.id
                                    scope.launch {
                                        water.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
                                        if (o.correct) {
                                            done = true
                                            delay(500)
                                            callbacks.onSolved(null)
                                        } else {
                                            callbacks.onWrongTry()
                                            shake.shake()
                                            delay(600)
                                            water.animateTo(0f, tween(700))
                                            open = null
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text(if (open == o.id) "மடை ↑" else "மடை", color = Cream, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        // The channel, filling with water from the top.
                        Box(
                            Modifier.width(30.dp).weight(1f).padding(vertical = 4.dp)
                                .background(Color(0xFF6B4A2B), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(water.value.coerceIn(0.001f, 1f)).background(Color(0xFF5BB2E8), RoundedCornerShape(6.dp)))
                        }
                        // Where the channel goes.
                        Column(
                            Modifier.fillMaxWidth()
                                .background(
                                    when { reached && o.correct -> Green.copy(alpha = 0.55f); reached -> WrongRed.copy(alpha = 0.5f); else -> Color(0xAA3F2A16) },
                                    RoundedCornerShape(12.dp),
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(o.emoji, fontSize = 30.sp)
                            Text(o.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- crop_pick (activity 6)

/** A row of rice plants at different stages; the child taps every ripe one and it is gathered into the bundle. */
@Composable
internal fun CropPickObject(activity: StoryActivity, shown: Float, callbacks: ActivityCallbacks) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    val ripe = remember(config) { config.options.filter { it.correct }.map { it.id }.toSet() }
    var picked by remember(activity) { mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (config.question.isNotBlank()) Header("🌾 ${config.question}")
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x00000000), Color(0xFF6B4A2B))), RoundedCornerShape(12.dp)).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            config.options.forEachIndexed { i, o ->
                key(o.id) {
                    val shake = remember { Animatable(0f) }
                    val gone by animateFloatAsState(if (o.id in picked) 1f else 0f, tween(700, easing = FastOutSlowInEasing), label = "gather")
                    val rise = ((shown * 1.6f) - i * 0.15f).coerceIn(0f, 1f)
                    val stalk = when (o.emoji) { "🌾" -> Gold; "🌱" -> Color(0xFF8BD17C); else -> Color(0xFF3F9A4E) }
                    Column(
                        Modifier
                            .weight(1f)
                            .graphicsLayer {
                                translationX = shake.value
                                translationY = (1f - rise) * 300f + gone * 260f
                                alpha = rise * (1f - gone)
                                rotationZ = if (o.emoji == "🌾") -8f else 0f
                            }
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                if (o.id in picked) return@clickable
                                if (o.correct) {
                                    picked = picked + o.id
                                    if (ripe.all { it in picked }) scope.launch { delay(900); callbacks.onSolved(null) }
                                } else {
                                    callbacks.onWrongTry()
                                    scope.launch { shake.shake() }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(o.emoji, fontSize = 34.sp)
                        // Rice plants stand on a stalk; any other picked things (e.g. a safety kit) sit on a small base.
                        if (o.emoji in setOf("🌾", "🌱", "🌿", "🪴")) {
                            Box(Modifier.width(8.dp).height(if (o.emoji == "🌱") 40.dp else 110.dp).background(stalk, RoundedCornerShape(4.dp)))
                        } else {
                            Box(Modifier.size(52.dp, 10.dp).background(Color(0x66000000), CircleShape))
                        }
                        Text(o.label, color = Color.White, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        // The bundle the ripe stalks are gathered into.
        Row(
            Modifier.fillMaxWidth().background(Color(0xAA3F2A16), RoundedCornerShape(14.dp)).border(1.dp, Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (bookPresentation(activity) == "kit_pick") "பாதுகாப்புப் பை: " else "அறுவடைக் கட்டு: ", color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            picked.forEach { _ -> Text("🌾", fontSize = 28.sp) }
            repeat((ripe.size - picked.size).coerceAtLeast(0)) { Text("◌", color = Cream.copy(alpha = 0.5f), fontSize = 26.sp) }
        }
    }
}

// ---------------------------------------------------------------- board scenes (activities 2, 4, 5, 7, 8)

private class FarmLook(val title: String, val top: Color, val bottom: Color, val solvedTop: Color, val solvedBottom: Color)

private fun farmLook(presentation: String) = when (presentation) {
    "nursery_bed" -> FarmLook("🌾 நாற்றங்கால்", Color(0xFF6B4A2B), Color(0xFF3E2A16), Color(0xFF4E7A35), Color(0xFF2E4A20))
    "paddy_rows" -> FarmLook("💧 சேறான வயல்", Color(0xFF5E6B4A), Color(0xFF3B4A33), Color(0xFF3F8A3E), Color(0xFF235A28))
    "growth_timeline" -> FarmLook("🌱 நெல் வளர்ச்சி", Color(0xFF2F6B3A), Color(0xFF1E4A27), Color(0xFFC9A23A), Color(0xFF8C6A1E))
    "road_steps" -> FarmLook("🦓 ரோட்டைக் கடப்போம்", Color(0xFF4A4E57), Color(0xFF2E3138), Color(0xFF4A4E57), Color(0xFF2E3138))
    "waste_bins" -> FarmLook("♻️ குப்பையைப் பிரிப்போம்", Color(0xFF3E5A48), Color(0xFF243A2C), Color(0xFF2F7A4E), Color(0xFF1B4A2E))
    "rice_mill" -> FarmLook("⚙️ அரிசி ஆலை", Color(0xFF5A5A5E), Color(0xFF34343A), Color(0xFF6E6150), Color(0xFF3E362A))
    else -> FarmLook("🍲 நம்ம சமையலறை", Color(0xFF7A4A2A), Color(0xFF4A2A16), Color(0xFF8C5A2A), Color(0xFF5A3418))
}

/**
 * A board set into the farm scene for the drag-and-drop steps, each with its own look and its own finish:
 * seeds sprout (nursery), the field turns green (paddy rows), green turns to gold (growth), grains roll out as rice
 * (mill), steam rises over a plate of rice (kitchen).
 */
@Composable
internal fun FarmBoardObject(presentation: String, shown: Float, solved: Boolean, content: @Composable () -> Unit) {
    val look = remember(presentation) { farmLook(presentation) }
    val done by animateFloatAsState(if (solved) 1f else 0f, tween(1400, easing = FastOutSlowInEasing), label = "farmDone")
    val spin by rememberInfiniteTransition(label = "mill").animateFloat(0f, 360f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "millSpin")
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = shown
                translationY = (1f - shown) * 260f
                val s = 0.92f + 0.08f * shown
                scaleX = s
                scaleY = s
            }
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(lerp(look.top, look.solvedTop, done), lerp(look.bottom, look.solvedBottom, done))), RoundedCornerShape(18.dp))
            .border(2.dp, Gold.copy(alpha = 0.3f + 0.7f * done), RoundedCornerShape(18.dp))
            .padding(12.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(look.title, color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (presentation == "rice_mill") Text("⚙️", fontSize = 24.sp, modifier = Modifier.graphicsLayer { rotationZ = spin })
            }
            Box(Modifier.padding(top = 8.dp)) { content() }
        }
        if (done > 0.05f) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) { FarmFinish(presentation, done) }
        }
    }
}

@Composable
private fun FarmFinish(presentation: String, done: Float) {
    val rise by rememberInfiniteTransition(label = "finish").animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "finishRise")
    when (presentation) {
        // Seeds sprouting one after another (time-lapse).
        "nursery_bed" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(5) { i ->
                val g = ((done * 1.8f) - i * 0.18f).coerceIn(0f, 1f)
                Text("🌱", fontSize = 34.sp, modifier = Modifier.graphicsLayer { scaleX = g; scaleY = g; translationY = (1f - g) * 30f })
            }
        }
        // The planted field fills with green.
        "paddy_rows" -> Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.graphicsLayer { alpha = done }) {
            repeat(3) { Text("🌱 🌱 🌱 🌱 🌱 🌱", fontSize = 22.sp) }
        }
        // Green to gold.
        "growth_timeline" -> Text("🌾🌾🌾", fontSize = 46.sp, modifier = Modifier.graphicsLayer { alpha = done; scaleX = 0.6f + 0.4f * done; scaleY = 0.6f + 0.4f * done })
        // Grains roll out of the mill as rice.
        "rice_mill" -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.graphicsLayer { alpha = done }) {
            Text("🌾", fontSize = 30.sp)
            Text("➜", color = Cream, fontSize = 26.sp, modifier = Modifier.graphicsLayer { translationX = rise * 16f })
            Text("⚙️", fontSize = 30.sp)
            Text("➜", color = Cream, fontSize = 26.sp, modifier = Modifier.graphicsLayer { translationX = rise * 16f })
            Text("🍙", fontSize = 30.sp)
        }
        // A child walks across the zebra crossing.
        "road_steps" -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            Text("▮ ▮ ▮ ▮ ▮ ▮ ▮", color = Color.White.copy(alpha = 0.8f * done), fontSize = 26.sp, modifier = Modifier.align(Alignment.Center))
            Text("🚶", fontSize = 40.sp, modifier = Modifier.graphicsLayer { translationX = done * 520f; alpha = done })
        }
        // Recycling: the bins fill and the symbol spins in.
        "waste_bins" -> Text("♻️", fontSize = 64.sp, modifier = Modifier.graphicsLayer { alpha = done; rotationZ = (1f - done) * 180f; scaleX = done; scaleY = done })
        // Steam over a plate of rice.
        else -> Box(contentAlignment = Alignment.Center) {
            Text("〰", color = Color.White.copy(alpha = (1f - rise) * 0.8f * done), fontSize = 30.sp, modifier = Modifier.graphicsLayer { translationY = -50f - rise * 50f })
            Box(Modifier.size(110.dp).background(Color(0xFFF3F1EA).copy(alpha = done), CircleShape).border(3.dp, Gold.copy(alpha = done), CircleShape), contentAlignment = Alignment.Center) {
                Text("🍚", fontSize = 56.sp, modifier = Modifier.graphicsLayer { alpha = done })
            }
        }
    }
}
