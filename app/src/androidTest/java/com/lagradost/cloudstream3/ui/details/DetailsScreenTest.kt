package com.lagradost.cloudstream3.ui.details



// Mock androidx.lifecycle.ViewModel for UI tests
class MockDetailsViewModel(initialState: DetailsScreenState, private val savedStateHandle: androidx.lifecycle.SavedStateHandle) : DetailsViewModel(savedStateHandle) {
    private val _mockUiState = kotlinx.coroutines.flow.MutableStateFlow(initialState)
    override val uiState = _mockUiState

    // Properties to track method calls for testing
    var playEpisodeCalledWith: kotlin.Pair<kotlin.String, kotlin.String?>? = null
    var playFirstEpisodeCalled: kotlin.Boolean = false // To directly kotlin.check if playFirstEpisode was called
    var refreshCalled: kotlin.Boolean = false


    fun setState(newState: DetailsScreenState) {
        _mockUiState.value = newState
    }

    override fun selectSeason(seasonNumber: kotlin.Int) {
        _mockUiState.value = _mockUiState.value.copy(selectedSeasonNumber = seasonNumber)
    }

    override fun playEpisode(episodeId: kotlin.String, episodeTitle: kotlin.String?) {
        // This method is actually called by playFirstEpisode in the real VM,
        // but here we can use it to track direct calls if DetailsScreen calls it.
        // For this mock, let's assume DetailsScreen calls playEpisode directly for specific episodes.
        playEpisodeCalledWith = kotlin.Pair(episodeId, episodeTitle)
    }

    override fun playFirstEpisode() {
        playFirstEpisodeCalled = true
        // Simulate what the real androidx.lifecycle.ViewModel might do: find and "play" the first episode
        val currentDetails = _mockUiState.value.details
        val currentSelectedSeasonNumber = _mockUiState.value.selectedSeasonNumber
        currentDetails?.seasons?.find { it.seasonNumber == currentSelectedSeasonNumber }?.episodes?.firstOrNull()?.let { firstEpisode ->
            // To align with how DetailsScreen invokes actions, this mock should not directly call onPlayEpisode.
            // Instead, the screen invokes onPlayEpisode/onPlayMovie which are tested via mockk.
            // This method in the mock VM is for verifying the screen called the VM's method.
        }
    }

    override fun toggleWatchlist() {
         _mockUiState.value = _mockUiState.value.copy(isWatchlisted = !_mockUiState.value.isWatchlisted)
    }

    override fun refresh() {
        refreshCalled = true
        // Simulate refresh logic if needed, e.g., setState to loading then new data
    }
}


