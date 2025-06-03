package com.example.myapplication.ui.player

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

// DownloadedPlayerViewModel.kt should already be created in the previous step
// class DownloadedPlayerViewModel : ViewModel() {
//     // TODO: Add ViewModel logic if needed for more complex state
//
//     private val _playbackPosition = MutableStateFlow(0L)
//     val playbackPosition: StateFlow<Long> = _playbackPosition
//
//     fun updatePlaybackPosition(position: Long) {
//         _playbackPosition.value = position
//     }
// }

@Composable
fun VideoPlayer(exoPlayer: ExoPlayer, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                player = exoPlayer
                // You can customize PlayerView attributes here if needed
                // e.g., controllerAutoShow = false, useController = true
            }
        },
        modifier = modifier.testTag("VideoPlayerAndroidView")
    )
}

@Composable
fun DownloadedPlayerScreen(
    videoUri: Uri,
    viewModel: DownloadedPlayerViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    val playbackPosition by viewModel.playbackPosition.collectAsState()

    LaunchedEffect(videoUri) {
        val mediaItem = MediaItem.fromUri(videoUri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true // Start playback automatically
    }

    // Listener to update playback position
    LaunchedEffect(exoPlayer) {
        while (true) {
            if (exoPlayer.isPlaying) {
                viewModel.updatePlaybackPosition(exoPlayer.currentPosition)
            }
            delay(1000) // Update every second
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        VideoPlayer(
            exoPlayer = exoPlayer,
            modifier = Modifier.weight(1f) // Player takes most of the space
        )
        Text(text = "Playback position: ${playbackPosition / 1000}s") // Display position in seconds
    }
}
