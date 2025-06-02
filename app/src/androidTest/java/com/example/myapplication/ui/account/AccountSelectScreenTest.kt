package com.example.myapplication.ui.account



@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class AccountSelectScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    // Mock androidx.lifecycle.ViewModel for testing the screen in isolation if needed,
    // but for this test, we'll use the actual androidx.lifecycle.ViewModel to ensure integration.
    // For more complex ViewModels, mocking is often preferred for UI tests.

    @org.junit.Test
    fun accountSelectScreen_displaysAccountsAndTopBar() {
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                AccountSelectScreen(
                    viewModel = AccountSelectViewModel(), // Using actual androidx.lifecycle.ViewModel
                    onAccountSelected = {},
                    onAddNewAccount = {}
                )
            }
        }

        // Check androidx.compose.material3.TopAppBar title
        composeTestRule.onNodeWithText("Select Account").assertIsDisplayed()

        // Check for placeholder account items
        // These texts come from the default AccountSelectViewModel behavior
        composeTestRule.onNodeWithText("User Alpha").assertIsDisplayed()
        composeTestRule.onNodeWithText("User Beta").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add New Account").assertIsDisplayed()
    }

    @org.junit.Test
    fun accountSelectScreen_callsOnAccountSelected_whenNormalAccountClicked() {
        val selectedAccountId = java.util.concurrent.atomic.AtomicReference<kotlin.String>()
        val onAccountSelectedCalled = java.util.concurrent.atomic.AtomicBoolean(false)

        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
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

        kotlin.assert(onAccountSelectedCalled.get()) { "onAccountSelected callback was not called for User Alpha" }
        assertEquals("1", selectedAccountId.get()) // Assuming "User Alpha" has ID "1"
    }

    @org.junit.Test
    fun accountSelectScreen_callsOnAddNewAccount_whenAddAccountClicked() {
        val onAddNewAccountCalled = java.util.concurrent.atomic.AtomicBoolean(false)

        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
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

        kotlin.assert(onAddNewAccountCalled.get()) { "onAddNewAccount callback was not called" }
    }
}
