package com.lagradost.cloudstream3.ui.search

import app.cash.turbine.test
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@ExperimentalCoroutinesApi
class SearchViewModelTest {

    private lateinit var viewModel: SearchViewModel
    private val testDispatcher = StandardTestDispatcher() // More robust for timing

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = SearchViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is correct`() = runTest(testDispatcher) { // Ensure testDispatcher is used
        viewModel.uiState.test {
            val initialState = awaitItem()
            assertEquals("", initialState.searchQuery)
            assertTrue(initialState.searchResults.isEmpty())
            assertFalse(initialState.isLoading)
            assertNull(initialState.error)
            assertTrue(initialState.relevantSuggestions.isEmpty())
        }
    }

    @Test
    fun `onSearchQueryChanged updates relevantSuggestions correctly`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // Initial state

            viewModel.onSearchQueryChanged("Action")
            var state = awaitItem()
            assertEquals("Action", state.searchQuery)
            // Based on `allPossibleSuggestions` in ViewModel:
            // "Action Movie"
            assertEquals(listOf("Action Movie"), state.relevantSuggestions)

            viewModel.onSearchQueryChanged("Sci-Fi")
            state = awaitItem()
            assertEquals("Sci-Fi", state.searchQuery)
            // "Sci-Fi Adventure"
            assertEquals(listOf("Sci-Fi Adventure"), state.relevantSuggestions)

            viewModel.onSearchQueryChanged("Series")
            state = awaitItem()
            assertEquals("Series", state.searchQuery)
            // "Animated Series"
            assertEquals(listOf("Animated Series"), state.relevantSuggestions)


            viewModel.onSearchQueryChanged("NonExistent")
            state = awaitItem()
            assertEquals("NonExistent", state.searchQuery)
            assertTrue(state.relevantSuggestions.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onSearchQueryChanged cancels previous search job`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // Initial state

            // Action 1: Query for "long search" which will have a delay
            viewModel.onSearchQueryChanged("long search") // This would take 1000ms (simulated) + 500ms debounce
            var state = awaitItem() // Query updated for "long search"
            assertEquals("long search", state.searchQuery)

            // Action 2: Quickly change query to "short search"
            // This should cancel the job for "long search" before it completes its 500ms debounce
            viewModel.onSearchQueryChanged("short search")
            state = awaitItem() // Query updated for "short search"
            assertEquals("short search", state.searchQuery)
            // Suggestions for "short search" might appear here

            // Advance time enough for "short search" to complete its debounce (500ms) and search (1000ms)
            // but not necessarily enough for "long search" if it wasn't cancelled.
            advanceTimeBy(500L) // "short search" debounce finishes, its performSearch starts.
                                  // If "long search" wasn't cancelled, its debounce would also finish.

            state = awaitItem() // Loading state for "short search"
            assertEquals("short search", state.searchQuery)
            assertTrue(state.isLoading)


            advanceTimeBy(1000L) // "short search" network delay finishes.
                                   // "long search" network delay would also finish if it ran.

            state = awaitItem() // Results state for "short search"
            assertEquals("short search", state.searchQuery)
            assertFalse(state.isLoading)
            assertFalse(state.searchResults.isEmpty())
            assertTrue(state.searchResults.all { it.title.startsWith("short search") })
            assertNull(state.error) // No error from "short search"

            // Ensure no results from "long search" arrive later
            // (This is implicitly tested by `cancelAndIgnoreRemainingEvents()` if no further items emitted for "long search")
            // We can also advance time more to be sure.
            advanceTimeBy(2000L) // More than enough for any lingering "long search"

            // Check that the state still reflects "short search" results.
            // expectMostRecentItem() can be used if there are multiple quick updates,
            // but here we expect the last stable state to be for "short search".
            val finalState = viewModel.uiState.value // Check current value directly
            assertEquals("short search", finalState.searchQuery)
            assertFalse(finalState.searchResults.isEmpty())
            assertTrue(finalState.searchResults.all { it.title.startsWith("short search") })

