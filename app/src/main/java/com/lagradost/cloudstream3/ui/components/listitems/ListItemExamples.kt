package com.lagradost.cloudstream3.ui.components.listitems

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Example usage of all list item composables
 * This file demonstrates how to use the generic list items in different scenarios
 */
@Composable
fun ListItemExamplesScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Generic List Items Section
        item {
            Text(
                "Generic List Items",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        
        item {
            GenericListItem(
                headlineContent = { Text("Simple list item") },
                supportingContent = { Text("With supporting text") },
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            IconListItem(
                text = "Icon list item",
                icon = Icons.Default.Home,
                supportingText = "With icon and supporting text",
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            CardListItem(
                onClick = { /* Handle click */ }
            ) {
                Text("Custom card content", style = MaterialTheme.typography.titleMedium)
                Text("With multiple lines of text", style = MaterialTheme.typography.bodyMedium)
            }
        }
        
        // Media List Items Section
        item {
            Text(
                "Media List Items",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        
        item {
            MediaListItem(
                title = "Movie Title",
                posterUrl = "https://example.com/poster.jpg",
                subtitle = "Action, Adventure",
                year = 2024,
                rating = 8.5f,
                quality = "4K",
                duration = "2h 30m",
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Vertical media items for grid display
                repeat(3) {
                    MediaListItem(
                        title = "Series ${it + 1}",
                        posterUrl = "https://example.com/poster${it + 1}.jpg",
                        year = 2024,
                        rating = 7.5f + it * 0.3f,
                        quality = if (it == 0) "HD" else "4K",
                        isHorizontal = false,
                        modifier = Modifier.weight(1f),
                        onClick = { /* Handle click */ }
                    )
                }
            }
        }
        
        item {
            CompactMediaListItem(
                title = "Compact Media Item",
                posterUrl = "https://example.com/poster.jpg",
                subtitle = "Episode 5 • Season 2",
                onClick = { /* Handle click */ }
            )
        }
        
        // Search Result Items Section
        item {
            Text(
                "Search Result Items",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        
        item {
            SearchResultListItem(
                title = "Breaking Bad",
                posterUrl = "https://example.com/bb.jpg",
                type = MediaType.TV_SERIES,
                year = 2008,
                rating = 9.5f,
                apiName = "Netflix",
                quality = "HD",
                episodeCount = 62,
                description = "A high school chemistry teacher turned methamphetamine producer...",
                tags = listOf("Crime", "Drama", "Thriller", "Award-Winning"),
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            SimpleSearchResultItem(
                title = "Quick Search Result",
                subtitle = "2023 • Movie",
                type = MediaType.MOVIE,
                posterUrl = "https://example.com/quick.jpg",
                onClick = { /* Handle click */ }
            )
        }
        
        // Settings Items Section
        item {
            Text(
                "Settings Items",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        
        item {
            SettingsCategoryHeader("General Settings")
        }
        
        item {
            var switchState by remember { mutableStateOf(true) }
            SwitchSettingsItem(
                title = "Enable notifications",
                subtitle = "Receive notifications for new episodes",
                icon = Icons.Default.Notifications,
                checked = switchState,
                onCheckedChange = { switchState = it }
            )
        }
        
        item {
            var selectedOption by remember { mutableStateOf("Auto") }
            DropdownSettingsItem(
                title = "Video quality",
                subtitle = "Default streaming quality",
                icon = Icons.Default.VideoSettings,
                currentValue = selectedOption,
                options = listOf("Auto", "4K", "1080p", "720p", "480p"),
                onValueChange = { selectedOption = it }
            )
        }
        
        item {
            var sliderValue by remember { mutableStateOf(0.7f) }
            SliderSettingsItem(
                title = "Volume",
                icon = Icons.Default.VolumeUp,
                value = sliderValue,
                onValueChange = { sliderValue = it },
                valueRange = 0f..1f
            )
        }
        
        item {
            ActionSettingsItem(
                title = "Clear cache",
                subtitle = "Free up storage space",
                icon = Icons.Default.Delete,
                actionText = "Clear",
                onActionClick = { /* Handle clear cache */ },
                destructive = true
            )
        }
        
        // List Item Variants Section
        item {
            Text(
                "List Item Variants",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        
        item {
            GridListItem(
                title = "Grid Item",
                imageUrl = "https://example.com/grid.jpg",
                badge = "NEW",
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            BannerListItem(
                title = "Featured Content",
                subtitle = "NOW STREAMING",
                description = "The most anticipated series of the year",
                imageUrl = "https://example.com/banner.jpg",
                action = {
                    Button(onClick = { /* Play */ }) {
                        Text("Watch Now")
                    }
                },
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            AvatarListItem(
                name = "John Doe",
                avatarUrl = "https://example.com/avatar.jpg",
                subtitle = "Last seen 2 hours ago",
                isOnline = true,
                onClick = { /* Handle click */ }
            )
        }
        
        item {
            var expanded by remember { mutableStateOf(false) }
            ExpandableListItem(
                title = "Advanced Settings",
                subtitle = "Configure advanced options",
                expanded = expanded,
                onExpandChange = { expanded = it }
            ) {
                Text("Advanced option 1", modifier = Modifier.padding(vertical = 4.dp))
                Text("Advanced option 2", modifier = Modifier.padding(vertical = 4.dp))
                Text("Advanced option 3", modifier = Modifier.padding(vertical = 4.dp))
            }
        }
        
        item {
            CompactListItem(
                title = "Compact item",
                leadingIcon = {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingText = "4.2 GB",
                onClick = { /* Handle click */ }
            )
        }
    }
}

/**
 * Example of using list items in a real scenario - Settings screen
 */
@Composable
fun SettingsScreenExample() {
    LazyColumn(
        modifier = Modifier.fillMaxSize()
    ) {
        item { SettingsCategoryHeader("Account") }
        
        item {
            SettingsListItem(
                title = "Profile",
                subtitle = "john.doe@example.com",
                icon = Icons.Default.AccountCircle,
                onClick = { /* Navigate to profile */ }
            )
        }
        
        item { SettingsCategoryHeader("Preferences") }
        
        item {
            var darkMode by remember { mutableStateOf(false) }
            SwitchSettingsItem(
                title = "Dark mode",
                icon = Icons.Default.DarkMode,
                checked = darkMode,
                onCheckedChange = { darkMode = it }
            )
        }
        
        item {
            var language by remember { mutableStateOf("English") }
            DropdownSettingsItem(
                title = "Language",
                icon = Icons.Default.Language,
                currentValue = language,
                options = listOf("English", "Spanish", "French", "German"),
                onValueChange = { language = it }
            )
        }
        
        item { SettingsCategoryHeader("About") }
        
        item {
            SettingsListItem(
                title = "Version",
                subtitle = "1.0.0 (Build 100)",
                icon = Icons.Default.Info
            )
        }
    }
}

/**
 * Example of using media list items in a grid layout
 */
@Composable
fun MediaGridExample() {
    val mediaItems = remember {
        List(20) { index ->
            MediaItem(
                id = index,
                title = "Movie ${index + 1}",
                posterUrl = "https://picsum.photos/200/300?random=$index",
                year = 2020 + (index % 5),
                rating = 6.0f + (index % 40) / 10f
            )
        }
    }
    
    LazyColumn {
        items(mediaItems.chunked(3)) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { item ->
                    MediaListItem(
                        title = item.title,
                        posterUrl = item.posterUrl,
                        year = item.year,
                        rating = item.rating,
                        isHorizontal = false,
                        modifier = Modifier.weight(1f),
                        onClick = { /* Handle click */ }
                    )
                }
                // Fill empty spaces in the last row
                repeat(3 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// Data class for media grid example
private data class MediaItem(
    val id: Int,
    val title: String,
    val posterUrl: String,
    val year: Int,
    val rating: Float
)

// Missing icon imports
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Folder