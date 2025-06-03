package com.lagradost.cloudstream3.ui.settings.provider

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.SettingDefinition
import com.lagradost.cloudstream3.SettingType
import com.lagradost.cloudstream3.utils.DataStoreHelper // For SharedPreferences access

// Simple ViewModel to hold state, could be expanded or use Hilt
class ProviderSettingsViewModel : ViewModel() {
    fun getProvider(providerInternalName: String): MainAPI? {
        // Find the PluginData first to get the filePath
        val pluginData = (PluginManager.getPluginsOnline() + PluginManager.getPluginsLocal())
            .find { it.internalName == providerInternalName }
        return pluginData?.let { PluginManager.plugins[it.filePath] as? MainAPI }
    }

    fun getSettingValue(context: Context, providerKey: String, settingKey: String, defaultValue: String): String {
        return DataStoreHelper.getSharedPrefs(context).getString("${providerKey}_$settingKey", defaultValue) ?: defaultValue
    }

    fun setSettingValue(context: Context, providerKey: String, settingKey: String, value: String) {
        DataStoreHelper.getSharedPrefs(context).edit().putString("${providerKey}_$settingKey", value).apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderSettingsScreen(
    navController: NavController,
    providerInternalName: String,
    viewModel: ProviderSettingsViewModel = viewModel() // Create instance of local ViewModel
) {
    val context = LocalContext.current
    var providerName by remember { mutableStateOf(providerInternalName) }
    // Using LaunchedEffect to fetch settings once providerInternalName is available
    // and to avoid re-fetching on every recomposition unless providerInternalName changes.
    val settingsListState = remember(providerInternalName) { mutableStateOf<List<SettingDefinition>?>(null) }
    var mainApiInstance by remember { mutableStateOf<MainAPI?>(null) }

    LaunchedEffect(providerInternalName) {
        val api = viewModel.getProvider(providerInternalName)
        mainApiInstance = api
        providerName = api?.name ?: providerInternalName
        settingsListState.value = api?.getSettings(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$providerName Settings") }, // Display provider name
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        val settings = settingsListState.value
        when {
            settings == null && mainApiInstance == null && providerInternalName.isNotBlank() -> { // Still loading or provider not found
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    if (mainApiInstance == null && settingsListState.value == null) { // distinguish between loading and not found after attempt
                        Text("Provider not found or not loaded: $providerInternalName")
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
            settings.isNullOrEmpty() -> { // Loaded, but no settings defined by provider or provider doesn't support settings
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Text("No specific settings available for $providerName.")
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    items(settings) { setting ->
                        val currentValue = remember(setting.key, providerInternalName) {
                            mutableStateOf(viewModel.getSettingValue(context, providerInternalName, setting.key, setting.defaultValue))
                        }
                        SettingRenderer(
                            setting = setting,
                            currentValue = currentValue.value,
                            onValueChange = { newValue ->
                                viewModel.setSettingValue(context, providerInternalName, setting.key, newValue)
                                currentValue.value = newValue
                                // Optionally, notify the provider that settings have changed if it needs to re-initialize
                                // mainApiInstance?.onSettingsChanged(context) // Requires new method on MainAPI
                            }
                        )
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingRenderer(
    setting: SettingDefinition,
    currentValue: String,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(setting.name, style = MaterialTheme.typography.titleMedium)
        setting.description?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        }

        when (setting.type) {
            SettingType.BOOLEAN -> {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onValueChange((!(currentValue.toBooleanStrictOrNull() ?: false)).toString()) }) {
                    Text("Enabled", modifier = Modifier.weight(1f))
                    Switch(
                        checked = currentValue.toBooleanStrictOrNull() ?: false,
                        onCheckedChange = { onValueChange(it.toString()) }
                    )
                }
            }
            SettingType.STRING -> {
                OutlinedTextField(
                    value = currentValue,
                    onValueChange = onValueChange,
                    label = { Text(setting.name) },
                    modifier = Modifier.fillMaxWidth()
                    // Add validation using setting.validationRegex if needed
                )
            }
            SettingType.INT, SettingType.FLOAT -> {
                OutlinedTextField(
                    value = currentValue,
                    onValueChange = onValueChange, // Basic validation could be added here
                    label = { Text(setting.name) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = if (setting.type == SettingType.INT) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Decimal
                    )
                    // Add validation using setting.validationRegex if needed
                )
            }
            SettingType.LIST -> {
                var expanded by remember { mutableStateOf(false) }
                val selectedOptionDisplay = setting.options?.find { it.first == currentValue }?.second ?: "Select an option"

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedOptionDisplay,
                        onValueChange = {}, // Not directly changed
                        readOnly = true,
                        label = { Text(setting.name) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        setting.options?.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.second) },
                                onClick = {
                                    onValueChange(option.first)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
