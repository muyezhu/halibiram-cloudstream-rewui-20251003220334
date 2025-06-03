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

// Data class for extension information
data class ExtensionInfo(val name: String, val version: String, val status: String)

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
        // Placeholder data for now
        _extensions.value = listOf(
            ExtensionInfo("Example Extension 1", "1.0.0", "Enabled"),
            ExtensionInfo("Example Extension 2", "1.2.0", "Disabled"),
            ExtensionInfo("Example Extension 3", "0.9.0", "Error")
        )
        // Clear any previous errors
        _extensionErrors.value = null
        // In a real implementation, you would call PluginManager here.
        // For example:
        // val loadedPlugins = PluginManager.plugins.values
        // _extensions.value = loadedPlugins.map { plugin ->
        //     ExtensionInfo(plugin.name, plugin.version.toString(), plugin.status.toString()) // Adapt based on actual Plugin class
        // }
        // _extensionErrors.value = PluginManager.getErrors() // Hypothetical error fetching
    }

    fun refreshExtensions() {
        loadExtensions()
    }

    fun toggleExtension(extensionName: String, enable: Boolean) {
        Log.d("SettingsViewModel", "Toggling extension: $extensionName to $enable")
        // Placeholder: In a real implementation, you would interact with PluginManager here.
        // For example:
        // val plugin = PluginManager.plugins.values.find { it.name == extensionName }
        // if (plugin != null) {
        //     if (enable) PluginManager.enablePlugin(plugin)
        //     else PluginManager.disablePlugin(plugin)
        //     loadExtensions() // Refresh list after change
        // } else {
        //     _extensionErrors.value = "Extension not found: $extensionName"
        // }
    }
}
