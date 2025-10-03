# Generic List Item Composables

This directory contains reusable Composable functions for displaying items in lists, replacing the traditional ViewHolder patterns used with RecyclerView.

## Overview

The list item components are built using Material 3 components and provide flexible, reusable solutions for various list display needs in the Cloudstream app.

## Components

### 1. GenericListItem
Base composable for creating list items with flexible content areas.

**Features:**
- Leading content (icons, images)
- Headline and supporting text
- Trailing content
- Click handling
- Material 3 theming

**Usage:**
```kotlin
GenericListItem(
    headlineContent = { Text("Title") },
    supportingContent = { Text("Description") },
    leadingContent = { Icon(Icons.Default.Movie, null) },
    onClick = { /* Handle click */ }
)
```

### 2. MediaListItem
Specialized for displaying media content (movies, TV shows, etc.)

**Features:**
- Horizontal and vertical layouts
- Poster image with quality/duration overlays
- Title, subtitle, year, rating display
- Responsive design

**Usage:**
```kotlin
MediaListItem(
    title = "Movie Title",
    posterUrl = "https://...",
    year = 2024,
    rating = 8.5f,
    quality = "4K",
    isHorizontal = false, // For grid display
    onClick = { /* Navigate to details */ }
)
```

### 3. SearchResultListItem
Optimized for displaying search results with rich metadata.

**Features:**
- Media type badges
- API source display
- Tags and descriptions
- Watched indicators
- Comprehensive metadata

**Usage:**
```kotlin
SearchResultListItem(
    title = "Breaking Bad",
    type = MediaType.TV_SERIES,
    year = 2008,
    rating = 9.5f,
    apiName = "Netflix",
    tags = listOf("Crime", "Drama"),
    onClick = { /* Open result */ }
)
```

### 4. SettingsListItem
Flexible settings items with various interactive elements.

**Variants:**
- `SwitchSettingsItem` - Toggle switches
- `CheckboxSettingsItem` - Checkboxes
- `RadioSettingsItem` - Radio buttons
- `DropdownSettingsItem` - Dropdown menus
- `SliderSettingsItem` - Value sliders
- `ActionSettingsItem` - Action buttons

**Usage:**
```kotlin
SwitchSettingsItem(
    title = "Enable notifications",
    subtitle = "Receive alerts for new episodes",
    icon = Icons.Default.Notifications,
    checked = notificationsEnabled,
    onCheckedChange = { enabled -> /* Update setting */ }
)
```

### 5. List Item Variants

Additional specialized layouts:

- **GridListItem** - For grid layouts with aspect ratio support
- **BannerListItem** - Featured content with large images
- **CompactListItem** - Dense lists with minimal spacing
- **AvatarListItem** - User profiles with avatar images
- **ExpandableListItem** - Collapsible content sections
- **SwipeableListItem** - Swipe-to-dismiss functionality

## Design Principles

1. **Flexibility**: Components accept various content types through composable lambdas
2. **Material 3**: Follow Material Design 3 guidelines and theming
3. **Accessibility**: Proper content descriptions and touch targets
4. **Performance**: Efficient recomposition with stable keys
5. **Testability**: Test tags for UI testing

## Migration from RecyclerView

Replace ViewHolder patterns with appropriate list items:

**Before (RecyclerView):**
```kotlin
class MovieViewHolder(view: View) : RecyclerView.ViewHolder(view) {
    fun bind(movie: Movie) {
        // Bind views manually
    }
}
```

**After (Compose):**
```kotlin
LazyColumn {
    items(movies, key = { it.id }) { movie ->
        MediaListItem(
            title = movie.title,
            posterUrl = movie.posterUrl,
            onClick = { onMovieClick(movie) }
        )
    }
}
```

## Best Practices

1. **Use appropriate variants**: Choose the right component for your use case
2. **Provide keys**: Always provide stable keys in lazy lists
3. **Handle states**: Show loading, error, and empty states appropriately
4. **Test tags**: Add test tags for UI testing
5. **Accessibility**: Ensure proper content descriptions

## Examples

See `ListItemExamples.kt` for comprehensive usage examples of all components.

## Future Enhancements

- Animated state transitions
- Drag-and-drop support
- Multi-select mode
- Custom theming options
- Additional media metadata displays