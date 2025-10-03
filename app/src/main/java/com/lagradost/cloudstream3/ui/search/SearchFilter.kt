package com.lagradost.cloudstream3.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class ContentType(val displayName: String) {
    ALL("All"),
    MOVIE("Movies"),
    SERIES("Series"),
    ANIME("Anime"),
    DOCUMENTARY("Documentary")
}

enum class SortBy(val displayName: String) {
    RELEVANCE("Relevance"),
    RATING("Rating"),
    YEAR("Year"),
    TITLE("Title")
}

data class SearchFilters(
    val contentType: ContentType = ContentType.ALL,
    val sortBy: SortBy = SortBy.RELEVANCE,
    val yearRange: IntRange? = null,
    val genres: Set<String> = emptySet()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFilterChips(
    filters: SearchFilters,
    onFiltersChanged: (SearchFilters) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterDialog by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Filter button
        AssistChip(
            onClick = { showFilterDialog = true },
            label = { Text("Filters") },
            leadingIcon = {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = "Filters"
                )
            }
        )

        // Content Type Chips
        ContentType.values().forEach { type ->
            FilterChip(
                selected = filters.contentType == type,
                onClick = {
                    onFiltersChanged(filters.copy(contentType = type))
                },
                label = { Text(type.displayName) }
            )
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            currentFilters = filters,
            onDismiss = { showFilterDialog = false },
            onApply = { newFilters ->
                onFiltersChanged(newFilters)
                showFilterDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDialog(
    currentFilters: SearchFilters,
    onDismiss: () -> Unit,
    onApply: (SearchFilters) -> Unit
) {
    var tempFilters by remember { mutableStateOf(currentFilters) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Filters") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sort By Section
                Text(
                    "Sort By",
                    style = MaterialTheme.typography.titleMedium
                )
                Column {
                    SortBy.values().forEach { sortOption ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = tempFilters.sortBy == sortOption,
                                onClick = {
                                    tempFilters = tempFilters.copy(sortBy = sortOption)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(sortOption.displayName)
                        }
                    }
                }

                // Genre Section
                Text(
                    "Genres",
                    style = MaterialTheme.typography.titleMedium
                )
                GenreFilterSection(
                    selectedGenres = tempFilters.genres,
                    onGenresChanged = { genres ->
                        tempFilters = tempFilters.copy(genres = genres)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(tempFilters) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun GenreFilterSection(
    selectedGenres: Set<String>,
    onGenresChanged: (Set<String>) -> Unit
) {
    val availableGenres = listOf(
        "Action", "Adventure", "Animation", "Comedy", "Crime",
        "Documentary", "Drama", "Family", "Fantasy", "History",
        "Horror", "Music", "Mystery", "Romance", "Science Fiction",
        "TV Movie", "Thriller", "War", "Western"
    )

    Column {
        availableGenres.chunked(2).forEach { genrePair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                genrePair.forEach { genre ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = genre in selectedGenres,
                            onCheckedChange = { checked ->
                                onGenresChanged(
                                    if (checked) selectedGenres + genre
                                    else selectedGenres - genre
                                )
                            }
                        )
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                // Add empty space if odd number of genres
                if (genrePair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}