package com.oxygenupdater.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
// import com.oxygenupdater.ui.theme.AppTheme // AppTheme import removed
import kotlinx.coroutines.delay

data class SearchResultItem(val id: Int, val title: String, val description: String)

internal fun filterSearchResults(
    query: String,
    allItems: List<SearchResultItem>
): List<SearchResultItem> {
    if (query.isBlank()) {
        return emptyList()
    }
    return allItems.filter {
        it.title.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
    }
}

@Composable
fun SearchScreen() {
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxSize()) {
        var searchQuery by remember { mutableStateOf("") }
        var debouncedQuery by remember { mutableStateOf("") }
        var filteredItems by remember(debouncedQuery) { mutableStateOf(emptyList<SearchResultItem>()) }
        var isLoading by remember { mutableStateOf(false) }

        val allItems = remember {
            List(50) { SearchResultItem(it, "Item Title $it", "This is the description for item $it") }
        }

        LaunchedEffect(searchQuery) {
            if (searchQuery.isBlank()) {
                debouncedQuery = ""
            } else {
                delay(500L)
                debouncedQuery = searchQuery
            }
        }

        LaunchedEffect(debouncedQuery) {
            if (debouncedQuery.isNotBlank()) {
                isLoading = true
                delay(1000L)
                filteredItems = filterSearchResults(debouncedQuery, allItems)
                isLoading = false
            } else {
                filteredItems = emptyList()
                isLoading = false
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Icon") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .onFocusChanged {
                    if (it.isFocused) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
            singleLine = true
        )

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            if (debouncedQuery.isNotBlank() && filteredItems.isEmpty()) {
                Text(
                    text = "No results found for ${debouncedQuery}",
                    modifier = Modifier.padding(16.dp)
                )
            }
            AnimatedVisibility(
                visible = filteredItems.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        SearchResultListItem(
                            item = item,
                            onItemClick = { clickedItem ->
                                println("Clicked on item: ${clickedItem.title}")
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultListItem(item: SearchResultItem, onItemClick: (SearchResultItem) -> Unit) {
    ListItem(
        headlineContent = { Text(item.title) },
        supportingContent = { Text(item.description) },
        modifier = Modifier.clickable { onItemClick(item) }
    )
}
