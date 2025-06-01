package com.lagradost.cloudstream3.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters // Added for explicit builder usage
import androidx.media3.exoplayer.ExoPlayer
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus

import com.google.android.gms.cast.MediaMetadata // Added
import com.google.android.gms.cast.MediaInfo // Added
import com.google.android.gms.cast.MediaLoadRequestData // Added
// Removed: com.google.android.gms.cast.framework.CastContext
// Removed: com.google.android.gms.cast.framework.CastSession
// Removed: com.google.android.gms.cast.framework.SessionManagerListener
// Removed: com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.lagradost.cloudstream3.utils.CastHelper // Added
import androidx.media3.ui.AspectRatioFrameLayout // Added for resizeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn // Added
import kotlinx.coroutines.flow.onEach // Added
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SubtitleTrack(val id: String, val language: String, val url: String, val mimeType: String)
data class QualityTrack(val id: String, val label: String, val bitrate: Int?) // Bitrate optional

data class PlayerControlsState(
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 60000L, // Default to 1 minute
    val availableSubtitles: List<SubtitleTrack> = emptyList(),
    val selectedSubtitleTrackId: String? = null,
    val availableQualities: List<QualityTrack> = emptyList(),
    val selectedQualityTrackId: String? = null,
    val title: String = "Loading...",
    val episodeTitle: String? = null, // For TV shows
    val isBuffering: Boolean = true,
    // val showControls: Boolean = true, // Duplicate removed
    // val error: String? = null, // Duplicate removed
    val isCasting: Boolean = false, // Added
    val castDeviceName: String? = null, // Added
    val showControls: Boolean = true, // Player controls visibility - Kept this one
    val error: String? = null, // Kept this one
    val isFullscreen: Boolean = false, // State for fullscreen mode
    val resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT, // Added resizeMode
    val currentVolume: Float = 1.0f,
    val isMuted: Boolean = false,
)

