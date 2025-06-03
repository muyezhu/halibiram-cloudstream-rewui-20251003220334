package com.example.myapplication.ui.account

import android.util.Log
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Placeholder data class for an account item
data class AccountItem(val id: kotlin.String, val displayName: kotlin.String, val avatarUrl: kotlin.String? = null)

class AccountSelectViewModel : ViewModel() {
    private val _accounts = MutableStateFlow<List<AccountItem>>(emptyList())
    val accounts: StateFlow<List<AccountItem>> = _accounts

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    val selectedAccountId: StateFlow<String?> = _selectedAccountId

    init {
        // Original kotlin.TODO: Load accounts from repository or data source
        Log.w("AccountSelectViewModel", "Loading placeholder account data. Real data source implementation is pending.")
        // For now, using placeholder data
        _accounts.value = listOf(
            AccountItem("1", "User Alpha", null),
            AccountItem("2", "User Beta", null),
            AccountItem(AccountConstants.ADD_NEW_ACCOUNT_ID, "Add New Account", null) // Example for an "add account" action
        )
    }

    fun selectAccount(accountId: kotlin.String) {
        // Original kotlin.TODO: Handle account selection logic (e.g., save selection, navigate)
        Log.d("AccountSelectViewModel", "Account selected with ID: $accountId. Further selection logic (save/navigate) is a placeholder.")
        _selectedAccountId.value = accountId
        // If it's an "Add New Account" item, trigger a different flow
        if (accountId == AccountConstants.ADD_NEW_ACCOUNT_ID) {
            // Trigger navigation to account creation or login screen
            Log.d("AccountSelectViewModel", "Attempting to navigate to account creation for ID '${AccountConstants.ADD_NEW_ACCOUNT_ID}'.")
        }
    }
}
