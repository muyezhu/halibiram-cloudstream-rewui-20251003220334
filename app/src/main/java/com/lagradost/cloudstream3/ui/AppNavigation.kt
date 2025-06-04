@file:OptIn(ExperimentalMaterial3Api::class) // Removed ExperimentalFoundationApi

package com.lagradost.cloudstream3.ui

import android.util.Log
import androidx.compose.animation.* // Keep wildcard
// From androidx.compose.animation.core:
// import androidx.compose.animation.core.LinearEasing // No longer used by AppNavigation (moved with ShimmerPlaceholder)
// import androidx.compose.animation.core.LinearOutSlowInEasing // No longer used by AppNavigation (no animateItemPlacement here)
// import androidx.compose.animation.core.RepeatMode // No longer used by AppNavigation (moved with ShimmerPlaceholder)
// import androidx.compose.animation.core.animateFloatAsState // No longer used by AppNavigation (moved with ContentCard)
// import androidx.compose.animation.core.infiniteRepeatable // No longer used by AppNavigation (moved with ShimmerPlaceholder)
// import androidx.compose.animation.core.rememberInfiniteTransition // No longer used by AppNavigation (moved with ShimmerPlaceholder)
import androidx.compose.animation.core.tween // Still used by AnimatedNavHost
// import androidx.compose.foundation.ExperimentalFoundationApi // Removed from imports as well
// import androidx.compose.foundation.Image // No longer used by AppNavigation directly (moved with ContentCard)
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
// import androidx.compose.foundation.gestures.detectTapGestures // This is used by ContentCard, which was moved. Review if any remaining composable uses it. It seems not.
// import androidx.compose.foundation.interaction.MutableInteractionSource // No longer used by AppNavigation directly
import androidx.compose.foundation.layout.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
// import androidx.compose.ui.geometry.Offset // No longer used by AppNavigation directly (moved with ShimmerPlaceholder)
// import androidx.compose.ui.graphics.Brush // No longer used by AppNavigation directly (moved with ShimmerPlaceholder)
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner // Still used by DetailsScreen's potential effects, keep for now
// import androidx.compose.ui.res.painterResource // No longer used by AppNavigation directly (moved with ContentCard)
import androidx.compose.ui.res.stringResource // Used by HomeScreen, SettingsScreen, SelectionDialog
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// import androidx.compose.ui.viewinterop.AndroidView // No longer used by AppNavigation directly
// import androidx.lifecycle.Lifecycle // No longer used by AppNavigation directly
// import androidx.lifecycle.LifecycleEventObserver // No longer used by AppNavigation directly
import androidx.lifecycle.SavedStateHandle // Still needed for PlayerViewModelFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
// import androidx.media3.common.C // No longer used by AppNavigation
// import androidx.media3.ui.AspectRatioFrameLayout // No longer used by AppNavigation
// import androidx.media3.ui.StyledPlayerView // No longer used by AppNavigation
// import androidx.mediarouter.app.MediaRouteButton // No longer used by AppNavigation
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavGraph.Companion.findStartDestination
// import coil.compose.AsyncImage // No longer used by AppNavigation directly (moved with ContentCard)
// import coil.compose.AsyncImagePainter // No longer used by AppNavigation directly (moved with ContentCard)
// import coil.request.ImageRequest // No longer used by AppNavigation directly (moved with ContentCard)
import com.google.accompanist.navigation.animation.AnimatedNavHost
// import com.google.accompanist.navigation.animation.composable // Removed
import androidx.navigation.compose.composable // Added for core navigation composable
import com.lagradost.cloudstream3.PlayerViewModelFactory
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.details.DetailsScreen // Assuming this exists
import com.lagradost.cloudstream3.ui.details.DetailsViewModel
// import com.lagradost.cloudstream3.ui.details.Episode // No longer used by AppNavigation directly
import com.lagradost.cloudstream3.ui.home.ContentItem // Assuming this exists
import com.lagradost.cloudstream3.ui.home.HomePageList // Assuming this exists
import com.lagradost.cloudstream3.ui.home.HomeScreen // Added import
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream3.ui.library.LibraryScreen // Added import

import com.lagradost.cloudstream3.ui.player.PlayerScreen // Import the new PlayerScreen


import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.search.SearchScreen // Assuming this exists
import com.lagradost.cloudstream3.ui.search.SearchViewModel
import com.lagradost.cloudstream3.ui.settings.SettingsScreen
import com.lagradost.cloudstream3.ui.settings.SettingsViewModel
import com.lagradost.cloudstream3.ui.download.DownloadsScreen
import com.lagradost.cloudstream3.ui.download.UiDownloadItem
import com.lagradost.cloudstream3.utils.CastHelper // Still needed for PlayerViewModelFactory
import com.lagradost.cloudstream3.utils.ShareUtils
import com.lagradost.cloudstream3.utils.VideoDownloadManager
import android.widget.Toast
// import java.util.concurrent.TimeUnit // No longer used by AppNavigation

