package com.lagradost.cloudstream3.utils

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.core.content.ContextCompat

object AttributeHelper {
    /**
     * Helper function to resolve a color attribute from the current theme.
     */
    fun colorFromAttribute(context: Context, @AttrRes attribute: Int): Int {
        val typedValue = TypedValue()
        // Resolve the current theme's attribute value into typedValue
        context.theme.resolveAttribute(attribute, typedValue, true)
        // typedValue.resourceId will be the actual resource ID (e.g., R.color.some_color)
        // that the theme attribute points to.
        return ContextCompat.getColor(context, typedValue.resourceId)
    }
}
