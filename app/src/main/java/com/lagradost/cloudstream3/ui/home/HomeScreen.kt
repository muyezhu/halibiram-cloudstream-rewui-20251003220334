package com.lagradost.cloudstream3.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button // Keep for Retry button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.utils.ShowBooleanToast
import com.lagradost.cloudstream3.ui.utils.ShowToastOnStateChange
import android.widget.Toast // Keep for Toast.LENGTH_LONG etc.
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lagradost.cloudstream3.HomePageList // Assuming this is the type for homeLists items
import com.lagradost.cloudstream3.SearchResponse // Assuming this is the type for contentItem

// Dummy data classes if they are not found - replace with actual imports if they exist
// Removed dummy data class comments, assuming actual imports are correct


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(), // Obtain ViewModel instance
    onContentItemClick: (itemId: String) -> Unit = {}
) {
    // val context = LocalContext.current // Removed unused variable
    val playState by viewModel.playInExternalAppState.collectAsState()
    val copyStatus by viewModel.copyLinkStatus.collectAsState()
    val shareState by viewModel.shareContentState.collectAsState()

    val uiState by viewModel.uiState.collectAsState()
    val isLoading = uiState.isLoading

    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(pullToRefreshState.isRefreshing) {
        if (pullToRefreshState.isRefreshing) {
            viewModel.refresh()
        }
    }

    LaunchedEffect(isLoading) {
        if (!isLoading && pullToRefreshState.isRefreshing) {
            pullToRefreshState.endRefresh()
        }
    }

    // Observe the play state for feedback
    ShowToastOnStateChange(
        stateFlow = viewModel.playInExternalAppState,
        condition = { it is PlayInExternalAppState.Error || it is PlayInExternalAppState.Success },
        messageExtractor = { state ->
            when (state) {
                is PlayInExternalAppState.Error -> state.message
                is PlayInExternalAppState.Success -> "Starting video in external player..."
                else -> null
            }
        },
        onToastShown = { viewModel.resetPlayInExternalAppState() },
        toastLength = Toast.LENGTH_SHORT
    )

    // Observe copy link status for feedback
    ShowBooleanToast(
        stateFlow = viewModel.copyLinkStatus,
        message = "Link copied to clipboard",
        onToastShown = { viewModel.resetCopyLinkStatus() }
    )

    // Observe share content state for error feedback
    ShowToastOnStateChange(
        stateFlow = viewModel.shareContentState,
        condition = { it is ShareContentState.Error },
        messageExtractor = { state ->
            if (state is ShareContentState.Error) state.message else null
        },
        onToastShown = { viewModel.resetShareContentState() },
        toastLength = Toast.LENGTH_LONG
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.app_name)) }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues) // Apply padding from Scaffold
                .fillMaxSize()
        ) {
            when {
                // Show central loading only if not initiated by pull-to-refresh and not in error state
                isLoading && !pullToRefreshState.isRefreshing && uiState.error == null -> {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("HomeScreen_LoadingIndicator")
                    )
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize() // Fill available space
                            .nestedScroll(pullToRefreshState.nestedScrollConnection) // Allow pull to refresh over error message
                            .padding(16.dp), // Add padding for content
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.error!!, // Error is not null here
                            modifier = Modifier.testTag("HomeScreen_ErrorMessage")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.refresh() },
                            modifier = Modifier.testTag("HomeScreen_RetryButton")
                        ) {
                            Text("Retry")
                        }
                    }
                }
                uiState.homeLists.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pullToRefreshState.nestedScrollConnection)
                            .testTag("HomeScreen_HomePageList"),
                        contentPadding = PaddingValues(vertical = 8.dp) // Adjusted padding
                    ) {
                        uiState.homeLists.forEach { homePageList ->
                            item {
                                Text(
                                    text = homePageList.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .testTag("HomePageList_Title_${homePageList.title}")
                                )
                            }
                            item {
                                LazyRow(
                                    modifier = Modifier.testTag("HomePageList_ItemsRow_${homePageList.title}"),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(homePageList.items, key = { it.id }) { contentItem ->
                                        Column(
                                            modifier = Modifier
                                                .width(120.dp) // Changed width
                                                .clickable { onContentItemClick(contentItem.id) }
                                                .testTag("ContentItem_${contentItem.id}")
                                                .semantics(mergeDescendants = true) { role = Role.Button }
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(contentItem.posterUrl)
                                                    .crossfade(true)
                                                    // .placeholder(R.drawable.default_cover) // Add if available
                                                    // .error(R.drawable.default_cover)       // Add if available
                                                    .build(),
                                                contentDescription = stringResource(R.string.poster_for_content_item, contentItem.title),
                                                modifier = Modifier
                                                    .fillMaxWidth() // Fill the width of 120.dp Column
                                                    .aspectRatio(2 / 3f) // Apply aspect ratio
                                                    .testTag("ContentItem_Image_${contentItem.id}"),
                                                contentScale = ContentScale.Crop
                                                // Add .background(Color.Gray) if no placeholder/error drawable and want a background
                                            )
                                            Text(
                                                text = contentItem.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .testTag("ContentItem_Title_${contentItem.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> { // Empty state (isLoading is false, error is null, and homeLists is empty)
                    Box(
                         modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(pullToRefreshState.nestedScrollConnection) // Allow pull to refresh over empty message
                            .testTag("HomeScreen_EmptyMessage"),
                        contentAlignment = Alignment.Center
                    ){
                        Text("No content available.")
                    }
                }
            }

            PullToRefreshContainer(
                state = pullToRefreshState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag("HomeScreen_PullToRefreshContainer")
            )
        }
    }
}
