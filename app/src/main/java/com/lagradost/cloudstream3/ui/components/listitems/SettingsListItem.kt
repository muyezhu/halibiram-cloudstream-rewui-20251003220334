package com.lagradost.cloudstream3.ui.components.listitems

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Settings list item with various interactive elements
 */
@Composable
fun SettingsListItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    iconTint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val contentColor = if (enabled) {
        LocalContentColor.current
    } else {
        LocalContentColor.current.copy(alpha = 0.38f)
    }

    ListItem(
        modifier = modifier.then(
            if (onClick != null && enabled) {
                Modifier.clickable(onClick = onClick)
            } else {
                Modifier
            }
        ),
        leadingContent = when {
            icon != null -> {
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) iconTint else contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            iconPainter != null -> {
                {
                    Icon(
                        painter = iconPainter,
                        contentDescription = null,
                        tint = if (enabled) iconTint else contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            else -> null
        },
        headlineContent = {
            Text(
                text = title,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = subtitle?.let {
            {
                Text(
                    text = it,
                    color = contentColor.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = trailingContent ?: if (onClick != null) {
            {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Navigate",
                    tint = contentColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
            }
        } else null,
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent
        )
    )
}

/**
 * Settings item with a switch
 */
@Composable
fun SwitchSettingsItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    SettingsListItem(
        title = title,
        modifier = modifier,
        onClick = if (enabled) { { onCheckedChange(!checked) } } else null,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled
            )
        }
    )
}

/**
 * Settings item with a checkbox
 */
@Composable
fun CheckboxSettingsItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    SettingsListItem(
        title = title,
        modifier = modifier,
        onClick = if (enabled) { { onCheckedChange(!checked) } } else null,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        trailingContent = {
            Checkbox(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled
            )
        }
    )
}

/**
 * Settings item with a radio button (for selection groups)
 */
@Composable
fun RadioSettingsItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    SettingsListItem(
        title = title,
        modifier = modifier,
        onClick = if (enabled) onClick else null,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        trailingContent = {
            RadioButton(
                selected = selected,
                onClick = null, // Handled by list item click
                enabled = enabled
            )
        }
    )
}

/**
 * Settings item with a dropdown menu
 */
@Composable
fun DropdownSettingsItem(
    title: String,
    currentValue: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    SettingsListItem(
        title = title,
        modifier = modifier,
        onClick = if (enabled) { { expanded = true } } else null,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        trailingContent = {
            Box {
                Text(
                    text = currentValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onValueChange(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    )
}

/**
 * Settings item with a slider
 */
@Composable
fun SliderSettingsItem(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    showValue: Boolean = true
) {
    Column(modifier = modifier) {
        SettingsListItem(
            title = title,
            subtitle = subtitle,
            icon = icon,
            enabled = enabled,
            trailingContent = if (showValue) {
                {
                    Text(
                        text = String.format("%.1f", value),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
    }
}

/**
 * Settings category header
 */
@Composable
fun SettingsCategoryHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/**
 * Settings item with custom action
 */
@Composable
fun ActionSettingsItem(
    title: String,
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    SettingsListItem(
        title = title,
        modifier = modifier,
        onClick = null,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        trailingContent = {
            TextButton(
                onClick = onActionClick,
                enabled = enabled
            ) {
                Text(
                    text = actionText,
                    color = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
    )
}