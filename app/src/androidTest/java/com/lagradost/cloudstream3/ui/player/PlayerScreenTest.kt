package com.lagradost.cloudstream3.ui.player




@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class PlayerScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    private lateinit var mockViewModel: PlayerViewModel
    private lateinit var playerUiStateFlow: kotlinx.coroutines.flow.MutableStateFlow<PlayerControlsState>
    private lateinit var isCastingFlow: kotlinx.coroutines.flow.MutableStateFlow<kotlin.Boolean>

    @org.junit.Before
    fun setUp() {
        playerUiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(PlayerControlsState()) // Default initial state
        isCastingFlow = kotlinx.coroutines.flow.MutableStateFlow(false)

        mockViewModel = mockk(relaxed = true) {
            every { uiState } returns playerUiStateFlow
            every { isCasting } returns isCastingFlow
            // Mock methods that might be called during setup or basic interactions
            every { getExoPlayerInstance() } returns null // Initially, or mock ExoPlayer if needed for specific tests
            every { toggleControlsVisibility() } just runs
        }
    }

    private fun setPlayerScreenContent() {
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                PlayerScreen(viewModel = mockViewModel)
            }
        }
    }

    @org.junit.Test
    fun playerScreen_whenBuffering_showsLoadingIndicator() {
        playerUiStateFlow.value = PlayerControlsState(isBuffering = true)
        setPlayerScreenContent()

        composeTestRule.onNode(isAssignableFrom(androidx.compose.material3.CircularProgressIndicator::class.java)).assertIsDisplayed()
    }

    @org.junit.Test
    fun playerScreen_whenError_showsErrorMessage() {
        val errorMessage = "org.junit.Test Player Error"
        playerUiStateFlow.value = PlayerControlsState(kotlin.error = errorMessage)
        setPlayerScreenContent()

        composeTestRule.onNodeWithText("Error: $errorMessage", substring = true).assertIsDisplayed()
    }

    @org.junit.Test
    fun playerScreen_whenCasting_showsCastingMessage_andHidesLocalPlayer() {
        isCastingFlow.value = true
        setPlayerScreenContent()

        composeTestRule.onNodeWithText("Casting to device...").assertIsDisplayed()
        // Check that androidx.compose.ui.viewinterop.AndroidView (for androidx.media3.ui.PlayerView) is not present
        composeTestRule.onNode(isAssignableFrom(androidx.compose.ui.viewinterop.AndroidView::class.java)).assertDoesNotExist()
        // Check that PlayerControls are not present (as they are hidden when casting)
        // This assumes PlayerControls has a unique root composable or a test tag.
        // For now, let's assume if casting text is shown, controls are implicitly hidden by screen logic.
    }

    @org.junit.Test
    fun playerScreen_notCasting_and_playerExists_showsPlayerView() {
        // Mock that getExoPlayerInstance returns a (mocked or dummy) player
        val mockExoPlayer = mockk<androidx.media3.exoplayer.ExoPlayer>(relaxed = true)
        every { mockViewModel.getExoPlayerInstance() } returns mockExoPlayer
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = false) // Controls hidden initially

        setPlayerScreenContent()

        // Check that androidx.compose.ui.viewinterop.AndroidView for androidx.media3.ui.PlayerView is present
        composeTestRule.onNode(isAssignableFrom(androidx.compose.ui.viewinterop.AndroidView::class.java)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Casting to device...").assertDoesNotExist()
    }


    @org.junit.Test
    fun playerScreen_clickOnScreen_togglesControlsVisibility() {
        isCastingFlow.value = false // Not casting
        playerUiStateFlow.value = PlayerControlsState(showControls = true) // Start with controls shown
        setPlayerScreenContent()

        // PlayerScreen's main Box is clickable.
        // We assume PlayerControls has a distinguishable node, e.g. by a androidx.compose.ui.platform.testTag or a common control like PlayPause.
        // For now, let's just verify the androidx.lifecycle.ViewModel method is called.
        // Clicking on the root should toggle visibility.
        composeTestRule.onRoot().performClick()
        verify { mockViewModel.toggleControlsVisibility() }
    }

    @org.junit.Test
    fun playerControls_visibility_whenNotCasting() {
        isCastingFlow.value = false
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true) // Ensure player exists

        // Case 1: Show controls = true
        playerUiStateFlow.value = PlayerControlsState(showControls = true)
        setPlayerScreenContent()
        // Assuming PlayerControls has a play button or similar identifiable element.
        // If PlayerControls itself had a androidx.compose.ui.platform.testTag, that would be better.
        // Using a common child for now. Let's assume "Play" or "Pause" content description exists for the button.
        composeTestRule.onNode(hasContentDescription("Play", substring = true) or hasContentDescription("Pause", substring = true), useUnmergedTree = true)
            .assertIsDisplayed()

        // Case 2: Show controls = false
        playerUiStateFlow.value = PlayerControlsState(showControls = false)
        composeTestRule.waitForIdle() // Ensure recomposition
        composeTestRule.onNode(hasContentDescription("Play", substring = true) or hasContentDescription("Pause", substring = true), useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @org.junit.Test
    fun playerControls_hidden_whenCasting() {
        isCastingFlow.value = true
        playerUiStateFlow.value = PlayerControlsState(showControls = true) // Attempt to show controls
        setPlayerScreenContent()

        // Controls should be hidden regardless of showControls state if casting
        composeTestRule.onNode(hasContentDescription("Play", substring = true) or hasContentDescription("Pause", substring = true), useUnmergedTree = true)
            .assertDoesNotExist()
    }


    @org.junit.Test
    fun playerControls_playPauseButtonClick_callsViewModel() {
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, isPlaying = false) // Assume initially paused
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Try to find by "Play" content description first
        val playButton = composeTestRule.onNode(hasContentDescription("Play", substring = true), useUnmergedTree = true)
        playButton.assertIsDisplayed()
        playButton.performClick()
        verify { mockViewModel.togglePlayPause() }

        // Simulate state change to playing and kotlin.check "Pause" button
        playerUiStateFlow.value = PlayerControlsState(showControls = true, isPlaying = true)
        composeTestRule.waitForIdle() // Recompose for button change

        val pauseButton = composeTestRule.onNode(hasContentDescription("Pause", substring = true), useUnmergedTree = true)
        pauseButton.assertIsDisplayed()
        pauseButton.performClick()
        verify(exactly = 2) { mockViewModel.togglePlayPause() } // Called once for play, once for pause
    }

    @org.junit.Test
    fun playerControls_fullscreenButtonClick_callsViewModel() {
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true)
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Assuming a content description like "Enter Fullscreen" or "Exit Fullscreen"
        // This will depend on the actual PlayerControls implementation.
        // Let's use a placeholder "Fullscreen" and assume it exists.
        val fullscreenButton = composeTestRule.onNode(hasContentDescription("Fullscreen", substring = true, ignoreCase = true), useUnmergedTree = true)
        fullscreenButton.assertExists() // Assert it exists before trying to click
        fullscreenButton.performClick()
        verify { mockViewModel.toggleFullscreen() }
    }

    @org.junit.Test
    fun playerControls_subtitleButtonClick_showsSubtitleDialog() {
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, availableSubtitles = kotlin.collections.listOf(com.lagradost.cloudstream3.ui.player.SubtitleTrack("id", "English", "", "")))
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Assuming a button with text "Subtitles" or similar content description
        val subtitlesButton = composeTestRule.onNode(hasText("Subtitles", substring = true, ignoreCase = true) or hasContentDescription("Subtitles", ignoreCase = true), useUnmergedTree = true)
        subtitlesButton.assertExists().performClick() // Assert it exists before clicking

        // Now verify the dialog is shown. The dialog is TrackSelectionDialog.
        // It should have a title "Select Subtitle".
        composeTestRule.onNodeWithText("Select Subtitle").assertIsDisplayed()
    }

    @org.junit.Test
    fun playerControls_qualityButtonClick_showsQualityDialog() {
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, availableQualities = kotlin.collections.listOf(com.lagradost.cloudstream3.ui.player.QualityTrack("id", "720p", null)))
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Assuming a button with text "Quality" or similar content description
        val qualityButton = composeTestRule.onNode(hasText("Quality", substring = true, ignoreCase = true) or hasContentDescription("Quality", ignoreCase = true), useUnmergedTree = true)
        qualityButton.assertExists().performClick()

        // Verify the dialog is shown with title "Select Quality".
        composeTestRule.onNodeWithText("Select Quality").assertIsDisplayed()
    }

    @org.junit.Test
    fun subtitleSelectionDialog_selectItem_callsViewModelAndDismisses() {
        val subtitles = kotlin.collections.listOf(
            com.lagradost.cloudstream3.ui.player.SubtitleTrack("sub1", "English", "", ""),
            com.lagradost.cloudstream3.ui.player.SubtitleTrack("sub2", "Spanish", "", "")
        )
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, availableSubtitles = subtitles, selectedSubtitleTrackId = "sub1")
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Open the dialog
        val subtitlesButton = composeTestRule.onNode(hasText("Subtitles", substring = true, ignoreCase = true) or hasContentDescription("Subtitles", ignoreCase = true), useUnmergedTree = true)
        subtitlesButton.performClick()
        composeTestRule.onNodeWithText("Select Subtitle").assertIsDisplayed()

        // Verify items are displayed and click "Spanish"
        composeTestRule.onNodeWithText("English").assertIsDisplayed()
        composeTestRule.onNodeWithText("Spanish").assertIsDisplayed().performClick()

        // Verify androidx.lifecycle.ViewModel call
        verify { mockViewModel.selectSubtitleTrack("sub2") }

        // Verify dialog is dismissed
        composeTestRule.onNodeWithText("Select Subtitle").assertDoesNotExist()
    }

    @org.junit.Test
    fun qualitySelectionDialog_selectItem_callsViewModelAndDismisses() {
        val qualities = kotlin.collections.listOf(
            com.lagradost.cloudstream3.ui.player.QualityTrack("q1", "720p", 720),
            com.lagradost.cloudstream3.ui.player.QualityTrack("q2", "1080p", 1080)
        )
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, availableQualities = qualities, selectedQualityTrackId = "q1")
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Open the dialog
        val qualityButton = composeTestRule.onNode(hasText("Quality", substring = true, ignoreCase = true) or hasContentDescription("Quality", ignoreCase = true), useUnmergedTree = true)
        qualityButton.performClick()
        composeTestRule.onNodeWithText("Select Quality").assertIsDisplayed()

        // Verify items are displayed and click "1080p"
        composeTestRule.onNodeWithText("720p").assertIsDisplayed()
        composeTestRule.onNodeWithText("1080p").assertIsDisplayed().performClick()

        // Verify androidx.lifecycle.ViewModel call
        verify { mockViewModel.selectVideoQuality("q2") }

        // Verify dialog is dismissed
        composeTestRule.onNodeWithText("Select Quality").assertDoesNotExist()
    }

    @org.junit.Test
    fun trackSelectionDialog_dismissRequest_closesDialog() {
        isCastingFlow.value = false
        playerUiStateFlow.value = PlayerControlsState(showControls = true, availableSubtitles = kotlin.collections.listOf(com.lagradost.cloudstream3.ui.player.SubtitleTrack("sub1", "English", "", "")))
        every { mockViewModel.getExoPlayerInstance() } returns mockk(relaxed = true)
        setPlayerScreenContent()

        // Open subtitle dialog
        val subtitlesButton = composeTestRule.onNode(hasText("Subtitles", substring = true, ignoreCase = true) or hasContentDescription("Subtitles", ignoreCase = true), useUnmergedTree = true)
        subtitlesButton.performClick()
        composeTestRule.onNodeWithText("Select Subtitle").assertIsDisplayed()

        // Simulate dismiss request (e.g., back press or click outside if dialog is designed that way)
        // The TrackSelectionDialog takes an onDismissRequest lambda.
        // We can't directly simulate a click outside easily without knowing dialog's properties.
        // A back press is a common way to dismiss.
        composeTestRule.performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Escape) } // or Key.Back if on Android device
        composeTestRule.waitForIdle()


        // Verify dialog is dismissed
        composeTestRule.onNodeWithText("Select Subtitle").assertDoesNotExist()
        verify(exactly = 0) { mockViewModel.selectSubtitleTrack(any()) } // Ensure no selection was made
    }


    // kotlin.TODO: Add tests for:
    // - Seek bar interaction (if possible to mock/verify VM calls).
}
