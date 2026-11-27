package com.tamixa.ui.components.book

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val TrainDark = Color(0xFF2B3550)
private val TrainGold = Color(0xFFFFC94A)
private val TrainGoldDeep = Color(0xFFD9961C)
private val Coupler = Color(0xFF5A6A85)
private val Rail = Color(0xFFB98D55)
private val Sleeper = Color(0xFF8A6A3C)
private val BoilerTop = Color(0xFFFF5C7A)
private val BoilerMid = Color(0xFFE8365D)
private val BoilerLow = Color(0xFFB0123A)
private val CabTop = Color(0xFF3A86FF)
private val CabLow = Color(0xFF2A6FD6)
private val CabWindow = Color(0xFFDFF3FB)
private val SpokeWhite = Color.White.copy(alpha = 0.4f)
private val RodGrey = Color(0xFFC3CCD6)
/** Room left of the engine nose for the cow-catcher, in dp. */
private const val EnginePadL = 6f

// Train geometry in dp, in the train's own frame: x from the engine's nose, y from the top; rails sit at RailTop.
private const val EngineW = 58f
private const val BlockMinW = 30f
private const val BlockPad = 8f
private const val CarGap = 5f
private const val FlatW = 12f
private const val BlockTop = 4f
private const val BlockBottom = 36f
private const val WheelY = 41f
private const val WheelR = 5.5f
private const val RailTop = 47f
private const val LaneH = 76f

/** One full cycle: rests and chugs for RestS, runs off to the left, comes back in from the right. */
private const val CycleS = 14f
private const val RestS = 10f
private const val LeaveS = 1.6f
private const val GoneS = 0.6f
private const val ArriveS = 1.8f
/** How fast the track slides past while the train chugs in place, dp per second. */
private const val TrackSpeed = 60f

private class Car(val letter: String?, val x: Float, val w: Float, val color: Color, val layout: TextLayoutResult?)

/**
 * A Home section heading as a little toy train: an engine pulls one carriage per Tamil letter (the toy blocks, same
 * colours), with couplings between them and a flat wagon between words. The train stays in the middle so the heading is
 * always readable: the track slides past, wheels turn, smoke puffs and the carriages bob one after another. Every few
 * seconds it runs off to the left and comes back in from the right, bunching up with a little bounce as it stops.
 *
 * Everything is drawn in one Canvas from a single clock read in the draw phase, so it never recomposes per frame (the
 * old per-block hop made Home stutter with many moving blocks). A long heading is shrunk to fit the width. With reduced
 * motion the train simply stands still in the middle.
 */
