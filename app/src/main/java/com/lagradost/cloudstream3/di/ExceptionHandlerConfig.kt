package com.lagradost.cloudstream3.di

// This might need to have Hilt annotations
// depending on its usage, but the primary goal is to resolve
// the NonExistentClass error and be compatible with ProviderModule.
data class ExceptionHandlerConfig(
    val logDirectory: String = "last_error",
    val enableRestart: Boolean = true,
    val enableReporting: Boolean = true
)
