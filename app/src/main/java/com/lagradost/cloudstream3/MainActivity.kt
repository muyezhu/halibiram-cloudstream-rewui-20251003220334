package com.lagradost.cloudstream3


// import androidx.compose.ui.platform.LocalContext // Provided by androidx.compose.runtime.*
// import androidx.compose.ui.platform.LocalContext // Already imported via androidx.compose.runtime.*
// import com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// Removed CastSession import as com.lagradost.cloudstream3.utils.CastHelper manages session details internally.
// import com.google.android.gms.cast.framework.CastSession //Covered by wildcard
// import androidx.compose.runtime.CompositionLocalProvider // Covered by wildcard
import androidx.compose.ui.res.stringResource // Added for R.string access
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lagradost.cloudstream3.utils.SingleSelectionHelper
import androidx.compose.foundation.layout.wrapContentSize
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.events.GlobalAppEvents
import com.lagradost.cloudstream3.ui.AppNavigation
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import com.lagradost.cloudstream3.ui.bottomNavItems
import com.lagradost.cloudstream3.utils.CastHelper
import com.lagradost.cloudstream3.utils.ConnectivityObserver


class MainActivity : androidx.activity.ComponentActivity() {
    // private lateinit var castContext: CastContext // Managed by com.lagradost.cloudstream3.utils.CastHelper
    // private val sessionManagerListener = CastSessionManagerListener() // Replaced by com.lagradost.cloudstream3.utils.CastHelper
    private lateinit var castHelper: com.lagradost.cloudstream3.utils.CastHelper

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        // castContext = CastContext.getSharedInstance(this) // com.lagradost.cloudstream3.utils.CastHelper will get its own instance
        castHelper = com.lagradost.cloudstream3.utils.CastHelper(this) // Initialize com.lagradost.cloudstream3.utils.CastHelper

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
        // Placeholder events to resolve DataStoreHelper errors
        // TODO: Implement actual event logic (e.g., using SingleLiveEvent or SharedFlow)
        fun bookmarksUpdatedEvent(updated: Boolean) {
            GlobalAppEvents.postBookmarksUpdated(updated)
        }

        fun reloadLibraryEvent(updated: Boolean) {
            GlobalAppEvents.postLibraryReload(updated)
        }

        fun reloadHomeEvent(updated: Boolean) {
            GlobalAppEvents.postHomeReload(updated)
        }
    }
}

@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
// Updated CloudstreamApp to accept com.lagradost.cloudstream3.utils.CastHelper, though it might not directly use it here.
// This is more for showing how it could be passed down if UI elements need cast status.
fun CloudstreamApp(castHelper: CastHelper? = null) { // Made castHelper optional for previews
    CloudstreamTheme {
        val navController = com.google.accompanist.navigation.animation.rememberAnimatedNavController()

        val networkStatus by AcraApplication.connectivityObserver.observe()
            .collectAsStateWithLifecycle(initialValue = ConnectivityObserver.Status.Available)

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    androidx.compose.material3.TopAppBar(
                        title = { Text(stringResource(R.string.app_name_toolbar)) },
                        actions = {
                            androidx.compose.ui.viewinterop.AndroidView(factory = { ctx ->
                                androidx.mediarouter.app.MediaRouteButton(ctx).apply {
                                    // Styling or tinting if necessary
                                }
                            })
                        }
                    )
                },
                bottomBar = {
                    androidx.compose.material3.NavigationBar {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        bottomNavItems.forEach { screen ->
                            androidx.compose.material3.NavigationBarItem(
                                icon = { androidx.compose.material3.Icon(screen.icon, contentDescription = screen.label) },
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
                AppNavigation(
                    navController = navController,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AnimatedVisibility(
                visible = networkStatus == ConnectivityObserver.Status.Unavailable || networkStatus == ConnectivityObserver.Status.Lost,
                enter = slideInVertically(initialOffsetY = { it }), // Animate from bottom
                exit = slideOutVertically(targetOffsetY = { it }),  // Animate to bottom
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer) 
                        .padding(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = stringResource(R.string.offline_message_banner),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Dialog Observers from SingleSelectionHelper

            // TvOptionSelectDialog
            SingleSelectionHelper.tvOptionDialogData.value?.let { (poster, options, callback) ->
                if (SingleSelectionHelper.showTvOptionDialog.value) {
                    com.lagradost.cloudstream3.ui.compose.dialogs.TvOptionSelectDialog(
                        poster = poster,
                        options = options,
                        onOptionSelected = callback,
                        onDismissRequest = { SingleSelectionHelper.showTvOptionDialog.value = false }
                    )
                }
            }

            // SelectionDialog
            SingleSelectionHelper.selectionDialogData.value?.let { data ->
                if (SingleSelectionHelper.showSelectionDialog.value) {
                    com.lagradost.cloudstream3.ui.compose.dialogs.SelectionDialog(
                        dialogTitle = data.title,
                        options = data.items,
                        initialSelected = data.initialSelection,
                        isMultiSelect = data.isMultiSelect,
                        showApplyButton = data.showApplyButton,
                        onDismissRequest = data.onDismissRequest,
                        onItemSelected = data.onItemsSelected
                    )
                }
            }

            // InputDialog
            SingleSelectionHelper.inputDialogData.value?.let { data ->
                if (SingleSelectionHelper.showInputDialog.value) {
                    com.lagradost.cloudstream3.ui.compose.dialogs.InputDialog(
                        dialogTitle = data.title,
                        initialValue = data.initialValue,
                        label = data.label?.let { { androidx.compose.material3.Text(it) } },
                        keyboardOptions = data.keyboardOptions,
                        onDismissRequest = data.onDismissRequest,
                        onInput = data.onValueEntered
                    )
                }
            }

            // TextDisplayDialog
            SingleSelectionHelper.textDisplayDialogData.value?.let { (title, text) ->
                if (SingleSelectionHelper.showTextDisplayDialog.value) {
                    com.lagradost.cloudstream3.ui.compose.dialogs.TextDisplayDialog(
                        dialogTitle = title,
                        text = text,
                        onDismissRequest = { SingleSelectionHelper.showTextDisplayDialog.value = false }
                    )
                }
            }

            // OptionsDropdownMenu
            SingleSelectionHelper.optionsDropdownMenuData.value?.let { (options, callback) ->
                if (SingleSelectionHelper.showOptionsDropdownMenu.value) {
                     Box(
                        modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.Center)
                    ) {
                        com.lagradost.cloudstream3.ui.compose.dialogs.OptionsDropdownMenu(
                            expanded = true,
                            onDismissRequest = { SingleSelectionHelper.showOptionsDropdownMenu.value = false },
                            options = options,
                            onOptionSelected = callback
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    CloudstreamApp(null)
}
