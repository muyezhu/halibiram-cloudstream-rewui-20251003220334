// 6. AcraConfigurator.kt - ACRA configuration
package com.lagradost.cloudstream3.core

import android.content.Context
import org.acra.ReportField
import org.acra.data.StringFormat
import org.acra.ktx.initAcra
// Removed javax.inject.Inject and javax.inject.Singleton as it's an object
// import javax.inject.Inject
// import javax.inject.Singleton

// @Singleton // Objects are singletons by nature
object AcraConfigurator {

    fun configure(context: Context) {
        context.initAcra {
            // Assuming com.lagradost.cloudstream3.BuildConfig exists
            buildConfigClass = com.lagradost.cloudstream3.BuildConfig::class.java
            reportFormat = StringFormat.JSON

            reportContent = listOf(
                ReportField.BUILD_CONFIG,
                ReportField.USER_CRASH_DATE,
                ReportField.ANDROID_VERSION,
                ReportField.PHONE_MODEL,
                ReportField.STACK_TRACE,
                ReportField.APPLICATION_LOG,
                ReportField.CUSTOM_DATA,
                ReportField.DEVICE_FEATURES,
                ReportField.ENVIRONMENT,
                ReportField.SETTINGS_SYSTEM,
                ReportField.SHARED_PREFERENCES
            )
        }
    }
}
