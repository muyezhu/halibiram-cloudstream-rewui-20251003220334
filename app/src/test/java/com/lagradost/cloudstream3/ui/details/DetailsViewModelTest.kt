package com.lagradost.cloudstream3.ui.details

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.arch.core.executor.testing.InstantTaskExecutorRule


@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class DetailsViewModelTest {

    @get:Rule
    var instantTaskExecutorRule = InstantTaskExecutorRule() // For LiveData if ever used

    private val testDispatcher = StandardTestDispatcher() // Use StandardTestDispatcher for more control

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(itemId: String): DetailsViewModel {
        val savedStateHandle = SavedStateHandle().apply {
            set("itemId", itemId)
        }
        // ViewModel is created, init block runs, including loadContentDetails and watchlist init.
        return DetailsViewModel(savedStateHandle)
    }

    @Test
    fun `initial uiState is loading and then loads details`() = runTest(testDispatcher) {
        val viewModel = createViewModel("anyId")
        // Check initial state set by constructor/init before coroutine finishes
        assertEquals(true, viewModel.uiState.value.isLoading)

        advanceUntilIdle() // Let the coroutine in init (loadContentDetails) complete

        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertNotNull(state.details)
        assertEquals("Detailed Title for anyId", state.details?.item?.name)
    }

    @Test
    fun `initial isWatchlisted state is set correctly based on itemId`() = runTest(testDispatcher) {
        // itemId.hashCode() % 3 == 0 should result in isWatchlisted = true
        val itemIdTrue = "testId1" // "testId1".hashCode() % 3 == 0 (manually checked or derive)
        // Ensure hashCode % 3 == 0. Example: "testId1".hashCode() = 1102520640. 1102520640 % 3 = 0.
        val viewModelTrue = createViewModel(itemIdTrue)
        advanceUntilIdle() // Load completes
        assertEquals(true, viewModelTrue.uiState.value.isWatchlisted)

        // itemId.hashCode() % 3 != 0 should result in isWatchlisted = false
        val itemIdFalse = "testId2" // "testId2".hashCode() % 3 != 0 (manually checked or derive)
        // Ensure hashCode % 3 != 0. Example: "testId2".hashCode() = 1102520641. 1102520641 % 3 = 1.
        val viewModelFalse = createViewModel(itemIdFalse)
        advanceUntilIdle() // Load completes
        assertEquals(false, viewModelFalse.uiState.value.isWatchlisted)
    }


    @Test
    fun `loadContentDetails success for movie with detailed checks`() = runTest(testDispatcher) {
        val viewModel = createViewModel("movie1") // Assuming "movie1" results in a movie
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading) // Initial emission from constructor/init

            advanceUntilIdle() // Let loadContentDetails complete

            val state = expectMostRecentItem() // Get the latest state
            assertFalse(state.isLoading)
            assertNull(state.error)
            assertNotNull(state.details)
            assertEquals("Detailed Title for movie1", state.details?.item?.name)
            assertEquals("https://example.com/detailed_poster.jpg", state.details?.item?.posterUrl)
            assertEquals("This is a detailed summary for item movie1. It could be a movie or a TV show, with lots of interesting plot points and character development.", state.details?.summary)
            assertEquals(2023, state.details?.year)
            assertTrue(state.details?.genres?.containsAll(listOf("Action", "Adventure", "Sci-Fi Movie")) ?: false)
            assertNull(state.details?.seasons) // Movie should not have seasons
            assertNotNull(state.details?.recommendations)
            assertTrue(state.details?.recommendations?.isNotEmpty() ?: false)
            assertEquals("Recommended Item 1", state.details?.recommendations?.first()?.title)
        }
    }

    @Test
    fun `loadContentDetails success for TV show with detailed checks`() = runTest(testDispatcher) {
        // Using an ID that should resolve to a TV show based on DetailsViewModel logic
        // e.g., "tvShow123" or an ID whose hashCode % 2 == 0 if it starts with "searchResult"
        val viewModel = createViewModel("tvShow123")
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading)

            advanceUntilIdle()
            val state = expectMostRecentItem()

            assertFalse(state.isLoading)
            assertNull(state.error)
            assertNotNull(state.details)
            assertEquals("Detailed Title for tvShow123", state.details?.item?.name)
            assertTrue(state.details?.genres?.contains("Sci-Fi Series") ?: false)
            assertNotNull(state.details?.seasons)
            assertTrue(state.details?.seasons?.isNotEmpty() ?: false)
            assertEquals(3, state.details?.seasons?.size) // Expect 3 seasons
            assertEquals(1, state.selectedSeasonNumber) // Default selected season
            assertNotNull(state.details?.seasons?.first()?.episodes)
            assertTrue(state.details?.seasons?.first()?.episodes?.isNotEmpty() ?: false)
            assertEquals("Episode 1 Title", state.details?.seasons?.first()?.episodes?.first()?.title)
            assertEquals(2023, state.details?.year)
            assertNotNull(state.details?.recommendations)
        }
    }

    @Test
    fun `loadContentDetails error state`() = runTest(testDispatcher) {
        val viewModel = createViewModel("errorCase") // This ID causes an error in ViewModel
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading)
            advanceUntilIdle()
            val state = expectMostRecentItem()

            assertFalse(state.isLoading)
            assertNotNull(state.error)
            assertEquals("Failed to load details for ID: errorCase", state.error)
            assertNull(state.details)
        }
    }

    @Test
    fun `selectSeason updates selectedSeasonNumber`() = runTest(testDispatcher) {
        val viewModel = createViewModel("tvShowWithSeasons") // ID that generates seasons
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading) // Initial state
            advanceUntilIdle() // Load finishes

            // Skip intermediate states to get to the one after load
            skipItems(1) // Skip initial loaded state if not already consumed by expectMostRecentItem style

            viewModel.selectSeason(2)
            var state = awaitItem() // State update due to season selection
            assertEquals(2, state.selectedSeasonNumber)

            viewModel.selectSeason(3)
            state = awaitItem()
            assertEquals(3, state.selectedSeasonNumber)
        }
    }

    @Test
    fun `toggleWatchlist updates isWatchlisted`() = runTest(testDispatcher) {
        val viewModel = createViewModel("item1") // An arbitrary ID
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading) // Initial state
            advanceUntilIdle() // Load finishes

            val loadedState = expectMostRecentItem() // Get state after loading
            val initialWatchlistStatus = loadedState.isWatchlisted

            viewModel.toggleWatchlist()
            var emission = awaitItem()
            assertEquals(!initialWatchlistStatus, emission.isWatchlisted)

            viewModel.toggleWatchlist()
            emission = awaitItem()
            assertEquals(initialWatchlistStatus, emission.isWatchlisted)
        }
    }

    @Test
    fun `refresh reloads content`() = runTest(testDispatcher) {
        val viewModel = createViewModel("refreshId")
        viewModel.uiState.test {
            assertEquals(true, awaitItem().isLoading) // Initial isLoading = true
            advanceUntilIdle() // Complete initial load

            var state = expectMostRecentItem() // State after initial load
            assertFalse(state.isLoading)
            assertNotNull(state.details)
            assertEquals("Detailed Title for refreshId", state.details?.item?.name)

            // Trigger refresh
            viewModel.refresh()

            state = awaitItem() // Should see isLoading = true again
            assertTrue(state.isLoading)

            advanceUntilIdle() // Complete refresh load

            state = awaitItem() // State after refresh load
            assertFalse(state.isLoading)
            assertNotNull(state.details)
            // Data should be "reloaded" (in this mock, it will be the same data)
            assertEquals("Detailed Title for refreshId", state.details?.item?.name)
            assertNull(state.error) // Ensure no error occurred during refresh
        }
    }
}
