package com.lagradost.cloudstream3.ui.details

import android.util.Log
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
// import androidx.lifecycle.ViewModel // Replaced by AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.ui.home.ContentItem // Reusing for simplicity
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.utils.DataStoreHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Episode(
    val id: String,
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String?,
    val description: String?,
    val posterUrl: String? // Optional episode-specific poster
)

data class Season(
    val seasonNumber: Int,
    val episodes: List<Episode>
)

// Simplified details model
data class ContentDetails(
    val item: ContentItem, // Basic info
    val summary: String,
    val genres: List<String>,
    val year: Int?,
    val seasons: List<Season>?, // Null if it's a movie
    val recommendations: List<ContentItem>? // Optional
)

data class DetailsScreenState(
    val isLoading: Boolean = true,
    val details: ContentDetails? = null,
    val selectedSeasonNumber: Int = 1,
    val error: String? = null,
    val isWatchlisted: Boolean = false // New state for watchlist
)

class DetailsViewModel(
    application: Application, // Added application
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) { // Changed to AndroidViewModel
    private val _uiState = MutableStateFlow(DetailsScreenState())
    val uiState: StateFlow<DetailsScreenState> = _uiState.asStateFlow()

    private val _watchlistMessage = MutableStateFlow<String?>(null)
    val watchlistMessage: StateFlow<String?> = _watchlistMessage.asStateFlow()

    private val itemId: String = savedStateHandle.get<String>("itemId") ?: "unknown"

    init {
        loadContentDetails(itemId)
        // Load initial watchlist state
        val initialWatchStatus = DataStoreHelper.getResultWatchState(itemId.hashCode())
        _uiState.update { it.copy(isWatchlisted = initialWatchStatus == WatchType.PLAN_TO_WATCH) }
    }

    private fun loadContentDetails(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000) // Simulate network

            if (id == "unknown" || id.contains("error")) {
                _uiState.update { it.copy(isLoading = false, error = "Failed to load details for ID: $id") }
            } else {
                val isTvShow = id.startsWith("tv") || id.startsWith("continue") || id.startsWith("searchResult") && (id.hashCode() % 2 == 0) // Mock TV show
                val seasonsData = if (isTvShow) {
                    (1..3).map { seasonNum ->
                        Season(
                            seasonNumber = seasonNum,
                            episodes = (1..10).map { epNum ->
                                Episode(
                                    id = "s${seasonNum}e$epNum",
                                    episodeNumber = epNum,
                                    seasonNumber = seasonNum,
                                    title = "Episode $epNum Title",
                                    description = "This is a short description for S${seasonNum}E$epNum.",
                                    posterUrl = "https://example.com/episode_poster.jpg"
                                )
                            }
                        )
                    }
                } else null

                val details = ContentDetails(
                    item = ContentItem(id, "Detailed Title for $id", "https://example.com/detailed_poster.jpg"),
                    summary = "This is a detailed summary for item $id. It could be a movie or a TV show, with lots of interesting plot points and character development.",
                    genres = listOf("Action", "Adventure", if(isTvShow) "Sci-Fi Series" else "Sci-Fi Movie"),
                    year = 2023,
                    seasons = seasonsData,
                    recommendations = (1..5).map { ContentItem("rec$it", "Recommended Item $it", "https://example.com/rec_poster.jpg") }
                )
                _uiState.update { it.copy(isLoading = false, details = details, selectedSeasonNumber = seasonsData?.firstOrNull()?.seasonNumber ?: 1) }
            }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        _uiState.update { it.copy(selectedSeasonNumber = seasonNumber) }
    }

    // playEpisode and playFirstEpisode are removed as navigation is handled by DetailsScreen via callbacks.
    // ViewModel's role would be to provide necessary data for navigation (e.g., first episode ID)
    // or update state upon playback events, which is not the focus of this refactor.

    fun toggleWatchlist() {
        val currentIsWatchlisted = _uiState.value.isWatchlisted
        val newWatchType = if (currentIsWatchlisted) WatchType.NONE else WatchType.PLAN_TO_WATCH

        // Use itemId.hashCode() as a placeholder for Int ID.
        // Ideally, DataStoreHelper would support String IDs or have a proper mapping.
        DataStoreHelper.setResultWatchState(itemId.hashCode(), newWatchType.internalId)

        _uiState.update { it.copy(isWatchlisted = !currentIsWatchlisted) }

        _watchlistMessage.value = if (!currentIsWatchlisted) {
            "Added to Watchlist" // TODO: Use stringResource
        } else {
            "Removed from Watchlist" // TODO: Use stringResource
        }
        Log.d("DetailsViewModel", "Toggled watchlist. New status: ${!currentIsWatchlisted} for item: $itemId. Set WatchType to ${newWatchType.name}")
    }

    fun clearWatchlistMessage() {
        _watchlistMessage.value = null
    }

    fun refresh() {
        loadContentDetails(itemId)
    }
}
