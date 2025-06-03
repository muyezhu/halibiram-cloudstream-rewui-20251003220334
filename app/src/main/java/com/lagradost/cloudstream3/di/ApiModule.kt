package com.lagradost.cloudstream3.di

import android.content.Context // Required for OpenSubtitlesApi and SubDlApi if they need context directly
import com.lagradost.cloudstream3.syncproviders.providers.AniListApi
import com.lagradost.cloudstream3.syncproviders.providers.MALApi
import com.lagradost.cloudstream3.syncproviders.providers.SimklApi
import com.lagradost.cloudstream3.syncproviders.providers.OpenSubtitlesApi
import com.lagradost.cloudstream3.syncproviders.providers.SubDlApi
import com.lagradost.cloudstream3.syncproviders.providers.LocalList
import com.lagradost.cloudstream3.utils.DataStoreHelper // Required by AccountManager constructor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    @Provides
    @Singleton
    fun provideMalApi(): MALApi {
        return MALApi(0) // Hilt injects DataStoreHelper and Context via AccountManager's constructor
    }

    @Provides
    @Singleton
    fun provideAniListApi(): AniListApi {
        return AniListApi(0) // Hilt injects DataStoreHelper and Context via AccountManager's constructor
    }

    @Provides
    @Singleton
    fun provideSimklApi(): SimklApi {
        return SimklApi(0) // Hilt injects DataStoreHelper and Context via AccountManager's constructor
    }

    @Provides
    @Singleton
    fun provideOpenSubtitlesApi(): OpenSubtitlesApi {
        // AccountManager (superclass) constructor is @Inject constructor(dataStoreHelper, context, defIndex)
        // Hilt will provide dataStoreHelper and context to AccountManager's constructor.
        // The '0' is the defIndex.
        return OpenSubtitlesApi(0)
    }

    @Provides
    @Singleton
    fun provideSubDlApi(): SubDlApi {
        // Similar to OpenSubtitlesApi, Hilt handles AccountManager's dependencies.
        return SubDlApi(0)
    }

    @Provides
    @Singleton
    fun provideLocalListApi(dataStoreHelper: DataStoreHelper): LocalList {
        // LocalList has @Inject constructor(dataStoreHelper), Hilt provides dataStoreHelper.
        // Explicitly pass it if @Provides method takes it as a parameter.
        // However, if LocalList itself has @Inject constructor, Hilt can create it directly.
        // For this case, let's assume LocalList needs DataStoreHelper and Hilt provides it here.
        // If LocalList is @Singleton and has @Inject constructor, this @Provides might be redundant
        // unless specific configuration is needed.
        // Given LocalList has "@Inject constructor(private val dataStoreHelper: DataStoreHelper)",
        // Hilt can inject it. This @Provides method is technically not needed IF LocalList is also
        // annotated with @Singleton. If it's not, this makes it a Singleton.
        // Let's stick to the user's proposed change structure.
        // The user's proposed change for LocalList was `return LocalList()`.
        // This implies Hilt should inject `dataStoreHelper` into `LocalList`'s constructor automatically.
        return LocalList(dataStoreHelper)
    }
}
