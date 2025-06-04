package com.lagradost.cloudstream3.ui.download

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
// Specific Material3 imports are covered by wildcard below
// Specific runtime imports are covered by wildcard below
import androidx.compose.foundation.layout.* // Wildcard for foundation layout
import androidx.compose.material3.* // Wildcard for Material3
import androidx.compose.runtime.* // Wildcard for runtime
import androidx.compose.ui.Alignment
// Specific layout imports (Column, Row, Spacer, etc.) are covered by wildcard above
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.utils.VideoDownloadManager

@Composable
fun DownloadScreen(viewModel: DownloadViewModel = viewModel()) {
    val downloadItems by viewModel.downloadItems.collectAsStateWithLifecycle()

    if (downloadItems.isEmpty()) {
        Text(text = "No downloads yet.", modifier = Modifier.padding(16.dp))
        return
    }

    LazyColumn(modifier = Modifier.padding(16.dp)) {
        items(downloadItems, key = { it.id }) { item -> // Added key for better performance
            DownloadListItem(item = item, viewModel = viewModel)
        }
    }
}

@Composable
fun DownloadListItem(item: DownloadItem, viewModel: DownloadViewModel) { // Pass ViewModel
    Column(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp)
    ) {
        Text(text = item.name, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatBytes(item.progress) + " / " + formatBytes(item.total),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Status: ${item.status.javaClass.simpleName.replaceFirstChar { it.uppercase() }}", // More readable status
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (item.status == VideoDownloadManager.DownloadStatus.IsDownloading || item.status == VideoDownloadManager.DownloadStatus.IsPaused) {
            if (item.total > 0) { // Avoid division by zero and show progress only if total is known
                LinearProgressIndicator(
                    progress = item.progress.toFloat() / item.total.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        // Action Buttons
        Row(modifier = Modifier.padding(top = 8.dp)) {
            if (item.status == VideoDownloadManager.DownloadStatus.IsDownloading) {
                Button(onClick = { viewModel.pauseDownload(item.id) }) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause")
                    Spacer(Modifier.width(4.dp))
                    Text("Pause")
                }
            }
            if (item.status == VideoDownloadManager.DownloadStatus.IsPaused) {
                Button(onClick = { viewModel.resumeDownload(item.id) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Resume")
                    Spacer(Modifier.width(4.dp))
                    Text("Resume")
                }
            }
            // Show stop button if it's downloading, paused, or even in error to allow removal
            if (item.status == VideoDownloadManager.DownloadStatus.IsDownloading ||
                item.status == VideoDownloadManager.DownloadStatus.IsPaused ||
                item.status == VideoDownloadManager.DownloadStatus.IsFailed) {
                Spacer(Modifier.width(8.dp))
                Button(onClick = { viewModel.stopDownload(item.id) }) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop")
                    Spacer(Modifier.width(4.dp))
                    Text("Stop/Cancel")
                }
            }
        }
    }
}

// Helper function to format bytes into KB/MB/GB
fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> "%.2f GB".format(gb)
        mb >= 1 -> "%.2f MB".format(mb)
        kb >= 1 -> "%.2f KB".format(kb)
        else -> "$bytes Bytes"
    }
}