class PlayerViewModel(
    application: Application, // Still needed for ExoPlayer context
    savedStateHandle: SavedStateHandle,
    private val castHelper: CastHelper // Changed from castContext
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(PlayerControlsState())
    val uiState: StateFlow<PlayerControlsState> = _uiState.asStateFlow()

    private var volumeBeforeMute: Float = 0.5f // Stores the volume level before mute was engaged

    // _isCasting will be updated by observeCastStatus
    private val _isCasting = MutableStateFlow(false)
    val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    // Removed: castSession: CastSession?
    // Removed: remoteMediaClient: RemoteMediaClient?
    // Removed: sessionManagerListener: SessionManagerListener<CastSession>?
    // Old remoteMediaClientCallback is removed, new one is added later

    private val contentId: String? = savedStateHandle.get<String>("contentId")
    private val episodeId: String? = savedStateHandle.get<String>("episodeId") // Optional

    private var playbackProgressJob: Job? = null
    private var hideControlsJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_isCasting.value) return // Ignore ExoPlayer updates when casting
            _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            if (isPlaying) {
                startPlaybackProgress()
                startControlsVisibilityTimer()
            } else {
                playbackProgressJob?.cancel()
                cancelControlsVisibilityTimer() // Keep controls visible when paused
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (_isCasting.value) return // Ignore ExoPlayer updates when casting
            _uiState.value = _uiState.value.copy(
                isBuffering = playbackState == Player.STATE_BUFFERING,
                // Consider other states like STATE_ENDED if needed
            )
            if (playbackState == Player.STATE_READY) {
                _uiState.value = _uiState.value.copy(durationMs = exoPlayer?.duration ?: 0L)
            }
        }

        override fun onVolumeChanged(volume: Float) {
            if (_isCasting.value) return // Ignore ExoPlayer updates when casting
            val newMutedState = volume == 0f
            if (!newMutedState && volume > 0f) {
                volumeBeforeMute = volume // Keep track of last active volume from player changes
            }
            _uiState.value = _uiState.value.copy(currentVolume = volume, isMuted = newMutedState)
        }

        override fun onPlayerError(error: PlaybackException) {
            if (_isCasting.value) return // Ignore ExoPlayer updates when casting
            _uiState.value = _uiState.value.copy(error = error.message ?: "Unknown player error")
        }

        override fun onTracksChanged(tracks: Tracks) {
            if (_isCasting.value) return // Ignore ExoPlayer updates when casting

            val newSubtitleTracks = mutableListOf<SubtitleTrack>()
            var currentSelectedSubtitleId: String? = null
            val newQualityTracks = mutableListOf<QualityTrack>()
            var currentSelectedQualityId: String? = null

            tracks.groups.forEach { trackGroupInfo ->
                val trackType = trackGroupInfo.type
                for (i in 0 until trackGroupInfo.length) {
                    val format = trackGroupInfo.getTrackFormat(i)
                    val trackId = format.id ?: "${trackGroupInfo.type}_${i}" // Fallback ID

                    if (trackType == C.TRACK_TYPE_TEXT) {
                        newSubtitleTracks.add(
                            SubtitleTrack(
                                id = trackId,
                                language = format.language ?: format.label ?: "Unknown", // Prioritize language code
                                url = "", // Not directly relevant for selection here
                                mimeType = format.sampleMimeType ?: ""
                            )
                        )
                        if (trackGroupInfo.isTrackSelected(i)) {
                            currentSelectedSubtitleId = trackId
                        }
                    } else if (trackType == C.TRACK_TYPE_VIDEO) {
                        newQualityTracks.add(
                            QualityTrack(
                                id = trackId,
                                label = format.label ?: "${format.height}p", // Use label or height
                                bitrate = format.bitrate
                            )
                        )
                        if (trackGroupInfo.isTrackSelected(i)) {
                            currentSelectedQualityId = trackId
                        }
                    }
                }
            }

            // Ensure "Off" option for subtitles
            if (newSubtitleTracks.isNotEmpty()) {
                 newSubtitleTracks.add(0, SubtitleTrack(id = "off", language = "Off", url = "", mimeType = ""))
                 if (currentSelectedSubtitleId == null && newSubtitleTracks.all { !it.id.startsWith("auto") }) { // If nothing is selected and no auto exists
                    currentSelectedSubtitleId = "off" // Default to "Off" if no subtitle is auto-selected
                 }
            }


            _uiState.value = _uiState.value.copy(
                availableSubtitles = newSubtitleTracks.distinctBy { it.id }, // Ensure distinct IDs
                selectedSubtitleTrackId = currentSelectedSubtitleId ?: _uiState.value.selectedSubtitleTrackId,
                availableQualities = newQualityTracks.distinctBy { it.id },
                selectedQualityTrackId = currentSelectedQualityId ?: _uiState.value.selectedQualityTrackId
            )
        }
    }

    init {
        observeCastStatus() // Added
        initializePlayer()
        // setupCastListener() // Removed
        loadMedia() // loadMedia will now check isCasting
        startControlsVisibilityTimer()
    }

    private fun observeCastStatus() {
        castHelper.castStatus
            .onEach { status ->
                val wasCasting = _isCasting.value
                _isCasting.value = status.isConnected
                _uiState.value = _uiState.value.copy(
                    isCasting = status.isConnected,
                    castDeviceName = status.deviceName
                )

                if (status.isConnected) {
                    if (!wasCasting) { // Started casting
                        exoPlayer?.pause()
                        playbackProgressJob?.cancel()
                        attachRemoteMediaClientListener() // Listen to playback changes on cast device
                        loadMedia() // Reload media for cast device
                    }
                } else {
                    if (wasCasting) { // Stopped casting
                        detachRemoteMediaClientListener()
                        // Reset local player state or prompt user to play locally
                        _uiState.value = _uiState.value.copy(isPlaying = false, isBuffering = false, currentPositionMs = 0L) // Reset position
                        // loadMedia() // Optionally reload for local playback immediately or let user decide
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private var remoteMediaClientCallback: com.google.android.gms.cast.framework.media.RemoteMediaClient.Callback? = null

    private fun attachRemoteMediaClientListener() {
        val remoteMediaClient = castHelper.getCastSession()?.remoteMediaClient ?: return
        if (remoteMediaClientCallback != null) { // Avoid double registration
            try { remoteMediaClient.unregisterCallback(remoteMediaClientCallback!!) } catch (e: Exception) { /* ignore */ }
        }
        remoteMediaClientCallback = object : com.google.android.gms.cast.framework.media.RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                val mediaStatus = remoteMediaClient.mediaStatus ?: return
                _uiState.value = _uiState.value.copy(
                    isPlaying = mediaStatus.playerState == MediaStatus.PLAYER_STATE_PLAYING,
                    currentPositionMs = mediaStatus.streamPosition,
                    durationMs = mediaStatus.mediaInfo?.streamDuration ?: _uiState.value.durationMs,
                    isBuffering = mediaStatus.playerState == MediaStatus.PLAYER_STATE_BUFFERING,
                    error = null
                )
                if (mediaStatus.playerState == MediaStatus.PLAYER_STATE_PLAYING) {
                    startControlsVisibilityTimer()
                } else {
                    cancelControlsVisibilityTimer()
                    forceShowControls()
                }
            }

            override fun onMediaError(mediaError: MediaError) {
                _uiState.value = _uiState.value.copy(
                    error = "Cast Error: ${mediaError.reason} - ${mediaError.detailedErrorCode}",
                    isPlaying = false,
                    isBuffering = false
                )
            }
        }
        remoteMediaClient.registerCallback(remoteMediaClientCallback!!)
        remoteMediaClient.requestStatus()
    }

    private fun detachRemoteMediaClientListener() {
        remoteMediaClientCallback?.let {
            try {
                castHelper.getCastSession()?.remoteMediaClient?.unregisterCallback(it)
            } catch (e: Exception) {
                // Log or handle exception if necessary, e.g., client already released
            }
        }
        remoteMediaClientCallback = null
    }


    private fun initializePlayer() {
        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(getApplication<Application>().applicationContext).build()
            exoPlayer?.addListener(playerListener)

            // Initialize volume based on persisted state
            val initialVolume = if (_uiState.value.isMuted) 0f else _uiState.value.currentVolume
            exoPlayer?.volume = initialVolume
            if (initialVolume > 0f) {
                volumeBeforeMute = initialVolume
            } else {
                // If initial state is muted or volume is 0, ensure volumeBeforeMute has a sensible default
                // _uiState.value.currentVolume could be 0 from previous session.
                // volumeBeforeMute default is 0.5f, which is fine.
                // If _uiState.value.currentVolume is > 0 but isMuted is true, then initialVolume is 0.
                // In this case, volumeBeforeMute should be _uiState.value.currentVolume.
                if (_uiState.value.currentVolume > 0f) {
                    volumeBeforeMute = _uiState.value.currentVolume
                }
            }
        }
    }

    fun getExoPlayerInstance(): ExoPlayer? = if (_isCasting.value) null else exoPlayer

    private fun loadMedia() {
        _uiState.value = _uiState.value.copy(
            isBuffering = true,
            title = "Loading content: ${contentId ?: "Unknown"}" + (episodeId?.let { " Ep: $it" } ?: ""),
            error = null
        )
        viewModelScope.launch {
            // This URL should ideally come from the loaded content, not hardcoded
            val currentVideoUrl = "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4" // TODO: Replace with actual source loading logic

            if (_isCasting.value) {
                exoPlayer?.stop()
                exoPlayer?.clearMediaItems()

                val castSession = castHelper.getCastSession()
                if (castSession == null || castSession.remoteMediaClient == null) {
                    _uiState.value = _uiState.value.copy(error = "Cast session not available.", isBuffering = false)
                    return@launch
                }

                val movieMetadata = com.google.android.gms.cast.MediaMetadata(com.google.android.gms.cast.MediaMetadata.MEDIA_TYPE_MOVIE)
                movieMetadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_TITLE, _uiState.value.title)
                _uiState.value.episodeTitle?.let { movieMetadata.putString(com.google.android.gms.cast.MediaMetadata.KEY_SUBTITLE, it) }
                // Consider adding poster image if available:
                // movieMetadata.addImage(com.google.android.gms.common.images.WebImage(android.net.Uri.parse("poster_url_here")))

                val mediaInfo = com.google.android.gms.cast.MediaInfo.Builder(currentVideoUrl)
                    .setStreamType(com.google.android.gms.cast.MediaInfo.STREAM_TYPE_BUFFERED)
                    .setContentType("videos/mp4") // Adjust content type as needed
                    .setMetadata(movieMetadata)
                    .build()

                val loadRequestData = com.google.android.gms.cast.MediaLoadRequestData.Builder()
                    .setMediaInfo(mediaInfo)
                    .setAutoplay(true)
                    .setCurrentTime(_uiState.value.currentPositionMs.takeIf { it > 0 && it < (_uiState.value.durationMs - 1000) } ?: 0L) // Resume if valid position
                    .build()

                castSession.remoteMediaClient!!.load(loadRequestData).setResultCallback { result ->
                    if (!result.status.isSuccess) {
                        _uiState.value = _uiState.value.copy(error = "Failed to load media on cast device: ${result.status.statusMessage}", isBuffering = false)
                    } else {
                         _uiState.value = _uiState.value.copy(isBuffering = false)
                    }
                }
            } else {
                // Local playback
                initializePlayer() // Ensure player is initialized
                _uiState.value = _uiState.value.copy(
                    title = contentId ?: "Video Title",
                    episodeTitle = episodeId?.let { epId -> "Episode $epId" },
                )
                val mediaItem = MediaItem.fromUri(currentVideoUrl)
                exoPlayer?.setMediaItem(mediaItem)
                exoPlayer?.prepare()
                exoPlayer?.playWhenReady = true // Auto-play
                if (_uiState.value.currentPositionMs > 0) {
                    exoPlayer?.seekTo(_uiState.value.currentPositionMs)
                }
            }
        }
    }


    fun togglePlayPause() {
        if (_isCasting.value) {
            castHelper.getCastSession()?.remoteMediaClient?.togglePlayback()
        } else if (exoPlayer != null) {
            if (exoPlayer!!.isPlaying) {
                exoPlayer!!.pause()
            } else {
                exoPlayer!!.play()
            }
            // Local player listener will update UI state.
             if (exoPlayer?.isPlaying == true) startControlsVisibilityTimer() else cancelControlsVisibilityTimer()
        }
    }

    fun seekTo(positionMs: Long) {
        val safePosition = positionMs.coerceAtLeast(0L)
        if (_isCasting.value) {
            castHelper.getCastSession()?.remoteMediaClient?.seek(MediaSeekOptions.Builder().setPosition(safePosition).build())
        } else if (exoPlayer != null) {
            exoPlayer!!.seekTo(safePosition.coerceIn(0, exoPlayer?.duration ?: Long.MAX_VALUE))
        }
        // For local, progress job or listener updates UI. For cast, onStatusUpdated will.
        _uiState.value = _uiState.value.copy(currentPositionMs = safePosition) // Update UI immediately for responsiveness
        if (!_uiState.value.isPlaying) { // If paused, show controls immediately after seek
            forceShowControls()
        }
        startControlsVisibilityTimer() // User interaction, so show controls
    }

    fun selectSubtitleTrack(trackId: String?) {
        if (_isCasting.value) return // Subtitle selection on cast device is handled differently (e.g., via Cast SDK UI components or custom messages)
        if (exoPlayer == null) return

        val textGroup = exoPlayer?.currentTracks?.groups?.find { it.type == C.TRACK_TYPE_TEXT }
        val currentTrackSelectionParameters = exoPlayer!!.trackSelectionParameters
        val newParametersBuilder = currentTrackSelectionParameters.buildUpon()


        if (textGroup == null) { // Should not happen if availableSubtitles is populated, but good for safety
            newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            newParametersBuilder.setTrackSelectionOverrides(TrackSelectionParameters.TrackSelectionOverrides.EMPTY) // Clear any existing text overrides
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off") // No text tracks
        } else if (trackId == null || trackId == "off") {
            newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            // Clear overrides for the text track group specifically
            val currentOverrides = currentTrackSelectionParameters.trackSelectionOverrides
            val newOverridesBuilder = currentOverrides.buildUpon().removeOverride(textGroup.mediaTrackGroup)
            newParametersBuilder.setTrackSelectionOverrides(newOverridesBuilder.build())
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off")
        } else {
            var selectedTrackIndex = -1
            for (i in 0 until textGroup.length) {
                val formatId = textGroup.getTrackFormat(i).id ?: "${textGroup.type}_${i}"
                if (formatId == trackId) {
                    selectedTrackIndex = i

        val parametersBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (trackId == null || trackId == "off") {
            parametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            // Optionally clear specific overrides if needed, though disabling type is usually enough
            textGroup.let { parametersBuilder.removeOverride(it.mediaTrackGroup) }
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off")
        } else {
            var trackIndexToSelect = -1
            for (i in 0 until textGroup.length) {
                val formatId = textGroup.getTrackFormat(i).id ?: "${textGroup.type}_${i}"
                if (formatId == trackId) {
                    trackIndexToSelect = i

                    break
                }
            }


            if (selectedTrackIndex != -1) {
                val foundOverride = TrackSelectionOverride(textGroup.mediaTrackGroup, selectedTrackIndex)
                val currentOverrides = currentTrackSelectionParameters.trackSelectionOverrides
                // It's common to clear other overrides of the same type when selecting a specific one
                val newOverridesBuilder = currentOverrides.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT) // Clear previous text selections
                    .addOverride(foundOverride)
                newParametersBuilder.setTrackSelectionOverrides(newOverridesBuilder.build())
                newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = trackId)
            } else {
                // Track ID not found, revert to current or log error
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = _uiState.value.selectedSubtitleTrackId)

            if (trackIndexToSelect != -1) {
                val override = TrackSelectionOverride(textGroup.mediaTrackGroup, trackIndexToSelect)
                // For subtitles, typically you add to existing overrides or replace if only one sub should be active
                // The existing logic was to add, which can be fine if multiple subtitle tracks of different types are supported by player
                // Or, if only one text track should be selected, clear other text overrides first.
                // For simplicity, let's assume we replace existing text overrides.
                val currentOverrides = exoPlayer.trackSelectionParameters.trackSelectionOverrides
                val newOverrides = currentOverrides.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT) // Clear other text track overrides
                    .addOverride(override)
                    .build()
                parametersBuilder.setTrackSelectionOverrides(newOverrides)
                parametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = trackId)
            } else {
                // Track ID not found
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = _uiState.value.selectedSubtitleTrackId) //Revert

            }
        }
        exoPlayer.trackSelectionParameters = parametersBuilder.build()
        startControlsVisibilityTimer()
    }

    fun selectVideoQuality(trackId: String?) {
        if (_isCasting.value) return
        if (exoPlayer == null) return


        val videoGroup = exoPlayer?.currentTracks?.groups?.find { it.type == C.TRACK_TYPE_VIDEO }
        val currentTrackSelectionParameters = exoPlayer!!.trackSelectionParameters
        val newParametersBuilder = currentTrackSelectionParameters.buildUpon()

        if (videoGroup == null) {
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null) // No video tracks found
            return
        }

        if (trackId == null) { // Auto or default
            // To select "auto" or default, typically you remove specific overrides for the video track group
            val currentOverrides = currentTrackSelectionParameters.trackSelectionOverrides
            val newOverridesBuilder = currentOverrides.buildUpon().removeOverride(videoGroup.mediaTrackGroup)
            newParametersBuilder.setTrackSelectionOverrides(newOverridesBuilder.build())
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null) // Represent 'auto' or 'default'

        val videoGroup = exoPlayer.currentTracks.groups.find { it.type == C.TRACK_TYPE_VIDEO }
        if (videoGroup == null) {
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null)
            return
        }

        val parametersBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        if (trackId == null) { // Auto or default
            // Clear overrides for the video track group to enable ABR or default track selection
            parametersBuilder.removeOverride(videoGroup.mediaTrackGroup)
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null)

        } else {
            var trackIndexToSelect = -1
            for (i in 0 until videoGroup.length) {
                val formatId = videoGroup.getTrackFormat(i).id ?: "${videoGroup.type}_${i}"
                if (formatId == trackId) {
                    trackIndexToSelect = i
                    break
                }
            }

            if (trackIndexToSelect != -1) {

                val foundOverride = TrackSelectionOverride(videoGroup.mediaTrackGroup, trackIndexToSelect)
                // For video, usually you clear other overrides of this type and add the new one.
                val newOverridesBuilder = TrackSelectionParameters.TrackSelectionOverrides.Builder()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO) // Clear other video overrides
                    .addOverride(foundOverride)
                newParametersBuilder.setTrackSelectionOverrides(newOverridesBuilder.build())
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = trackId)
            } else {
                // Track ID not found
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = _uiState.value.selectedQualityTrackId)

                val override = TrackSelectionOverride(videoGroup.mediaTrackGroup, trackIndexToSelect)
                // For video, you typically want to select only one track.
                // So, create new overrides with just this one.
                val newOverrides = TrackSelectionOverrides.Builder().addOverride(override).build()
                parametersBuilder.setTrackSelectionOverrides(newOverrides)
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = trackId)
            } else {
                // Track ID not found
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = _uiState.value.selectedQualityTrackId) //Revert

            }
        }
        exoPlayer.trackSelectionParameters = parametersBuilder.build()
        startControlsVisibilityTimer()
    }

    fun toggleControlsVisibility() {
        val newVisibility = !_uiState.value.showControls
        _uiState.value = _uiState.value.copy(showControls = newVisibility)
        if (newVisibility && _uiState.value.isPlaying) {
            startControlsVisibilityTimer()
        } else {
            cancelControlsVisibilityTimer()
        }
    }

    fun forceShowControls() {
        _uiState.value = _uiState.value.copy(showControls = true)
        if (_uiState.value.isPlaying) {
             startControlsVisibilityTimer()
        }
    }

    private fun startPlaybackProgress() {
        if (_isCasting.value) {
            playbackProgressJob?.cancel()
            return
        }
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying && !_isCasting.value) {
                delay(1000) // Update every second
                val currentPosition = exoPlayer?.currentPosition ?: _uiState.value.currentPositionMs
                _uiState.value = _uiState.value.copy(currentPositionMs = currentPosition)
                // ExoPlayer handles its own ended state, which playerListener will pick up.
            }
        }
    }

    private fun startControlsVisibilityTimer() {
        hideControlsJob?.cancel()
        hideControlsJob = viewModelScope.launch {
            delay(5000) // Hide controls after 5 seconds of inactivity
            if (_uiState.value.isPlaying || (_isCasting.value && _uiState.value.isPlaying)) { // Only hide if playing (local or cast)
                _uiState.value = _uiState.value.copy(showControls = false)
            }
        }
    }

    private fun cancelControlsVisibilityTimer() {
        hideControlsJob?.cancel()
    }

    // Placeholder for fullscreen logic
    fun toggleFullscreen() {
        val newFullscreenState = !_uiState.value.isFullscreen
        _uiState.value = _uiState.value.copy(isFullscreen = newFullscreenState)
        // Actual system UI changes for fullscreen would be handled by the Activity/Composable observing this
    }

    private fun releasePlayer() {
        exoPlayer?.removeListener(playerListener)
        exoPlayer?.release()
        exoPlayer = null
    }

    override fun onCleared() {
        super.onCleared()
        playbackProgressJob?.cancel()
        hideControlsJob?.cancel()
        releasePlayer() // Releases local ExoPlayer
        detachRemoteMediaClientListener() // Changed from unregisterRemoteMediaClientCallback
        castHelper.onCleared() // Added: Clean up CastHelper resources
        // Removed: sessionManagerListener and direct castContext interaction
        // remoteMediaClient and castSession are managed by CastHelper or not needed directly
    }

    fun setVolume(volume: Float) {
        if (_isCasting.value) {
            // TODO: Implement volume control for cast device if possible through CastHelper
            // For now, local ExoPlayer volume control is handled here.
            // Cast volume is typically controlled by physical device buttons or Google Home app.
            return
        }

        val clampedVolume = volume.coerceIn(0.0f, 1.0f)
        exoPlayer?.volume = clampedVolume
        // Listener onVolumeChanged will update the _uiState.
        // If volume is set to > 0, it implies unmuting.
        if (clampedVolume > 0f) {
            volumeBeforeMute = clampedVolume // Store this as the last known non-mute volume
        }
    }

    fun toggleMute() {
        if (_isCasting.value) {
            // TODO: Implement mute toggle for cast device if possible
            return
        }

        val currentVolume = exoPlayer?.volume ?: _uiState.value.currentVolume
        val isCurrentlyMuted = currentVolume == 0f // More reliable than _uiState.value.isMuted before listener update

        if (isCurrentlyMuted) { // Unmute
            // Restore to volumeBeforeMute, ensuring it's a non-zero value.
            val volumeToRestore = if (volumeBeforeMute > 0f) volumeBeforeMute else 0.5f
            exoPlayer?.volume = volumeToRestore
            // volumeBeforeMute remains the same, as it's the volume we restored to.
        } else { // Mute
            if (currentVolume > 0f) { // Store the current volume before muting
                volumeBeforeMute = currentVolume
            }
            exoPlayer?.volume = 0f
        }
        // Listener onVolumeChanged will update the _uiState.
    }
}
