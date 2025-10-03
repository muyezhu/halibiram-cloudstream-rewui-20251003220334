package com.lagradost.cloudstream3.ui.components.listitems

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * List item for displaying search results
 * Optimized for quick scanning with relevant information
 */
@Composable
fun SearchResultListItem(
    title: String,
    posterUrl: String?,
    type: MediaType,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    year: Int? = null,
    rating: Float? = null,
    apiName: String? = null,
    quality: String? = null,
    episodeCount: Int? = null,
    description: String? = null,
    isWatched: Boolean = false,
    tags: List<String>? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Poster with type indicator
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .height(120.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(posterUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                
                // Media type indicator
                MediaTypeBadge(
                    type = type,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                )
                
                // Quality badge
                if (quality != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = quality,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
                
                // Watched indicator
                if (isWatched) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Watched",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            
            // Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Title and API name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    
                    if (apiName != null) {
                        Text(
                            text = apiName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                
                // Metadata row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (year != null) {
                        MetadataChip(text = year.toString())
                    }
                    
                    if (rating != null) {
                        MetadataChip(
                            text = String.format("%.1f ★", rating),
                            containerColor = Color(0x22FFD700)
                        )
                    }
                    
                    if (episodeCount != null) {
                        MetadataChip(text = "$episodeCount episodes")
                    }
                }
                
                // Tags
                if (!tags.isNullOrEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        tags.take(3).forEach { tag ->
                            TagChip(tag = tag)
                        }
                        if (tags.size > 3) {
                            Text(
                                text = "+${tags.size - 3}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                // Description
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Simplified search result for autocomplete or quick results
 */
@Composable
fun SimpleSearchResultItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    subtitle: String? = null,
    type: MediaType? = null,
    posterUrl: String? = null
) {
    ListItem(
        modifier = modifier.clickable { onClick() },
        leadingContent = posterUrl?.let { {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(it)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )
        } },
        headlineContent = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = subtitle?.let { {
            Text(
                text = it,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
        } },
        trailingContent = type?.let { {
            MediaTypeBadge(type = it, size = BadgeSize.SMALL)
        } }
    )
}

enum class MediaType {
    MOVIE, TV_SERIES, ANIME, DOCUMENTARY, LIVE
}

enum class BadgeSize {
    SMALL, NORMAL
}

@Composable
private fun MediaTypeBadge(
    type: MediaType,
    modifier: Modifier = Modifier,
    size: BadgeSize = BadgeSize.NORMAL
) {
    val (text, color) = when (type) {
        MediaType.MOVIE -> "Movie" to MaterialTheme.colorScheme.primary
        MediaType.TV_SERIES -> "Series" to MaterialTheme.colorScheme.secondary
        MediaType.ANIME -> "Anime" to MaterialTheme.colorScheme.tertiary
        MediaType.DOCUMENTARY -> "Doc" to MaterialTheme.colorScheme.surfaceVariant
        MediaType.LIVE -> "Live" to MaterialTheme.colorScheme.error
    }
    
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.9f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = text,
            style = if (size == BadgeSize.SMALL) 
                MaterialTheme.typography.labelSmall 
            else 
                MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(
                horizontal = if (size == BadgeSize.SMALL) 4.dp else 6.dp,
                vertical = 2.dp
            )
        )
    }
}

@Composable
private fun MetadataChip(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TagChip(tag: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}