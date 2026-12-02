package com.tamixa.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer

/**
 * The Tamixa character's head as in the brand logo (2026-12-01, the user's pick "Giggle"): a leaf-shaped maroon hood
 * pointed at both sides with the hooked tip at the top-right, an almond cream face, arched brows, dot eyes and a small
 * smile; light on the hood and a darker rim inside it give it depth. Drawn as vectors (sharp at any size, no picture).
 *
 * Giggle loop (4 s): she rests and blinks, then her eyes close into happy arcs, her mouth opens and she shakes with
 * laughter while the hood tip bounces. [spin] (0..1) is the tap reaction: a hop and one full turn around. Every
 * animated value is read only in the layer and draw phases, so the bar does not recompose each frame. With
 * [animate] false she stays still.
 */
@Composable
internal fun TamixaHeadMascot(modifier: Modifier, animate: Boolean, spin: State<Float>? = null) {
    val clock = if (animate) {
        rememberInfiniteTransition(label = "tamixaGiggle").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(GIGGLE_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "tamixaGiggleClock",
        )
    } else {
        null
    }
    val paths = remember { HeadPaths() }
    Canvas(
        modifier.graphicsLayer {
            val t = clock?.value ?: 0f
            val u = size.width / 96f // one pixel of the approved 96-px-wide design
            val s = spin?.value ?: 0f
            transformOrigin = TransformOrigin(0.5f, 1f)
            translationX = SHAKE_X.at(t) * u
            translationY = (SHAKE_Y.at(t) - HOP.at(s) * 30f) * u
            rotationZ = SHAKE_ROT.at(t)
            rotationY = s * 360f
            cameraDistance = 10f * density
        },
    ) {
        val t = clock?.value ?: 0f
        drawHead(paths, t)
    }
}

/** Loop length of the giggle. */
private const val GIGGLE_MS = 4000

/** Design units (the logo traced at 420 × 630; the head is x 20..400, y 0..260). */
private const val VIEW_X = 20f
private const val VIEW_W = 380f
internal const val TAMIXA_HEAD_ASPECT = 380f / 260f

private val HoodLight = Color(0xFFD0305E)
private val Hood = Color(0xFF930A30)
private val HoodDark = Color(0xFF4E0318)
private val Rim = Color(0xFF3E0214)
private val FaceLight = Color(0xFFFFFAF3)
private val Face = Color(0xFFFEF0E1)
private val FaceEdge = Color(0xFFE8CDB0)
private val Ink = Color(0xFF1A1010)
private val Cheek = Color(0xFFF48FA0)

/** Piecewise curve through (time, value) keys, eased between keys. */
private class Keys(vararg pairs: Pair<Float, Float>) {
    private val k = pairs.toList()
    fun at(t: Float): Float {
        if (t <= k.first().first) return k.first().second
        for (i in 1 until k.size) {
            val (t1, v1) = k[i]
            if (t <= t1) {
                val (t0, v0) = k[i - 1]
                val f = if (t1 > t0) (t - t0) / (t1 - t0) else 1f
                val e = f * f * (3f - 2f * f)
                return v0 + (v1 - v0) * e
            }
        }
        return k.last().second
    }
}

// Giggle keys, in mock pixels and degrees (from the approved design).
private val SHAKE_X = Keys(0f to 0f, .30f to 0f, .34f to -2f, .38f to 2f, .42f to -2f, .46f to 2f, .50f to -2f, .54f to 2f, .58f to 0f, 1f to 0f)
private val SHAKE_Y = Keys(0f to 0f, .30f to 0f, .34f to -3f, .38f to 0f, .42f to -3f, .46f to 0f, .50f to -3f, .54f to 0f, .58f to -2f, .64f to 0f, 1f to 0f)
private val SHAKE_ROT = Keys(0f to 0f, .30f to 0f, .34f to -4f, .38f to 4f, .42f to -4f, .46f to 4f, .50f to -3f, .54f to 3f, .58f to -2f, .64f to 0f, 1f to 0f)
private val TIP_ROT = Keys(0f to 0f, .30f to 0f, .38f to -18f, .46f to 16f, .54f to -12f, .64f to 0f, 1f to 0f)
private val HAPPY = Keys(0f to 0f, .28f to 0f, .30f to 1f, .66f to 1f, .68f to 0f, 1f to 0f)
private val BLINK = Keys(0f to 1f, .12f to 1f, .135f to .1f, .15f to 1f, .88f to 1f, .895f to .1f, .91f to 1f, 1f to 1f)
/** Tap hop height (0..1 of the jump) over the spin progress. */
private val HOP = Keys(0f to 0f, .4f to 1f, .8f to 0f, 1f to 0f)

