package com.lagradost.cloudstream3.ui.player

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.utils.CastHelper
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Mock dependencies for PlayerViewModel
    // It's better to use a TestPlayerViewModel or a factory if PlayerViewModel has complex dependencies.
    // For this placeholder, we mock its direct dependencies.
    private val mockApplication: Application = mockk(relaxed = true)
    private val mockSavedStateHandle: SavedStateHandle = mockk(relaxed = true)
    private val mockCastHelper: CastHelper = mockk(relaxed = true) {
        // Mock CastHelper's status flow if it's collected during ViewModel init or early on
        coEvery { castStatus } returns MutableStateFlow(CastHelper.CastStatus())
    }


    // This is a simplified way to provide PlayerViewModel.
    // In a real app, you might use Hilt for DI and test with HiltAndroidRule.
    private fun getTestViewModel(): PlayerViewModel {
        return PlayerViewModel(mockApplication, mockSavedStateHandle, mockCastHelper)
    }

    private fun launchPlayerScreen(
        viewModel: PlayerViewModel,
        onEnterPiPMode: () -> Unit = {}
    ) {
        // Simulate initial state required by PlayerScreen
        // This setup should ideally be part of the ViewModel's initial state for testing.
        // Forcing state like this can make tests brittle if ViewModel initialization changes.
        if (viewModel.uiState.value.availableSubtitles.isEmpty()) {
             val initialSubtitleTracks = listOf(
                SubtitleTrack("off", "Off", "", ""),
                SubtitleTrack("en", "English", "", ""),
                SubtitleTrack("es", "Spanish", "", "")
            )
            viewModel.uiState.value = viewModel.uiState.value.copy(
                availableSubtitles = initialSubtitleTracks,
                title = "Test Video" // PlayerScreen might expect a title
            )
        }


        composeTestRule.setContent {
            PlayerScreen(
                playerViewModel = viewModel,
                onNavigateBack = { }, // No-op
                onEnterPiPMode = onEnterPiPMode
            )
        }
    }

    @Test
    fun subtitleButton_IsDisplayed_And_OpensDialog_ShowingOptions() {
        val viewModel = getTestViewModel()
        launchPlayerScreen(viewModel)

        // Check if subtitle button is displayed
        composeTestRule.onNodeWithContentDescription("Subtitles", useUnmergedTree = true).assertIsDisplayed()

        // Click the subtitle button
        composeTestRule.onNodeWithContentDescription("Subtitles", useUnmergedTree = true).performClick()

        // Check if the dialog appears by verifying some of its content
        composeTestRule.onNodeWithText("Select Subtitle", useUnmergedTree = true).assertIsDisplayed() // Dialog title
        composeTestRule.onNodeWithText("Off", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("English", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Spanish", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun pipButton_IsDisplayed_And_CallsLambdaOnClick() {
        val viewModel = getTestViewModel()
        var pipModeAttempted = false
        val onEnterPiPLambda = { pipModeAttempted = true }

        launchPlayerScreen(viewModel, onEnterPiPMode = onEnterPiPLambda)

        // Check if PiP button is displayed
        composeTestRule.onNodeWithContentDescription("Picture-in-Picture", useUnmergedTree = true).assertIsDisplayed()

        // Click the PiP button
        composeTestRule.onNodeWithContentDescription("Picture-in-Picture", useUnmergedTree = true).performClick()

        // Verify the lambda was called
        assertTrue("onEnterPiPMode lambda should have been called", pipModeAttempted)
    }

    @Test
    fun selectingSubtitle_UpdatesViewModelState_AndDismissesDialog() {
        val viewModel = getTestViewModel()
        // Ensure specific subtitles are present for selection
         val initialSubtitleTracks = listOf(
            SubtitleTrack("off", "Off", "", ""),
            SubtitleTrack("en", "English", "", ""),
            SubtitleTrack("fr", "French", "", "")
        )
        viewModel.uiState.value = viewModel.uiState.value.copy(
            availableSubtitles = initialSubtitleTracks,
            title = "Test Video"
        )

        launchPlayerScreen(viewModel)

        // Open subtitle dialog
        composeTestRule.onNodeWithContentDescription("Subtitles", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithText("Select Subtitle", useUnmergedTree = true).assertIsDisplayed() // Dialog shown

        // Select "French"
        composeTestRule.onNodeWithText("French", useUnmergedTree = true).performClick()

        // Verify ViewModel state update
        assertEquals("fr", viewModel.uiState.value.selectedSubtitleTrackId)

        // Verify dialog is dismissed (e.g., title is no longer present)
        composeTestRule.onNodeWithText("Select Subtitle", useUnmergedTree = true).assertDoesNotExist()
    }
}
