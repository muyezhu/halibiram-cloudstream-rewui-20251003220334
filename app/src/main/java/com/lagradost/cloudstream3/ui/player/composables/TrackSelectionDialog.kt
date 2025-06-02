package com.lagradost.cloudstream3.ui.player.composables

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Generic data class for items in the selection dialog
data class DialogTrackItem(
    val id: String,
    val displayName: String
)

@Composable
fun TrackSelectionDialog(
    title: String,
    items: List<DialogTrackItem>,
    selectedItemId: String?,
    onItemSelected: (String?) -> Unit, // Allow null for "None" or "Auto"
    onDismissRequest: () -> Unit
) {
    if (items.isEmpty()) {
        // Handle case where there are no items to show, though ideally the dialog wouldn't be shown.
        // For now, just dismiss. Or show a message.
        onDismissRequest()
        return
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = title) },
        text = {
            LazyColumn {
                items(items) { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = item.id == selectedItemId,
                            onClick = { onItemSelected(item.id) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = item.displayName)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )
}
