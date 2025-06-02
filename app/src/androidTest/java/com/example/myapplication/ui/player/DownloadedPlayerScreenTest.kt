package com.example.myapplication.ui.player


// androidx.media3.ui.PlayerView is not directly needed for testTag based assertion

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class DownloadedPlayerScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    @org.junit.Test
    fun downloadedPlayerScreen_displaysVideoPlayer() {
        val dummyVideoUri = android.net.Uri.parse("file:///dev/null")

        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DownloadedPlayerScreen(videoUri = dummyVideoUri)
            }
        }

        // Verify that the androidx.compose.ui.viewinterop.AndroidView with the specific testTag is part of the composition.
        composeTestRule.onNodeWithTag("VideoPlayerAndroidView").assertExists()
    }
}
