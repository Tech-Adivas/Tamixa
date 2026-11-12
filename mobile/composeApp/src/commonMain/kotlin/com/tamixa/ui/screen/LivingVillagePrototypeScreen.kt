package com.tamixa.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.village.LivingVillageSession
import com.tamixa.village.VillageInteractionResponse
import com.tamixa.village.VillagePlace
import com.tamixa.village.proposedLivingVillageDefinition
import kotlin.math.roundToInt

private val villageRoute = listOf(
    VillagePlace.VILLAGE,
    VillagePlace.POTTERY,
    VillagePlace.BRIDGE,
    VillagePlace.RIVERBANK,
)

/** Internal dev-only interaction graybox; not production art or a child-approved experience. */
@Composable
fun LivingVillagePrototypeScreen(onBack: () -> Unit) {
    val session = remember { LivingVillageSession(proposedLivingVillageDefinition) }
    var routeProgress by remember { mutableFloatStateOf(0f) }
    var journey by remember { mutableStateOf(session.snapshot()) }
    var pendingActivityId by remember { mutableStateOf<String?>(null) }
    var interactionMessage by remember { mutableStateOf<String?>(null) }
    val placeIndex = villageRoute.indexOf(journey.currentPlace).coerceAtLeast(0)
    val interaction = proposedLivingVillageDefinition.interactions.firstOrNull {
        it.place == journey.currentPlace
    }

    fun updateRouteProgress(value: Float) {
        val bounded = value.coerceIn(0f, villageRoute.lastIndex.toFloat())
        val targetIndex = bounded.roundToInt()
        var currentIndex = villageRoute.indexOf(session.snapshot().currentPlace)
        while (currentIndex != targetIndex) {
            val nextIndex = currentIndex + if (targetIndex > currentIndex) 1 else -1
            if (!session.moveTo(villageRoute[nextIndex])) break
            currentIndex = nextIndex
        }
        routeProgress = bounded
        journey = session.snapshot()
        pendingActivityId = null
        interactionMessage = null
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = "Living Tamil Village",
                onBack = onBack,
                useTransparentBackground = true,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Internal interaction graybox", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Scene art is pending. This route map checks touch movement and authored hotspot flow; it is not the cinematic world.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f, fill = false),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Scene art pending · ${journey.currentPlace.displayName()}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Offline fictional-data prototype",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RouteProgressMap(progress = routeProgress)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        villageRoute.forEach { place ->
                            Text(
                                text = place.displayName(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (place == journey.currentPlace) TamixaColors.deepTeal
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Slider(
                        value = routeProgress,
                        onValueChange = ::updateRouteProgress,
                        valueRange = 0f..villageRoute.lastIndex.toFloat(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { updateRouteProgress((placeIndex - 1).coerceAtLeast(0).toFloat()) },
                            enabled = placeIndex > 0,
                            modifier = Modifier.weight(1f),
                        ) { Text("Move back") }
                        OutlinedButton(
                            onClick = { updateRouteProgress((placeIndex + 1).coerceAtMost(villageRoute.lastIndex).toFloat()) },
                            enabled = placeIndex < villageRoute.lastIndex,
                            modifier = Modifier.weight(1f),
                        ) { Text("Move forward") }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Object interaction", style = MaterialTheme.typography.titleMedium)
                    if (interaction != null) {
                        Button(
                            onClick = {
                                when (val response = session.interact(interaction.id)) {
                                    is VillageInteractionResponse.LearningActivity -> {
                                        pendingActivityId = response.activityId
                                        interactionMessage = "Authored activity opened (content placeholder)."
                                    }
                                    is VillageInteractionResponse.NarrationCue -> {
                                        interactionMessage = "Authored narration opened (content placeholder)."
                                    }
                                    null -> interactionMessage = "This object is not available here."
                                }
                                journey = session.snapshot()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Interact with this place’s object") }
                    } else {
                        Text("No authored object is assigned at this stop yet.", style = MaterialTheme.typography.bodyMedium)
                    }
                    pendingActivityId?.let { activityId ->
                        OutlinedButton(
                            onClick = {
                                if (session.completeActivity(activityId)) {
                                    interactionMessage = "Activity completed in this session."
                                    journey = session.snapshot()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Complete placeholder activity") }
                    }
                    interactionMessage?.let { message ->
                        Text(message, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = {
                            session.reset()
                            routeProgress = 0f
                            journey = session.snapshot()
                            pendingActivityId = null
                            interactionMessage = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Reset session") }
                }
            }
        }
    }
}

@Composable
private fun RouteProgressMap(progress: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
    ) {
        val left = 20.dp.toPx()
        val right = size.width - left
        val span = right - left
        val y = size.height / 2f
        val pointXs = villageRoute.indices.map { index ->
            left + span * index / villageRoute.lastIndex
        }
        pointXs.zipWithNext().forEachIndexed { index, (start, end) ->
            drawLine(
                color = Color(0xFFD5DAD8),
                start = Offset(start, y),
                end = Offset(end, y),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val completedEnd = (progress - index).coerceIn(0f, 1f)
            if (completedEnd > 0f) {
                drawLine(
                    color = TamixaColors.deepTeal,
                    start = Offset(start, y),
                    end = Offset(start + (end - start) * completedEnd, y),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        pointXs.forEach { x ->
            drawCircle(color = Color.White, radius = 10.dp.toPx(), center = Offset(x, y))
            drawCircle(color = TamixaColors.deepTeal, radius = 6.dp.toPx(), center = Offset(x, y))
        }
        val bounded = progress.coerceIn(0f, villageRoute.lastIndex.toFloat())
        val segment = bounded.toInt().coerceAtMost(villageRoute.lastIndex - 1)
        val fraction = if (bounded >= villageRoute.lastIndex) 1f else bounded - segment
        val markerX = pointXs[segment] + (pointXs[segment + 1] - pointXs[segment]) * fraction
        drawCircle(color = Color.White, radius = 13.dp.toPx(), center = Offset(markerX, y))
        drawCircle(color = Color(0xFFFFA54D), radius = 8.dp.toPx(), center = Offset(markerX, y))
    }
}

private fun VillagePlace.displayName(): String = when (this) {
    VillagePlace.VILLAGE -> "Village"
    VillagePlace.POTTERY -> "Pottery"
    VillagePlace.BRIDGE -> "Bridge"
    VillagePlace.RIVERBANK -> "Riverbank"
}