            cancelAndIgnoreRemainingEvents()
        }
    }


    @Test
    fun `onSearchQueryChanged updates query and triggers search after debounce`() = runTest(testDispatcher) {
        val query = "test query"
        viewModel.uiState.test {
            // Initial state
            awaitItem()

            // Action
            viewModel.onSearchQueryChanged(query)

            // State after query change but before debounce
            var state = awaitItem()
            assertEquals(query, state.searchQuery)
            // Suggestions should update immediately (tested in `onSearchQueryChanged_updates_relevantSuggestions_correctly`)
            // For this test, we focus on search results part.
            // assertTrue(state.relevantSuggestions.any { it.contains(query, ignoreCase = true) })


            // Advance time past debounce and search delay
            advanceTimeBy(500L + 1000L) // debounce + simulated network delay

            // State after search loading
            state = awaitItem() // This should be the loading state
            assertEquals(query, state.searchQuery)
            if (!state.isLoading) { // If suggestions update was quick enough to emit before loading
                 state = awaitItem() // Then this is loading
            }
            assertTrue(state.isLoading)


            // State after search completion
            state = awaitItem()
            assertEquals(query, state.searchQuery)
            assertFalse(state.isLoading)
            assertFalse(state.searchResults.isEmpty())
            assertEquals("$query Result 1", state.searchResults.first().title)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onSearchQueryChanged with blank query clears results and loading state`() = runTest(testDispatcher) {
        // First, perform a search to populate results
        viewModel.onSearchQueryChanged("initial query")
        // Advance time to allow search to complete
        advanceTimeBy(500L + 1000L + 100L) // debounce + delay + buffer

        viewModel.uiState.test {
            // We might have multiple emissions due to suggestions, loading, then results.
            // We want the state *after* "initial query" search is done.
            skipItems(count = viewModel.uiState.value.let {
                var count = 1 // query change
                if (it.isLoading) count++
                if (it.searchResults.isNotEmpty()) count++
                count
            } -1)


            // Action: clear query
            viewModel.onSearchQueryChanged("")
            advanceUntilIdle() // Ensure any pending jobs from blank query are processed


            // Assertions
            val clearedState = expectMostRecentItem() // Get the very latest state
            assertEquals("", clearedState.searchQuery)
            assertTrue(clearedState.searchResults.isEmpty())
            assertFalse(clearedState.isLoading)
            assertTrue(clearedState.relevantSuggestions.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }


    @Test
    fun `performSearch handles error state`() = runTest(testDispatcher) {
        val errorQuery = "error"
        viewModel.uiState.test {
            awaitItem() // Initial state

            viewModel.onSearchQueryChanged(errorQuery)

            var state = awaitItem() // Query updated, suggestions might update
            assertEquals(errorQuery, state.searchQuery)

            advanceTimeBy(500L) // Past debounce

            state = awaitItem() // Loading state (or suggestions again then loading)
            if (!state.isLoading && state.searchQuery == errorQuery) state = awaitItem() // Handle potential quick suggestion emission
            assertTrue(state.isLoading)


            advanceTimeBy(1000L) // Past simulated network delay

            state = awaitItem() // Error state
            assertFalse(state.isLoading)
            assertNotNull(state.error)
            assertEquals("Failed to fetch results for '$errorQuery'", state.error)
            assertTrue(state.searchResults.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }


    @Test
    fun `clearSearch resets state`() = runTest(testDispatcher) {
        // Setup: populate state
        viewModel.onSearchQueryChanged("some query")
        advanceTimeBy(500L + 1000L + 100L) // Ensure search completes + buffer

        viewModel.uiState.test {
            // Skip items to get to the state after search completion
             skipItems(count = viewModel.uiState.value.let {
                var count = 1 // query change
                if (it.isLoading) count++
                if (it.searchResults.isNotEmpty()) count++
                count
            } -1)


            // Action
            viewModel.clearSearch()
            val clearedState = awaitItem() // Get state after clearSearch

            // Assertions
            assertEquals("", clearedState.searchQuery)
            assertTrue(clearedState.searchResults.isEmpty())
            assertFalse(clearedState.isLoading)
            assertNull(clearedState.error)
            assertTrue(clearedState.relevantSuggestions.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
