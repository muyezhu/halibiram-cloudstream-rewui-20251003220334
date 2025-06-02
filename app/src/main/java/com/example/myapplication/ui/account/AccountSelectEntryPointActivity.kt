package com.example.myapplication.ui.account

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme

class AccountSelectEntryPointActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CloudstreamTheme {
                AccountSelectScreen(
                    onAccountSelected = { accountId ->
                        // TODO: Handle navigation or action after account selection
                        // For example, navigate to MainActivity or finish this activity
                        // with a result.
                        finish() // Simple finish for now
                    },
                    onAddNewAccount = {
                        // TODO: Navigate to an account creation/login screen
                        finish() // Simple finish for now
                    }
                )
            }
        }
    }
}
