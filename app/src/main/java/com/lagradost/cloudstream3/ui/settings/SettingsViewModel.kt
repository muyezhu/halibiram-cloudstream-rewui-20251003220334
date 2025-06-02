package com.lagradost.cloudstream3.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.lagradost.cloudstream3.utils.DataStoreHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    // App Theme
    private val _appTheme = MutableStateFlow(DataStoreHelper.appTheme)
    val appTheme: StateFlow<DataStoreHelper.AppTheme> = _appTheme

    // Dynamic Color
    private val _dynamicColorEnabled = MutableStateFlow(DataStoreHelper.dynamicColorEnabled)
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled

    init {
        // Initial values are already set by the DataStoreHelper delegates directly
        // However, if we wanted to load them asynchronously or transform them,
        // this init block would be the place.
        // For now, direct initialization of _appTheme and _dynamicColorEnabled is sufficient.
    }

    fun updateAppTheme(theme: DataStoreHelper.AppTheme) {
        DataStoreHelper.appTheme = theme
        _appTheme.value = theme
    }

    fun updateDynamicColorEnabled(enabled: Boolean) {
        DataStoreHelper.dynamicColorEnabled = enabled
        _dynamicColorEnabled.value = enabled
    }
}
