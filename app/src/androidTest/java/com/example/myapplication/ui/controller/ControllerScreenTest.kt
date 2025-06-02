package com.example.myapplication.ui.controller

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ControllerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun controllerScreen_displaysPlaceholderTextAndTopBar() {
        composeTestRule.setContent {
            CloudstreamTheme {
                // ViewModel is default as it's empty and not used by this placeholder screen test
                ControllerScreen()
            }
        }

        // Check TopAppBar title
        composeTestRule.onNodeWithText("Controller (Placeholder)").assertIsDisplayed()

        // Check for placeholder text
        composeTestRule.onNodeWithText("This is a placeholder for the Controller Screen.", substring = true).assertIsDisplayed()
    }
}
