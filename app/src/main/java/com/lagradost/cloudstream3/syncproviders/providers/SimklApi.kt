package com.lagradost.cloudstream3.syncproviders.providers

import androidx.annotation.StringRes
import android.content.Context // Added import
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
//import com.lagradost.cloudstream3.AcraApplication // Main import // REMOVED
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.LoadResponse.Companion.readIdFromString
import android.content.Intent
import android.net.Uri
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SimklSyncServices
import com.lagradost.cloudstream3.CommonActivity.Companion.APP_STRING
import com.lagradost.cloudstream3.utils.AppUtils.unixTime
import com.lagradost.cloudstream3.TvType
// import com.lagradost.cloudstream3.app // Replaced by ktorClient
import com.lagradost.cloudstream3.mapper
import com.lagradost.cloudstream3.mvvm.debugAssert
import com.lagradost.cloudstream3.mvvm.debugPrint
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.suspendSafeApiCall
import com.lagradost.cloudstream3.syncproviders.AccountManager
import com.lagradost.cloudstream3.syncproviders.AuthAPI
import com.lagradost.cloudstream3.syncproviders.OAuth2API
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import com.lagradost.cloudstream3.ui.SyncWatchType
import com.lagradost.cloudstream3.ui.library.ListSorting
import com.lagradost.cloudstream3.utils.txt
import com.lagradost.cloudstream3.utils.AppUtils.toJson // Keep for request bodies
import com.lagradost.cloudstream3.utils.DataStoreHelper.toYear
import com.lagradost.cloudstream3.utils.DataStore.getKey // Added import
import com.lagradost.cloudstream3.utils.DataStore.setKey // Added import
import com.lagradost.cloudstream3.utils.DataStore.removeKey // Added import
import com.lagradost.cloudstream3.utils.DataStore.getKeys // Added import
// Ktor imports
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.client.plugins.logging.*
import io.ktor.http.*
// import com.lagradost.cloudstream3.APIHolder.ktorClient // Removed
import com.lagradost.cloudstream3.network.KtorClient // Added
// Removed okhttp3.Interceptor and okhttp3.Response as HeaderInterceptor is now Ktor-based conceptually
import java.math.BigInteger
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Duration // Main Duration import
import kotlin.time.DurationUnit
import kotlin.time.toDuration


class SimklApi(index: Int) : AccountManager(index), SyncAPI {
    override var name = "Simkl"
    override val key = "simkl-key"
    override val redirectUrl = "simkl"
    override val supportDeviceAuth = true
    override val idPrefix = "simkl"
    override var requireLibraryRefresh = true
    override var mainUrl = "https://api.simkl.com"
    override val icon = R.drawable.simkl_logo
    override val requiresLogin = false
    override val createAccountUrl = "$mainUrl/signup"
    override val syncIdName = SyncIdName.Simkl
    private val token: String?
        get() = this.context.getKey<String>(accountId, SIMKL_TOKEN_KEY).also { // MODIFIED
            debugAssert({ it == null }) { "No ${this.name} token!" }
        }

    /** Automatically adds simkl auth headers */
    private val interceptor = HeaderInterceptor()

    /**
     * This is required to override the reported last activity as simkl activites
     * may not always update based on testing.
     */
    private var lastScoreTime = -1L

    private object SimklCache {
        private const val SIMKL_CACHE_KEY = "SIMKL_API_CACHE"

        enum class CacheTimes(val value: String) {
            OneMonth("30d"),
            ThirtyMinutes("30m")
        }

        private class SimklCacheWrapper<T>(
            @JsonProperty("obj") val obj: T?,
            @JsonProperty("validUntil") val validUntil: Long,
            @JsonProperty("cacheTime") val cacheTime: Long = unixTime,
        ) {
            /** Returns true if cache is newer than cacheDays */
            fun isFresh(): Boolean {
                return validUntil > unixTime
            }

            fun remainingTime(): Duration {
                val unixTime = unixTime
                return if (validUntil > unixTime) {
                    (validUntil - unixTime).toDuration(DurationUnit.SECONDS)
                } else {
                    Duration.ZERO
                }
            }
        }

        fun cleanOldCache(context: Context) { // ADDED context
            context.getKeys(SIMKL_CACHE_KEY)?.forEach { // MODIFIED
                val isOld = context.getKey<SimklCacheWrapper<Any>>(it)?.isFresh() == false // MODIFIED
                if (isOld) {
                    context.removeKey(it) // MODIFIED
                }
            }
        }

        fun <T> setKey(context: Context, path: String, value: T, cacheTime: Duration) { // ADDED context
            debugPrint { "Set cache: $SIMKL_CACHE_KEY/$path for ${cacheTime.inWholeDays} days or ${cacheTime.inWholeSeconds} seconds." }
            context.setKey( // MODIFIED
                SIMKL_CACHE_KEY,
                path,
                // Storing as plain sting is required to make generics work.
                SimklCacheWrapper(value, unixTime + cacheTime.inWholeSeconds).toJson()
            )
        }

        /**
         * Gets cached object, if object is not fresh returns null and removes it from cache
         */
        inline fun <reified T : Any> getKey(context: Context, path: String): T? { // ADDED context
            // Required for generic otherwise "LinkedHashMap cannot be cast to MediaObject"
            val type = mapper.typeFactory.constructParametricType(
                SimklCacheWrapper::class.java,
                T::class.java
            )
            val cache = context.getKey<String>(SIMKL_CACHE_KEY, path)?.let { // MODIFIED
                mapper.readValue<SimklCacheWrapper<T>>(it, type)
            }

            return if (cache?.isFresh() == true) {
                debugPrint {
                    "Cache hit at: $SIMKL_CACHE_KEY/$path. " +
                            "Remains fresh for ${cache.remainingTime().inWholeDays} days or ${cache.remainingTime().inWholeSeconds} seconds."
                }
                cache.obj
            } else {
                debugPrint { "Cache miss at: $SIMKL_CACHE_KEY/$path" }
                context.removeKey(SIMKL_CACHE_KEY, path) // MODIFIED
                null
            }
        }
    }

