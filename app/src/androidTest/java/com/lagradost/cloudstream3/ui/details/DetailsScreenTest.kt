package com.lagradost.cloudstream3.ui.details

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lagradost.cloudstream3.ui.home.ContentItem
import kotlinx.coroutines.flow.MutableStateFlow

// Mock ViewModel for UI tests
class MockDetailsViewModel(initialState: DetailsScreenState, private val savedStateHandle: SavedStateHandle) : DetailsViewModel(savedStateHandle) {
    private val _mockUiState = MutableStateFlow(initialState)
    override val uiState = _mockUiState

    // Properties to track method calls for testing
    var playEpisodeCalledWith: Pair<String, String?>? = null
    var playFirstEpisodeCalled: Boolean = false // To directly check if playFirstEpisode was called
    var refreshCalled: Boolean = false


    fun setState(newState: DetailsScreenState) {
        _mockUiState.value = newState
    }

    override fun selectSeason(seasonNumber: Int) {
        _mockUiState.value = _mockUiState.value.copy(selectedSeasonNumber = seasonNumber)
    }

    override fun playEpisode(episodeId: String, episodeTitle: String?) {
        // This method is actually called by playFirstEpisode in the real VM,
        // but here we can use it to track direct calls if DetailsScreen calls it.
        // For this mock, let's assume DetailsScreen calls playEpisode directly for specific episodes.
        playEpisodeCalledWith = Pair(episodeId, episodeTitle)
    }

    override fun playFirstEpisode() {
        playFirstEpisodeCalled = true
        // Simulate what the real ViewModel might do: find and "play" the first episode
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


@RunWith(AndroidJUnit4::class)
class DetailsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val mockMovieId = "movie1"
    private val mockTvShowId = "tvShow1"

    private fun createMockViewModel(
        itemId: String,
        initialDetails: ContentDetails? = null,
        isLoading: Boolean = false,
        error: String? = null,
        isWatchlistedInitial: Boolean = false // Added for watchlist testing
    ): MockDetailsViewModel {
        val savedStateHandle = SavedStateHandle().apply { set("itemId", itemId) }
        val initialState = DetailsScreenState(
            isLoading = isLoading,
            details = initialDetails,
            error = error,
            selectedSeasonNumber = initialDetails?.seasons?.firstOrNull()?.seasonNumber ?: 1,
            isWatchlisted = isWatchlistedInitial
        )
        return MockDetailsViewModel(initialState, savedStateHandle)
    }

    private val sampleMovie = ContentDetails(
        item = ContentItem(mockMovieId, "Test Movie Title", "http://example.com/movie_poster.jpg"),
        summary = "This is a great movie summary.",
        genres = listOf("Action", "Sci-Fi"),
        year = 2022,
        seasons = null, // No seasons for a movie
        recommendations = listOf(ContentItem("rec1", "Reco Movie 1", "http://example.com/rec_poster1.jpg"))
    )

    private val sampleTvShow = ContentDetails(
        item = ContentItem(mockTvShowId, "Test TV Show", "http://example.com/tv_poster.jpg"),
        summary = "This is an awesome TV series.",
        genres = listOf("Drama", "Mystery"),
        year = 2023,
        seasons = listOf(
            Season(1, (1..5).map { Episode("s1e$it", it, 1, "S1 Episode $it", "Desc S1E$it", "http://example.com/s1e$it_poster.jpg") }),
            Season(2, (1..3).map { Episode("s2e$it", it, 2, "S2 Episode $it", "Desc S2E$it", "http://example.com/s2e$it_poster.jpg") })
        ),
        recommendations = listOf(ContentItem("recTv1", "Reco TV 1", "http://example.com/rec_poster_tv1.jpg"))
    )

    // Mock callbacks
    private val mockOnNavigateBack: () -> Unit = mockk(relaxed = true)
    private val mockOnPlayEpisode: (String, String) -> Unit = mockk(relaxed = true)
    private val mockOnPlayMovie: (String) -> Unit = mockk(relaxed = true)


    @Test
    fun detailsScreen_displaysLoadingIndicator() {
        val viewModel = createMockViewModel(mockMovieId, isLoading = true)
        composeTestRule.setContent {
            CloudstreamTheme {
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

    @Test
    fun detailsScreen_displaysError() {
        val viewModel = createMockViewModel(mockMovieId, error = "Network Error 404")
        composeTestRule.setContent {
            CloudstreamTheme {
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

    @Test
    fun detailsScreen_displaysEmptyState() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = null, isLoading = false, error = null)
        composeTestRule.setContent {
            CloudstreamTheme {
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

    @Test
    fun movieDetails_displaysCorrectly_and_playButtonWorks() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        composeTestRule.onNodeWithText("Test Movie Title").assertIsDisplayed()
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

    @Test
    fun tvShowDetails_displaysSeasonsAndEpisodes_and_playFirstEpisodeButtonWorks() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        composeTestRule.onNodeWithText("Test TV Show").assertIsDisplayed()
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

    @Test
    fun tvShowDetails_selectSeasonUpdatesEpisodes_and_episodeClickWorks() {
        val viewModel = createMockViewModel(mockTvShowId, initialDetails = sampleTvShow)
        composeTestRule.setContent {
            CloudstreamTheme {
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
        assertEquals(2, viewModel.uiState.value.selectedSeasonNumber) // Verify ViewModel state update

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

    @Test
    fun watchlistButton_togglesStateInViewModel() {
        val initialWatchlistStatus = true // Start with true to test both toggles
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie, isWatchlistedInitial = initialWatchlistStatus)
        composeTestRule.setContent {
            CloudstreamTheme {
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
        assertFalse(viewModel.uiState.value.isWatchlisted) // ViewModel state should toggle

        // Click to add to watchlist
        watchlistButton.performClick()
        assertTrue(viewModel.uiState.value.isWatchlisted) // ViewModel state should toggle back
    }

    @Test
    fun topAppBar_displaysTitleAndBackButton_backButtonClickInvokesCallback() {
        val viewModel = createMockViewModel(mockMovieId, initialDetails = sampleMovie)
        composeTestRule.setContent {
            CloudstreamTheme {
                DetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = mockOnNavigateBack,
                    onPlayEpisode = mockOnPlayEpisode,
                    onPlayMovie = mockOnPlayMovie
                )
            }
        }

        // Check TopAppBar title (uses movie name from details)
        // The TopAppBar might show this text directly or within a child Text composable.
        // This assertion assumes the title is directly findable by the movie name.
        composeTestRule.onNodeWithText(sampleMovie.item.name).assertIsDisplayed()

        // Check back button and click it
        val backButton = composeTestRule.onNodeWithContentDescription("Back")
        backButton.assertIsDisplayed()
        backButton.performClick()
        verify { mockOnNavigateBack.invoke() }
    }
}
