package com.example.myapplication.ui.account

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme

class AccountSelectEntryPointActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CloudstreamTheme {
                AccountSelectScreen(
                    onAccountSelected = { accountId ->
                        // Original TODO: Handle navigation or action after account selection
                        // For example, navigate to MainActivity or finish this activity
                        // with a result.
                        Log.d("AccountSelect", "Account selected: $accountId. Navigation placeholder.")
                        Toast.makeText(this, getString(com.lagradost.cloudstream3.R.string.account_selected_toast, accountId), Toast.LENGTH_SHORT).show()
                        finish() // Simple finish for now
                    },
                    onAddNewAccount = {
                        // Original TODO: Navigate to an account creation/login screen
                        Log.d("AccountSelect", "Add new account action. Navigation placeholder.")
                        Toast.makeText(this, getString(com.lagradost.cloudstream3.R.string.navigate_to_account_creation_toast), Toast.LENGTH_SHORT).show()
                        finish() // Simple finish for now
                    }
                )
            }
        }
    }
}
