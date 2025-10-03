package com.lagradost.cloudstream3.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.data.repository.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Placeholder data structures
open class ContentItem(
    open val id: String,
    open val title: String,
    open val posterUrl: String // Placeholder, ideally use a proper image loading library later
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
    private val repository = ContentRepository()
    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    init {
        loadHomeScreenData()
    }

    private fun loadHomeScreenData() {
        viewModelScope.launch {
            _uiState.value = HomeState(isLoading = true)
            
            repository.getHomeContent()
                .onSuccess { homeLists ->
                    _uiState.value = HomeState(
                        isLoading = false,
                        homeLists = homeLists,
                        error = null
                    )
                }
                .onFailure { exception ->
                    _uiState.value = HomeState(
                        isLoading = false,
                        error = exception.message ?: "Failed to load content"
                    )
                }
        }
    }

    fun refresh() {
        if (!_uiState.value.isLoading) {
            loadHomeScreenData()
        }
    }
}
