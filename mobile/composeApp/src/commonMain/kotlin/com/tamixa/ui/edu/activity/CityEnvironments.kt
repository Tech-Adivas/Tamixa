package com.tamixa.ui.edu.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.edu.StoryActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// City environments for the story குட்டி நகரத்தின் பெரிய சாகசம். Answers come from the activity's choice config.

private val CityCream = Color(0xFFFFF3D6)

private fun lampColor(id: String): Color = when (id) {
    "red" -> Color(0xFFE53935)
    "yellow" -> Color(0xFFFFC107)
    else -> Color(0xFF2ECC71)
}

/**
 * A traffic signal on its pole at the crossing: the child taps the light the question asks for. The right one lights
 * up fully and a car rolls up and stops at the line; a wrong one blinks and the hint plays.
 */
@Composable
internal fun TrafficSignalObject(activity: StoryActivity, shown: Float, callbacks: ActivityCallbacks) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    var lit by remember(activity) { mutableStateOf<String?>(null) }
    var done by remember(activity) { mutableStateOf(false) }
    val car = remember(activity) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = shown; translationY = (1f - shown) * 240f },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (config.question.isNotBlank()) {
            Text(
                "🚦 ${config.question}", color = CityCream, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().background(Color(0x99000000), RoundedCornerShape(10.dp)).padding(8.dp),
            )
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            // The signal head with three lamps.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.shadow(12.dp, RoundedCornerShape(22.dp)).background(Color(0xFF1E2229), RoundedCornerShape(22.dp))
                        .border(3.dp, Color(0xFF3A3F4A), RoundedCornerShape(22.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    listOf("red", "yellow", "green").forEach { id ->
                        val option = config.options.firstOrNull { it.id == id }
                        key(id) {
                            val shake = remember { Animatable(0f) }
                            val on = lit == id
                            Box(
                                Modifier.size(78.dp)
                                    .graphicsLayer { translationX = shake.value }
                                    .shadow(if (on) 24.dp else 2.dp, CircleShape, ambientColor = lampColor(id), spotColor = lampColor(id))
                                    .background(lampColor(id).copy(alpha = if (on) 1f else 0.28f), CircleShape)
                                    .border(3.dp, Color.Black.copy(alpha = 0.5f), CircleShape)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                        if (done || option == null) return@clickable
                                        lit = id
                                        if (option.correct) {
                                            done = true
                                            scope.launch {
                                                car.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
                                                delay(400)
                                                callbacks.onSolved(null)
                                            }
                                        } else {
                                            callbacks.onWrongTry()
                                            scope.launch {
                                                repeat(3) { shake.animateTo(8f, tween(50)); shake.animateTo(-8f, tween(50)) }
                                                shake.animateTo(0f, tween(50))
                                                delay(500)
                                                if (lit == id) lit = null
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (option != null) Text(option.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                // Pole.
                Box(Modifier.width(16.dp).height(60.dp).background(Color(0xFF3A3F4A)))
            }
        }
        // The road with its stop line; the car drives up and stops when the right light is on.
        Box(
            Modifier.fillMaxWidth().height(70.dp).background(Color(0xFF2E3138), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.padding(start = 230.dp).width(6.dp).height(70.dp).background(Color.White))
            Text("🚗", fontSize = 40.sp, modifier = Modifier.padding(start = 8.dp).graphicsLayer { translationX = car.value * 420f; scaleX = -1f })
        }
    }
}

/**
 * A phone keypad: the child dials the number of the right answer (e.g. 108) and presses call. A wrong number gives the
 * hint and the display clears; the right one rings and is solved.
 */
@Composable
internal fun PhoneDialObject(activity: StoryActivity, shown: Float, callbacks: ActivityCallbacks) {
    val config = remember(activity) { activity.configAs(ChoiceConfig.serializer()) } ?: return
    val answer = remember(config) { config.options.firstOrNull { it.correct }?.label?.filter { it.isDigit() }.orEmpty() }
    var typed by remember(activity) { mutableStateOf("") }
    var calling by remember(activity) { mutableStateOf(false) }
    val shake = remember(activity) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = shown; translationY = (1f - shown) * 300f; rotationZ = (1f - shown) * -6f },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.width(280.dp).shadow(16.dp, RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2B2F3A), Color(0xFF15181F))), RoundedCornerShape(30.dp))
                .border(2.dp, Color(0xFF4A5060), RoundedCornerShape(30.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (config.question.isNotBlank()) Text(config.question, color = CityCream, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            // Display.
            Box(
                Modifier.fillMaxWidth().height(56.dp).graphicsLayer { translationX = shake.value }
                    .background(if (calling) Color(0xFF1E6B45) else Color(0xFF0F2236), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (calling) "📞 $typed …" else typed.ifEmpty { "—" }, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "📞")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { k ->
                        Box(
                            Modifier.size(62.dp)
                                .background(
                                    when (k) { "📞" -> Color(0xFF2ECC71); "⌫" -> Color(0xFF5A5F6B); else -> Color(0xFF3A3F4A) },
                                    CircleShape,
                                )
                                .clickable {
                                    if (calling) return@clickable
                                    when (k) {
                                        "⌫" -> typed = typed.dropLast(1)
                                        "📞" -> if (typed.isNotEmpty()) {
                                            if (typed == answer) {
                                                calling = true
                                                scope.launch { delay(1400); callbacks.onSolved(null) }
                                            } else {
                                                callbacks.onWrongTry()
                                                scope.launch {
                                                    repeat(3) { shake.animateTo(8f, tween(50)); shake.animateTo(-8f, tween(50)) }
                                                    shake.animateTo(0f, tween(50))
                                                    typed = ""
                                                }
                                            }
                                        }
                                        else -> if (typed.length < 6) typed += k
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text(k, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
