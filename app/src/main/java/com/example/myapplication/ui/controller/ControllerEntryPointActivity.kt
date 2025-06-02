package com.example.myapplication.ui.controller



class ControllerEntryPointActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.activity.compose.setContent {
            com.lagradost.cloudstream3.ui.theme.CloudstreamTheme {
                ControllerScreen()
            }
        }
    }
}
