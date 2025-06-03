package com.lagradost.cloudstream3.ui.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.plugins.PluginManager // Import PluginManager
import com.lagradost.cloudstream3.syncproviders.AccountManager
import com.lagradost.cloudstream3.utils.DataStoreHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.lagradost.cloudstream3.MainAPI // Added for accessing plugin details
import com.lagradost.cloudstream3.plugins.PLUGIN_VERSION_NOT_SET // Added for version checking

// Data class for extension information - updated
data class ExtensionInfo(
    val name: String,
    val version: String,
    val status: String,
    val internalName: String, // Added for identifying the plugin for toggling
    val filePath: String      // Added for enabling/disabling operations
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    // App Theme
    private val _appTheme = MutableStateFlow(DataStoreHelper.appTheme)
    val appTheme: StateFlow<DataStoreHelper.AppTheme> = _appTheme.asStateFlow()

    // Dynamic Color
    private val _dynamicColorEnabled = MutableStateFlow(DataStoreHelper.dynamicColorEnabled)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    // Account Management
    private val _accounts = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val accounts: StateFlow<List<Pair<String, String>>> = _accounts.asStateFlow()

    private val _selectedAccountId = MutableStateFlow<String>("no_account") // Default to "no_account"
    val selectedAccountId: StateFlow<String> = _selectedAccountId.asStateFlow()

    // Extension Data
    private val _extensions = MutableStateFlow<List<ExtensionInfo>>(emptyList())
    val extensions: StateFlow<List<ExtensionInfo>> = _extensions.asStateFlow()

    private val _extensionErrors = MutableStateFlow<String?>(null)
    val extensionErrors: StateFlow<String?> = _extensionErrors.asStateFlow()

    init {
        loadAccountData()
        loadExtensions() // Load extensions on init
    }

    private fun loadAccountData() {
        val accs = mutableListOf<Pair<String, String>>()
        accs.add("Guest" to "no_account")
        AccountManager.accountManagers.forEach { accManager ->
            accs.add(accManager.name to accManager.idPrefix)
        }
        _accounts.value = accs
        _selectedAccountId.value = AcraApplication.getKey("selected_account_id", "no_account") ?: "no_account"
    }

    fun selectAccount(accountId: String) {
        _selectedAccountId.value = accountId
        AcraApplication.setKey("selected_account_id", accountId)
        if (accountId != "no_account") {
            val manager = AccountManager.accountManagers.find { it.idPrefix == accountId }
            manager?.init()
        }
    }

    fun updateAppTheme(theme: DataStoreHelper.AppTheme) {
        DataStoreHelper.appTheme = theme
        _appTheme.value = theme
    }

    fun updateDynamicColorEnabled(enabled: Boolean) {
        DataStoreHelper.dynamicColorEnabled = enabled
        _dynamicColorEnabled.value = enabled
    }

    // Extension Functions
    fun loadExtensions() {
        viewModelScope.launch { // Ensure this is launched in viewModelScope
            _extensionErrors.value = null // Clear any previous errors

            // Get information from currently loaded plugins
            val loadedPluginsInfo = PluginManager.plugins.values.mapNotNull { plugin ->
                val mainApi = plugin.api as? MainAPI ?: return@mapNotNull null // Should be MainAPI
                ExtensionInfo(
                    name = mainApi.name.ifBlank { plugin.apiName }, // Use apiName as fallback for name
                    version = plugin.version?.toString() ?: "N/A",
                    status = "Enabled",
                    internalName = plugin.apiName,
                    filePath = plugin.filePath
                )
            }

            val loadedPluginFilePaths = loadedPluginsInfo.map { it.filePath }.toSet()

            // Get all local and online plugin metadata for those not currently loaded
            // Ensure PluginManager calls are done within the coroutine scope if they are suspending
            val availableNotLoadedPluginsInfo = (PluginManager.getPluginsOnline() + PluginManager.getPluginsLocal())
                .distinctBy { it.filePath } // Ensure uniqueness by filePath
                .filterNot { loadedPluginFilePaths.contains(it.filePath) } // Exclude already loaded plugins
                .mapNotNull { pluginData ->
                    if (pluginData.filePath.isBlank()) {
                        Log.w("SettingsViewModel", "PluginData for ${pluginData.internalName} has blank filePath, skipping.")
                        return@mapNotNull null
                    }
                    val versionStr = if (pluginData.version == PLUGIN_VERSION_NOT_SET) "N/A" else pluginData.version.toString()
                    ExtensionInfo(
                        name = pluginData.internalName, // For non-loaded, use internalName as display name
                        version = versionStr,
                        status = "Disabled",
                        internalName = pluginData.internalName,
                        filePath = pluginData.filePath
                    )
                }

            _extensions.value = (loadedPluginsInfo + availableNotLoadedPluginsInfo).sortedBy { it.name }
        }
    }

    fun refreshExtensions() {
        loadExtensions()
    }

    // Parameters updated to use internalName and filePath for precision
    fun toggleExtension(internalName: String, filePath: String, enable: Boolean) {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            Log.d("SettingsViewModel", "Toggling extension: $internalName (Path: $filePath) to $enable")

            if (enable) {
                // PluginManager.loadSinglePlugin expects an apiName (which is our internalName)
                val success = PluginManager.loadSinglePlugin(context, internalName)
                if (success) {
                    Log.i("SettingsViewModel", "Successfully enabled plugin: $internalName by loading.")
                } else {
                    // This can happen if the plugin is already loaded or if PluginData is missing/corrupt.
                    // loadExtensions() will refresh and show the true state.
                    Log.w("SettingsViewModel", "Call to load/enable plugin $internalName returned false. It might already be loaded or data is inconsistent.")
                    // Optionally, set an error if it's confirmed not loaded after refresh.
                    // For now, relying on list refresh is fine.
                }
            } else {
                // To disable a plugin, it needs to be unloaded.
                PluginManager.unloadPlugin(filePath)
                Log.i("SettingsViewModel", "Unloaded plugin: $internalName (Path: $filePath)")
            }
            // Refresh the list to reflect the new status
            loadExtensions()
        }
    }
}
