package com.lagradost.cloudstream3.ui.player

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.* // Already indirectly imported, but good for clarity
import androidx.compose.material3.* // Already imported
import androidx.compose.ui.Modifier // Already imported
import androidx.compose.ui.Alignment // Already imported
import androidx.compose.ui.graphics.Color // Already imported
import androidx.compose.ui.unit.dp // Already imported
import androidx.compose.ui.platform.LocalContext // Already imported
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
// import androidx.compose.ui.platform.LocalLifecycleOwner // Already imported
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
// import androidx.media3.ui.AspectRatioFrameLayout // AspectRatioFrameLayout is part of PlayerView
import androidx.media3.ui.PlayerView // Changed from StyledPlayerView
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.* // Wildcard import for Google Cast
import com.google.android.gms.cast.* // Wildcard import for Google Cast
import com.google.android.gms.cast.MediaInfo // Specific import if needed, covered by wildcard
import com.lagradost.cloudstream3.ui.ErrorStateView // Will need to ensure this is accessible or copied
// import com.lagradost.cloudstream3.utils.CastHelper // CastHelper is used by PlayerViewModel, not directly here after refactor
import java.util.concurrent.TimeUnit

// Copied from AppNavigation.kt and modified
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    playerViewModel: PlayerViewModel, // Modified: ViewModel is passed as a parameter
    onNavigateBack: () -> Unit,
    onEnterPiPMode: () -> Unit // Added lambda for PiP
) {
    val context = LocalContext.current
    var showSubtitleDialog by remember { mutableStateOf(false) }
    // CastHelper is initialized and used within the PlayerViewModel.
    // val castHelper = remember { CastHelper(context.applicationContext) } // Removed: ViewModel handles this

    val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()

    // ExoPlayer instance is now managed by the ViewModel and obtained from uiState or a getter if preferred
    val exoPlayer = remember(uiState.isCasting) {
        if (!uiState.isCasting) playerViewModel.getExoPlayerInstance() else null
    }

    DisposableEffect(exoPlayer, LocalLifecycleOwner.current) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val observer = LifecycleEventObserver { _, event ->
            if (!uiState.isCasting) { // Only manage ExoPlayer lifecycle if not casting
                when (event) {
                    Lifecycle.Event.ON_START -> exoPlayer?.play()
                    Lifecycle.Event.ON_STOP -> exoPlayer?.pause()
                    else -> {}
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // ViewModel should be responsible for releasing the player when it's no longer needed
            // playerViewModel.releasePlayer() // Example: if ViewModel exposes a release method
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = playerViewModel::toggleControlsVisibility
            )
    ) {
        if (uiState.isCasting) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CastConnected, contentDescription = "Casting", tint = Color.White, modifier = Modifier.size(100.dp))
                    Text(
                        text = "Casting to ${uiState.castDeviceName ?: "device"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        } else {
            exoPlayer?.let { player ->
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply { // Changed to PlayerView
                            this.player = player
                            this.useController = false // We use our custom Compose controls
                            setResizeMode(uiState.resizeMode) // Ensure this is part of uiState, used setResizeMode
                        }
                    },
                    update = { view ->
                        view.player = player
                        view.setResizeMode(uiState.resizeMode) // Ensure this is part of uiState, used setResizeMode
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Controls are hidden if in PiP mode OR if uiState.showControls is false
        AnimatedVisibility(
            visible = uiState.showControls && !uiState.isInPictureInPictureMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.background(Color.Black.copy(alpha = 0.4f))) {
                // Top Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(uiState.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1) // Ensure uiState.title exists
                    Row {
                        AndroidView(
                            factory = { ctx -> MediaRouteButton(ctx) },
                            // update = { button -> castHelper.setUpMediaRouteButton(context, button) }, // ViewModel should handle Cast SDK interactions
                            // For now, this might require the castHelper instance or a callback to ViewModel
                            // Simplification: If CastHelper is solely in ViewModel, this button might need a different setup
                            // or PlayerViewModel needs to provide a way to hook it up.
                            // Let's assume for now that the MediaRouteButton can be setup by the view model via an effect or similar.
                            // Or, PlayerViewmodel exposes castHelper for this specific purpose.
                            // For now, this line will cause an issue if castHelper is not available.
                            // The PlayerViewModel needs to expose `castHelper.setUpMediaRouteButton(context, button)` functionality.
                            // A possible way: playerViewModel.setupMediaRouteButton(button)
                            // Or, we make castHelper available here if it's simple enough.
                            // Given CastHelper was initialized in AppNavigation's PlayerScreen, and VM now takes it,
                            // VM should provide means to use it.
                            // Let's assume playerViewModel.setUpMediaRouteButton(context, button) exists or will be added to VM.
                            update = { playerViewModel.setUpCastButton(it) },
                            modifier = Modifier.size(48.dp)
                        )
                        IconButton(onClick = { showSubtitleDialog = true }) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                        }
                        // Add PiP Button only if supported (conditionally shown based on API level for actual PiP system feature)
                        // For this example, we assume it's always possible to attempt to enter PiP
                        // The actual check for Build.VERSION.SDK_INT >= Build.VERSION_CODES.O is in MainActivity
                        IconButton(onClick = onEnterPiPMode) {
                            Icon(Icons.Filled.PictureInPicture, contentDescription = "Picture-in-Picture", tint = Color.White)
                        }
                        IconButton(onClick = { /* TODO: show quality dialog */ Log.d("PlayerScreen", "Settings button clicked") }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                }

                // Middle Controls
                Row(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.seekTo(uiState.currentPositionMs - 10000) }) { // Ensure seekTo is public in VM
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                    IconButton(onClick = playerViewModel::togglePlayPause) { // Ensure togglePlayPause is public
                        Icon(
                            if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.seekTo(uiState.currentPositionMs + 30000) }) {
                        Icon(Icons.Filled.Forward30, contentDescription = "Forward 30s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }
                if(uiState.isBuffering && uiState.error.isNullOrBlank()) { // Ensure isBuffering and error are in uiState
                     CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                 }

                // Bottom Controls
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Slider(
                        value = uiState.currentPositionMs.toFloat(), // Ensure currentPositionMs is in uiState
                        onValueChange = { playerViewModel.seekTo(it.toLong()) },
                        valueRange = 0f..(uiState.durationMs.toFloat().coerceAtLeast(1f)), // Ensure durationMs is in uiState
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.Gray)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(uiState.currentPositionMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        Text(formatDuration(uiState.durationMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        uiState.error?.let { errorMsg -> // Ensure error is in uiState
             com.lagradost.cloudstream3.ui.ErrorStateView( // Assuming ErrorStateView is in this package or imported correctly
                 modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)),
                 errorMessage = errorMsg,
                 onRetry = playerViewModel::loadMedia // Ensure loadMedia is public
             )
        }

        if (showSubtitleDialog) {
            SubtitleSelectionDialog(
                availableSubtitles = uiState.availableSubtitles, // Ensure this is in uiState
                selectedSubtitleId = uiState.selectedSubtitleId, // Ensure this is in uiState
                onDismissRequest = { showSubtitleDialog = false },
                onSubtitleSelected = { subtitleId ->
                    playerViewModel.selectSubtitleTrack(subtitleId)
                    showSubtitleDialog = false
                }
            )
        }
    }
}

@Composable
fun SubtitleSelectionDialog(
    availableSubtitles: List<SubtitleTrack>, // Changed from SubtitleData to SubtitleTrack
    selectedSubtitleId: String?,
    onDismissRequest: () -> Unit,
    onSubtitleSelected: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Select Subtitle") },
        text = {
            LazyColumn {
                // "Off" option is now expected to be part of availableSubtitles from ViewModel with id="off"
                items(availableSubtitles) { subtitle ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSubtitleSelected(subtitle.id) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            // ViewModel uses "off" for the ID of the "Off" track.
                            // selectedSubtitleId can also be null if no subtitles were ever selected or available.
                            // The ViewModel's onTracksChanged seems to ensure "off" is present and selected if nothing else is.
                            selected = selectedSubtitleId == subtitle.id || (selectedSubtitleId == null && subtitle.id == "off"),
                            onClick = { onSubtitleSelected(subtitle.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(subtitle.language) // Changed from subtitle.name to subtitle.language
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}


// Copied from AppNavigation.kt
fun formatDuration(ms: Long): String {
    if (ms == C.TIME_UNSET || ms < 0) return "00:00"
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

// SubtitleData class is no longer assumed here as PlayerViewModel.SubtitleTrack is used.
