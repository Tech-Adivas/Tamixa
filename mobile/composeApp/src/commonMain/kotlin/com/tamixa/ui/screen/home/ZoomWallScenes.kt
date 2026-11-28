package com.tamixa.ui.screen.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.ancient_action_voice
import com.tamixa.composeapp.generated.resources.ancient_avatar_boy
import com.tamixa.composeapp.generated.resources.heritage_hero
import com.tamixa.composeapp.generated.resources.heritage_obj_family
import com.tamixa.composeapp.generated.resources.icon_star
import com.tamixa.composeapp.generated.resources.onboarding_voice_hero
import com.tamixa.composeapp.generated.resources.tw_kids_listen
import com.tamixa.composeapp.generated.resources.tw_world_scene
import com.tamixa.ui.strings.TwilightStrings
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Live mini-scenes shown inside the Zoom From Wall card (gallery design 106). Every scene is one Canvas that reads the
 * shared clock only while drawing, so time passing never recomposes Home. Coordinates follow the 320 × 330 dp gallery
 * card and are scaled to the real card size.
 */

private const val TAU = (2 * PI).toFloat()
private val Gold = Color(0xFFF6C65B)
private val GoldPale = Color(0xFFFFF1B8)
private val Grey = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** Draws [p] fitted inside (contain) or covering (crop) the [dst] rectangle. */
private fun DrawScope.image(p: Painter, dst: Rect, crop: Boolean = false, alpha: Float = 1f, filter: ColorFilter? = null) {
    val src = p.intrinsicSize
    if (src.width <= 0f || src.height <= 0f) return
    val s = if (crop) maxOf(dst.width / src.width, dst.height / src.height) else minOf(dst.width / src.width, dst.height / src.height)
    val w = src.width * s
    val h = src.height * s
    val l = dst.left + (dst.width - w) / 2f
    val t = dst.top + (dst.height - h) / 2f
    if (crop) {
        clipPath(Path().apply { addRect(dst) }) { translate(l, t) { with(p) { draw(Size(w, h), alpha, filter) } } }
    } else {
        translate(l, t) { with(p) { draw(Size(w, h), alpha, filter) } }
    }
}

private fun DrawScope.circleImage(p: Painter, c: Offset, r: Float, alpha: Float = 1f) {
    clipPath(Path().apply { addOval(Rect(c, r)) }) { image(p, Rect(c, r), crop = true, alpha = alpha) }
}

