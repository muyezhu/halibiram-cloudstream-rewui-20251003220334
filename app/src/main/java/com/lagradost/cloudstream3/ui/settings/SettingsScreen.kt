@file:OptIn(ExperimentalMaterial3Api::class) // Added OptIn for Material3 components
package com.lagradost.cloudstream3.ui.settings

import android.util.Log // Added import for Log
import androidx.compose.material3.ExperimentalMaterial3Api // Explicit import
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable // Specifically import Composable
import androidx.compose.runtime.getValue // Specifically import getValue
import androidx.compose.runtime.mutableStateOf // Specifically import mutableStateOf
import androidx.compose.runtime.remember // Specifically import remember
import androidx.compose.runtime.saveable.rememberSaveable // Added for rememberSaveable
import androidx.compose.runtime.setValue // Specifically import setValue
// import androidx.compose.runtime.collectAsState // Replaced by collectAsStateWithLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added import
import androidx.compose.ui.Alignment // Already imported by wildcard
import androidx.compose.ui.Modifier // Already imported by wildcard
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp // Already imported by wildcard
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.lagradost.cloudstream3.utils.DataStoreHelper // Assuming AppTheme is here

@Composable
fun SettingsScreen(
    navController: NavHostController,
    viewModel: SettingsViewModel
) {
    val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()

    var showThemeDialog by rememberSaveable { mutableStateOf(false) } // Changed to rememberSaveable
    val listState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState, // Apply the state
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            item {
                SettingItem(
                    title = "Theme",
                    description = appTheme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        .replace(Regex("([a-z])([A-Z])"), "$1 $2"), // Add space before capital letters for readability
                    onClick = { showThemeDialog = true }
                )
            }

            item {
                SettingItemSwitch(
                    title = "Dynamic Color",
                    description = "Adjusts app colors based on your wallpaper (Android 12+)",
                    checked = dynamicColorEnabled,
                    onCheckedChange = { viewModel.updateDynamicColorEnabled(it) }
                )
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { // Adjusted padding for the section
                    Text(
                        text = "Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp) // Add some space below the title
                    )

                    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
                    val selectedAccountId by viewModel.selectedAccountId.collectAsStateWithLifecycle()

                    accounts.forEach { (name, id) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectAccount(id) }
                                .padding(vertical = 8.dp), // Padding for each account item
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedAccountId == id,
                                onClick = { viewModel.selectAccount(id) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    Spacer(Modifier.height(8.dp)) // Add some spacing

                    TextButton(
                        onClick = {
                            // TODO: Implement navigation to a detailed account management screen or show detailed options.
                            Log.d("SettingsScreen", "Manage Accounts clicked - Not yet implemented")
                        },
                        // modifier = Modifier.padding(start = 16.dp) // Align with other settings text - Adjusted to fill width for consistency
                        modifier = Modifier.fillMaxWidth() // Make button width consistent
                    ) {
                        Text("Manage Accounts")
                    }

                    // TODO: Implement navigation to a detailed account management screen where users can add/remove accounts,
                    // re-authenticate, or manage specific sync provider settings. This screen would interact more deeply
                    // with the methods available in AccountManager and its subclasses (e.g., login(), logOut()).
                }
            }

            // Placeholder for other settings
            item {
                Text(
                    text = "Other settings (e.g., UI, Player, Subtitles) will be re-implemented here.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = appTheme,
            onThemeSelected = { theme ->
                viewModel.updateAppTheme(theme)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
fun SettingItem(
    title: String,
    description: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun SettingItemSwitch(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: DataStoreHelper.AppTheme,
    onThemeSelected: (DataStoreHelper.AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Theme") },
        text = {
            Column {
                DataStoreHelper.AppTheme.values().forEach { theme ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onThemeSelected(theme) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (theme == currentTheme),
                            onClick = { onThemeSelected(theme) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(theme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            .replace(Regex("([a-z])([A-Z])"), "$1 $2"), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