@Composable
internal fun LetterTrainHeading(title: String, colors: List<Color>, modifier: Modifier = Modifier) {
    val animate = !platformIsReduceMotionEnabled()
    val clock: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "trainClock").animateFloat(
            0f, CycleS * 60f, infiniteRepeatable(tween((CycleS * 60_000).toInt(), easing = LinearEasing)), label = "trainClockValue",
        )
    } else remember { mutableFloatStateOf(0f) }
    val font = ToyFont()
    val measurer = rememberTextMeasurer()
    val letterStyle = TextStyle(
        fontFamily = font, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color.White,
        shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 2f), 0f),
    )
    // Each heading starts at its own point in the cycle, so the trains on Home don't all leave together.
    val phase = remember(title) { (title.hashCode() and 0xFF) / 255f * CycleS }

    // Lay the train out once per title (dp units of the train frame); measuring text every frame would be wasteful.
    val density = LocalDensity.current
    val layoutCars = remember(title, colors, font, density) {
        val u = density.density
        val list = ArrayList<Car>()
        var x = EngineW + CarGap
        var k = 0
        title.split(' ').filter { it.isNotBlank() }.forEachIndexed { wi, word ->
            if (wi > 0) {
                list += Car(null, x, FlatW, Color.Transparent, null)
                x += FlatW + CarGap
            }
            tamilLetters(word).forEach { letter ->
                val layout = measurer.measure(letter, letterStyle)
                val w = max(BlockMinW, layout.size.width / u + BlockPad)
                list += Car(letter, x, w, colors[k % colors.size], layout)
                k++
                x += w + CarGap
            }
        }
        list to (x - CarGap)
    }

    Spacer(
        modifier
            .fillMaxWidth()
            .height(LaneH.dp)
            .clipToBounds()
            .clearAndSetSemantics { contentDescription = title; heading() }
            // Own layer: the train redraws every frame, and without this each frame repainted the whole Home list.
            .graphicsLayer()
            .drawWithCache {
        val u = 1.dp.toPx()
        val (cars, length) = layoutCars
        // Carriage and engine bodies never change, so they are painted once into bitmaps; each frame only places them
        // and draws the moving bits (wheels, couplings, track, smoke). Drawing them live cost ~35 ms a frame on Home.
        val engineImg = bake((EngineW + EnginePadL) * u, BlockBottom * u + 11f * u) { translate(EnginePadL * u, 0f) { drawEngineBody(u) } }
        val carImgs = cars.map { car -> bake(car.w * u, 40f * u) { drawCarBody(car, u) } }
        onDrawBehind {
        val scale = min(1f, (size.width / u - 16f) / length)
        val trainW = length * scale * u
        val mid = (size.width - trainW) / 2f

        // Where the train is in its cycle.
        val t = clock.value + phase
        val c = ((t % CycleS) + CycleS) % CycleS
        val cycles = kotlin.math.floor(t / CycleS)
        val left = -trainW - 20f * u
        val right = size.width + 20f * u
        val trainX: Float
        var stretch = 0f // + rear carriages trail behind (pulling away), - they bunch up (braking)
        when {
            !animate || c < RestS -> {
                trainX = mid
                // Settling bounce just after arriving.
                if (animate && c < 0.9f) stretch = -sin(c / 0.9f * PI.toFloat()) * exp(-c * 2.5f)
            }
            c < RestS + LeaveS -> {
                val p = (c - RestS) / LeaveS
                trainX = mid + (left - mid) * p * p * p
                stretch = sin(min(p * 2f, 1f) * PI.toFloat()) * 0.8f
            }
            c < RestS + LeaveS + GoneS -> trainX = right
            else -> {
                val p = (c - RestS - LeaveS - GoneS) / ArriveS
                val e = 1f - (1f - p) * (1f - p) * (1f - p)
                trainX = right + (mid - right) * e
            }
        }
        val inPlace = !animate || c < RestS
        // Track slides only while the train chugs in place (it is the ground moving, as seen from the train).
        val trackDist = if (animate) (cycles * RestS + min(c, RestS)) * TrackSpeed * u else 0f
        val wheelDist = trackDist + (mid - trainX)
        val moving = animate

        // Track across the whole width.
        val railY = size.height - 13f * u
        drawRect(Rail, Offset(0f, railY), Size(size.width, 3f * u))
        val step = 14f * u
        var sx = -(trackDist % step)
        while (sx < size.width) {
            drawRect(Sleeper, Offset(sx, railY + 3f * u), Size(6f * u, 5f * u))
            sx += step
        }

        withTransform({
            translate(trainX, railY - RailTop * scale * u)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            val wheelAngle = -(wheelDist / (WheelR * u * scale)) * 180f / PI.toFloat()
            // Couplings first, so carriages sit on top of them.
            cars.forEachIndexed { i, car ->
                val lag = stretch * (i + 1) * 1.1f
                drawRect(Coupler, Offset((car.x - CarGap - 1f + lag) * u, 33f * u), Size((CarGap + 3f) * u, 3f * u))
            }
            val eb = if (moving) sin(t * 16f) * 0.8f else 0f
            drawImage(engineImg, Offset(-EnginePadL * u, eb * u))
            drawEngineWheels(u, wheelAngle)
            cars.forEachIndexed { i, car ->
                val lag = stretch * (i + 1) * 1.1f
                val bob = if (moving) sin(t * 14f - i * 0.7f) * 1.3f else 0f
                translate((car.x + lag) * u, bob * u) {
                    drawImage(carImgs[i], Offset.Zero)
                    if (car.layout != null) {
                        drawWheel(6f, WheelY, WheelR, u, wheelAngle)
                        drawWheel(car.w - 6f, WheelY, WheelR, u, wheelAngle)
                    }
                }
            }
            if (animate) drawSmoke(u, t, inPlace)
        }
        }
            },
    )
}

/** Paints [block] once into a bitmap of the given pixel size. */
private fun CacheDrawScope.bake(w: Float, h: Float, block: DrawScope.() -> Unit): ImageBitmap {
    val img = ImageBitmap(ceil(w).toInt().coerceAtLeast(1), ceil(h).toInt().coerceAtLeast(1))
    CanvasDrawScope().draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(img), Size(w, h), block)
    return img
}

private fun DrawScope.drawWheel(cx: Float, cy: Float, r: Float, u: Float, angle: Float) {
    drawCircle(TrainDark, r * u, Offset(cx * u, cy * u))
    drawCircle(TrainGold, r * 0.42f * u, Offset(cx * u, cy * u))
    val a = angle * PI.toFloat() / 180f
    val dx = sin(a) * (r - 1f) * u
    val dy = cos(a) * (r - 1f) * u
    drawLine(SpokeWhite, Offset(cx * u - dx, cy * u - dy), Offset(cx * u + dx, cy * u + dy), 1.4f * u)
}

