package com.oxygenupdater.ui.main

import androidx.annotation.StringRes
import com.oxygenupdater.R // Required for R.string resources

/**
 * Sealed class representing the different screens in the app.
 *
 * @property route The navigation route associated with the screen.
 * @property resourceId The string resource ID for the screen's title.
 */
sealed class Screen(val route: String, @StringRes val resourceId: Int) {
    /**
     * Represents the Home screen.
     */
    object Home : Screen("home_screen", R.string.screen_home)

    /**
     * Represents the Search screen.
     */
    object Search : Screen("search_screen", R.string.screen_search)
}

// AppNavigation composable is removed as AppScaffold handles this now.
