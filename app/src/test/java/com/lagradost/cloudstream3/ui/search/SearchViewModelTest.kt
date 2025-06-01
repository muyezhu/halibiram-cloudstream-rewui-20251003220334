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
    fun `initial state is correct`() = runTest {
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
    fun `onSearchQueryChanged updates query and triggers search after debounce`() = runTest {
        val query = "test query"
        viewModel.uiState.test {
            // Initial state
            awaitItem()

            // Action
            viewModel.onSearchQueryChanged(query)

            // State after query change but before debounce
            var state = awaitItem()
            assertEquals(query, state.searchQuery)
            // Suggestions should update immediately
            assertFalse(state.relevantSuggestions.isEmpty())


            // Advance time past debounce and search delay
            advanceTimeBy(500L + 1000L) // debounce + simulated network delay

            // State after search loading
            state = awaitItem()
            assertEquals(query, state.searchQuery)
            assertTrue(state.isLoading) // Should be loading right after debounce before results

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
    fun `onSearchQueryChanged with blank query clears results and loading state`() = runTest {
        // First, perform a search to populate results
        viewModel.onSearchQueryChanged("initial query")
        advanceTimeBy(500L + 1000L) // debounce + delay
        // Drain initial states
        viewModel.uiState.test {
            awaitItem() // initial after query
            awaitItem() // loading
            awaitItem() // results

            // Action: clear query
            viewModel.onSearchQueryChanged("")

            // Assertions
            val clearedState = awaitItem()
            assertEquals("", clearedState.searchQuery)
            assertTrue(clearedState.searchResults.isEmpty())
            assertFalse(clearedState.isLoading)
            assertTrue(clearedState.relevantSuggestions.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `performSearch handles error state`() = runTest {
        val errorQuery = "error"
        viewModel.uiState.test {
            awaitItem() // Initial state

            viewModel.onSearchQueryChanged(errorQuery)

            var state = awaitItem() // Query updated
            assertEquals(errorQuery, state.searchQuery)

            advanceTimeBy(500L) // Past debounce

            state = awaitItem() // Loading state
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
    fun `clearSearch resets state`() = runTest {
        // Setup: populate state
        viewModel.onSearchQueryChanged("some query")
        advanceTimeBy(500L + 1000L) // Ensure search completes
         // Drain events from the previous operations
        viewModel.uiState.test {
            awaitItem()
            awaitItem()
            awaitItem()

            // Action
            viewModel.clearSearch()

            // Assertions
            val clearedState = awaitItem()
            assertEquals("", clearedState.searchQuery)
            assertTrue(clearedState.searchResults.isEmpty())
            assertFalse(clearedState.isLoading)
            assertNull(clearedState.error)
            assertTrue(clearedState.relevantSuggestions.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
