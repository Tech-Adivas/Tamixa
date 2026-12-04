package com.tamixa.platform

import androidx.compose.runtime.Composable
import com.tamixa.activities.photo.LumaImage

// TODO(ios): craft photos need UIImagePickerController (camera), PHPicker (gallery — also a stub in PlatformApi.ios.kt),
//  CoreGraphics decode/re-encode and app-sandbox storage. Until then the photo step offers "Skip" only on iOS;
//  the craft tutorial, completion, badge and My Creations work fully.

actual fun isCameraCaptureAvailable(): Boolean = false

@Composable
actual fun rememberCameraCaptureLauncher(onResult: (ByteArray?) -> Unit): () -> Unit = { onResult(null) }

actual suspend fun decodeCraftPhotoLuma(bytes: ByteArray, maxSide: Int): LumaImage? = null

actual suspend fun reencodeCraftPhotoWithoutMetadata(bytes: ByteArray, maxSide: Int): ByteArray? = null

actual suspend fun saveCraftPhoto(name: String, jpeg: ByteArray): String? = null

actual suspend fun readCraftPhoto(uri: String): ByteArray? = null

actual suspend fun deleteCraftPhoto(uri: String) {}
