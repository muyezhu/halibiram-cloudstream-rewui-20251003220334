package com.lagradost.cloudstream3.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ProviderModule {

    @Provides
    @Singleton
    fun provideApplicationContext(@ApplicationContext context: Context): Context = context

    @Provides
    @Singleton
    fun provideExceptionHandlerConfig(): ExceptionHandlerConfig {
        return ExceptionHandlerConfig(
            logDirectory = "last_error",
            enableRestart = true,
            enableReporting = true
        )
    }
}
