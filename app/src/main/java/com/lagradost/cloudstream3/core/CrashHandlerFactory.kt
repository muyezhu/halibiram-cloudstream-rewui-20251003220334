// 4. CrashHandlerFactory.kt - Factory pattern for crash handling
package com.lagradost.cloudstream3.core

import android.content.Context
import android.content.Intent
import com.lagradost.cloudstream3.di.ExceptionHandlerConfig // Ensure this import is correct
//import com.lagradost.cloudstream3.ExceptionHandler // Will be created later
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
// Ensure this import is added for @ApplicationContext
import dagger.hilt.android.qualifiers.ApplicationContext

interface CrashHandlerFactory {
    fun create(config: ExceptionHandlerConfig): Thread.UncaughtExceptionHandler
}

@Singleton
class CrashHandlerFactoryImpl @Inject constructor(
    @ApplicationContext private val context: Context // Corrected: Added @ApplicationContext
) : CrashHandlerFactory {

    override fun create(config: ExceptionHandlerConfig): Thread.UncaughtExceptionHandler {
        // Forward declaration for ExceptionHandler
return com.lagradost.cloudstream3.ExceptionHandler(
    logFile = File(context.filesDir, config.logDirectory),
    onCrash = if (config.enableRestart) ::restartApplication else null
)
        // For now, returning a placeholder to avoid compilation errors
    }

    private fun restartApplication() {
        context.packageManager?.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
            launchIntent.component?.let { componentName ->
                val restartIntent = Intent.makeRestartActivityTask(componentName)
                context.startActivity(restartIntent)
            }
        }
    }
}
