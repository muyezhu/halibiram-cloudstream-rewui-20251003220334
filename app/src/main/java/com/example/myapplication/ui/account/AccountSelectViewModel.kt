package com.example.myapplication.ui.account

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Placeholder data class for an account item
data class AccountItem(val id: String, val displayName: String, val avatarUrl: String? = null)

class AccountSelectViewModel : ViewModel() {
    private val _accounts = MutableStateFlow<List<AccountItem>>(emptyList())
    val accounts: StateFlow<List<AccountItem>> = _accounts

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    val selectedAccountId: StateFlow<String?> = _selectedAccountId

    init {
        // TODO: Load accounts from repository or data source
        // For now, using placeholder data
        _accounts.value = listOf(
            AccountItem("1", "User Alpha", null),
            AccountItem("2", "User Beta", null),
            AccountItem("3", "Add New Account", null) // Example for an "add account" action
        )
    }

    fun selectAccount(accountId: String) {
        // TODO: Handle account selection logic (e.g., save selection, navigate)
        _selectedAccountId.value = accountId
        // If it's an "Add New Account" item, trigger a different flow
        if (accountId == "3") {
            // Trigger navigation to account creation or login screen
        }
    }
}
