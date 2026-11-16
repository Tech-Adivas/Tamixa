package com.tamixa.android.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * Disk cache for scene clips (short MP4s over story pictures), separate from the audio cache. Clips are downloaded
 * ahead with [preload] and played from here, so a clip starts at once instead of after a 1–3 s download.
 */
@UnstableApi
object SceneClipCache {

    private const val TAG = "SceneClipCache"
    private const val MAX_BYTES = 150L * 1024 * 1024

    private var factory: CacheDataSource.Factory? = null

    @Synchronized
    fun dataSourceFactory(context: Context): CacheDataSource.Factory {
        factory?.let { return it }
        val app = context.applicationContext
        val cache = SimpleCache(
            File(app.cacheDir, "tamixa_scene_clip_cache"),
            LeastRecentlyUsedCacheEvictor(MAX_BYTES),
            StandaloneDatabaseProvider(app),
        )
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(DefaultDataSource.Factory(app, DefaultHttpDataSource.Factory()))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            .also { factory = it }
    }

    /** Downloads [url] fully into the cache (no-op when already cached). Blocking: call off the main thread. */
    fun preload(context: Context, url: String) {
        try {
            val dataSource = dataSourceFactory(context).createDataSource()
            CacheWriter(dataSource, DataSpec(Uri.parse(url)), null, null).cache()
        } catch (e: Exception) {
            // The clip then streams when shown; the still picture covers the wait.
            Log.w(TAG, "Scene clip preload failed: ${e.message}")
        }
    }
}
