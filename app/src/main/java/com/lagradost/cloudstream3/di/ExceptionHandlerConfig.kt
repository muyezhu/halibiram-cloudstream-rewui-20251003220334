package com.lagradost.cloudstream3.di

data class ExceptionHandlerConfig(
    val logDirectory: String,
    val enableRestart: Boolean,
    val enableReporting: Boolean
)
