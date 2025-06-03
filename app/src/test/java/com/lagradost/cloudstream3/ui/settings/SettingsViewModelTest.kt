package com.lagradost.cloudstream3.ui.settings

import android.app.Application
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class SettingsViewModelTest {

    // Rule for LiveData and other Architecture Components
    @get:Rule
    var instantExecutorRule = InstantTaskExecutorRule()

    // Test dispatcher for coroutines
    private val testDispatcher = UnconfinedTestDispatcher() // Changed from TestCoroutineDispatcher

    private lateinit var viewModel: SettingsViewModel
    private lateinit var application: Application

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true) // Mock Application context
        viewModel = SettingsViewModel(application)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadExtensions populates extensions list with placeholder data`() = runTest {
        // Action: loadExtensions is called in init, but we can call it again to be explicit
        viewModel.loadExtensions()

        // Assertion
        val extensions = viewModel.extensions.value
        assertFalse("Extensions list should not be empty after loading", extensions.isEmpty())
        assertEquals("Should load 3 placeholder extensions", 3, extensions.size)
        assertEquals("Example Extension 1", extensions[0].name)
    }

    @Test
    fun `refreshExtensions reloads placeholder data`() = runTest {
        // Initial load
        viewModel.loadExtensions()
        val initialExtensions = viewModel.extensions.value

        // Action
        viewModel.refreshExtensions()
        val refreshedExtensions = viewModel.extensions.value

        // Assertion
        assertEquals("Refreshed extensions should be the same as initial for placeholder", initialExtensions, refreshedExtensions)
        assertEquals(3, refreshedExtensions.size)
    }

    @Test
    fun `toggleExtension logs action and updates list (placeholder behavior)`() = runTest {
        viewModel.loadExtensions()
        val initialExtensions = viewModel.extensions.value
        val extensionToToggle = initialExtensions.first().name

        // Action
        viewModel.toggleExtension(extensionToToggle, false) // Example: disable first extension

        // Assertion (Placeholder: verify log or if state would change with real logic)
        // For now, we can't easily verify Log.d output here without more complex test setup.
        // We also know the placeholder toggleExtension doesn't change the list state.
        // If it did, we would assert the change here.
        // This test primarily ensures the function runs without crashing with placeholder.
        val currentExtensions = viewModel.extensions.value
        assertEquals("Extensions list should remain unchanged with placeholder toggle logic", initialExtensions, currentExtensions)
    }
    
    @Test
    fun `initial extensionErrors state is null`() {
        assertNull("Initially, extensionErrors should be null", viewModel.extensionErrors.value)
    }

    // Add more tests here if the placeholder logic for errors was more complex
    // e.g., a test for _extensionErrors.value = "Some error" in loadExtensions if it could fail.
}
