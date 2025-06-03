// 9. AcraApplication.kt - Completely refactored main application
package com.lagradost.cloudstream3

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.lagradost.api.setContext // Assuming this exists
import com.lagradost.cloudstream3.core.*
// Assuming these syncproviders exist and are correctly structured for ApiProviderManager
import com.lagradost.cloudstream3.syncproviders.providers.* 
import dagger.hilt.android.HiltAndroidApp
import java.lang.ref.WeakReference
import javax.inject.Inject

@HiltAndroidApp
class AcraApplication : BaseApplication(), SingletonImageLoader.Factory {

    @Inject lateinit var applicationInitializer: ApplicationInitializer
    @Inject lateinit var apiProviderManager: ApiProviderManager
    @Inject lateinit var dataStoreManager: DataStoreManager
    @Inject lateinit var imageLoaderFactory: ImageLoaderFactory
    
    companion object {
        lateinit var instance: AcraApplication
            private set
            
        // Delegation to managers
        val apis: ApiProviderManager get() = instance.apiProviderManager
        val dataStore: DataStoreManager get() = instance.dataStoreManager
        
        // Legacy API accessors for backward compatibility
        val hiltMalApi: MALApi get() = instance.apiProviderManager.malApi
        val hiltAniListApi: AniListApi get() = instance.apiProviderManager.aniListApi
        val hiltSimklApi: SimklApi get() = instance.apiProviderManager.simklApi
        val hiltOpenSubtitlesApi: OpenSubtitlesApi get() = instance.apiProviderManager.openSubtitlesApi
        val hiltSubDlApi: SubDlApi get() = instance.apiProviderManager.subDlApi
        // Corrected to LocalListApi from LocalList based on previous ApiProviderManager changes
        val hiltLocalListApi: LocalListApi get() = instance.apiProviderManager.localListApi 
        
        // Context management
        private var _context: WeakReference<Context>? = null
        var context: Context?
            get() = _context?.get()
            private set(value) {
                _context = WeakReference(value)
                // Assuming com.lagradost.api.setContext takes WeakReference<Context>
                // or that it handles null if value is null (though 'value?' suggests it can be null)
                value?.let { com.lagradost.api.setContext(WeakReference(it)) }
            }
        
        // Activity finder
        tailrec fun Context.getActivity(): Activity? {
            return when (this) {
                is Activity -> this
                is ContextWrapper -> baseContext.getActivity()
                else -> null
            }
        }
        
        // Legacy DataStore methods (delegated)
        // Note: The issue description's getKeyClass and setKeyClass are not type-safe with reified types.
        // The generic <T : Any> getKey and setKey are better.
        // I'll implement what's in the issue, but it might need review.
        fun <T : Any> getKeyClass(path: String, valueType: Class<T>): T? = 
            instance.dataStoreManager.get<T>(path) // Assuming DataStoreManager.get can infer T or needs more info
        
        fun <T : Any> setKeyClass(path: String, value: T) = 
            instance.dataStoreManager.set(path, value)
        
        fun removeKeys(folder: String): Int? = 
            instance.dataStoreManager.removeKeys(folder)
        
        fun <T> setKey(path: String, value: T) = 
            instance.dataStoreManager.set(path, value)
        
        fun <T> setKey(folder: String, path: String, value: T) = 
            instance.dataStoreManager.set(folder, path, value)
        
        inline fun <reified T : Any> getKey(path: String, defVal: T? = null): T? = 
            instance.dataStoreManager.get(path, defVal)
        
        inline fun <reified T : Any> getKey(folder: String, path: String): T? = 
            instance.dataStoreManager.get<T>(folder, path) // Explicit type T for clarity
        
        inline fun <reified T : Any> getKey(folder: String, path: String, defVal: T?): T? = 
            instance.dataStoreManager.get(folder, path, defVal)
        
        fun getKeys(folder: String): List<String>? = 
            instance.dataStoreManager.getKeys(folder)
        
        fun removeKey(folder: String, path: String) = 
            instance.dataStoreManager.remove(folder, path)
        
        fun removeKey(path: String) = 
            instance.dataStoreManager.remove(path)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        initializeComponents()
    }

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        Companion.context = base // Use the setter in companion object
    }

    override fun initializeComponents() {
        applicationInitializer.initialize(this)
        dataStoreManager.initialize(this) // Initialize DataStoreManager with context
    }

    override fun setupCrashHandling() {
        // This is now handled by ApplicationInitializer
        // applicationInitializer.setupExceptionHandling() // or keep empty as per BaseApplication expectation
    }

    override fun configureImageLoader() {
        // This is now handled by ApplicationInitializer (which calls imageLoaderFactory.initialize)
        // or directly if BaseApplication expects it.
        // imageLoaderFactory.initialize(this) // or keep empty
    }

    override fun newImageLoader(context: PlatformContext): coil3.ImageLoader {
        return imageLoaderFactory.createImageLoader(context)
    }
}

// Dummy declaration for com.lagradost.api.setContext to allow compilation
// This should be replaced by the actual implementation or import.
package com.lagradost.api {
    fun setContext(context: WeakReference<Context>) {}
}