private fun smooth(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

private fun DrawScope.label(tm: TextMeasurer, text: String, center: Offset, style: TextStyle, alpha: Float = 1f) {
    val l = tm.measure(text, style)
    drawText(l, topLeft = Offset(center.x - l.size.width / 2f, center.y - l.size.height / 2f), alpha = alpha)
}

/** Twinkling gold sparks at fixed pseudo-random spots. */
private fun DrawScope.twinkles(t: Float, n: Int, sx: Float) {
    for (i in 0 until n) {
        val x = ((i * 37 + 11) % 96) / 100f * size.width
        val y = ((i * 53 + 7) % 90) / 100f * size.height
        val a = (0.5f + 0.5f * sin(t * 2.6f + i * 1.7f)).let { it * it }
        drawCircle(GoldPale.copy(alpha = a), radius = (1.5f + 2.2f * a) * sx, center = Offset(x, y))
    }
}

/** Avatar: grey photo → comet along a dashed arc → colour avatar pops out → mini avatars land on three stories. 3.2 s loop. */
@Composable
internal fun AvatarScene(clock: State<Float>, modifier: Modifier = Modifier) {
    val boy = painterResource(Res.drawable.ancient_avatar_boy)
    val stories = listOf(painterResource(Res.drawable.heritage_hero), painterResource(Res.drawable.tw_world_scene), painterResource(Res.drawable.tw_kids_listen))
    val tm = rememberTextMeasurer()
    val photo = TwilightStrings.wallPhoto()
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val u = (t % 3.2f) / 3.2f
        val sx = size.width / 320f
        fun p(x: Float, y: Float) = Offset(x * sx, y * size.height / 330f)
        drawRect(Brush.radialGradient(listOf(Color(0xFF1D4F8A), Color(0xFF071A2E)), center = p(96f, 100f), radius = size.width * 0.9f))
        twinkles(t, 8, sx)
        // dashed arc + comet
        val a0 = p(120f, 110f); val c1 = p(160f, 10f); val c2 = p(230f, 10f); val a1 = p(250f, 100f)
        val arc = Path().apply { moveTo(a0.x, a0.y); cubicTo(c1.x, c1.y, c2.x, c2.y, a1.x, a1.y) }
        drawPath(arc, Gold.copy(alpha = 0.75f), style = Stroke(3f * sx, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * sx, 9f * sx), -t * 40f * sx)))
        if (u in 0.2f..0.45f) {
            val q = ((u - 0.2f) / 0.24f).coerceIn(0f, 1f)
            val m = 1 - q
            val c = a0 * (m * m * m) + c1 * (3 * m * m * q) + c2 * (3 * m * q * q) + a1 * (q * q * q)
            drawCircle(Brush.radialGradient(listOf(Color.White, Gold, Color.Transparent), center = c, radius = 16f * sx), radius = 16f * sx, center = c)
        }
        // photo polaroid (squeezes a little when the comet leaves)
        val squeeze = 1f - 0.08f * sin((smooth(0.3f, 0.48f, u)) * PI.toFloat())
        rotate(-7f, pivot = p(74f, 114f)) {
            val r = Rect(p(18f, 46f), Size(112f * sx * squeeze, 136f * sx * squeeze))
            drawRoundRect(Color(0xFFF4EFE4), r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(5f * sx))
            image(boy, Rect(r.left + 6 * sx, r.top + 6 * sx, r.right - 6 * sx, r.bottom - 20 * sx), crop = true, filter = Grey)
            label(tm, photo, Offset(r.center.x, r.bottom - 10 * sx), TextStyle(color = Color(0xFF5A4A30), fontSize = 10.sp, fontWeight = FontWeight.Bold))
        }
        // burst + colour avatar pop
        if (u in 0.45f..0.72f) {
            val b = (u - 0.45f) / 0.27f
            drawCircle(Gold.copy(alpha = 1f - b), radius = (10f + 120f * b) * sx, center = p(242f, 110f), style = Stroke(3f * sx))
        }
        val pop = when {
            u < 0.44f -> 0f
            u < 0.52f -> smooth(0.44f, 0.52f, u) * 1.15f
            u < 0.58f -> 1.15f - 0.15f * smooth(0.52f, 0.58f, u)
            else -> 1f
        }
        val fade = 1f - smooth(0.92f, 1f, u)
        if (pop > 0.01f) {
            val w = 156f * sx * pop
            val c = p(242f, 104f)
            image(boy, Rect(c.x - w / 2, c.y - w * 0.62f, c.x + w / 2, c.y + w * 0.62f), alpha = fade)
        }
        // story strip with mini avatars landing
        val stripTop = 198f
        for (k in 0 until 3) {
            val left = 14f + k * (292f / 3f)
            val r = Rect(p(left, stripTop), Size((292f / 3f - 8f) * sx, 92f * size.height / 330f))
            val land = smooth(0.6f + k * 0.06f, 0.66f + k * 0.06f, u) * fade
            clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(r, androidx.compose.ui.geometry.CornerRadius(12f * sx))) }) {
                image(stories[k], r, crop = true)
            }
            drawRoundRect(Gold.copy(alpha = 0.6f + 0.4f * land), r.topLeft, r.size, androidx.compose.ui.geometry.CornerRadius(12f * sx), style = Stroke(2f * sx))
            if (land > 0.01f) {
                val c = Offset(r.right - 14f * sx, r.bottom - 12f * sx)
                val rr = 23f * sx * (if (land < 1f) land * 1.2f else 1f)
                drawCircle(Color(0xFF1D4F8A), rr, c)
                circleImage(boy, c, rr * 0.92f)
                drawCircle(Gold, rr, c, style = Stroke(2f * sx))
            }
        }
    }
}

