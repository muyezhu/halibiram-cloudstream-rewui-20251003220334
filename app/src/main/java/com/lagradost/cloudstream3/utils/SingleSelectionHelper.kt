package com.lagradost.cloudstream3.utils

import android.app.Activity
// import android.app.Dialog // No longer creating platform dialogs directly here
import android.text.Spanned
// import android.view.LayoutInflater // No longer inflating XML
import android.view.View
// import android.widget.AbsListView // No longer using ListView
// import android.widget.ArrayAdapter // No longer using ArrayAdapter
// import android.widget.LinearLayout // No longer using LinearLayout
// import android.widget.TextView // Using Compose Text instead
// import androidx.appcompat.app.AlertDialog // Using Compose AlertDialog instead
// import androidx.core.view.isGone // Compose uses Modifier.alpha(0f) or if/else
// import androidx.core.view.isVisible // Compose uses Modifier.alpha(1f) or if/else
// import androidx.core.view.marginLeft // Compose uses Modifier.padding
// import androidx.core.view.marginRight // Compose uses Modifier.padding
// import androidx.core.view.marginTop // Compose uses Modifier.padding
// import com.google.android.material.bottomsheet.BottomSheetDialog // Replace with ModalBottomSheetLayout if needed

// Removed ViewBinding imports
// import com.lagradost.cloudstream3.databinding.BottomInputDialogBinding
// import com.lagradost.cloudstream3.databinding.BottomSelectionDialogBinding
// import com.lagradost.cloudstream3.databinding.BottomTextDialogBinding
// import com.lagradost.cloudstream3.databinding.OptionsPopupTvBinding

import com.lagradost.cloudstream3.ui.settings.Globals.EMULATOR
import com.lagradost.cloudstream3.ui.settings.Globals.TV
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
// import com.lagradost.cloudstream3.utils.ImageLoader.loadImage // AsyncImage used in Composable
// import com.lagradost.cloudstream3.utils.UIHelper.dismissSafe // Dialogs managed by Compose state
// import com.lagradost.cloudstream3.utils.UIHelper.popupMenuNoIconsAndNoStringRes // Replaced with OptionsDropdownMenu

import android.util.Log // For logging placeholder actions
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
// import androidx.compose.runtime.MutableState // For managing dialog visibility from callers (hypothetical) // Covered by wildcard
// import androidx.compose.runtime.mutableStateOf // Covered by wildcard
import androidx.compose.ui.text.input.KeyboardType
import com.lagradost.cloudstream3.ui.compose.dialogs.InputDialog
import com.lagradost.cloudstream3.ui.compose.dialogs.SelectionDialog
import com.lagradost.cloudstream3.ui.compose.dialogs.TextDisplayDialog
import com.lagradost.cloudstream3.ui.compose.dialogs.TvOptionSelectDialog
import com.lagradost.cloudstream3.ui.compose.dialogs.OptionsDropdownMenu
import androidx.compose.foundation.text.KeyboardOptions

object SingleSelectionHelper {
    private const val TAG = "SingleSelectionHelper"

    // Example state holder for dialogs - this is a simplified concept.
    // In a real app, this might be in a ViewModel or passed around.
    var showTvOptionDialog = mutableStateOf(false)
    var tvOptionDialogData = mutableStateOf<Triple<String?, List<String>, (Int) -> Unit>?>(null)

    var showSelectionDialog = mutableStateOf(false)
    var selectionDialogData =
        mutableStateOf<SelectionDialogData?>(null) // Define SelectionDialogData data class

    var showInputDialog = mutableStateOf(false)
    var inputDialogData = mutableStateOf<InputDialogData?>(null) // Define InputDialogData

    var showTextDisplayDialog = mutableStateOf(false)
    var textDisplayDialogData = mutableStateOf<Pair<String, CharSequence>?>(null)

    var showOptionsDropdownMenu = mutableStateOf(false)
    var optionsDropdownMenuData = mutableStateOf<Pair<List<String>, (Int) -> Unit>?>(null)
    /** Anchor View for the OptionsDropdownMenu. The Composable UI will need to convert this View's position/bounds into a Composable anchor. */
    var optionsDropdownMenuAnchor: View? = null


    // Data classes to hold dialog parameters
    data class SelectionDialogData(
        val title: String,
        val items: List<String>,
        val initialSelection: List<Int>,
        val isMultiSelect: Boolean,
        val showApplyButton: Boolean,
        val onItemsSelected: (List<Int>) -> Unit,
        val onDismissRequest: () -> Unit
    )

