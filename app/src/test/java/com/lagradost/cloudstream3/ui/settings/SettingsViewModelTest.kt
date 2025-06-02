package com.lagradost.cloudstream3.ui.settings

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.utils.DataStoreHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner

@ExperimentalCoroutinesApi
@RunWith(MockitoJUnitRunner::class)
class SettingsViewModelTest {

    // Rule for LiveData and other Architecture Components
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    // Test dispatcher for coroutines
    private val testDispatcher = StandardTestDispatcher()

    @Mock
    private lateinit var mockApplication: Application

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockSharedPreferences: SharedPreferences

    @Mock
    private lateinit var mockEditor: SharedPreferences.Editor

    private lateinit var viewModel: SettingsViewModel

    // Original DataStoreHelper values to restore
    private var originalAppTheme: DataStoreHelper.AppTheme? = null
    private var originalDynamicColorEnabled: Boolean? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Mock Application context and SharedPreferences
        `when`(mockApplication.applicationContext).thenReturn(mockContext)
        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockSharedPreferences)
        `when`(mockSharedPreferences.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)
        `when`(mockEditor.putBoolean(anyString(), anyBoolean())).thenReturn(mockEditor)
        // `when`(mockEditor.remove(anyString())).thenReturn(mockEditor) // For removeKey if needed

        // Set AcraApplication context
        AcraApplication.context = mockContext

        // Store original DataStoreHelper values before each test
        // This is tricky because DataStoreHelper reads directly. We'll set known defaults.
        // We assume DataStoreHelper will use our mocked SharedPreferences for its operations.
        // Set default return values for SharedPreferences.getString/getBoolean
        // These represent the "default" state before ViewModel initialization or any updates.
        // DataStoreHelper.AppTheme.SystemDefault.name
        `when`(mockSharedPreferences.getString(endsWith("app_theme"), eq(DataStoreHelper.AppTheme.SystemDefault.name)))
            .thenReturn(DataStoreHelper.AppTheme.SystemDefault.name)
        // default true for dynamicColorEnabled
        `when`(mockSharedPreferences.getBoolean(endsWith("dynamic_color_enabled"), eq(true)))
            .thenReturn(true)


        // Initialize ViewModel AFTER setting up mocks for DataStoreHelper's dependencies
        viewModel = SettingsViewModel(mockApplication)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        // It's good practice to clear mocks if they are reused across tests,
        // but MockitoJUnitRunner typically handles this.
        // Reset AcraApplication.context if it affects other tests (though in unit tests, it shouldn't)
        AcraApplication.context = null
    }

    @Test
    fun `initializes with default app theme and dynamic color settings`() = runTest(testDispatcher) {
        // ViewModel initializes its StateFlows using DataStoreHelper values in its constructor.
        // DataStoreHelper reads from SharedPreferences.
        // Check that the initial values match what DataStoreHelper would load (our mocked defaults).

        assertEquals(DataStoreHelper.AppTheme.SystemDefault, viewModel.appTheme.first())
        assertEquals(true, viewModel.dynamicColorEnabled.first())
    }

    @Test
    fun `updateAppTheme updates DataStoreHelper and StateFlow`() = runTest(testDispatcher) {
        val newTheme = DataStoreHelper.AppTheme.LightTheme

        // Mock SharedPreferences to return the new value after it's set
        `when`(mockSharedPreferences.getString(endsWith("app_theme"), anyString()))
            .thenReturn(newTheme.name)

        viewModel.updateAppTheme(newTheme)

        // Verify DataStoreHelper was updated (i.e., SharedPreferences.edit().putString() was called)
        // The key for appTheme is "0/app_theme" (assuming currentAccount is "0")
        // We need to ensure the delegate's key construction logic is matched or use a flexible matcher.
        verify(mockEditor).putString(argThat { key -> key.endsWith("app_theme") }, eq(newTheme.name))
        verify(mockEditor).apply() // or commit() depending on AcraApplication's implementation

        // Verify StateFlow in ViewModel is updated
        assertEquals(newTheme, viewModel.appTheme.first())
    }

    @Test
    fun `updateDynamicColorEnabled updates DataStoreHelper and StateFlow`() = runTest(testDispatcher) {
        val newValue = false

        // Mock SharedPreferences to return the new value after it's set
        `when`(mockSharedPreferences.getBoolean(endsWith("dynamic_color_enabled"), anyBoolean()))
            .thenReturn(newValue)

        viewModel.updateDynamicColorEnabled(newValue)

        // Verify DataStoreHelper was updated
        verify(mockEditor).putBoolean(argThat { key -> key.endsWith("dynamic_color_enabled") }, eq(newValue))
        verify(mockEditor).apply() // or commit()

        // Verify StateFlow in ViewModel is updated
        assertEquals(newValue, viewModel.dynamicColorEnabled.first())
    }

    @Test
    fun `updateAppTheme to DarkTheme updates correctly`() = runTest(testDispatcher) {
        val newTheme = DataStoreHelper.AppTheme.DarkTheme
        `when`(mockSharedPreferences.getString(endsWith("app_theme"), anyString()))
            .thenReturn(newTheme.name)

        viewModel.updateAppTheme(newTheme)
        verify(mockEditor).putString(argThat { key -> key.endsWith("app_theme") }, eq(newTheme.name))
        verify(mockEditor).apply()
        assertEquals(newTheme, viewModel.appTheme.first())
    }
}
