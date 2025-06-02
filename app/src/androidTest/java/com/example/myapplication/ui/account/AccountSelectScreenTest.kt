package com.example.myapplication.ui.account

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class AccountSelectScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Mock ViewModel for testing the screen in isolation if needed,
    // but for this test, we'll use the actual ViewModel to ensure integration.
    // For more complex ViewModels, mocking is often preferred for UI tests.

    @Test
    fun accountSelectScreen_displaysAccountsAndTopBar() {
        composeTestRule.setContent {
            CloudstreamTheme {
                AccountSelectScreen(
                    viewModel = AccountSelectViewModel(), // Using actual ViewModel
                    onAccountSelected = {},
                    onAddNewAccount = {}
                )
            }
        }

        // Check TopAppBar title
        composeTestRule.onNodeWithText("Select Account").assertIsDisplayed()

        // Check for placeholder account items
        // These texts come from the default AccountSelectViewModel behavior
        composeTestRule.onNodeWithText("User Alpha").assertIsDisplayed()
        composeTestRule.onNodeWithText("User Beta").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add New Account").assertIsDisplayed()
    }

    @Test
    fun accountSelectScreen_callsOnAccountSelected_whenNormalAccountClicked() {
        val selectedAccountId = AtomicReference<String>()
        val onAccountSelectedCalled = AtomicBoolean(false)

        composeTestRule.setContent {
            CloudstreamTheme {
                AccountSelectScreen(
                    viewModel = AccountSelectViewModel(),
                    onAccountSelected = { id ->
                        selectedAccountId.set(id)
                        onAccountSelectedCalled.set(true)
                    },
                    onAddNewAccount = {}
                )
            }
        }

        composeTestRule.onNodeWithText("User Alpha").performClick()

        assert(onAccountSelectedCalled.get()) { "onAccountSelected callback was not called for User Alpha" }
        assertEquals("1", selectedAccountId.get()) // Assuming "User Alpha" has ID "1"
    }

    @Test
    fun accountSelectScreen_callsOnAddNewAccount_whenAddAccountClicked() {
        val onAddNewAccountCalled = AtomicBoolean(false)

        composeTestRule.setContent {
            CloudstreamTheme {
                AccountSelectScreen(
                    viewModel = AccountSelectViewModel(),
                    onAccountSelected = {},
                    onAddNewAccount = {
                        onAddNewAccountCalled.set(true)
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("Add New Account").performClick()

        assert(onAddNewAccountCalled.get()) { "onAddNewAccount callback was not called" }
    }
}
