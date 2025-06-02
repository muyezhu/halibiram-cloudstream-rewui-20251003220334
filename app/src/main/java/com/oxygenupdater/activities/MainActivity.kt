package com.oxygenupdater.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.oxygenupdater.ui.main.AppScaffold
import com.oxygenupdater.ui.theme.AppTheme // Import AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme { // Wrap AppScaffold with AppTheme
                AppScaffold()
            }
        }
    }
}
