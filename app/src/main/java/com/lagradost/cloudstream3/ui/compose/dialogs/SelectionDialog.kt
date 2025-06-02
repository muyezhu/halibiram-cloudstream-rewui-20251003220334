package com.lagradost.cloudstream3.ui.compose.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionDialog(
    title: String,
    items: List<String>,
    initialSelection: List<Int>, // Indices of initially selected items
    isMultiSelect: Boolean,
    showApplyButton: Boolean, // If true, requires explicit Apply action
    onDismissRequest: () -> Unit,
    onItemsSelected: (List<Int>) -> Unit // Returns list of selected indices
) {
    val currentSelections = remember { mutableStateListOf<Int>().apply { addAll(initialSelection) } }

    AlertDialog(
        onDismissRequest = onDismissRequest,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyColumn(modifier = Modifier.selectableGroup()) {
                    itemsIndexed(items) { index, itemText ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = currentSelections.contains(index),
                                    onClick = {
                                        if (isMultiSelect) {
                                            if (currentSelections.contains(index)) {
                                                currentSelections.remove(index)
                                            } else {
                                                currentSelections.add(index)
                                            }
                                        } else {
                                            currentSelections.clear()
                                            currentSelections.add(index)
                                            if (!showApplyButton) { // For single select without apply, dismiss on select
                                                onItemsSelected(currentSelections.toList())
                                                onDismissRequest()
                                            }
                                        }
                                    },
                                    role = if (isMultiSelect) Role.Checkbox else Role.RadioButton
                                )
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isMultiSelect) {
                                Checkbox(
                                    checked = currentSelections.contains(index),
                                    onCheckedChange = null // Handled by Row's selectable
                                )
                            } else {
                                RadioButton(
                                    selected = currentSelections.contains(index),
                                    onClick = null // Handled by Row's selectable
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(text = itemText, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (index < items.size - 1) {
                            Divider()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("Cancel")
                    }
                    if (showApplyButton || isMultiSelect) { // Always show apply for multi-select
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                onItemsSelected(currentSelections.toList())
                                onDismissRequest()
                            },
                            enabled = currentSelections.isNotEmpty() || !isMultiSelect // Allow applying empty selection for multi-select if needed, or adjust logic
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}
