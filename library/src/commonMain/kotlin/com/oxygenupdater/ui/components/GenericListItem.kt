package com.oxygenupdater.ui.components

import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * A flexible list item composable that mirrors Material 3's [ListItem] API while
 * exposing optional click handling. This allows consumers to provide custom leading,
 * headline, supporting, and trailing content without rewriting common behaviour.
 */
@Composable
fun GenericListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    leadingContent: @Composable (() -> Unit)? = null,
    headlineContent: @Composable () -> Unit,
    supportingContent: @Composable (() -> Unit)? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    colors: ListItemColors = ListItemDefaults.colors()
) {
    val clickableModifier = if (onClick != null) {
        val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
        modifier.clickable(
            enabled = enabled,
            role = role,
            interactionSource = resolvedInteractionSource,
            indication = indication,
            onClick = onClick
        )
    } else {
        modifier
    }

    ListItem(
        modifier = clickableModifier,
        leadingContent = leadingContent,
        headlineContent = headlineContent,
        supportingContent = supportingContent,
        overlineContent = overlineContent,
        trailingContent = trailingContent,
        colors = colors
    )
}
