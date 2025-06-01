@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.lagradost.cloudstream3.ui

import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.StyledPlayerView
import androidx.mediarouter.app.MediaRouteButton
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter // Added
import coil.request.ImageRequest
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable
import com.lagradost.cloudstream3.PlayerViewModelFactory
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.details.DetailsScreen // Assuming this exists
import com.lagradost.cloudstream3.ui.details.DetailsViewModel
import com.lagradost.cloudstream3.ui.details.Episode // Assuming this exists
import com.lagradost.cloudstream3.ui.home.ContentItem // Assuming this exists
import com.lagradost.cloudstream3.ui.home.HomePageList // Assuming this exists
import com.lagradost.cloudstream3.ui.home.HomeViewModel
import com.lagradost.cloudstream3.ui.library.LibraryScreen // Added import
import com.lagradost.cloudstream3.ui.player.PlayerScreen // Added import for PlayerScreen
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
import com.lagradost.cloudstream3.ui.search.SearchScreen // Assuming this exists
import com.lagradost.cloudstream3.ui.search.SearchViewModel
import com.lagradost.cloudstream3.ui.settings.SettingsScreen
import com.lagradost.cloudstream3.ui.settings.SettingsViewModel
import com.lagradost.cloudstream3.utils.CastHelper
import com.lagradost.cloudstream3.utils.ShareUtils
import java.util.concurrent.TimeUnit

