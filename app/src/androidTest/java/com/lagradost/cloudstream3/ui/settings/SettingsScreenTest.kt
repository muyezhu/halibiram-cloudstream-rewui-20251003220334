package com.lagradost.cloudstream3.ui.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.junit.Test

import androidx.compose.material3.Switch
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import com.lagradost.cloudstream3.utils.DataStoreHelper
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for [SettingsScreen].
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockViewModel: SettingsViewModel
    private lateinit var mockNavController: NavHostController

    private lateinit var appThemeStateFlow: MutableStateFlow<DataStoreHelper.AppTheme>
    private lateinit var dynamicColorEnabledStateFlow: MutableStateFlow<Boolean>

    @Before
    fun setUp() {
        appThemeStateFlow = MutableStateFlow(DataStoreHelper.AppTheme.SystemDefault)
        dynamicColorEnabledStateFlow = MutableStateFlow(true)

        mockViewModel = mockk(relaxed = true) {
            every { appTheme } returns appThemeStateFlow
            every { dynamicColorEnabled } returns dynamicColorEnabledStateFlow
            every { updateAppTheme(any()) } answers { theme -> appThemeStateFlow.value = theme.invocation.args[0] as DataStoreHelper.AppTheme }
            every { updateDynamicColorEnabled(any()) } answers { enabled -> dynamicColorEnabledStateFlow.value = enabled.invocation.args[0] as Boolean }
        }

        mockNavController = mockk(relaxed = true) {
            every { popBackStack() } returns true // Simulate successful pop
        }
    }

    private fun setSettingsScreenContent() {
        composeTestRule.setContent {
            CloudstreamTheme {
                SettingsScreen(
                    navController = mockNavController,
                    viewModel = mockViewModel
                )
            }
        }
    }

    @Test
    fun settingsScreen_initialDisplay_showsCorrectValues() {
        appThemeStateFlow.value = DataStoreHelper.AppTheme.LightTheme
        dynamicColorEnabledStateFlow.value = false
        setSettingsScreenContent()

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed() // TopAppBar title

        // Check Theme setting display
        composeTestRule.onNodeWithText("Theme").assertIsDisplayed()
        composeTestRule.onNodeWithText("Light Theme", substring = true).assertIsDisplayed() // Description for LightTheme

        // Check Dynamic Color setting display
        composeTestRule.onNodeWithText("Dynamic Color").assertIsDisplayed()
        composeTestRule.onNode(isToggleable() and has irmãOf(hasText("Dynamic Color"))).assertIsOff()
    }

    @Test
    fun topAppBar_backButtonClick_callsNavController() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        verify { mockNavController.popBackStack() }
    }

    @Test
    fun dynamicColorSwitch_interaction_updatesViewModelAndUI() {
        dynamicColorEnabledStateFlow.value = false // Initial state
        setSettingsScreenContent()

        val dynamicColorSwitchNode = composeTestRule.onNode(isToggleable() and has irmãOf(hasText("Dynamic Color")))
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

    @Test
    fun themeSetting_click_opensThemeSelectionDialog() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithText("Theme").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertIsDisplayed() // Dialog title
    }

    @Test
    fun themeSelectionDialog_displaysThemes_selectsThemeAndDismisses() {
        appThemeStateFlow.value = DataStoreHelper.AppTheme.SystemDefault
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
        verify { mockViewModel.updateAppTheme(DataStoreHelper.AppTheme.DarkTheme) }
        composeTestRule.waitForIdle()
        // Dialog should be dismissed after selection
        composeTestRule.onNodeWithText("Select Theme").assertDoesNotExist()
        // Verify main screen updates
        composeTestRule.onNodeWithText("Dark Theme", substring = true).assertIsDisplayed() // Description on main screen
    }

    @Test
    fun themeSelectionDialog_cancelButton_dismissesDialog() {
        setSettingsScreenContent()
        composeTestRule.onNodeWithText("Theme").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertIsDisplayed()

        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.onNodeWithText("Select Theme").assertDoesNotExist()
        verify(exactly = 0) { mockViewModel.updateAppTheme(any()) } // Ensure theme wasn't updated
    }
}
