package com.lagradost.cloudstream3.ui.player.composables

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.lagradost.cloudstream3.ui.player.PlayerControlsState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28]) // Configure Robolectric as needed
class PlayerControlsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `PlayerControls displays Play icon when not playing`() {
        val initialState = PlayerControlsState(isPlaying = false)
        composeTestRule.setContent {
            PlayerControls(
                state = initialState,
                onPlayPauseToggle = {},
                onSeek = {},
                onFullscreenToggle = {},
                onOpenSubtitleSelection = {},
                onOpenQualitySelection = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("Play").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Pause").assertDoesNotExist()
    }

    @Test
    fun `PlayerControls displays Pause icon when playing`() {
        val initialState = PlayerControlsState(isPlaying = true)
        composeTestRule.setContent {
            PlayerControls(
                state = initialState,
                onPlayPauseToggle = {},
                onSeek = {},
                onFullscreenToggle = {},
                onOpenSubtitleSelection = {},
                onOpenQualitySelection = {}
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Play").assertDoesNotExist()
    }

    // TODO: Add more tests for slider, time display, button clicks (may require more complex setup or test doubles)
}
