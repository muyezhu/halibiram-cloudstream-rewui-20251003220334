package com.lagradost.cloudstream3.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SearchScreenState(
    val searchQuery: String = "",
    val searchResults: List<ContentItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val relevantSuggestions: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList()
)

class SearchViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SearchScreenState())
    val uiState: StateFlow<SearchScreenState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    
    // Search history (in a real app, this would be persisted)
    private val searchHistory = mutableListOf<String>()
    
    // Popular searches and suggestions
    private val popularSearches = listOf(
        "Stranger Things", "Breaking Bad", "The Mandalorian", "Game of Thrones",
        "Marvel", "Star Wars", "Action Movies", "Comedy Shows", "Anime",
        "Documentary", "Horror Movies", "Sci-Fi Series"
    )

    init {
        // Initialize with recent searches
        _uiState.value = _uiState.value.copy(
            recentSearches = searchHistory.take(5)
        )
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query, error = null)
        searchJob?.cancel()

        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                searchResults = emptyList(),
                isLoading = false,
                relevantSuggestions = searchHistory.take(5)
            )
            return
        }

        // Update suggestions based on query
        updateSuggestions(query)

        // Debounced search
        searchJob = viewModelScope.launch {
            delay(300L) // 300ms debounce
            performSearch(query)
        }
    }

    fun performSearchNow() {
        val query = _uiState.value.searchQuery
        if (query.isNotBlank()) {
            searchJob?.cancel()
            performSearch(query)
        }
    }

    private fun updateSuggestions(query: String) {
        val suggestions = mutableListOf<String>()
        
        // Add matching search history
        suggestions.addAll(
            searchHistory.filter { 
                it.contains(query, ignoreCase = true) && it != query 
            }.take(3)
        )
        
        // Add matching popular searches
        suggestions.addAll(
            popularSearches.filter { 
                it.contains(query, ignoreCase = true) && 
                it != query && 
                !suggestions.contains(it) 
            }.take(5 - suggestions.size)
        )
        
        _uiState.value = _uiState.value.copy(relevantSuggestions = suggestions)
    }

    private fun performSearch(query: String) {
        if (query.isBlank()) return
        
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        
        viewModelScope.launch {
            try {
                // Add to search history
                if (!searchHistory.contains(query)) {
                    searchHistory.add(0, query)
                    if (searchHistory.size > 10) {
                        searchHistory.removeLast()
                    }
                }
                
                // Simulate API call
                delay(800)
                
                // Generate mock results based on query
                val results = when {
                    query.equals("error", ignoreCase = true) -> {
                        throw Exception("Network error occurred")
                    }
                    query.length < 2 -> emptyList()
                    else -> generateMockResults(query)
                }
                
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    searchResults = results,
                    error = if (results.isEmpty() && query.length >= 2) 
                        "No results found for \"$query\"" 
                        else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred while searching"
                )
            }
        }
    }

    private fun generateMockResults(query: String): List<ContentItem> {
        val genres = listOf("Action", "Comedy", "Drama", "Thriller", "Sci-Fi", "Horror")
        val types = listOf("Movie", "Series", "Documentary")
        
        return (1..20).map { index ->
            val genre = genres.random()
            val type = types.random()
            ContentItem(
                id = "search_${query}_$index",
                title = "$query: $genre $type $index",
                posterUrl = "https://picsum.photos/200/300?random=$index"
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.value = SearchScreenState(
            recentSearches = searchHistory.take(5)
        )
    }

    fun removeFromHistory(query: String) {
        searchHistory.remove(query)
        _uiState.value = _uiState.value.copy(
            recentSearches = searchHistory.take(5)
        )
    }
}
