package com.lagradost.cloudstream3.syncproviders.providers

import android.util.Log
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.AcraApplication.Companion.getKey
import com.lagradost.cloudstream3.AcraApplication.Companion.removeKey
import com.lagradost.cloudstream3.AcraApplication.Companion.setKey
import com.lagradost.cloudstream3.ErrorLoadingException
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType
// Removed: import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.subtitles.AbstractSubApi
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities
// import com.lagradost.cloudstream3.APIHolder.ktorClient // Removed
import com.lagradost.cloudstream3.network.KtorClient // Added
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.client.plugins.logging.*
import io.ktor.http.*
import com.lagradost.cloudstream3.utils.AppUtils.unixTimeMs // Added for unixTimeMs
import com.lagradost.cloudstream3.syncproviders.AuthAPI
import com.lagradost.cloudstream3.syncproviders.InAppAuthAPI
import com.lagradost.cloudstream3.syncproviders.InAppAuthAPIManager
import com.lagradost.cloudstream3.utils.AppUtils // Keep for tryParseJson
import androidx.fragment.app.FragmentActivity // Added import

// okhttp3.Interceptor and okhttp3.Response are no longer needed if not using OkHttp specific interceptors directly with Ktor
// import okhttp3.Interceptor
// import okhttp3.Response

class OpenSubtitlesApi(index: Int) : InAppAuthAPIManager(index), AbstractSubApi {
    override val idPrefix = "opensubtitles"
    override val name = "OpenSubtitles"
    override val icon = R.drawable.open_subtitles_icon
    override val requiresPassword = true
    override val requiresUsername = true
    override val createAccountUrl = "https://www.opensubtitles.com/en/users/sign_up"

    companion object {
        const val OPEN_SUBTITLES_USER_KEY: String = "open_subtitles_user" // user data like profile
        const val API_KEY = "uyBLgFD17MgrYmA0gSXoKllMJBelOYj2"
        const val HOST = "https://api.opensubtitles.com/api/v1"
        const val TAG = "OPENSUBS"
        const val COOLDOWN_DURATION: Long = 1000L * 30L // CoolDown if 429 error code in ms
        var currentCoolDown: Long = 0L // Consider making this thread-safe if accessed concurrently
        var currentSession: SubtitleOAuthEntity? = null
    }

    // Ktor specific headers can be added per-request or via a client feature
    private fun applyOpenSubtitleHeaders(requestBuilder: io.ktor.client.request.HttpRequestBuilder) {
        requestBuilder.headers {
            append("User-Agent", "Cloudstream3 v0.2") // Ktor typically uses "User-Agent"
            append("Api-Key", API_KEY)
        }
    }

    private fun canDoRequest(): Boolean {
        return unixTimeMs > currentCoolDown // unixTimeMs needs to be defined or imported
    }

    private fun throwIfCantDoRequest() {
        if (!canDoRequest()) {
            throw ErrorLoadingException("Too many requests wait for ${(currentCoolDown - unixTimeMs) / 1000L}s")
        }
    }

    private fun throwGotTooManyRequests() {
        currentCoolDown = unixTimeMs + COOLDOWN_DURATION // unixTimeMs needs to be defined or imported
        throw ErrorLoadingException("Too many requests")
    }

    private fun getAuthKey(): SubtitleOAuthEntity? {
        return getKey<SubtitleOAuthEntity>(accountId, OPEN_SUBTITLES_USER_KEY) // Added type argument
    }

    private fun setAuthKey(data: SubtitleOAuthEntity?) {
        if (data == null) removeKey(accountId, OPEN_SUBTITLES_USER_KEY) // Direct call
        currentSession = data
        setKey(accountId, OPEN_SUBTITLES_USER_KEY, data) // Direct call
    }

    override fun loginInfo(): AuthAPI.LoginInfo? {
        getAuthKey()?.let { user ->
            return AuthAPI.LoginInfo(
                profilePicture = null,
                name = user.user,
                accountIndex = accountIndex
            )
        }
        return null
    }

    override fun getLatestLoginData(): InAppAuthAPI.LoginData? {
        val current = getAuthKey() ?: return null
        return InAppAuthAPI.LoginData(username = current.user, current.pass)
    }

    /*
        Authorize app to connect to API, using username/password.
        Required to run at startup.
        Returns OAuth entity with valid access token.
    */
    override suspend fun initialize() {
        currentSession = getAuthKey() ?: return // just in case the following fails
        initLogin(currentSession?.user ?: return, currentSession?.pass ?: return)
    }

    override fun logOut() {
        setAuthKey(null)
        removeAccountKeys()
        currentSession = getAuthKey()
    }

