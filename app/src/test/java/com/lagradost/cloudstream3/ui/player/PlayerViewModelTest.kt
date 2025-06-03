package com.lagradost.cloudstream3.ui.player

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import com.lagradost.cloudstream3.utils.CastHelper
import io.mockk.mockk
// import io.mockk.verify // Not used yet, but could be for ExoPlayer interaction if mocked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Using Robolectric for Application class, though for pure ViewModel logic it might be avoidable
// by refactoring out Android dependencies or using more specific test doubles.
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28]) // Basic config for Robolectric
@ExperimentalCoroutinesApi
class PlayerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var viewModel: PlayerViewModel
    private lateinit var mockApplication: Application
    private lateinit var mockSavedStateHandle: SavedStateHandle
    private lateinit var mockCastHelper: CastHelper
    // private lateinit var mockExoPlayer: ExoPlayer // Would be needed for deeper track selection tests

    @Before
    fun setUp() {
        mockApplication = mockk(relaxed = true)
        mockSavedStateHandle = mockk(relaxed = true) // Mock SavedStateHandle
        mockCastHelper = mockk(relaxed = true)     // Mock CastHelper

        // mockExoPlayer = mockk(relaxed = true) // Mock ExoPlayer if testing interactions

        viewModel = PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
        // If direct ExoPlayer interactions were tested, would need to inject mockExoPlayer into ViewModel
        // or mock the ExoPlayer.Builder().build() call, which is more complex.
        // For now, we assume getExoPlayerInstance() might be called but its interactions related to track
        // selection are not directly verified beyond uiState.
    }

    @After
    fun tearDown() {
        // Cleanup, if any
    }

    @Test
    fun `selectSubtitleTrack with specific trackId updates uiState correctly`() = runTest {
        val testTrackId = "sub_en_1"
        // Simulate that the viewmodel has an exoplayer instance already
        // For this test, we are primarily concerned with the uiState update.
        // The actual application of track parameters to ExoPlayer is not tested here.
        viewModel.selectSubtitleTrack(testTrackId)
        val uiState = viewModel.uiState.first()
        assertEquals(testTrackId, uiState.selectedSubtitleTrackId)
    }

    @Test
    fun `selectSubtitleTrack with null (Off) updates uiState selectedSubtitleTrackId to 'off'`() = runTest {
        viewModel.selectSubtitleTrack(null)
        val uiState = viewModel.uiState.first()
        assertEquals("off", uiState.selectedSubtitleTrackId)
    }

    @Test
    fun `selectSubtitleTrack with 'off' string updates uiState selectedSubtitleTrackId to 'off'`() = runTest {
        viewModel.selectSubtitleTrack("off")
        val uiState = viewModel.uiState.first()
        assertEquals("off", uiState.selectedSubtitleTrackId)
    }

    @Test
    fun `setPictureInPictureMode true updates uiState isInPictureInPictureMode and showControls`() = runTest {
        viewModel.setPictureInPictureMode(true)
        val uiState = viewModel.uiState.first()
        assertTrue("isInPictureInPictureMode should be true", uiState.isInPictureInPictureMode)
        assertFalse("showControls should be false when entering PiP", uiState.showControls)
    }

    @Test
    fun `setPictureInPictureMode false updates uiState isInPictureInPictureMode and showControls`() = runTest {
        // Initial state: Not in PiP, controls might be true or false depending on other factors.
        // Let's first set it to true then to false.
        viewModel.setPictureInPictureMode(true) // Enter PiP
        var uiState = viewModel.uiState.first()
        assertTrue("Should be in PiP mode", uiState.isInPictureInPictureMode)
        assertFalse("Controls should be hidden in PiP mode", uiState.showControls)


        viewModel.setPictureInPictureMode(false) // Exit PiP
        uiState = viewModel.uiState.first()
        assertFalse("isInPictureInPictureMode should be false", uiState.isInPictureInPictureMode)
        assertTrue("showControls should be true when exiting PiP", uiState.showControls) // As per forceShowControls()
    }
}

// Custom TestRule for setting the Main dispatcher for coroutine testing
@ExperimentalCoroutinesApi
class MainDispatcherRule(
    private val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : org.junit.rules.TestWatcher() {
    override fun starting(description: org.junit.runner.Description) {
        super.starting(description)
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: org.junit.runner.Description) {
        super.finished(description)
        Dispatchers.resetMain()
    }
}
