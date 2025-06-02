package com.example.myapplication.ui.account



class AccountSelectEntryPointActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.activity.compose.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                AccountSelectScreen(
                    onAccountSelected = { accountId ->
                        // kotlin.TODO: Handle navigation or action after account selection
                        // For example, navigate to MainActivity or finish this activity
                        // with a result.
                        finish() // Simple finish for now
                    },
                    onAddNewAccount = {
                        // kotlin.TODO: Navigate to an account creation/login screen
                        finish() // Simple finish for now
                    }
                )
            }
        }
    }
}
