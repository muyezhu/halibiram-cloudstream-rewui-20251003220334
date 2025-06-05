// 5. ImageLoaderFactory.kt - Coil integration factory
package com.lagradost.cloudstream3.core

import coil3.ImageLoader
import coil3.ImageLoaderFactory // Ensure this is coil3.ImageLoaderFactory
import coil3.PlatformContext // Ensure this is coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.crossfade
import javax.inject.Inject
import javax.inject.Singleton

interface ImageLoaderFactory {
    fun createImageLoader(context: PlatformContext): ImageLoader
}

@Singleton
class ImageLoaderFactoryImpl @Inject constructor() : ImageLoaderFactory {
    override fun createImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    // Following recommendation to use context directly for maxSizePercent
                    .maxSizePercent(context.applicationContext, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.applicationContext.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(512L * 1024 * 1024) // 512MB
                    .build()
            }
            .crossfade(true)
            // Defaulting to enabled, as per example.
            // .respectCacheHeaders(true) // Consider if this is needed
            // Adding a default cache policy as it's good practice.
            .defaults(coil3.request.RequestDefaults.Builder().memoryCachePolicy(CachePolicy.ENABLED).diskCachePolicy(CachePolicy.ENABLED).build())
            .build()
    }
}
