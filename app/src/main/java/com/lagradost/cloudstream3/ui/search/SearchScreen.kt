package com.lagradost.cloudstream3.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.lagradost.cloudstream3.ui.ErrorStateView
// import androidx.compose.foundation.layout.* // Already imported by wildcard
// import androidx.compose.material3.* // Already imported by wildcard
import androidx.compose.ui.Modifier // Already imported by wildcard
import androidx.compose.ui.Alignment // Already imported by wildcard
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp // Already imported by wildcard
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Changed import
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.ui.home.ContentCard // Assuming ContentCard is accessible

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    searchViewModel: SearchViewModel = viewModel(),
    onContentClick: (String) -> Unit // Callback for when a search result is clicked
) {
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle() // Changed to collectAsStateWithLifecycle

    val resultsListState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }
    val suggestionsListState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).padding(16.dp)) {
            // Search Input Field
            OutlinedTextField(
                value = searchState.searchQuery,
                onValueChange = { query -> searchViewModel.onSearchQueryChanged(query) },
                label = { Text("Enter search query") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (searchState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchViewModel.clearSearch() }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Loading Indicator
            if (searchState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            // Error Message
            searchState.error?.let { error ->
                ErrorStateView(
                    errorMessage = error,
                    onRetry = { searchViewModel.onSearchQueryChanged(searchState.searchQuery) }, // Assuming this re-triggers search
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Search Results
            if (!searchState.isLoading && searchState.error == null) {
                if (searchState.searchResults.isEmpty() && searchState.searchQuery.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No results found for \"${searchState.searchQuery}\"")
                    }
                } else if (searchState.searchResults.isNotEmpty()){
                    LazyColumn(
                        state = resultsListState, // Apply state
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchState.searchResults) { item ->
                            ContentCard(
                                item = item,
                                onClick = { onContentClick(item.id) }
                            )
                        }
                    }
                } else if (searchState.relevantSuggestions.isNotEmpty() && searchState.searchQuery.isNotEmpty()) {
                    // Display suggestions if no results and query is not blank
                     Text("Suggestions:", style = MaterialTheme.typography.titleMedium)
                     LazyColumn(
                        state = suggestionsListState, // Apply state
                        modifier = Modifier.fillMaxWidth()
                     ) {
                        items(searchState.relevantSuggestions) { suggestion ->
                            TextButton(onClick = { searchViewModel.onSearchQueryChanged(suggestion) }) {
                                Text(suggestion)
                            }
                        }
                    }
                }
            }
        }
    }
}
