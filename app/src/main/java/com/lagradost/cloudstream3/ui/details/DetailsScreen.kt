package com.lagradost.cloudstream3.ui.details

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow // Added for recommendations
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack // Added for back button
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
// import androidx.compose.runtime.collectAsState // Replaced by collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Added import
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext // Added for ImageRequest
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Info // For EmptyStateView icon
import com.lagradost.cloudstream3.ui.ErrorStateView
import com.lagradost.cloudstream3.ui.EmptyStateView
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
    onPlayMovie: (contentId: String) -> Unit,
    onRecommendationClick: (com.lagradost.cloudstream3.ui.home.ContentItem) -> Unit // Added
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val watchlistMessage by viewModel.watchlistMessage.collectAsStateWithLifecycle() // Collect message

    val snackbarHostState = remember { SnackbarHostState() }
    val episodesListState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }
    val recommendationsListState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }

    LaunchedEffect(watchlistMessage) {
        watchlistMessage?.let {
            snackbarHostState.showSnackbar(message = it)
            viewModel.clearWatchlistMessage() // Reset the message state
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }, // Add SnackbarHost
        topBar = {
            TopAppBar(
                title = { Text(uiState.details?.item?.name ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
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
                        modifier = Modifier.align(Alignment.Center).fillMaxSize(),
                        errorMessage = uiState.error ?: stringResource(R.string.generic_error_message),
                        onRetry = { viewModel.refresh() }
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), // Changed arrangement
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (details.seasons.isNullOrEmpty()) { // Is a movie
                                        onPlayMovie(details.item.id)
                                    } else { // Is a TV Show
                                        val firstEpisodeId = details.seasons.firstOrNull()?.episodes?.firstOrNull()?.id
                                        if (firstEpisodeId != null) {
                                            onPlayEpisode(details.item.id, firstEpisodeId)
                                        } else {
                                            // Optionally: Show a toast or log if no episodes found
                                        }
                                    }
                                },
                                enabled = details.seasons.isNullOrEmpty() || details.seasons?.firstOrNull()?.episodes?.isNotEmpty() == true
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play")
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(text = if (details.seasons.isNullOrEmpty()) "Play Movie" else "Play First Episode")
                            }

                            IconButton(onClick = { viewModel.toggleWatchlist() }) {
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
                                    onSeasonSelected = { viewModel.selectSeason(it) }
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val selectedSeason = seasons.find { it.seasonNumber == uiState.selectedSeasonNumber }
                                selectedSeason?.let {
                                    LazyColumn(
                                    state = episodesListState, // Apply the state
                                        modifier = Modifier
                                            .fillMaxWidth()
                                        // Removed heightIn(max = 300.dp)
                                    ) {
                                        items(it.episodes, key = { episode -> episode.id }) { episode ->
                                            EpisodeItem(episode = episode, onClick = {
                                                onPlayEpisode(details.item.id, episode.id)
                                            })
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp)) // Corrected Spacer placement
                        details.recommendations?.let { recommendations ->
                            if (recommendations.isNotEmpty()) {
                                Text(text = "Recommendations", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(
                                    state = recommendationsListState, // Apply the state
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(recommendations, key = { recommendation -> recommendation.id }) { recommendation ->
                                        // Assuming ContentCard is defined in AppNavigation or similar scope
                                        // For now, using a simple Text as a placeholder if ContentCard is not accessible
                                        // If ContentCard is accessible, use:
                                        // ContentCard(item = recommendation, onClick = { /* nav to rec details */ })
                                        Text(
                                            text = recommendation.name, // Assuming recommendation has a name property
                                            modifier = Modifier
                                                .padding(vertical = 4.dp)
                                                .clickable {
                                                    onRecommendationClick(recommendation) // Changed
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    EmptyStateView(
                        modifier = Modifier.align(Alignment.Center).fillMaxSize(),
                        message = stringResource(R.string.details_no_info_available),
                        icon = Icons.Filled.Info
                    )
                }
            }
        }
    }
}

@Composable
fun SeasonTabs(
    seasons: List<Season>, // Assuming Season is defined in ViewModel
    selectedSeasonNumber: Int,
    onSeasonSelected: (Int) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = seasons.indexOfFirst { it.seasonNumber == selectedSeasonNumber }.coerceAtLeast(0),
        edgePadding = 0.dp
    ) {
        seasons.forEach { season ->
            Tab(
                selected = season.seasonNumber == selectedSeasonNumber,
                onClick = { onSeasonSelected(season.seasonNumber) },
                text = { Text(text = "${stringResource(R.string.season)} ${season.seasonNumber}") }
            )
        }
    }
}

@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit) { // Assuming Episode is defined in ViewModel
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = episode.title ?: "${stringResource(R.string.episode)} ${episode.episodeNumber}",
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
