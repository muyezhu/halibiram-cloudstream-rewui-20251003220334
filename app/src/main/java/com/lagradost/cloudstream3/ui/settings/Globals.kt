package com.lagradost.cloudstream3.ui.settings

import android.content.Context
import com.lagradost.cloudstream3.utils.SubtitleUtils // For getDefaultSubtitleLanguage

/**
 * Global settings and states.
 * Note: Using a global mutable state object like this can be problematic in larger applications.
 * Consider using dependency injection or ViewModel-scoped states for better testability and maintainability.
 */
object Globals {
    /**
     * Represents the current layout type.
     * This might be determined by screen size, device type, or user preference.
     * TODO: Replace Boolean with a more descriptive enum or sealed class if possible.
     *       For example, enum class LayoutType { PHONE, TABLET, TV }
     *       And then isLayout could be: currentLayoutType == LayoutType.TV
     */
    var isLayout: Boolean = false // Example: true for TV layout, false for Phone/Tablet

    // Device type constants. Consider making these part of an enum.
    const val TV = "tv"
    const val PHONE = "phone"
    const val EMULATOR = "emulator"
    // Add CHROME_OS, TABLET if needed based on original logic

    // Example function that might have been in Globals or AppContextUtils
    // This is a guess; the actual logic for determining if it's a TV layout might be different.
    fun isTvLayout(context: Context? = null): Boolean {
        // Actual logic to determine if it's a TV layout would go here.
        // For now, returning the mutable isLayout property.
        // If context is not null, one could check UI mode or screen width.
        // e.g., context?.resources?.configuration?.uiMode and Configuration.UI_MODE_TYPE_TELEVISION
        return isLayout
    }

    // Placeholder for a function that might have been in Globals or related to default subtitles
    // Based on SubtitleUtils.getSubtitleLanguage, this might not be needed directly in Globals
    // but rather used where subtitle language settings are handled.
    fun getDefaultSubtitleLanguage(context: Context): String {
        return SubtitleUtils.getSubtitleLanguage(context)
    }
}
