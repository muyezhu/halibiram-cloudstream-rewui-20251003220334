package com.lagradost.cloudstream3.ui.components.listitems

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * A generic list item composable that can display various types of content.
 * This replaces ViewHolder patterns used with RecyclerView.
 *
 * @param modifier Modifier to be applied to the list item
 * @param onClick Optional click handler for the list item
 * @param leadingContent Optional content to display at the start of the item (icon, image, etc.)
 * @param headlineContent Main content to display, typically the title
 * @param supportingContent Optional secondary content, typically a description
 * @param trailingContent Optional content to display at the end of the item
 * @param overlineContent Optional content to display above the headline
 * @param tonalElevation Elevation for the list item background
 * @param colors Custom colors for the list item
 */
@Composable
fun GenericListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    headlineContent: @Composable () -> Unit,
    supportingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    tonalElevation: ListItemDefaults.Elevation = ListItemDefaults.elevation(),
    colors: ListItemColors = ListItemDefaults.colors()
) {
    ListItem(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        leadingContent = leadingContent,
        headlineContent = headlineContent,
        supportingContent = supportingContent,
        trailingContent = trailingContent,
        overlineContent = overlineContent,
        tonalElevation = tonalElevation,
        colors = colors
    )
}

/**
 * Simple list item with icon and text
 */
@Composable
fun IconListItem(
    text: String,
    icon: Painter,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    supportingText: String? = null,
    iconTint: Color = LocalContentColor.current,
    trailingContent: @Composable (() -> Unit)? = null
) {
    GenericListItem(
        modifier = modifier,
        onClick = onClick,
        leadingContent = {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        },
        headlineContent = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge
            )
        },
        supportingContent = supportingText?.let { {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } },
        trailingContent = trailingContent
    )
}

/**
 * List item with custom layout using Card
 */
@Composable
fun CardListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        colors = colors,
        elevation = elevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

/**
 * Horizontal list item layout using Row
 */
@Composable
fun HorizontalListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    startContent: @Composable RowScope.() -> Unit,
    centerContent: @Composable RowScope.() -> Unit,
    endContent: (@Composable RowScope.() -> Unit)? = null,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = verticalAlignment,
            horizontalArrangement = horizontalArrangement
        ) {
            startContent()
            Box(modifier = Modifier.weight(1f)) {
                centerContent()
            }
            endContent?.invoke(this)
        }
    }
}