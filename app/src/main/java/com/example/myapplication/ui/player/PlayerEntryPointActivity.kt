package com.example.myapplication.ui.player

import android.app.PictureInPictureParams
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
// Assuming your theme is in this package. Adjust if necessary.
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme

class PlayerEntryPointActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val videoUri = when (intent?.action) {
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri
                }
            }
            else -> {
                intent?.data
            }
        }

        if (videoUri == null) {
            android.util.Log.e("PlayerEntryPoint", "No video URI found in intent: $intent")
            finish()
            return
        }

        setContent {
            // IMPORTANT: Replace CloudstreamTheme with your actual app theme if different
            CloudstreamTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    DownloadedPlayerScreen(videoUri = videoUri)
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Get the source rect hint from the PlayerView (if available and needed)
            // This example uses a fixed aspect ratio.
            // For a dynamic aspect ratio based on video, you'd get it from ExoPlayer's video format.
            val aspectRatio = Rational(16, 9)
            val pipParams = PictureInPictureParams.Builder()
                .setAspectRatio(aspectRatio)
                // .setSourceRectHint(sourceRectHint) // Optional: For smooth transition
                .build()
            enterPictureInPictureMode(pipParams)
        }
    }

    // It's good practice to update PiP params if the video size changes or on configuration changes.
    // For this example, we'll keep it simple.
    // override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) { ... }
}
