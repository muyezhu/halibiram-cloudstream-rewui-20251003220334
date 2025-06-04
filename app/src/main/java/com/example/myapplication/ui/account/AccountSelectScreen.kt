package com.example.myapplication.ui.account

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items


@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
fun AccountSelectScreen(
    viewModel: AccountSelectViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onAccountSelected: (kotlin.String) -> kotlin.Unit, // Callback for when a real account is selected
    onAddNewAccount: () -> kotlin.Unit // Callback for when "Add New Account" is selected
) {
    val accounts by viewModel.accounts.collectAsState()
    // val selectedAccountId by androidx.lifecycle.viewmodel.compose.viewModel.selectedAccountId.collectAsState() // If needed for UI state

    androidx.compose.material3.Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(title = { androidx.compose.material3.Text("Select Account") })
        }
    ) { paddingValues ->
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = androidx.compose.ui.Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.foundation.lazy.items(accounts) { account ->
                AccountListItem(
                    accountItem = account,
                    onClick = {
                        if (account.id == "3") { // Assuming "3" is the placeholder ID for "Add New Account"
                            onAddNewAccount()
                        } else {
                            viewModel.selectAccount(account.id)
                            onAccountSelected(account.id)
                        }
                    }
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun AccountListItem(accountItem: AccountItem, onClick: () -> kotlin.Unit) {
    androidx.compose.material3.Card(
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = androidx.compose.ui.Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            androidx.compose.material3.Text(text = accountItem.displayName, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
            // kotlin.TODO: Add avatar/icon if available
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@androidx.compose.runtime.Composable
fun AccountSelectScreenPreview() {
    com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
        AccountSelectScreen(
            onAccountSelected = {},
            onAddNewAccount = {}
        )
    }
}