@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class DetailsScreenTest {

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    private val mockMovieId = "movie1"
    private val mockTvShowId = "tvShow1"

    private fun createMockViewModel(
        itemId: kotlin.String,
        initialDetails: ContentDetails? = null,
        isLoading: kotlin.Boolean = false,
        kotlin.error: kotlin.String? = null,
        isWatchlistedInitial: kotlin.Boolean = false // Added for watchlist testing
    ): MockDetailsViewModel {
        val savedStateHandle = androidx.lifecycle.SavedStateHandle().apply { set("itemId", itemId) }
        val initialState = DetailsScreenState(
            isLoading = isLoading,
            details = initialDetails,
            kotlin.error = kotlin.error,
            selectedSeasonNumber = initialDetails?.seasons?.firstOrNull()?.seasonNumber ?: 1,
            isWatchlisted = isWatchlistedInitial
        )
        return MockDetailsViewModel(initialState, savedStateHandle)
    }

    private val sampleMovie = ContentDetails(
        item = com.lagradost.cloudstream3.ui.home.ContentItem(mockMovieId, "org.junit.Test Movie Title", "http://example.com/movie_poster.jpg"),
        summary = "This is a great movie summary.",
        genres = kotlin.collections.listOf("Action", "Sci-Fi"),
        year = 2022,
        seasons = null, // No seasons for a movie
        recommendations = kotlin.collections.listOf(com.lagradost.cloudstream3.ui.home.ContentItem("rec1", "Reco Movie 1", "http://example.com/rec_poster1.jpg"))
    )

    private val sampleTvShow = ContentDetails(
        item = com.lagradost.cloudstream3.ui.home.ContentItem(mockTvShowId, "org.junit.Test TV Show", "http://example.com/tv_poster.jpg"),
        summary = "This is an awesome TV series.",
        genres = kotlin.collections.listOf("Drama", "Mystery"),
        year = 2023,
        seasons = kotlin.collections.listOf(
            Season(1, (1..5).map { Episode("s1e$it", it, 1, "S1 Episode $it", "Desc S1E$it", "http://example.com/s1e$it_poster.jpg") }),
            Season(2, (1..3).map { Episode("s2e$it", it, 2, "S2 Episode $it", "Desc S2E$it", "http://example.com/s2e$it_poster.jpg") })
        ),
        recommendations = kotlin.collections.listOf(com.lagradost.cloudstream3.ui.home.ContentItem("recTv1", "Reco TV 1", "http://example.com/rec_poster_tv1.jpg"))
    )

    // Mock callbacks
    private val mockOnNavigateBack: () -> kotlin.Unit = mockk(relaxed = true)
    private val mockOnPlayEpisode: (kotlin.String, kotlin.String) -> kotlin.Unit = mockk(relaxed = true)
    private val mockOnPlayMovie: (kotlin.String) -> kotlin.Unit = mockk(relaxed = true)


    @org.junit.Test
    fun detailsScreen_displaysLoadingIndicator() {
        val viewModel = createMockViewModel(mockMovieId, isLoading = true)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }
        // Check for a CircularProgressIndicator. Assuming it's the only one.
        composeTestRule.onNode(isAssignableFrom(CircularProgressIndicator::class.java)).assertIsDisplayed()
    }

    @org.junit.Test
    fun detailsScreen_displaysError() {
        val viewModel = createMockViewModel(mockMovieId, kotlin.error = "Network Error 404")
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }
        composeTestRule.onNodeWithText("Error: Network Error 404").assertIsDisplayed()
    }

    @org.junit.Test
    fun detailsScreen_displaysEmptyState() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = null, isLoading = false, kotlin.error = null)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }
        composeTestRule.onNodeWithText("No details available.").assertIsDisplayed()
    }

    @org.junit.Test
    fun movieDetails_displaysCorrectly_and_playButtonWorks() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        composeTestRule.onNodeWithText("org.junit.Test Movie Title").assertIsDisplayed()
        composeTestRule.onNodeWithText("This is a great movie summary.", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Year: 2022").assertIsDisplayed()
        composeTestRule.onNodeWithText("Genres: Action, Sci-Fi").assertIsDisplayed()

        // Check that season tabs are NOT displayed for a movie
        composeTestRule.onNodeWithText("Seasons", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Season 1", substring = true).assertDoesNotExist()

        // Verify "Play Movie" button and its action
        val playMovieButton = composeTestRule.onNodeWithText("Play Movie")
        playMovieButton.assertIsDisplayed()
        playMovieButton.performClick()
        verify { mockOnPlayMovie.invoke(mockMovieId) }

        composeTestRule.onNodeWithContentDescription("Toggle Watchlist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reco Movie 1").assertIsDisplayed() // Updated recommendation text
    }

    @org.junit.Test
    fun tvShowDetails_displaysSeasonsAndEpisodes_and_playFirstEpisodeButtonWorks() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        composeTestRule.onNodeWithText("org.junit.Test TV Show").assertIsDisplayed()
        composeTestRule.onNodeWithText("This is an awesome TV series.", substring = true).assertIsDisplayed() // Added substring = true

        // Check that season tabs ARE displayed
        composeTestRule.onNodeWithText("Seasons", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Season 2").assertIsDisplayed()

        // Check for episodes of the default selected season (Season 1) (using updated sample data)
        composeTestRule.onNodeWithText("S1 Episode 1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Desc S1E1", useUnmergedTree = true).assertIsDisplayed()

        // Verify "Play First Episode" button and its action
        val playFirstEpisodeButton = composeTestRule.onNodeWithText("Play First Episode")
        playFirstEpisodeButton.assertIsDisplayed()
        playFirstEpisodeButton.performClick()
        val firstEpisodeId = sampleTvShow.seasons!!.first().episodes.first().id // Get ID from sample data
        verify { mockOnPlayEpisode.invoke(mockTvShowId, eq(firstEpisodeId)) }

        composeTestRule.onNodeWithContentDescription("Toggle Watchlist").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reco TV 1").assertIsDisplayed() // Check recommendations
    }

    @org.junit.Test
    fun tvShowDetails_selectSeasonUpdatesEpisodes_and_episodeClickWorks() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        // Initially Season 1 episodes are shown (using updated episode title from sample data)
        composeTestRule.onNodeWithText("S1 Episode 1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Desc S1E1", useUnmergedTree = true).assertIsDisplayed()

        // Click on "Season 2" tab
        composeTestRule.onNodeWithText("Season 2").performClick()
        assertEquals(2, viewModel.uiState.value.selectedSeasonNumber) // Verify androidx.lifecycle.ViewModel state update

        // Check for Season 2, Episode 1
        composeTestRule.onNodeWithText("S2 Episode 1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Desc S2E1", useUnmergedTree = true).assertIsDisplayed()

        // Ensure Season 1 Episode 5 is no longer visible
         composeTestRule.onNodeWithText("Desc S1E5", useUnmergedTree = true).assertDoesNotExist()

        // Click on the first episode of Season 2 ("S2 Episode 1")
        composeTestRule.onNodeWithText("S2 Episode 1", useUnmergedTree = true).performClick()
        val expectedEpisodeIdS2E1 = sampleTvShow.seasons?.get(1)?.episodes?.get(0)?.id ?: ""
        verify { mockOnPlayEpisode.invoke(mockTvShowId, eq(expectedEpisodeIdS2E1)) }
    }

    @org.junit.Test
    fun watchlistButton_togglesStateInViewModel() {
        val initialWatchlistStatus = true // Start with true to test both toggles
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie, isWatchlistedInitial = initialWatchlistStatus)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        val watchlistButton = composeTestRule.onNodeWithContentDescription("Toggle Watchlist")
        watchlistButton.assertIsDisplayed()
        assertEquals(initialWatchlistStatus, viewModel.uiState.value.isWatchlisted)

        // Click to remove from watchlist (since initial is true)
        watchlistButton.performClick()
        assertFalse(viewModel.uiState.value.isWatchlisted) // androidx.lifecycle.ViewModel state should toggle

        // Click to add to watchlist
        watchlistButton.performClick()
        assertTrue(viewModel.uiState.value.isWatchlisted) // androidx.lifecycle.ViewModel state should toggle back
    }

    @org.junit.Test
    fun topAppBar_displaysTitleAndBackButton_backButtonClickInvokesCallback() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        // Check androidx.compose.material3.TopAppBar title (uses movie name from details)
        // The androidx.compose.material3.TopAppBar might show this text directly or within a child androidx.compose.material3.Text composable.
        // This assertion assumes the title is directly findable by the movie name.
        composeTestRule.onNodeWithText(sampleMovie.item.name).assertIsDisplayed()

        // Check back button and click it
        val backButton = composeTestRule.onNodeWithContentDescription("Back")
        backButton.assertIsDisplayed()
        backButton.performClick()
        verify { mockOnNavigateBack.invoke() }
    }
}
