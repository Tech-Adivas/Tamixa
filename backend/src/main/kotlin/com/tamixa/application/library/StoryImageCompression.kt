package com.tamixa.application.library

import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/**
 * Image model output (PNG, ~1-1.5 MB) → JPEG at most [MAX_SIDE] px (~100-200 KB), so story pictures open quickly on
 * phones. Returns null when the bytes can't be read (callers then keep the original).
 */
object StoryImageCompression {
    private const val MAX_SIDE = 1024
    private const val QUALITY = 0.85f

    /**
     * [trimFrame]: the image model sometimes draws the scene inside a circle or rounded frame on a flat black or white
     * background, although the prompt asks for full-bleed; such a frame is cut off and the scene fills the picture
     * again (see [removeFrame]).
     */
    fun toJpeg(imageBytes: ByteArray, maxSide: Int = MAX_SIDE, trimFrame: Boolean = false): ByteArray? = try {
        val read = ImageIO.read(imageBytes.inputStream())
        // Transparent corners (some frames are drawn that way) become white first, so the frame check sees them.
        val source = if (read != null && trimFrame) removeFrame(flattenOnWhite(read)) else read
        if (source == null) {
            null
        } else {
            val scale = minOf(1.0, maxSide.toDouble() / maxOf(source.width, source.height))
            val w = (source.width * scale).toInt().coerceAtLeast(1)
            val h = (source.height * scale).toInt().coerceAtLeast(1)
            val rgb = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            rgb.createGraphics().apply {
                setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                drawImage(source, 0, 0, w, h, java.awt.Color.WHITE, null)
                dispose()
            }
            val writer = ImageIO.getImageWritersByFormatName("jpg").next()
            val out = ByteArrayOutputStream()
            ImageIO.createImageOutputStream(out).use { stream ->
                writer.output = stream
                val params = writer.defaultWriteParam.apply {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = QUALITY
                }
                writer.write(null, IIOImage(rgb, null, null), params)
                writer.dispose()
            }
            out.toByteArray()
        }
    } catch (e: Exception) {
        null
    }

