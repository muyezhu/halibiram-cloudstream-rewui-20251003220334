package com.lagradost.cloudstream3.ui.settings.extensions

import androidx.compose.foundation.clickable // Add this import
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController // Add this import
import com.lagradost.cloudstream3.ui.Screen // Add this import
import com.lagradost.cloudstream3.ui.settings.SettingsViewModel
import com.lagradost.cloudstream3.ui.settings.ExtensionInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsScreen(navController: NavController, viewModel: SettingsViewModel) { // Added navController
    val extensions by viewModel.extensions.collectAsState()
    val error by viewModel.extensionErrors.collectAsState()

    Column(modifier = Modifier.padding(16.dp)) {
        // ... (error display and refresh button remain the same) ...
        error?.let {
            Text(
                text = "Error: $it",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Button(
            onClick = { viewModel.refreshExtensions() },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Text("Refresh Extensions")
        }


        if (extensions.isEmpty()) {
            Text("No extensions loaded or found.")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(extensions) { extension ->
                    ExtensionItem(
                        navController = navController, // Pass navController
                        extensionInfo = extension,
                        onToggle = { enable, internalName, filePath ->
                            viewModel.toggleExtension(internalName, filePath, enable)
                        }
                    )
                    Divider()
                }
            }
        }
    }
}

@Composable
fun ExtensionItem(
    navController: NavController, // Added navController
    extensionInfo: ExtensionInfo,
    onToggle: (enable: Boolean, internalName: String, filePath: String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { // Make the whole item clickable
                // Only navigate if the provider is enabled and supports settings (future check)
                // For now, always navigate if it has an internalName
                if (extensionInfo.internalName.isNotBlank()) {
                     // Potentially check here if (PluginManager.plugins[extensionInfo.filePath]?.getSettings(null) != null)
                     // For now, assume all can be clicked to see settings or "no settings" message.
                    navController.navigate(Screen.ProviderSettingsScreen.createRoute(extensionInfo.internalName))
                }
            }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = extensionInfo.name, style = MaterialTheme.typography.titleMedium)
            Text(text = "Version: ${extensionInfo.version}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Status: ${extensionInfo.status}", style = MaterialTheme.typography.bodySmall)
        }
        // Switch needs to be clickable independently of the row for navigation
        // One way is to have its own padding and ensure it doesn't consume the click for the row.
        // Or, ensure the clickable modifier on Row doesn't interfere with Switch interaction.
        // Compose usually handles this well; clicks on Switch shouldn't trigger row click.
        Switch(
            checked = extensionInfo.status.equals("Enabled", ignoreCase = true),
            onCheckedChange = { enable -> onToggle(enable, extensionInfo.internalName, extensionInfo.filePath) },
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
