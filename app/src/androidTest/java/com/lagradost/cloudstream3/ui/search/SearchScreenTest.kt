package com.lagradost.cloudstream3.ui.search

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.junit.Test

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.home.ContentItem // Assuming ContentItem is used for search results
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for [SearchScreen].
 */
@OptIn(ExperimentalMaterial3Api::class) // For OutlinedTextField, etc.
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var mockViewModel: SearchViewModel
    private lateinit var searchScreenStateFlow: MutableStateFlow<SearchScreenState>
    private val mockOnContentClick: (String) -> Unit = mockk(relaxed = true)

    @Before
    fun setUp() {
        searchScreenStateFlow = MutableStateFlow(SearchScreenState()) // Initial default state
        mockViewModel = mockk(relaxed = true) {
            every { uiState } returns searchScreenStateFlow
            every { onSearchQueryChanged(any()) } answers {
                val query = arg<String>(0)
                searchScreenStateFlow.value = searchScreenStateFlow.value.copy(searchQuery = query)
                // Simulate suggestion update if needed, or rely on performSearch to also update them
                if (query.isNotBlank()) {
                     searchScreenStateFlow.value = searchScreenStateFlow.value.copy(
                        relevantSuggestions = listOf("$query suggestion 1", "$query suggestion 2")
                            .filter { it.contains(query, ignoreCase = true) }
                    )
                } else {
                    searchScreenStateFlow.value = searchScreenStateFlow.value.copy(relevantSuggestions = emptyList())
                }
            }
            every { clearSearch() } answers {
                searchScreenStateFlow.value = SearchScreenState() // Reset to default
            }
            // performSearch is internal to ViewModel, UI tests verify its effects via state changes
        }
    }

    private fun setSearchScreenContent() {
        composeTestRule.setContent {
            CloudstreamTheme {
                SearchScreen(
                    searchViewModel = mockViewModel,
                    onContentClick = mockOnContentClick
                )
            }
        }
    }

    @Test
    fun searchScreen_initialDisplay_showsSearchBarAndTitle() {
        setSearchScreenContent()
        composeTestRule.onNodeWithText("Search").assertIsDisplayed() // TopAppBar title
        composeTestRule.onNodeWithLabel("Enter search query").assertIsDisplayed() // OutlinedTextField label
    }

    @Test
    fun searchInput_typing_callsViewModelAndUpdateQuery() {
        setSearchScreenContent()
        val testQuery = "test query"
        composeTestRule.onNodeWithLabel("Enter search query").performTextInput(testQuery)
        verify { mockViewModel.onSearchQueryChanged(testQuery) }
        // State update is implicitly tested by onSearchQueryChanged mock behavior
        composeTestRule.onNodeWithText(testQuery).assertIsDisplayed() // Verifies text field shows the query
    }

    @Test
    fun searchInput_clearButton_appearsAndCallsViewModel() {
        setSearchScreenContent()
        val testQuery = "test query"

        // Initially, clear button should not be there
        composeTestRule.onNodeWithContentDescription("Clear search").assertDoesNotExist()

        // Type something
        composeTestRule.onNodeWithLabel("Enter search query").performTextInput(testQuery)
        searchScreenStateFlow.value = searchScreenStateFlow.value.copy(searchQuery = testQuery) // Ensure state reflects typed query for button visibility
        composeTestRule.waitForIdle()


        // Clear button should appear
        val clearButton = composeTestRule.onNodeWithContentDescription("Clear search")
        clearButton.assertIsDisplayed()
        clearButton.performClick()

        verify { mockViewModel.clearSearch() }
        // Query should be cleared (mocked clearSearch resets the state)
        composeTestRule.onNodeWithLabel("Enter search query").assertTextEquals("") // Check the text field value
    }

    @Test
    fun loadingState_showsCircularProgressIndicator() {
        searchScreenStateFlow.value = SearchScreenState(isLoading = true)
        setSearchScreenContent()
        composeTestRule.onNode(isAssignableFrom(CircularProgressIndicator::class.java)).assertIsDisplayed()
    }

    @Test
    fun errorState_showsErrorMessage() {
        val errorMessage = "Test Search Error"
        searchScreenStateFlow.value = SearchScreenState(error = errorMessage)
        setSearchScreenContent()
        composeTestRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @Test
    fun noResultsState_showsNoResultsMessage() {
        val query = "querywithnoresults"
        searchScreenStateFlow.value = SearchScreenState(searchQuery = query, searchResults = emptyList(), isLoading = false, error = null)
        setSearchScreenContent()
        composeTestRule.onNodeWithText("No results found for \"$query\"").assertIsDisplayed()
    }

    @Test
    fun suggestionsState_showsSuggestions() {
        val query = "sugg"
        val suggestions = listOf("sugg estion 1", "sugg estion 2")
        searchScreenStateFlow.value = SearchScreenState(
            searchQuery = query,
            searchResults = emptyList(),
            relevantSuggestions = suggestions,
            isLoading = false,
            error = null
        )
        setSearchScreenContent()
        composeTestRule.onNodeWithText("Suggestions:").assertIsDisplayed()
        composeTestRule.onNodeWithText("sugg estion 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("sugg estion 2").assertIsDisplayed()
    }

    @Test
    fun resultsState_showsContentCards() {
        val results = listOf(
            ContentItem("id1", "Result Title 1", "url1"),
            ContentItem("id2", "Result Title 2", "url2")
        )
        searchScreenStateFlow.value = SearchScreenState(searchResults = results, isLoading = false, error = null)
        setSearchScreenContent()

        // Assuming ContentCard displays the item's title.
        // This depends on ContentCard's implementation.
        composeTestRule.onNodeWithText("Result Title 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Result Title 2").assertIsDisplayed()
    }

    @Test
    fun clickSuggestion_callsViewModelWithSuggestion() {
        val query = "sugg"
        val suggestionToClick = "sugg estion 1"
        val suggestions = listOf(suggestionToClick, "sugg estion 2")
        searchScreenStateFlow.value = SearchScreenState(
            searchQuery = query,
            searchResults = emptyList(),
            relevantSuggestions = suggestions,
            isLoading = false,
            error = null
        )
        setSearchScreenContent()

        composeTestRule.onNodeWithText(suggestionToClick).performClick()
        verify { mockViewModel.onSearchQueryChanged(suggestionToClick) }
    }

    @Test
    fun clickSearchResult_invokesOnContentClickCallback() {
        val resultToClick = ContentItem("id1", "Result Title 1", "url1")
        val results = listOf(resultToClick, ContentItem("id2", "Result Title 2", "url2"))
        searchScreenStateFlow.value = SearchScreenState(searchResults = results, isLoading = false, error = null)
        setSearchScreenContent()

        // Assuming ContentCard displays the item's title and is clickable.
        composeTestRule.onNodeWithText("Result Title 1").performClick()
        verify { mockOnContentClick.invoke(resultToClick.id) }
    }
}
