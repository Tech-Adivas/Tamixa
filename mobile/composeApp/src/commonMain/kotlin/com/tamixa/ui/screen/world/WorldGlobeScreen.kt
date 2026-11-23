package com.tamixa.ui.screen.world

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.WorldStrings
import com.tamixa.world.Continent
import com.tamixa.world.ContinentShape
import com.tamixa.world.WorldQuizRepository
import com.tamixa.world.continentNearTap
import com.tamixa.world.lonDelta
import com.tamixa.world.projectGlobe
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sqrt

private val SpaceTop = Color(0xFF0B1430)
private val SpaceBottom = Color(0xFF1A2A58)
private val OceanLight = Color(0xFF4FA3E0)
private val OceanDeep = Color(0xFF0D3B7A)
private val Gold = Color(0xFFE9C46A)
private val CardBg = Color(0xFF1A2A52)
private val CardLine = Color(0xFF2B3E6E)
private val TextMuted = Color(0xFFA3B3D4)

/** Starting view: India / Asia in front, tilted a little to show the north. */
private const val StartLon = 80f
private const val StartLat = 18f
private const val MaxTilt = 65f
private const val SpinDegPerSecond = 7f
private const val RadToDeg = (180.0 / PI).toFloat()

/**
 * General Knowledge → World: a globe the child spins with a finger (with a little momentum) and taps to pick a
 * continent. The globe turns to the picked continent and a card offers its quiz. When idle, it turns slowly by itself
 * (not with reduced motion). Drawn in a Canvas from the bundled outlines; every frame reads the rotation inside the
 * draw lambda, so spinning never recomposes.
 */
@Composable
fun WorldGlobeScreen(
    repository: WorldQuizRepository,
    onBack: () -> Unit,
    onStartQuiz: (Continent) -> Unit,
) {
    val lang = WorldStrings.lang
    val reduceMotion = platformIsReduceMotionEnabled()
    val scope = rememberCoroutineScope()
    var shapes by remember { mutableStateOf<List<ContinentShape>>(emptyList()) }
    val questionCounts = remember { mutableStateOf<Map<Continent, Int>>(emptyMap()) }
    val progress by repository.progress.collectAsState()
    LaunchedEffect(Unit) {
        shapes = repository.shapes()
        repository.loadProgress()
        questionCounts.value = Continent.entries.associateWith { repository.questions(it).size }
    }

    val lon = remember { Animatable(StartLon) }
    val lat = remember { Animatable(StartLat) }
    var selected by remember { mutableStateOf<Continent?>(null) }
    var dragging by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableIntStateOf(0) }
    val moveJob = remember { arrayOfNulls<Job>(1) }

    // Slow spin while nobody touches it and nothing is picked.
    LaunchedEffect(selected, dragging, lastTouch, reduceMotion) {
        if (reduceMotion || selected != null || dragging) return@LaunchedEffect
        kotlinx.coroutines.delay(if (lastTouch == 0) 300L else 2500L)
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            // Turns west to east like the real Earth: the land drifts to the right.
            if (moveJob[0]?.isActive != true) lon.snapTo(lon.value - SpinDegPerSecond * dt)
        }
    }

    fun focusOn(c: Continent) {
        moveJob[0]?.cancel()
        moveJob[0] = scope.launch {
            val ms = if (reduceMotion) 1 else 900
            launch { lat.animateTo(c.focusLat.coerceIn(-55f, 55f), tween(ms)) }
            lon.animateTo(lon.value + lonDelta(lon.value, c.focusLon), tween(ms))
        }
    }

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelStyle = TextStyle(
        color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
        shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 6f),
    )
    val labels: Map<Continent, TextLayoutResult> = remember(lang, progress, questionCounts.value, density) {
        Continent.entries.associateWith { c ->
            val total = questionCounts.value[c] ?: 0
            val read = progress.readFor(c)
            val text = if (read > 0 && total > 0) "${c.name(lang)}\n${read.coerceAtMost(total)}/$total" else c.name(lang)
            measurer.measure(text, labelStyle)
        }
    }
    // One reusable path per continent, refilled every frame.
    val paths = remember { Continent.entries.associateWith { Path() } }
    val stars = remember { List(70) { i -> Triple(hash(i, 1), hash(i, 2), 0.6f + hash(i, 3) * 1.6f) } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SpaceTop, SpaceBottom))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for ((sx, sy, r) in stars) drawCircle(Color.White.copy(alpha = 0.25f + 0.5f * (r / 2.2f)), r.dp.toPx() * 0.6f, Offset(sx * size.width, sy * size.height))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = WorldStrings.back(), tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(WorldStrings.title(), color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(WorldStrings.hint(), color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            // Room at the bottom for the continent card.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(bottom = 110.dp), contentAlignment = Alignment.Center) {
                val diameter = min(maxWidth.value, maxHeight.value * 0.92f) * 0.9f
                Canvas(
                    Modifier
                        .size(diameter.dp)
                        .semantics { contentDescription = WorldStrings.hint() }
                        .pointerInput(shapes) {
                            detectTapGestures { pos ->
                                lastTouch++
                                val r = size.width / 2f
                                val hit = continentNearTap(shapes, (pos.x - r) / r, (r - pos.y) / r, lon.value, lat.value)
                                if (hit != null) {
                                    MemorySound.play(MemoryTone.Tap)
                                    selected = hit
                                    focusOn(hit)
                                } else {
                                    selected = null
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            val tracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    dragging = true
                                    lastTouch++
                                    tracker.resetTracking()
                                    moveJob[0]?.cancel()
                                },
                                onDragEnd = {
                                    dragging = false
                                    val r = size.width / 2f
                                    val v = tracker.calculateVelocity()
                                    moveJob[0] = scope.launch {
                                        if (!reduceMotion) lon.animateDecay(-v.x / r * RadToDeg, exponentialDecay(frictionMultiplier = 1.4f))
                                    }
                                },
                                onDragCancel = { dragging = false },
                            ) { change, drag ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val r = size.width / 2f
                                scope.launch {
                                    lon.snapTo(lon.value - drag.x / r * RadToDeg)
                                    lat.snapTo((lat.value + drag.y / r * RadToDeg).coerceIn(-MaxTilt, MaxTilt))
                                }
                            }
                        },
                ) {
                    drawGlobe(shapes, paths, lon.value, lat.value, selected, progress.read, questionCounts.value, labels)
                }
            }
        }
        // The card floats over the bottom, so the globe never moves when it appears or goes away.
        AnimatedVisibility(
            visible = selected != null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            val c = selected ?: return@AnimatedVisibility
            ContinentCard(
                continent = c,
                total = questionCounts.value[c] ?: 0,
                read = progress.readFor(c),
                lang = lang,
                onStart = { onStartQuiz(c) },
            )
        }
    }
}

