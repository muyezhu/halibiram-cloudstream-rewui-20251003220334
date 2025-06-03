// 1. BaseApplication.kt - Abstract base class
package com.lagradost.cloudstream3.core

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

abstract class BaseApplication : Application() {
    abstract fun initializeComponents()
    abstract fun setupCrashHandling()
    abstract fun configureImageLoader()
}
