package com.lagradost.cloudstream3


// import androidx.compose.ui.platform.LocalContext // Provided by androidx.compose.runtime.*
// import androidx.compose.ui.platform.LocalContext // Already imported via androidx.compose.runtime.*
// import com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// Removed CastSession import as com.lagradost.cloudstream3.utils.CastHelper manages session details internally.
// import com.google.android.gms.cast.framework.CastSession //Covered by wildcard
// import androidx.compose.runtime.CompositionLocalProvider // Covered by wildcard
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.util.Rational
import androidx.lifecycle.ViewModelProvider
import com.lagradost.cloudstream3.ui.player.PlayerViewModel // Assuming PlayerViewModel path

class MainActivity : androidx.activity.ComponentActivity() {
    // private lateinit var castContext: CastContext // Managed by com.lagradost.cloudstream3.utils.CastHelper
    // private val sessionManagerListener = CastSessionManagerListener() // Replaced by com.lagradost.cloudstream3.utils.CastHelper
    private lateinit var castHelper: com.lagradost.cloudstream3.utils.CastHelper

    // Lazy delegate to get PlayerViewModel
    // This assumes PlayerViewModel is available at the Activity level or through a shared ViewModel store.
    // This is a placeholder. Actual ViewModel retrieval might differ based on DI setup or ViewModel scoping.
    private val playerViewModel: PlayerViewModel by lazy {
        ViewModelProvider(this).get(PlayerViewModel::class.java)
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        // castContext = CastContext.getSharedInstance(this) // com.lagradost.cloudstream3.utils.CastHelper will get its own instance
        castHelper = com.lagradost.cloudstream3.utils.CastHelper(this) // Initialize com.lagradost.cloudstream3.utils.CastHelper

        androidx.activity.compose.setContent {
            // Retrieve the singleton ImageLoader from AcraApplication
            val imageLoader = AcraApplication.imageLoader // Use the globally defined ImageLoader
            androidx.compose.runtime.CompositionLocalProvider(coil.compose.LocalImageLoader provides imageLoader) {
                CloudstreamApp(
                    castHelper = castHelper,
                    onEnterPiPMode = ::enterPictureInPictureMode
                ) // Pass com.lagradost.cloudstream3.utils.CastHelper to androidx.compose.runtime.Composable if needed, or use a androidx.lifecycle.ViewModel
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

    // Function to enter PiP mode
    fun enterPictureInPictureMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // For demonstration, using a simple aspect ratio. This could be dynamic.
            val aspectRatio = Rational(16, 9)
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(aspectRatio)
                // .setSourceRectHint(sourceRectHint) // Optional: provide a hint for the animation
                // .setAutoEnterEnabled(true) // Optional: for Oreo MR1+ to auto enter PiP on home press
                .build()
            try {
                enterPictureInPictureMode(params)
            } catch (e: IllegalStateException) {
                // This can happen if the activity is not in a state where it can enter PiP mode
                // (e.g., not resumed, or if another activity is already in PiP mode)
                android.util.Log.e("MainActivity", "Error entering PiP mode", e)
            }
        }
    }

    // Override to listen for PiP mode changes
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        // Notify PlayerViewModel about the PiP mode change
        // This is a placeholder. PlayerViewModel needs to be accessible here.
        // For example, if PlayerViewModel is an Application-scoped ViewModel or accessible via DI:
        // val playerViewModel = (application as? AcraApplication)?.getPlayerViewModel()
        // playerViewModel?.setPictureInPictureMode(isInPictureInPictureMode)
        // Or, if using an Activity-scoped ViewModel as defined above:
        try {
            playerViewModel.setPictureInPictureMode(isInPictureInPictureMode)
        } catch (e: Exception) {
            // ViewModel might not be initialized if player screen was never opened.
            android.util.Log.w("MainActivity", "PlayerViewModel not available to set PiP mode: $e")
        }
    }

    companion object {
        // Placeholder events to resolve DataStoreHelper errors
        // TODO: Implement actual event logic (e.g., using SingleLiveEvent or SharedFlow)
        fun bookmarksUpdatedEvent(updated: Boolean) {
            // Actual implementation needed
        }

        fun reloadLibraryEvent(updated: Boolean) {
            // Actual implementation needed
        }

        fun reloadHomeEvent(updated: Boolean) {
            // Actual implementation needed
        }
    }
}

@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
// Updated CloudstreamApp to accept com.lagradost.cloudstream3.utils.CastHelper, though it might not directly use it here.
// This is more for showing how it could be passed down if UI elements need cast status.
fun CloudstreamApp(
    castHelper: com.lagradost.cloudstream3.utils.CastHelper? = null, // Made castHelper optional for previews
    onEnterPiPMode: () -> Unit = {} // Added lambda for PiP
) {
    com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
        val navController = com.google.accompanist.navigation.animation.rememberAnimatedNavController()

        // Example: Collect cast status if your UI needs to react to it
        // val castStatus by castHelper?.castStatus?.collectAsStateWithLifecycle() ?: androidx.compose.runtime.mutableStateOf(CastStatus())

        androidx.compose.material3.Scaffold(
            topBar = {
                androidx.compose.material3.TopAppBar(
                    title = { androidx.compose.material3.Text("Cloudstream") }, // Keeping original simple title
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
                onEnterPiPMode = onEnterPiPMode // Pass lambda down
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@androidx.compose.runtime.Composable
fun DefaultPreview() {
    // Pass null or a mock com.lagradost.cloudstream3.utils.CastHelper if needed for preview,
    // or adjust CloudstreamApp to handle null castHelper for previews.
    CloudstreamApp(null) // PiP lambda defaults to empty
}