    // OpenSubtitlesApi uses InAppAuthAPI for login (specifically, its `login` method) and
    // does not use the OAuth2 `authenticate` flow, so this method is intentionally
    // left empty to prevent the base class's NotImplementedError.
    override fun authenticate(activity: FragmentActivity) {
        //intentionally empty
    }

    private suspend fun initLogin(username: String, password: String): Boolean {
        val response = KtorClient.instance.post("$HOST/login") {
            applyOpenSubtitleHeaders(this)
            contentType(ContentType.Application.Json)
            setBody(mapOf(
                "username" to username,
                "password" to password
            ))
        }

        if (response.status == HttpStatusCode.OK) {
            val responseText = response.bodyAsText()
            AppUtils.tryParseJson<OAuthToken>(responseText)?.let { token ->
                setAuthKey(
                    SubtitleOAuthEntity(
                        user = username,
                        pass = password,
                        accessToken = token.token ?: return false
                    )
                )
                return true
            }
        }
        return false
    }

    override suspend fun login(data: InAppAuthAPI.LoginData): Boolean {
        val username = data.username ?: throw ErrorLoadingException("Requires Username")
        val password = data.password ?: throw ErrorLoadingException("Requires Password")
        switchToNewAccount()
        try {
            if (initLogin(username, password)) {
                registerAccount()
                return true
            }
        } catch (e: Exception) {
            logError(e)
            switchToOldAccount()
        }
        switchToOldAccount()
        return false
    }

    /**
     * Some languages do not use the normal country codes on OpenSubtitles
     * */
    private val languageExceptions = mapOf<String, String>(
//        "pt" to "pt-PT",
//        "pt" to "pt-BR"
    )

    private fun fixLanguage(language: String?): String? {
        return languageExceptions[language] ?: language
    }

    // O(n) but good enough, BiMap did not want to work properly
    private fun fixLanguageReverse(language: String?): String? {
        return languageExceptions.entries.firstOrNull { it.value == language }?.key ?: language
    }

    /**
     * Fetch subtitles using token authenticated on previous method (see authorize).
     * Returns list of Subtitles which user can select to download (see load).
     * */
    override suspend fun search(query: AbstractSubtitleEntities.SubtitleSearch): List<AbstractSubtitleEntities.SubtitleEntity>? {
        throwIfCantDoRequest()
        val fixedLang = fixLanguage(query.lang)

        val imdbId = query.imdbId?.replace("tt", "")?.toInt() ?: 0
        val queryText = query.query
        val epNum = query.epNumber ?: 0
        val seasonNum = query.seasonNumber ?: 0
        val yearNum = query.year ?: 0
        val epQuery = if (epNum > 0) "&episode_number=$epNum" else ""
        val seasonQuery = if (seasonNum > 0) "&season_number=$seasonNum" else ""
        val yearQuery = if (yearNum > 0) "&year=$yearNum" else ""

        val searchQueryUrl = when (imdbId > 0) {
            true -> "$HOST/subtitles?imdb_id=$imdbId&languages=$fixedLang$yearQuery$epQuery$seasonQuery"
            false -> "$HOST/subtitles?query=$queryText&languages=$fixedLang$yearQuery$epQuery$seasonQuery"
        }

        val response = KtorClient.instance.get(searchQueryUrl) {
            applyOpenSubtitleHeaders(this)
            contentType(ContentType.Application.Json) // Usually not needed for GET, but doesn't hurt
        }

        Log.i(TAG, "Search Req => ${response.status} ${response.bodyAsText()}") // Log status and body
        if (response.status != HttpStatusCode.OK) {
            if (response.status == HttpStatusCode.TooManyRequests) { // 429
                throwGotTooManyRequests()
            }
            return null
        }
        val responseText = response.bodyAsText()
        val results = mutableListOf<AbstractSubtitleEntities.SubtitleEntity>()

        AppUtils.tryParseJson<Results>(responseText)?.let {
            it.data?.forEach { item ->
                val attr = item.attributes ?: return@forEach
                val featureDetails = attr.featDetails
                //Use filename as name, if its valid
                val filename = attr.files?.firstNotNullOfOrNull { subfile ->
                    subfile.fileName
                }
                //Use any valid name/title in hierarchy
                val name = filename ?: featureDetails?.movieName ?: featureDetails?.title
                ?: featureDetails?.parentTitle ?: attr.release ?: query.query
                val lang = fixLanguageReverse(attr.language) ?: ""
                val resEpNum = featureDetails?.episodeNumber ?: query.epNumber
                val resSeasonNum = featureDetails?.seasonNumber ?: query.seasonNumber
                val year = featureDetails?.year ?: query.year
                val type = if ((resSeasonNum ?: 0) > 0) TvType.TvSeries else TvType.Movie
                val isHearingImpaired = attr.hearingImpaired ?: false
                //Log.i(TAG, "Result id/name => ${item.id} / $name")
                item.attributes?.files?.forEach { file ->
                    val resultData = file.fileId?.toString() ?: ""
                    //Log.i(TAG, "Result file => ${file.fileId} / ${file.fileName}")
                    results.add(
                        AbstractSubtitleEntities.SubtitleEntity(
                            idPrefix = this.idPrefix,
                            name = name,
                            lang = lang,
                            data = resultData,
                            type = type,
                            source = this.name,
                            epNumber = resEpNum,
                            seasonNumber = resSeasonNum,
                            year = year,
                            isHearingImpaired = isHearingImpaired
                        )
                    )
                }
            }
        }
        return results
    }