/**
 * Voice cloning: a rainbow voice spectrum around the mic with sparks spiralling in → a four-colour voiceprint ribbon
 * scanned by light → Grandma's portrait in a gold spectrum while the story's words float out. 9 s loop, no % or bars.
 */
@Composable
internal fun VoiceScene(clock: State<Float>, modifier: Modifier = Modifier) {
    val mic = painterResource(Res.drawable.ancient_action_voice)
    val grandma = painterResource(Res.drawable.onboarding_voice_hero)
    val tm = rememberTextMeasurer()
    val words = remember(TwilightStrings.wallVoiceWords()) { TwilightStrings.wallVoiceWords().split(' ') }
    val chips = listOf(TwilightStrings.wallVoiceListening(), TwilightStrings.wallVoicePrint(), TwilightStrings.wallVoicePlaying())
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            val e = t % 9f
            val phase = if (e < 3.6f) 0 else if (e < 5.8f) 1 else 2
            val sx = size.width / 320f
            val c = Offset(size.width / 2f, size.height * 0.42f)
            drawRect(Brush.radialGradient(listOf(if (phase == 2) Color(0xFF4A2A18) else Color(0xFF3A1450), Color(0xFF14061F), Color(0xFF07020C)), center = c, radius = size.width * 0.85f))
            val env = 0.35f + 0.65f * abs(sin(t * 2.1f)) * abs(sin(t * 4.7f + 1f))
            if (phase != 1) {
                val r0 = (if (phase == 0) 56f else 76f) * sx
                for (i in 0 until 72) {
                    val a = i / 72f * TAU + t * 0.4f
                    val v = (0.2f + 0.8f * abs(sin(t * 9f + i * 0.5f) * sin(t * 5f + i * 0.23f))) * env
                    val len = (8f + v * (if (phase == 0) 48f else 42f)) * sx
                    val col = if (phase == 0) Color.hsv((170f + i / 72f * 150f) % 360f, 0.55f, 1f) else Color.hsv(34f + sin(i / 72f * TAU * 2) * 14f, 0.7f, 1f)
                    drawLine(col, c + Offset(cos(a), sin(a)) * r0, c + Offset(cos(a), sin(a)) * (r0 + len), strokeWidth = 3f * sx, cap = StrokeCap.Round)
                }
            }
            when (phase) {
                0 -> {
                    for (s in 0 until 26) {
                        val q = ((t * 0.9f + s * 0.137f) % 1f)
                        val r = (170f - 114f * q) * sx
                        val a = s * 2.4f + q * 5f
                        val col = if (s % 2 == 0) Color(0xFF5FF6E0) else Color(0xFFFF9AD5)
                        drawCircle(col.copy(alpha = 0.9f * (1f - q * 0.6f)), 2.2f * sx, c + Offset(cos(a), sin(a)) * r)
                    }
                    val mr = 48f * sx * (1f + env * 0.12f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF7A2F9E), Color(0xFF2A0B3D)), center = c, radius = mr), mr, c)
                    drawCircle(Gold, mr, c, style = Stroke(2f * sx))
                    image(mic, Rect(c, mr * 0.78f))
                }
                1 -> {
                    val k = (e - 3.6f) / 2.2f
                    val cols = listOf(Color(0xE65FF6E0), Color(0xD9C77DFF), Color(0xCCFF9AD5), Color(0xF2F6C65B))
                    for (j in 0 until 4) {
                        val path = Path()
                        var x = 10f * sx
                        while (x <= size.width - 10f * sx) {
                            val xd = x / sx
                            val taper = sin(((x - 10f * sx) / (size.width - 20f * sx)) * PI.toFloat())
                            val y = c.y + sin(xd * 0.045f + t * 6f + j * 1.4f) * sin(xd * 0.013f - t * 2f + j) * 54f * sx * taper * (0.5f + env * 0.5f) * (1f - j * 0.15f)
                            if (x == 10f * sx) path.moveTo(x, y) else path.lineTo(x, y)
                            x += 4f * sx
                        }
                        drawPath(path, cols[j], style = Stroke((3f - j * 0.5f) * sx, cap = StrokeCap.Round))
                    }
                    val scanX = 10f * sx + k * (size.width - 20f * sx)
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, GoldPale.copy(alpha = 0.85f)), startX = scanX - 36f * sx, endX = scanX + 4f * sx), Offset(scanX - 36f * sx, c.y - 80f * sx), Size(40f * sx, 160f * sx))
                }
                else -> {
                    val pop = smooth(5.8f, 6.3f, e)
                    val pr = 68f * sx * (0.3f + 0.7f * pop)
                    drawCircle(Gold.copy(alpha = 0.35f), pr + 9f * sx, c)
                    circleImage(grandma, c, pr)
                    drawCircle(Gold, pr, c, style = Stroke(3f * sx))
                    words.forEachIndexed { i, w ->
                        val q = ((e - 5.8f - i * 0.5f) / 3f).let { if (it < 0f) -1f else it % 1f }
                        if (q >= 0f) {
                            val pos = c + Offset((i - words.size / 2f) * 40f * sx * q, -130f * sx * q)
                            label(tm, w, pos, TextStyle(color = GoldPale, fontSize = 17.sp, fontWeight = FontWeight.Black), alpha = (1f - q).coerceIn(0f, 1f) * smooth(0f, 0.15f, q))
                        }
                    }
                }
            }
            twinkles(t, 6, sx)
            // status chip
            val chip = chips[phase]
            val layout = tm.measure(chip, TextStyle(color = GoldPale, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            val cw = layout.size.width + 28f * sx
            val ch = layout.size.height + 12f * sx
            val top = size.height * 0.8f
            drawRoundRect(Color(0x99000000), Offset((size.width - cw) / 2f, top), Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(ch / 2f))
            drawRoundRect(Gold, Offset((size.width - cw) / 2f, top), Size(cw, ch), androidx.compose.ui.geometry.CornerRadius(ch / 2f), style = Stroke(1.5f * sx))
            drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2f, top + 6f * sx))
        }
    }
}

