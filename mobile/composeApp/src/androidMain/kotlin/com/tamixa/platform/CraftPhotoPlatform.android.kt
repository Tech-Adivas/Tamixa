package com.tamixa.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.tamixa.activities.photo.LumaImage
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

private const val TAG = "CraftPhoto"
private const val PHOTO_DIR = "craft_photos"
private const val CAPTURE_DIR = "craft_capture"

actual fun isCameraCaptureAvailable(): Boolean = true

@Composable
actual fun rememberCameraCaptureLauncher(onResult: (ByteArray?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val captureFile = remember { File(File(context.cacheDir, CAPTURE_DIR).apply { mkdirs() }, "capture.jpg") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val bytes = if (saved) {
            try {
                captureFile.takeIf { it.exists() }?.readBytes()
            } catch (e: Exception) {
                TamixaLog.w(TAG, "reading camera capture failed: ${e.message}", e)
                null
            }
        } else null
        // The raw capture still has its EXIF; it never stays on the device.
        captureFile.delete()
        onResult(bytes)
    }
    return remember {
        {
            try {
                captureFile.delete()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.craftphotos", captureFile)
                launcher.launch(uri)
            } catch (e: Exception) {
                // No camera app, or the provider is unavailable: report "no photo" instead of crashing.
                TamixaLog.w(TAG, "camera launch failed: ${e.message}", e)
                onResult(null)
            }
        }
    }
}

private fun sampleSizeFor(width: Int, height: Int, maxSide: Int): Int {
    var sample = 1
    while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
    return sample
}

private fun decodeScaled(bytes: ByteArray, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSide) }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
    val longest = maxOf(decoded.width, decoded.height)
    if (longest <= maxSide) return decoded
    val scale = maxSide.toFloat() / longest
    return Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true)
        .also { if (it !== decoded) decoded.recycle() }
}

actual suspend fun decodeCraftPhotoLuma(bytes: ByteArray, maxSide: Int): LumaImage? = withContext(Dispatchers.Default) {
    try {
        val bmp = decodeScaled(bytes, maxSide) ?: return@withContext null
        val w = bmp.width
        val h = bmp.height
        val argb = IntArray(w * h)
        bmp.getPixels(argb, 0, w, 0, 0, w, h)
        bmp.recycle()
        val luma = IntArray(argb.size) { i ->
            val c = argb[i]
            ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        }
        LumaImage(w, h, luma)
    } catch (e: Exception) {
        TamixaLog.w(TAG, "decode for quality check failed: ${e.message}", e)
        null
    }
}

actual suspend fun reencodeCraftPhotoWithoutMetadata(bytes: ByteArray, maxSide: Int): ByteArray? = withContext(Dispatchers.Default) {
    try {
        val bmp = decodeScaled(bytes, maxSide) ?: return@withContext null
        val rotation = runCatching {
            when (ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        val upright = if (rotation != 0f) {
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rotation) }, true)
                .also { if (it !== bmp) bmp.recycle() }
        } else bmp
        // Compressing pixels writes a fresh JPEG with no EXIF block.
        ByteArrayOutputStream().use { out ->
            upright.compress(Bitmap.CompressFormat.JPEG, 85, out)
            upright.recycle()
            out.toByteArray()
        }
    } catch (e: Exception) {
        TamixaLog.w(TAG, "re-encode failed: ${e.message}", e)
        null
    }
}

private fun photoDir(): File =
    File((tamixaApplicationContextOrNull() ?: error("Platform not initialized")).filesDir, PHOTO_DIR)

/** The file behind [uri] if it is one of our craft photos, else null. */
private fun ownPhoto(uri: String): File? {
    val file = File(uri.removePrefix("file://"))
    return file.takeIf { runCatching { it.canonicalFile.parentFile == photoDir().canonicalFile }.getOrDefault(false) }
}

actual suspend fun saveCraftPhoto(name: String, jpeg: ByteArray): String? = withContext(Dispatchers.IO) {
    if (jpeg.isEmpty() || !name.all { it.isLetterOrDigit() || it == '_' || it == '-' }) return@withContext null
    try {
        val dir = photoDir().apply { mkdirs() }
        val file = File(dir, "$name-${System.currentTimeMillis()}.jpg")
        val tmp = File(dir, "${file.name}.tmp")
        tmp.writeBytes(jpeg)
        if (!tmp.renameTo(file)) {
            tmp.delete()
            return@withContext null
        }
        "file://${file.absolutePath}"
    } catch (e: Exception) {
        TamixaLog.w(TAG, "save failed: ${e.message}", e)
        null
    }
}

actual suspend fun readCraftPhoto(uri: String): ByteArray? = withContext(Dispatchers.IO) {
    try {
        ownPhoto(uri)?.takeIf { it.exists() }?.readBytes()
    } catch (e: Exception) {
        TamixaLog.w(TAG, "read failed: ${e.message}", e)
        null
    }
}

actual suspend fun deleteCraftPhoto(uri: String) {
    withContext(Dispatchers.IO) {
        val file = ownPhoto(uri) ?: return@withContext
        if (file.exists() && !file.delete()) TamixaLog.w(TAG, "delete failed for a craft photo")
    }
}
