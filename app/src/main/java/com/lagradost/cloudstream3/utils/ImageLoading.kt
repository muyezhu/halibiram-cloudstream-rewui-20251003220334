package com.lagradost.cloudstream3.utils

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.util.DebugLogger
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Image loading utilities with optimized caching and performance settings
 */
object ImageLoading {
    
    private var imageLoader: ImageLoader? = null
    
    /**
     * Get or create optimized ImageLoader instance
     */
    fun getImageLoader(context: Context): ImageLoader {
        return imageLoader ?: createImageLoader(context).also { imageLoader = it }
    }
    
    /**
     * Create optimized ImageLoader with caching
     */
    private fun createImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.25) // Use 25% of available memory
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.05) // Use 5% of available disk space
                    .build()
            }
            .okHttpClient {
                OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .writeTimeout(10, TimeUnit.SECONDS)
                    .build()
            }
            .respectCacheHeaders(false) // Ignore cache headers from server
            .crossfade(true) // Enable crossfade animation
            .crossfade(300) // 300ms crossfade duration
            .apply {
                if (BuildConfig.DEBUG) {
                    logger(DebugLogger())
                }
            }
            .build()
    }
    
    /**
     * Create optimized ImageRequest for content posters
     */
    fun createPosterRequest(
        context: Context,
        url: String,
        placeholderRes: Int? = null,
        errorRes: Int? = null
    ): ImageRequest {
        return ImageRequest.Builder(context)
            .data(url)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .apply {
                placeholderRes?.let { placeholder(it) }
                errorRes?.let { error(it) }
            }
            .crossfade(true)
            .build()
    }
    
    /**
     * Create optimized ImageRequest for backdrop/hero images
     */
    fun createBackdropRequest(
        context: Context,
        url: String,
        lowQualityUrl: String? = null
    ): ImageRequest {
        return ImageRequest.Builder(context)
            .data(url)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .apply {
                // Load low quality image first if available
                lowQualityUrl?.let { 
                    placeholder(
                        ImageRequest.Builder(context)
                            .data(it)
                            .build()
                            .placeholder
                    )
                }
            }
            .crossfade(true)
            .build()
    }
    
    /**
     * Preload images for better performance
     */
    suspend fun preloadImages(
        context: Context,
        urls: List<String>
    ) {
        val loader = getImageLoader(context)
        urls.forEach { url ->
            val request = ImageRequest.Builder(context)
                .data(url)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            loader.enqueue(request)
        }
    }
    
    /**
     * Clear image cache
     */
    fun clearCache(context: Context) {
        getImageLoader(context).apply {
            memoryCache?.clear()
            diskCache?.clear()
        }
    }
}

/**
 * Build configuration placeholder
 */
object BuildConfig {
    const val DEBUG = true
}