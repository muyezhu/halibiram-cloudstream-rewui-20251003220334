package com.lagradost.cloudstream3.plugins

import android.util.Log
import android.widget.Toast
import com.lagradost.cloudstream3.AcraApplication.Companion.context
import com.lagradost.cloudstream3.AcraApplication.Companion.getKey
import com.lagradost.cloudstream3.AcraApplication.Companion.setKey
import com.lagradost.cloudstream3.R
import java.security.MessageDigest
import com.lagradost.cloudstream3.utils.Coroutines.main
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.client.plugins.logging.*
import io.ktor.http.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
// Assuming app.ktorClient or a similar Ktor client instance is available globally
// For example, via APIHolder.ktorClient or if app itself is set up for Ktor calls.
// If app.get is already a Ktor extension function, minimal changes are needed.
// For this exercise, we'll assume app.get needs to be replaced by a direct Ktor call if it's not one.
// Let's use a placeholder `httpClient` which should be your actual Ktor HttpClient instance.
// For Cloudstream, this is often APIHolder.ktorClient or app.ktorClient if app is extended.
// We will proceed assuming app.get is Ktor-compatible as per the original comment.
// No change needed if app.get is already fun AppUtils.get(url): HttpResponse or similar.
// The import for `app` might come from `com.lagradost.cloudstream3.utils.AppUtils.app` or similar.
// For now, let's ensure `com.lagradost.cloudstream3.app` is present if it refers to a global Ktor client accessor.
// import com.lagradost.cloudstream3.app // Ensure this provides Ktor client access or Ktor-compatible methods
// Replaced with KtorClient.instance
import com.lagradost.cloudstream3.network.KtorClient // Added import

object VotingApi { // please do not cheat the votes lol
    private const val LOGKEY = "VotingApi"

    private const val API_DOMAIN = "https://counterapi.com/api"

    private fun transformUrl(url: String): String = // dont touch or all votes get reset
        MessageDigest
            .getInstance("SHA-256")
            .digest("${url}#funny-salt".toByteArray())
            .fold("") { str, it -> str + "%02x".format(it) }

    suspend fun SitePlugin.getVotes(): Int {
        return getVotes(url)
    }

    fun SitePlugin.hasVoted(): Boolean {
        return hasVoted(url)
    }

    suspend fun SitePlugin.vote(): Int {
        return vote(url)
    }

    fun SitePlugin.canVote(): Boolean {
        return canVote(this.url)
    }

    // Plugin url to Int
    private val votesCache = mutableMapOf<String, Int>()

    private fun getRepository(pluginUrl: String) = pluginUrl
        .split("/")
        .drop(2)
        .take(3)
        .joinToString("-")

    private suspend fun readVote(pluginUrl: String): Int {
        val url = "${API_DOMAIN}/cs-${getRepository(pluginUrl)}/vote/${transformUrl(pluginUrl)}?readOnly=true"
        Log.d(LOGKEY, "Requesting: $url")
        // Assuming app.get is Ktor-compatible (e.g., an extension function on HttpClient or similar)
        // If app.get is from the old system, it would need to be replaced with APIHolder.ktorClient.get
        // For this exercise, we trust the existing comment that app.get is Ktor-compatible.
        // Example if direct Ktor client is used:
        // return APIHolder.ktorClient.get(url).body<Result>().value ?: 0
        return KtorClient.instance.get(url).body<Result>().value ?: 0 // Replaced app.get
    }

    private suspend fun writeVote(pluginUrl: String): Boolean {
        val url = "${API_DOMAIN}/cs-${getRepository(pluginUrl)}/vote/${transformUrl(pluginUrl)}"
        Log.d(LOGKEY, "Requesting: $url")
        // Similarly, assuming app.get is Ktor-compatible.
        // Example if direct Ktor client is used:
        // val response = APIHolder.ktorClient.get(url)
        // return response.body<Result>().value != null
        return KtorClient.instance.get(url).body<Result>().value != null // Replaced app.get
    }

    suspend fun getVotes(pluginUrl: String): Int =
            votesCache[pluginUrl] ?: readVote(pluginUrl).also {
                votesCache[pluginUrl] = it
            }

    fun hasVoted(pluginUrl: String) =
        getKey<Boolean>("cs3-votes/${transformUrl(pluginUrl)}") ?: false

    fun canVote(pluginUrl: String): Boolean {
        return PluginManager.urlPlugins.contains(pluginUrl)
    }

    private val voteLock = Mutex()
    suspend fun vote(pluginUrl: String): Int {
        // Prevent multiple requests at the same time.
        voteLock.withLock {
            if (!canVote(pluginUrl)) {
                main {
                    context?.get()?.let { ctx ->
                        Toast.makeText(ctx, R.string.extension_install_first, Toast.LENGTH_SHORT)
                            .show()
                    }
                }
                return getVotes(pluginUrl)
            }

            if (hasVoted(pluginUrl)) {
                main {
                    context?.get()?.let { ctx ->
                        Toast.makeText(ctx, R.string.already_voted, Toast.LENGTH_SHORT)
                            .show()
                    }
                }
                return getVotes(pluginUrl)
            }


            if (writeVote(pluginUrl)) {
                setKey("cs3-votes/${transformUrl(pluginUrl)}", true)
                votesCache[pluginUrl] = votesCache[pluginUrl]?.plus(1) ?: 1
            }

            return getVotes(pluginUrl)
        }
    }

    private data class Result(
        val value: Int?
    )
}