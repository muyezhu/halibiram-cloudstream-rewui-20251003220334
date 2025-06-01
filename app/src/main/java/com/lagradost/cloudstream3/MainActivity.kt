package com.lagradost.cloudstream3

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale // Added for Image ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added for collecting lifecycle-aware flows
import androidx.mediarouter.app.MediaRouteButton
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.Coil
import coil.compose.AsyncImage // Added for Coil image loading
import coil.compose.LocalImageLoader
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.google.android.gms.cast.framework.CastContext
// Removed CastSession import as CastHelper manages session details internally.
// import com.google.android.gms.cast.framework.CastSession
import androidx.compose.runtime.CompositionLocalProvider
import com.lagradost.cloudstream3.ui.AppNavigation
import com.lagradost.cloudstream3.ui.bottomNavItems
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import com.lagradost.cloudstream3.utils.CastHelper


class MainActivity : ComponentActivity() {
    private lateinit var castHelper: CastHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        castHelper = CastHelper(this) // Initialize CastHelper

        setContent {
            // Retrieve the singleton ImageLoader
            val imageLoader = Coil.imageLoader(LocalContext.current)
            CompositionLocalProvider(LocalImageLoader provides imageLoader) {
                CloudstreamApp(castHelper) // Pass CastHelper to Composable if needed, or use a ViewModel
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::castHelper.isInitialized) {
            castHelper.onCleared() // Clean up CastHelper resources
        }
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
