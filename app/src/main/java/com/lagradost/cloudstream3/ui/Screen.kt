package com.lagradost.cloudstream3.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow // Import PlayArrow
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Search : Screen("search", "Search", Icons.Filled.Search)
    object Library : Screen("library", "Library", Icons.Filled.VideoLibrary)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
    object Details : Screen("details/{itemId}", "Details", Icons.Filled.Info)
    object Player : Screen("player/{contentId}?episodeId={episodeId}", "Player", Icons.Filled.PlayArrow)

    // Helper function to create route with actual itemId for Details
    fun createDetailsRoute(itemId: String) = "details/$itemId" // Renamed for clarity

    // Helper function to create route for Player
    fun createPlayerRoute(contentId: String, episodeId: String? = null): String {
        return "player/$contentId" + (episodeId?.let { "?episodeId=$it" } ?: "")
    }

    object ProviderSettingsScreen : Screen("provider-settings-screen/{providerInternalName}", "Provider Settings", Icons.Filled.Settings) {
        fun createRoute(providerInternalName: String) = "provider-settings-screen/$providerInternalName"
    }
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Search,
    Screen.Library,
    Screen.Settings,
)
