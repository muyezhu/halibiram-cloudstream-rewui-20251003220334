@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class) // Added ExperimentalFoundationApi for animateItemPlacement

package com.lagradost.cloudstream3.ui.home

import androidx.compose.animation.animateItemPlacement
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MovieFilter // For EmptyStateView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color // Already present in imports, no change needed if this was the only target
import androidx.compose.ui.unit.dp // Already present in imports
import androidx.compose.ui.platform.LocalContext // Already present in imports
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource // Added for TopAppBar title (assuming "Cloudstream" is a string res)
// import androidx.compose.ui.unit.dp // Already present
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.ImageLoader
import coil.compose.LocalImageLoader
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.network.NetworkHeaders
// import coil.compose.AsyncImage // Already imported
import coil.compose.AsyncImagePainter
// import coil.request.ImageRequest // Already imported
import com.lagradost.cloudstream3.R // For R.drawable.default_cover
import com.lagradost.cloudstream3.ui.EmptyStateView // Assuming this will be available from ui package
import com.lagradost.cloudstream3.ui.ErrorStateView // Assuming this will be available from ui package

// Definitions of ContentItem and HomePageList were removed from here.
// They are now solely defined in HomeViewModel.kt in the same package.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel = viewModel(),
    onContentClick: (ContentItem) -> Unit
) {
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val playInExternalAppState by homeViewModel.playInExternalAppState.collectAsStateWithLifecycle() // Collect the state

    val snackbarHostState = remember { SnackbarHostState() } // For showing Snackbars
    val context = LocalContext.current // For string resources in LaunchedEffect
    val lazyListState = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() }

    LaunchedEffect(playInExternalAppState) {
        when (val state = playInExternalAppState) {
            is PlayInExternalAppState.Success -> {
                // Consider if a success message is needed, often it's not if the app switch is clear
                // snackbarHostState.showSnackbar("Video started in external player.")
                homeViewModel.resetPlayInExternalAppState()
            }
            is PlayInExternalAppState.Error -> {
                snackbarHostState.showSnackbar(
                    message = state.message,
                    duration = SnackbarDuration.Long
                )
                homeViewModel.resetPlayInExternalAppState()
            }
            PlayInExternalAppState.Idle -> Unit // Do nothing
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }, // Add SnackbarHost
        topBar = {
            TopAppBar(title = { Text(stringResource(id = R.string.app_name_short)) }) // Used app_name_short as "Cloudstream" might be too long or not a resource
        }
    ) { paddingValues ->
        if (homeState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (homeState.error != null) {
            ErrorStateView( // From com.lagradost.cloudstream3.ui
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                errorMessage = homeState.error!!,
                onRetry = homeViewModel::refresh
            )
        } else if (homeState.homeLists.isEmpty()) {
            EmptyStateView( // From com.lagradost.cloudstream3.ui
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                message = "No content available at the moment.", // TODO: stringResource
                icon = Icons.Filled.MovieFilter
            )
        } else {
            LazyColumn(
                state = lazyListState, // Pass the saveable state here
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
            // For horizontal rows, rememberSaveable is often not used unless specifically required
            // as it can be complex to manage saved states for many nested horizontal lists.
            // state = rememberSaveable(saver = LazyListState.Saver) { rememberLazyListState() },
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
                style = MaterialTheme.typography.bodyMedium,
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

@Composable
fun OptimizedImage(
    imageUrl: String?,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = imageUrl,
        contentDescription = "Loaded image",
        modifier = modifier
            .size(100.dp)
            .background(Color.Gray)
            // TODO: Add error handling to only apply background on error
    )
}
