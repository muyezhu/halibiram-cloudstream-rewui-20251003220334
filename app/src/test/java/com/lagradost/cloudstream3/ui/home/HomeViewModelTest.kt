package com.lagradost.cloudstream3.ui.home

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Captor
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class) // Using Robolectric for Android classes like Uri, Intent
@Config(sdk = [28]) // Configure Robolectric SDK if needed
class HomeViewModelTest {

    // Rule for LiveData and other Architecture Components
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    // Test dispatcher for coroutines
    private val testDispatcher = UnconfinedTestDispatcher() // StandardTestDispatcher() can also be used

    @Mock
    private lateinit var mockApplication: Application

    @Mock
    private lateinit var mockContext: Context // For general context needs

    @Mock
    private lateinit var mockClipboardManager: ClipboardManager

    @Captor
    private lateinit var intentCaptor: ArgumentCaptor<Intent>

    @Captor
    private lateinit var clipDataCaptor: ArgumentCaptor<ClipData>

    private lateinit var viewModel: HomeViewModel

    // Using StandardTestDispatcher for more control over coroutine execution timing
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher) // Set the main dispatcher

        // Mock Application context
        `when`(mockApplication.applicationContext).thenReturn(mockContext)
        `when`(mockApplication.getString(anyInt())).thenReturn("Mocked String") // Generic string mock

        // Mock getSystemService for ClipboardManager
        `when`(mockContext.getSystemService(Context.CLIPBOARD_SERVICE)).thenReturn(mockClipboardManager)
        `when`(mockApplication.getSystemService(Context.CLIPBOARD_SERVICE)).thenReturn(mockClipboardManager)


        // Mock startActivity and other context methods if directly used by viewModel
        // For Intent starting, we will use `mockkStatic(Intent::class)` or verify calls on context
        // For Uri.parse, Robolectric handles it.

        // Suppress Looper errors from Robolectric if any related to intent creation
        // Mock Looper only if strictly necessary, Robolectric usually handles this.
        // mockkStatic(android.os.Looper::class)
        // every { android.os.Looper.getMainLooper() } returns mockk(relaxed = true)
        // every { android.os.Looper.myLooper() } returns mockk(relaxed = true)

        // ViewModel initialized here, init block will run.
        viewModel = HomeViewModel(mockApplication)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain() // Reset the main dispatcher
        // unmockkStatic(android.os.Looper::class) // Unmock Looper if it was mocked
    }

    // --- UI State Tests ---

    @Test
    fun `initial uiState is loading then loads data`() = runTest(testDispatcher) {
        // ViewModel is initialized in setUp, loadHomeScreenData is called in init.
        // The initial state before delay should be loading=true
        assertEquals(true, viewModel.uiState.value.isLoading)

        // Advance time to allow the simulated network delay in loadHomeScreenData to complete
        advanceUntilIdle() // This executes tasks scheduled on the dispatcher

        val state = viewModel.uiState.first()
        assertEquals(false, state.isLoading)
        assertNotNull(state.homeLists)
        assertTrue(state.homeLists.isNotEmpty())
        assertEquals("Trending Movies", state.homeLists[0].title)
        assertNull(state.error)
    }

    @Test
    fun `refresh updates uiState to loading then reloads data`() = runTest(testDispatcher) {
        // Initial load
        advanceUntilIdle()
        var state = viewModel.uiState.first()
        assertEquals(false, state.isLoading) // Ensure initial load is complete

        // Trigger refresh
        viewModel.refresh()

        // State should immediately be loading=true
        state = viewModel.uiState.first()
        assertEquals(true, state.isLoading)

        // Advance time for the reload
        advanceUntilIdle()

        // State should be updated with new data (or same placeholder data in this case)
        state = viewModel.uiState.first()
        assertEquals(false, state.isLoading)
        assertTrue(state.homeLists.isNotEmpty())
        assertEquals("Trending Movies", state.homeLists[0].title)
        assertNull(state.error)
    }


    // --- playInExternalApp Tests ---

    @Test
    fun `playInExternalApp successfully starts activity`() = runTest(testDispatcher) {
        val contentUriString = "content://media/video.mp4"
        val mockUri = mockk<Uri>() // Mock Uri if its methods are called, else Robolectric can handle simple parse
        mockkStatic(Uri::class)
        every { Uri.parse(contentUriString) } returns mockUri

        // Use an ArgumentCaptor on the mockContext passed to the Application
        `when`(mockContext.startActivity(any(Intent::class.java))).thenAnswer { } // Do nothing for startActivity

        viewModel.playInExternalApp(contentUriString)
        advanceUntilIdle() // Ensure coroutine completes

        verify(mockContext).startActivity(intentCaptor.capture())
        val intent = intentCaptor.value
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(mockUri, intent.data)
        assertEquals("video/*", intent.type)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        assertEquals(HomeViewModel.PlayInExternalAppState.Success, viewModel.playInExternalAppState.first())
    }

    @Test
    fun `playInExternalApp handles ActivityNotFoundException`() = runTest(testDispatcher) {
        val contentUriString = "content://error"
        val mockUri = mockk<Uri>()
        mockkStatic(Uri::class)
        every { Uri.parse(contentUriString) } returns mockUri

        `when`(mockContext.startActivity(any(Intent::class.java))).thenThrow(ActivityNotFoundException())

        viewModel.playInExternalApp(contentUriString)
        advanceUntilIdle()

        val state = viewModel.playInExternalAppState.first()
        assertTrue(state is HomeViewModel.PlayInExternalAppState.Error)
        assertEquals("No external app found to play the video.", (state as HomeViewModel.PlayInExternalAppState.Error).message)
    }

    @Test
    fun `resetPlayInExternalAppState resets state to Idle`() = runTest(testDispatcher) {
        // First, set a non-idle state
        `when`(mockContext.startActivity(any(Intent::class.java))).thenThrow(ActivityNotFoundException())
        viewModel.playInExternalApp("uri")
        advanceUntilIdle()
        assertNotEquals(HomeViewModel.PlayInExternalAppState.Idle, viewModel.playInExternalAppState.first())

        // Reset
        viewModel.resetPlayInExternalAppState()
        assertEquals(HomeViewModel.PlayInExternalAppState.Idle, viewModel.playInExternalAppState.first())
    }

    // --- copyLinkToClipboard Tests ---

    @Test
    fun `copyLinkToClipboard successfully copies link`() = runTest(testDispatcher) {
        val linkToCopy = "https://example.com/link"

        viewModel.copyLinkToClipboard(linkToCopy)
        advanceUntilIdle()

        verify(mockClipboardManager).setPrimaryClip(clipDataCaptor.capture())
        val clipData = clipDataCaptor.value
        assertEquals(linkToCopy, clipData.getItemAt(0).text.toString())
        assertEquals("Copied Link", clipData.description.label)

        assertTrue(viewModel.copyLinkStatus.first())
    }

    @Test
    fun `resetCopyLinkStatus resets status to false`() = runTest(testDispatcher) {
        viewModel.copyLinkToClipboard("link")
        advanceUntilIdle()
        assertTrue(viewModel.copyLinkStatus.first())

        viewModel.resetCopyLinkStatus()
        assertFalse(viewModel.copyLinkStatus.first())
    }

    // --- shareContentLink Tests ---

    @Test
    fun `shareContentLink successfully starts chooser activity`() = runTest(testDispatcher) {
        val linkToShare = "https://example.com/share"
        val mockIntent = mockk<Intent>(relaxed = true) // Relaxed mock for the chooser intent itself

        mockkStatic(Intent::class)
        // Mock Intent.createChooser static method
        every { Intent.createChooser(any(), null) } returns mockIntent

        // Mock context.startActivity for the chooser
        `when`(mockContext.startActivity(mockIntent)).thenAnswer { }


        viewModel.shareContentLink(linkToShare)
        advanceUntilIdle()

        // Verify the original sendIntent properties
        val sendIntentSlot = slot<Intent>()
        verify { Intent.createChooser(capture(sendIntentSlot), null) }

        assertEquals(Intent.ACTION_SEND, sendIntentSlot.captured.action)
        assertEquals(linkToShare, sendIntentSlot.captured.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("text/plain", sendIntentSlot.captured.type)

        // Verify startActivity was called with the chooserIntent
        verify(mockContext).startActivity(mockIntent)
        // Verify FLAG_ACTIVITY_NEW_TASK was added to the chooser intent
        verify { mockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }


        assertEquals(HomeViewModel.ShareContentState.Idle, viewModel.shareContentState.first()) // Success leads to Idle
    }

    @Test
    fun `shareContentLink handles ActivityNotFoundException`() = runTest(testDispatcher) {
        val linkToShare = "https://bad_link"
        val mockChooserIntent = mockk<Intent>(relaxed = true)

        mockkStatic(Intent::class)
        every { Intent.createChooser(any(), null) } returns mockChooserIntent
        `when`(mockContext.startActivity(mockChooserIntent)).thenThrow(ActivityNotFoundException())


        viewModel.shareContentLink(linkToShare)
        advanceUntilIdle()

        val state = viewModel.shareContentState.first()
        assertTrue(state is HomeViewModel.ShareContentState.Error)
        assertEquals("No app found to share this content.", (state as HomeViewModel.ShareContentState.Error).message)
    }

    @Test
    fun `resetShareContentState resets state to Idle`() = runTest(testDispatcher) {
        val mockChooserIntent = mockk<Intent>(relaxed = true)
        mockkStatic(Intent::class)
        every { Intent.createChooser(any(), null) } returns mockChooserIntent
        `when`(mockContext.startActivity(mockChooserIntent)).thenThrow(ActivityNotFoundException())

        viewModel.shareContentLink("uri")
        advanceUntilIdle()
        assertNotEquals(HomeViewModel.ShareContentState.Idle, viewModel.shareContentState.first())

        viewModel.resetShareContentState()
        assertEquals(HomeViewModel.ShareContentState.Idle, viewModel.shareContentState.first())
    }

    // Helper to make sure 'any' is not null with Mockito
    private fun <T> any(type: Class<T>): T = org.mockito.ArgumentMatchers.any(type)

    // Helper for anyInt() with Mockito
    private fun anyInt(): Int = org.mockito.ArgumentMatchers.anyInt()
}
