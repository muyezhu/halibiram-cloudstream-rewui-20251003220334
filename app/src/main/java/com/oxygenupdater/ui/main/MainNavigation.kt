package com.oxygenupdater.ui.main

import androidx.annotation.StringRes
import com.oxygenupdater.R // Required for R.string resources

// Define Screen objects for navigation routes
sealed class Screen(val route: String, @StringRes val resourceId: Int) {
    object Home : Screen("home_screen", R.string.screen_home)
    object Search : Screen("search_screen", R.string.screen_search)
}

// AppNavigation composable is removed as AppScaffold handles this now.
