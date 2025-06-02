package com.lagradost.cloudstream3.utils

import android.graphics.Bitmap
import androidx.annotation.DrawableRes

/**
 * Placeholder for UiImage sealed class.
 * Represents different types of image sources for UI display.
 */
sealed class UiImage {
    data class Image(val url: String, val headers: Map<String, String>? = null) : UiImage()
    data class Drawable(@DrawableRes val resId: Int) : UiImage()
    data class BitmapImage(val bitmap: Bitmap) : UiImage() // Example for bitmap source
    object Empty : UiImage() // Example for no image
}
