// 2. ApplicationModule.kt - Hilt modules
package com.lagradost.cloudstream3.di

import android.app.Application
import android.content.Context
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.core.ApplicationInitializer
import com.lagradost.cloudstream3.core.CrashHandlerFactory
import com.lagradost.cloudstream3.core.ImageLoaderFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton






@Module
@InstallIn(SingletonComponent::class)
abstract class ApplicationModule {

    @Binds
    @Singleton
    abstract fun bindApplication(application: AcraApplication): Application

    @Binds
    abstract fun bindApplicationInitializer(initializer: core.ApplicationInitializerImpl): ApplicationInitializer

    @Binds
    abstract fun bindCrashHandlerFactory(factory: core.CrashHandlerFactoryImpl): CrashHandlerFactory

    @Binds
    abstract fun bindImageLoaderFactory(factory: core.ImageLoaderFactoryImpl): ImageLoaderFactory
}
