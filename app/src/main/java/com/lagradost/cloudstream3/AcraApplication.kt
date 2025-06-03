package com.lagradost.cloudstream3

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import coil.ImageLoader
import coil.compose.LocalImageLoader
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.network.NetworkHeaders
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.lagradost.api.setContext
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.utils.DataStore.getKey
import com.lagradost.cloudstream3.utils.DataStore.getKeys
import com.lagradost.cloudstream3.utils.DataStore.removeKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.utils.DataStore.setKey
import com.lagradost.cloudstream3.syncproviders.providers.AniListApi
import com.lagradost.cloudstream3.syncproviders.providers.MALApi
import com.lagradost.cloudstream3.syncproviders.providers.SimklApi
import com.lagradost.cloudstream3.syncproviders.providers.OpenSubtitlesApi
import com.lagradost.cloudstream3.syncproviders.providers.SubDlApi
import com.lagradost.cloudstream3.syncproviders.providers.LocalList
// import com.lagradost.cloudstream3.utils.ImageLoader // This is a local class, not the coil one
import org.acra.ACRA
import org.acra.ReportField
import org.acra.config.CoreConfiguration
import org.acra.data.CrashReportData
import org.acra.data.StringFormat
import org.acra.ktx.initAcra
import java.io.File
import java.io.FileNotFoundException
import java.io.PrintStream
import java.lang.ref.WeakReference
import java.util.Locale
import kotlin.system.exitProcess
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
    override fun uncaughtException(thread: Thread, error: Throwable) {
        error?.let { ACRA.errorReporter.handleException(it) }
        try {
            PrintStream(errorFile).use { ps ->
                ps.println("Currently loading extension: ${PluginManager.currentlyLoading ?: "none"}")
                ps.println("Fatal exception on thread ${thread.name} (${thread.id})")
                error.printStackTrace(ps)
            }
        } catch (ignored: FileNotFoundException) {
        }
        try {
            onError.invoke()
        } catch (ignored: Exception) {
        }
        exitProcess(1)
    }

}

@HiltAndroidApp // This annotation was already here, ensuring it stays.
class AcraApplication : Application(), SingletonImageLoader.Factory {

    @Inject lateinit var malApi: MALApi
    @Inject lateinit var aniListApi: AniListApi
    @Inject lateinit var simklApi: SimklApi
    @Inject lateinit var openSubtitlesApi: OpenSubtitlesApi // Added
    @Inject lateinit var subDlApi: SubDlApi               // Added
    @Inject lateinit var localListApi: LocalList           // Added

    override fun onCreate() {
        super.onCreate()
        instance = this // Initialize instance here

        ExceptionHandler(filesDir.resolve("last_error")) {
            // Safely attempt to restart the application.
            val currentContext = context
            if (currentContext != null) {
                currentContext.packageManager?.getLaunchIntentForPackage(currentContext.packageName)?.let { launchIntent ->
                    launchIntent.component?.let { componentName ->
                        val restartIntent = Intent.makeRestartActivityTask(componentName)
                        currentContext.startActivity(restartIntent)
                    }
                }
            }
        }.also {
            exceptionHandler = it
            Thread.setDefaultUncaughtExceptionHandler(it)
        }
    }

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        context = base

        initAcra {
            //core configuration:
            buildConfigClass = BuildConfig::class.java
            reportFormat = StringFormat.JSON

            reportContent = listOf(
                ReportField.BUILD_CONFIG, ReportField.USER_CRASH_DATE,
                ReportField.ANDROID_VERSION, ReportField.PHONE_MODEL,
                ReportField.STACK_TRACE,
            )

            // removed this due to bug when starting the app, moved it to when it actually crashes
            //each plugin you chose above can be configured in a block like this:
        }
    }

    override fun newImageLoader(context: PlatformContext): coil3.ImageLoader {
        // Coil Module will be initialized & setSafe globally when first loadImage() is invoked
        return com.lagradost.cloudstream3.utils.ImageLoader.buildImageLoader(applicationContext)
    }

    companion object {
        lateinit var instance: AcraApplication
            private set // Make setter private

        // Static accessors for the APIs
        val hiltMalApi: MALApi get() = instance.malApi
        val hiltAniListApi: AniListApi get() = instance.aniListApi
        val hiltSimklApi: SimklApi get() = instance.simklApi
        val hiltOpenSubtitlesApi: OpenSubtitlesApi get() = instance.openSubtitlesApi // Added
        val hiltSubDlApi: SubDlApi get() = instance.subDlApi                         // Added
        val hiltLocalListApi: LocalList get() = instance.localListApi                 // Added

        var exceptionHandler: ExceptionHandler? = null

        /** Use to get activity from Context */
        tailrec fun Context.getActivity(): Activity? {
            return when (this) {
                is Activity -> this
                is ContextWrapper -> baseContext.getActivity()
                else -> null
            }
        }

        private var _context: WeakReference<Context>? = null
        var context
            get() = _context?.get()
            private set(value) {
                _context = WeakReference(value)
                setContext(WeakReference(value))
            }

        fun <T : Any> getKeyClass(path: String, valueType: Class<T>): T? {
            return context?.getKey(path, valueType)
        }

        fun <T : Any> setKeyClass(path: String, value: T) {
            context?.setKey(path, value)
        }

        fun removeKeys(folder: String): Int? {
            return context?.removeKeys(folder)
        }

        fun <T> setKey(path: String, value: T) {
            context?.setKey(path, value)
        }

        fun <T> setKey(folder: String, path: String, value: T) {
            context?.setKey(folder, path, value)
        }

        inline fun <reified T : Any> getKey(path: String, defVal: T?): T? {
            return context?.getKey(path, defVal)
        }

        inline fun <reified T : Any> getKey(path: String): T? {
            return context?.getKey(path)
        }

        inline fun <reified T : Any> getKey(folder: String, path: String): T? {
            return context?.getKey(folder, path)
        }

        inline fun <reified T : Any> getKey(folder: String, path: String, defVal: T?): T? {
            return context?.getKey(folder, path, defVal)
        }

        fun getKeys(folder: String): List<String>? {
            return context?.getKeys(folder)
        }

        fun removeKey(folder: String, path: String) {
            context?.removeKey(folder, path)
        }

        fun removeKey(path: String) {
            context?.removeKey(path)
        }

        // openBrowser functions removed
    }
}