private class HeadPaths {
    val tip = Path().apply {
        moveTo(232f, 40f); cubicTo(262f, 34f, 286f, 28f, 306f, 6f); cubicTo(314f, 30f, 304f, 52f, 290f, 66f); lineTo(250f, 60f); close()
    }
    val hood = Path().apply {
        moveTo(35f, 140f); cubicTo(70f, 82f, 150f, 40f, 250f, 34f); cubicTo(300f, 50f, 300f, 60f, 296f, 70f)
        cubicTo(334f, 90f, 360f, 115f, 380f, 140f); cubicTo(342f, 200f, 272f, 246f, 210f, 250f); cubicTo(140f, 246f, 70f, 200f, 35f, 140f); close()
    }
    val shine = Path().apply { moveTo(70f, 120f); cubicTo(110f, 80f, 160f, 58f, 220f, 52f) }
    val rim = Path().apply {
        moveTo(86f, 144f); cubicTo(116f, 106f, 170f, 90f, 232f, 90f); cubicTo(274f, 90f, 306f, 104f, 338f, 140f)
        cubicTo(304f, 190f, 262f, 234f, 212f, 238f); cubicTo(158f, 234f, 114f, 192f, 86f, 144f); close()
    }
    val face = Path().apply {
        moveTo(92f, 142f); cubicTo(120f, 110f, 172f, 96f, 232f, 96f); cubicTo(272f, 96f, 302f, 108f, 332f, 140f)
        cubicTo(300f, 186f, 260f, 228f, 212f, 232f); cubicTo(160f, 228f, 118f, 188f, 92f, 142f); close()
    }
    val brows = Path().apply {
        moveTo(138f, 128f); quadraticTo(160f, 114f, 182f, 125f)
        moveTo(244f, 125f); quadraticTo(266f, 114f, 288f, 128f)
    }
    val happyEyes = Path().apply {
        moveTo(146f, 162f); quadraticTo(160f, 146f, 174f, 162f)
        moveTo(252f, 162f); quadraticTo(266f, 146f, 280f, 162f)
    }
    val smile = Path().apply { moveTo(190f, 198f); quadraticTo(213f, 214f, 238f, 198f) }
    val hoodBrush = Brush.radialGradient(
        0f to HoodLight, 0.5f to Hood, 1f to HoodDark,
        center = Offset(35f + 0.38f * 345f, 6f + 0.28f * 244f), radius = 0.8f * 300f,
    )
    val faceBrush = Brush.radialGradient(
        0f to FaceLight, 0.75f to Face, 1f to FaceEdge,
        center = Offset(92f + 0.45f * 240f, 96f + 0.35f * 136f), radius = 0.7f * 190f,
    )
}

private fun DrawScope.drawHead(p: HeadPaths, t: Float) {
    val k = size.width / VIEW_W
    // Soft shadow under the head.
    drawOval(
        Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(size.width * 0.27f, size.height * 0.94f),
        size = androidx.compose.ui.geometry.Size(size.width * 0.46f, size.height * 0.08f),
    )
    scale(k, k, pivot = Offset.Zero) {
        translate(left = -VIEW_X) {
            // Hood tip swings from its base.
            rotate(TIP_ROT.at(t), pivot = Offset(240f, 66f)) { drawPath(p.tip, p.hoodBrush) }
            drawPath(p.hood, p.hoodBrush)
            drawPath(p.shine, Color.White.copy(alpha = 0.3f), style = Stroke(10f, cap = StrokeCap.Round))
            drawPath(p.rim, Rim.copy(alpha = 0.55f))
            drawPath(p.face, p.faceBrush)
            clipPath(p.face) {
                drawOval(Cheek.copy(alpha = 0.55f), topLeft = Offset(139f, 178.5f), size = androidx.compose.ui.geometry.Size(26f, 15f))
                drawOval(Cheek.copy(alpha = 0.55f), topLeft = Offset(261f, 178.5f), size = androidx.compose.ui.geometry.Size(26f, 15f))
            }
            drawPath(p.brows, Ink, style = Stroke(5f, cap = StrokeCap.Round))
            val happy = HAPPY.at(t)
            if (happy < 1f) {
                // Dot eyes with a shine; they blink now and then.
                scale(1f, BLINK.at(t), pivot = Offset(213f, 158f)) {
                    val a = 1f - happy
                    drawCircle(Ink.copy(alpha = a), 12.5f, Offset(160f, 158f))
                    drawCircle(Ink.copy(alpha = a), 12.5f, Offset(266f, 158f))
                    drawCircle(Color.White.copy(alpha = a), 4f, Offset(164f, 153f))
                    drawCircle(Color.White.copy(alpha = a), 4f, Offset(270f, 153f))
                }
            }
            if (happy > 0f) drawPath(p.happyEyes, Ink.copy(alpha = happy), style = Stroke(6f, cap = StrokeCap.Round))
            // The smile opens wider while she laughs.
            scale(1f + 0.3f * happy, 1f + 0.8f * happy, pivot = Offset(213f, 204f)) {
                drawPath(p.smile, Ink, style = Stroke(5f, cap = StrokeCap.Round))
            }
        }
    }
}
