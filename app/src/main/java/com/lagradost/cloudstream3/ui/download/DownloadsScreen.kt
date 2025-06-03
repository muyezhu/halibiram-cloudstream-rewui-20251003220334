package com.lagradost.cloudstream3.ui.download

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete // For a delete button later
import androidx.compose.material.icons.filled.Download // For EmptyStateView
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.EmptyStateView
import com.lagradost.cloudstream3.utils.VideoDownloadManager // For DownloadedFileInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Recommended for collecting flows

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloadsViewModel: DownloadsViewModel = viewModel(),
    onPlayItem: (UiDownloadItem) -> Unit // Callback to handle playback
) {
    val uiState by downloadsViewModel.uiState.collectAsStateWithLifecycle() // Using collectAsStateWithLifecycle
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.title_downloads)) })
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.downloads.isEmpty()) {
                EmptyStateView(
                    modifier = Modifier.align(Alignment.Center),
                    message = stringResource(R.string.no_downloads_message),
                    icon = Icons.Filled.Download
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.downloads, key = { it.id }) { item ->
                        DownloadItemCard(
                            uiDownloadItem = item,
                            onClick = { onPlayItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadItemCard(
    uiDownloadItem: UiDownloadItem,
    onClick: () -> Unit
    // onLongClick: () -> Unit, // For future delete/manage options
    // onDelete: () -> Unit // For future delete action
) {
    val fileInfo = uiDownloadItem.fileInfo
    // Attempting a slightly safer title extraction
    val title = fileInfo.displayName.substringBeforeLast('.').ifEmpty { fileInfo.displayName }
    val totalSizeMb = fileInfo.totalBytes / (1024 * 1024)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    // Using R.string for future localization
                    text = stringResource(R.string.download_item_size_mb, totalSizeMb),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            // IconButton(onClick = onDelete) {
            //     Icon(Icons.Filled.Delete, contentDescription = "Delete")
            // }
        }
    }
}
