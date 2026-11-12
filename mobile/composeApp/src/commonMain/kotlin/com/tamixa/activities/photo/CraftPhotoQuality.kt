package com.tamixa.activities.photo

import kotlin.math.sqrt

/** A small grayscale copy of a photo (0–255 per pixel, row-major) for on-device checks. */
class LumaImage(val width: Int, val height: Int, val pixels: IntArray) {
    init {
        require(pixels.size == width * height) { "pixels must be width*height" }
    }

    operator fun get(x: Int, y: Int): Int = pixels[y * width + x]
}

enum class PhotoQuality { Ok, Invalid, TooDark, Blurry, NothingVisible }

/**
 * Basic local checks before anything leaves the device. Thresholds are deliberately lenient ("when uncertain,
 * accept"): only an obviously unusable photo is sent back, so a real craft on a plain table still passes.
 */
object CraftPhotoQualityChecker {
    private const val MIN_SIDE = 48
    private const val DARK_MEAN = 35.0
    /** Nearly the same brightness everywhere: a blank wall, a covered lens. */
    private const val FLAT_STD_DEV = 10.0
    /** Variance of the Laplacian; very low means no sharp edges anywhere. */
    private const val BLUR_VARIANCE = 12.0

    fun check(image: LumaImage?): PhotoQuality {
        if (image == null || image.width < MIN_SIDE || image.height < MIN_SIDE) return PhotoQuality.Invalid
        val px = image.pixels
        val mean = px.average()
        if (mean < DARK_MEAN) return PhotoQuality.TooDark
        val std = sqrt(px.sumOf { (it - mean) * (it - mean) } / px.size)
        if (std < FLAT_STD_DEV) return PhotoQuality.NothingVisible
        if (laplacianVariance(image) < BLUR_VARIANCE) return PhotoQuality.Blurry
        return PhotoQuality.Ok
    }

    fun laplacianVariance(image: LumaImage): Double {
        val w = image.width
        val h = image.height
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val v = (image[x - 1, y] + image[x + 1, y] + image[x, y - 1] + image[x, y + 1] - 4 * image[x, y]).toDouble()
                sum += v
                sumSq += v * v
                n++
            }
        }
        if (n == 0) return 0.0
        val m = sum / n
        return sumSq / n - m * m
    }
}
