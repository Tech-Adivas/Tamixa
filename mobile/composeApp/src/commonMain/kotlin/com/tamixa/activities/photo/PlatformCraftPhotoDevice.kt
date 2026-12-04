package com.tamixa.activities.photo

import com.tamixa.platform.decodeCraftPhotoLuma
import com.tamixa.platform.deleteCraftPhoto
import com.tamixa.platform.readCraftPhoto
import com.tamixa.platform.reencodeCraftPhotoWithoutMetadata
import com.tamixa.platform.saveCraftPhoto

/** [CraftPhotoDevice] backed by the platform photo functions (Android: BitmapFactory + app files dir). */
class PlatformCraftPhotoDevice : CraftPhotoDevice {
    override suspend fun decodeLuma(bytes: ByteArray): LumaImage? = decodeCraftPhotoLuma(bytes)
    override suspend fun stripMetadata(bytes: ByteArray): ByteArray? = reencodeCraftPhotoWithoutMetadata(bytes)
    override suspend fun save(creationId: String, jpeg: ByteArray): String? = saveCraftPhoto("creation_$creationId", jpeg)
    override suspend fun read(uri: String): ByteArray? = readCraftPhoto(uri)
    override suspend fun delete(uri: String) = deleteCraftPhoto(uri)
}
