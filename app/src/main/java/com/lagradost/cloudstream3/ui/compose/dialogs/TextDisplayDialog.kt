package com.lagradost.cloudstream3.ui.compose.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext // For Html.fromHtml if needed
import android.text.Html // For Html.fromHtml
import android.os.Build // For Html.fromHtml version check

// Helper function to convert Spanned to AnnotatedString if needed,
// or use a library that provides this. For now, assuming simple text
// or direct conversion from HTML if Spanned is HTML.
@Composable
fun rememberAnnotatedStringFromHtml(htmlString: String): AnnotatedString {
    // This is a simplified conversion. For complex HTML, a library might be better.
    // For now, just using Android's Html.fromHtml.
    // Note: This is not a perfect conversion from Spanned to AnnotatedString.
    // Proper Spanned to AnnotatedString conversion might require more complex handling
    // of different span types.
    val spanned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Html.fromHtml(htmlString, Html.FROM_HTML_MODE_LEGACY)
    } else {
        @Suppress("DEPRECATION")
        Html.fromHtml(htmlString)
    }
    return AnnotatedString(spanned.toString()) // Basic conversion, loses most styling
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextDisplayDialog(
    title: String,
    text: CharSequence, // Changed from Spanned to CharSequence for broader compatibility
                       // The caller can pass Spanned directly, or a String.
    onDismissRequest: () -> Unit
) {
    // If 'text' is specifically HTML, you might want to parse it.
    // For now, displaying as plain text or basic HTML->String.
    val displayString = when (text) {
        is AnnotatedString -> text
        // is android.text.Spanned -> rememberAnnotatedStringFromHtml(Html.toHtml(text, Html.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE)) // More complex if needed
        else -> AnnotatedString(text.toString())
    }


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

                Text(
                    text = displayString,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(weight = 1f, fill = false) // Allow content to shrink if small
                        .verticalScroll(rememberScrollState()) // Make text scrollable
                        .padding(bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text("OK") // Typically just an OK button for text display
                    }
                }
            }
        }
    }
}
