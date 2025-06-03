// 3. ApplicationInitializer.kt - Initialization strategy
package com.lagradost.cloudstream3.core

import android.content.Context
import com.lagradost.cloudstream3.di.ExceptionHandlerConfig // Ensure this import is correct
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

interface ApplicationInitializer {
    fun initialize(context: Context)
    fun setupExceptionHandling()
    fun configureAcra()
}

@Singleton
class ApplicationInitializerImpl @Inject constructor(
    private val crashHandlerFactory: CrashHandlerFactory,
    private val imageLoaderFactory: ImageLoaderFactory,
    private val exceptionHandlerConfig: ExceptionHandlerConfig
) : ApplicationInitializer {

    private var _context: WeakReference<Context>? = null
    val context: Context? get() = _context?.get()

    override fun initialize(context: Context) {
        _context = WeakReference(context)
        setupExceptionHandling()
        configureAcra()
        setupImageLoader()
    }

    override fun setupExceptionHandling() {
        // Forward declaration for ExceptionHandler, assuming it's in com.lagradost.cloudstream3
        val handler = crashHandlerFactory.create(exceptionHandlerConfig)
        Thread.setDefaultUncaughtExceptionHandler(handler)
        // Actual implementation will require ExceptionHandler to be defined
        // For now, we'll comment this out to avoid compilation errors until ExceptionHandler.kt is created
    }

    override fun configureAcra() {
        context?.let { ctx ->
            AcraConfigurator.configure(ctx)
        }
    }

    private fun setupImageLoader() {
        context?.let { ctx ->
            imageLoaderFactory.initialize(ctx)
        }
    }
}
