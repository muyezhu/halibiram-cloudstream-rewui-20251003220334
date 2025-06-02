package com.example.myapplication.ui.player

import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
// androidx.media3.ui.PlayerView is not directly needed for testTag based assertion
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadedPlayerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun downloadedPlayerScreen_displaysVideoPlayer() {
        val dummyVideoUri = Uri.parse("file:///dev/null")

        composeTestRule.setContent {
            CloudstreamTheme {
                DownloadedPlayerScreen(videoUri = dummyVideoUri)
            }
        }

        // Verify that the AndroidView with the specific testTag is part of the composition.
        composeTestRule.onNodeWithTag("VideoPlayerAndroidView").assertExists()
    }
}
