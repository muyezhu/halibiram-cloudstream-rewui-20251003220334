// 10. ExceptionHandler.kt - Enhanced exception handling
package com.lagradost.cloudstream3

import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*

class ExceptionHandler(
    private val logFile: File,
    private val onCrash: (() -> Unit)? = null
) : Thread.UncaughtExceptionHandler {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun uncaughtException(thread: Thread, exception: Throwable) {
        try {
            logException(thread, exception)
            onCrash?.invoke()
        } catch (e: Exception) {
            Log.e("ExceptionHandler", "Failed to handle exception", e)
        } finally {
            // Let the system handle the crash
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            if (defaultHandler != this) {
                defaultHandler?.uncaughtException(thread, exception)
            } else {
                System.exit(1)
            }
        }
    }

    private fun logException(thread: Thread, exception: Throwable) {
        val timestamp = dateFormat.format(Date())
        val stackTrace = StringWriter().use { sw ->
            PrintWriter(sw).use { pw ->
                exception.printStackTrace(pw)
                sw.toString()
            }
        }

        val logMessage = """
            |Crash Report - ${timestamp}
            |Thread: ${thread.name}
            |Exception: ${exception.javaClass.simpleName}
            |Message: ${exception.message}
            |Stack Trace:
            |${stackTrace}
            |
        """.trimMargin()

        try {
            logFile.parentFile?.mkdirs()
            logFile.writeText(logMessage)
        } catch (e: Exception) {
            Log.e("ExceptionHandler", "Failed to write crash log", e)
        }
    }
}
