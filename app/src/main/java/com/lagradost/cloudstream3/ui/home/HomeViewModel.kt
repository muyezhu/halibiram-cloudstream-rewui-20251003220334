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
/**
 * Represents a single content item on the home screen.
 * @property id Unique identifier for the content item.
 * @property title The title of the content item.
 * @property posterUrl Optional URL for the content's poster image.
 */
data class ContentItem(
    val id: String,
    val title: String,
    val posterUrl: String? // Placeholder, ideally use a proper image loading library later
)

/**
 * Represents a list of content items grouped under a title on the home screen.
 * @property title The title of the list (e.g., "Trending Movies").
 * @property items A list of [ContentItem]s in this section.
 */
data class HomePageList(
    val title: String,
    val items: List<ContentItem>
)

/**
 * Represents the overall state of the home screen.
 * @property isLoading True if data is currently being loaded, false otherwise.
 * @property homeLists A list of [HomePageList]s to be displayed.
 * @property error An optional error message if data loading failed.
 */
data class HomeState(
    val isLoading: Boolean = true,
    val homeLists: MutableList<HomePageList> = mutableListOf(),
    val error: String? = null,
    val currentPage: Int = 1
)

/**
 * Represents the state of an action to play content in an external application.
 */
sealed class PlayInExternalAppState {
    /** Initial idle state. */
    object Idle : PlayInExternalAppState()
    /** State indicating successful initiation of external playback. */
    object Success : PlayInExternalAppState()
    /** State indicating an error occurred while trying to play in an external app.
     * @property message The error message.
     */
    data class Error(val message: String) : PlayInExternalAppState()
}

/**
 * Represents the state of an action to share content.
 */
sealed class ShareContentState {
    /** Initial idle state. */
    object Idle : ShareContentState()
    /** State indicating an error occurred while trying to share content.
     * @property message The error message.
     */
    data class Error(val message: String) : ShareContentState()
    // No explicit Success state needed as the system UI handles it.
}

/**
 * ViewModel responsible for managing the data and state for the Home screen.
 * It fetches home screen content and handles user interactions like refreshing,
 * playing content in external apps, copying links, and sharing content.
 * @param application The application instance.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(HomeState())
    /**
     * StateFlow emitting the current [HomeState], observed by the UI to update itself.
     */
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    private val _playInExternalAppState = MutableStateFlow<PlayInExternalAppState>(PlayInExternalAppState.Idle)
    /**
     * StateFlow emitting the current [PlayInExternalAppState], observed by the UI to show feedback.
     */
    val playInExternalAppState: StateFlow<PlayInExternalAppState> = _playInExternalAppState.asStateFlow()

    private val _copyLinkStatus = MutableStateFlow<Boolean>(false)
    /**
     * StateFlow emitting true if a link was successfully copied to the clipboard, false otherwise or when reset.
     */
    val copyLinkStatus: StateFlow<Boolean> = _copyLinkStatus.asStateFlow()

    private val _shareContentState = MutableStateFlow<ShareContentState>(ShareContentState.Idle)
    /**
     * StateFlow emitting the current [ShareContentState], observed by the UI to show feedback on sharing attempts.
     */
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

    /**
     * Refreshes the home screen data by setting the UI state to loading and then
     * triggering a reload of the home screen content.
     */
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

    /**
     * Attempts to play the given content URI string in an external video player application.
     * Updates [playInExternalAppState] to reflect the outcome (Success or Error).
     * @param contentUriString The URI string of the content to be played.
     */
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

    /**
     * Resets the [playInExternalAppState] to [PlayInExternalAppState.Idle].
     * Should be called by the UI after observing a Success or Error state to allow for new actions.
     */
    fun resetPlayInExternalAppState() {
        _playInExternalAppState.value = PlayInExternalAppState.Idle
    }

    /**
     * Copies the given link to the system clipboard.
     * Updates [copyLinkStatus] to true on success, false on failure.
     * @param link The string link to be copied.
     */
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

    /**
     * Resets the [copyLinkStatus] to false.
     * Should be called by the UI after observing the status to allow for new copy actions.
     */
    fun resetCopyLinkStatus() {
        _copyLinkStatus.value = false
    }

    /**
     * Initiates a system share intent to share the provided link.
     * Updates [shareContentState] to reflect errors if any occur.
     * @param link The string link to be shared.
     */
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

    /**
     * Resets the [shareContentState] to [ShareContentState.Idle].
     * Should be called by the UI after observing an Error state to allow for new share actions.
     */
    fun resetShareContentState() {
        _shareContentState.value = ShareContentState.Idle
    }
}
