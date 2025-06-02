package com.example.myapplication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Data classes (can be moved to a common file later)
data class ListItemData(val id: String, val title: String, val imageUrl: String = "") // Added imageUrl for future use
data class SectionData(val title: String, val items: List<ListItemData>, val id: String = title) // Added id for keying

class HomeViewModel : ViewModel() {

    private val _sections = MutableStateFlow<List<SectionData>>(emptyList())
    val sections: StateFlow<List<SectionData>> = _sections.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadSampleData(System.currentTimeMillis()) // Pass timestamp for variety
    }

    private fun loadSampleData(timestamp: Long) {
        val sampleSections = listOf(
            SectionData(
                title = "Featured Items",
                id = "featured_section",
                items = List(5) { ListItemData(id = "featured_${it + 1}", title = "Featured Item ${it + 1} (Refreshed ${timestamp % 100})", imageUrl = "https://example.com/image/featured_${it + 1}.jpg") }
            ),
            SectionData(
                title = "New Arrivals",
                id = "new_arrivals_section",
                items = List(4) { ListItemData(id = "new_${it + 1}", title = "New Item ${it + 1} (Refreshed ${timestamp % 100})", imageUrl = "https://example.com/image/new_${it + 1}.jpg") }
            ),
            SectionData(
                title = "Popular Picks",
                id = "popular_picks_section",
                items = List(3) { ListItemData(id = "popular_${it + 1}", title = "Popular ${it + 1} (Refreshed ${timestamp % 100})", imageUrl = "https://example.com/image/popular_${it + 1}.jpg") }
            )
        )
        _sections.value = sampleSections
    }

    fun refreshData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            delay(2000) // Simulate network delay
            loadSampleData(System.currentTimeMillis()) // Load new data
            _isRefreshing.value = false
        }
    }
}
