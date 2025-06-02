package com.lagradost.cloudstream3.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build.VERSION.SDK_INT
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.widget.Toast // Added for showToast
import androidx.appcompat.app.AlertDialog
import androidx.compose.material3.AlertDialog as ComposeAlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
// import androidx.compose.material3.* // Already imported
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
// import androidx.compose.runtime.Composable // Already imported
// import androidx.compose.runtime.getValue // Already imported
// import androidx.compose.runtime.mutableStateOf // Already imported
// import androidx.compose.runtime.remember // Already imported
// import androidx.compose.runtime.setValue // Already imported
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.preference.PreferenceManager
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout

private const val PACKAGE_NAME = BuildConfig.APPLICATION_ID
private const val TAG = "PowerManagerAPI"

object BatteryOptimizationChecker {

    fun isAppRestricted(context: Context?): Boolean {
        if (SDK_INT >= 23 && context != null) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            return !powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }

        return false // below Marshmallow, it's always unrestricted when app is in background
    }

    @Composable
    fun openBatteryOptimizationSettings(context: Context) {
        if (shouldShowBatteryOptimizationDialog(context)) {
            context.showBatteryOptimizationDialog()
        }
    }

    @Composable
    fun Context.showBatteryOptimizationDialog() {
        // val settingsManager = PreferenceManager.getDefaultSharedPreferences(this) // Now passed to Composable

        try {
            // Instead of AlertDialog.Builder, we'll show a Dialog hosting our Composable
            val dialog = android.app.Dialog(this)
            dialog.setContentView(ComposeView(this).apply {
                setContent {
                    BatteryOptimizationComposeDialog(
                        context = this@showBatteryOptimizationDialog,
                        onDismiss = {
                            // This lambda now handles what the negative button used to do
                            val settingsManager = PreferenceManager.getDefaultSharedPreferences(this@showBatteryOptimizationDialog)
                            settingsManager.edit()
                                .putBoolean(getString(R.string.battery_optimisation_key), false)
                                .apply()
                            dialog.dismiss()
                        },
                        onConfirm = {
                            // This lambda now handles what the positive button used to do
                            this@showBatteryOptimizationDialog.showRequestIgnoreBatteryOptDialog()
                            dialog.dismiss()
                        }
                    )
                }
            })
            dialog.show()
        } catch (t: Throwable) {
            Log.e(TAG, "Error showing battery optimization dialog", t)
        }
    }

    @Composable
    private fun BatteryOptimizationComposeDialog(
        context: Context, // Keep context for resources
        onDismiss: () -> Unit,
        onConfirm: () -> Unit
    ) {
        var showDialog by remember { mutableStateOf(true) } // Dialog is shown by default when this composable is called

        if (showDialog) {
            ComposeAlertDialog(
                onDismissRequest = {
                    // This is for external dismiss (e.g. back press, click outside)
                    // We'll treat it like a cancel.
                    showDialog = false
                    onDismiss()
                },
                icon = { Icon(painterResource(id = R.drawable.ic_battery), contentDescription = null) },
                title = { Text(stringResource(id = R.string.battery_dialog_title)) },
                text = { Text(stringResource(id = R.string.battery_dialog_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        showDialog = false // Hide the Compose dialog part
                        onConfirm()      // Execute the confirm action (which will dismiss the android.app.Dialog)
                    }) {
                        Text(stringResource(id = R.string.ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showDialog = false // Hide the Compose dialog part
                        onDismiss()      // Execute the dismiss action (which will dismiss the android.app.Dialog)
                    }) {
                        Text(stringResource(id = R.string.cancel))
                    }
                }
            )
        }
    }

    private fun shouldShowBatteryOptimizationDialog(context: Context): Boolean {
        val isRestricted = isAppRestricted(context)
        val isOptimizedNotShown = PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(context.getString(R.string.battery_optimisation_key), true)
        return isRestricted && isOptimizedNotShown && isLayout(PHONE)
    }

    private fun Context.showRequestIgnoreBatteryOptDialog() {
        try {
            val intent = Intent().apply {
                action =  Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                data = Uri.parse("package:$PACKAGE_NAME")
            }
            startActivity(intent)
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to invoke APP_DETAILS intent", t)
            if (t is ActivityNotFoundException) {
                Toast.makeText(this, "Exception: Activity Not Found", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.app_info_intent_error, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
