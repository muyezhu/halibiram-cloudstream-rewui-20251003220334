package com.lagradost.cloudstream3.ui

// ... other imports (ensure PlayerViewModel is imported)
import android.util.Log // For logging
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn // Already imported
import androidx.compose.foundation.lazy.LazyRow // Already imported
import androidx.compose.foundation.lazy.items // Already imported
import androidx.compose.foundation.selection.toggleable // For SettingItem
import androidx.compose.foundation.shape.RoundedCornerShape // Already imported via DetailsScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.* // Import all filled icons for player
// Specific icons for SettingsScreen examples
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert // For an overflow menu icon
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip // Already imported via DetailsScreen
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale // Already imported
import androidx.compose.ui.platform.LocalContext // Already imported
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight // Already imported
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp // Already imported
import androidx.compose.ui.unit.sp // Already imported
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Already imported
import androidx.lifecycle.viewmodel.compose.viewModel // Already imported
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import coil.compose.rememberAsyncImagePainter // Already imported
import coil.request.ImageRequest // Already imported
import com.lagradost.cloudstream3.R // Already imported
import com.lagradost.cloudstream3.ui.details.DetailsViewModel // Already imported
import com.lagradost.cloudstream3.ui.details.Episode // Already imported
import com.lagradost.cloudstream3.ui.home.ContentItem // Already imported
import com.lagradost.cloudstream3.ui.home.HomePageList // Already imported
import com.lagradost.cloudstream3.ui.home.HomeViewModel // Already imported
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.search.SearchViewModel // Already imported
import com.lagradost.cloudstream3.utils.ShareUtils // Import new ShareUtils
import java.util.concurrent.TimeUnit


// AppNavigation NavHost definition
@Composable
fun AppNavigation(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Screen.Home.route, modifier = modifier) {
        composable(Screen.Home.route) {
            HomeScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id)) // Corrected to createDetailsRoute
            })
        }
        composable(Screen.Search.route) {
            SearchScreen(onContentClick = { item ->
                navController.navigate(Screen.Details.createDetailsRoute(item.id)) // Corrected to createDetailsRoute
            })
        }
        composable(Screen.Library.route) { LibraryScreen() }
        composable(Screen.Settings.route) { SettingsScreen() }

        composable(
            route = Screen.Details.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) {
            DetailsScreen(
                onNavigateBack = { navController.popBackStack() },
                onPlayEpisode = { contentId, episodeId ->
                    navController.navigate(Screen.Player.createPlayerRoute(contentId, episodeId))
                },
                onPlayMovie = { contentId ->
                     navController.navigate(Screen.Player.createPlayerRoute(contentId))
                }
            )
        }
        composable(
            route = Screen.Player.route,
            arguments = listOf(
                navArgument("contentId") { type = NavType.StringType },
                navArgument("episodeId") { type = NavType.StringType; nullable = true }
            )
        ) {
            PlayerScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel(),
    onContentClick: (ContentItem) -> Unit
) {
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val pullToRefreshState = rememberPullToRefreshState()

    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            homeViewModel.refresh()
        }
    }

    // Update the refreshing state based on the ViewModel's isLoading state
    // This stops the indicator when data is loaded
    LaunchedEffect(homeState.isLoading) {
        if (!homeState.isLoading) {
            pullToRefreshState.endRefresh()
        }
    }


    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Cloudstream") })
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(pullToRefreshState.nestedScrollConnection)
        ) {
            if (homeState.error != null && homeState.homeLists.isEmpty()) {
                // Show error only if there's no data to display
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: ${homeState.error}")
                }
            } else if (homeState.isLoading && homeState.homeLists.isEmpty()) {
                // Show loading indicator only on initial load
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
                ) {
                    items(homeState.homeLists) { list ->
                        HomePageCategory(homePageList = list, onContentClick = onContentClick)
                    }
                }
            }

            PullToRefreshContainer(
                state = pullToRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
fun HomePageCategory(
    homePageList: HomePageList,
    onContentClick: (ContentItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 8.dp)) {
        Text(
            text = homePageList.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(homePageList.items) { item ->
                ContentCard(item = item, onClick = { onContentClick(item) })
            }
        }
    }
}

