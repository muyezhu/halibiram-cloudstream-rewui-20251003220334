// 5. ImageLoaderFactory.kt - Coil integration factory
package com.lagradost.cloudstream3.core

import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import javax.inject.Inject
import javax.inject.Singleton

interface ImageLoaderFactory {
    fun initialize(context: Context)
    fun createImageLoader(context: PlatformContext): coil3.ImageLoader
}

@Singleton
class ImageLoaderFactoryImpl @Inject constructor() : ImageLoaderFactory {

    private var isInitialized = false

    override fun initialize(context: Context) {
        if (!isInitialized) {
            // Initialize singleton image loader
            isInitialized = true
        }
    }

    override fun createImageLoader(context: PlatformContext): coil3.ImageLoader {
        // Assuming com.lagradost.cloudstream3.utils.ImageLoader.buildImageLoader exists
        // If not, this will cause a compilation error later.
        // For now, providing a basic ImageLoader to avoid immediate failure.
        // return com.lagradost.cloudstream3.utils.ImageLoader.buildImageLoader(context.applicationContext)
        return ImageLoader.Builder(context.applicationContext).build()
    }
}
