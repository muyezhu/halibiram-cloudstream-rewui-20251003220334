package com.lagradost.cloudstream3.ui.home

import android.app.Application
import io.ktor.client.*
import io.ktor.client.request.*
import org.jsoup.Jsoup
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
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
    val posterUrl: String? // Placeholder, ideally use a proper image loading library later
)

data class HomePageList(
    val title: String,
    val items: List<ContentItem>
)

data class HomeState(
    val isLoading: Boolean = true,
    val homeLists: MutableList<HomePageList> = mutableListOf(),
    val error: String? = null,
    val currentPage: Int = 1
)

// Sealed class for the external play action state
sealed class PlayInExternalAppState {
    object Idle : PlayInExternalAppState()
    object Success : PlayInExternalAppState()
    data class Error(val message: String) : PlayInExternalAppState()
}

// Sealed class for the share content action state
sealed class ShareContentState {
    object Idle : ShareContentState()
    data class Error(val message: String) : ShareContentState()
    // No explicit Success state needed as the system UI handles it.
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    private val _playInExternalAppState = MutableStateFlow<PlayInExternalAppState>(PlayInExternalAppState.Idle)
    val playInExternalAppState: StateFlow<PlayInExternalAppState> = _playInExternalAppState.asStateFlow()

    private val _copyLinkStatus = MutableStateFlow<Boolean>(false)
    val copyLinkStatus: StateFlow<Boolean> = _copyLinkStatus.asStateFlow()

    private val _shareContentState = MutableStateFlow<ShareContentState>(ShareContentState.Idle)
    val shareContentState: StateFlow<ShareContentState> = _shareContentState.asStateFlow()

    init {
        loadHomeScreenData(1) // Load initial page
    }

    private fun loadHomeScreenData(page: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            // Simulate network delay
            kotlinx.coroutines.delay(1000)

            // Placeholder data - In a real scenario, page parameter would be used to fetch specific page data
            val newItems = listOf(
                HomePageList(
                    "Page $page - Trending Movies",
                    (1..5).map { ContentItem("movie_p${page}_$it", "Movie Title $it (Page $page)", "https://example.com/poster.jpg") }
                ),
                HomePageList(
                    "Page $page - Popular TV Shows",
                    (1..5).map { ContentItem("tv_p${page}_$it", "TV Show Title $it (Page $page)", "https://example.com/poster.jpg") }
                )
            )

            val currentLists = _uiState.value.homeLists
            currentLists.addAll(newItems)

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                homeLists = currentLists,
                currentPage = page
            )
        }
    }

    fun refresh() {
        _uiState.value = HomeState(isLoading = true, currentPage = 1) // Reset to page 1 on refresh
        loadHomeScreenData(1)
    }

    fun loadMoreItems() {
        val nextPage = _uiState.value.currentPage + 1
        // Optional: Add a check to prevent loading if already loading or max page reached
        // if (_uiState.value.isLoading) return
        loadHomeScreenData(nextPage)
    }

    fun playInExternalApp(contentUriString: String) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val contentUri = Uri.parse(contentUriString)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, "video/*") // Adjust mime type if necessary
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                _playInExternalAppState.value = PlayInExternalAppState.Success
            } catch (e: ActivityNotFoundException) {
                _playInExternalAppState.value = PlayInExternalAppState.Error("No external app found to play the video.")
            } catch (e: Exception) {
                // Generic error handling
                _playInExternalAppState.value = PlayInExternalAppState.Error("Failed to play video: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun resetPlayInExternalAppState() {
        _playInExternalAppState.value = PlayInExternalAppState.Idle
    }

    fun copyLinkToClipboard(link: String) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager // Safe cast
                if (clipboard != null) {
                    val clip = ClipData.newPlainText("Copied Link", link)
                    clipboard.setPrimaryClip(clip)
                    _copyLinkStatus.value = true
                } else {
                    // Failed to get clipboard manager
                    _copyLinkStatus.value = false
                    // Optionally log an error or set a specific error state
                }
            } catch (e: Exception) {
                // Handle potential exceptions, though clipboard operations are generally safe
                // For simplicity, we're not adding a specific error state for this,
                // but in a real app, you might want to.
                _copyLinkStatus.value = false // Indicate failure or do nothing
                // Log.e("HomeViewModel", "Failed to copy link", e)
            }
        }
    }

    fun resetCopyLinkStatus() {
        _copyLinkStatus.value = false
    }

    fun shareContentLink(link: String) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val sendIntent: Intent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, link)
                    type = "text/plain"
                }
                val shareIntent = Intent.createChooser(sendIntent, null)
                shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(shareIntent)
                // No explicit success state update here, as system handles UI.
                // Resetting to Idle in case user shares multiple times.
                _shareContentState.value = ShareContentState.Idle
            } catch (e: ActivityNotFoundException) {
                _shareContentState.value = ShareContentState.Error("No app found to share this content.")
            } catch (e: Exception) {
                // Generic error handling
                _shareContentState.value = ShareContentState.Error("Failed to share content: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun resetShareContentState() {
        _shareContentState.value = ShareContentState.Idle
    }
}
