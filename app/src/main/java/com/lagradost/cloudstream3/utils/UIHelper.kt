package com.lagradost.cloudstream3.utils

import android.app.Activity
import android.app.Dialog
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.PopupMenu // Required for popupMenuNoIconsAndNoStringRes
import androidx.fragment.app.FragmentActivity // For DialogFragment.dismissSafe

/**
 * Placeholder for UI-related utility functions.
 * Actual implementations need to be restored or refactored.
 */
object UIHelper {

    private const val TAG = "UIHelper"

    /**
     * Placeholder for checking write permissions.
     * @return Always returns true for now.
     */
    fun checkWrite(activity: Activity?): Boolean {
        Log.w(TAG, "checkWrite: Placeholder implementation, always returns true.")
        // Actual implementation would check Manifest.permission.WRITE_EXTERNAL_STORAGE
        return true // Placeholder
    }

    /**
     * Placeholder for requesting read/write permissions.
     */
    fun requestRW(activity: Activity?, requestCode: Int) {
        Log.w(TAG, "requestRW: Placeholder implementation, does nothing.")
        // Actual implementation would use ActivityCompat.requestPermissions
    }

    /**
     * Placeholder for showing a popup menu without icons and using direct string resource IDs.
     * The signature is a guess based on common popup menu patterns.
     */
    fun popupMenuNoIconsAndNoStringRes(
        view: View,
        items: List<Pair<Int, Int>>, // Assuming Pair<ID, StringResID> or similar
        onMenuItemClick: (MenuItem) -> Boolean
    ) {
        Log.w(TAG, "popupMenuNoIconsAndNoStringRes: Placeholder implementation, does nothing.")
        // Actual implementation would create and show a PopupMenu.
        // Example (very basic, needs context and proper item handling):
        // val popup = PopupMenu(view.context, view)
        // items.forEach { (id, titleResId) -> popup.menu.add(0, id, 0, view.context.getString(titleResId)) }
        // popup.setOnMenuItemClickListener(onMenuItemClick)
        // popup.show()
    }

    /**
     * Placeholder for safely dismissing a dialog.
     * Handles cases where activity might be finishing or dialog not shown.
     */
    fun dismissSafe(dialog: Dialog?, activity: Activity?) {
        Log.w(TAG, "dismissSafe: Placeholder implementation.")
        if (dialog != null && dialog.isShowing) {
            if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                try {
                    dialog.dismiss()
                } catch (e: Exception) {
                    Log.e(TAG, "Error dismissing dialog", e)
                }
            } else {
                // Activity is not in a state to dismiss dialogs, or dialog might be tied to a different context
                Log.w(TAG, "Activity not in a valid state to dismiss dialog, or dialog context mismatch.")
                // Try to dismiss anyway if activity is null, assuming dialog is independent or context is handled internally
                if(activity == null) {
                     try {
                        dialog.dismiss()
                     } catch (e: Exception) {
                        Log.e(TAG, "Error dismissing dialog without activity context", e)
                     }
                }
            }
        }
    }

    /**
     * Placeholder for safely dismissing a DialogFragment.
     * Copied from DialogFragment.dismissSafe extension that might have existed.
     */
    fun androidx.fragment.app.DialogFragment.dismissSafe(activity: FragmentActivity?) {
        Log.w(TAG, "DialogFragment.dismissSafe: Placeholder implementation.")
        if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
            if (this.isAdded && !this.isStateSaved) { // Check if fragment is added and state is not saved
                try {
                    this.dismissAllowingStateLoss() // Use allowingStateLoss for more robustness if needed
                } catch (e: Exception) {
                    Log.e(TAG, "Error dismissing DialogFragment", e)
                }
            } else {
                 Log.w(TAG, "DialogFragment not added or state already saved, cannot dismiss.")
            }
        } else {
             Log.w(TAG, "Activity not in a valid state to dismiss DialogFragment.")
        }
    }
}
