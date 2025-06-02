package com.example.myapplication.ui.player

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class DownloadedPlayerViewModel : ViewModel() {
    // TODO: Add ViewModel logic if needed for more complex state
}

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

    LaunchedEffect(videoUri) {
        val mediaItem = MediaItem.fromUri(videoUri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true // Start playback automatically
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    VideoPlayer(
        exoPlayer = exoPlayer,
        modifier = Modifier.fillMaxSize()
    )
}
