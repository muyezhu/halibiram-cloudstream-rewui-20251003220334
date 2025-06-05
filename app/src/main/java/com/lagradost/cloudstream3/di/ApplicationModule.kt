// 2. ApplicationModule.kt - Hilt modules
package com.lagradost.cloudstream3.di

import android.app.Application
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.core.ApplicationInitializer
import com.lagradost.cloudstream3.core.ApplicationInitializerImpl
import com.lagradost.cloudstream3.core.CrashHandlerFactory
import com.lagradost.cloudstream3.core.CrashHandlerFactoryImpl
import com.lagradost.cloudstream3.core.ImageLoaderFactory
import com.lagradost.cloudstream3.core.ImageLoaderFactoryImpl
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
    abstract fun bindApplicationInitializer(initializer: ApplicationInitializerImpl): ApplicationInitializer

    @Binds
    abstract fun bindCrashHandlerFactory(factory: CrashHandlerFactoryImpl): CrashHandlerFactory

    @Binds
    abstract fun bindImageLoaderFactory(factory: ImageLoaderFactoryImpl): ImageLoaderFactory
}
