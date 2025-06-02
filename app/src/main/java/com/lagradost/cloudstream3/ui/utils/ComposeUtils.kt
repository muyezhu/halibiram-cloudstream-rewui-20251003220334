package com.lagradost.cloudstream3.ui.utils

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue // Added for 'by' delegate
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.StateFlow

/**
 * Observes a StateFlow and displays a Toast message when the state matches a condition.
 *
 * @param T The type of the state.
 * @param stateFlow The StateFlow to observe.
 * @param condition A predicate to determine when to show the Toast.
 * @param messageExtractor A function to extract the message string from the state.
 * @param onToastShown A callback invoked after the Toast is shown, typically to reset the state.
 * @param toastLength The duration for which the Toast should be displayed.
 */
@Composable
fun <T> ShowToastOnStateChange(
    stateFlow: StateFlow<T>,
    condition: (T) -> Boolean,
    messageExtractor: (T) -> String?,
    onToastShown: () -> Unit,
    toastLength: Int = Toast.LENGTH_SHORT
) {
    val context = LocalContext.current
    val state by stateFlow.collectAsState()

    LaunchedEffect(state) {
        if (condition(state)) {
            val message = messageExtractor(state)
            if (message != null) {
                Toast.makeText(context, message, toastLength).show()
            }
            onToastShown()
        }
    }
}

/**
 * Overload for StateFlow<Boolean> where true triggers the toast.
 */
@Composable
fun ShowBooleanToast(
    stateFlow: StateFlow<Boolean>,
    message: String,
    onToastShown: () -> Unit,
    toastLength: Int = Toast.LENGTH_SHORT
) {
    ShowToastOnStateChange(
        stateFlow = stateFlow,
        condition = { it },
        messageExtractor = { message },
        onToastShown = onToastShown,
        toastLength = toastLength
    )
}

// Potential future additions:
// @Composable
// fun StyledAppButton(onClick: () -> Unit, text: String, modifier: Modifier = Modifier) {
//    Button(
//        onClick = onClick,
//        modifier = modifier,
//        // Add common styling here, e.g., colors, shape, elevation
//    ) {
//        Text(text)
//    }
// }
