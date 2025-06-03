package com.example.myapplication.ui.player

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DownloadedPlayerViewModel : ViewModel() {
    // TODO: Add ViewModel logic if needed for more complex state

    private val _playbackPosition = MutableStateFlow(0L)
    val playbackPosition: StateFlow<Long> = _playbackPosition

    fun updatePlaybackPosition(position: Long) {
        _playbackPosition.value = position
    }
}