@Composable
fun ContentCard(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .width(150.dp)
            .clickable(onClick = onClick)
    ) {
        Column {
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(item.posterUrl)
                        .placeholder(R.drawable.default_cover)
                        .error(R.drawable.default_cover)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = item.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f) // Standard poster aspect ratio
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Text(
                text = item.title,
                modifier = Modifier.padding(12.dp), // Increased padding for better spacing
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                minLines = 2 // Ensures consistent height
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    searchViewModel: SearchViewModel = viewModel(),
    onContentClick: (ContentItem) -> Unit = { /* TODO */ }
) {
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Search") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchState.searchQuery,
                onValueChange = { searchViewModel.onSearchQueryChanged(it) },
                label = { Text("Search movies, TV shows...") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Icon") },
                trailingIcon = {
                    if (searchState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchViewModel.clearSearch() }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (searchState.searchQuery.isNotEmpty() && searchState.relevantSuggestions.isNotEmpty() && searchState.searchResults.isEmpty() && !searchState.isLoading) {
                Text("Suggestions:", style = MaterialTheme.typography.titleSmall)
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(searchState.relevantSuggestions) { suggestion ->
                        Text(
                            text = suggestion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { searchViewModel.onSearchQueryChanged(suggestion) }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (searchState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (searchState.error != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: ${searchState.error}")
                }
            } else if (searchState.searchQuery.isNotEmpty() && searchState.searchResults.isEmpty() && searchState.relevantSuggestions.isEmpty()) {
                 Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No results found for \"${searchState.searchQuery}\"")
                }
            }
            else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchState.searchResults) { item ->
                        ContentCard(item = item, onClick = { onContentClick(item) })
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Library Screen")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    var isDarkMode by remember { mutableStateOf(true) }
    var selectedLanguage by remember { mutableStateOf("English") }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val languages = listOf("English", "Spanish", "French", "German")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(vertical = 8.dp)
        ) {
            item {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            item {
                SettingItem(
                    icon = Icons.Filled.Brightness6,
                    title = "Dark Mode",
                    subtitle = if (isDarkMode) "Enabled" else "Disabled",
                    control = {
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { isDarkMode = it }
                        )
                    },
                    onClick = { isDarkMode = !isDarkMode }
                )
            }
            item {
                SettingItem(
                    icon = Icons.Filled.Language,
                    title = "Language",
                    subtitle = selectedLanguage,
                    onClick = { showLanguageDialog = true }
                )
            }
            item { Divider(modifier = Modifier.padding(vertical = 8.dp)) }
             item {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
             item {
                SettingItem(
                    icon = null,
                    title = "App Version",
                    subtitle = "1.0.0-M3 (Placeholder)",
                    onClick = { }
                )
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select Language") },
            text = {
                LazyColumn {
                    items(languages) { lang ->
                        Text(
                            text = lang,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedLanguage = lang
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SettingItem(
    icon: ImageVector?,
    title: String,
    subtitle: String? = null,
    control: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.toggleable(
                value = false,
                role = Role.Button,
                onValueChange = { onClick() }
            ) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = onClick ?: {}
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            control?.let {
                Box(modifier = Modifier.padding(start = 16.dp)) {
                    it()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    detailsViewModel: DetailsViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onPlayEpisode: (contentId: String, episodeId: String) -> Unit,
    onPlayMovie: (contentId: String) -> Unit
) {
    val state by detailsViewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
         topBar = {
            TopAppBar(
                title = { Text(state.details?.item?.title ?: "Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    val context = LocalContext.current
                    val currentContentUrl = state.details?.item?.posterUrl // Example URL

                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy Link (Example)") },
                            onClick = {
                                if (currentContentUrl != null) {
                                    ShareUtils.copyToClipboard(context, "Content Link", currentContentUrl)
                                }
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in Browser (Example)") },
                            onClick = {
                                if (currentContentUrl != null) {
                                    ShareUtils.openInBrowser(context, currentContentUrl)
                                }
                                showMenu = false
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            state.isLoading -> { Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            state.error != null -> { Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) { Text("Error: ${state.error}") } }
            state.details != null -> {
                val details = state.details!!
                LazyColumn(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal=16.dp)) {
                    item {
                        Row(
                            modifier = Modifier.padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(
                                    ImageRequest.Builder(LocalContext.current)
                                        .data(details.item.posterUrl)
                                        .placeholder(R.drawable.default_cover)
                                        .error(R.drawable.default_cover)
                                        .crossfade(true)
                                        .build()
                                ),
                                contentDescription = details.item.title,
                                modifier = Modifier
                                    .width(150.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(details.item.title, style = MaterialTheme.typography.headlineSmall)
                                details.year?.let { Text("Year: $it", style = MaterialTheme.typography.bodyMedium) }
                                Text("Genres: ${details.genres.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    item {
                        Text("Summary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                        Text(details.summary, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            Button(onClick = {
                                if (details.seasons.isNullOrEmpty()) {
                                    onPlayMovie(details.item.id)
                                } else {
                                    val season = details.seasons.find { it.seasonNumber == state.selectedSeasonNumber }
                                    season?.episodes?.firstOrNull()?.let { firstEpisode ->
                                        onPlayEpisode(details.item.id, firstEpisode.id)
                                    }
                                }
                            }) { Text("Play") }
                            OutlinedButton(onClick = { /* TODO: Add to library */ }) { Text("Add to Library") }
                        }
                    }
                    details.seasons?.let { seasons ->
                        item {
                            Text("Seasons:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons) { season ->
                                    Button(
                                        onClick = { detailsViewModel.selectSeason(season.seasonNumber) },
                                        colors = if (season.seasonNumber == state.selectedSeasonNumber) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Text("Season ${season.seasonNumber}")
                                    }
                                }
                            }
                        }
                        val selectedSeason = seasons.find { it.seasonNumber == state.selectedSeasonNumber }
                        selectedSeason?.episodes?.let { episodes ->
                            items(episodes) { episode ->
                                EpisodeItem(episode = episode, onClick = {
                                    onPlayEpisode(details.item.id, episode.id)
                                })
                            }
                        }
                    }
                    details.recommendations?.let { recommendations ->
                         item {
                            Text("Recommendations", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recommendations) { recommendation ->
                                    ContentCard(item = recommendation, onClick = {
                                        // navController.navigate(Screen.Details.createDetailsRoute(recommendation.id))
                                    })
                                }
                            }
                        }
                    }
                }
            }
             else -> { /* Handle case where details is null but not loading and no error */ }
        }
    }
}

@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("E${episode.episodeNumber}: ${episode.title ?: "Episode ${episode.episodeNumber}"}", fontWeight = FontWeight.Bold)
                episode.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2) }
            }
            var showEpisodeMenu by remember { mutableStateOf(false) }
            val context = LocalContext.current
            val exampleStreamUrl = "http://example.com/stream_s${episode.seasonNumber}e${episode.episodeNumber}.mp4"

            IconButton(onClick = { showEpisodeMenu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options for episode")
            }
            DropdownMenu(
                expanded = showEpisodeMenu,
                onDismissRequest = { showEpisodeMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Copy Stream Link") },
                    onClick = {
                        ShareUtils.copyToClipboard(context, "Stream Link", exampleStreamUrl)
                        showEpisodeMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Open Stream with...") },
                    onClick = {
                        ShareUtils.openInExternalPlayer(context, exampleStreamUrl)
                        showEpisodeMenu = false
                    }
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    playerViewModel: PlayerViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val state by playerViewModel.uiState.collectAsStateWithLifecycle()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                playerViewModel.toggleControlsVisibility()
            }
    ) {
        Text(
            text = "Video Surface for\n${state.title}" + (state.episodeTitle?.let { "\n$it" } ?: ""),
            color = Color.White,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )

        AnimatedVisibility(
            visible = state.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(state.title, color = Color.White, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { /* TODO: Show subtitle selection */ }) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                        }
                        IconButton(onClick = { /* TODO: Show quality selection */ }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                        var showPlayerMenu by remember { mutableStateOf(false) }
                        val context = LocalContext.current
                        val currentPlayingUrl = "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

                        IconButton(onClick = { showPlayerMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showPlayerMenu,
                            onDismissRequest = { showPlayerMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Copy Stream Link") },
                                onClick = {
                                    ShareUtils.copyToClipboard(context, "Current Stream", currentPlayingUrl)
                                    showPlayerMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Open Stream with...") },
                                onClick = {
                                    ShareUtils.openInExternalPlayer(context, currentPlayingUrl)
                                    showPlayerMenu = false
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black.copy(alpha = 0.5f))
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs - 10000) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                    IconButton(onClick = { playerViewModel.togglePlayPause() }) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.seekTo(state.currentPositionMs + 30000) }) {
                        Icon(Icons.Filled.Forward30, contentDescription = "Forward 30s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }

                if(state.isBuffering && state.error.isNullOrBlank()) {
                     CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Slider(
                        value = state.currentPositionMs.toFloat(),
                        onValueChange = { playerViewModel.seekTo(it.toLong()) },
                        valueRange = 0f..(state.durationMs.toFloat().coerceAtLeast(1f)),
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.Gray)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(state.currentPositionMs), color = Color.White)
                        Text(formatDuration(state.durationMs), color = Color.White)
                    }
                }
            }
        }
        state.error?.let {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                Text(it, color = Color.Red, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
