package com.lagradost.cloudstream3.ui.compose.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage // Changed to Coil 3
import coil3.request.ImageRequest // Changed to Coil 3
import com.lagradost.cloudstream3.R // For placeholder/error drawables

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvOptionSelectDialog(
    poster: String?, // URL for the poster image
    options: List<String>,
    onOptionSelected: (Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(max = 400.dp) // Approximate TV dialog width
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                poster?.let {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(it)
                            .placeholder(R.drawable.default_cover)
                            .error(R.drawable.default_cover)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Poster", // Decorative
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp) // Adjust height as needed
                            .padding(bottom = 16.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    text = "Select Option", // Or a dynamic title if needed
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp).align(Alignment.CenterHorizontally)
                )
                LazyColumn {
                    itemsIndexed(options) { index, optionText ->
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOptionSelected(index)
                                    onDismissRequest() // Typically dismiss after selection
                                }
                                .padding(vertical = 12.dp)
                        )
                        if (index < options.size - 1) {
                            Divider()
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}
