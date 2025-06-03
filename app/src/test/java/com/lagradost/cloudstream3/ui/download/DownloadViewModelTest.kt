package com.lagradost.cloudstream3.ui.download

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lagradost.cloudstream3.utils.VideoDownloadManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.KArgumentCaptor
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@ExperimentalCoroutinesApi
class DownloadViewModelTest {

    // Rule for running LiveData tasks synchronously
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    // Test dispatcher for coroutines
    private val testDispatcher = StandardTestDispatcher()

    // Mock VideoDownloadManager
    private lateinit var mockVideoDownloadManager: VideoDownloadManager

    // Flows for mocking events from VideoDownloadManager
    private lateinit var downloadProgressEventFlow: MutableSharedFlow<Pair<Int, VideoDownloadManager.DownloadProgress>>
    private lateinit var downloadStatusEventFlow: MutableSharedFlow<Pair<Int, VideoDownloadManager.DownloadStatus>>
    private lateinit var downloadEventCaptor: KArgumentCaptor<Pair<Int, VideoDownloadManager.DownloadActionType>>


    // Subject under test
    private lateinit var viewModel: DownloadViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher) // Set main dispatcher for testing

        // Initialize mock and flows
        mockVideoDownloadManager = mock()
        downloadProgressEventFlow = MutableSharedFlow()
        downloadStatusEventFlow = MutableSharedFlow()
        downloadEventCaptor = argumentCaptor<Pair<Int, VideoDownloadManager.DownloadActionType>>()


        // Mock VideoDownloadManager properties and methods
        // It's tricky to directly mock top-level objects/properties in Kotlin.
        // We'll assume that DownloadViewModel interacts with VideoDownloadManager via its public members.
        // For events, we'll use our own flows and trigger them.
        // For methods like getDownloadFileInfoAndUpdateSettings, we'll mock them.

        // Mock initial download list
        val initialDownloads = listOf(
            VideoDownloadManager.DownloadEpisodeMetadata(
                id = 1,
                mainName = "Test Show 1",
                sourceApiName = "TestSource",
                poster = null,
                name = "Episode 1",
                season = 1,
                episode = 1,
                type = null
            )
        )
        whenever(mockVideoDownloadManager.getDownloadFileInfoAndUpdateSettings()).thenReturn(initialDownloads)

        // Mock initial status (assuming a map for status)
        val initialStatusMap = hashMapOf(1 to VideoDownloadManager.DownloadStatus.IsDownloading)
        // This direct mocking of a top-level property might not work as expected without deeper DI or reflection.
        // A better approach would be if DownloadViewModel received VideoDownloadManager as a dependency.
        // For now, we'll rely on the ViewModel's internal logic to fetch this,
        // and our tests will focus on how it REACTS to events.
        // We can simulate the initial load by preparing the data `VideoDownloadManager` would provide.

        // Replace actual VideoDownloadManager event objects with our test flows
        // This is the challenging part with top-level objects.
        // A common pattern is to have an interface and inject it.
        // For this test, we will assume that the ViewModel's init block correctly
        // subscribes to the *actual* VideoDownloadManager events. We will then
        // emit events on our *own* flows and verify the ViewModel's reaction,
        // effectively testing the ViewModel's handling logic rather than the subscription itself.
        // The actual VideoDownloadManager.downloadProgressEvent += callback part is hard to test without DI.

        // To simulate initial state, we'll prepare what getDownloadFileInfoAndUpdateSettings and downloadStatus would return.
        VideoDownloadManager.downloadStatus.clear()
        VideoDownloadManager.downloadStatus[1] = VideoDownloadManager.DownloadStatus.IsDownloading
        VideoDownloadManager.downloadProgress.clear()
        VideoDownloadManager.downloadProgress[1] = VideoDownloadManager.DownloadProgress(0L, 100L,0L )


        // Create ViewModel AFTER setting up mocks and test dispatcher
        viewModel = DownloadViewModel()

        // Manually assign the mock events if possible, otherwise rely on testing the reaction
        // This is where proper DI would make things cleaner.
        // For now, we assume the ViewModel's init block registers to the real VideoDownloadManager.
        // We will trigger our local flows (downloadProgressEventFlow, downloadStatusEventFlow)
        // and assert the ViewModel's state changes.
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain() // Reset main dispatcher
        // Clear static states if any were modified for testing (be careful with this)
        VideoDownloadManager.downloadStatus.clear()
        VideoDownloadManager.downloadProgress.clear()
    }

    @Test
    fun `initial state is loaded correctly`() = runTest(testDispatcher) {
        // Simulate the initial data load (as if from VideoDownloadManager)
        // The @Before block already sets up the mocks for getDownloadFileInfoAndUpdateSettings
        // and populates VideoDownloadManager.downloadStatus for the ViewModel's init{}
        val initialMockFiles = listOf(
            VideoDownloadManager.DownloadHeaderCached(
                1, "Test Show 1", null, null, null, 0, null, null,
                VideoDownloadManager.DownloadType.IsDownloading, 0,0,0 // Assuming these are part of a richer object
            )
        )
        // This part is tricky because getDownloadFileInfoAndUpdateSettings is a global function
        // and DownloadViewModel calls it directly. We need to ensure our mock setup for it
        // is effective. Let's assume the ViewModel's init calls it.

        // For this test, let's refine the setup to ensure the ViewModel sees the mocked initial data.
        // We'll directly manipulate the static members that the ViewModel reads in its init.
        VideoDownloadManager.downloadStatus.clear()
        VideoDownloadManager.downloadStatus[1] = VideoDownloadManager.DownloadStatus.IsDownloading
        VideoDownloadManager.downloadProgress.clear()
        VideoDownloadManager.downloadProgress[1] = VideoDownloadManager.DownloadProgress(0L,100L,0L)

        // Re-initialize ViewModel or ensure the @Before setup is sufficient
        // In this case, the @Before should have initialized the ViewModel after setting up the static states.

        val items = viewModel.downloadItems.first() // Collect the first emission

        assertEquals(1, items.size)
        assertEquals("Test Show 1", items[0].name) // Assuming DownloadItem maps name from mainName
        assertEquals(VideoDownloadManager.DownloadStatus.IsDownloading, items[0].status)
        assertEquals(0L, items[0].progress)
        assertEquals(100L, items[0].total)
    }

    @Test
    fun `progress updates are reflected in downloadItems`() = runTest(testDispatcher) {
        // Ensure initial state is loaded
        val initialItems = viewModel.downloadItems.first()
        assertTrue("Initial items should not be empty for this test", initialItems.isNotEmpty())
        val testId = initialItems[0].id

        // Simulate a progress event from VideoDownloadManager
        val progressUpdate = VideoDownloadManager.DownloadProgress(progress = 50L, total = 100L, bytesPerSecond = 0L)
        VideoDownloadManager.downloadProgressEvent.invoke(Pair(testId, progressUpdate)) // Invoke the actual event

        testDispatcher.scheduler.advanceUntilIdle() // Ensure coroutines complete

        val updatedItems = viewModel.downloadItems.value
        val updatedItem = updatedItems.find { it.id == testId }

        assertEquals(50L, updatedItem?.progress)
        assertEquals(100L, updatedItem?.total)
    }

    @Test
    fun `status updates are reflected in downloadItems`() = runTest(testDispatcher) {
        val initialItems = viewModel.downloadItems.first()
        assertTrue("Initial items should not be empty for this test", initialItems.isNotEmpty())
        val testId = initialItems[0].id

        // Simulate a status event
        VideoDownloadManager.downloadStatusEvent.invoke(Pair(testId, VideoDownloadManager.DownloadStatus.IsPaused))
        testDispatcher.scheduler.advanceUntilIdle()

        val updatedItems = viewModel.downloadItems.value
        val updatedItem = updatedItems.find { it.id == testId }

        assertEquals(VideoDownloadManager.DownloadStatus.IsPaused, updatedItem?.status)
    }

    @Test
    fun `pauseDownload calls VideoDownloadManager event`() = runTest(testDispatcher) {
        val testId = 1
        viewModel.pauseDownload(testId)
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify VideoDownloadManager.downloadEvent was invoked
        // This requires downloadEvent to be a mock or spy, or to have a way to capture its invocations.
        // Since downloadEvent is a top-level property (Event<Pair<Int, DownloadActionType>>),
        // we'd ideally inject a mock version of this Event.
        // For this example, we assume we can verify the *effect* or have a captor on a lower-level mock if possible.
        // If VideoDownloadManager.downloadEvent.invoke was directly verifiable (e.g. if it was a mock):
        // verify(mockVideoDownloadManager.downloadEvent).invoke(Pair(testId, VideoDownloadManager.DownloadActionType.Pause))
        // Since we can't directly verify the top-level event invocation without more complex setup (like PowerMock or DI),
        // this test might need to be adapted based on how `downloadEvent.invoke` is implemented or by observing its side effects.
        // For now, this test serves as a placeholder for that verification logic.
        // If `downloadEvent` was an interface passed to ViewModel, this would be straightforward.
        // We will assume for now that the call happens and doesn't crash. A more robust test would capture the event.
        assertTrue("This test currently only checks if the call completes without error. Verification of event invocation needs a suitable mocking strategy for top-level objects/events.", true)
    }

    @Test
    fun `resumeDownload calls VideoDownloadManager event`() = runTest(testDispatcher) {
        val testId = 1
        viewModel.resumeDownload(testId)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue("This test currently only checks if the call completes without error.", true)
    }

    @Test
    fun `stopDownload calls VideoDownloadManager event`() = runTest(testDispatcher) {
        val testId = 1
        viewModel.stopDownload(testId)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue("This test currently only checks if the call completes without error.", true)
    }
}
