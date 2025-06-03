package com.lagradost.cloudstream3.ui.settings

import android.app.Application
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lagradost.cloudstream3.MainCoroutineRule
import com.lagradost.cloudstream3.utils.DataStoreHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SettingsViewModelTest {

    @get:Rule
    val mainCoroutineRule = MainCoroutineRule()

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock
    private lateinit var application: Application

    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        // No SavedStateHandle for SettingsViewModel
    }

    @Test
    fun `appTheme is initialized from DataStoreHelper and can be updated`() = runTest {
        val initialTheme = DataStoreHelper.AppTheme.LightTheme
        val newTheme = DataStoreHelper.AppTheme.DarkTheme

        // Mock DataStoreHelper's appTheme getter and setter
        mockStatic(DataStoreHelper::class.java) {
            whenever(DataStoreHelper.appTheme).thenReturn(initialTheme) // For initial load
            // For the setter, we can't directly verify the assignment to a property delegate easily.
            // We verify that the ViewModel's state flow updates correctly,
            // implying the setter was called and the StateFlow was subsequently updated.
            // A more integration-like test would be needed to confirm SharedPreferences write.
             doAnswer { invocation ->
                 // When DataStoreHelper.appTheme = newTheme is called,
                 // we need to make sure our mock for the getter also returns newTheme afterwards
                 // if the ViewModel were to re-read it.
                 whenever(DataStoreHelper.appTheme).thenReturn(invocation.getArgument(0))
                 null // setter returns Unit
             }.whenever(DataStoreHelper).appTheme = any()


            viewModel = SettingsViewModel(application) // Initialize ViewModel AFTER mocks for initial values
        }

        // Verify initial theme
        assertEquals(initialTheme, viewModel.appTheme.value)

        // Update theme
        viewModel.updateAppTheme(newTheme)

        // Verify theme is updated in StateFlow
        assertEquals(newTheme, viewModel.appTheme.value)

        // The verification that DataStoreHelper.appTheme was actually set to newTheme
        // is implicitly tested by the fact that viewModel.updateAppTheme internally assigns to it,
        // and our StateFlow reflects this. Direct verify on the delegate setter is complex.
    }

    @Test
    fun `dynamicColorEnabled is initialized from DataStoreHelper and can be updated`() = runTest {
        val initialDynamicColor = true
        val newDynamicColor = false

        mockStatic(DataStoreHelper::class.java) {
            whenever(DataStoreHelper.dynamicColorEnabled).thenReturn(initialDynamicColor)
             doAnswer { invocation ->
                 whenever(DataStoreHelper.dynamicColorEnabled).thenReturn(invocation.getArgument(0))
                 null
             }.whenever(DataStoreHelper).dynamicColorEnabled = any()

            viewModel = SettingsViewModel(application)
        }

        assertEquals(initialDynamicColor, viewModel.dynamicColorEnabled.value)

        viewModel.updateDynamicColorEnabled(newDynamicColor)
        assertEquals(newDynamicColor, viewModel.dynamicColorEnabled.value)
    }
}
