package com.lagradost.cloudstream3.ui.player.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow // Added import for FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.lagradost.cloudstream3.ui.player.PlayerControlsState
import java.util.concurrent.TimeUnit

@Composable
fun PlayerControls(
    modifier: Modifier = Modifier,
    state: PlayerControlsState,
    onPlayPauseToggle: () -> Unit,
    onSeek: (Long) -> Unit,
    onFullscreenToggle: () -> Unit,
    onOpenSubtitleSelection: () -> Unit,
    onOpenQualitySelection: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    // TODO: Add parameters for title, episode title if needed directly here
) {
    // Helper function to format time from milliseconds to HH:MM:SS or MM:SS
    fun formatMinSec(ms: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(ms)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
        return if (hours > 0) {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    val controlColor = MaterialTheme.colorScheme.onSurface
    // Use a slightly darker background for controls for better contrast against video content
    val controlsBackground = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f).compositeOver(MaterialTheme.colorScheme.background)


    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(controlsBackground) // Use theme-aware semi-transparent background
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Row: Title / Episode Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.title + (state.episodeTitle?.let { " - $it" } ?: ""),
                style = MaterialTheme.typography.titleMedium,
                color = controlColor, // Use theme color
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Middle Row: Seekbar and Time
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMinSec(state.currentPositionMs),
                color = controlColor, // Use theme color
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(end = 8.dp)
            )
            Slider(
                value = state.currentPositionMs.toFloat(),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..(state.durationMs.toFloat().coerceAtLeast(0f)),
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = controlColor, // Use theme color
                    activeTrackColor = controlColor, // Use theme color
                    inactiveTrackColor = controlColor.copy(alpha = 0.3f) // Use theme color with alpha
                )
            )
            Text(
                text = formatMinSec(state.durationMs),
                color = controlColor, // Use theme color
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Row: Controls (Play/Pause, Fullscreen, Subtitles, Quality)
        FlowRow( // Changed Row to FlowRow
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play/Pause Button
            IconButton(onClick = onPlayPauseToggle) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = controlColor, // Use theme color
                    modifier = Modifier.size(40.dp)
                )
            }

            // Mute Toggle Button
            IconButton(onClick = onToggleMute) {
                val volumeIcon = when {
                    state.isMuted || state.currentVolume == 0f -> Icons.Filled.VolumeOff
                    state.currentVolume < 0.5f -> Icons.Filled.VolumeDown
                    else -> Icons.Filled.VolumeUp
                }
                Icon(
                    imageVector = volumeIcon,
                    contentDescription = "Toggle Mute",
                    tint = controlColor // Use theme color
                )
            }

            // Volume Slider
            Slider(
                value = state.currentVolume,
                onValueChange = { onVolumeChange(it) },
                valueRange = 0f..1f,
                modifier = Modifier
                    .weight(1f, fill = false) // Allow flexible width but don't force fill
                    .widthIn(min = 80.dp) // Ensure a minimum usable width
                    .padding(horizontal = 8.dp),
                colors = SliderDefaults.colors(
                    thumbColor = controlColor, // Use theme color
                    activeTrackColor = controlColor, // Use theme color
                    inactiveTrackColor = controlColor.copy(alpha = 0.3f) // Use theme color with alpha
                )
            )

            // Subtitle Selection Button
            IconButton(onClick = onOpenSubtitleSelection) {
                Icon(
                    imageVector = Icons.Filled.Subtitles,
                    contentDescription = "Subtitles",
                    tint = controlColor // Use theme color
                )
            }

            // Quality Selection Button (using Settings icon as a placeholder)
            IconButton(onClick = onOpenQualitySelection) {
                Icon(
                    imageVector = Icons.Filled.Settings, // Placeholder, consider a more specific icon
                    contentDescription = "Video Quality",
                    tint = controlColor // Use theme color
                )
            }

            // Fullscreen Toggle Button
            IconButton(onClick = onFullscreenToggle) {
                Icon(
                    imageVector = if (state.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = if (state.isFullscreen) "Exit Fullscreen" else "Enter Fullscreen",
                    tint = controlColor // Use theme color
                )
            }
        }
    }
}
