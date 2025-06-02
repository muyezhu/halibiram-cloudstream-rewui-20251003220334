package com.lagradost.cloudstream3.ui.settings




/**
 * UI tests for [SettingsScreen].
 */
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class SettingsScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    private lateinit var mockViewModel: SettingsViewModel
    private lateinit var mockNavController: androidx.navigation.NavHostController

    private lateinit var appThemeStateFlow: kotlinx.coroutines.flow.MutableStateFlow<com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme>
    private lateinit var dynamicColorEnabledStateFlow: kotlinx.coroutines.flow.MutableStateFlow<kotlin.Boolean>

    @org.junit.Before
    fun setUp() {
        appThemeStateFlow = kotlinx.coroutines.flow.MutableStateFlow(com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme.SystemDefault)
        dynamicColorEnabledStateFlow = kotlinx.coroutines.flow.MutableStateFlow(true)

        mockViewModel = mockk(relaxed = true) {
            every { appTheme } returns appThemeStateFlow
            every { dynamicColorEnabled } returns dynamicColorEnabledStateFlow
            every { updateAppTheme(any()) } answers { theme -> appThemeStateFlow.value = theme.invocation.args[0] as com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme }
            every { updateDynamicColorEnabled(any()) } answers { enabled -> dynamicColorEnabledStateFlow.value = enabled.invocation.args[0] as kotlin.Boolean }
        }

        mockNavController = mockk(relaxed = true) {
            every { popBackStack() } returns true // Simulate successful pop
        }
    }

    private fun setSettingsScreenContent() {
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                SettingsScreen(
                    navController = mockNavController,
                    viewModel = mockViewModel
                )
            }
        }
    }

    @org.junit.Test
    fun settingsScreen_initialDisplay_showsCorrectValues() {
        appThemeStateFlow.value = com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme.LightTheme
        dynamicColorEnabledStateFlow.value = false
        setSettingsScreenContent()

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed() // androidx.compose.material3.TopAppBar title

        // Check Theme setting display
        composeTestRule.onNodeWithText("Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Light Theme", substring = true).assertIsDisplayed() // Description for LightTheme

        // Check Dynamic android.graphics.Color setting display
        composeTestRule.onNodeWithText("Dynamic android.graphics.Color").assertIsDisplayed()
        composeTestRule.onNode(isToggleable() and hasSibling(hasText("Dynamic android.graphics.Color"))).assertIsOff()
    }

    @org.junit.Test
    fun topAppBar_backButtonClick_callsNavController() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        verify { mockNavController.popBackStack() }
    }

    @org.junit.Test
    fun dynamicColorSwitch_interaction_updatesViewModelAndUI() {
        dynamicColorEnabledStateFlow.value = false // Initial state
        setSettingsScreenContent()

        val dynamicColorSwitchNode = composeTestRule.onNode(isToggleable() and hasSibling(hasText("Dynamic android.graphics.Color")))
        dynamicColorSwitchNode.assertIsOff()

        // Click to enable
        dynamicColorSwitchNode.performClick()
        verify { mockViewModel.updateDynamicColorEnabled(true) }
        composeTestRule.waitForIdle() // Allow state to propagate
        dynamicColorSwitchNode.assertIsOn() // Check UI update

        // Click to disable
        dynamicColorSwitchNode.performClick()
        verify { mockViewModel.updateDynamicColorEnabled(false) }
        composeTestRule.waitForIdle()
        dynamicColorSwitchNode.assertIsOff()
    }

    @org.junit.Test
    fun themeSetting_click_opensThemeSelectionDialog() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithText("Theme").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertIsDisplayed() // Dialog title
    }

    @org.junit.Test
    fun themeSelectionDialog_displaysThemes_selectsThemeAndDismisses() {
        appThemeStateFlow.value = com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme.SystemDefault
        setSettingsScreenContent()

        // Open dialog
        composeTestRule.onNodeWithText("Theme").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertIsDisplayed()

        // Verify SystemDefault is initially selected (its RadioButton is selected)
        composeTestRule.onNode(hasText("System Default") and hasParent(hasClickAction()))
            .onChild() // Assuming RadioButton is a child of the clickable Row
            .assertIsSelected()

        // Select DarkTheme
        composeTestRule.onNodeWithText("Dark Theme", substring = true).performClick() // Click the row containing the text
        verify { mockViewModel.updateAppTheme(com.lagradost.cloudstream3.utils.DataStoreHelper.AppTheme.DarkTheme) }
        composeTestRule.waitForIdle()
        // Dialog should be dismissed after selection
        composeTestRule.onNodeWithText("Select Theme").assertDoesNotExist()
        // Verify main screen updates
        composeTestRule.onNodeWithText("Dark Theme", substring = true).assertIsDisplayed() // Description on main screen
    }

    @org.junit.Test
    fun themeSelectionDialog_cancelButton_dismissesDialog() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithText("Theme").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertDoesNotExist()
        verify(exactly = 0) { mockViewModel.updateAppTheme(any()) } // Ensure theme wasn't updated
    }
}