    data class InputDialogData(
        val title: String,
        val initialValue: String,
        val label: String?,
        val keyboardOptions: KeyboardOptions,
        val onValueEntered: (String) -> Unit,
        val onDismissRequest: () -> Unit
    )

    @Composable
    fun Activity?.showOptionSelectStringRes(
        view: View?, // Still needed for non-TV dropdown anchor
        poster: String?,
        options: List<Int>,
        tvOptions: List<Int> = listOf(),
        callback: (Pair<Boolean, Int>) -> Unit // Pair<isTvDialog, selectedIndex>
    ) {
        if (this == null) return

        this.showOptionSelect(
            view,
            poster,
            options.map { this.getString(it) },
            tvOptions.map { this.getString(it) },
            callback
        )
    }

    @Composable
    private fun Activity?.showOptionSelect(
        view: View?, // Anchor for non-TV dropdown
        poster: String?,
        options: List<String>,
        tvOptions: List<String>, // Use tvOptions for TV dialog
        callback: (Pair<Boolean, Int>) -> Unit
    ) {
        if (this == null) return
        Log.d(TAG, "showOptionSelect called. TV or EMULATOR: ${isLayout(TV or EMULATOR)}")

        if (isLayout(TV or EMULATOR)) {
            tvOptionDialogData.value = Triple(poster, tvOptions.ifEmpty { options }) { selectedIndex ->
                callback(Pair(true, selectedIndex))
            }
            showTvOptionDialog.value = true
            Log.d(TAG, "Showing TvOptionSelectDialog with poster: $poster, options: ${tvOptions.ifEmpty { options }}")
        } else {
            // For non-TV, use a DropdownMenu. This requires a Composable context to show.
            // The `view` parameter could be used as an anchor if this method was called from
            // a place that can then bridge to a Composable.
            // This is where the "hypothetical mechanism" is needed.
            // For now, we'll set state that a Composable anchor would observe.
            if (view == null) {
                Log.w(TAG, "View is null for non-TV options dropdown, cannot show.")
                // Fallback or error needed if no view to anchor to.
                // Or, if the activity hosts a full-screen compose view, anchor might not be needed.
                // For simplicity, let's assume it might show as a centered dialog if no anchor.
                selectionDialogData.value = SelectionDialogData(
                    title = "Select Option", // Generic title
                    items = options,
                    initialSelection = emptyList(),
                    isMultiSelect = false,
                    showApplyButton = false,
                    onItemsSelected = { selectedIndices ->
                        if (selectedIndices.isNotEmpty()) callback(Pair(false, selectedIndices.first()))
                    },
                    onDismissRequest = { showSelectionDialog.value = false }
                )
                showSelectionDialog.value = true
                return
            }
            optionsDropdownMenuAnchor = view
            optionsDropdownMenuData.value = Pair(options) { selectedIndex ->
                callback(Pair(false, selectedIndex))
            }
            showOptionsDropdownMenu.value = true
            Log.d(TAG, "Requesting OptionsDropdownMenu for non-TV. Options: $options")
        }
    }

    // Simplified showDialog - this now acts as a trigger for a Composable
    @Composable
    fun Activity?.showDialog(
        items: List<String>,
        selectedIndex: Int, // Single selection for this overload
        name: String, // Title of the dialog
        showApply: Boolean,
        dismissCallback: () -> Unit, // Renamed for clarity
        callback: (Int) -> Unit, // Single index callback
    ) {
        if (this == null) return
        Log.d(TAG, "showDialog (single select) called with title: $name, items: $items")
        selectionDialogData.value = SelectionDialogData(
            title = name,
            items = items,
            initialSelection = if(selectedIndex >= 0 && selectedIndex < items.size) listOf(selectedIndex) else emptyList(),
            isMultiSelect = false,
            showApplyButton = showApply,
            onItemsSelected = { selectedIndices ->
                if (selectedIndices.isNotEmpty()) callback(selectedIndices.first())
            },
            onDismissRequest = {
                showSelectionDialog.value = false
                dismissCallback()
            }
        )
        showSelectionDialog.value = true
    }

    @Composable
    fun Activity?.showMultiDialog(
        items: List<String>,
        selectedIndex: List<Int>, // Multiple selections
        name: String, // Title
        dismissCallback: () -> Unit,
        callback: (List<Int>) -> Unit, // List of indices callback
    ) {
        if (this == null) return
        Log.d(TAG, "showMultiDialog called with title: $name, items: $items")

        selectionDialogData.value = SelectionDialogData(
            title = name,
            items = items,
            initialSelection = selectedIndex.filter { it >= 0 && it < items.size },
            isMultiSelect = true,
            showApplyButton = true, // Multi-select usually has an apply button
            onItemsSelected = callback,
            onDismissRequest = {
                showSelectionDialog.value = false
                dismissCallback()
            }
        )
        showSelectionDialog.value = true
    }

