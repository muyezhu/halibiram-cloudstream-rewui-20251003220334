package com.lagradost.cloudstream3.ui.details

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow // Added for recommendations
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack // Added for back button
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info // Added for EmptyStateView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.lagradost.cloudstream3.ui.EmptyStateView // Added import
import com.lagradost.cloudstream3.ui.ErrorStateView
// import androidx.compose.runtime.collectAsState // Replaced by collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember // Added for FocusRequester
import androidx.compose.ui.focus.FocusRequester // Added
import androidx.compose.ui.focus.focusRequester // Added
import androidx.compose.ui.focus.focusOrder // Added
import androidx.compose.ui.hapticfeedback.HapticFeedback // Added
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Added
import androidx.compose.ui.platform.LocalHapticFeedback // Added
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added import
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext // Added for ImageRequest
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage // Changed from rememberAsyncImagePainter
import coil.request.ImageRequest // Added for AsyncImage
import com.lagradost.cloudstream3.R // For placeholder/error drawables

// Assuming these are defined in DetailsViewModel or related data classes
// data class DetailsData(...)
// data class ContentItem(...) // Already used in AppNavigation
// data class Season(...)
// data class Episode(...)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    viewModel: DetailsViewModel,
    onNavigateBack: () -> Unit,
    onPlayEpisode: (contentId: String, episodeId: String) -> Unit,
    onPlayMovie: (contentId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current // Instance for DetailsScreen level

    val (
        backButton, playButton, watchlistButton, seasonTabsRef, episodesListRef, recommendationsListRef
    ) = remember { FocusRequester.createRefs() }

    // Initial focus on the back button
    LaunchedEffect(Unit) {
        backButton.requestFocus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.details?.item?.name ?: "Details") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .focusRequester(backButton)
                            .focusOrder(backButton) {
                                // Define next focus target if needed, e.g., playButton
                                next = playButton // Example, depends on layout
                            }
                    ) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                uiState.error != null -> {
                    ErrorStateView(
                        errorMessage = uiState.error!!, // Error is not null here
                        onRetry = { viewModel.loadDetails() }, // Assuming viewModel.loadDetails() is the retry mechanism
                        modifier = Modifier.fillMaxSize().align(Alignment.Center).padding(16.dp)
                    )
                }
                uiState.details != null -> {
                    val details = uiState.details!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(details.item.posterUrl)
                                .crossfade(true)
                                .placeholder(R.drawable.default_cover) // Ensure this drawable exists
                                .error(R.drawable.default_cover)       // Ensure this drawable exists
                                .build(),
                            contentDescription = stringResource(R.string.poster_for_details_item, details.item.name),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2 / 3f), // Applied aspect ratio, removed fixed height
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(text = details.item.name, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            details.year?.let {
                                Text(text = "Year: $it", style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(text = "Genres: ${details.genres.joinToString()}", style = MaterialTheme.typography.bodyLarge)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = details.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp), // Added padding for visual separation
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (details.seasons.isNullOrEmpty()) { // Is a movie
                                        onPlayMovie(details.item.id)
                                    } else { // Is a TV Show
                                        val firstEpisodeId = details.seasons.firstOrNull()?.episodes?.firstOrNull()?.id
                                        if (firstEpisodeId != null) {
                                            onPlayEpisode(details.item.id, firstEpisodeId)
                                        }
                                    }
                                },
                                enabled = details.seasons.isNullOrEmpty() || details.seasons?.firstOrNull()?.episodes?.isNotEmpty() == true,
                                modifier = Modifier
                                    .focusRequester(playButton)
                                    .focusOrder(playButton) {
                                        previous = backButton // Or left = backButton if more appropriate
                                        right = watchlistButton // Next item in the row
                                        down = seasonTabsRef // Navigate down to season tabs
                                    }
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play")
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(text = if (details.seasons.isNullOrEmpty()) "Play Movie" else "Play First Episode")
                            }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleWatchlist()
                                },
                                modifier = Modifier
                                    .focusRequester(watchlistButton)
                                    .focusOrder(watchlistButton) {
                                        left = playButton // Previous item in the row
                                        down = seasonTabsRef // Navigate down to season tabs
                                    }
                            ) {
                                Icon(
                                    imageVector = if (uiState.isWatchlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Toggle Watchlist",
                                    tint = if (uiState.isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        details.seasons?.let { seasons ->
                            if (seasons.isNotEmpty()) {
                                Text(text = "Seasons", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                SeasonTabs(
                                    seasons = seasons,
                                    selectedSeasonNumber = uiState.selectedSeasonNumber,
                                    onSeasonSelected = { viewModel.selectSeason(it) },
                                    modifier = Modifier
                                        .focusRequester(seasonTabsRef)
                                        .focusOrder(seasonTabsRef) {
                                            // up = playButton // Example focus order from play button
                                            // down = episodesListRef // Next focus to episode list
                                        }
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val selectedSeason = seasons.find { it.seasonNumber == uiState.selectedSeasonNumber }
                                selectedSeason?.let {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(episodesListRef)
                                            .focusOrder(episodesListRef) {
                                                up = seasonTabsRef // From list block to tabs block
                                                down = recommendationsListRef // From list block to recommendations block
                                            }
                                    ) {
                                        val episodes = it.episodes
                                        val episodeFocusRequesters = remember(episodes.size) {
                                            List(episodes.size) { FocusRequester() }
                                        }

                                        items(episodes.size, key = { index -> episodes[index].id }) { episodeIndex ->
                                            val episode = episodes[episodeIndex]
                                            val episodeItemModifier = Modifier
                                                .focusRequester(episodeFocusRequesters[episodeIndex])
                                                .focusOrder(episodeFocusRequesters[episodeIndex]) {
                                                    if (episodeIndex > 0) {
                                                        up = episodeFocusRequesters[episodeIndex - 1]
                                                    } else {
                                                        // First item's 'up' goes to the SeasonTabs block
                                                        up = seasonTabsRef
                                                    }
                                                    if (episodeIndex < episodes.size - 1) {
                                                        down = episodeFocusRequesters[episodeIndex + 1]
                                                    } else {
                                                        // Last item's 'down' goes to the RecommendationsList block
                                                        down = recommendationsListRef
                                                    }
                                                }
                                            EpisodeItem(
                                                episode = episode,
                                                onClick = { onPlayEpisode(details.item.id, episode.id) },
                                                modifier = episodeItemModifier
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        details.recommendations?.let { recommendations ->
                            if (recommendations.isNotEmpty()) {
                                Text(text = "Recommendations", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(recommendationsListRef)
                                        .focusOrder(recommendationsListRef) {
                                            up = episodesListRef // From recommendations block to episodes block
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val recommendationItems = recommendations
                                    val recommendationFocusRequesters = remember(recommendationItems.size) {
                                        List(recommendationItems.size) { FocusRequester() }
                                    }
                                    items(recommendationItems.size, key = { index -> recommendationItems[index].id }) { recommendationIndex ->
                                        val recommendation = recommendationItems[recommendationIndex]
                                        val recommendationItemModifier = Modifier
                                            .focusRequester(recommendationFocusRequesters[recommendationIndex])
                                            .focusOrder(recommendationFocusRequesters[recommendationIndex]) {
                                                if (recommendationIndex > 0) left = recommendationFocusRequesters[recommendationIndex - 1]
                                                if (recommendationIndex < recommendationItems.size - 1) right = recommendationFocusRequesters[recommendationIndex + 1]
                                                up = episodesListRef // All items' 'up' can go to episode list
                                            }
                                            .padding(vertical = 4.dp)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                /* TODO: Handle click */
                                            }

                                        Text(
                                            text = recommendation.name,
                                            style = MaterialTheme.typography.labelLarge, // Added style
                                            modifier = recommendationItemModifier
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    EmptyStateView(
                        message = "No details available.",
                        icon = Icons.Filled.Info,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SeasonTabs(
    seasons: List<Season>,
    selectedSeasonNumber: Int,
    onSeasonSelected: (Int) -> Unit,
    modifier: Modifier = Modifier, // Ensure modifier is accepted
    episodesListFocusRequester: FocusRequester,
    actionButtonsFocusRequester: FocusRequester // e.g., playButton or a collective one
) {
    val haptic = LocalHapticFeedback.current // Haptic feedback for Tabs
    val tabFocusRequesters = remember(seasons.size) { List(seasons.size) { FocusRequester() } }

    // Optional: If needed, focus the selected tab when the list of seasons changes or selection changes.
    LaunchedEffect(selectedSeasonNumber, seasons) {
        val selectedIndex = seasons.indexOfFirst { it.seasonNumber == selectedSeasonNumber }
        if (selectedIndex != -1 && selectedIndex < tabFocusRequesters.size) {
            // tabFocusRequesters[selectedIndex].requestFocus() // This might be too aggressive
        }
    }

    ScrollableTabRow(
        selectedTabIndex = seasons.indexOfFirst { it.seasonNumber == selectedSeasonNumber }.coerceAtLeast(0),
        edgePadding = 0.dp,
        modifier = modifier // Apply the modifier passed (which includes parent's focusRequester and focusOrder)
    ) {
        seasons.forEachIndexed { index, season ->
            Tab(
                selected = season.seasonNumber == selectedSeasonNumber,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeasonSelected(season.seasonNumber)
                },
                text = { Text(text = "Season ${season.seasonNumber}") },
                modifier = Modifier
                    .focusRequester(tabFocusRequesters[index])
                    .focusOrder(tabFocusRequesters[index]) {
                        if (index > 0) left = tabFocusRequesters[index - 1]
                        if (index < seasons.size - 1) right = tabFocusRequesters[index + 1]
                        down = episodesListFocusRequester
                        up = actionButtonsFocusRequester
                    }
            )
        }
    }
}

@Composable
fun EpisodeItem(
    episode: Episode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier // Added modifier for focus
) {
    val haptic = LocalHapticFeedback.current // Haptic feedback for EpisodeItem
    ElevatedCard(
        modifier = modifier // Apply the modifier here
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics(mergeDescendants = true) { role = Role.Button },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = episode.title ?: "Episode ${episode.episodeNumber}", // TODO: stringResource
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                episode.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

// Dummy data classes if not defined in ViewModel - REMOVE IF DEFINED IN VIEWMODEL
// Dummy data classes removed as they are expected from ViewModel or other common modules.
