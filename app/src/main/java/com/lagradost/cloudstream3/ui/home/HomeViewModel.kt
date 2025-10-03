package com.lagradost.cloudstream3.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Placeholder data structures
data class ContentItem(
    val id: String,
    val title: String,
    val posterUrl: String // Placeholder, ideally use a proper image loading library later
)

data class HomePageList(
    val title: String,
    val items: List<ContentItem>
)

data class HomeState(
    val isLoading: Boolean = true,
    val homeLists: List<HomePageList> = emptyList(),
    val error: String? = null
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    init {
        loadHomeScreenData(false) // Initial load
    }

    private fun loadHomeScreenData(isRefreshing: Boolean) {
        // Don't set isLoading to true if we are already loading, unless it's a refresh.
        if (_uiState.value.isLoading && !isRefreshing) return

        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        viewModelScope.launch {
            // Simulate network delay
            kotlinx.coroutines.delay(1500)

            // Simulate a random error
            if (isRefreshing && Math.random() > 0.7) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to refresh data. Please try again."
                )
            } else {
                // Generate new "randomized" data on each load/refresh
                val refreshCount = (0..100).random()
                val placeholderLists = listOf(
                    HomePageList(
                        "Trending Movies",
                        (1..10).map { ContentItem("movie$it", "Movie Title $it (v$refreshCount)", "https://picsum.photos/seed/${it}m/300/500") }
                    ),
                    HomePageList(
                        "Popular TV Shows",
                        (1..10).map { ContentItem("tv$it", "TV Show Title $it (v$refreshCount)", "https://picsum.photos/seed/${it}t/300/500") }
                    ),
                    HomePageList(
                        "Continue Watching",
                        (1..3).map { ContentItem("continue$it", "Continued Show $it (v$refreshCount)", "https://picsum.photos/seed/${it}c/300/500") }
                    )
                )
                _uiState.value = HomeState(isLoading = false, homeLists = placeholderLists)
            }
        }
    }

    fun refresh() {
        loadHomeScreenData(true) // This is a refresh action
    }
}