/** Family: four family voice orbs with live sound bars send light pulses down golden lines into one family story. */
@Composable
internal fun FamilyScene(clock: State<Float>, modifier: Modifier = Modifier) {
    val family = painterResource(Res.drawable.heritage_obj_family)
    val boy = painterResource(Res.drawable.ancient_avatar_boy)
    val tm = rememberTextMeasurer()
    val names = listOf(TwilightStrings.wallGrandma(), TwilightStrings.wallGrandpa(), TwilightStrings.wallMum(), TwilightStrings.wallDad())
    val cols = listOf(Color(0xFFB4531A), Color(0xFF1D5FA8), Color(0xFFB23A48), Color(0xFF0F7A5C))
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        val sy = size.height / 330f
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
        val center = p(160f, 150f)
        drawRect(Brush.radialGradient(listOf(Color(0xFF6B1E3A), Color(0xFF25081A), Color(0xFF0D0309)), center = center, radius = size.width * 0.8f))
        drawCircle(Color(0x55FF7A9A).copy(alpha = 0.25f + 0.15f * sin(t * 2.6f)), 105f * sx, center)
        val nodes = listOf(p(50f, 62f), p(270f, 62f), p(50f, 222f), p(270f, 222f))
        nodes.forEachIndexed { k, n ->
            drawLine(Gold.copy(alpha = 0.55f), n, center, 2f * sx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * sx, 7f * sx), -t * 20f * sx))
            for (j in 0 until 2) {
                val q = ((t / 1.8f + k * 0.25f + j * 0.5f) % 1f)
                val pos = n + (center - n) * q
                drawCircle(Color.White.copy(alpha = smooth(0f, 0.15f, q) * (1f - smooth(0.88f, 1f, q))), 5f * sx, pos)
                drawCircle(Gold.copy(alpha = 0.35f * (1f - q)), 10f * sx, pos)
            }
        }
        val bob = sin(t * 1.85f) * 6f * sx
        image(family, Rect(center.x - 75f * sx, center.y - 80f * sy + bob, center.x + 75f * sx, center.y + 70f * sy + bob))
        nodes.forEachIndexed { k, n ->
            val r = 33f * sx
            val rip = (t / 2f + k * 0.25f) % 1f
            drawCircle(Gold.copy(alpha = 0.9f * (1f - rip)), r * (1f + 0.5f * rip), n, style = Stroke(2f * sx))
            drawCircle(Brush.radialGradient(listOf(cols[k], Color(0xFF12040C)), center = n, radius = r), r, n)
            drawCircle(Gold, r, n, style = Stroke(2f * sx))
            for (b in 0 until 5) {
                val h = (6f + (14f + (b * 9) % 22) * (0.5f + 0.5f * sin(t * 12f + b + k))) * sx
                drawLine(GoldPale, Offset(n.x + (b - 2) * 7f * sx, n.y - h / 2), Offset(n.x + (b - 2) * 7f * sx, n.y + h / 2), 4f * sx, cap = StrokeCap.Round)
            }
            label(tm, names[k], n + Offset(0f, 46f * sx), TextStyle(color = GoldPale, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        }
        for (h in 0 until 3) {
            val q = ((t / 2.8f + h * 0.32f) % 1f)
            label(tm, "♥", p(125f + h * 38f, 120f - 60f * q), TextStyle(color = Color(0xFFFF7A9A), fontSize = 20.sp), alpha = (1f - q) * smooth(0f, 0.2f, q))
        }
        val kc = p(160f, 268f)
        val kr = 27f * sx * (1f + 0.05f * sin(t * 3.2f))
        drawCircle(Color(0xFF1D4F8A), kr, kc)
        circleImage(boy, kc, kr)
        drawCircle(Gold, kr, kc, style = Stroke(2f * sx))
        twinkles(t, 6, sx)
    }
}

