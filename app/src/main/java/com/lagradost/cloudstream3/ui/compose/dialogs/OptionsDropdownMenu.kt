package com.lagradost.cloudstream3.ui.compose.dialogs

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A Composable DropdownMenu for selecting an option.
 *
 * @param expanded Whether the menu is currently expanded.
 * @param onDismissRequest Called when the user requests to dismiss the menu.
 * @param options A list of strings representing the options.
 * @param onOptionSelected A callback function that is invoked with the index of the selected option.
 */
@Composable
fun OptionsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<String>,
    modifier: Modifier = Modifier,
    onOptionSelected: (Int) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        options.forEachIndexed { index, text ->
            DropdownMenuItem(
                text = { Text(text) },
                onClick = {
                    onOptionSelected(index)
                    onDismissRequest() // Typically dismiss after selection
                }
            )
        }
    }
}