    /*
        Process data returned from search.
        Returns string url for the subtitle file.
    */
    override suspend fun load(data: AbstractSubtitleEntities.SubtitleEntity): String? {
        throwIfCantDoRequest()
        val accessToken = currentSession?.accessToken ?: throw ErrorLoadingException("No access token active in current session")

        val response = KtorClient.instance.post("$HOST/download") {
            applyOpenSubtitleHeaders(this)
            headers {
                append("Authorization", "Bearer $accessToken")
                // append("Accept", "*/*") // Ktor might handle Accept headers based on .body<Type>()
            }
            contentType(ContentType.Application.Json)
            setBody(mapOf("file_id" to data.data.toIntOrNull())) // file_id is likely an Int
        }

        Log.i(TAG, "Request result  => (${response.status}) ${response.bodyAsText()}")
        if (response.status == HttpStatusCode.OK) {
            val responseText = response.bodyAsText()
            AppUtils.tryParseJson<ResultDownloadLink>(responseText)?.let {
                val link = it.link ?: ""
                Log.i(TAG, "Request load link => $link")
                return link
            }
        } else {
            if (response.status == HttpStatusCode.TooManyRequests) { // 429
                throwGotTooManyRequests()
            }
        }
        return null
    }


    data class SubtitleOAuthEntity(
        var user: String,
        var pass: String,
        var accessToken: String,
    )

    data class OAuthToken(
        @JsonProperty("token") var token: String? = null,
        @JsonProperty("status") var status: Int? = null
    )

    data class Results(
        @JsonProperty("data") var data: List<ResultData>? = listOf()
    )

    data class ResultData(
        @JsonProperty("id") var id: String? = null,
        @JsonProperty("type") var type: String? = null,
        @JsonProperty("attributes") var attributes: ResultAttributes? = ResultAttributes()
    )

    data class ResultAttributes(
        @JsonProperty("subtitle_id") var subtitleId: String? = null,
        @JsonProperty("language") var language: String? = null,
        @JsonProperty("release") var release: String? = null,
        @JsonProperty("url") var url: String? = null,
        @JsonProperty("files") var files: List<ResultFiles>? = listOf(),
        @JsonProperty("feature_details") var featDetails: ResultFeatureDetails? = ResultFeatureDetails(),
        @JsonProperty("hearing_impaired") var hearingImpaired: Boolean? = null,
    )

    data class ResultFiles(
        @JsonProperty("file_id") var fileId: Int? = null,
        @JsonProperty("file_name") var fileName: String? = null
    )

    data class ResultDownloadLink(
        @JsonProperty("link") var link: String? = null,
        @JsonProperty("file_name") var fileName: String? = null,
        @JsonProperty("requests") var requests: Int? = null,
        @JsonProperty("remaining") var remaining: Int? = null,
        @JsonProperty("message") var message: String? = null,
        @JsonProperty("reset_time") var resetTime: String? = null,
        @JsonProperty("reset_time_utc") var resetTimeUtc: String? = null
    )

    data class ResultFeatureDetails(
        @JsonProperty("year") var year: Int? = null,
        @JsonProperty("title") var title: String? = null,
        @JsonProperty("movie_name") var movieName: String? = null,
        @JsonProperty("imdb_id") var imdbId: Int? = null,
        @JsonProperty("tmdb_id") var tmdbId: Int? = null,
        @JsonProperty("season_number") var seasonNumber: Int? = null,
        @JsonProperty("episode_number") var episodeNumber: Int? = null,
        @JsonProperty("parent_imdb_id") var parentImdbId: Int? = null,
        @JsonProperty("parent_title") var parentTitle: String? = null,
        @JsonProperty("parent_tmdb_id") var parentTmdbId: Int? = null,
        @JsonProperty("parent_feature_id") var parentFeatureId: Int? = null
    )
}
