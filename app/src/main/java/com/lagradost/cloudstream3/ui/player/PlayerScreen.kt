package com.lagradost.cloudstream3.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
// import androidx.compose.ui.platform.LocalContext // Not directly used in this diff
// import androidx.compose.ui.platform.LocalLifecycleOwner // Not strictly needed due to ViewModel handling player release
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
// import androidx.lifecycle.Lifecycle // Not strictly needed
// import androidx.lifecycle.LifecycleEventObserver // Not strictly needed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.PlayerView
import com.lagradost.cloudstream3.ui.player.composables.PlayerControls
import com.lagradost.cloudstream3.ui.player.composables.TrackSelectionDialog
import com.lagradost.cloudstream3.ui.player.composables.DialogTrackItem

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isCasting by viewModel.isCasting.collectAsState()

    // Get the player instance from the ViewModel.
    // The ViewModel is responsible for initializing and releasing this player.
    val exoPlayerInstance = viewModel.getExoPlayerInstance()

    var showSubtitleSelectionDialog by remember { mutableStateOf(false) }
    var showQualitySelectionDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background) // Use theme background
                .clickable(onClick = { viewModel.toggleControlsVisibility() })
        ) {
            // Video player area
            if (!isCasting) { // Show local player only if not casting
                if (exoPlayerInstance != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayerInstance
                                useController = false // We use our custom Compose controls
                            }
                        },
                        update = { playerView ->
                            // Called when the view is recomposed.
                            // Ensures the player instance is correctly set if it were to change,
                            // though with the current ViewModel setup, it's the same instance.
                            playerView.player = exoPlayerInstance
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Player is null, show a loading state or black screen
                    Box(
                        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), // Use theme background
                        contentAlignment = Alignment.Center
                    ) {
                        // Optional: Show a specific loading indicator if desired,
                        // but uiState.isBuffering should cover most loading cases.
                        // CircularProgressIndicator()
                    }
                }
            } else { // isCasting == true
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Casting to device...",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground // Use theme color
                    )
                }
            }

            // Player Controls UI
            if (uiState.showControls && !isCasting) {
                PlayerControls(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    state = uiState,
                    onPlayPauseToggle = { viewModel.togglePlayPause() },
                    onSeek = { positionMs -> viewModel.seekTo(positionMs) },
                    onFullscreenToggle = { viewModel.toggleFullscreen() },
                    onOpenSubtitleSelection = { showSubtitleSelectionDialog = true },
                    onOpenQualitySelection = { showQualitySelectionDialog = true },
                    onVolumeChange = { viewModel.setVolume(it) },
                    onToggleMute = { viewModel.toggleMute() }
                )
            }

            // Buffering/Loading Indicator
            if (uiState.isBuffering) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            // Error Message Display
            uiState.error?.let { error ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f)) // Use theme color
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Error: $error",
                        color = MaterialTheme.colorScheme.error, // Use theme error color
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            // Subtitle Selection Dialog
            if (showSubtitleSelectionDialog) {
                TrackSelectionDialog(
                    title = "Select Subtitle",
                    items = uiState.availableSubtitles.map { DialogTrackItem(id = it.id, displayName = it.language) },
                    selectedItemId = uiState.selectedSubtitleTrackId,
                    onItemSelected = { trackId ->
                        viewModel.selectSubtitleTrack(trackId)
                        showSubtitleSelectionDialog = false
                    },
                    onDismissRequest = { showSubtitleSelectionDialog = false }
                )
            }

            // Quality Selection Dialog
            if (showQualitySelectionDialog) {
                TrackSelectionDialog(
                    title = "Select Quality",
                    items = uiState.availableQualities.map { DialogTrackItem(id = it.id, displayName = it.label) },
                    selectedItemId = uiState.selectedQualityTrackId,
                    onItemSelected = { trackId ->
                        viewModel.selectVideoQuality(trackId)
                        showQualitySelectionDialog = false
                    },
                    onDismissRequest = { showQualitySelectionDialog = false }
                )
            }
        }
    }
}