// AppNavigation NavHost definition
@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onEnterPiPMode: () -> Unit // Added lambda for PiP
) {
    AnimatedNavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { 1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                homeViewModel = viewModel(),
                onContentClick = { item ->
                    navController.navigate(Screen.Details.createDetailsRoute(item.id))
                }
            )
        }
        composable(Screen.Search.route) {
            SearchScreen(
                searchViewModel = viewModel(),
                onContentClick = { contentId -> // contentId is the String ID from search result
                     navController.navigate(Screen.Details.createDetailsRoute(contentId))
                }
            )
        }
        composable(Screen.Library.route) {
            LibraryScreen() // Assuming LibraryScreen composable exists
        }
        composable(Screen.Settings.route) {
            val settingsViewModel: SettingsViewModel = viewModel()
            SettingsScreen(navController = navController, viewModel = settingsViewModel)
        }
        composable(
            route = Screen.Details.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) {
            DetailsScreen( // Assuming DetailsScreen composable exists
                detailsViewModel = viewModel(),
                onNavigateBack = { navController.popBackStack() },
                onPlayEpisode = { contentId, episodeId ->
                    navController.navigate(Screen.Player.createPlayerRoute(contentId, episodeId))
                },
                onPlayMovie = { contentId ->
                     navController.navigate(Screen.Player.createPlayerRoute(contentId))
                },
                onRecommendationClick = { recommendation -> // New callback implementation
                    navController.navigate(Screen.Details.createDetailsRoute(recommendation.id))
                }
            )
        }
        composable(
            route = Screen.Player.route, // Updated route definition from Screen.kt will be used
            arguments = listOf(
                navArgument("contentId") { type = NavType.StringType; nullable = true }, // Now nullable
                navArgument("episodeId") { type = NavType.StringType; nullable = true },
                navArgument("localFileUri") { type = NavType.StringType; nullable = true }, // New argument
                navArgument("title") { type = NavType.StringType; nullable = true } // New argument for title
            )
        ) { navBackStackEntry -> // navBackStackEntry provides access to arguments & SavedStateHandle
            val context = LocalContext.current
            // Correctly initialize CastHelper for PlayerViewModelFactory
            val castHelper = remember { CastHelper(context.applicationContext) }

            val playerViewModel: PlayerViewModel = viewModel(
                factory = PlayerViewModelFactory(
                    context.applicationContext as android.app.Application,
                    navBackStackEntry.savedStateHandle, // Get SavedStateHandle from navBackStackEntry
                    castHelper
                )
            )
            // Call the imported PlayerScreen
            com.lagradost.cloudstream3.ui.player.PlayerScreen(
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onEnterPiPMode = onEnterPiPMode // Pass lambda down
            )
        }
        composable(Screen.Downloads.route) {
            DownloadsScreen(
                // downloadsViewModel will be provided by compose.viewModel()
                onPlayItem = { uiDownloadItem ->
                    val context = LocalContext.current
                    val fileInfoResult = VideoDownloadManager.getDownloadFileInfoAndUpdateSettings(context, uiDownloadItem.id)
                    
                    fileInfoResult?.let { infoResult ->
                        val localFileUri = infoResult.path // This is the Uri
                        val title = uiDownloadItem.fileInfo.displayName.substringBeforeLast('.').ifEmpty { uiDownloadItem.fileInfo.displayName }
                        
                        navController.navigate(Screen.Player.createPlayerRoute(localFileUri = localFileUri, title = title))
                    } ?: run {
                        Log.e("DownloadsScreen", "Could not find file info for ID: ${uiDownloadItem.id}")
                        Toast.makeText(context, "Error: File not found or could not be accessed.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

@Composable
fun ErrorStateView(
    modifier: Modifier = Modifier,
    errorMessage: String,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error Icon",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            onRetry?.let {
                Spacer(modifier = Modifier.height(24.dp))
                val retryButtonRequester = remember { FocusRequester() }
                val haptic = LocalHapticFeedback.current
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        it() // Call the original onRetry lambda
                    },
                    modifier = Modifier.focusRequester(retryButtonRequester)
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    modifier: Modifier = Modifier,
    message: String,
    icon: ImageVector? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = "Empty State Icon",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// HomeScreen, HomePageCategory, ContentCard, ShimmerPlaceholder have been moved to ui/home/HomeScreen.kt

// Removed Commented out SearchScreen and LibraryScreen placeholders

// Assuming DetailsScreen composable is defined elsewhere
/* @Composable
fun DetailsScreen(detailsViewModel: DetailsViewModel, onNavigateBack: () -> Unit, onPlayClick: (String) -> Unit) {
    Text("Details Screen Placeholder for ID: ${detailsViewModel.itemId}")
} */

// EpisodeItem has been removed from AppNavigation.kt. DetailsScreen.kt maintains its own version.

// PlayerScreen composable has been moved to app/src/main/java/com/lagradost/cloudstream3/ui/player/PlayerScreen.kt
// formatDuration function has been moved to app/src/main/java/com/lagradost/cloudstream3/ui/player/PlayerScreen.kt

@Composable
fun SelectionDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedItemId: String?,
    onItemSelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(items) { (id, name) ->
                    Text(
                        text = name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemSelected(id) }
                            .padding(vertical = 12.dp),
                        color = if (id == selectedItemId) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        fontWeight = if (id == selectedItemId) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// FullScreenErrorState and other duplicated composables from the original file should be reviewed and merged/removed.
// For now, keeping one version of ErrorStateView and EmptyStateView.
// FullScreenErrorState was defined in the original file, here's a basic version based on ErrorStateView
@Composable
fun FullScreenErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    ErrorStateView(modifier, errorMessage, onRetry) // Just re-using for now
}


