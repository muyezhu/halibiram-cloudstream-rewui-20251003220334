package com.lagradost.cloudstream3

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log // Added for logging
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
// import androidx.compose.ui.platform.LocalContext // Provided by androidx.compose.runtime.*
import androidx.compose.ui.layout.ContentScale // Added for Image ContentScale
// import androidx.compose.ui.platform.LocalContext // Already imported via androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added for collecting lifecycle-aware flows
import androidx.mediarouter.app.MediaRouteButton
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.ImageLoader // Added
import coil.compose.AsyncImage // Added for Coil image loading
import coil.compose.LocalImageLoader
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.network.NetworkHeaders
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.google.android.gms.cast.framework.*
import com.google.android.gms.cast.*
// import com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// Removed CastSession import as CastHelper manages session details internally.
// import com.google.android.gms.cast.framework.CastSession //Covered by wildcard
// import androidx.compose.runtime.CompositionLocalProvider // Covered by wildcard
import com.lagradost.cloudstream3.ui.AppNavigation
import com.lagradost.cloudstream3.ui.bottomNavItems
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import com.lagradost.cloudstream3.utils.CastHelper


class MainActivity : ComponentActivity() {
    // private lateinit var castContext: CastContext // Managed by CastHelper
    // private val sessionManagerListener = CastSessionManagerListener() // Replaced by CastHelper
    private lateinit var castHelper: CastHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // castContext = CastContext.getSharedInstance(this) // CastHelper will get its own instance
        castHelper = CastHelper(this) // Initialize CastHelper

        setContent {
            // Retrieve the singleton ImageLoader
            val imageLoader = coil.ImageLoader(LocalContext.current) // Changed Coil.imageLoader to ImageLoader
            CompositionLocalProvider(coil.compose.LocalImageLoader provides imageLoader) {
                CloudstreamApp(castHelper) // Pass CastHelper to Composable if needed, or use a ViewModel
            }
        }
    }

    // onResume and onPause are no longer needed for direct listener management, CastHelper handles it.
    // override fun onResume() {
    //     super.onResume()
    //     // It's important that CastSession::class.java is passed here
    //     // castContext.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
    // }

    // override fun onPause() {
    //     super.onPause()
    //     // castContext.sessionManager.removeSessionManagerListener(sessionManagerListener, CastSession::class.java)
    // }

    override fun onDestroy() {
        super.onDestroy()
        if (::castHelper.isInitialized) {
            castHelper.onCleared() // Clean up CastHelper resources
        }
    }

    // Example of handling configuration changes if specific non-Compose logic is needed.
    // UI should adapt via recomposition using LocalConfiguration.current.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Log.d("MainActivity", "Configuration changed: $newConfig")
        // Add any specific logic here that isn't handled by Compose recomposition.
        // For example, if you need to manually update non-Compose resources or services.
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Updated CloudstreamApp to accept CastHelper, though it might not directly use it here.
// This is more for showing how it could be passed down if UI elements need cast status.
fun CloudstreamApp(castHelper: CastHelper? = null) { // Made castHelper optional for previews
    CloudstreamTheme {
        val navController = rememberAnimatedNavController()

        // Example: Collect cast status if your UI needs to react to it
        // val castStatus by castHelper?.castStatus?.collectAsStateWithLifecycle() ?: mutableStateOf(CastStatus())

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Cloudstream") }, // Keeping original simple title
                    actions = {
                        AndroidView(factory = { ctx ->
                            MediaRouteButton(ctx).apply {
                                // Styling or tinting if necessary
                                // Example: Apply tint based on MaterialTheme colors
                                // setRemoteIndicatorDrawable(MediaRouterThemeHelper.getRemoteIndicatorDrawable(ctx, R.attr.mediaRouteButtonTint))
                            }
                        })
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    bottomNavItems.forEach { screen -> // bottomNavItems would be defined elsewhere (e.g., ui.Screen)
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            AppNavigation(navController = navController, modifier = Modifier.padding(innerPadding))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    // Pass null or a mock CastHelper if needed for preview,
    // or adjust CloudstreamApp to handle null castHelper for previews.
    CloudstreamApp(null)
}
