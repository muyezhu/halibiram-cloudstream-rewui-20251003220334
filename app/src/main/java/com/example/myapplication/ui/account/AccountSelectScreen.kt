package com.example.myapplication.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme
import com.oxygenupdater.ui.components.GenericListItem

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

@Composable
fun AccountListItem(accountItem: AccountItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        GenericListItem(
            modifier = Modifier.fillMaxWidth(),
            leadingContent = {
                when {
                    accountItem.avatarUrl != null -> {
                        AsyncImage(
                            model = accountItem.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                    }
                    accountItem.id == "3" -> {
                        Icon(
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = null
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null
                        )
                    }
                }
            },
            headlineContent = {
                Text(
                    text = accountItem.displayName,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        )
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
