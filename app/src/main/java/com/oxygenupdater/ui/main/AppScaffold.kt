package com.oxygenupdater.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.oxygenupdater.R
import com.oxygenupdater.ui.search.SearchScreen // Assuming SearchScreen is available

/**
 * [AppScaffold] is the main entry point for the app's UI.
 * It sets up the top app bar, bottom navigation bar, and hosts the navigation graph.
 *
 * @param navController The [NavController] used for navigation within the app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold() {
    val navController = rememberNavController()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = {
                    IconButton(onClick = { /* Handle navigation icon click */ }) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Navigation menu"
                        )
                    }
                },
                actions = {
                    // Placeholder for action items
                }
            )
        },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                val items = listOf(
                    Screen.Home,
                    Screen.Search
                )

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            when (screen) {
                                Screen.Home -> Icon(Icons.Filled.Home, contentDescription = null)
                                Screen.Search -> Icon(Icons.Filled.Search, contentDescription = null)
                            }
                        },
                        label = { Text(stringResource(screen.resourceId)) }, // Assuming Screen objects have a resourceId for labels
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
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) { HomeScreen(navController) } // Assuming HomeScreen is available
            composable(Screen.Search.route) { SearchScreen() } // Assuming SearchScreen is available
        }
    }
}

// Assume Screen sealed class is defined in MainNavigation.kt and looks something like this:
// sealed class Screen(val route: String, @StringRes val resourceId: Int) {
//     object Home : Screen("home_screen", R.string.screen_home) // R.string.screen_home needs to be defined
//     object Search : Screen("search_screen", R.string.screen_search) // R.string.screen_search needs to be defined
// }