// AppNavigation NavHost definition
@Composable
fun AppNavigation(navController: NavHostController, modifier: Modifier = Modifier) {
    AnimatedNavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -1000 }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { 1000 }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300)) }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                homeViewModel = viewModel(),
                onContentClick = { item ->
                    navController.navigate(Screen.Details.createDetailsRoute(item.id))
                }
            )
        }
        composable(Screen.Search.route) {
            SearchScreen(
                searchViewModel = viewModel(),
                onContentClick = { contentId -> // contentId is the String ID from search result
                     navController.navigate(Screen.Details.createDetailsRoute(contentId))
                }
            )
        }
        composable(Screen.Library.route) {
            LibraryScreen() // Assuming LibraryScreen composable exists
        }
        composable(Screen.Settings.route) {
            val settingsViewModel: SettingsViewModel = viewModel()
            SettingsScreen(navController = navController, viewModel = settingsViewModel)
        }
        composable(
            route = Screen.Details.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) {
            DetailsScreen( // Assuming DetailsScreen composable exists
                detailsViewModel = viewModel(),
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

@Composable
fun ErrorStateView(
    modifier: Modifier = Modifier,
    errorMessage: String,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error Icon",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            onRetry?.let {
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = it) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    modifier: Modifier = Modifier,
    message: String,
    icon: ImageVector? = null
) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = "Empty State Icon",
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Cloudstream") }) // TODO: stringResource
        }
    ) { paddingValues ->
        if (homeState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (homeState.error != null) {
            ErrorStateView(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                errorMessage = homeState.error!!,
                onRetry = homeViewModel::loadHomeScreen
            )
        } else if (homeState.homeLists.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                message = "No content available at the moment.", // TODO: stringResource
                icon = Icons.Filled.MovieFilter
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(homeState.homeLists, key = { it.title }) { list ->
                    HomePageCategory(
                        homePageList = list,
                        onContentClick = onContentClick,
                        modifier = Modifier.animateItemPlacement(
                            animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                        )
                    )
                }
            }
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
            items(homePageList.items, key = { it.id }) { item ->
                ContentCard(
                    item = item,
                    onClick = { onContentClick(item) },
                    modifier = Modifier.animateItemPlacement(
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    )
                )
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
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "ContentCardScale"
    )

    Card(
        onClick = onClick,
        modifier = modifier
            .width(150.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
    ) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(item.posterUrl)
                    .crossfade(true)
                    .error(R.drawable.default_cover) // Ensure this drawable exists
                    .placeholder(R.drawable.default_cover) // Ensure this drawable exists
                    .build(),
                contentDescription = item.title,
                modifier = Modifier
                    .height(200.dp)
                    .fillMaxWidth(),
                contentScale = ContentScale.Crop
            ) { state ->
                when (state) {
                    is AsyncImagePainter.State.Loading -> {
                        ShimmerPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                    is AsyncImagePainter.State.Error -> {
                        Image(
                            painter = painterResource(id = R.drawable.default_cover),
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> {
                        Image(
                             painter = state.painter,
                             contentDescription = item.title,
                             modifier = Modifier.fillMaxSize(),
                             contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium, // Changed from titleSmall for potentially better fit
                modifier = Modifier.padding(8.dp),
                maxLines = 2
            )
        }
    }
}

@Composable
fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val shimmerColors = listOf(
        baseColor.copy(alpha = 0.9f),
        baseColor.copy(alpha = 0.2f),
        baseColor.copy(alpha = 0.9f)
    )

    val transition = rememberInfiniteTransition(label = "ShimmerTransition")
    val translateAnimation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslateAnimation"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation.value - 500f, translateAnimation.value - 500f),
        end = Offset(translateAnimation.value + 500f, translateAnimation.value + 500f)
    )

    Box(modifier = modifier.background(brush))
}

// Removed Commented out SearchScreen and LibraryScreen placeholders

// Assuming DetailsScreen composable is defined elsewhere
/* @Composable
fun DetailsScreen(detailsViewModel: DetailsViewModel, onNavigateBack: () -> Unit, onPlayClick: (String) -> Unit) {
    Text("Details Screen Placeholder for ID: ${detailsViewModel.itemId}")
} */


@Composable
fun EpisodeItem(episode: Episode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "E${episode.episodeNumber}: ${episode.title ?: "Episode ${episode.episodeNumber}"}",
                    style = MaterialTheme.typography.titleSmall
                )
                episode.description?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2) }
            }
            // More options menu can be added here if needed
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    savedStateHandle: SavedStateHandle = SavedStateHandle(), // Provide default for preview
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    // Correctly initialize CastHelper
    val castHelper = remember { CastHelper(context.applicationContext) }

    val playerViewModel: PlayerViewModel = viewModel(
        factory = PlayerViewModelFactory(
            context.applicationContext as android.app.Application,
            savedStateHandle,
            castHelper
        )
    )
    val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()

    val exoPlayer = remember(uiState.isCasting) {
        if (!uiState.isCasting) playerViewModel.getExoPlayerInstance() else null
    }

    DisposableEffect(exoPlayer, LocalLifecycleOwner.current) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val observer = LifecycleEventObserver { _, event ->
            if (!uiState.isCasting) {
                when (event) {
                    Lifecycle.Event.ON_START -> exoPlayer?.play()
                    Lifecycle.Event.ON_STOP -> exoPlayer?.pause()
                    else -> {}
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = playerViewModel::toggleControlsVisibility
            )
    ) {
        if (uiState.isCasting) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CastConnected, contentDescription = "Casting", tint = Color.White, modifier = Modifier.size(100.dp))
                    Text(
                        text = "Casting to ${uiState.castDeviceName ?: "device"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        } else {
            exoPlayer?.let { player ->
                AndroidView(
                    factory = { ctx ->
                        StyledPlayerView(ctx).apply {
                            this.player = player
                            useController = false
                            resizeMode = uiState.resizeMode
                        }
                    },
                    update = { view ->
                        view.player = player
                        view.resizeMode = uiState.resizeMode
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.background(Color.Black.copy(alpha = 0.4f))) {
                // Top Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(uiState.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Row {
                        AndroidView(
                            factory = { ctx -> MediaRouteButton(ctx) },
                            update = { button -> castHelper.setUpMediaRouteButton(context, button) },
                            modifier = Modifier.size(48.dp)
                        )
                        IconButton(onClick = { /* TODO: show subtitle dialog */ }) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = Color.White)
                        }
                        IconButton(onClick = { /* TODO: show quality dialog */ }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                }

                // Middle Controls
                Row(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playerViewModel.seekTo(uiState.currentPositionMs - 10000) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                    IconButton(onClick = playerViewModel::togglePlayPause) {
                        Icon(
                            if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                    IconButton(onClick = { playerViewModel.seekTo(uiState.currentPositionMs + 30000) }) {
                        Icon(Icons.Filled.Forward30, contentDescription = "Forward 30s", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }
                if(uiState.isBuffering && uiState.error.isNullOrBlank()) {
                     CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                 }

                // Bottom Controls
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Slider(
                        value = uiState.currentPositionMs.toFloat(),
                        onValueChange = { playerViewModel.seekTo(it.toLong()) },
                        valueRange = 0f..(uiState.durationMs.toFloat().coerceAtLeast(1f)),
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.Gray)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(uiState.currentPositionMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        Text(formatDuration(uiState.durationMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        uiState.error?.let { errorMsg ->
             ErrorStateView(
                 modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)),
                 errorMessage = errorMsg,
                 onRetry = playerViewModel::loadMedia
             )
        }
    }
}


@Composable
fun SelectionDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedItemId: String?,
    onItemSelected: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(items) { (id, name) ->
                    Text(
                        text = name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemSelected(id) }
                            .padding(vertical = 12.dp),
                        color = if (id == selectedItemId) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        fontWeight = if (id == selectedItemId) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel") // TODO: stringResource
            }
        }
    )
}

fun formatDuration(ms: Long): String {
    if (ms == C.TIME_UNSET || ms < 0) return "00:00"
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % TimeUnit.HOURS.toMinutes(1)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % TimeUnit.MINUTES.toSeconds(1)
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

// FullScreenErrorState and other duplicated composables from the original file should be reviewed and merged/removed.
// For now, keeping one version of ErrorStateView and EmptyStateView.
// FullScreenErrorState was defined in the original file, here's a basic version based on ErrorStateView
@Composable
fun FullScreenErrorState(
    errorMessage: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    ErrorStateView(modifier, errorMessage, onRetry) // Just re-using for now
}

[end of app/src/main/java/com/lagradost/cloudstream3/ui/AppNavigation.kt]
