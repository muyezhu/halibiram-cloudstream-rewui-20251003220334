package com.lagradost.cloudstream3.ui.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.utils.DataStore
import com.lagradost.cloudstream3.utils.VideoDownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Data class to represent a downloaded item in the UI,
// potentially combining DownloadedFileInfo with other useful data if needed later.
data class UiDownloadItem(
    val fileInfo: VideoDownloadManager.DownloadedFileInfo,
    val id: Int // The ID used as the key in DataStore
)

data class DownloadsUiState(
    val isLoading: Boolean = true,
    val downloads: List<UiDownloadItem> = emptyList()
)

class DownloadsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        loadDownloadedItems()
    }

    fun loadDownloadedItems() {
        viewModelScope.launch {
            _uiState.value = DownloadsUiState(isLoading = true)
            try {
                val context = AcraApplication.context ?: return@launch
                val downloadIds = DataStore.getKeys(context, VideoDownloadManager.KEY_DOWNLOAD_INFO)

                val downloadedItems = mutableListOf<UiDownloadItem>()
                downloadIds.forEach { idStr ->
                    try {
                        val id = idStr.toInt()
                        val fileInfo = DataStore.getKey<VideoDownloadManager.DownloadedFileInfo>(
                            context,
                            VideoDownloadManager.KEY_DOWNLOAD_INFO,
                            idStr
                        )
                        fileInfo?.let {
                            downloadedItems.add(UiDownloadItem(it, id))
                        }
                    } catch (e: NumberFormatException) {
                        // Handle cases where a key might not be a valid integer ID
                        // This shouldn't happen if keys are managed properly
                        println("Invalid download ID format: $idStr")
                    }
                }
                _uiState.value = DownloadsUiState(isLoading = false, downloads = downloadedItems.sortedByDescending { it.fileInfo.displayName })
            } catch (e: Exception) {
                // Handle potential errors during DataStore access
                _uiState.value = DownloadsUiState(isLoading = false, downloads = emptyList())
                println("Error loading downloaded items: ${e.message}")
            }
        }
    }
}
