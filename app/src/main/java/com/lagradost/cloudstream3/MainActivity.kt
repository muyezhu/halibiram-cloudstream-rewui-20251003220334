package com.lagradost.cloudstream3


// import androidx.compose.ui.platform.LocalContext // Provided by androidx.compose.runtime.*
// import androidx.compose.ui.platform.LocalContext // Already imported via androidx.compose.runtime.*
// import com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// Removed CastSession import as com.lagradost.cloudstream3.utils.CastHelper manages session details internally.
// import com.google.android.gms.cast.framework.CastSession //Covered by wildcard
// import androidx.compose.runtime.CompositionLocalProvider // Covered by wildcard
import androidx.compose.ui.res.stringResource // Added for R.string access

import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
// GlobalScope and launch are not strictly needed if using tryEmit from non-suspending context
// import kotlinx.coroutines.GlobalScope
// import kotlinx.coroutines.launch
class MainActivity : androidx.activity.ComponentActivity() {
    // private lateinit var castContext: CastContext // Managed by com.lagradost.cloudstream3.utils.CastHelper
    // private val sessionManagerListener = CastSessionManagerListener() // Replaced by com.lagradost.cloudstream3.utils.CastHelper
    private lateinit var castHelper: com.lagradost.cloudstream3.utils.CastHelper

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        // castContext = CastContext.getSharedInstance(this) // com.lagradost.cloudstream3.utils.CastHelper will get its own instance
        castHelper = com.lagradost.cloudstream3.utils.CastHelper(this) // Initialize com.lagradost.cloudstream3.utils.CastHelper

        val initialRoute = if (intent?.action == "OPEN_DOWNLOADS_SCREEN") {
            // Clear the action to prevent re-navigation on config change or activity recreate
            intent.action = null
            com.lagradost.cloudstream3.ui.Screen.Download.route
        } else {
            com.lagradost.cloudstream3.ui.Screen.Home.route
        }

        androidx.activity.compose.setContent {
            // Retrieve the singleton ImageLoader from AcraApplication
            val imageLoader = AcraApplication.imageLoader // Use the globally defined ImageLoader
            androidx.compose.runtime.CompositionLocalProvider(coil.compose.LocalImageLoader provides imageLoader) {
                CloudstreamApp(castHelper) // Pass com.lagradost.cloudstream3.utils.CastHelper to androidx.compose.runtime.Composable if needed, or use a androidx.lifecycle.ViewModel
            }
        }
    }

    // onResume and onPause are no longer needed for direct listener management, com.lagradost.cloudstream3.utils.CastHelper handles it.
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
            castHelper.onCleared() // Clean up com.lagradost.cloudstream3.utils.CastHelper resources
        }
    }

    // Example of handling configuration changes if specific non-Compose logic is needed.
    // UI should adapt via recomposition using androidx.compose.ui.platform.LocalConfiguration.current.
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        android.util.Log.d("MainActivity", "android.content.res.Configuration changed: $newConfig")
        // Add any specific logic here that isn't handled by Compose recomposition.
        // For example, if you need to manually update non-Compose resources or services.
    }

    companion object {
        // Using replay=0 as these are signals. Using extraBufferCapacity to handle multiple quick posts if needed.
        private val _bookmarksUpdatedEvent = MutableSharedFlow<Boolean>(replay = 0, extraBufferCapacity = 1)
        val bookmarksUpdatedEventFlow = _bookmarksUpdatedEvent.asSharedFlow()

        private val _reloadLibraryEvent = MutableSharedFlow<Boolean>(replay = 0, extraBufferCapacity = 1)
        val reloadLibraryEventFlow = _reloadLibraryEvent.asSharedFlow()

        private val _reloadHomeEvent = MutableSharedFlow<Boolean>(replay = 0, extraBufferCapacity = 1)
        val reloadHomeEventFlow = _reloadHomeEvent.asSharedFlow()

        fun bookmarksUpdatedEvent(updated: Boolean) {
            // Using tryEmit is simpler for non-suspending callers
            val success = _bookmarksUpdatedEvent.tryEmit(updated)
            if (!success) {
                // Handle buffer overflow if necessary, e.g., by logging or using a larger buffer
                android.util.Log.w("MainActivityEvents", "Failed to emit bookmarksUpdatedEvent, buffer might be full.")
            }
        }

        fun reloadLibraryEvent(updated: Boolean) {
            val success = _reloadLibraryEvent.tryEmit(updated)
            if (!success) {
                android.util.Log.w("MainActivityEvents", "Failed to emit reloadLibraryEvent, buffer might be full.")
            }
        }

        fun reloadHomeEvent(updated: Boolean) {
            val success = _reloadHomeEvent.tryEmit(updated)
            if (!success) {
                android.util.Log.w("MainActivityEvents", "Failed to emit reloadHomeEvent, buffer might be full.")
            }
        }
    }
}

