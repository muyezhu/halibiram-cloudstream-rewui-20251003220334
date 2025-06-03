package com.lagradost.cloudstream3.ui.settings.extensions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState // Changed from collectAsStateWithLifecycle for brevity in this context
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.ui.settings.SettingsViewModel
import com.lagradost.cloudstream3.ui.settings.ExtensionInfo // Import ExtensionInfo

@OptIn(ExperimentalMaterial3Api::class) // Added for Material3 components like Switch
@Composable
fun ExtensionsScreen(viewModel: SettingsViewModel) {
    val extensions by viewModel.extensions.collectAsState()
    val error by viewModel.extensionErrors.collectAsState()

    Column(modifier = Modifier.padding(16.dp)) {
        // Display error if any
        error?.let {
            Text(
                text = "Error: $it",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Refresh button
        Button(
            onClick = { viewModel.refreshExtensions() },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Text("Refresh Extensions")
        }

        // List of extensions
        if (extensions.isEmpty()) {
            Text("No extensions loaded or found.")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(extensions) { extension ->
                    ExtensionItem(
                        extensionInfo = extension,
                        onToggle = { enable ->
                            viewModel.toggleExtension(extension.name, enable)
                        }
                    )
                    Divider()
                }
            }
        }
    }
}

@Composable
fun ExtensionItem(extensionInfo: ExtensionInfo, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = extensionInfo.name, style = MaterialTheme.typography.titleMedium)
            Text(text = "Version: ${extensionInfo.version}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Status: ${extensionInfo.status}", style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = extensionInfo.status.equals("Enabled", ignoreCase = true), // Basic check, improve as needed
            onCheckedChange = onToggle,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