private fun DrawScope.drawEngineBody(u: Float) {
    run {
        // Cow-catcher and headlamp.
        drawPath(Path().apply { moveTo(-5f * u, 46f * u); lineTo(8f * u, 36f * u); lineTo(8f * u, 46f * u); close() }, TrainGoldDeep)
        // Boiler with gold bands.
        drawRoundRect(
            Brush.verticalGradient(listOf(BoilerTop, BoilerMid, BoilerLow), 18f * u, 36f * u),
            Offset(4f * u, 18f * u), Size(36f * u, 18f * u), CornerRadius(9f * u),
        )
        drawRect(TrainGold, Offset(16f * u, 18f * u), Size(3f * u, 18f * u))
        drawRect(TrainGold, Offset(27f * u, 18f * u), Size(3f * u, 18f * u))
        drawRoundRect(Brush.radialGradient(listOf(Color(0xFFFFF6CF), TrainGold), Offset(3f * u, 26f * u), 5f * u), Offset(0f, 22f * u), Size(6f * u, 8f * u), CornerRadius(3f * u))
        // Chimney.
        drawRoundRect(TrainDark, Offset(10f * u, 6f * u), Size(8f * u, 13f * u), CornerRadius(2f * u))
        drawRoundRect(TrainDark, Offset(7.5f * u, 4f * u), Size(13f * u, 4f * u), CornerRadius(2f * u))
        // Cab, window and gold roof.
        drawRoundRect(Brush.verticalGradient(listOf(CabTop, CabLow), 6f * u, 36f * u), Offset(36f * u, 6f * u), Size(22f * u, 30f * u), CornerRadius(5f * u))
        drawRoundRect(CabWindow, Offset(40.5f * u, 11f * u), Size(13f * u, 10f * u), CornerRadius(2.5f * u))
        drawRoundRect(TrainGold, Offset(34f * u, 3f * u), Size(26f * u, 5f * u), CornerRadius(2.5f * u))
        // Chassis.
        drawRoundRect(TrainDark, Offset(2f * u, 35f * u), Size(56f * u, 4f * u), CornerRadius(2f * u))
    }
}

private fun DrawScope.drawEngineWheels(u: Float, wheelAngle: Float) {
    drawWheel(10f, 41f, 5f, u, wheelAngle)
    drawWheel(26f, 40f, 7f, u, wheelAngle * 0.78f)
    drawWheel(46f, 40f, 7f, u, wheelAngle * 0.78f)
    // Connecting rod rides round with the big wheels.
    val a = wheelAngle * 0.78f * PI.toFloat() / 180f
    val dy = sin(a) * 2.5f
    drawLine(RodGrey, Offset(26f * u, (42f + dy) * u), Offset(46f * u, (42f + dy) * u), 2.4f * u)
}

private fun DrawScope.drawCarBody(car: Car, u: Float) {
    val w = car.w
    // Chassis under every car (the flat wagon is only this).
    drawRoundRect(TrainDark, Offset(0f, 35f * u), Size(w * u, 5f * u), CornerRadius(2f * u))
    val layout = car.layout ?: return
    // The toy block: colour with a darker base strip and a soft top light, like the toy-block headings.
    val top = BlockTop * u
    val h = (BlockBottom - BlockTop) * u
    val r = CornerRadius(7f * u)
    drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(1f * u, top + 2f * u), Size((w - 2f) * u, h), r)
    drawRoundRect(
        Brush.verticalGradient(
            0f to car.color, 0.84f to car.color,
            0.84f to lerp(car.color, Color.Black, 0.22f), 1f to lerp(car.color, Color.Black, 0.22f),
            startY = top, endY = top + h,
        ),
        Offset(1f * u, top), Size((w - 2f) * u, h), r,
    )
    drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(3f * u, top + 2f * u), Size((w - 6f) * u, 3f * u), CornerRadius(2f * u))
    drawText(
        layout,
        topLeft = Offset((w * u - layout.size.width) / 2f, top + (h - 3f * u - layout.size.height) / 2f),
    )
}

/** Puffs of smoke rising from the chimney and drifting back over the train. */
private fun DrawScope.drawSmoke(u: Float, t: Float, inPlace: Boolean) {
    val rate = if (inPlace) 0.9f else 2.2f
    for (j in 0 until 5) {
        val a = (((t * rate + j / 5f) % 1f) + 1f) % 1f
        val cx = (14f + a * 26f) * u
        val cy = (2f - a * 22f) * u
        val r = (2.5f + a * 6.5f) * u
        drawCircle(Color.White.copy(alpha = (1f - a) * 0.85f), r, Offset(cx, cy))
        drawCircle(Color(0xFFDDE8EF).copy(alpha = (1f - a) * 0.5f), r, Offset(cx, cy), style = Stroke(0.8f * u))
    }
}
