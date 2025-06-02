package com.example.myapplication.ui.controller



@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ControllerScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    @org.junit.Test
    fun controllerScreen_displaysPlaceholderTextAndTopBar() {
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                // androidx.lifecycle.ViewModel is default as it's empty and not used by this placeholder screen test
                ControllerScreen()
            }
        }

        // Check androidx.compose.material3.TopAppBar title
        composeTestRule.onNodeWithText("Controller (Placeholder)").assertIsDisplayed()

        // Check for placeholder text
        composeTestRule.onNodeWithText("This is a placeholder for the Controller Screen.", substring = true).assertIsDisplayed()
    }
}
