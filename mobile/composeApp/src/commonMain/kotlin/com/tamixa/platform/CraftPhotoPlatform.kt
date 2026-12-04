package com.tamixa.platform

import androidx.compose.runtime.Composable
import com.tamixa.activities.photo.LumaImage

/** Activities → craft photos. All files live in app-private storage; nothing here uploads. */

/** True when [rememberCameraCaptureLauncher] can open a camera on this platform. */
expect fun isCameraCaptureAvailable(): Boolean

/** Opens the camera for one photo; [onResult] gets the JPEG bytes, or null when cancelled / unavailable. */
@Composable
expect fun rememberCameraCaptureLauncher(onResult: (ByteArray?) -> Unit): () -> Unit

/** Small grayscale copy (longest side ≤ [maxSide]) for the local quality check; null if the image cannot be read. */
expect suspend fun decodeCraftPhotoLuma(bytes: ByteArray, maxSide: Int = 256): LumaImage?

/**
 * Upright JPEG (longest side ≤ [maxSide]) re-encoded from pixels only, so EXIF — GPS location, device, time — is gone.
 * Null if the image cannot be read.
 */
expect suspend fun reencodeCraftPhotoWithoutMetadata(bytes: ByteArray, maxSide: Int = 1600): ByteArray?

/** Saves a craft photo as [name].jpg in app-private storage; returns a file:// URI. */
expect suspend fun saveCraftPhoto(name: String, jpeg: ByteArray): String?

/** Bytes of a photo saved by [saveCraftPhoto]; null for any other URI. */
expect suspend fun readCraftPhoto(uri: String): ByteArray?

/** Deletes a photo saved by [saveCraftPhoto]; other URIs are ignored. */
expect suspend fun deleteCraftPhoto(uri: String)