@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
// Updated CloudstreamApp to accept com.lagradost.cloudstream3.utils.CastHelper, though it might not directly use it here.
// This is more for showing how it could be passed down if UI elements need cast status.
fun CloudstreamApp(
    castHelper: com.lagradost.cloudstream3.utils.CastHelper? = null,
    initialRoute: String = com.lagradost.cloudstream3.ui.Screen.Home.route // Add initialRoute parameter
) { // Made castHelper optional for previews
    com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
        val navController = com.google.accompanist.navigation.animation.rememberAnimatedNavController()

        // Example: Collect cast status if your UI needs to react to it
        // val castStatus by castHelper?.castStatus?.collectAsStateWithLifecycle() ?: androidx.compose.runtime.mutableStateOf(CastStatus())

        // Navigate to initialRoute if it's different from the default (Home)
        // This should only happen once.
        androidx.compose.runtime.LaunchedEffect(initialRoute) {
            if (initialRoute != com.lagradost.cloudstream3.ui.Screen.Home.route) {
                navController.navigate(initialRoute)
            }
        }

        androidx.compose.material3.Scaffold(
            topBar = {
                androidx.compose.material3.TopAppBar(
                    title = { androidx.compose.material3.Text(stringResource(R.string.app_name_toolbar)) },
                    actions = {
                        androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
                            androidx.mediarouter.app.MediaRouteButton(ctx).apply {
                                // Styling or tinting if necessary
                                // Example: Apply tint based on MaterialTheme colors
                                // setRemoteIndicatorDrawable(MediaRouterThemeHelper.getRemoteIndicatorDrawable(ctx, R.attr.mediaRouteButtonTint))
                            }
                        })
                    }
                )
            },
            bottomBar = {
                androidx.compose.material3.NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    com.lagradost.cloudstream3.ui.bottomNavItems.forEach { screen -> // com.lagradost.cloudstream3.ui.bottomNavItems would be defined elsewhere (e.g., ui.Screen)
                        androidx.compose.material3.NavigationBarItem(
                            icon = { androidx.compose.material3.Icon(screen.icon, contentDescription = screen.label) },
                            label = { androidx.compose.material3.Text(screen.label) },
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
            com.lagradost.cloudstream3.ui.AppNavigation(
                navController = navController,
                modifier = androidx.compose.ui.Modifier.padding(innerPadding),
                // Pass initialRoute to AppNavigation if AppNavigation needs to set a different startDestination.
                // However, the LaunchedEffect above handles initial navigation, so AppNavigation's startDestination can remain default.
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@androidx.compose.runtime.Composable
fun DefaultPreview() {
    // Pass null or a mock com.lagradost.cloudstream3.utils.CastHelper if needed for preview,
    // or adjust CloudstreamApp to handle null castHelper for previews.
    CloudstreamApp(null, initialRoute = com.lagradost.cloudstream3.ui.Screen.Home.route) // Provide initialRoute for preview
}
