package com.lagradost.cloudstream3.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.ui.home.ContentItem // Reusing from home for now
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchScreenState(
    val searchQuery: String = "",
    val searchResults: List<ContentItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val relevantSuggestions: List<String> = emptyList() // For search history/suggestions
)

@OptIn(FlowPreview::class)
class SearchViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SearchScreenState())
    val uiState: StateFlow<SearchScreenState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    // Example search suggestions/history
    private val allPossibleSuggestions = listOf(
        "Action Movie", "Comedy Show", "Sci-Fi Adventure", "Thriller Film",
        "Animated Series", "Documentary", "Horror Flick"
    )

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        searchJob?.cancel() // Cancel previous job

        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList(), isLoading = false, relevantSuggestions = emptyList())
            return
        }

        // Update suggestions based on current query
        _uiState.value = _uiState.value.copy(
            relevantSuggestions = allPossibleSuggestions.filter { it.contains(query, ignoreCase = true) }
        )

        searchJob = viewModelScope.launch {
            // Debounce
            delay(500L) // 500ms debounce time
            performSearch(query)
        }
    }

    private fun performSearch(query: String) {
        val sanitizedQuery = query.trim()
        if (sanitizedQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                searchResults = emptyList(),
                error = null
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            error = null,
            searchQuery = sanitizedQuery
        )
        viewModelScope.launch {
            // Simulate network delay for search
            delay(1000)
            // Placeholder search results
            if (sanitizedQuery.equals("error", ignoreCase = true)) {
                 _uiState.value = _uiState.value.copy(
                     isLoading = false,
                     error = "Failed to fetch results for '$sanitizedQuery'"
                 )
            } else {
                val results = (1..15).map {
                    ContentItem(
                        id = "searchResult$it",
                        title = "$sanitizedQuery Result $it",
                        posterUrl = "https://example.com/poster_search.jpg"
                    )
                }
                _uiState.value = _uiState.value.copy(isLoading = false, searchResults = results)
            }
        }
    }

    fun clearSearch() {
        _uiState.value = SearchScreenState()
    }

    fun executeSearch() {
        val currentQuery = _uiState.value.searchQuery
        if (currentQuery.isBlank()) {
            clearSearch()
            return
        }

        searchJob?.cancel()
        performSearch(currentQuery)
    }

    fun retrySearch() {
        executeSearch()
    }
}
