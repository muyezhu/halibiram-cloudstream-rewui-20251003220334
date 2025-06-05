package com.lagradost.cloudstream3.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lagradost.cloudstream3.utils.DataStoreHelper // Added import

@Composable
fun CloudstreamTheme(
    // darkTheme: Boolean = isSystemInDarkTheme(), // Parameter removed
    // dynamicColor: Boolean = true, // Parameter removed
    content: @Composable () -> Unit
) {
    val appThemeSetting = DataStoreHelper.appTheme
    val dynamicColorEnabledSetting = DataStoreHelper.dynamicColorEnabled
    val providerThemeSetting = DataStoreHelper.providerTheme // Read provider theme

    val actualDarkTheme = when (appThemeSetting) {
        DataStoreHelper.AppTheme.LightTheme -> false
        DataStoreHelper.AppTheme.DarkTheme -> true
        DataStoreHelper.AppTheme.SystemDefault -> isSystemInDarkTheme()
    }

    val actualDynamicColor = dynamicColorEnabledSetting

    val colorScheme = when (providerThemeSetting) {
        DataStoreHelper.ProviderTheme.Blue -> if (actualDarkTheme) ProviderBlueDarkColorScheme else ProviderBlueLightColorScheme
        DataStoreHelper.ProviderTheme.Red -> if (actualDarkTheme) ProviderRedDarkColorScheme else ProviderRedLightColorScheme
        DataStoreHelper.ProviderTheme.Green -> if (actualDarkTheme) ProviderGreenDarkColorScheme else ProviderGreenLightColorScheme
        DataStoreHelper.ProviderTheme.Default -> {
            when {
                actualDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    val context = LocalContext.current
                    if (actualDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }
                actualDarkTheme -> DarkDefaultColorScheme
                else -> LightDefaultColorScheme
            }
        }
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Changed to use background color for status bar for a more immersive feel,
            // or could use colorScheme.surface or a transparent color.
            // For now, let's try colorScheme.background for a potentially more seamless look.
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !actualDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes, // Added AppShapes here
        content = content
    )
}
