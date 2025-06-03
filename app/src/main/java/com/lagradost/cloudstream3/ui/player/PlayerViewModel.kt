package com.lagradost.cloudstream3.ui.player

import android.util.Log // Ensure Log is imported
import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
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
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.* // Wildcard import for Google Cast
import com.google.android.gms.cast.* // Wildcard import for Google Cast
import com.lagradost.cloudstream3.utils.DataStoreHelper
import androidx.core.net.toUri
// import com.google.android.gms.cast.MediaMetadata // Covered by wildcard
// import com.google.android.gms.cast.MediaInfo // Covered by wildcard
// import com.google.android.gms.cast.MediaLoadRequestData // Covered by wildcard
// Removed: com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// Removed: com.google.android.gms.cast.framework.CastSession // Covered by wildcard
// Removed: com.google.android.gms.cast.framework.SessionManagerListener // Covered by wildcard
// Removed: com.google.android.gms.cast.framework.media.RemoteMediaClient // Covered by wildcard
import com.lagradost.cloudstream3.utils.CastHelper // Added
import androidx.media3.ui.AspectRatioFrameLayout // Added for resizeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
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
    val isInPictureInPictureMode: Boolean = false, // Added for PiP state
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val castHelper: CastHelper // Changed from castContext
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerControlsState())
    val uiState: StateFlow<PlayerControlsState> = _uiState.asStateFlow()

    private var volumeBeforeMute: Float = 0.5f // Stores the volume level before mute was engaged

    // _isCasting will be updated by observeCastStatus
    private val _isCasting = MutableStateFlow(false)
    // val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow() // uiState.isCasting is the source of truth now

    private var exoPlayer: ExoPlayer? = null
    // Removed: castSession: CastSession?
    // Removed: remoteMediaClient: RemoteMediaClient?
    // Removed: sessionManagerListener: SessionManagerListener<CastSession>?
    // Old remoteMediaClientCallback is removed, new one is added later

    private val contentId: String? = savedStateHandle.get<String>("contentId")
    private val episodeId: String? = savedStateHandle.get<String>("episodeId") // Optional
    private val localFileUri: String? = savedStateHandle.get<String>("localFileUri")
    private val titleArg: String? = savedStateHandle.get<String>("title")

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
        initializePlayer() // Initializes ExoPlayer and sets initial volume
        loadMedia() // loadMedia will now check isCasting, and attempt to resume position
        startControlsVisibilityTimer()

        // Load persisted resize mode
        _uiState.value = _uiState.value.copy(resizeMode = DataStoreHelper.resizeMode)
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
                val remoteMediaClient = castHelper.getCastSession()?.remoteMediaClient ?: return // Ensure client is still valid
                val mediaStatus = remoteMediaClient.mediaStatus ?: return

                // Get volume and mute state from the remote media client
                val currentCastVolume = remoteMediaClient.streamVolume.toFloat() // streamVolume is Double, convert to Float
                val isCastMuted = remoteMediaClient.isMuted

                _uiState.value = _uiState.value.copy(
                    isPlaying = mediaStatus.playerState == MediaStatus.PLAYER_STATE_PLAYING,
                    currentPositionMs = mediaStatus.streamPosition,
                    durationMs = mediaStatus.mediaInfo?.streamDuration ?: _uiState.value.durationMs,
                    isBuffering = mediaStatus.playerState == MediaStatus.PLAYER_STATE_BUFFERING,
                    error = null,
                    currentVolume = currentCastVolume, // Update with cast volume
                    isMuted = isCastMuted // Update with cast mute state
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
            exoPlayer = ExoPlayer.Builder(context).build()
            exoPlayer?.addListener(playerListener)

            // Initialize volume based on persisted state (or default if not persisted)
            // For now, using uiState's initial values as volume persistence is not yet added.
            val initialVolume = if (_uiState.value.isMuted) 0f else _uiState.value.currentVolume
            exoPlayer?.volume = initialVolume
            if (initialVolume > 0f) {
                volumeBeforeMute = initialVolume
            } else {
                if (_uiState.value.currentVolume > 0f) { // If it was muted but had a volume
                    volumeBeforeMute = _uiState.value.currentVolume
                }
                // else volumeBeforeMute remains its default 0.5f
            }
        }
    }

    fun getExoPlayerInstance(): ExoPlayer? = if (_uiState.value.isCasting) null else exoPlayer

    // Make loadMedia public for retry mechanisms
    fun loadMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isBuffering = true, error = null, title = titleArg ?: it.title) }
            try {
                if (!localFileUri.isNullOrBlank()) {
                    val mediaUri = localFileUri.toUri()
                    val displayName = titleArg ?: mediaUri.lastPathSegment ?: "Local Media"
                    _uiState.update { it.copy(title = displayName) }

                    if (_uiState.value.isCasting) {
                        // TODO: Potentially adapt castHelper.loadRemoteMedia for local files if possible/secure
                        // For now, local file playback is not supported on cast devices through this path.
                        // Or, if localFileUri is a publicly accessible URI, it might work.
                        // This example assumes localFileUri is a content:// or file:// URI.
                        _uiState.update { it.copy(isLoading = false, isBuffering = false, error = "Local file playback on Cast is not supported via this URI.") }
                    } else {
                        exoPlayer?.let { player ->
                            val mediaItem = MediaItem.fromUri(mediaUri)
                            player.setMediaItem(mediaItem)
                            player.prepare()
                            // player.playWhenReady = true // Autoplay if desired
                            _uiState.update { it.copy(isLoading = false, isBuffering = false, durationMs = player.duration ?: 0L) }
                        } ?: _uiState.update { it.copy(isLoading = false, isBuffering = false, error = "Player not initialized") }
                    }
                } else if (contentId != null) {
                    // Existing online media loading logic
                    // For now, using placeholder logic as in the original file
                    _uiState.update { it.copy(isBuffering = true, error = null) }
                    delay(500) // Simulate loading delay

                    val mediaTitle = titleArg ?: contentId // Use titleArg or fallback to contentId
                    val mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4" // Placeholder URL

                    if (_uiState.value.isCasting) {
                        castHelper.loadRemoteMedia(mediaUrl, mediaTitle, null, null)
                        // RemoteMediaClient listener will update UI based on cast playback.
                    } else {
                        exoPlayer?.let { player ->
                            val mediaItem = MediaItem.Builder()
                                .setUri(mediaUrl)
                                .build()
                            player.setMediaItem(mediaItem)
                            player.prepare()
                            val resumePosition = DataStoreHelper.getViewPos(contentId.hashCode())?.position ?: 0L
                            if (resumePosition > 0) {
                                player.seekTo(resumePosition)
                            }
                            // player.playWhenReady = true // Autoplay
                        }
                    }
                    _uiState.update { it.copy(title = mediaTitle, isLoading = false, isBuffering = false) }
                    // isBuffering will be set to false by player events if successful
                } else {
                    _uiState.update { it.copy(isLoading = false, isBuffering = false, error = "No content to load.") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, isBuffering = false, error = e.message ?: "Failed to load media") }
                android.util.Log.e("PlayerViewModel", "Error loading media", e)
            }
        }
    }


    fun togglePlayPause() {
        if (_uiState.value.isCasting) { // Use uiState.isCasting
            castHelper.getCastSession()?.remoteMediaClient?.togglePlayback()
        } else {
            exoPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                } else {
                    player.play()
                }
                // Local player listener will update UI state.
                if (player.isPlaying) startControlsVisibilityTimer() else cancelControlsVisibilityTimer()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val safePosition = positionMs.coerceAtLeast(0L)
        if (_uiState.value.isCasting) { // Use uiState.isCasting
            castHelper.getCastSession()?.remoteMediaClient?.seek(MediaSeekOptions.Builder().setPosition(safePosition).build())
        } else {
            exoPlayer?.seekTo(safePosition.coerceIn(0, exoPlayer?.duration ?: Long.MAX_VALUE))
        }
        // For local, progress job or listener updates UI. For cast, onStatusUpdated will.
        _uiState.value = _uiState.value.copy(currentPositionMs = safePosition) // Update UI immediately for responsiveness
        if (!_uiState.value.isPlaying) { // If paused, show controls immediately after seek
            forceShowControls()
        }
        startControlsVisibilityTimer() // User interaction, so show controls
    }

    fun selectSubtitleTrack(trackId: String?) {
        if (_uiState.value.isCasting) return // Use uiState.isCasting; Subtitle selection on cast device is handled differently
        val player = exoPlayer ?: return

        val textGroup = player.currentTracks.groups.find { it.type == C.TRACK_TYPE_TEXT }?.mediaTrackGroup
        val currentTrackSelectionParameters = player.trackSelectionParameters
        val newParametersBuilder = currentTrackSelectionParameters.buildUpon()

        if (textGroup == null) {
            newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            newParametersBuilder.clearTrackOverrides(C.TRACK_TYPE_TEXT)
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off")
        } else if (trackId == null || trackId == "off") {
            newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            newParametersBuilder.clearTrackOverrides(C.TRACK_TYPE_TEXT)
            _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = "off")
        } else {
            var selectedTrackIndex = -1
            for (i in 0 until textGroup.length) {
                val formatId = textGroup.getFormat(i).id ?: "${textGroup.type}_${i}"
                if (formatId == trackId) {
                    selectedTrackIndex = i
                    break
                }
            }

            if (selectedTrackIndex != -1) {
                newParametersBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                newParametersBuilder.clearTrackOverrides(C.TRACK_TYPE_TEXT) // Clear previous text selections
                newParametersBuilder.addOverride(TrackSelectionOverride(textGroup, selectedTrackIndex))
                _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = trackId)
            } else {
                // Track ID not found, revert to current or log error
                 _uiState.value = _uiState.value.copy(selectedSubtitleTrackId = _uiState.value.selectedSubtitleTrackId)
            }
        }
        player.trackSelectionParameters = newParametersBuilder.build()
        startControlsVisibilityTimer()
    }

    fun selectVideoQuality(trackId: String?) {
        if (_uiState.value.isCasting) return // Use uiState.isCasting
        val player = exoPlayer ?: return

        val videoGroup = player.currentTracks.groups.find { it.type == C.TRACK_TYPE_VIDEO }?.mediaTrackGroup
        val currentTrackSelectionParameters = player.trackSelectionParameters
        val newParametersBuilder = currentTrackSelectionParameters.buildUpon()

        if (videoGroup == null) {
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null) // No video tracks found
            return
        }

        if (trackId == null) { // Auto or default
            newParametersBuilder.clearTrackOverrides(C.TRACK_TYPE_VIDEO)
            _uiState.value = _uiState.value.copy(selectedQualityTrackId = null) // Represent 'auto' or 'default'
        } else {
            var trackIndexToSelect = -1
            for (i in 0 until videoGroup.length) {
                val formatId = videoGroup.getFormat(i).id ?: "${videoGroup.type}_${i}"
                if (formatId == trackId) {
                    trackIndexToSelect = i
                    break
                }
            }

            if (trackIndexToSelect != -1) {
                newParametersBuilder.clearTrackOverrides(C.TRACK_TYPE_VIDEO) // Clear other video overrides
                newParametersBuilder.addOverride(TrackSelectionOverride(videoGroup, trackIndexToSelect))
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = trackId)
            } else {
                // Track ID not found
                _uiState.value = _uiState.value.copy(selectedQualityTrackId = _uiState.value.selectedQualityTrackId)
            }
        }
        player.trackSelectionParameters = newParametersBuilder.build()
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
        if (_uiState.value.isCasting) { // Use uiState.isCasting
            playbackProgressJob?.cancel()
            return
        }
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (isActive && _uiState.value.isPlaying && !_uiState.value.isCasting) { // Use uiState.isCasting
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
            if (_uiState.value.isPlaying || (_uiState.value.isCasting && _uiState.value.isPlaying)) { // Use uiState.isCasting; Only hide if playing (local or cast)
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

        // Save current playback position
        exoPlayer?.let {
            // Using contentId.hashCode() as a placeholder for Int ID.
            // A more robust ID generation/mapping might be needed if contentId is not suitable.
            val idToSave = contentId?.hashCode() ?: 0 // Example: handle null contentId
            if (idToSave != 0) {
                DataStoreHelper.setViewPos(idToSave, it.currentPosition, it.duration)
            }
        }

        releasePlayer() // Releases local ExoPlayer
        detachRemoteMediaClientListener() // Changed from unregisterRemoteMediaClientCallback
        castHelper.onCleared() // Added: Clean up CastHelper resources
    }

    fun setPictureInPictureMode(isPip: Boolean) {
        _uiState.value = _uiState.value.copy(isInPictureInPictureMode = isPip)
        if (isPip) {
            // Typically, when entering PiP, controls should be hidden.
            // And playback should continue.
            _uiState.value = _uiState.value.copy(showControls = false)
            // Ensure playback continues if it was playing
            if(exoPlayer?.isPlaying == false && !_isCasting.value) { // only touch local player
                exoPlayer?.play()
            }
            // PiP usually means user is multitasking, so don't auto-hide controls timer.
            cancelControlsVisibilityTimer()
        } else {
            // When exiting PiP, restore controls visibility based on playback state
            // For example, show them temporarily.
            forceShowControls()
        }
    }

    fun setVolume(volume: Float) {
        if (_uiState.value.isCasting) { // Use uiState.isCasting
            // TODO: Implement volume control for cast device if possible through CastHelper
            return
        }

        val clampedVolume = volume.coerceIn(0.0f, 1.0f)
        exoPlayer?.volume = clampedVolume
        if (clampedVolume > 0f) {
            volumeBeforeMute = clampedVolume
        }
    }

    fun toggleMute() {
        if (_uiState.value.isCasting) {
            castHelper.getCastSession()?.remoteMediaClient?.let { remoteMediaClient ->
                val currentMuteState = remoteMediaClient.isMuted
                remoteMediaClient.setStreamMute(!currentMuteState).setResultCallback { status ->
                    if (status.isSuccess) {
                        _uiState.value = _uiState.value.copy(isMuted = !currentMuteState)
                        // If unmuting, we might want to restore a specific volume,
                        // but for now, the cast device will handle its own volume levels.
                        // The onStatusUpdated callback should sync the volume and mute state.
                    } else {
                        // Handle error, e.g., log it or show a toast
                         Log.e("PlayerViewModel", "Failed to toggle mute on cast device: ${status.statusMessage}")
                    }
                }
            }
            return // 작업 완료 후 반환
        }

        // Local player mute logic (existing code)
        val currentVolume = exoPlayer?.volume ?: _uiState.value.currentVolume
        val isCurrentlyMutedByVolume = currentVolume == 0f

        if (isCurrentlyMutedByVolume) { // Unmute
            val volumeToRestore = if (volumeBeforeMute > 0f) volumeBeforeMute else 0.5f
            exoPlayer?.volume = volumeToRestore
            // _uiState.value = _uiState.value.copy(isMuted = false, currentVolume = volumeToRestore) // Listener will handle this
        } else { // Mute
            if (currentVolume > 0f) {
                volumeBeforeMute = currentVolume
            }
            exoPlayer?.volume = 0f
            // _uiState.value = _uiState.value.copy(isMuted = true, currentVolume = 0f) // Listener will handle this
        }
    }

    fun setResizeMode(newMode: Int) {
        _uiState.value = _uiState.value.copy(resizeMode = newMode)
        DataStoreHelper.resizeMode = newMode // Persist the new resize mode
        exoPlayer?.let {
            // This might not directly apply resizeMode if PlayerView is not updated.
            // The PlayerView in PlayerScreen.kt should use uiState.resizeMode in its update block.
        }
        startControlsVisibilityTimer() // User interaction
    }

    fun setUpCastButton(button: MediaRouteButton) {
        castHelper.setUpMediaRouteButton(button)
    }
}