/** Shared backdrop for the object scenes: feature-colour glow, a gold floor ring with a spreading ripple. */
private fun DrawScope.objectStage(t: Float, color: Color, sx: Float) {
    val c = Offset(size.width / 2f, size.height * 0.46f)
    drawRect(Brush.radialGradient(listOf(color, Color(0xFF05100F)), center = c, radius = size.width * 0.85f))
    val ring = Rect(Offset(size.width / 2f - 110f * sx, size.height * 0.8f - 22f * sx), Size(220f * sx, 44f * sx))
    drawOval(Brush.radialGradient(listOf(Gold.copy(alpha = 0.45f), Color.Transparent), center = ring.center, radius = 110f * sx), ring.topLeft, ring.size)
    drawOval(Gold, ring.topLeft, ring.size, style = Stroke(3f * sx))
    val rip = (t / 2.4f) % 1f
    val grow = 1f + 0.45f * rip
    drawOval(Gold.copy(alpha = 0.9f * (1f - rip)), Offset(ring.center.x - ring.width * grow / 2, ring.center.y - ring.height * grow / 2), Size(ring.width * grow, ring.height * grow), style = Stroke(2f * sx))
}

/** எதிர் புதிர்: the mirror boy, three viewpoint lights that glow in turn (pink, gold, blue) and a swinging truth meter. */
@Composable
internal fun RashomonScene(clock: State<Float>, art: DrawableResource, color: Color, modifier: Modifier = Modifier) {
    val obj = painterResource(art)
    val tm = rememberTextMeasurer()
    val truth = TwilightStrings.wallTruth()
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        objectStage(t, color, sx)
        val views = listOf(Color(0xFFFF7A9A), Gold, Color(0xFF6FB6FF))
        val lit = ((t / 1.2f).toInt()) % 3
        for (k in 0 until 3) {
            val cx = size.width * (0.22f + k * 0.28f)
            val cy = size.height * 0.2f
            val on = if (k == lit) 1f else 0.25f
            drawCircle(Brush.radialGradient(listOf(views[k].copy(alpha = 0.9f * on), Color.Transparent), center = Offset(cx, cy), radius = 46f * sx), 46f * sx, Offset(cx, cy))
            drawCircle(views[k].copy(alpha = 0.6f + 0.4f * on), 9f * sx, Offset(cx, cy))
            if (k == lit) drawLine(views[k].copy(alpha = 0.35f), Offset(cx, cy), Offset(size.width / 2f, size.height * 0.5f), 10f * sx, cap = StrokeCap.Round)
        }
        val bob = sin(t * 1.9f) * 7f * sx
        val c = Offset(size.width / 2f, size.height * 0.52f)
        image(obj, Rect(c.x - 100f * sx, c.y - 105f * sx + bob, c.x + 100f * sx, c.y + 80f * sx + bob))
        val mc = Offset(size.width / 2f, size.height * 0.94f)
        val mr = 44f * sx
        drawArc(Brush.sweepGradient(listOf(views[0], views[1], views[2], views[0]), center = mc), 180f, 180f, false, Offset(mc.x - mr, mc.y - mr), Size(mr * 2, mr * 2), style = Stroke(6f * sx))
        val ang = PI.toFloat() * (1.5f + 0.32f * sin(t * 1.7f))
        drawLine(GoldPale, mc, mc + Offset(cos(ang), sin(ang)) * (mr - 6f * sx), 3f * sx, cap = StrokeCap.Round)
        label(tm, truth, Offset(size.width / 2f, size.height * 0.07f), TextStyle(color = GoldPale, fontSize = 12.sp, fontWeight = FontWeight.Bold), alpha = 0.9f)
        twinkles(t, 6, sx)
    }
}

