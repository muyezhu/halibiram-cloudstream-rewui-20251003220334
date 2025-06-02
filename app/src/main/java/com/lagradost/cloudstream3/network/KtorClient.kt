package com.lagradost.cloudstream3.network

import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

/**
 * Provides a Ktor HttpClient instance.
 * This client is intended to be used alongside the existing `nicehttp` client,
 * potentially for new features or specific API integrations that benefit from Ktor's capabilities.
 */
object KtorClient {
    /**
     * Lazily initialized Ktor HttpClient instance.
     */
    val instance: HttpClient by lazy {
        HttpClient(Android) {
            // Install and configure the ContentNegotiation plugin for JSON serialization.
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true // Allows the client to ignore JSON keys not present in the data class.
                    coerceInputValues = true // Attempts to coerce incorrect JSON values to the expected type.
                    isLenient = true       // Allows for more flexible parsing of JSON, useful when dealing with varied API responses.
                    prettyPrint = true     // Formats the JSON output for logging, making it easier to read during debugging.
                })
            }

            // Install and configure the Logging plugin.
            install(Logging) {
                level = LogLevel.INFO // Sets the logging level to INFO, adjust as needed for debugging.
                // logger = Logger.DEFAULT // You can specify a custom logger if required.
            }

            // Configure default request parameters if needed.
            // This block can be used to set common headers, URL parameters, etc., for all requests made by this client.
            // Example:
            // defaultRequest {
            //     header("User-Agent", "Cloudstream / Ktor")
            //     // Other default parameters like API keys can be added here.
            // }
        }
    }
}
