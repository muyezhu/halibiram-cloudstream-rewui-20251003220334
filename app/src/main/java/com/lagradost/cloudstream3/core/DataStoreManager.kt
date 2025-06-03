// 8. DataStoreManager.kt - Enhanced data storage
package com.lagradost.cloudstream3.core

import android.content.Context
// Assuming com.lagradost.cloudstream3.utils.DataStore exists
// import com.lagradost.cloudstream3.utils.DataStore
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreManager @Inject constructor() {

    private var _context: WeakReference<Context>? = null
    private val context: Context? get() = _context?.get()

    fun initialize(context: Context) {
        _context = WeakReference(context)
    }

    // Generic type-safe operations
    // Commenting out DataStore calls as it's not defined yet
    inline fun <reified T : Any> get(path: String, default: T? = null): T? {
        // return context?.let { DataStore.getKey(it, path, default) }
        return default
    }

    inline fun <reified T : Any> get(folder: String, path: String, default: T? = null): T? {
        // return context?.let { DataStore.getKey(it, folder, path, default) }
        return default
    }

    fun <T> set(path: String, value: T) {
        // context?.let { DataStore.setKey(it, path, value) }
    }

    fun <T> set(folder: String, path: String, value: T) {
        // context?.let { DataStore.setKey(it, folder, path, value) }
    }

    fun remove(path: String) {
        // context?.let { DataStore.removeKey(it, path) }
    }

    fun remove(folder: String, path: String) {
        // context?.let { DataStore.removeKey(it, folder, path) }
    }

    fun getKeys(folder: String): List<String>? {
        // return context?.let { DataStore.getKeys(it, folder) }
        return emptyList()
    }

    fun removeKeys(folder: String): Int? {
        // return context?.let { DataStore.removeKeys(it, folder) }
        return 0
    }
}

// Dummy DataStore to avoid immediate compilation errors
package com.lagradost.cloudstream3.utils {
    object DataStore {
        fun <T : Any> getKey(context: Context, path: String, default: T?): T? = default
        fun <T : Any> getKey(context: Context, folder: String, path: String, default: T?): T? = default
        fun <T> setKey(context: Context, path: String, value: T) {}
        fun <T> setKey(context: Context, folder: String, path: String, value: T) {}
        fun removeKey(context: Context, path: String) {}
        fun removeKey(context: Context, folder: String, path: String) {}
        fun getKeys(context: Context, folder: String): List<String> = emptyList()
        fun removeKeys(context: Context, folder: String): Int = 0
    }
}