/** கதைக்களம்: the string puppets swing like real puppets under a moving spotlight, framed by swaying red curtains. */
@Composable
internal fun ArenaScene(clock: State<Float>, art: DrawableResource, color: Color, modifier: Modifier = Modifier) {
    val obj = painterResource(art)
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        objectStage(t, color, sx)
        val beamX = size.width * (0.5f + 0.18f * sin(t * 0.8f))
        val beam = Path().apply { moveTo(beamX - 14f * sx, 0f); lineTo(beamX + 14f * sx, 0f); lineTo(beamX + 120f * sx, size.height); lineTo(beamX - 120f * sx, size.height); close() }
        drawPath(beam, Brush.verticalGradient(listOf(GoldPale.copy(alpha = 0.45f), Color.Transparent)))
        val pivot = Offset(size.width / 2f, size.height * 0.06f)
        rotate(sin(t * 1.6f) * 6f, pivot = pivot) {
            image(obj, Rect(size.width / 2f - 125f * sx, size.height * 0.08f, size.width / 2f + 125f * sx, size.height * 0.78f))
        }
        val sway = sin(t * 1.1f) * 6f * sx
        val w = 46f * sx
        val left = Path().apply { moveTo(0f, 0f); lineTo(w + 18f * sx + sway, 0f); quadraticTo(w * 0.6f + sway, size.height * 0.5f, w + sway, size.height); lineTo(0f, size.height); close() }
        val right = Path().apply { moveTo(size.width, 0f); lineTo(size.width - w - 18f * sx + sway, 0f); quadraticTo(size.width - w * 0.6f + sway, size.height * 0.5f, size.width - w + sway, size.height); lineTo(size.width, size.height); close() }
        val curtain = listOf(Color(0xFF7A0F1E), Color(0xFFB3202E), Color(0xFF5A0A14))
        drawPath(left, Brush.horizontalGradient(curtain, startX = 0f, endX = w + 18f * sx))
        drawPath(right, Brush.horizontalGradient(curtain.reversed(), startX = size.width - w - 18f * sx, endX = size.width))
        drawRect(Brush.verticalGradient(listOf(Color(0xFFB3202E), Color(0xFF7A0F1E))), size = Size(size.width, 16f * sx))
        twinkles(t, 7, sx)
    }
}

