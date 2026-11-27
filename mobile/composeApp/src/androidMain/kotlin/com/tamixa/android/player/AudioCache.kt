package com.tamixa.android.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.tamixa.player.AudioPrefetcher
import com.tamixa.util.TamixaLog
import java.io.File
import java.util.Collections
import java.util.concurrent.Executors

/**
 * Application-level audio cache for ExoPlayer. Caches streamed audio to disk
 * so previously played stories can be played offline.
 *
 * Backend narration (`/audio/...`) is cached only when its URL carries a `v=` version: the backend stamps a new one
 * whenever a scene is re-recorded at the same file name, so a cached copy can never be an old take. Unversioned
 * `/audio/` URLs (older narration, local files) always come from the network.
 */
@UnstableApi
object AudioCache {

    private const val TAG = "AudioCache"
    private var cache: SimpleCache? = null
    private var cacheDataSourceFactory: CacheDataSource.Factory? = null
    private var routingFactory: DataSource.Factory? = null

    @Synchronized
    fun getCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        if (cacheDataSourceFactory == null) {
            val app = context.applicationContext
            val cacheDir = File(app.cacheDir, "tamixa_audio_cache")
            val evictor = LeastRecentlyUsedCacheEvictor(100 * 1024 * 1024L) // 100 MB
            val dbProvider = StandaloneDatabaseProvider(app)
            cache = SimpleCache(cacheDir, evictor, dbProvider)

            val httpFactory = DefaultHttpDataSource.Factory()
            val defaultFactory = DefaultDataSource.Factory(app, httpFactory)
            cacheDataSourceFactory = CacheDataSource.Factory()
                .setCache(cache!!)
                .setUpstreamDataSourceFactory(defaultFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        }
        return cacheDataSourceFactory!!
    }

    /** True when [uri] may be served from the disk cache (see the class note). */
    fun isCacheable(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false
        if (uri.path?.contains("/audio/") != true) return true
        return !uri.getQueryParameter("v").isNullOrBlank()
    }

    /** A data source for players: cacheable URLs go through the disk cache, the rest straight to the network. */
    @Synchronized
    fun getRoutingDataSourceFactory(context: Context): DataSource.Factory {
        routingFactory?.let { return it }
        val app = context.applicationContext
        val cached = getCacheDataSourceFactory(app)
        val direct = DefaultDataSource.Factory(app)
        return DataSource.Factory { RoutingDataSource(cached.createDataSource(), direct.createDataSource()) }
            .also { routingFactory = it }
    }

    private val prefetchExecutor = Executors.newSingleThreadExecutor { r -> Thread(r, "tamixa-audio-prefetch").apply { isDaemon = true } }
    private val prefetching: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    /** Downloads [url] into the cache in the background, once; skips URLs that must not be cached. */
    fun prefetch(context: Context, url: String) {
        val uri = Uri.parse(url)
        if (!isCacheable(uri) || !prefetching.add(url)) return
        val factory = getCacheDataSourceFactory(context)
        prefetchExecutor.execute {
            try {
                CacheWriter(factory.createDataSource(), DataSpec(uri), null, null).cache()
                TamixaLog.d(TAG, "prefetched ${uri.lastPathSegment}")
            } catch (e: Exception) {
                TamixaLog.w(TAG, "prefetch failed ${uri.lastPathSegment}: ${e.message}")
            } finally {
                prefetching.remove(url)
            }
        }
    }

    /** Opens each request on the cached or the direct source, by URL. */
    private class RoutingDataSource(private val cached: DataSource, private val direct: DataSource) : DataSource {
        private var active: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            cached.addTransferListener(transferListener)
            direct.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val source = if (isCacheable(dataSpec.uri)) cached else direct
            active = source
            return source.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            checkNotNull(active) { "read before open" }.read(buffer, offset, length)

        override fun getUri(): Uri? = active?.uri

        override fun getResponseHeaders(): Map<String, List<String>> = active?.responseHeaders ?: emptyMap()

        override fun close() {
            try { active?.close() } finally { active = null }
        }
    }
}

/** [AudioPrefetcher] backed by the ExoPlayer disk cache. */
@UnstableApi
class ExoAudioPrefetcher(private val context: Context) : AudioPrefetcher {
    override fun prefetch(urls: List<String>) = urls.forEach { AudioCache.prefetch(context, it) }
}
