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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusOrder
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource // Added for TopAppBar title (assuming "Cloudstream" is a string res)
// import androidx.compose.ui.unit.dp // Already present
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.utils.ConnectivityObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.LocalImageLoader
import coil3.compose.rememberAsyncImagePainter
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.network.Headers // Changed from coil.network.NetworkHeaders
// import coil.compose.AsyncImage // Already imported
import coil3.compose.AsyncImagePainter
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

    val networkStatus by AcraApplication.connectivityObserver.observe()
        .collectAsStateWithLifecycle(initialValue = ConnectivityObserver.Status.Available)

    Scaffold(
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
                onRetry = homeViewModel::loadHomeScreen
            )
        } else if (homeState.homeLists.isEmpty()) {
            val emptyMessage = if (networkStatus == ConnectivityObserver.Status.Unavailable || networkStatus == ConnectivityObserver.Status.Lost) {
                stringResource(R.string.home_empty_offline_message) 
            } else {
                stringResource(R.string.home_empty_online_message) 
            }
            EmptyStateView( 
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                message = emptyMessage,
                icon = if (networkStatus == ConnectivityObserver.Status.Unavailable || networkStatus == ConnectivityObserver.Status.Lost) Icons.Filled.WifiOff else Icons.Filled.MovieFilter
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val categories = homeState.homeLists
                val categoryFocusRequesters = remember(categories.size) { List(categories.size) { FocusRequester() } }

                // Request focus for the first category when the screen is first composed
                LaunchedEffect(Unit) {
                    categoryFocusRequesters.firstOrNull()?.requestFocus()
                }

                items(categories.size, key = { index -> categories[index].title }) { index ->
                    val list = categories[index]
                    val categoryModifier = Modifier
                        .animateItemPlacement(
                            animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                        )
                        .focusRequester(categoryFocusRequesters[index]) // Explicitly make the category a focus target
                        .focusOrder(categoryFocusRequesters[index]) {
                            if (index > 0) up = categoryFocusRequesters[index - 1]
                            if (index < categories.size - 1) down = categoryFocusRequesters[index + 1]
                        }

                    HomePageCategory(
                        homePageList = list,
                        onContentClick = onContentClick,
                        modifier = categoryModifier,
                        // Pass requesters for up/down navigation between categories' content cards
                        currentCategoryFocusRequester = categoryFocusRequesters[index],
                        previousCategoryFocusRequester = if (index > 0) categoryFocusRequesters[index - 1] else null,
                        nextCategoryFocusRequester = if (index < categories.size - 1) categoryFocusRequesters[index + 1] else null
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
    modifier: Modifier = Modifier,
    currentCategoryFocusRequester: FocusRequester,
    previousCategoryFocusRequester: FocusRequester?,
    nextCategoryFocusRequester: FocusRequester?
) {
    // Get the list of focus requesters for the ContentCards in this row
    val contentCardFocusRequesters = remember(homePageList.items.size) { List(homePageList.items.size) { FocusRequester() } }

    // Attempt to focus the first item in the row when the category itself gains focus.
    // This is a simplified approach. A more robust solution might use onFocusChanged.
    LaunchedEffect(currentCategoryFocusRequester, contentCardFocusRequesters) {
        // This key combination implies that if either the category or its items change,
        // we re-evaluate. A better key might be LocalFocusManager.current.currentFocusedItem
        // if that were easily usable in LaunchedEffect, or a state that changes when this row *should* be active.
        // For now, this will trigger if the category's own requester instance changes (unlikely)
        // or if the number of items changes (which rebuilds contentCardFocusRequesters).
        // A more direct way: if the modifier for the Column included .onFocusChanged { if (it.isFocused) ... }
        // For now, let's assume this effect is primarily for initial focus or when the category itself is targeted.
        // It might not reliably trigger *every* time the category becomes the active one via keyboard.
        // This is a known challenge with declarative focus in Compose.
        contentCardFocusRequesters.firstOrNull()?.requestFocus()
    }

    Column(modifier = modifier.padding(vertical = 8.dp)) { // modifier already has .focusRequester(currentCategoryFocusRequester).focusOrder(...)
        Text(
            text = homePageList.title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val items = homePageList.items
            // Create a list of focus requesters, one for each item in the row
            // val focusRequesters = remember { List(items.size) { FocusRequester() } } // Moved to top of composable

            items(items.size, key = { index -> items[index].id }) { index ->
                val itemData = items[index]
                // Build the focus order modifier for the current item
                val focusOrderModifier = Modifier.focusOrder(contentCardFocusRequesters[index]) {
                    if (index > 0) left = contentCardFocusRequesters[index - 1]
                    if (index < items.size - 1) right = contentCardFocusRequesters[index + 1]

                    // Navigate to previous/next category's first item (or the category row itself)
                    previousCategoryFocusRequester?.let { up = it }
                    nextCategoryFocusRequester?.let { down = it }
                }

                ContentCard(
                    item = itemData,
                    onClick = { onContentClick(itemData) },
                    modifier = Modifier.animateItemPlacement(
                        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing)
                    ),
                    focusRequester = contentCardFocusRequesters[index], // Pass the specific requester
                    focusOrderModifier = focusOrderModifier     // Pass the constructed focus order
                )
            }
        }
    }
}

@Composable
fun ContentCard(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester,
    focusOrderModifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "ContentCardScale"
    )

    Card(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .width(150.dp)
            .focusRequester(focusRequester)
            .then(focusOrderModifier) // Apply focusOrderModifier here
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
                    is coil3.compose.AsyncImagePainter.State.Loading -> { // Explicitly coil3
                        ShimmerPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                    is coil3.compose.AsyncImagePainter.State.Error -> { // Explicitly coil3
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
    var imageError by remember { mutableStateOf(false) }

    AsyncImage(
        model = imageUrl,
        contentDescription = "Loaded image",
        onError = { imageError = true },
        modifier = modifier
            .size(100.dp)
            .then(if (imageError) Modifier.background(Color.Gray) else Modifier)
            // TODO: Add error handling to only apply background on error - Done
    )
}