/** கற்போம்: a gold pencil tip traces the letter அ (A in English) from left to right, then three stars pop. 4.5 s loop. */
@Composable
internal fun LearnScene(clock: State<Float>, art: DrawableResource, color: Color, modifier: Modifier = Modifier) {
    val obj = painterResource(art)
    val star = painterResource(Res.drawable.icon_star)
    val tm = rememberTextMeasurer()
    val letter = TwilightStrings.wallLearnLetter()
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        objectStage(t, color, sx)
        val u = (t % 4.5f) / 4.5f
        val layout = tm.measure(letter, TextStyle(fontSize = (150f * sx / density).sp, fontWeight = FontWeight.Black))
        val tl = Offset((size.width - layout.size.width) / 2f, size.height * 0.42f - layout.size.height / 2f)
        drawText(layout, color = Color.White.copy(alpha = 0.22f), topLeft = tl, drawStyle = Stroke(2f * sx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * sx, 7f * sx))))
        val reveal = smooth(0.05f, 0.62f, u)
        val edge = tl.x + layout.size.width * reveal
        clipPath(Path().apply { addRect(Rect(tl.x, tl.y, edge, tl.y + layout.size.height)) }) {
            drawText(layout, brush = Brush.verticalGradient(listOf(GoldPale, Gold, Color(0xFFB07A26)), startY = tl.y, endY = tl.y + layout.size.height), topLeft = tl)
        }
        if (reveal > 0.01f && reveal < 0.99f) {
            val py = tl.y + layout.size.height * (0.5f + 0.3f * sin(u * 40f))
            drawCircle(Brush.radialGradient(listOf(Color.White, Gold, Color.Transparent), center = Offset(edge, py), radius = 14f * sx), 14f * sx, Offset(edge, py))
        }
        for (k in 0 until 3) {
            val s = smooth(0.66f + k * 0.06f, 0.72f + k * 0.06f, u) * (1f - smooth(0.95f, 1f, u))
            if (s > 0.01f) {
                val c = Offset(size.width / 2f + (k - 1) * 46f * sx, size.height * 0.72f)
                val r = 20f * sx * (if (s < 1f) s * 1.25f else 1f)
                image(star, Rect(c, r))
            }
        }
        image(obj, Rect(Offset(size.width - 52f * sx, 52f * sx), 40f * sx), alpha = 0.95f)
        twinkles(t, 6, sx)
    }
}

