package com.lagradost.cloudstream3.ui.components.listitems

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
 * List item for displaying media content (movies, TV shows, etc.)
 * Supports both horizontal and vertical layouts
 */
@Composable
fun MediaListItem(
    title: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    subtitle: String? = null,
    year: Int? = null,
    rating: Float? = null,
    quality: String? = null,
    duration: String? = null,
    isHorizontal: Boolean = true,
    imageWidth: Int = 100,
    imageHeight: Int = 150,
    showOverlay: Boolean = true
) {
    if (isHorizontal) {
        HorizontalMediaListItem(
            title = title,
            posterUrl = posterUrl,
            modifier = modifier,
            onClick = onClick,
            subtitle = subtitle,
            year = year,
            rating = rating,
            quality = quality,
            duration = duration,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            showOverlay = showOverlay
        )
    } else {
        VerticalMediaListItem(
            title = title,
            posterUrl = posterUrl,
            modifier = modifier,
            onClick = onClick,
            subtitle = subtitle,
            year = year,
            rating = rating,
            quality = quality,
            duration = duration,
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            showOverlay = showOverlay
        )
    }
}

@Composable
private fun HorizontalMediaListItem(
    title: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    subtitle: String? = null,
    year: Int? = null,
    rating: Float? = null,
    quality: String? = null,
    duration: String? = null,
    imageWidth: Int = 100,
    imageHeight: Int = 150,
    showOverlay: Boolean = true
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Poster Image
            Box(
                modifier = Modifier
                    .width(imageWidth.dp)
                    .height(imageHeight.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(posterUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                
                if (showOverlay && (quality != null || duration != null)) {
                    MediaOverlay(
                        quality = quality,
                        duration = duration,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
            }
            
            // Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (year != null) {
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    if (rating != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Rating",
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFFFFD700)
                            )
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalMediaListItem(
    title: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    subtitle: String? = null,
    year: Int? = null,
    rating: Float? = null,
    quality: String? = null,
    duration: String? = null,
    imageWidth: Int = 100,
    imageHeight: Int = 150,
    showOverlay: Boolean = true
) {
    Column(
        modifier = modifier
            .width(imageWidth.dp)
            .clickable { onClick() }
    ) {
        // Poster Image
        Box(
            modifier = Modifier
                .width(imageWidth.dp)
                .height(imageHeight.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            
            if (showOverlay) {
                // Quality/Duration overlay
                if (quality != null || duration != null) {
                    MediaOverlay(
                        quality = quality,
                        duration = duration,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                
                // Rating overlay
                if (rating != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Rating",
                                modifier = Modifier.size(12.dp),
                                tint = Color(0xFFFFD700)
                            )
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
        
        // Title and info
        Column(
            modifier = Modifier.padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            if (subtitle != null || year != null) {
                Text(
                    text = subtitle ?: year?.toString() ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Overlay component for quality and duration badges
 */
@Composable
private fun MediaOverlay(
    quality: String?,
    duration: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.End
    ) {
        if (quality != null) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = quality,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        
        if (duration != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = duration,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Compact media list item for dense lists
 */
@Composable
fun CompactMediaListItem(
    title: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    ListItem(
        modifier = modifier.clickable { onClick() },
        leadingContent = {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentScale = ContentScale.Crop
            )
        },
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
                overflow = TextOverflow.Ellipsis
            )
        } },
        trailingContent = trailingContent
    )
}