    /**
     * A scene drawn inside a frame (circle, rounded square, vignette) on a flat background of any colour: crops to the
     * scene inside the frame, past its rounded corners, then scales it back to the picture's size (keeping its shape,
     * centre-cropped). Returns [image] unchanged when the four corners are not one flat colour, or when
     * the scene inside would be too small to keep.
     */
    fun removeFrame(image: BufferedImage): BufferedImage {
        val w = image.width
        val h = image.height
        if (w < 64 || h < 64) return image
        // A real frame is flat over a big corner area; a dark scene (night, cave) has texture there.
        val corner = maxOf(16, minOf(w, h) / 40)
        val samples = listOf(0 to 0, w - corner to 0, 0 to h - corner, w - corner to h - corner).map { (x0, y0) ->
            val px = (0 until corner).flatMap { dy -> (0 until corner).map { dx -> image.getRGB(x0 + dx, y0 + dy) } }
            px
        }
        val all = samples.flatten()
        val r = all.sumOf { it shr 16 and 0xFF } / all.size
        val g = all.sumOf { it shr 8 and 0xFF } / all.size
        val b = all.sumOf { it and 0xFF } / all.size
        fun diff(p: Int): Int = maxOf(kotlin.math.abs((p shr 16 and 0xFF) - r), kotlin.math.abs((p shr 8 and 0xFF) - g), kotlin.math.abs((p and 0xFF) - b))
        val flat = all.all { diff(it) < FRAME_FLAT_TOLERANCE }
        // Any flat colour: frames come on black, white, teal, slate…; a real scene is never this flat in all four corners.
        if (!flat) return image
        fun isBorder(x: Int, y: Int) = diff(image.getRGB(x, y)) < FRAME_EDGE_TOLERANCE
        // Rows / columns that are mostly scene, from each side.
        fun rowIsScene(y: Int) = (0 until w step 2).count { !isBorder(it, y) } > w / 4
        fun colIsScene(x: Int) = (0 until h step 2).count { !isBorder(x, it) } > h / 4
        var top = (0 until h).firstOrNull { rowIsScene(it) } ?: return image
        var bottom = (h - 1 downTo 0).firstOrNull { rowIsScene(it) } ?: return image
        var left = (0 until w).firstOrNull { colIsScene(it) } ?: return image
        var right = (w - 1 downTo 0).firstOrNull { colIsScene(it) } ?: return image
        // Past the frame's rounded corners: step in diagonally from each corner of the box until the scene starts.
        val inset = listOf(left to top to (1 to 1), right to top to (-1 to 1), left to bottom to (1 to -1), right to bottom to (-1 to -1))
            .maxOf { (start, dir) ->
                var step = 0
                var x = start.first
                var y = start.second
                while (step < minOf(w, h) / 3 && isBorder(x, y)) {
                    x += dir.first; y += dir.second; step++
                }
                step
            } + FRAME_EXTRA_INSET
        left += inset; right -= inset; top += inset; bottom -= inset
        val cw = right - left + 1
        val ch = bottom - top + 1
        if (cw < w / 2 || ch < h / 2) return image
        // Keep the picture's shape: centre-crop the scene to the original aspect, then scale it back up.
        val aspect = w.toDouble() / h
        val (fw, fh) = if (cw.toDouble() / ch > aspect) ((ch * aspect).toInt() to ch) else (cw to (cw / aspect).toInt())
        val fx = left + (cw - fw) / 2
        val fy = top + (ch - fh) / 2
        val out = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        out.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            drawImage(image, 0, 0, w, h, fx, fy, fx + fw, fy + fh, null)
            dispose()
        }
        return out
    }

    // Measured: drawn frames vary by 0-3 in the corners, dark scenes (caves, night) by 7 or more.
    private const val FRAME_FLAT_TOLERANCE = 5
    private const val FRAME_EDGE_TOLERANCE = 16

    private fun flattenOnWhite(image: BufferedImage): BufferedImage {
        if (!image.colorModel.hasAlpha()) return image
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply {
            drawImage(image, 0, 0, java.awt.Color.WHITE, null)
            dispose()
        }
        return rgb
    }
    private const val FRAME_EXTRA_INSET = 6

    /**
     * Character cut-out: a picture drawn on a flat bright green screen → PNG with a transparent background, at most
     * [maxSide] px. Only green connected to the picture's edge is removed (a green gem or leaf on the character
     * stays); the outline is softened and green spill is taken off it. Null when the bytes can't be read or there is
     * no green screen to remove (callers then keep the original picture).
     */
    fun cutOutGreenScreen(imageBytes: ByteArray, maxSide: Int = CUTOUT_MAX_SIDE): ByteArray? = try {
        val source = ImageIO.read(imageBytes.inputStream())
        if (source == null) {
            null
        } else {
            val scale = minOf(1.0, maxSide.toDouble() / maxOf(source.width, source.height))
            val w = (source.width * scale).toInt().coerceAtLeast(1)
            val h = (source.height * scale).toInt().coerceAtLeast(1)
            val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
            img.createGraphics().apply {
                setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                drawImage(source, 0, 0, w, h, null)
                dispose()
            }
            val px = IntArray(w * h).also { img.getRGB(0, 0, w, h, it, 0, w) }
            fun greenness(p: Int): Int {
                val r = p shr 16 and 0xFF
                val g = p shr 8 and 0xFF
                val b = p and 0xFF
                return g - maxOf(r, b)
            }
            fun isScreen(p: Int): Boolean = (p shr 8 and 0xFF) > 110 && greenness(p) > 55

            // Flood fill the green screen from the picture's edges.
            val removed = BooleanArray(w * h)
            val queue = ArrayDeque<Int>()
            fun visit(i: Int) {
                if (!removed[i] && isScreen(px[i])) {
                    removed[i] = true
                    queue.addLast(i)
                }
            }
            for (x in 0 until w) { visit(x); visit((h - 1) * w + x) }
            for (y in 0 until h) { visit(y * w); visit(y * w + w - 1) }
            while (queue.isNotEmpty()) {
                val i = queue.removeFirst()
                val x = i % w
                val y = i / w
                if (x > 0) visit(i - 1)
                if (x < w - 1) visit(i + 1)
                if (y > 0) visit(i - w)
                if (y < h - 1) visit(i + w)
            }
            if (removed.count { it } < w * h / 5) {
                null
            } else {
                val out = IntArray(w * h)
                for (i in px.indices) {
                    if (removed[i]) continue
                    val p = px[i]
                    var a = 255
                    val r = p shr 16 and 0xFF
                    var g = p shr 8 and 0xFF
                    val b = p and 0xFF
                    val x = i % w
                    val y = i / w
                    val nearScreen = (x > 0 && removed[i - 1]) || (x < w - 1 && removed[i + 1]) ||
                        (y > 0 && removed[i - w]) || (y < h - 1 && removed[i + w])
                    if (nearScreen) {
                        val spill = greenness(p)
                        // Greenish outline pixel: partly see-through (the greener, the more), and its green spill
                        // taken off so no green fringe shows on the app's dark background.
                        if (spill > 15) a = (255 * (1f - (spill - 15) / 60f)).toInt().coerceIn(40, 255)
                        g = minOf(g, maxOf(r, b))
                    }
                    out[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
                img.setRGB(0, 0, w, h, out, 0, w)
                ByteArrayOutputStream().also { ImageIO.write(img, "png", it) }.toByteArray()
            }
        }
    } catch (e: Exception) {
        null
    }

    private const val CUTOUT_MAX_SIDE = 768
}
