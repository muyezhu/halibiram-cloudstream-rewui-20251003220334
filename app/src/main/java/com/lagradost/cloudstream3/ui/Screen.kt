package com.lagradost.cloudstream3.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow // Import PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Download
import androidx.compose.ui.graphics.vector.ImageVector
import android.net.Uri

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Filled.Home)
    object Search : Screen("search", "Search", Icons.Filled.Search)
    object Library : Screen("library", "Library", Icons.Filled.VideoLibrary)
    object Settings : Screen("settings", "Settings", Icons.Filled.Settings)
    data object Downloads : Screen("downloads", "Downloads", Icons.Filled.Download)
    object Details : Screen("details/{itemId}", "Details", Icons.Filled.Info)
    // Player screen definition modified for localFileUri and title
    data object Player : Screen("player?contentId={contentId}&episodeId={episodeId}&localFileUri={localFileUri}&title={title}", "Player", Icons.Filled.PlayArrow) {
        // Route for online streaming by contentId & episodeId
        fun createPlayerRoute(contentId: String, episodeId: String? = null, title: String? = null): String {
            var route = "player?contentId=$contentId" // contentId is mandatory for this overload
            episodeId?.let { route += "&episodeId=$it" }
            title?.let { route += "&title=${Uri.encode(it)}" }
            return route
        }

        // Overload for local file playback
        fun createPlayerRoute(localFileUri: Uri, title: String? = null): String {
            var route = "player?localFileUri=${Uri.encode(localFileUri.toString())}"
            // title is important for local files
            title?.let { route += "&title=${Uri.encode(it)}" }
                ?: route.plus("&title=${Uri.encode(localFileUri.lastPathSegment ?: "Local Media")}") // Fallback title
            return route
        }
    }

    // Helper function to create route with actual itemId for Details (remains unchanged)
    fun createDetailsRoute(itemId: String) = "details/$itemId"
    // createPlayerRoute is now part of the Player object itself.
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Search,
    Screen.Downloads, // Added Downloads screen here
    Screen.Library,
    Screen.Settings,
)