    @Composable
    fun Activity?.showBottomDialog(
        items: List<String>,
        selectedIndex: Int,
        name: String,
        showApply: Boolean,
        dismissCallback: () -> Unit,
        callback: (Int) -> Unit,
    ) {
        Log.d(TAG, "showBottomDialog called, redirecting to showDialog. Title: $name")
        // Essentially the same as showDialog now, as ModalBottomSheet isn't implemented here yet.
        // If a bottom sheet specific Composable was made, it would be called here.
        this.showDialog(items, selectedIndex, name, showApply, dismissCallback, callback)
    }

    // showBottomDialogInstant is tricky. It used to return the Dialog.
    // With Composables, you don't return a dialog. You show/hide it via state.
    // This method's signature and purpose might need rethinking in a Compose world.
    // For now, it will just log and trigger a standard selection dialog.
    @Composable
    fun Activity?.showBottomDialogInstant(
        items: List<String>,
        name: String,
        dismissCallback: () -> Unit,
        callback: (Int) -> Unit,
    ) { // Removed return type
        if (this == null) return
        Log.d(TAG, "showBottomDialogInstant called, redirecting to showDialog. Title: $name")
        this.showDialog(items, -1, name, false, dismissCallback, callback) // No initial selection, no apply button
    }

    @Composable
    fun Activity?.showNginxTextInputDialog( // Renamed for clarity, was showNginxTextInputDialog
        name: String, // Title
        value: String, // Initial value
        textInputType: Int?, // Used to set KeyboardType
        dismissCallback: () -> Unit,
        callback: (String) -> Unit, // Value entered callback
    ) {
        if (this == null) return
        Log.d(TAG, "showInputDialog (formerly showNginxTextInputDialog) called. Title: $name")

        val keyboardOptions = textInputType?.let {
            // This is a rough mapping. Android InputType has many options.
            // Refer to android.text.InputType for complete list.
            // Example: InputType.TYPE_CLASS_NUMBER -> KeyboardType.Number
            // InputType.TYPE_TEXT_VARIATION_URI -> KeyboardType.Uri
            // For simplicity, using Text or Uri as examples.
            when (it) {
                android.text.InputType.TYPE_CLASS_NUMBER -> KeyboardOptions(keyboardType = KeyboardType.Number)
                android.text.InputType.TYPE_TEXT_VARIATION_URI -> KeyboardOptions(keyboardType = KeyboardType.Uri)
                else -> KeyboardOptions(keyboardType = KeyboardType.Text)
            }
        } ?: KeyboardOptions.Default


        inputDialogData.value = InputDialogData(
            title = name,
            initialValue = value,
            label = "Value", // Generic Label
            keyboardOptions = keyboardOptions,
            onValueEntered = callback,
            onDismissRequest = {
                showInputDialog.value = false
                dismissCallback()
            }
        )
        showInputDialog.value = true
    }

