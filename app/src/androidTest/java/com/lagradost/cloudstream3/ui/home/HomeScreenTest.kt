package com.lagradost.cloudstream3.ui.home


// import com.lagradost.cloudstream3.R // Not used in this test file directly - confirmed and removing

// Assuming these data classes are defined in your main source set and accessible here.
// If not, you might need to define them here or import them correctly.
// For the purpose of this test, let's define simplified versions if not available.
// This should ideally be `import com.lagradost.cloudstream3.HomePageList`
// and `import com.lagradost.cloudstream3.SearchResponse`
data class ContentItem(val id: kotlin.String, val title: kotlin.String, val posterUrl: kotlin.String?)
data class HomePageList(val title: kotlin.String, val items: kotlin.collections.List<ContentItem>)

// This should match the HomeState used by HomeViewModel and HomeScreen
data class HomeState(
    val isLoading: kotlin.Boolean = false,
    val homeLists: kotlin.collections.List<HomePageList> = emptyList(),
    val kotlin.error: kotlin.String? = null
)

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class HomeScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    private lateinit var mockViewModel: HomeViewModel

    private lateinit var playInExternalAppStateFlow: kotlinx.coroutines.flow.MutableStateFlow<HomeViewModel.PlayInExternalAppState>
    private lateinit var copyLinkStatusFlow: kotlinx.coroutines.flow.MutableStateFlow<kotlin.Boolean>
    private lateinit var shareContentStateFlow: kotlinx.coroutines.flow.MutableStateFlow<HomeViewModel.ShareContentState>
    private lateinit var homeStateFlow: kotlinx.coroutines.flow.MutableStateFlow<HomeState> // Renamed for clarity

    @org.junit.Before
    fun setUp() {
        playInExternalAppStateFlow = kotlinx.coroutines.flow.MutableStateFlow(HomeViewModel.PlayInExternalAppState.Idle)
        copyLinkStatusFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        shareContentStateFlow = kotlinx.coroutines.flow.MutableStateFlow(HomeViewModel.ShareContentState.Idle)
        // Initialize with a default state, typically loading or empty.
        homeStateFlow = kotlinx.coroutines.flow.MutableStateFlow(HomeState(isLoading = true))

        mockViewModel = mockk(relaxed = true) {
            every { playInExternalAppState } returns playInExternalAppStateFlow
            every { copyLinkStatus } returns copyLinkStatusFlow
            every { shareContentState } returns shareContentStateFlow
            every { uiState } returns homeStateFlow // Ensure this matches the androidx.lifecycle.ViewModel's property name

            every { resetPlayInExternalAppState() } just runs
            every { resetCopyLinkStatus() } just runs
            every { resetShareContentState() } just runs
            every { refresh() } just runs // For the retry button
        }
    }

    private fun setHomeScreenContent(onContentItemClick: (kotlin.String) -> kotlin.Unit = {}) { // Added parameter with default
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                HomeScreen(
                    viewModel = mockViewModel,
                    onContentItemClick = onContentItemClick // Pass the callback
                )
            }
        }
    }

    // Tests for Toast feedback (can remain if androidx.lifecycle.ViewModel logic is still relevant)
    @org.junit.Test
    fun playInExternalApp_errorState_triggersReset() {
        setHomeScreenContent()
        playInExternalAppStateFlow.value = HomeViewModel.PlayInExternalAppState.Error("org.junit.Test kotlin.error")
        composeTestRule.waitForIdle()
        verify(timeout = 1000) { mockViewModel.resetPlayInExternalAppState() }
    }

    @org.junit.Test
    fun copyLink_successState_triggersReset() {
        setHomeScreenContent()
        copyLinkStatusFlow.value = true
        composeTestRule.waitForIdle()
        verify(timeout = 1000) { mockViewModel.resetCopyLinkStatus() }
    }

    @org.junit.Test
    fun shareContent_errorState_triggersReset() {
        setHomeScreenContent()
        shareContentStateFlow.value = HomeViewModel.ShareContentState.Error("Share kotlin.error")
        composeTestRule.waitForIdle()
        verify(timeout = 1000) { mockViewModel.resetShareContentState() }
    }

    // New tests for UI States
    @org.junit.Test
    fun homeScreen_loadingState_showsLoadingIndicator() {
        homeStateFlow.value = HomeState(isLoading = true, homeLists = emptyList(), kotlin.error = null)
        setHomeScreenContent()

        composeTestRule.onNodeWithTag("HomeScreen_LoadingIndicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("HomeScreen_HomePageList").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_ErrorMessage").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_EmptyMessage").assertDoesNotExist()
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }

    @org.junit.Test
    fun homeScreen_errorState_showsErrorMessageAndRetryButton() {
        val errorMessage = "Network Error"
        homeStateFlow.value = HomeState(isLoading = false, homeLists = emptyList(), kotlin.error = errorMessage)
        setHomeScreenContent()

        composeTestRule.onNodeWithTag("HomeScreen_ErrorMessage").assertIsDisplayed().assertTextEquals(errorMessage)
        composeTestRule.onNodeWithTag("HomeScreen_RetryButton").assertIsDisplayed()

        // Verify interactions
        composeTestRule.onNodeWithTag("HomeScreen_RetryButton").performClick()
        verify { mockViewModel.refresh() }

        composeTestRule.onNodeWithTag("HomeScreen_HomePageList").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_LoadingIndicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_EmptyMessage").assertDoesNotExist()
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }

    @org.junit.Test
    fun homeScreen_emptyState_showsEmptyMessage() {
        homeStateFlow.value = HomeState(isLoading = false, homeLists = emptyList(), kotlin.error = null)
        setHomeScreenContent()

        composeTestRule.onNodeWithTag("HomeScreen_EmptyMessage").assertIsDisplayed()
        composeTestRule.onNodeWithTag("HomeScreen_HomePageList").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_LoadingIndicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_ErrorMessage").assertDoesNotExist()
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }

    @org.junit.Test
    fun homeScreen_contentState_displaysListsAndItems() {
        val sampleContentItems1 = kotlin.collections.listOf(ContentItem("id1", "Title 1", "url1"), ContentItem("id2", "Title 2", "url2"))
        val sampleContentItems2 = kotlin.collections.listOf(ContentItem("id3", "Title 3", "url3"))
        val sampleHomeLists = kotlin.collections.listOf(
            HomePageList("Section 1", sampleContentItems1),
            HomePageList("Section 2", sampleContentItems2)
        )

        homeStateFlow.value = HomeState(isLoading = false, homeLists = sampleHomeLists, kotlin.error = null)
        setHomeScreenContent()

        composeTestRule.onNodeWithTag("HomeScreen_HomePageList").assertIsDisplayed()

        // Check Section 1
        composeTestRule.onNodeWithTag("HomePageList_Title_Section 1").assertIsDisplayed().assertTextEquals("Section 1")
        composeTestRule.onNodeWithTag("HomePageList_ItemsRow_Section 1").assertIsDisplayed()
        // Item 1 in Section 1
        composeTestRule.onNodeWithTag("ContentItem_id1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ContentItem_Image_id1").assertIsDisplayed() // Basic kotlin.check for image placeholder
        composeTestRule.onNodeWithTag("ContentItem_Title_id1").assertIsDisplayed().assertTextEquals("Title 1")
        // Item 2 in Section 1
        composeTestRule.onNodeWithTag("ContentItem_id2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ContentItem_Image_id2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ContentItem_Title_id2").assertIsDisplayed().assertTextEquals("Title 2")

        // Check Section 2
        composeTestRule.onNodeWithTag("HomePageList_Title_Section 2").assertIsDisplayed().assertTextEquals("Section 2")
        composeTestRule.onNodeWithTag("HomePageList_ItemsRow_Section 2").assertIsDisplayed()
        // Item 1 in Section 2
        composeTestRule.onNodeWithTag("ContentItem_id3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ContentItem_Image_id3").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ContentItem_Title_id3").assertIsDisplayed().assertTextEquals("Title 3")

        // Assert other states are not visible
        composeTestRule.onNodeWithTag("HomeScreen_LoadingIndicator").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_ErrorMessage").assertDoesNotExist()
        composeTestRule.onNodeWithTag("HomeScreen_EmptyMessage").assertDoesNotExist()
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }

    @org.junit.Test
    fun homeScreen_pullToRefresh_triggersViewModelRefreshAndShowsIndicator() {
        // 1. Arrange: kotlin.collections.Set initial content state
        // Ensure enough items to make the list scrollable, otherwise swipeDown might not work as expected.
        val sampleContentItems = (1..10).map { ContentItem(id = "id$it", title = "Title $it", posterUrl = "url$it") }
        val sampleHomeLists = kotlin.collections.listOf(HomePageList(title = "Section 1", items = sampleContentItems))
        homeStateFlow.value = HomeState(isLoading = false, homeLists = sampleHomeLists, kotlin.error = null)
        setHomeScreenContent()

        // Define the behavior of mockViewModel.refresh() for this test
        // It should set isLoading = true to simulate data fetching.
        every { mockViewModel.refresh() } answers {
            homeStateFlow.value = HomeState(isLoading = true, homeLists = sampleHomeLists, kotlin.error = null) // Keep existing data while loading
        }

        // 2. Act: Perform pull-to-refresh gesture
        composeTestRule.onNodeWithTag("HomeScreen_HomePageList")
            .performTouchInput { swipeDown() }

        // Allow Compose to process the swipe and trigger LaunchedEffects, recompose
        composeTestRule.waitForIdle()

        // 3. Assert
        // Verify androidx.lifecycle.ViewModel's refresh method was called
        verify { mockViewModel.refresh() }

        // Verify the PullToRefreshContainer is displayed (its internal state shows the indicator)
        composeTestRule.onNodeWithTag("HomeScreen_PullToRefreshContainer").assertIsDisplayed()

        // Verify that the main circular progress bar is NOT displayed because pullToRefreshState.isRefreshing is true
        // The logic in HomeScreen: isLoading && !pullToRefreshState.isRefreshing && uiState.error == null
        // After swipeDown and viewModel.refresh() sets isLoading = true,
        // pullToRefreshState.isRefreshing is true, so the main indicator should not show.
        composeTestRule.onNodeWithTag("HomeScreen_LoadingIndicator", useUnmergedTree = true).assertDoesNotExist()

        // Cleanup: Simulate data loading complete to reset state for subsequent tests (if any) or teardown
        homeStateFlow.value = HomeState(isLoading = false, homeLists = sampleHomeLists, kotlin.error = null)
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }

    @org.junit.Test
    fun homeScreen_contentItemClick_invokesCallbackWithCorrectId() {
        // 1. Arrange
        val clickedItemIdSlot = slot<kotlin.String>()
        val mockOnItemClick = mockk<(kotlin.String) -> kotlin.Unit>(relaxed = true)
        every { mockOnItemClick.invoke(capture(clickedItemIdSlot)) } just runs // Capture argument

        val testItemId = "id1"
        val sampleContentItems = kotlin.collections.listOf(
            ContentItem(testItemId, "Title 1", "url1"),
            ContentItem("id2", "Title 2", "url2")
        )
        val sampleHomeLists = kotlin.collections.listOf(HomePageList("Section 1", sampleContentItems))
        homeStateFlow.value = HomeState(isLoading = false, homeLists = sampleHomeLists, kotlin.error = null)

        // kotlin.collections.Set content, passing the mock callback
        setHomeScreenContent(onContentItemClick = mockOnItemClick)

        // 2. Act
        // Locate the specific item and click it
        composeTestRule.onNodeWithTag("ContentItem_$testItemId").performClick()
        composeTestRule.waitForIdle() // Ensure click processing

        // 3. Assert
        // Verify the mock callback was invoked with the correct item ID
        verify { mockOnItemClick.invoke(testItemId) }
        // Additionally, kotlin.check the captured value if needed, though verify is usually sufficient
        kotlin.assert(clickedItemIdSlot.isCaptured) { "Callback was not invoked." }
        kotlin.test.assertEquals(testItemId, clickedItemIdSlot.captured, "Callback invoked with wrong ID.")
        composeTestRule.onRoot().assertHasNoMergeConflicts()
    }
}