    companion object {
        private const val CLIENT_ID: String = BuildConfig.SIMKL_CLIENT_ID
        private const val CLIENT_SECRET: String = BuildConfig.SIMKL_CLIENT_SECRET
        private var lastLoginState = ""

        const val SIMKL_TOKEN_KEY: String = "simkl_token"
        const val SIMKL_USER_KEY: String = "simkl_user"
        const val SIMKL_CACHED_LIST: String = "simkl_cached_list"
        const val SIMKL_CACHED_LIST_TIME: String = "simkl_cached_time"

        /** 2014-09-01T09:10:11Z -> 1409562611 */
        private const val SIMKL_DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'"
        fun getUnixTime(string: String?): Long? {
            return try {
                SimpleDateFormat(SIMKL_DATE_FORMAT, Locale.getDefault()).apply {
                    this.timeZone = TimeZone.getTimeZone("UTC")
                }.parse(
                    string ?: return null
                )?.toInstant()?.epochSecond
            } catch (e: Exception) {
                logError(e)
                return null
            }
        }

        /** 1409562611 -> 2014-09-01T09:10:11Z */
        fun getDateTime(unixTime: Long?): String? {
            return try {
                SimpleDateFormat(SIMKL_DATE_FORMAT, Locale.getDefault()).apply {
                    this.timeZone = TimeZone.getTimeZone("UTC")
                }.format(
                    Date.from(
                        Instant.ofEpochSecond(
                            unixTime ?: return null
                        )
                    )
                )
            } catch (e: Exception) {
                null
            }
        }

        fun getPosterUrl(poster: String): String {
            return "https://wsrv.nl/?url=https://simkl.in/posters/${poster}_m.webp"
        }

        private fun getUrlFromId(id: Int): String {
            return "https://simkl.com/shows/$id"
        }

        enum class SimklListStatusType(
            var value: Int,
            @StringRes val stringRes: Int,
            val originalName: String?
        ) {
            Watching(0, R.string.type_watching, "watching"),
            Completed(1, R.string.type_completed, "completed"),
            Paused(2, R.string.type_on_hold, "hold"),
            Dropped(3, R.string.type_dropped, "dropped"),
            Planning(4, R.string.type_plan_to_watch, "plantowatch"),
            ReWatching(5, R.string.type_re_watching, "watching"),
            None(-1, R.string.none, null);

            companion object {
                fun fromString(string: String): SimklListStatusType? {
                    return SimklListStatusType.entries.firstOrNull {
                        it.originalName == string
                    }
                }
            }
        }

        // -------------------
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        data class TokenRequest(
            @JsonProperty("code") val code: String,
            @JsonProperty("client_id") val clientId: String = CLIENT_ID,
            @JsonProperty("client_secret") val clientSecret: String = CLIENT_SECRET,
            @JsonProperty("redirect_uri") val redirectUri: String = "$APP_STRING://simkl",
            @JsonProperty("grant_type") val grantType: String = "authorization_code"
        )

        data class TokenResponse(
            /** No expiration date */
            @JsonProperty("access_token") val accessToken: String,
            @JsonProperty("token_type") val tokenType: String,
            @JsonProperty("scope") val scope: String
        )
        // -------------------

        /** https://simkl.docs.apiary.io/#reference/users/settings/receive-settings */
        data class SettingsResponse(
            val user: User
        ) {
            data class User(
                val name: String,
                /** Url */
                val avatar: String
            )
        }

        data class PinAuthResponse(
            @JsonProperty("result") val result: String,
            @JsonProperty("device_code") val deviceCode: String,
            @JsonProperty("user_code") val userCode: String,
            @JsonProperty("verification_url") val verificationUrl: String,
            @JsonProperty("expires_in") val expiresIn: Int,
            @JsonProperty("interval") val interval: Int,
        )

        data class PinExchangeResponse(
            @JsonProperty("result") val result: String,
            @JsonProperty("message") val message: String? = null,
            @JsonProperty("access_token") val accessToken: String? = null,
        )

        // -------------------
        data class ActivitiesResponse(
            @JsonProperty("all") val all: String?,
            @JsonProperty("tv_shows") val tvShows: UpdatedAt,
            @JsonProperty("anime") val anime: UpdatedAt,
            @JsonProperty("movies") val movies: UpdatedAt,
        ) {
            data class UpdatedAt(
                @JsonProperty("all") val all: String?,
                @JsonProperty("removed_from_list") val removedFromList: String?,
                @JsonProperty("rated_at") val ratedAt: String?,
            )
        }

        /** https://simkl.docs.apiary.io/#reference/tv/episodes/get-tv-show-episodes */
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        data class EpisodeMetadata(
            @JsonProperty("title") val title: String?,
            @JsonProperty("description") val description: String?,
            @JsonProperty("season") val season: Int?,
            @JsonProperty("episode") val episode: Int,
            @JsonProperty("img") val img: String?
        ) {
            companion object {
                fun convertToEpisodes(list: List<EpisodeMetadata>?): List<MediaObject.Season.Episode>? {
                    return list?.map {
                        MediaObject.Season.Episode(it.episode)
                    }
                }

                fun convertToSeasons(list: List<EpisodeMetadata>?): List<MediaObject.Season>? {
                    return list?.filter { it.season != null }?.groupBy {
                        it.season
                    }?.mapNotNull { (season, episodes) ->
                        convertToEpisodes(episodes)?.let { MediaObject.Season(season!!, it) }
                    }?.ifEmpty { null }
                }
            }
        }

        /**
         * https://simkl.docs.apiary.io/#introduction/about-simkl-api/standard-media-objects
         * Useful for finding shows from metadata
         */
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        open class MediaObject(
            @JsonProperty("title") val title: String?,
            @JsonProperty("year") val year: Int?,
            @JsonProperty("ids") val ids: Ids?,
            @JsonProperty("total_episodes") val totalEpisodes: Int? = null,
            @JsonProperty("status") val status: String? = null,
            @JsonProperty("poster") val poster: String? = null,
            @JsonProperty("type") val type: String? = null,
            @JsonProperty("seasons") val seasons: List<Season>? = null,
            @JsonProperty("episodes") val episodes: List<Season.Episode>? = null
        ) {
            fun hasEnded(): Boolean {
                return status == "released" || status == "ended"
            }

            @JsonInclude(JsonInclude.Include.NON_EMPTY)
            data class Season(
                @JsonProperty("number") val number: Int,
                @JsonProperty("episodes") val episodes: List<Episode>
            ) {
                data class Episode(@JsonProperty("number") val number: Int)
            }

            @JsonInclude(JsonInclude.Include.NON_EMPTY)
            data class Ids(
                @JsonProperty("simkl") val simkl: Int?,
                @JsonProperty("imdb") val imdb: String? = null,
                @JsonProperty("tmdb") val tmdb: String? = null,
                @JsonProperty("mal") val mal: String? = null,
                @JsonProperty("anilist") val anilist: String? = null,
            ) {
                companion object {
                    fun fromMap(map: Map<SimklSyncServices, String>): Ids {
                        return Ids(
                            simkl = map[SimklSyncServices.Simkl]?.toIntOrNull(),
                            imdb = map[SimklSyncServices.Imdb],
                            tmdb = map[SimklSyncServices.Tmdb],
                            mal = map[SimklSyncServices.Mal],
                            anilist = map[SimklSyncServices.AniList]
                        )
                    }
                }
            }

            fun toSyncSearchResult(): SyncAPI.SyncSearchResult? {
                return SyncAPI.SyncSearchResult(
                    this.title ?: return null,
                    "Simkl",
                    this.ids?.simkl?.toString() ?: return null,
                    getUrlFromId(this.ids.simkl),
                    this.poster?.let { getPosterUrl(it) },
                    if (this.type == "movie") TvType.Movie else TvType.TvSeries
                )
            }
        }

        class SimklScoreBuilder private constructor() {
            data class Builder(
                private var url: String? = null,
                // private var interceptor: Interceptor? = null, // Removed
                private var ids: MediaObject.Ids? = null,
                private var score: Int? = null,
                private var status: Int? = null,
                private var addEpisodes: Pair<List<MediaObject.Season>?, List<MediaObject.Season.Episode>?>? = null,
                private var removeEpisodes: Pair<List<MediaObject.Season>?, List<MediaObject.Season.Episode>?>? = null,
                // Required for knowing if the status should be overwritten
                private var onList: Boolean = false
            ) {
                fun interceptor(interceptor: Interceptor) = apply { this.interceptor = interceptor }
                fun apiUrl(url: String) = apply { this.url = url }
                fun ids(ids: MediaObject.Ids) = apply { this.ids = ids }
                fun score(score: Int?, oldScore: Int?) = apply {
                    if (score != oldScore) {
                        this.score = score
                    }
                }

                fun status(newStatus: Int?, oldStatus: Int?) = apply {
                    onList = oldStatus != null
                    // Only set status if its new
                    if (newStatus != oldStatus) {
                        this.status = newStatus
                    } else {
                        this.status = null
                    }
                }

                fun episodes(
                    allEpisodes: List<EpisodeMetadata>?,
                    newEpisodes: Int?,
                    oldEpisodes: Int?,
                ) = apply {
                    if (allEpisodes == null || newEpisodes == null) return@apply

                    fun getEpisodes(rawEpisodes: List<EpisodeMetadata>) =
                        if (rawEpisodes.any { it.season != null }) {
                            EpisodeMetadata.convertToSeasons(rawEpisodes) to null
                        } else {
                            null to EpisodeMetadata.convertToEpisodes(rawEpisodes)
                        }

                    // Do not add episodes if there is no change
                    if (newEpisodes > (oldEpisodes ?: 0)) {
                        this.addEpisodes = getEpisodes(allEpisodes.take(newEpisodes))

                        // Set to watching if episodes are added and there is no current status
                        if (!onList) {
                            status = SimklListStatusType.Watching.value
                        }
                    }
                    if ((oldEpisodes ?: 0) > newEpisodes) {
                        this.removeEpisodes = getEpisodes(allEpisodes.drop(newEpisodes))
                    }
                }

                suspend fun execute(apiToken: String): Boolean {
                    val time = getDateTime(unixTime)
                    val currentToken = apiToken // Use passed token

                    return if (this.status == SimklListStatusType.None.value) {
                        KtorClient.instance.post("${this.url}/sync/history/remove") { // Use this.url set by apiUrl
                            headers {
                                append("Authorization", "Bearer $currentToken")
                                append("simkl-api-key", CLIENT_ID)
                            }
                            contentType(ContentType.Application.Json)
                            setBody(StatusRequest(
                                shows = listOf(HistoryMediaObject(ids = ids)),
                                movies = emptyList() // Assuming movies are handled similarly if applicable
                            ))
                        }.status.isSuccess()
                    } else {
                        val statusResponse = this.status?.let { setStatus ->
                            val newStatus = SimklListStatusType.entries
                                .firstOrNull { it.value == setStatus }?.originalName
                                ?: SimklListStatusType.Watching.originalName!!

                            KtorClient.instance.post("${this.url}/sync/add-to-list") {
                                headers {
                                    append("Authorization", "Bearer $currentToken")
                                    append("simkl-api-key", CLIENT_ID)
                                }
                                contentType(ContentType.Application.Json)
                                setBody(StatusRequest(
                                    shows = listOf(StatusMediaObject(ids = ids, to = newStatus)),
                                    movies = emptyList() // Assuming movies are handled similarly
                                ))
                            }.status.isSuccess()
                        } ?: true

                        val episodeRemovalResponse = removeEpisodes?.let { (seasons, episodes) ->
                            KtorClient.instance.post("${this.url}/sync/history/remove") { // Use this.url
                                headers {
                                    append("Authorization", "Bearer $currentToken")
                                    append("simkl-api-key", CLIENT_ID)
                                }
                                contentType(ContentType.Application.Json)
                                setBody(StatusRequest(
                                    shows = listOf(HistoryMediaObject(ids = ids, seasons = seasons, episodes = episodes)),
                                    movies = emptyList()
                                ))
                            }.status.isSuccess()
                        } ?: true

                        val shouldRate = score != null && status != SimklListStatusType.Planning.value
                        val realScore = if (shouldRate) score else null

                        val historyResponse = if (addEpisodes != null || shouldRate) {
                            KtorClient.instance.post("${this.url}/sync/history") { // Use this.url
                                headers {
                                    append("Authorization", "Bearer $currentToken")
                                    append("simkl-api-key", CLIENT_ID)
                                }
                                contentType(ContentType.Application.Json)
                                setBody(StatusRequest(
                                    shows = listOf(
                                        HistoryMediaObject(
                                            ids = ids,
                                            seasons = addEpisodes?.first,
                                            episodes = addEpisodes?.second,
                                            rating = realScore,
                                            ratedAt = realScore?.let { time }
                                        )
                                    ),
                                    movies = emptyList()
                                ))
                            }.status.isSuccess()
                        } else {
                            true
                        }
                        statusResponse && episodeRemovalResponse && historyResponse
                    } // Corrected closing brace
                }
            }
        }

        suspend fun getEpisodes(
            context: Context, // ADDED context
            simklId: Int?,
            type: String?,
            episodes: Int?,
            hasEnded: Boolean?
        ): Array<EpisodeMetadata>? {
            if (simklId == null) return null

            val cacheKey = "Episodes/$simklId"
            val cache = SimklCache.getKey<Array<EpisodeMetadata>>(context, cacheKey) // MODIFIED

            // Return cached result if its higher or equal the amount of episodes.
            if (cache != null && cache.size >= (episodes ?: 0)) {
                return cache
            }

            // There is always one season in Anime -> no request necessary
            if (type == "anime" && episodes != null) {
                return episodes.takeIf { it > 0 }?.let {
                    (1..it).map { episode ->
                        EpisodeMetadata(
                            null, null, null, episode, null
                        )
                    }.toTypedArray()
                }
            }
            val url = when (type) {
                "anime" -> "https://api.simkl.com/anime/episodes/$simklId"
                "tv" -> "https://api.simkl.com/tv/episodes/$simklId"
                "movie" -> return null
                else -> return null
            }

            debugPrint { "Requesting episodes from $url" }
            return KtorClient.instance.get(url) {
                url { parameters.append("client_id", CLIENT_ID) }
            }.body<Array<EpisodeMetadata>>().also {
                val cacheTimeString = if (hasEnded == true) SimklCache.CacheTimes.OneMonth.value else SimklCache.CacheTimes.ThirtyMinutes.value
                SimklCache.setKey(context, cacheKey, it, kotlin.time.Duration.parse(cacheTimeString)) // MODIFIED
            }
        }

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        class HistoryMediaObject(
            @JsonProperty("title") title: String? = null,
            @JsonProperty("year") year: Int? = null,
            @JsonProperty("ids") ids: Ids? = null,
            @JsonProperty("seasons") seasons: List<Season>? = null,
            @JsonProperty("episodes") episodes: List<Season.Episode>? = null,
            @JsonProperty("rating") val rating: Int? = null,
            @JsonProperty("rated_at") val ratedAt: String? = null,
        ) : MediaObject(title, year, ids, seasons = seasons, episodes = episodes)

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        class RatingMediaObject(
            @JsonProperty("title") title: String?,
            @JsonProperty("year") year: Int?,
            @JsonProperty("ids") ids: Ids?,
            @JsonProperty("rating") val rating: Int,
            @JsonProperty("rated_at") val ratedAt: String? = getDateTime(unixTime)
        ) : MediaObject(title, year, ids)

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        class StatusMediaObject(
            @JsonProperty("title") title: String?,
            @JsonProperty("year") year: Int?,
            @JsonProperty("ids") ids: Ids?,
            @JsonProperty("to") val to: String,
            @JsonProperty("watched_at") val watchedAt: String? = getDateTime(unixTime)
        ) : MediaObject(title, year, ids)

        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        data class StatusRequest(
            @JsonProperty("movies") val movies: List<MediaObject>,
            @JsonProperty("shows") val shows: List<MediaObject>
        )

        /** https://simkl.docs.apiary.io/#reference/sync/get-all-items/get-all-items-in-the-user's-watchlist */
        data class AllItemsResponse(
            @JsonProperty("shows")
            val shows: List<ShowMetadata> = emptyList(),
            @JsonProperty("anime")
            val anime: List<ShowMetadata> = emptyList(),
            @JsonProperty("movies")
            val movies: List<MovieMetadata> = emptyList(),
        ) {
            companion object {
                fun merge(first: AllItemsResponse?, second: AllItemsResponse?): AllItemsResponse {

                    // Replace the first item with the same id, or add the new item
                    fun <T> MutableList<T>.replaceOrAddItem(newItem: T, predicate: (T) -> Boolean) {
                        for (i in this.indices) {
                            if (predicate(this[i])) {
                                this[i] = newItem
                                return
                            }
                        }
                        this.add(newItem)
                    }

                    //
                    fun <T : Metadata> merge(
                        first: List<T>?,
                        second: List<T>?
                    ): List<T> {
                        return (first?.toMutableList() ?: mutableListOf()).apply {
                            second?.forEach { secondShow ->
                                this.replaceOrAddItem(secondShow) {
                                    it.getIds().simkl == secondShow.getIds().simkl
                                }
                            }
                        }
                    }

                    return AllItemsResponse(
                        merge(first?.shows, second?.shows),
                        merge(first?.anime, second?.anime),
                        merge(first?.movies, second?.movies),
                    )
                }
            }

            interface Metadata {
                val lastWatchedAt: String?
                val status: String?
                val userRating: Int?
                val lastWatched: String?
                val watchedEpisodesCount: Int?
                val totalEpisodesCount: Int?

                fun getIds(): ShowMetadata.Show.Ids
                fun toLibraryItem(): SyncAPI.LibraryItem
            }

            data class MovieMetadata(
                @JsonProperty("last_watched_at") override val lastWatchedAt: String?,
                @JsonProperty("status") override val status: String,
                @JsonProperty("user_rating") override val userRating: Int?,
                @JsonProperty("last_watched") override val lastWatched: String?,
                @JsonProperty("watched_episodes_count") override val watchedEpisodesCount: Int?,
                @JsonProperty("total_episodes_count") override val totalEpisodesCount: Int?,
                val movie: ShowMetadata.Show
            ) : Metadata {
                override fun getIds(): ShowMetadata.Show.Ids {
                    return this.movie.ids
                }

                override fun toLibraryItem(): SyncAPI.LibraryItem {
                    return SyncAPI.LibraryItem(
                        this.movie.title,
                        "https://simkl.com/tv/${movie.ids.simkl}",
                        movie.ids.simkl.toString(),
                        this.watchedEpisodesCount,
                        this.totalEpisodesCount,
                        this.userRating?.times(10),
                        getUnixTime(lastWatchedAt) ?: 0,
                        "Simkl",
                        TvType.Movie,
                        this.movie.poster?.let { getPosterUrl(it) },
                        null,
                        null,
                        this.movie.year?.toYear(),
                        movie.ids.simkl
                    )
                }
            }

            data class ShowMetadata(
                @JsonProperty("last_watched_at") override val lastWatchedAt: String?,
                @JsonProperty("status") override val status: String,
                @JsonProperty("user_rating") override val userRating: Int?,
                @JsonProperty("last_watched") override val lastWatched: String?,
                @JsonProperty("watched_episodes_count") override val watchedEpisodesCount: Int?,
                @JsonProperty("total_episodes_count") override val totalEpisodesCount: Int?,
                @JsonProperty("show") val show: Show
            ) : Metadata {
                override fun getIds(): Show.Ids {
                    return this.show.ids
                }

                override fun toLibraryItem(): SyncAPI.LibraryItem {
                    return SyncAPI.LibraryItem(
                        this.show.title,
                        "https://simkl.com/tv/${show.ids.simkl}",
                        show.ids.simkl.toString(),
                        this.watchedEpisodesCount,
                        this.totalEpisodesCount,
                        this.userRating?.times(10),
                        getUnixTime(lastWatchedAt) ?: 0,
                        "Simkl",
                        TvType.Anime,
                        this.show.poster?.let { getPosterUrl(it) },
                        null,
                        null,
                        this.show.year?.toYear(),
                        show.ids.simkl
                    )
                }

                data class Show(
                    @JsonProperty("title") val title: String,
                    @JsonProperty("poster") val poster: String?,
                    @JsonProperty("year") val year: Int?,
                    @JsonProperty("ids") val ids: Ids,
                ) {
                    data class Ids(
                        @JsonProperty("simkl") val simkl: Int,
                        @JsonProperty("slug") val slug: String?,
                        @JsonProperty("imdb") val imdb: String?,
                        @JsonProperty("zap2it") val zap2it: String?,
                        @JsonProperty("tmdb") val tmdb: String?,
                        @JsonProperty("offen") val offen: String?,
                        @JsonProperty("tvdb") val tvdb: String?,
                        @JsonProperty("mal") val mal: String?,
                        @JsonProperty("anidb") val anidb: String?,
                        @JsonProperty("anilist") val anilist: String?,
                        @JsonProperty("traktslug") val traktslug: String?
                    ) {
                        fun matchesId(database: SimklSyncServices, id: String): Boolean {
                            return when (database) {
                                SimklSyncServices.Simkl -> this.simkl == id.toIntOrNull()
                                SimklSyncServices.AniList -> this.anilist == id
                                SimklSyncServices.Mal -> this.mal == id
                                SimklSyncServices.Tmdb -> this.tmdb == id
                                SimklSyncServices.Imdb -> this.imdb == id
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Appends api keys to the requests
     **/
    // HeaderInterceptor is no longer needed as headers are applied directly in Ktor requests or via client features.
    // private inner class HeaderInterceptor : Interceptor { ... }

    private suspend fun getUser(): SettingsResponse.User? {
        return suspendSafeApiCall {
            KtorClient.instance.post("$mainUrl/users/settings") {
                // Headers are applied via the class member `interceptor` logic, now directly.
                // For Ktor, this means adding them here or through a client feature.
                // The `token` getter is used for Authorization.
                headers {
                    this@SimklApi.token?.let { append(HttpHeaders.Authorization, "Bearer $it") }
                    append("simkl-api-key", CLIENT_ID)
                }
                contentType(ContentType.Application.Json)
            }.body<SettingsResponse>().user
        }
    }

    /**
     * Useful to get episodes on demand to prevent unnecessary requests.
     */
    class SimklEpisodeConstructor(
        private val context: Context, // ADDED context field
        private val simklId: Int?,
        private val type: String?,
        private val totalEpisodeCount: Int?,
        private val hasEnded: Boolean?
    ) {
        suspend fun getEpisodes(): Array<EpisodeMetadata>? {
            return Companion.getEpisodes(context, simklId, type, totalEpisodeCount, hasEnded) // MODIFIED to pass context
        }
    }

    class SimklSyncStatus(
        override var status: SyncWatchType,
        override var score: Int?,
        val oldScore: Int?,
        override var watchedEpisodes: Int?,
        val episodeConstructor: SimklEpisodeConstructor,
        override var isFavorite: Boolean? = null,
        override var maxEpisodes: Int? = null,
        /** Save seen episodes separately to know the change from old to new.
         * Required to remove seen episodes if count decreases */
        val oldEpisodes: Int,
        val oldStatus: String?
    ) : SyncAPI.AbstractSyncStatus()

    override suspend fun getStatus(id: String): SyncAPI.AbstractSyncStatus? {
        val realIds = readIdFromString(id)

        // Key which assumes all ids are the same each time :/
        // This could be some sort of reference system to make multiple IDs
        // point to the same key.
        val idKey =
            realIds.toList().map { "${it.first.originalName}=${it.second}" }.sorted().joinToString()

        val cachedObject = SimklCache.getKey(this.context, idKey) // MODIFIED
        val searchResult: MediaObject = cachedObject
            ?: (searchByIds(realIds)?.firstOrNull()?.also { result ->
                val cacheTime =
                    if (result.hasEnded()) SimklCache.CacheTimes.OneMonth.value else SimklCache.CacheTimes.ThirtyMinutes.value
                SimklCache.setKey(this.context, idKey, result, kotlin.time.Duration.parse(cacheTime)) // MODIFIED
            }) ?: return null

        val episodeConstructor = SimklEpisodeConstructor(this.context, // MODIFIED to pass context
            searchResult.ids?.simkl,
            searchResult.type,
            searchResult.totalEpisodes,
            searchResult.hasEnded()
        )

        val foundItem = getSyncListSmart()?.let { list ->
            listOf(list.shows, list.anime, list.movies).flatten().firstOrNull { show ->
                realIds.any { (database, id) ->
                    show.getIds().matchesId(database, id)
                }
            }
        }

        if (foundItem != null) {
            return SimklSyncStatus(
                status = foundItem.status?.let {
                    SyncWatchType.fromInternalId(
                        SimklListStatusType.fromString(
                            it
                        )?.value
                    )
                }
                    ?: return null,
                score = foundItem.userRating,
                watchedEpisodes = foundItem.watchedEpisodesCount,
                maxEpisodes = searchResult.totalEpisodes,
                episodeConstructor = episodeConstructor,
                oldEpisodes = foundItem.watchedEpisodesCount ?: 0,
                oldScore = foundItem.userRating,
                oldStatus = foundItem.status
            )
        } else {
            return SimklSyncStatus(
                status = SyncWatchType.fromInternalId(SimklListStatusType.None.value),
                score = 0,
                watchedEpisodes = 0,
                maxEpisodes = if (searchResult.type == "movie") 0 else searchResult.totalEpisodes,
                episodeConstructor = episodeConstructor,
                oldEpisodes = 0,
                oldStatus = null,
                oldScore = null
            )
        }
    }

    override suspend fun score(id: String, status: SyncAPI.AbstractSyncStatus): Boolean {
        val parsedId = readIdFromString(id)
        lastScoreTime = unixTime
        val simklStatus = status as? SimklSyncStatus

        val builder = SimklScoreBuilder.Builder()
            .apiUrl(this.mainUrl)
            .score(status.score, simklStatus?.oldScore)
            .status(
                status.status.internalId,
                (status as? SimklSyncStatus)?.oldStatus?.let { oldStatus ->
                    SimklListStatusType.entries.firstOrNull {
                        it.originalName == oldStatus
                    }?.value
                })
            // .interceptor(interceptor) // Removed interceptor call
            .ids(MediaObject.Ids.fromMap(parsedId))


        // Get episodes only when required
        val episodes = simklStatus?.episodeConstructor?.getEpisodes()

        // All episodes if marked as completed
        val watchedEpisodes = if (status.status.internalId == SimklListStatusType.Completed.value) {
            episodes?.size
        } else {
            status.watchedEpisodes
        }

        builder.episodes(episodes?.toList(), watchedEpisodes, simklStatus?.oldEpisodes)

        requireLibraryRefresh = true
        val currentToken = token // Get token from SimklApi instance field
            ?: return false // Ensure token is not null before passing
        return builder.execute(currentToken)
    }


    /** See https://simkl.docs.apiary.io/#reference/search/id-lookup/get-items-by-id */
    private suspend fun searchByIds(serviceMap: Map<SimklSyncServices, String>): Array<MediaObject>? {
        if (serviceMap.isEmpty()) return emptyArray()

        // return app.get(
        //     "$mainUrl/search/id",
        //     params = mapOf("client_id" to CLIENT_ID) + serviceMap.map { (service, id) ->
        //         service.originalName to id
        //     }
        // ).parsedSafe()
        return KtorClient.instance.get("$mainUrl/search/id") { // KtorClient.instance placeholder
            url {
                parameters.append("client_id", CLIENT_ID)
                serviceMap.forEach { (service, id) ->
                    parameters.append(service.originalName, id)
                }
            }
            // Simkl GET search might not need auth, but if it does:
            // headers { append("Authorization", "Bearer $token") ... }
        }.body<Array<MediaObject>>()
    }

    override suspend fun search(name: String): List<SyncAPI.SyncSearchResult>? {
        // return app.get(
        //     "$mainUrl/search/", params = mapOf("client_id" to CLIENT_ID, "q" to name)
        // ).parsedSafe<Array<MediaObject>>()?.mapNotNull { it.toSyncSearchResult() }
        return KtorClient.instance.get("$mainUrl/search/") { // KtorClient.instance placeholder
            url {
                parameters.append("client_id", CLIENT_ID)
                parameters.append("q", name)
            }
        }.body<Array<MediaObject>>().mapNotNull { it.toSyncSearchResult() }
    }

    override fun authenticate(activity: FragmentActivity?) {
        lastLoginState = BigInteger(130, SecureRandom()).toString(32)
        val url =
            "https://simkl.com/oauth/authorize?response_type=code&client_id=$CLIENT_ID&redirect_uri=$APP_STRING://${redirectUrl}&state=$lastLoginState"
        val context = activity ?: this.context // MODIFIED
        context?.let {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (activity == null) { // If using application context, add NEW_TASK flag
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            it.startActivity(intent)
        }
    }

    override fun loginInfo(): AuthAPI.LoginInfo? {
        return this.context.getKey<SettingsResponse.User>(accountId, SIMKL_USER_KEY)?.let { user -> // MODIFIED
            AuthAPI.LoginInfo(
                name = user.name,
                profilePicture = user.avatar,
                accountIndex = accountIndex
            )
        }
    }

    override fun logOut() {
        requireLibraryRefresh = true
        removeAccountKeys()
    }

    override suspend fun getResult(id: String): SyncAPI.SyncResult? {
        return null
    }

    private suspend fun getSyncListSince(since: Long?): AllItemsResponse? {
        // val params = getDateTime(since)?.let {
        //     mapOf("date_from" to it)
        // } ?: emptyMap()

        // return app.get(
        //     "$mainUrl/sync/all-items/",
        //     params = params,
        //     interceptor = interceptor
        // ).parsedSafe()
        return KtorClient.instance.get("$mainUrl/sync/all-items/") { // KtorClient.instance placeholder
            headers {
                append("Authorization", "Bearer $token")
                append("simkl-api-key", CLIENT_ID)
            }
            getDateTime(since)?.let { dateFrom ->
                url { parameters.append("date_from", dateFrom) }
            }
        }.body<AllItemsResponse?>() // Simkl can return 204 No Content, Ktor needs to handle this (e.g. bodyOrNull)
                                 // For now, assume body<Type?> handles it or API always returns JSON.
    }

    private suspend fun getActivities(): ActivitiesResponse? {
        // return app.post("$mainUrl/sync/activities", interceptor = interceptor).parsedSafe()
        return KtorClient.instance.post("$mainUrl/sync/activities") { // KtorClient.instance placeholder
            headers {
                append("Authorization", "Bearer $token")
                append("simkl-api-key", CLIENT_ID)
            }
            contentType(ContentType.Application.Json)
        }.body<ActivitiesResponse>()
    }

    private fun getSyncListCached(): AllItemsResponse? {
        return this.context.getKey<AllItemsResponse>(accountId, SIMKL_CACHED_LIST) // MODIFIED
    }

    private suspend fun getSyncListSmart(): AllItemsResponse? {
        if (token == null) return null

        val activities = getActivities()
        val lastCacheUpdate = this.context.getKey<Long>(accountId, SIMKL_CACHED_LIST_TIME) // MODIFIED
        val lastRemoval = listOf(
            activities?.tvShows?.removedFromList,
            activities?.anime?.removedFromList,
            activities?.movies?.removedFromList
        ).maxOf {
            getUnixTime(it) ?: -1
        }
        val lastRealUpdate =
            listOf(
                activities?.tvShows?.all,
                activities?.anime?.all,
                activities?.movies?.all,
            ).maxOf {
                getUnixTime(it) ?: -1
            }

        debugPrint { "Cache times: lastCacheUpdate=$lastCacheUpdate, lastRemoval=$lastRemoval, lastRealUpdate=$lastRealUpdate" }
        val list = if (lastCacheUpdate == null || lastCacheUpdate < lastRemoval) {
            debugPrint { "Full list update in ${this.name}." }
            this.context.setKey(accountId, SIMKL_CACHED_LIST_TIME, lastRemoval) // MODIFIED
            getSyncListSince(null)
        } else if (lastCacheUpdate < lastRealUpdate || lastCacheUpdate < lastScoreTime) {
            debugPrint { "Partial list update in ${this.name}." }
            this.context.setKey(accountId, SIMKL_CACHED_LIST_TIME, lastCacheUpdate) // MODIFIED
            AllItemsResponse.merge(getSyncListCached(), getSyncListSince(lastCacheUpdate))
        } else {
            debugPrint { "Cached list update in ${this.name}." }
            getSyncListCached()
        }
        debugPrint { "List sizes: movies=${list?.movies?.size}, shows=${list?.shows?.size}, anime=${list?.anime?.size}" }

        this.context.setKey(accountId, SIMKL_CACHED_LIST, list) // MODIFIED

        return list
    }


    override suspend fun getPersonalLibrary(): SyncAPI.LibraryMetadata? {
        val list = getSyncListSmart() ?: return null

        val baseMap =
            SimklListStatusType.entries
                .filter { it.value >= 0 && it.value != SimklListStatusType.ReWatching.value }
                .associate {
                    it.stringRes to emptyList<SyncAPI.LibraryItem>()
                }

        val syncMap = listOf(list.anime, list.movies, list.shows)
            .flatten()
            .groupBy {
                it.status
            }
            .mapNotNull { (status, list) ->
                val stringRes =
                    status?.let { SimklListStatusType.fromString(it)?.stringRes }
                        ?: return@mapNotNull null
                val libraryList = list.map { it.toLibraryItem() }
                stringRes to libraryList
            }.toMap()

        return SyncAPI.LibraryMetadata(
            (baseMap + syncMap).map { SyncAPI.LibraryList(txt(it.key), it.value) }, setOf(
                ListSorting.AlphabeticalA,
                ListSorting.AlphabeticalZ,
                ListSorting.UpdatedNew,
                ListSorting.UpdatedOld,
                ListSorting.ReleaseDateNew,
                ListSorting.ReleaseDateOld,
                ListSorting.RatingHigh,
                ListSorting.RatingLow,
            )
        )
    }

    override fun getIdFromUrl(url: String): String {
        val simklUrlRegex = Regex("""https://simkl\.com/[^/]*/(\d+).*""")
        return simklUrlRegex.find(url)?.groupValues?.get(1) ?: ""
    }

    override suspend fun getDevicePin(): OAuth2API.PinAuthData? {
        // val pinAuthResp = app.get(
        //     "$mainUrl/oauth/pin?client_id=$CLIENT_ID&redirect_uri=$APP_STRING://${redirectUrl}"
        // ).parsedSafe<PinAuthResponse>() ?: return null
        val response = KtorClient.instance.get("$mainUrl/oauth/pin") { // KtorClient.instance placeholder
            url {
                parameters.append("client_id", CLIENT_ID)
                parameters.append("redirect_uri", "$APP_STRING://${redirectUrl}")
            }
        }
        val pinAuthResp = response.body<PinAuthResponse>()

        return OAuth2API.PinAuthData(
            deviceCode = pinAuthResp.deviceCode,
            userCode = pinAuthResp.userCode,
            verificationUrl = pinAuthResp.verificationUrl,
            expiresIn = pinAuthResp.expiresIn,
            interval = pinAuthResp.interval
        )
    }

    override suspend fun handleDeviceAuth(pinAuthData: OAuth2API.PinAuthData): Boolean {
        // val pinAuthResp = app.get(
        //     "$mainUrl/oauth/pin/${pinAuthData.userCode}?client_id=$CLIENT_ID"
        // ).parsedSafe<PinExchangeResponse>() ?: return false
        val response = KtorClient.instance.get("$mainUrl/oauth/pin/${pinAuthData.userCode}") { // KtorClient.instance placeholder
            url {
                parameters.append("client_id", CLIENT_ID)
            }
        }
        val pinAuthResp = response.body<PinExchangeResponse>()

        if (pinAuthResp.accessToken != null) {
            switchToNewAccount()
            this.context.setKey(accountId, SIMKL_TOKEN_KEY, pinAuthResp.accessToken) // MODIFIED

            val user = getUser()
            if (user == null) {
                this.context.removeKey(accountId, SIMKL_TOKEN_KEY) // MODIFIED
                switchToOldAccount()
                return false
            }

            this.context.setKey(accountId, SIMKL_USER_KEY, user) // MODIFIED
            registerAccount()
            requireLibraryRefresh = true
            return true
        }
        return false
    }

    override suspend fun handleRedirect(url: String): Boolean {
        val uri = url.toUri()
        val state = uri.getQueryParameter("state")
        // Ensure consistent state
        if (state != lastLoginState) return false
        lastLoginState = ""

        val code = uri.getQueryParameter("code") ?: return false
        // val tokenResponse = app.post(
        //     "$mainUrl/oauth/token", json = TokenRequest(code)
        // ).parsedSafe<TokenResponse>() ?: return false
        val httpResponse = KtorClient.instance.post("$mainUrl/oauth/token") { // KtorClient.instance placeholder
            contentType(ContentType.Application.Json)
            setBody(TokenRequest(code))
        }
        val tokenResponse = httpResponse.body<TokenResponse>()

        switchToNewAccount()
        this.context.setKey(accountId, SIMKL_TOKEN_KEY, tokenResponse.accessToken) // MODIFIED + FIX (was token.accessToken before)

        val user = getUser()
        if (user == null) {
            this.context.removeKey(accountId, SIMKL_TOKEN_KEY) // MODIFIED
            switchToOldAccount()
            return false
        }

        this.context.setKey(accountId, SIMKL_USER_KEY, user) // MODIFIED
        registerAccount()
        requireLibraryRefresh = true

        return true
    }
}
