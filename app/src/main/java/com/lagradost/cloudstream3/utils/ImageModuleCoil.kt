package com.lagradost.cloudstream3.utils

package com.lagradost.cloudstream3.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log
import android.widget.ImageView
import androidx.annotation.DrawableRes
import coil.ImageLoader
import coil.request.ImageRequest
import coil.network.Headers
import coil.disk.DiskCache
import coil.load // Coil 2.x load extension for ImageView
import coil.memory.MemoryCache
import coil.fetch.Fetcher
import coil.network.OkHttpFetcher
import coil.request.CachePolicy
import coil.request.ErrorResult
import coil.util.DebugLogger
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.USER_AGENT
import com.lagradost.cloudstream3.AcraApplication // For ImageLoader instance
import com.lagradost.cloudstream3.network.buildDefaultClient
import okhttp3.HttpUrl
import java.io.File
import java.nio.ByteBuffer

object ImageLoader {

    private const val TAG = "CoilImgLoader"

    internal fun buildImageLoader(context: Context): coil.ImageLoader = coil.ImageLoader.Builder(context)
        .crossfade(200)
        .allowHardware(false) // SDK_INT >= 28, cant use hardware bitmaps for Palette Builder
        .diskCachePolicy(CachePolicy.ENABLED)
        .networkCachePolicy(CachePolicy.ENABLED)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(0.1) // Use 10 % of the app's available memory for caching
                .build()
        }
        .diskCache {
            DiskCache.Builder(context)
                .directory(context.cacheDir.resolve("cs3_image_cache"))
                .maxSizeBytes(512L * 1024 * 1024) // 512 MB
                .build()
        }
        /** Pass interceptors with care, unnecessary passing tokens to servers
        or image hosting services causes unauthorized exceptions **/
        .components {
            add(OkHttpFetcher.Factory(callFactory = { buildDefaultClient() })) // buildDefaultClient might need context if it uses it
        }
        .also {
            it.setupCoilLogger()
            Log.d(TAG, "buildImageLoader: Setting COIL Image Loader.")
        }
        .build()

    /** Use DebugLogger on debug builds which won't slow down release builds & use EventListener for
    Errors on release builds. **/
    internal fun coil.ImageLoader.Builder.setupCoilLogger() {
        if (BuildConfig.DEBUG) {
            logger(DebugLogger())
            Log.d(TAG, "setupCoilLogger: Activated DEBUG_LOGGER FOR COIL")
        } else {
            listener(object : ImageRequest.Listener {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    super.onError(request, result)
                    Log.e(TAG, "Error loading image: ${result.throwable}")
                }
            })
            Log.d(TAG, "setupCoilLogger: Activated EVENT_LISTENER FOR COIL")
        }
    }

    /** we use coil's built in loader with our global synchronized instance, this way we achieve
    latest and complete functionality as well as stability **/
    private fun ImageView.loadImageInternal(
        imageData: Any?,
        headers: Map<String, String>? = null,
        builder: coil.request.ImageRequest.Builder.() -> Unit = {}
    ) {
        // clear image to avoid loading & flickering issue at fast scrolling (e.g, an image recycler)
        // this.load(null) // Clearing explicitly might not be needed or could be done differently.
                        // Coil handles placeholder/error drawables. Let's test without it first.
                        // If flickering is an issue, it can be restored or managed via placeholder.

        val imageLoader = AcraApplication.imageLoader ?: run {
            Log.e(TAG, "ImageLoader not initialized in AcraApplication. Cannot load image.")
            // Optionally, load a fallback error drawable here or simply return
            // setImageDrawable(ContextCompat.getDrawable(context, R.drawable.default_error_placeholder))
            return
        }


        // Use Coil's built-in load method but with our custom module & a decent USER-AGENT always
        // which can be overridden by extensions.
        this.load(imageData, imageLoader) {
            val coilHeaders = Headers.Builder().apply {
                set("User-Agent", USER_AGENT) // Use set for consistency, though add works
                headers?.forEach { (key, value) ->
                    add(key, value) // Add allows multiple values for the same key, set overwrites
                }
            }.build()
            this.headers(coilHeaders)

            builder() // if passed
        }
    }

    /** TYPE_SAFE_LOADERS **/
    fun ImageView.loadImage(
        imageData: UiImage?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = when (imageData) {
        is UiImage.Image -> loadImageInternal(
            imageData = imageData.url,
            headers = imageData.headers,
            builder = builder
        )

        is UiImage.Bitmap -> loadImageInternal(imageData = imageData.bitmap, builder = builder)
        is UiImage.Drawable -> loadImageInternal(imageData = imageData.resId, builder = builder)
        null -> loadImageInternal(null, builder = builder) // Will show error/placeholder if set
    }

    fun ImageView.loadImage(
        imageData: String?,
        headers: Map<String, String>? = null,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, headers = headers, builder = builder)

    fun ImageView.loadImage(
        imageData: Uri?,
        headers: Map<String, String>? = null,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, headers = headers, builder = builder)

    fun ImageView.loadImage(
        imageData: HttpUrl?,
        headers: Map<String, String>? = null,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, headers = headers, builder = builder)

    fun ImageView.loadImage(
        imageData: File?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)

    fun ImageView.loadImage(
        @DrawableRes imageData: Int?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)

    fun ImageView.loadImage(
        imageData: Drawable?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)

    fun ImageView.loadImage(
        imageData: Bitmap?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)

    fun ImageView.loadImage(
        imageData: ByteArray?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)

    fun ImageView.loadImage(
        imageData: ByteBuffer?,
        builder: ImageRequest.Builder.() -> Unit = {}
    ) = loadImageInternal(imageData = imageData, builder = builder)
}