package com.lagradost.cloudstream3.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
// import com.lagradost.cloudstream3.AcraApplication // Removed
import com.lagradost.cloudstream3.syncproviders.AccountManager // Added import for AccountManager
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.DataStore.getKey
import com.lagradost.cloudstream3.utils.DataStore.setKey
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    // App Theme
    private val _appTheme = MutableStateFlow(DataStoreHelper.appTheme)
    val appTheme: StateFlow<DataStoreHelper.AppTheme> = _appTheme

    // Dynamic Color
    private val _dynamicColorEnabled = MutableStateFlow(DataStoreHelper.dynamicColorEnabled)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled

    // Account Management
    private val _accounts = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val accounts: StateFlow<List<Pair<String, String>>> = _accounts

    private val _selectedAccountId = MutableStateFlow<String>("no_account") // Default to "no_account"
    val selectedAccountId: StateFlow<String> = _selectedAccountId

    init {
        // Initial values are already set by the DataStoreHelper delegates directly
        // However, if we wanted to load them asynchronously or transform them,
        // this init block would be the place.
        // For now, direct initialization of _appTheme and _dynamicColorEnabled is sufficient.
        loadAccountData() // Load account data
    }

    private fun loadAccountData() {
        val accs = mutableListOf<Pair<String, String>>()
        accs.add("Guest" to "no_account") // Add guest/no account option
        AccountManager.accountManagers.forEach { accManager ->
            // Assuming idPrefix is a suitable unique ID for selection.
            // And name is suitable for display.
            accs.add(accManager.name to accManager.idPrefix)
        }
        _accounts.value = accs

        // Example: Load last selected ID. This key is hypothetical.
        _selectedAccountId.value = context.getKey("selected_account_id", "no_account") ?: "no_account"
    }

    fun selectAccount(accountId: String) {
        // Logic to find the corresponding AccountManager and call changeAccount if needed.
        // For now, just update the state and save it.
        _selectedAccountId.value = accountId
        context.setKey("selected_account_id", accountId)

        if (accountId != "no_account") {
            val manager = AccountManager.accountManagers.find { it.idPrefix == accountId }
            // Calling init() on the selected manager might re-check its login status
            // or perform other initial setup based on the current stored credentials for that account.
            manager?.init()
        }
        // The primary mechanism for "switching" accounts is that other parts of the app
        // will read the "selected_account_id" key and use the corresponding AccountManager.
        // Calling init() here helps ensure the selected manager is in a ready state.
    }

    fun updateAppTheme(theme: DataStoreHelper.AppTheme) {
        DataStoreHelper.appTheme = theme
        _appTheme.value = theme
    }

    fun updateDynamicColorEnabled(enabled: Boolean) {
        DataStoreHelper.dynamicColorEnabled = enabled
        _dynamicColorEnabled.value = enabled
    }
}
