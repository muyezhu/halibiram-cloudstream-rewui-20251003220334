// 7. ApiProviderManager.kt - Centralized API management
package com.lagradost.cloudstream3.core

// Assuming these syncproviders exist. If not, this will cause compilation errors.
import com.lagradost.cloudstream3.syncproviders.providers.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiProviderManager @Inject constructor(
    val malApi: MALApi,
    val aniListApi: AniListApi,
    val simklApi: SimklApi,
    val openSubtitlesApi: OpenSubtitlesApi,
    val subDlApi: SubDlApi,
    val localListApi: LocalListApi // Corrected: Changed LocalList to LocalListApi to match common naming, adjust if LocalList is correct
) {

    fun getAllProviders(): List<Any> = listOf(
        malApi, aniListApi, simklApi,
        openSubtitlesApi, subDlApi, localListApi
    )

    fun <T> getProvider(providerClass: Class<T>): T? {
        return getAllProviders().firstOrNull { providerClass.isInstance(it) } as? T
    }

    inline fun <reified T> getProvider(): T? = getProvider(T::class.java)
}

// Dummy declarations for syncproviders to avoid immediate compilation errors
// These should be replaced by actual implementations or imports
package com.lagradost.cloudstream3.syncproviders.providers {
    interface MALApi
    interface AniListApi
    interface SimklApi
    interface OpenSubtitlesApi
    interface SubDlApi
    interface LocalListApi // Corrected from LocalList
}
