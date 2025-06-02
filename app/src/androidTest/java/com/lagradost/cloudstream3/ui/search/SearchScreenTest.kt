package com.lagradost.cloudstream3.ui.search




/**
 * UI tests for [SearchScreen].
 */
@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class) // For androidx.compose.material3.OutlinedTextField, etc.
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class SearchScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    private lateinit var mockViewModel: SearchViewModel
    private lateinit var searchScreenStateFlow: kotlinx.coroutines.flow.MutableStateFlow<SearchScreenState>
    private val mockOnContentClick: (kotlin.String) -> kotlin.Unit = mockk(relaxed = true)

    @org.junit.Before
    fun setUp() {
        searchScreenStateFlow = kotlinx.coroutines.flow.MutableStateFlow(SearchScreenState()) // Initial default state
        mockViewModel = mockk(relaxed = true) {
            every { uiState } returns searchScreenStateFlow
            every { onSearchQueryChanged(any()) } answers {
                val query = arg<kotlin.String>(0)
                searchScreenStateFlow.value = searchScreenStateFlow.value.copy(searchQuery = query)
                // Simulate suggestion update if needed, or rely on performSearch to also update them
                if (query.isNotBlank()) {
                     searchScreenStateFlow.value = searchScreenStateFlow.value.copy(
                        relevantSuggestions = kotlin.collections.listOf("$query suggestion 1", "$query suggestion 2")
                            .filter { it.contains(query, ignoreCase = true) }
                    )
                } else {
                    searchScreenStateFlow.value = searchScreenStateFlow.value.copy(relevantSuggestions = emptyList())
                }
            }
            every { clearSearch() } answers {
                searchScreenStateFlow.value = SearchScreenState() // Reset to default
            }
            // performSearch is internal to androidx.lifecycle.ViewModel, UI tests verify its effects via state changes
        }
    }

    private fun setSearchScreenContent() {
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                SearchScreen(
                    searchViewModel = mockViewModel,
                    onContentClick = mockOnContentClick
                )
            }
        }
    }

    @org.junit.Test
    fun searchScreen_initialDisplay_showsSearchBarAndTitle() {
        setSearchScreenContent()
        composeTestRule.onNodeWithText("Search").assertIsDisplayed() // androidx.compose.material3.TopAppBar title
        composeTestRule.onNodeWithLabel("Enter search query").assertIsDisplayed() // androidx.compose.material3.OutlinedTextField label
    }

    @org.junit.Test
    fun searchInput_typing_callsViewModelAndUpdateQuery() {
        setSearchScreenContent()
        val testQuery = "test query"
        composeTestRule.onNodeWithLabel("Enter search query").performTextInput(testQuery)
        verify { mockViewModel.onSearchQueryChanged(testQuery) }
        // androidx.compose.runtime.State update is implicitly tested by onSearchQueryChanged mock behavior
        composeTestRule.onNodeWithText(testQuery).assertIsDisplayed() // Verifies text field shows the query
    }

    @org.junit.Test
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

    @org.junit.Test
    fun loadingState_showsCircularProgressIndicator() {
        searchScreenStateFlow.value = SearchScreenState(isLoading = true)
        setSearchScreenContent()
        composeTestRule.onNode(isAssignableFrom(androidx.compose.material3.CircularProgressIndicator::class.java)).assertIsDisplayed()
    }

    @org.junit.Test
    fun errorState_showsErrorMessage() {
        val errorMessage = "org.junit.Test Search Error"
        searchScreenStateFlow.value = SearchScreenState(kotlin.error = errorMessage)
        setSearchScreenContent()
        composeTestRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @org.junit.Test
    fun noResultsState_showsNoResultsMessage() {
        val query = "querywithnoresults"
        searchScreenStateFlow.value = SearchScreenState(searchQuery = query, searchResults = emptyList(), isLoading = false, kotlin.error = null)
        setSearchScreenContent()
        composeTestRule.onNodeWithText("No results found for \"$query\"").assertIsDisplayed()
    }

    @org.junit.Test
    fun suggestionsState_showsSuggestions() {
        val query = "sugg"
        val suggestions = kotlin.collections.listOf("sugg estion 1", "sugg estion 2")
        searchScreenStateFlow.value = SearchScreenState(
            searchQuery = query,
            searchResults = emptyList(),
            relevantSuggestions = suggestions,
            isLoading = false,
            kotlin.error = null
        )
        setSearchScreenContent()
        composeTestRule.onNodeWithText("Suggestions:").assertIsDisplayed()
        composeTestRule.onNodeWithText("sugg estion 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("sugg estion 2").assertIsDisplayed()
    }

    @org.junit.Test
    fun resultsState_showsContentCards() {
        val results = kotlin.collections.listOf(
            com.lagradost.cloudstream3.ui.home.ContentItem("id1", "Result Title 1", "url1"),
            com.lagradost.cloudstream3.ui.home.ContentItem("id2", "Result Title 2", "url2")
        )
        searchScreenStateFlow.value = SearchScreenState(searchResults = results, isLoading = false, kotlin.error = null)
        setSearchScreenContent()

        // Assuming ContentCard displays the item's title.
        // This depends on ContentCard's implementation.
        composeTestRule.onNodeWithText("Result Title 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Result Title 2").assertIsDisplayed()
    }

    @org.junit.Test
    fun clickSuggestion_callsViewModelWithSuggestion() {
        val query = "sugg"
        val suggestionToClick = "sugg estion 1"
        val suggestions = kotlin.collections.listOf(suggestionToClick, "sugg estion 2")
        searchScreenStateFlow.value = SearchScreenState(
            searchQuery = query,
            searchResults = emptyList(),
            relevantSuggestions = suggestions,
            isLoading = false,
            kotlin.error = null
        )
        setSearchScreenContent()

        composeTestRule.onNodeWithText(suggestionToClick).performClick()
        verify { mockViewModel.onSearchQueryChanged(suggestionToClick) }
    }

    @org.junit.Test
    fun clickSearchResult_invokesOnContentClickCallback() {
        val resultToClick = com.lagradost.cloudstream3.ui.home.ContentItem("id1", "Result Title 1", "url1")
        val results = kotlin.collections.listOf(resultToClick, com.lagradost.cloudstream3.ui.home.ContentItem("id2", "Result Title 2", "url2"))
        searchScreenStateFlow.value = SearchScreenState(searchResults = results, isLoading = false, kotlin.error = null)
        setSearchScreenContent()

        // Assuming ContentCard displays the item's title and is clickable.
        composeTestRule.onNodeWithText("Result Title 1").performClick()
        verify { mockOnContentClick.invoke(resultToClick.id) }
    }
}