@Composable
private fun ContinentCard(continent: Continent, total: Int, read: Int, lang: String, onStart: () -> Unit) {
    val finished = total > 0 && read >= total
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(CardBg, RoundedCornerShape(22.dp))
            .border(1.dp, CardLine, RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(16.dp).background(Color(continent.color), CircleShape))
            Spacer(Modifier.size(10.dp))
            Text(continent.name(lang), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            if (finished) Icon(Icons.Filled.Star, contentDescription = null, tint = Gold, modifier = Modifier.size(24.dp))
        }
        if (total > 0) {
            Text(WorldStrings.cardsCount(total), color = TextMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            when {
                finished -> Text(WorldStrings.allRead(), color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                read > 0 -> Text(WorldStrings.readSoFar(read, total), color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF2A1B05)),
            ) {
                val label = when {
                    finished -> WorldStrings.readAgain()
                    read > 0 -> WorldStrings.continueReading()
                    else -> WorldStrings.startReading()
                }
                Text(label, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        } else {
            Text(WorldStrings.comingSoon(), color = TextMuted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Atmosphere glow, ocean sphere, grid, continents (picked one highlighted), shading and labels. */
private fun DrawScope.drawGlobe(
    shapes: List<ContinentShape>,
    paths: Map<Continent, Path>,
    lon0: Float,
    lat0: Float,
    selected: Continent?,
    best: Map<String, Int>,
    counts: Map<Continent, Int>,
    labels: Map<Continent, TextLayoutResult>,
) {
    val r = size.width / 2f
    val c = Offset(r, r)
    fun screen(x: Float, y: Float) = Offset(c.x + x * r, c.y - y * r)

    // Atmosphere glow and the ocean.
    drawCircle(Brush.radialGradient(listOf(Color(0x664FA3E0), Color.Transparent), c, r * 1.12f), r * 1.12f, c)
    drawCircle(Brush.radialGradient(listOf(OceanLight, OceanDeep), Offset(r * 0.7f, r * 0.6f), r * 1.3f), r, c)

    // Faint latitude / longitude grid.
    val grid = Color.White.copy(alpha = 0.09f)
    val gridStroke = Stroke(1.dp.toPx())
    val line = Path()
    for (m in -180 until 180 step 30) {
        line.reset()
        var pen = false
        for (la in -90..90 step 6) {
            val p = projectGlobe(m.toFloat(), la.toFloat(), lon0, lat0)
            if (p.z > 0f) {
                val s = screen(p.x, p.y)
                if (pen) line.lineTo(s.x, s.y) else line.moveTo(s.x, s.y)
                pen = true
            } else pen = false
        }
        drawPath(line, grid, style = gridStroke)
    }
    for (pa in -60..60 step 30) {
        line.reset()
        var pen = false
        for (lo in -180..180 step 6) {
            val p = projectGlobe(lo.toFloat(), pa.toFloat(), lon0, lat0)
            if (p.z > 0f) {
                val s = screen(p.x, p.y)
                if (pen) line.lineTo(s.x, s.y) else line.moveTo(s.x, s.y)
                pen = true
            } else pen = false
        }
        drawPath(line, grid, style = gridStroke)
    }

    // Land. Points on the far side are pulled onto the rim so half-visible land still closes nicely.
    for (shape in shapes) {
        val path = paths.getValue(shape.continent)
        path.reset()
        for (ring in shape.rings) {
            val n = ring.size / 2
            var anyVisible = false
            for (i in 0 until n) if (projectGlobe(ring[2 * i], ring[2 * i + 1], lon0, lat0).z > 0f) { anyVisible = true; break }
            if (!anyVisible) continue
            for (i in 0 until n) {
                val p = projectGlobe(ring[2 * i], ring[2 * i + 1], lon0, lat0)
                var x = p.x
                var y = p.y
                if (p.z < 0f) {
                    val len = sqrt(x * x + y * y).coerceAtLeast(1e-4f)
                    x /= len; y /= len
                }
                val s = screen(x, y)
                if (i == 0) path.moveTo(s.x, s.y) else path.lineTo(s.x, s.y)
            }
            path.close()
        }
        val cont = shape.continent
        val total = counts[cont] ?: 0
        val done = total > 0 && (best[cont.id] ?: 0) >= total
        val base = Color(cont.color)
        val fill = when {
            selected == cont -> lerpColor(base, Color.White, 0.25f)
            selected != null -> lerpColor(base, OceanDeep, 0.35f)
            else -> base
        }
        drawPath(path, fill)
        if (selected == cont) drawPath(path, Color.White, style = Stroke(2.2.dp.toPx()))
        else if (done) drawPath(path, Gold, style = Stroke(1.6.dp.toPx()))
        else drawPath(path, Color.Black.copy(alpha = 0.18f), style = Stroke(0.6.dp.toPx()))
    }

    // Round shading at the edge and a soft highlight: makes the disc read as a ball.
    drawCircle(
        Brush.radialGradient(0f to Color.Transparent, 0.72f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f), center = c, radius = r),
        r, c,
    )
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), Offset(r * 0.62f, r * 0.52f), r * 0.55f),
        r, c,
    )

    // Continent names on the front of the globe.
    for (cont in Continent.entries) {
        val p = projectGlobe(cont.focusLon, cont.focusLat, lon0, lat0)
        if (p.z < 0.3f) continue
        val layout = labels[cont] ?: continue
        val s = screen(p.x, p.y)
        val alpha = ((p.z - 0.3f) / 0.4f).coerceIn(0f, 1f)
        drawText(layout, topLeft = Offset(s.x - layout.size.width / 2f, s.y - layout.size.height / 2f), alpha = alpha)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

/** Stable pseudo-random 0..1 (star positions). */
private fun hash(i: Int, k: Int): Float {
    var x = i * 374761393 + k * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFF) / 65535f
}