/** உலக அறிவு: the globe floats and turns while a little plane circles it and map pins pop up one after another. */
@Composable
internal fun WorldScene(clock: State<Float>, art: DrawableResource, color: Color, modifier: Modifier = Modifier) {
    val obj = painterResource(art)
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        objectStage(t, color, sx)
        val c = Offset(size.width / 2f, size.height * 0.45f + sin(t * 1.7f) * 7f * sx)
        val orbit = Rect(Offset(c.x - 135f * sx, c.y - 38f * sx), Size(270f * sx, 76f * sx))
        drawOval(Color(0xFF5FF6E0).copy(alpha = 0.55f), orbit.topLeft, orbit.size, style = Stroke(2f * sx, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * sx, 6f * sx), -t * 30f * sx)))
        val a = t * 1.3f
        val plane = Offset(c.x + cos(a) * 135f * sx, c.y + sin(a) * 38f * sx)
        val behind = sin(a) < 0f
        if (behind) drawCircle(GoldPale, 5f * sx, plane)
        rotate(sin(t * 0.5f) * 8f, pivot = c) { image(obj, Rect(c, 105f * sx)) }
        val pins = listOf(Offset(-40f, -30f), Offset(30f, -50f), Offset(45f, 20f), Offset(-20f, 40f))
        pins.forEachIndexed { k, o ->
            val q = (t / 3.2f + k * 0.25f) % 1f
            val s = smooth(0f, 0.12f, q) * (1f - smooth(0.8f, 1f, q))
            if (s > 0.01f) {
                val p = c + Offset(o.x * sx, o.y * sx - 10f * sx * s)
                drawLine(Color(0xFFE2475E), p, p + Offset(0f, 12f * sx * s), 3f * sx * s, cap = StrokeCap.Round)
                drawCircle(Color(0xFFE2475E), 7f * sx * s, p)
                drawCircle(Color.White, 2.5f * sx * s, p)
            }
        }
        if (!behind) drawCircle(Brush.radialGradient(listOf(Color.White, Gold, Color.Transparent), center = plane, radius = 12f * sx), 12f * sx, plane)
        twinkles(t, 8, sx)
    }
}

/** பாடல்கள்: notes float up, an equaliser dances and the rhyme's words light up one by one like karaoke. */
@Composable
internal fun SongsScene(clock: State<Float>, art: DrawableResource, color: Color, modifier: Modifier = Modifier) {
    val obj = painterResource(art)
    val tm = rememberTextMeasurer()
    val words = remember(TwilightStrings.wallSongWords()) { TwilightStrings.wallSongWords().split(' ') }
    Canvas(modifier.fillMaxSize()) {
        val t = clock.value
        val sx = size.width / 320f
        objectStage(t, color, sx)
        val c = Offset(size.width / 2f, size.height * 0.34f)
        val bounce = abs(sin(t * 3.2f)) * 10f * sx
        image(obj, Rect(c.x - 70f * sx, c.y - 75f * sx - bounce, c.x + 70f * sx, c.y + 65f * sx - bounce))
        for (n in 0 until 6) {
            val q = (t / 2.6f + n * 0.17f) % 1f
            val x = size.width * (0.15f + n * 0.15f) + sin(q * 6f + n) * 10f * sx
            val y = size.height * 0.62f - q * size.height * 0.5f
            label(tm, if (n % 2 == 0) "♪" else "♫", Offset(x, y), TextStyle(color = GoldPale, fontSize = 22.sp, fontWeight = FontWeight.Black), alpha = (1f - q) * smooth(0f, 0.15f, q))
        }
        val active = ((t / 0.9f).toInt()) % (words.size + 1)
        val styleOn = TextStyle(color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Black)
        val styleOff = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 20.sp, fontWeight = FontWeight.Black)
        val layouts = words.mapIndexed { i, w -> tm.measure(w, if (i < active) styleOn else styleOff) }
        val gap = 8f * sx
        val total = layouts.sumOf { it.size.width.toDouble() }.toFloat() + gap * (layouts.size - 1)
        var x = (size.width - total) / 2f
        val y = size.height * 0.62f
        layouts.forEach { l -> drawText(l, topLeft = Offset(x, y)); x += l.size.width + gap }
        for (b in 0 until 22) {
            val h = (6f + abs(sin(t * 7f + b * 0.7f)) * 26f) * sx
            val bx = size.width / 2f + (b - 10.5f) * 9f * sx
            drawLine(Brush.verticalGradient(listOf(GoldPale, Gold)), Offset(bx, size.height * 0.88f), Offset(bx, size.height * 0.88f - h), 5f * sx, cap = StrokeCap.Round)
        }
        twinkles(t, 6, sx)
    }
}
