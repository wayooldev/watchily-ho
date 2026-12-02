package com.watchily.android.image

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import java.io.File

/**
 * Production Coil setup: memory + large disk cache for posters/thumbnails.
 * Same URL → instant paint across library sessions (availability still revalidated separately).
 */
object WatchilyImageLoader {
    private const val DISK_CACHE_DIR = "watchily_image_cache"
    private const val DISK_CACHE_MAX_BYTES = 250L * 1024L * 1024L // 250 MB

    fun create(context: Context): ImageLoader {
        val app = context.applicationContext
        return ImageLoader.Builder(app)
            .crossfade(true)
            .memoryCache {
                MemoryCache.Builder(app)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(app.cacheDir, DISK_CACHE_DIR))
                    .maxSizeBytes(DISK_CACHE_MAX_BYTES)
                    .build()
            }
            // Poster CDNs often send short Cache-Control; we still want durable disk reuse.
            .respectCacheHeaders(false)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .build()
    }
}
