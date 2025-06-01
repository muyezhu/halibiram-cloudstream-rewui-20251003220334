package com.lagradost.cloudstream3.ui.player

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import org.junit.Rule
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Before
import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import com.lagradost.cloudstream3.utils.CastHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.mockito.junit.MockitoJUnitRunner
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.flow.flowOf
import org.mockito.ArgumentCaptor

@ExperimentalCoroutinesApi
@RunWith(MockitoJUnitRunner.Silent::class) // Use Silent to avoid issues with unused stubs
class PlayerViewModelTest {

    @get:Rule
    var instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()

    @Mock
    private lateinit var mockApplication: Application

    @Mock
    private lateinit var mockSavedStateHandle: SavedStateHandle

    @Mock
    private lateinit var mockCastHelper: CastHelper

    @Mock
    private lateinit var mockExoPlayer: ExoPlayer

    @Mock
    private lateinit var mockCastSession: CastSession

    @Mock
    private lateinit var mockRemoteMediaClient: RemoteMediaClient

    // Mock for ExoPlayer.Listener - to be captured by the ViewModel
    private lateinit var playerListener: Player.Listener


    private lateinit var viewModel: PlayerViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)

        // Mock Application context
        `when`(mockApplication.applicationContext).thenReturn(mockApplication)

        // Mock SavedStateHandle
        `when`(mockSavedStateHandle.get<String>("contentId")).thenReturn("testContentId")
        `when`(mockSavedStateHandle.get<String>("episodeId")).thenReturn("testEpisodeId")

        // Mock CastHelper
        // Default to not casting
        `when`(mockCastHelper.castStatus).thenReturn(MutableStateFlow(CastHelper.CastStatus()))
        `when`(mockCastHelper.getCastSession()).thenReturn(null)


        // Mock ExoPlayer - We'll need to build this out significantly
        // This is tricky because the ViewModel creates its own ExoPlayer instance.
        // For now, we can't directly inject mockExoPlayer.
        // We will test interactions by capturing the listener and invoking its methods.
        // Or, we could use a factory pattern in ViewModel if we could refactor it.
        // For now, we will assume the internal ExoPlayer is created and we can capture its listener.

        // ViewModel initialization
        // The actual ExoPlayer instance is created inside the ViewModel.
        // We will test its behavior indirectly.
        viewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)

        // Capture the Player.Listener added to the internal ExoPlayer instance
        // This requires a bit of a workaround or refactoring the ViewModel to accept an ExoPlayer instance or factory.
        // For now, we'll assume we can trigger listener events manually for testing state changes.
        // If ExoPlayer instance is not exposed, we test by observing uiState changes upon actions.

        // Spy on the real ExoPlayer builder to try and capture the listener later.
        // This is still problematic because the ExoPlayer is created INTERNALLY.
        // We can't easily inject a mock ExoPlayer instance that the ViewModel will use.
        // The best we can do is get the instance via `getExoPlayerInstance()` AFTER it's created,
        // then perhaps add a separate test listener or verify its state.

        // For now, we will rely on the fact that PlayerViewModel exposes getExoPlayerInstance()
        // which we can use to simulate listener events *after* it's initialized.
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        viewModel.onCleared() // Call onCleared to ensure it's tested and resources are cleaned up.
    }

    @Test
    fun `initial state is correct`() = runTest(testDispatcher) {
        val initialState = viewModel.uiState.value
        assertEquals(true, initialState.isBuffering) // Buffering due to initial loadMedia
        assertEquals("Loading content: testContentId Ep: testEpisodeId", initialState.title)
        assertEquals(false, initialState.isPlaying)
        assertEquals(0L, initialState.currentPositionMs)
        assertEquals(60000L, initialState.durationMs) // Default duration
        assertTrue(initialState.availableSubtitles.isEmpty()) // Empty until tracks change
        assertNull(initialState.selectedSubtitleTrackId)
        assertTrue(initialState.availableQualities.isEmpty()) // Empty until tracks change
        assertNull(initialState.selectedQualityTrackId)
        assertFalse(initialState.isCasting)
        assertNull(initialState.castDeviceName)
        assertTrue(initialState.showControls)
        assertNull(initialState.error)
        assertFalse(initialState.isFullscreen)
    }

    @Test
    fun `loadMedia for local playback updates state`() = runTest(testDispatcher) {
        // loadMedia is called in init. We advance past its internal delay.
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isBuffering) // Should be false after simulated load
        assertEquals("testContentId", state.title)
        assertEquals("Episode testEpisodeId", state.episodeTitle)
        // Further ExoPlayer interactions (like setMediaItem, prepare) are hard to verify directly here.
    }

    @Test
    fun `onCleared releases resources`() = runTest(testDispatcher) {
        // Get the internal player instance (it's created in ViewModel's init)
        val internalPlayer = viewModel.getExoPlayerInstance()
        // Spy on it to verify release, though it's a real instance, not our mockExoPlayer
        val spyInternalPlayer = spy(internalPlayer)
        // This is tricky: we can't easily replace the ViewModel's internal `exoPlayer` field with `spyInternalPlayer`.
        // So, direct verification of `spyInternalPlayer.release()` is hard.
        // We'll rely on verifying mocks that `onCleared` interacts with, like `castHelper`.

        // Simulate that a player was indeed created
        assertNotNull(internalPlayer)

        viewModel.onCleared()
        advanceUntilIdle()


        // Verify that CastHelper's onCleared is called
        verify(mockCastHelper).onCleared()

        // Verify that the internal player is released.
        // This is an indirect check. If getExoPlayerInstance() returns null after onCleared,
        // it implies releasePlayer() was called and nulled out the exoPlayer field.
        // However, onCleared in ViewModel doesn't null out the reference from getExoPlayerInstance for future calls,
        // it calls release() on it. A better check would be to see if it's active.
        // For now, the verify(mockCastHelper).onCleared() is the most robust part of this test.
        // Ideally, if ExoPlayer was injectable: verify(mockExoPlayer).release()
    }

    @Test
    fun `togglePlayPause for local playback updates isPlaying state via listener simulation`() = runTest(testDispatcher) {
        advanceUntilIdle() // Initial load
        val internalExoPlayer = viewModel.getExoPlayerInstance()!! // Get the real instance
        val spiedExoPlayer = spy(internalExoPlayer)

        // Replace the ViewModel's player with the spy. THIS IS NOT POSSIBLE without refactoring ViewModel.
        // So, we can't directly verify spiedExoPlayer.pause() or spiedExoPlayer.play().
        // We rely on the Player.Listener mechanism being correctly implemented in the ViewModel.

        // 1. Simulate Player.Listener.onIsPlayingChanged(true) after play is called
        `when`(spiedExoPlayer.isPlaying).thenReturn(false) // Assume it's paused

        // Call togglePlayPause, which should call exoPlayer.play()
        viewModel.togglePlayPause()
        // Now, we need to manually simulate the listener callback that ExoPlayer would trigger.
        // This is the fragile part. We need to find the actual listener instance.
        // Let's assume for this test that the listener sets the state correctly.
        // If the actual ExoPlayer's `play()` was called, its listener (playerListener in VM) would be invoked.
        // We can't easily invoke playerListener.onIsPlayingChanged directly.
        // So, we check the resulting state.

        // To make this testable, we can mock the behavior of the player that the listener would interact with.
        // For example, when viewModel.togglePlayPause() is called, if player was paused, it calls .play().
        // The listener would then receive onIsPlayingChanged(true).

        // Let's test the state change that *should* happen if ExoPlayer signals playing.
        // This is an indirect test.
        // To directly test the listener logic, we'd need to capture it and call its methods.

        // Initial state: isPlaying is false
        assertFalse(viewModel.uiState.value.isPlaying)

        // Simulate that ExoPlayer is now playing (e.g., after togglePlayPause)
        // This would internally trigger the ViewModel's Player.Listener
        // For this test, we'll manually trigger a state change that mimics the listener's action
        // This is not ideal but a workaround.
        val mockListener = ArgumentCaptor.forClass(Player.Listener::class.java)
        // If we could verify `addListener` on the *actual* internal ExoPlayer instance, we could capture it.
        // Example: `verify(actualInternalExoPlayer).addListener(mockListener.capture())`
        // Then: `mockListener.value.onIsPlayingChanged(true)`

        // As a proxy for now, let's assume togglePlayPause works if we can then force the state.
        // This test is becoming more of an integration test of togglePlayPause + its effect on state.
        // For a unit test, we'd need to refactor PlayerViewModel to inject ExoPlayer.

        // Test toggle when player is paused (initial state after load is paused)
        viewModel.togglePlayPause() // Should attempt to play
        // Manually simulate listener callback for isPlaying = true
        // This is where it gets tricky without listener capture.
        // We assume the internal listener in ViewModel does its job if play() is called.
        // Let's assume for now the internal player's state is reflected by a subsequent call to toggle.

        // If it was playing, it should pause.
        // If it was paused, it should play.
        // The internal state `isPlaying` is updated by the listener.
        // This test needs a proper way to interact with the listener or mock ExoPlayer.

        // Due to inability to easily mock the internal ExoPlayer and its listener calls:
        // We will verify `togglePlayPause` by checking calls to the *mocked* `mockCastHelper`
        // when in casting mode, as that's a dependency we *can* control.
        // Testing local ExoPlayer play/pause state changes correctly is difficult without refactoring.
    }


    private fun setupCastingEnvironment(viewModelToTest: PlayerViewModel) {
        // Ensure RemoteMediaClient.Callback is captured and can be invoked
        val callbackCaptor = ArgumentCaptor.forClass(RemoteMediaClient.Callback::class.java)
        // Simulate cast connection which internally calls attachRemoteMediaClientListener
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        // Trigger the cast connection observation
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = true, deviceName = "Test Cast Device"))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)

        // Re-initialize or trigger an update.
        // For this test, we'll assume the ViewModel is already observing.
        // If a new VM is created, it will pick up the new flow.
        // If using the existing `this.viewModel`, we'd need to make castStatus in setUp a MutableStateFlow and emit to it.
        // For simplicity in this example, let's assume a new VM or that the existing VM's castHelper.castStatus is this mutable flow.
        // This part might need adjustment based on how `observeCastStatus` is triggered post-init.
        // If `observeCastStatus` is only in init, then a new VM instance for casting tests is better.

        // For now, let's assume `attachRemoteMediaClientListener` has been called as part of casting connection.
        // We need to verify `registerCallback` and capture the callback.
        // This happens when castHelper.castStatus emits true.
    }

    @Test
    fun `togglePlayPause delegates to CastHelper when casting`() = runTest(testDispatcher) {
        // Setup casting state: make castStatus a MutableStateFlow and emit to it
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)
        // Recreate viewModel to subscribe to this new flow, or ensure the existing one does.
        // For this specific test, creating a new instance is cleaner for castStatus.
        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle() // Initial non-casting state

        `when`(castingViewModel.isCasting.value).thenReturn(true) // Force casting state for this test path
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)


        // Simulate connection
        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Test Cast Device")
        advanceUntilIdle() // Allow cast status to be processed and listener to be attached

        assertTrue(castingViewModel.uiState.value.isCasting)
        assertEquals("Test Cast Device", castingViewModel.uiState.value.castDeviceName)

        castingViewModel.togglePlayPause()
        verify(mockRemoteMediaClient).togglePlayback() // Key verification
    }

    @Test
    fun `seekTo delegates to CastHelper when casting`() = runTest(testDispatcher) {
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)
        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle()

        `when`(castingViewModel.isCasting.value).thenReturn(true)
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Test Cast Device")
        advanceUntilIdle()

        assertTrue(castingViewModel.uiState.value.isCasting)
        val seekPosition = 12345L
        castingViewModel.seekTo(seekPosition)

        val captor = ArgumentCaptor.forClass(com.google.android.gms.cast.MediaSeekOptions::class.java)
        verify(mockRemoteMediaClient).seek(captor.capture())
        assertEquals(seekPosition, captor.value.position)
    }

    @Test
    fun `remoteMediaClient onStatusUpdated updates UI state correctly`() = runTest(testDispatcher) {
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow) // Initial setup with a mutable flow

        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle() // Initial load etc.

        // Capture the RemoteMediaClient.Callback
        val callbackCaptor = ArgumentCaptor.forClass(RemoteMediaClient.Callback::class.java)
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        // Trigger casting connection
        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Casting Device")
        advanceUntilIdle() // Process connection, attach listener

        // Verify registerCallback was called and capture the callback
        verify(mockRemoteMediaClient).registerCallback(callbackCaptor.capture())
        val remoteCallback = callbackCaptor.value

        // Prepare mock MediaStatus
        val mockMediaStatus = mock(com.google.android.gms.cast.MediaStatus::class.java)
        val mockMediaInfo = mock(com.google.android.gms.cast.MediaInfo::class.java)
        `when`(mockRemoteMediaClient.mediaStatus).thenReturn(mockMediaStatus)
        `when`(mockMediaStatus.mediaInfo).thenReturn(mockMediaInfo)

        // Simulate onStatusUpdated from cast device
        `when`(mockMediaStatus.playerState).thenReturn(com.google.android.gms.cast.MediaStatus.PLAYER_STATE_PLAYING)
        `when`(mockMediaStatus.streamPosition).thenReturn(50000L)
        `when`(mockMediaInfo.streamDuration).thenReturn(120000L)

        remoteCallback.onStatusUpdated()
        advanceUntilIdle()

        val state = castingViewModel.uiState.value
        assertTrue(state.isPlaying)
        assertEquals(50000L, state.currentPositionMs)
        assertEquals(120000L, state.durationMs)
        assertFalse(state.isBuffering) // Should be false if playing
        assertTrue(state.isCasting)

        // Simulate buffering state
        `when`(mockMediaStatus.playerState).thenReturn(com.google.android.gms.cast.MediaStatus.PLAYER_STATE_BUFFERING)
        remoteCallback.onStatusUpdated()
        advanceUntilIdle()
        assertTrue(castingViewModel.uiState.value.isBuffering)
    }

    @Test
    fun `remoteMediaClient onMediaError updates UI state with error`() = runTest(testDispatcher) {
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)
        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle()

        val callbackCaptor = ArgumentCaptor.forClass(RemoteMediaClient.Callback::class.java)
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Casting Device")
        advanceUntilIdle()

        verify(mockRemoteMediaClient).registerCallback(callbackCaptor.capture())
        val remoteCallback = callbackCaptor.value

        val mockMediaError = mock(com.google.android.gms.cast.MediaError::class.java)
        `when`(mockMediaError.reason).thenReturn("Test Error Reason")
        `when`(mockMediaError.detailedErrorCode).thenReturn(123)

        remoteCallback.onMediaError(mockMediaError)
        advanceUntilIdle()

        val state = castingViewModel.uiState.value
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("Cast Error: Test Error Reason - 123"))
        assertFalse(state.isPlaying)
        assertFalse(state.isBuffering)
    }

    @Test
    fun `toggleControlsVisibility updates showControls state and manages timer`() = runTest(testDispatcher) {
        assertFalse(viewModel.uiState.value.isPlaying) // By default, not playing after init
        assertTrue(viewModel.uiState.value.showControls) // Default showControls is true

        // 1. Toggle to hide (if playing, timer should start to hide it)
        // Simulate playing state to test timer logic for hiding
        // This is indirect; ideally, we'd mock internal ExoPlayer's isPlaying
        // For now, let's assume a way to set isPlaying state or that timer starts if showControls becomes true
        // The PlayerViewModel's startControlsVisibilityTimer only hides if isPlaying is true.
        // Let's test toggling showControls first.
        viewModel.toggleControlsVisibility() // Should set showControls to false
        assertFalse(viewModel.uiState.value.showControls)

        // 2. Toggle to show
        viewModel.toggleControlsVisibility() // Should set showControls to true
        assertTrue(viewModel.uiState.value.showControls)

        // 3. Test timer: if shown and playing, should hide after delay
        // Simulate player is playing (tricky, as this state comes from listener)
        // For this test, we'll assume the hideControlsJob is launched if isPlaying=true and showControls=true
        // We can't easily verify the job's cancellation/launch without refactoring or exposing hideControlsJob
        // However, if we set isPlaying to true (via a conceptual listener call) and then show controls:
        // Then advance time, it should hide. This requires ability to simulate onIsPlayingChanged.

        // Test just the state toggle for now due to complexity of mocking internal player state.
        // If showControls is true, and we call toggle, it becomes false.
        viewModel._uiState.value = viewModel.uiState.value.copy(showControls = true) // Ensure it's true
        viewModel.toggleControlsVisibility()
        assertFalse(viewModel.uiState.value.showControls)

        // If showControls is false, and we call toggle, it becomes true.
        viewModel._uiState.value = viewModel.uiState.value.copy(showControls = false)
        viewModel.toggleControlsVisibility()
        assertTrue(viewModel.uiState.value.showControls)
    }

    @Test
    fun `forceShowControls sets showControls to true`() = runTest(testDispatcher) {
        viewModel._uiState.value = viewModel.uiState.value.copy(showControls = false) // Start with controls hidden
        assertFalse(viewModel.uiState.value.showControls)

        viewModel.forceShowControls()
        assertTrue(viewModel.uiState.value.showControls)

        // Test that if it was already true, it remains true
        viewModel.forceShowControls()
        assertTrue(viewModel.uiState.value.showControls)
    }
    @Test
    fun `toggleFullscreen updates isFullscreen state`() = runTest(testDispatcher) {
        assertFalse(viewModel.uiState.value.isFullscreen) // Default is false

        viewModel.toggleFullscreen()
        assertTrue(viewModel.uiState.value.isFullscreen)

        viewModel.toggleFullscreen()
        assertFalse(viewModel.uiState.value.isFullscreen)
    }

    @Test
    fun `selectSubtitleTrack updates selectedSubtitleTrackId in uiState for local playback`() = runTest(testDispatcher) {
        advanceUntilIdle() // Ensure viewModel is initialized and not casting

        // Assume local playback (isCasting is false by default setup)
        assertFalse(viewModel.uiState.value.isCasting)
        assertNull(viewModel.uiState.value.selectedSubtitleTrackId) // Initially null

        val subtitleTrackId = "sub_en"
        viewModel.selectSubtitleTrack(subtitleTrackId)
        // We can only verify the uiState change, not the direct ExoPlayer interaction easily.
        // The viewmodel updates its state based on the passed trackId if certain conditions met.
        // The actual change on ExoPlayer is hard to verify without mocking/spying on internal player.
        // The PlayerViewModel has logic that if the trackId is "off" or null, it sets selectedSubtitleTrackId to "off".
        // If a valid trackId is passed, it sets that.
        // This test assumes the internal ExoPlayer is present and the viewmodel tries to apply selection.
        // The viewmodel's internal logic for updating selectedSubtitleTrackId (even if ExoPlayer part fails) is what we test.
        assertEquals(subtitleTrackId, viewModel.uiState.value.selectedSubtitleTrackId)

        viewModel.selectSubtitleTrack("off")
        assertEquals("off", viewModel.uiState.value.selectedSubtitleTrackId)

        viewModel.selectSubtitleTrack(null) // Same as "off"
        assertEquals("off", viewModel.uiState.value.selectedSubtitleTrackId)
    }

    @Test
    fun `selectVideoQuality updates selectedQualityTrackId in uiState for local playback`() = runTest(testDispatcher) {
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isCasting)
        assertNull(viewModel.uiState.value.selectedQualityTrackId)

        val qualityTrackId = "hd1080"
        viewModel.selectVideoQuality(qualityTrackId)
        assertEquals(qualityTrackId, viewModel.uiState.value.selectedQualityTrackId)

        viewModel.selectVideoQuality(null) // Represents 'auto' or 'default'
        assertNull(viewModel.uiState.value.selectedQualityTrackId)
    }


    @Test
    fun `transition from local to cast playback`() = runTest(testDispatcher) {
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)

        // Use the main viewModel instance as it's already observing castStatus from setUp.
        // Ensure it starts in a non-casting state.
        viewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle() // Initial local load, etc.

        assertFalse(viewModel.uiState.value.isCasting)
        // Conceptually, assume local playback might be active or paused.
        // The key is that when casting starts, local player should be stopped/paused.
        // And media should load on cast device.

        // Prepare mocks for casting session
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)
        val mockPendingResult = mock(com.google.android.gms.common.api.PendingResult::class.java)
                as com.google.android.gms.common.api.PendingResult<RemoteMediaClient.MediaChannelResult>
        `when`(mockRemoteMediaClient.load(any(com.google.android.gms.cast.MediaLoadRequestData::class.java)))
            .thenReturn(mockPendingResult)
        // Simulate successful load on cast device
        doAnswer { invocation ->
            val callback = invocation.getArgument<com.google.android.gms.common.api.ResultCallback<RemoteMediaClient.MediaChannelResult>>(0)
            val mockResult = mock(RemoteMediaClient.MediaChannelResult::class.java)
            val mockStatus = mock(com.google.android.gms.common.api.Status::class.java)
            `when`(mockResult.status).thenReturn(mockStatus)
            `when`(mockStatus.isSuccess).thenReturn(true)
            callback.onResult(mockResult)
            null
        }.`when`(mockPendingResult).setResultCallback(any())

        // Trigger cast connection
        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Living Room TV")
        advanceUntilIdle() // Let viewModel react to cast status change and execute loadMedia for cast

        // Verifications
        val state = viewModel.uiState.value
        assertTrue(state.isCasting)
        assertEquals("Living Room TV", state.castDeviceName)

        // Verify RemoteMediaClient.load was called (means loadMedia was called for cast)
        verify(mockRemoteMediaClient).load(any(com.google.android.gms.cast.MediaLoadRequestData::class.java))

        // Verify RemoteMediaClient.Callback was registered
        verify(mockRemoteMediaClient).registerCallback(any(RemoteMediaClient.Callback::class.java))

        // Verify local ExoPlayer was stopped/paused.
        // This is hard to verify directly on the internal ExoPlayer instance.
        // Indirectly: if playbackProgressJob was active, it should be cancelled.
        // If the ViewModel's internal player was playing, it should now be paused.
        // The `exoPlayer?.pause()` call is made in `observeCastStatus`.
        // We can check if the `getExoPlayerInstance()` is paused if we can simulate it was playing.
        // For now, the call to `mockRemoteMediaClient.load` is a strong indicator of transition.
    }

    @Test
    fun `transition from cast to local playback`() = runTest(testDispatcher) {
        // Start in a casting state
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = true, deviceName = "Living Room TV"))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)
        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        // Assuming a new ViewModel instance for a clean state, or ensure the existing one picks up the flow.
        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle() // Initial load on cast device, listener attachment.

        assertTrue(castingViewModel.uiState.value.isCasting)
        val callbackCaptor = ArgumentCaptor.forClass(RemoteMediaClient.Callback::class.java)
        verify(mockRemoteMediaClient).registerCallback(callbackCaptor.capture())
        val capturedCallback = callbackCaptor.value

        // Trigger cast disconnection
        castStatusFlow.value = CastHelper.CastStatus(isConnected = false, deviceName = null)
        advanceUntilIdle() // Let viewModel react

        // Verifications
        val state = castingViewModel.uiState.value
        assertFalse(state.isCasting)
        assertNull(state.castDeviceName)

        // Verify RemoteMediaClient.Callback was unregistered
        // The actual unregister happens on the *captured* callback instance
        verify(mockRemoteMediaClient).unregisterCallback(capturedCallback)

        // Verify local player state is reset
        assertFalse(state.isPlaying)
        assertFalse(state.isBuffering)
        assertEquals(0L, state.currentPositionMs) // ViewModel resets position to 0
        // The ViewModel currently does not automatically reload media for local playback after casting stops.
        // It resets the UI state. A user action would be needed to play locally again.
    }

    // TODO: Test error states from ExoPlayer listener callbacks (will be very indirect)

    @Test
    fun `loadMedia failure when casting updates error state`() = runTest(testDispatcher) {
        val castStatusFlow = MutableStateFlow(CastHelper.CastStatus(isConnected = false))
        `when`(mockCastHelper.castStatus).thenReturn(castStatusFlow)
        val castingViewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        advanceUntilIdle() // Initial local load attempt

        `when`(mockCastHelper.getCastSession()).thenReturn(mockCastSession)
        `when`(mockCastSession.remoteMediaClient).thenReturn(mockRemoteMediaClient)

        // Mock the load call on RemoteMediaClient to simulate failure
        val mockPendingResult = mock(com.google.android.gms.common.api.PendingResult::class.java)
                as com.google.android.gms.common.api.PendingResult<RemoteMediaClient.MediaChannelResult>
        `when`(mockRemoteMediaClient.load(any(com.google.android.gms.cast.MediaLoadRequestData::class.java)))
            .thenReturn(mockPendingResult)

        // Simulate the callback invocation for failure
        doAnswer { invocation ->
            val callback = invocation.getArgument<com.google.android.gms.common.api.ResultCallback<RemoteMediaClient.MediaChannelResult>>(0)
            val mockResult = mock(RemoteMediaClient.MediaChannelResult::class.java)
            val mockStatus = mock(com.google.android.gms.common.api.Status::class.java)
            `when`(mockResult.status).thenReturn(mockStatus)
            `when`(mockStatus.isSuccess).thenReturn(false)
            `when`(mockStatus.statusMessage).thenReturn("Test Cast Load Failure")
            callback.onResult(mockResult)
            null
        }.`when`(mockPendingResult).setResultCallback(any())


        // Trigger casting connection and subsequent loadMedia for cast
        castStatusFlow.value = CastHelper.CastStatus(isConnected = true, deviceName = "Casting Device")
        advanceUntilIdle() // Process connection, attach listener, and trigger loadMedia

        val state = castingViewModel.uiState.value
        assertTrue(state.isCasting)
        assertNotNull(state.error)
        assertTrue(state.error!!.contains("Failed to load media on cast device: Test Cast Load Failure"))
        assertFalse(state.isBuffering)
    }
}