    @Composable
    fun Activity?.showBottomDialogText(
        title: String,
        text: Spanned, // Spanned can be converted to AnnotatedString or plain String
        dismissCallback: () -> Unit
    ) {
        if (this == null) return
        Log.d(TAG, "showTextDisplayDialog called. Title: $title")

        // The TextDisplayDialog handles CharSequence, Spanned will work.
        textDisplayDialogData.value = Pair(title, text)
        showTextDisplayDialog.value = true
        // dismissCallback is implicitly handled by onDismissRequest in the Composable Dialog
        // If explicit action on dismiss is needed beyond just hiding, it has to be part of onDismissRequest
    }

// Usage Example:
//
// To use SingleSelectionHelper, your Activity or top-level Composable needs to observe
// the public MutableState objects exposed by SingleSelectionHelper.
// When a state indicates a dialog should be shown (e.g., showTvOptionDialog.value == true),
// you then call the corresponding Composable dialog function.
//
// class MyActivity : ComponentActivity() {
//     override fun onCreate(savedInstanceState: Bundle?) {
//         super.onCreate(savedInstanceState)
//
//         // Example: Triggering a dialog from somewhere in your Activity/ViewModel
//         // lifecycleScope.launch {
//         //     // Ensure this is called from a Composable context if using @Composable helper methods directly
//         //     // withContext(Dispatchers.Main) { // If calling from a coroutine
//         //     //    SingleSelectionHelper.showOptionSelect(view = null, poster = "poster_url", options = listOf("Opt1"), tvOptions = listOf("TV Opt1")) { result -> /* handle result */ }
//         //     // }
//         // }
//
//         setContent {
//             YourAppTheme { // Replace YourAppTheme with your actual theme
//                 val context = LocalContext.current
//
//                 // Example for TvOptionSelectDialog
//                 if (SingleSelectionHelper.showTvOptionDialog.value) {
//                     SingleSelectionHelper.tvOptionDialogData.value?.let { (poster, options, callback) ->
//                         TvOptionSelectDialog(
//                             poster = poster,
//                             options = options,
//                             onOptionSelected = { selectedIndex ->
//                                 // The dialog's onOptionSelected internally calls the callback
//                                 // provided to SingleSelectionHelper (which is `callback` here).
//                                 // It also handles dismissing the dialog itself after selection by calling onDismissRequest.
//                                 callback(selectedIndex) // This is the (Int) -> Unit from tvOptionDialogData
//                                 // No need to set showTvOptionDialog.value = false here if TvOptionSelectDialog's
//                                 // onOptionSelected also calls its onDismissRequest.
//                             },
//                             onDismissRequest = {
//                                 SingleSelectionHelper.showTvOptionDialog.value = false
//                             }
//                         )
//                     }
//                 }
//
//                 // Example for SelectionDialog (general purpose)
//                 if (SingleSelectionHelper.showSelectionDialog.value) {
//                     SingleSelectionHelper.selectionDialogData.value?.let { data ->
//                         SelectionDialog(
//                             title = data.title,
//                             items = data.items,
//                             initialSelection = data.initialSelection,
//                             isMultiSelect = data.isMultiSelect,
//                             showApplyButton = data.showApplyButton,
//                             onItemsSelected = { selectedIndices ->
//                                 // This is the (List<Int>) -> Unit callback you provided to SingleSelectionHelper
//                                 data.onItemsSelected(selectedIndices)
//                                 // SelectionDialog's implementation should call its onDismissRequest
//                                 // after apply or item selection (if not multi-select without apply button).
//                             },
//                             onDismissRequest = {
//                                 SingleSelectionHelper.showSelectionDialog.value = false
//                                 data.onDismissRequest() // Also call the original dismiss callback if any
//                             }
//                         )
//                     }
//                 }
//
//                 // Example for InputDialog
//                 if (SingleSelectionHelper.showInputDialog.value) {
//                     SingleSelectionHelper.inputDialogData.value?.let { data ->
//                         InputDialog(
//                             title = data.title,
//                             initialValue = data.initialValue,
//                             label = data.label,
//                             keyboardOptions = data.keyboardOptions,
//                             onValueEntered = { enteredValue ->
//                                 data.onValueEntered(enteredValue)
//                                 // InputDialog should call its onDismissRequest after value submission.
//                             },
//                             onDismissRequest = {
//                                 SingleSelectionHelper.showInputDialog.value = false
//                                 data.onDismissRequest() // Original dismiss
//                             }
//                         )
//                     }
//                 }
//
//                 // Example for OptionsDropdownMenu (requires careful anchor management)
//                 // This dialog is a bit different as it's a dropdown, not a modal dialog.
//                 // It needs an anchor Composable.
//                 // SingleSelectionHelper.optionsDropdownMenuAnchor (View) needs to be mapped to a Composable anchor.
//                 // This example shows conceptual placement; actual anchoring needs a BoxWithConstraints or similar.
//                 if (SingleSelectionHelper.showOptionsDropdownMenu.value) {
//                     SingleSelectionHelper.optionsDropdownMenuData.value?.let { (options, callback) ->
//                         // Box is a placeholder for where your anchor and dropdown would live.
//                         // You would typically have a button or other UI element that, when interacted with,
//                         // sets showOptionsDropdownMenu.value = true and provides its bounds as an anchor.
//                         // For simplicity, this example just shows the dropdown.
//                         // Proper anchoring requires more complex state management for the anchor's position/bounds.
//                         OptionsDropdownMenu(
//                             expanded = true, // Controlled by showOptionsDropdownMenu.value
//                             onDismissRequest = { SingleSelectionHelper.showOptionsDropdownMenu.value = false },
//                             options = options,
//                             onOptionSelected = { selectedIndex ->
//                                 callback(selectedIndex)
//                                 SingleSelectionHelper.showOptionsDropdownMenu.value = false // Dismiss after selection
//                             }
//                             // modifier = Modifier.dropdownModifier() // You'd need to position it based on anchor
//                         )
//                     }
//                 }
//
//                 // Add other dialogs (TextDisplayDialog) similarly if needed.
//             }
//         }
//     }
// }

}
