package com.oxygenupdater.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.junit.Rule

class GenericListItemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun genericListItem_displaysTitle() {
        val titleText = "Test Title"

        composeTestRule.setContent {
            GenericListItem(
                title = { Text(titleText) }
            )
        }

        composeTestRule.onNodeWithText(titleText).assertIsDisplayed()
    }
}
