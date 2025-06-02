package com.example.myapplication.ui.controller

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lagradost.cloudstream3.ui.theme.CloudstreamTheme // Assuming this theme

class ControllerEntryPointActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CloudstreamTheme {
                ControllerScreen()
            }
        }
    }
}
