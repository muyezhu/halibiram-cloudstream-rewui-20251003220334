package com.example.myapplication.ui.account

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSelectScreen(
    viewModel: AccountSelectViewModel = viewModel(),
    onAccountSelected: (String) -> Unit, // Callback for when a real account is selected
    onAddNewAccount: () -> Unit // Callback for when "Add New Account" is selected
) {
    val accounts by viewModel.accounts.collectAsState()
    // val selectedAccountId by viewModel.selectedAccountId.collectAsState() // If needed for UI state

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Select Account") })
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(accounts) { account ->
                AccountListItem(
                    accountItem = account,
                    onClick = {
                        if (account.id == AccountConstants.ADD_NEW_ACCOUNT_ID) { // Assuming "3" is the placeholder ID for "Add New Account"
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

@Composable
fun AccountListItem(accountItem: AccountItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = accountItem.displayName, style = MaterialTheme.typography.bodyLarge)
            // Original kotlin.TODO: Add avatar/icon if available
            Log.d("AccountSelectScreen", "Placeholder icon shown for account: ${accountItem.displayName}. Avatar TODO.")
            Icon(Icons.Filled.Person, contentDescription = "Account Avatar Placeholder")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AccountSelectScreenPreview() {
    CloudstreamTheme {
        AccountSelectScreen(
            onAccountSelected = {},
            onAddNewAccount = {}
        )
    }
}
