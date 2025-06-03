package com.lagradost.cloudstream3.di

import com.lagradost.cloudstream3.syncproviders.providers.AniListApi
import com.lagradost.cloudstream3.syncproviders.providers.MALApi
import com.lagradost.cloudstream3.syncproviders.providers.SimklApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {

    // AccountManager, the parent of MALApi, AniListApi, SimklApi,
    // has @Inject constructor:
    // abstract class AccountManager @Inject constructor(
    //    protected val dataStoreHelper: DataStoreHelper,
    //    @ApplicationContext protected val context: Context,
    //    private val defIndex: Int
    // )
    // Hilt will use this constructor. The `index` parameter in MALApi(index)
    // corresponds to `defIndex`. `dataStoreHelper` and `context` will be
    // automatically injected by Hilt into AccountManager.

    @Provides
    @Singleton
    fun provideMalApi(): MALApi {
        return MALApi(0)
    }

    @Provides
    @Singleton
    fun provideAniListApi(): AniListApi {
        return AniListApi(0)
    }

    @Provides
    @Singleton
    fun provideSimklApi(): SimklApi {
        return SimklApi(0)
    }
}
