package com.lagradost.cloudstream3.ui.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream3.utils.VideoDownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DownloadItem(
    val id: Int, // Assuming there's an ID for each download
    val name: String,
    val progress: Long,
    val total: Long,
    val status: VideoDownloadManager.DownloadStatus
)

class DownloadViewModel : ViewModel() {

    private val _downloadItems = MutableStateFlow<List<DownloadItem>>(emptyList())
    val downloadItems: StateFlow<List<DownloadItem>> = _downloadItems.asStateFlow()

    // We might not need separate progress and status flows if DownloadItem contains them
    // However, if there's global progress or status, they could be useful.
    // For now, let's assume progress and status are per item.

    private val progressCallback: (Pair<Int, VideoDownloadManager.DownloadProgress>) -> Unit = { (id, progressData) ->
        _downloadItems.value = _downloadItems.value.map { item ->
            if (item.id == id) {
                item.copy(progress = progressData.progress, total = progressData.total)
            } else {
                item
            }
        }
    }

    private val statusCallback: (Pair<Int, VideoDownloadManager.DownloadStatus>) -> Unit = { (id, status) ->
        _downloadItems.value = _downloadItems.value.map { item ->
            if (item.id == id) {
                item.copy(status = status)
            } else {
                item
            }
        }
        // Potentially refresh the whole list if a download is completed or removed
        if (status == VideoDownloadManager.DownloadStatus.IsDone || status == VideoDownloadManager.DownloadStatus.IsFailed || status == VideoDownloadManager.DownloadStatus.IsStopped) {
            loadInitialDownloads()
        }
    }

    init {
        loadInitialDownloads()
        VideoDownloadManager.downloadProgressEvent += progressCallback
        VideoDownloadManager.downloadStatusEvent += statusCallback
    }

    private fun loadInitialDownloads() {
        viewModelScope.launch {
            // This is a simplified representation. We need to map VideoDownloadManager's data to DownloadItem
            // Assuming getDownloadFileInfoAndUpdateSettings gives all necessary info or we combine it.
            val currentDownloads = VideoDownloadManager.getDownloadFileInfoAndUpdateSettings() // This might return List<VideoDownloadManager.DownloadEpisodeMetadata> or similar
            _downloadItems.value = currentDownloads.mapNotNull { fileInfo ->
                // We need to get the current status and progress for each fileInfo
                // VideoDownloadManager.downloadStatus seems to be a map of ID to Status.
                val status = VideoDownloadManager.downloadStatus[fileInfo.id] ?: VideoDownloadManager.DownloadStatus.IsStopped // Default if not found
                // Progress might need to be fetched or stored differently. For now, let's assume fileInfo has some progress info or default to 0
                // This part needs careful implementation based on how VideoDownloadManager provides initial progress for ongoing/paused downloads.
                // Let's assume for now that initial progress comes from `fileInfo` if available, or we look it up.
                // For simplicity, if not actively downloading, progress might be less relevant or considered 0 unless specifically stored.
                // This is a placeholder for actual progress retrieval logic.
                val progressData = VideoDownloadManager.downloadProgress[fileInfo.id]

                DownloadItem(
                    id = fileInfo.id,
                    name = fileInfo.name, // Assuming fileInfo has a name property
                    progress = progressData?.progress ?: 0L,
                    total = progressData?.total ?: 0L,
                    status = status
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        VideoDownloadManager.downloadProgressEvent -= progressCallback
        VideoDownloadManager.downloadStatusEvent -= statusCallback
    }

    fun pauseDownload(id: Int) {
        viewModelScope.launch {
            VideoDownloadManager.downloadEvent.invoke(Pair(id, VideoDownloadManager.DownloadActionType.Pause))
        }
    }

    fun resumeDownload(id: Int) {
        viewModelScope.launch {
            VideoDownloadManager.downloadEvent.invoke(Pair(id, VideoDownloadManager.DownloadActionType.Resume))
        }
    }

    fun stopDownload(id: Int) {
        viewModelScope.launch {
            VideoDownloadManager.downloadEvent.invoke(Pair(id, VideoDownloadManager.DownloadActionType.Stop))
        }
    }
}
