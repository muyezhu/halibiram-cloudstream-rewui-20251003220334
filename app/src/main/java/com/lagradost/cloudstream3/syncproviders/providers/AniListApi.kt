package com.lagradost.cloudstream3.syncproviders.providers

import androidx.annotation.StringRes
import androidx.fragment.app.FragmentActivity
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.*
import android.content.Context // Added import
import android.content.Intent // Added for openBrowser
import android.net.Uri // Added for openBrowser
// import com.lagradost.cloudstream3.AcraApplication // Removed import
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.suspendSafeApiCall
import com.lagradost.cloudstream3.syncproviders.AccountManager
import com.lagradost.cloudstream3.syncproviders.AuthAPI
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import com.lagradost.cloudstream3.ui.SyncWatchType
import com.lagradost.cloudstream3.ui.library.ListSorting
import com.lagradost.cloudstream3.utils.txt
// Remove AppUtils.toJson if Ktor's content negotiation handles serialization
// import com.lagradost.cloudstream3.utils.AppUtils.toJson 
import com.lagradost.cloudstream3.utils.AppUtils.parseJson // Keep for non-network parsing if any, though Ktor can often replace this too
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson // Keep for non-network parsing if any
// Ktor imports
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.client.plugins.logging.*
import io.ktor.http.*
// import com.lagradost.cloudstream3.APIHolder.ktorClient // Assuming ktorClient is here
import com.lagradost.cloudstream3.network.KtorClient // Added
import com.lagradost.cloudstream3.utils.Coroutines.ioSafe
import com.lagradost.cloudstream3.utils.DataStore.toKotlinObject
import com.lagradost.cloudstream3.utils.DataStore.getKey // Added import
import com.lagradost.cloudstream3.utils.DataStore.setKey // Added import
import com.lagradost.cloudstream3.utils.DataStoreHelper.toYear
import com.lagradost.cloudstream3.CommonActivity.Companion.APP_STRING // Added import
import com.lagradost.cloudstream3.utils.AppUtils.unixTime // Added import
import com.lagradost.cloudstream3.ErrorLoadingException // Added import
import com.lagradost.cloudstream3.syncproviders.SyncAPI.SyncResult.Companion.NextAiring // Added import
import com.lagradost.cloudstream3.ActorData // Added import
import com.lagradost.cloudstream3.Actor // Added import
import com.lagradost.cloudstream3.ActorRole // Added import
import java.net.URL
import java.net.URLDecoder // Added for splitQuery
import java.net.URLEncoder
import java.util.LinkedHashMap // Added for splitQuery
import java.util.Locale

class AniListApi(index: Int) : AccountManager(index), SyncAPI {
    override var name = "AniList"
    override val key = "6871"
    override val redirectUrl = "anilistlogin"
    override val idPrefix = "anilist"
    override var requireLibraryRefresh = true
    override val supportDeviceAuth = false
    override var mainUrl = "https://anilist.co"
    override val icon = R.drawable.ic_anilist_icon
    override val requiresLogin = false
    override val createAccountUrl = "$mainUrl/signup"
    override val syncIdName = SyncIdName.Anilist

    override fun loginInfo(): AuthAPI.LoginInfo? {
        // context.getUser(true)?.
        this.context.getKey<AniListUser>(accountId, ANILIST_USER_KEY)?.let { user -> // AcraApplication.getKey is fine if specific members aren't imported
            return AuthAPI.LoginInfo(
                profilePicture = user.picture, // Assuming AniListUser has 'picture'
                name = user.name, // Assuming AniListUser has 'name'
                accountIndex = accountIndex
            )
        }
        return null
    }

    override fun logOut() {
        requireLibraryRefresh = true
        removeAccountKeys()
    }

    override fun authenticate(activity: FragmentActivity?) {
        val request = "https://anilist.co/api/v2/oauth/authorize?client_id=$key&response_type=token"
        val context = activity ?: this.context // Use this.context
        context?.let {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(request))
            if (activity == null) { // If using application context, add NEW_TASK flag
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            it.startActivity(intent)
        }
    }

    // Copied from AppContextUtils.kt as it's no longer available
    private fun splitQuery(url: URL): Map<String, String> {
        val queryPairs: MutableMap<String, String> = LinkedHashMap()
        val query: String = url.query ?: return queryPairs
        val pairs = query.split("&").toTypedArray()
        for (pair in pairs) {
            val idx = pair.indexOf("=")
            if (idx > 0 && idx < pair.length - 1) {
                queryPairs[URLDecoder.decode(pair.substring(0, idx), "UTF-8")] =
                    URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            }
        }
        return queryPairs
    }

    override suspend fun handleRedirect(url: String): Boolean {
        val sanitizer =
            splitQuery(URL(url.replace(redirectUrl, "https").replace("/#", "?"))) // FIX ERROR
        val token = sanitizer["access_token"]!!
        val expiresIn = sanitizer["expires_in"]!!

        val endTime = unixTime + expiresIn.toLong()

        switchToNewAccount()
        this.context.setKey(accountId, ANILIST_UNIXTIME_KEY, endTime)
        this.context.setKey(accountId, ANILIST_TOKEN_KEY, token)
        val user = getUser()
        requireLibraryRefresh = true
        return user != null
    }

    override fun getIdFromUrl(url: String): String {
        return url.removePrefix("$mainUrl/anime/").removeSuffix("/")
    }

    private fun getUrlFromId(id: Int): String {
        return "$mainUrl/anime/$id"
    }

    override suspend fun search(name: String): List<SyncAPI.SyncSearchResult>? {
        val data = searchShows(name) ?: return null
        return data.data?.page?.media?.mapNotNull { mediaItem -> // Changed to mapNotNull
            SyncAPI.SyncSearchResult(
                mediaItem.title?.romaji ?: return@mapNotNull null, // Safe call for title
                this.name,
                mediaItem.id.toString(), // Assuming id is non-null
                getUrlFromId(mediaItem.id), // Assuming id is non-null
                mediaItem.bannerImage
            )
        }
    }

    override suspend fun getResult(id: String): SyncAPI.SyncResult? { // Return type changed to nullable
        val internalId = (Regex("anilist\\.co/anime/(\\d*)").find(id)?.groupValues?.getOrNull(1)
            ?: id).toIntOrNull() ?: throw ErrorLoadingException("Invalid internalId")
        val season = getSeason(internalId).data?.media ?: return null // Safe call and return null if media is null

        return SyncAPI.SyncResult(
            id = season.id?.toString() ?: return null, // season.id can be null
            nextAiring = season.nextAiringEpisode?.let {
                NextAiring(
                    it.episode ?: return@let null,
                    (it.timeUntilAiring ?: return@let null) + unixTime
                )
            },
            title = season.title?.userPreferred,
            synonyms = season.synonyms,
            isAdult = season.isAdult,
            totalEpisodes = season.episodes,
            synopsis = season.description,
            actors = season.characters?.edges?.mapNotNull { edge ->
                val node = edge?.node ?: return@mapNotNull null // edge can be null
                ActorData(
                    actor = Actor(
                        name = node.name?.userPreferred ?: node.name?.full ?: node.name?.native
                        ?: return@mapNotNull null,
                        image = node.image?.large ?: node.image?.medium
                    ),
                    role = when (edge.role) {
                        "MAIN" -> ActorRole.Main
                        "SUPPORTING" -> ActorRole.Supporting
                        "BACKGROUND" -> ActorRole.Background
                        else -> null
                    },
                    voiceActor = edge.voiceActors?.firstNotNullOfOrNull { staff ->
                        Actor(
                            name = staff?.name?.userPreferred ?: staff?.name?.full // staff can be null
                            ?: staff?.name?.native
                            ?: return@firstNotNullOfOrNull null, // return null for firstNotNullOfOrNull
                            image = staff.image?.large ?: staff.image?.medium
                        )
                    }
                )
            },
            publicScore = season.averageScore?.times(100),
            recommendations = season.recommendations?.edges?.mapNotNull { rec ->
                val recMedia = rec?.node?.mediaRecommendation ?: return@mapNotNull null // rec or node can be null
                SyncAPI.SyncSearchResult(
                    name = recMedia.title?.userPreferred ?: return@mapNotNull null,
                    this.name,
                    recMedia.id?.toString() ?: return@mapNotNull null,
                    getUrlFromId(recMedia.id), // Assuming recMedia.id is non-null if name is present
                    recMedia.coverImage?.extraLarge ?: recMedia.coverImage?.large
                    ?: recMedia.coverImage?.medium
                )
            },
            trailers = when (season.trailer?.site?.lowercase()?.trim()) {
                "youtube" -> season.trailer.id?.let { trailerId -> listOf("https://www.youtube.com/watch?v=$trailerId") } // Ensure trailer.id is not null
                else -> null
            }
            //TODO REST
        )
    }

    override suspend fun getStatus(id: String): SyncAPI.AbstractSyncStatus? {
        val internalId = id.toIntOrNull() ?: return null
        val data = getDataAboutId(internalId) ?: return null

        return SyncAPI.SyncStatus(
            score = data.score,
            watchedEpisodes = data.progress,
            status = SyncWatchType.fromInternalId(data.type?.value ?: return null),
            isFavorite = data.isFavourite,
            maxEpisodes = data.episodes,
        )
    }

    override suspend fun score(id: String, status: SyncAPI.AbstractSyncStatus): Boolean {
        return postDataAboutId(
            id.toIntOrNull() ?: return false,
            fromIntToAnimeStatus(status.status.internalId),
            status.score,
            status.watchedEpisodes
        ).also {
            requireLibraryRefresh = requireLibraryRefresh || it
        }
    }

    companion object {
        private val aniListStatusString =
            arrayOf("CURRENT", "COMPLETED", "PAUSED", "DROPPED", "PLANNING", "REPEATING")

        const val ANILIST_UNIXTIME_KEY: String = "anilist_unixtime" // When token expires
        const val ANILIST_TOKEN_KEY: String = "anilist_token" // anilist token for api
        const val ANILIST_USER_KEY: String = "anilist_user" // user data like profile
        const val ANILIST_CACHED_LIST: String = "anilist_cached_list"

        private fun fixName(name: String): String {
            return name.lowercase(Locale.ROOT).replace(" ", "")
                .replace("[^a-zA-Z0-9]".toRegex(), "")
        }

        private suspend fun searchShows(name: String): GetSearchRoot? {
            try {
                val query = """
                query (${"$"}id: Int, ${"$"}page: Int, ${"$"}search: String, ${"$"}type: MediaType) {
                    Page (page: ${"$"}page, perPage: 10) {
                        media (id: ${"$"}id, search: ${"$"}search, type: ${"$"}type) {
                            id
                            idMal
                            seasonYear
                            startDate { year month day }
                            title {
                                romaji
                            }
                            averageScore
                            meanScore
                            nextAiringEpisode {
                                timeUntilAiring
                                episode
                            }
                            trailer { id site thumbnail }
                            bannerImage
                            recommendations {
                                nodes {
                                    id
                                    mediaRecommendation {
                                        id
                                        title {
                                            english
                                            romaji
                                        }
                                        idMal
                                        coverImage { medium large extraLarge }
                                        averageScore
                                    }
                                }
                            }
                            relations {
                                edges {
                                    id
                                    relationType(version: 2)
                                    node {
                                        format
                                        id
                                        idMal
                                        coverImage { medium large extraLarge }
                                        averageScore
                                        title {
                                            english
                                            romaji
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                """
                // Variables should be a map, Ktor's JSON feature will serialize it.
                val variables = mapOf(
                    "search" to name,
                    "page" to 1,
                    "type" to "ANIME"
                )
                val requestBody = mapOf(
                    "query" to query,
                    "variables" to variables
                )

                // Replace app.post with KtorClient.instance.post
                val response = KtorClient.instance.post("https://graphql.anilist.co/") {
                    contentType(ContentType.Application.Json)
                    setBody(requestBody) // Ktor serializes this map to JSON
                    // Timeouts are typically configured on the HttpClient instance itself
                    // or using HttpStatement with execute block for per-request timeout.
                    // For simplicity, relying on global client config here.
                }
                return response.body() 
            } catch (e: Exception) {
                logError(e)
            }
            return null
        }

        // Should use https://gist.github.com/purplepinapples/5dc60f15f2837bf1cea71b089cfeaa0a
        suspend fun getShowId(malId: String?, name: String, year: Int?): GetSearchMedia? {
            // Strips these from the name
            val blackList = listOf(
                "TV Dubbed",
                "(Dub)",
                "Subbed",
                "(TV)",
                "(Uncensored)",
                "(Censored)",
                "(\\d+)" // year
            )
            val blackListRegex =
                Regex(
                    """ (${
                        blackList.joinToString(separator = "|").replace("(", "\\(")
                            .replace(")", "\\)")
                    })"""
                )
            //println("NAME $name NEW NAME ${name.replace(blackListRegex, "")}")
            val shows = searchShows(name.replace(blackListRegex, ""))

            shows?.data?.page?.media?.find {
                (malId ?: "NONE") == it.idMal.toString() // Assuming idMal is non-null if item exists
            }?.let { return it }

            val filtered =
                shows?.data?.page?.media?.filter { mediaItem -> // mediaItem can be null in list
                    (((mediaItem.startDate?.year ?: year.toString()) == year.toString() // Safe call for startDate
                            || year == null))
                }
            filtered?.forEach { mediaItem ->
                mediaItem.title?.romaji?.let { romaji -> // Safe call for title
                    if (fixName(romaji) == fixName(name)) return mediaItem
                }
            }

            return filtered?.firstOrNull()
        }

        // Changing names of these will show up in UI
        enum class AniListStatusType(var value: Int, @StringRes val stringRes: Int) {
            Watching(0, R.string.type_watching),
            Completed(1, R.string.type_completed),
            Paused(2, R.string.type_on_hold),
            Dropped(3, R.string.type_dropped),
            Planning(4, R.string.type_plan_to_watch),
            ReWatching(5, R.string.type_re_watching),
            None(-1, R.string.none)
        }

        fun fromIntToAnimeStatus(inp: Int): AniListStatusType {//= AniListStatusType.values().first { it.value == inp }
            return when (inp) {
                -1 -> AniListStatusType.None
                0 -> AniListStatusType.Watching
                1 -> AniListStatusType.Completed
                2 -> AniListStatusType.Paused
                3 -> AniListStatusType.Dropped
                4 -> AniListStatusType.Planning
                5 -> AniListStatusType.ReWatching
                else -> AniListStatusType.None
            }
        }

        fun convertAniListStringToStatus(string: String): AniListStatusType {
            return fromIntToAnimeStatus(aniListStatusString.indexOf(string))
        }

        private suspend fun getSeason(id: Int): SeasonResponse {
            val q = """
               query (${'$'}id: Int = $id) {
                   Media (id: ${'$'}id, type: ANIME) {
                       id
                       idMal
                       coverImage {
                           extraLarge
                           large
                           medium
                           color
                       }
                       title {
                           romaji
                           english
                           native
                           userPreferred
                       }
                       duration
                       episodes
                       genres
                       synonyms
                       averageScore
                       isAdult
                       description(asHtml: false)
                       characters(sort: ROLE page: 1 perPage: 20) {
                           edges {
                               role
                               voiceActors {
                                   name {
                                       userPreferred
                                       full
                                       native
                                   }
                                   age
                                   image {
                                       large
                                       medium
                                   }
                               }
                               node {
                                   name {
                                       userPreferred
                                       full
                                       native
                                   }
                                   age
                                   image {
                                       large
                                       medium
                                   }
                               }
                           }
                       }
                       trailer {
                           id
                           site
                           thumbnail
                       }
                       relations {
                           edges {
                                id
                                relationType(version: 2)
                                node {
                                     id
                                     coverImage {
                                         extraLarge
                                         large
                                         medium
                                         color
                                     }
                                }
                           }
                       }
                       recommendations {
                           edges {
                               node {
                                   mediaRecommendation {
                                       id
                                       coverImage {
                                           extraLarge
                                           large
                                           medium
                                           color
                                       }
                                       title {
                                           romaji
                                           english
                                           native
                                           userPreferred
                                       }
                                   }
                               }
                           }
                       }
                       nextAiringEpisode {
                           timeUntilAiring
                           episode
                       }
                       format
                   }
               }
        """
        // Replace app.post with KtorClient.instance.post
        val response = KtorClient.instance.post("https://graphql.anilist.co") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("query" to q))
            // For cacheTime = 0, add Cache-Control: no-cache header
            // headers { append(HttpHeaders.CacheControl, "no-cache") } // Example, if cacheTime logic needs to be ported
        }
        return response.body() 
        }
    }

    fun initGetUser() {
        if (getAuth() == null) return
        ioSafe {
            getUser()
        }
    }

    private fun checkToken(): Boolean {
        return unixTime > this.context.getKey<Long>( // Explicit type for getKey
            accountId,
            ANILIST_UNIXTIME_KEY, 0L
        )!!
    }

    private suspend fun getDataAboutId(id: Int): AniListTitleHolder? {
        val q =
            """query (${'$'}id: Int = $id) { # Define which variables will be used in the query (id)
                Media (id: ${'$'}id, type: ANIME) { # Insert our variables into the query arguments (id) (type: ANIME is hard-coded in the query)
                    id
                    episodes
                    isFavourite
                    mediaListEntry {
                        progress
                        status
                        score (format: POINT_10)
                    }
                    title {
                        english
                        romaji
                    }
                }
            }"""

        val data = postApi(q, true)
        val d = parseJson<GetDataRoot>(data ?: return null)

        val main = d.data?.media
        if (main?.mediaListEntry != null) {
            return AniListTitleHolder(
                title = main.title, // main.title can be null
                id = id,
                isFavourite = main.isFavourite, // main.isFavourite can be null
                progress = main.mediaListEntry.progress, // main.mediaListEntry.progress can be null
                episodes = main.episodes, // main.episodes can be null
                score = main.mediaListEntry.score, // main.mediaListEntry.score can be null
                type = fromIntToAnimeStatus(aniListStatusString.indexOf(main.mediaListEntry.status ?: "")), // Handle null status string
            )
        } else {
            return AniListTitleHolder(
                title = main?.title, // main can be null
                id = id,
                isFavourite = main?.isFavourite,
                progress = 0,
                episodes = main?.episodes,
                score = 0,
                type = AniListStatusType.None,
            )
        }

    }

    private fun getAuth(): String? {
        return this.context.getKey<String>( // Explicit type for getKey, assuming String token
            accountId,
            ANILIST_TOKEN_KEY
        )
    }

    private suspend fun postApi(q: String, cache: Boolean = false): String? {
        return suspendSafeApiCall {
            if (!checkToken()) {
                val token = getAuth() ?: return@suspendSafeApiCall null
                val response = KtorClient.instance.post("https://graphql.anilist.co/") {
                    headers {
                        append(HttpHeaders.Authorization, "Bearer $token")
                        // TODO: Re-evaluate MAX_STALE logic if needed, or rely on Ktor's default caching if configured.
                        // For simplicity, only adding no-cache for explicit non-caching.
                        if (!cache) append(HttpHeaders.CacheControl, CacheControl.NoCache.toString()) // Changed to CacheControl.NoCache
                    }
                    contentType(ContentType.Application.Json)
                    setBody(mapOf("query" to q)) // GraphQL query in the body
                }
                response.bodyAsText().replace("\\/", "/") 
            } else {
                // This branch implies token is invalid or expired (checkToken() returned true for expired)
                // Consider throwing an exception or returning a more specific error if token refresh fails.
                // For now, keeping original behavior of returning null.
                null
            }
        }
    }

    data class MediaRecommendation(
        @JsonProperty("id") val id: Int,
        @JsonProperty("title") val title: Title?,
        @JsonProperty("idMal") val idMal: Int?,
        @JsonProperty("coverImage") val coverImage: CoverImage?,
        @JsonProperty("averageScore") val averageScore: Int?
    )

    data class FullAnilistList(
        @JsonProperty("data") val data: Data?
    )

    data class CompletedAt(
        @JsonProperty("year") val year: Int?, // Made nullable for safety if date parts can be missing
        @JsonProperty("month") val month: Int?, // Made nullable for safety
        @JsonProperty("day") val day: Int? // Made nullable for safety
    )

    data class StartedAt(
        @JsonProperty("year") val year: String?,
        @JsonProperty("month") val month: String?,
        @JsonProperty("day") val day: String?
    )

    data class Title(
        @JsonProperty("english") val english: String?,
        @JsonProperty("romaji") val romaji: String?
    )

    data class CoverImage(
        @JsonProperty("medium") val medium: String?,
        @JsonProperty("large") val large: String?,
        @JsonProperty("extraLarge") val extraLarge: String?
    )

    data class Media(
        @JsonProperty("id") val id: Int,
        @JsonProperty("idMal") val idMal: Int?,
        @JsonProperty("season") val season: String?,
        @JsonProperty("seasonYear") val seasonYear: Int,
        @JsonProperty("format") val format: String?,
        //@JsonProperty("source") val source: String,
        @JsonProperty("episodes") val episodes: Int,
        @JsonProperty("title") val title: Title,
        @JsonProperty("description") val description: String?,
        @JsonProperty("coverImage") val coverImage: CoverImage,
        @JsonProperty("synonyms") val synonyms: List<String>,
        @JsonProperty("nextAiringEpisode") val nextAiringEpisode: SeasonNextAiringEpisode?,
    )

    data class Entries(
        @JsonProperty("status") val status: String?,
        @JsonProperty("completedAt") val completedAt: CompletedAt?, // Nullable
        @JsonProperty("startedAt") val startedAt: StartedAt?, // Nullable
        @JsonProperty("updatedAt") val updatedAt: Int?, // Nullable, though less likely for timestamps
        @JsonProperty("progress") val progress: Int?, // Nullable
        @JsonProperty("score") val score: Int?, // Nullable
        @JsonProperty("private") val private: Boolean?, // Nullable
        @JsonProperty("media") val media: Media? // Nullable, though core data
    ) {
        fun toLibraryItem(): SyncAPI.LibraryItem? { // Return type changed to nullable
            if (media == null) return null // Guard against null media
            return SyncAPI.LibraryItem(
                // English title first
                this.media.title?.english ?: this.media.title?.romaji // Safe call for title
                ?: this.media.synonyms?.firstOrNull() // Safe call for synonyms
                ?: return null, // If no title, cannot create a valid item
                "https://anilist.co/anime/${this.media.id}/", // Assuming media.id is non-null if title exists
                this.media.id.toString(), // Assuming media.id is non-null
                this.progress ?: 0, // Default if progress is null
                this.media.episodes, // episodes can be null
                this.score ?: 0, // Default if score is null
                this.updatedAt?.toLong() ?: 0L, // Default if updatedAt is null
                "AniList",
                TvType.Anime,
                this.media.coverImage?.extraLarge ?: this.media.coverImage?.large // Safe call
                ?: this.media.coverImage?.medium,
                null,
                null,
                this.media.seasonYear?.toYear(), // Safe call for seasonYear
                null, // internalId was removed from LibraryItem constructor, this was media.id before
                plot = this.media.description, // description can be null
            )
        }
    }

    data class Lists(
        @JsonProperty("status") val status: String?,
        @JsonProperty("entries") val entries: List<Entries?> // entries can be null
    )

    data class MediaListCollection(
        @JsonProperty("lists") val lists: List<Lists?>? // List elements can be null
    )

    data class Data(
        @JsonProperty("MediaListCollection") val mediaListCollection: MediaListCollection? // Nullable
    )

    private fun getAniListListCached(): Array<Lists?>? { // Array elements can be null
        return this.context.getKey<Array<Lists?>>(ANILIST_CACHED_LIST) // Ensure type matches for getKey
    }

    private suspend fun getAniListAnimeListSmart(): Array<Lists?>? { // Return type can have null Lists
        if (getAuth() == null) return null

        if (checkToken()) return null
        return if (requireLibraryRefresh) {
        val list = getFullAniListList()?.data?.mediaListCollection?.lists?.toTypedArray() // lists can contain nulls
            if (list != null) {
                this.context.setKey(ANILIST_CACHED_LIST, list)
            }
            list
        } else {
            getAniListListCached()
        }
    }

    override suspend fun getPersonalLibrary(): SyncAPI.LibraryMetadata {
    val listResult = getAniListAnimeListSmart()?.filterNotNull()?.groupBy { // filterNotNull for lists
            convertAniListStringToStatus(it.status ?: "").stringRes // handle null status
        }?.mapValues { group ->
        group.value.mapNotNull { listEntry -> listEntry.entries?.mapNotNull { entry -> entry?.toLibraryItem() } }.flatten() // mapNotNull for entries and toLibraryItem
        } ?: emptyMap()

        // To fill empty lists when AniList does not return them
        val baseMap =
            AniListStatusType.entries.filter { it.value >= 0 }.associate {
                it.stringRes to emptyList<SyncAPI.LibraryItem>()
            }

        return SyncAPI.LibraryMetadata(
            (baseMap + list).map { SyncAPI.LibraryList(txt(it.key), it.value) },
            setOf(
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

    private suspend fun getFullAniListList(): FullAnilistList? {
        /** WARNING ASSUMES ONE USER! **/

        val userID = this.context.getKey<AniListUser>(accountId, ANILIST_USER_KEY)?.id ?: return null
        val mediaType = "ANIME"

        val query = """
                query (${'$'}userID: Int = $userID, ${'$'}MEDIA: MediaType = $mediaType) {
                    MediaListCollection (userId: ${'$'}userID, type: ${'$'}MEDIA) { 
                        lists {
                            status
                            entries
                            {
                                status
                                completedAt { year month day }
                                startedAt { year month day }
                                updatedAt
                                progress
                                score (format: POINT_100)
                                private
                                media
                                {
                                    id
                                    idMal
                                    season
                                    seasonYear
                                    format
                                    episodes
                                    chapters
                                    title
                                    {
                                        english
                                        romaji
                                    }
                                    coverImage { extraLarge large medium }
                                    synonyms
                                    nextAiringEpisode {
                                        timeUntilAiring
                                        episode
                                    }
                                }
                            }
                        }
                    }
                    }
            """
        val text = postApi(query) // postApi now returns String?
        // Assuming toKotlinObject is a String extension method that parses JSON.
        // If Ktor is configured with Jackson/Gson, postApi could directly return FullAnilistList?
        // For now, keeping existing toKotlinObject if it's robust.
        return text?.toKotlinObject()
    }

    suspend fun toggleLike(id: Int): Boolean {
        val q = """mutation (${'$'}animeId: Int = $id) {
				ToggleFavourite (animeId: ${'$'}animeId) {
                    anime { // anime can be null
                        nodes { // nodes can be null
							id
                            title { // title can be null
								romaji
							}
						}
					}
				}
			}"""
        val data = postApi(q)
        // Consider checking response content for actual success if API provides more than non-empty string.
        return !data.isNullOrBlank()
    }

    /** Used to query a saved MediaItem on the list to get the id for removal */
    data class MediaListItemRoot(@JsonProperty("data") val data: MediaListItem? = null)
    data class MediaListItem(@JsonProperty("MediaList") val mediaList: MediaListId? = null)
    data class MediaListId(@JsonProperty("id") val id: Long? = null)

    private suspend fun postDataAboutId(
        id: Int,
        type: AniListStatusType,
        score: Int?,
        progress: Int?
    ): Boolean {
        val q =
            // Delete item if status type is None
            if (type == AniListStatusType.None) {
                val userID = this.context.getKey<AniListUser>(accountId, ANILIST_USER_KEY)?.id ?: return false
                // Get list ID for deletion
                val idQuery = """
                  query MediaList(${'$'}userId: Int = $userID, ${'$'}mediaId: Int = $id) {
                    MediaList(userId: ${'$'}userId, mediaId: ${'$'}mediaId) {
                      id
                    }
                  }
                """
                val response = postApi(idQuery)
                val listId =
                    tryParseJson<MediaListItemRoot>(response)?.data?.mediaList?.id ?: return false // Keep tryParseJson for this specific parsing logic
                """
                    mutation(${'$'}id: Int = $listId) {
                        DeleteMediaListEntry(id: ${'$'}id) {
                            deleted
                        }
                    }
                """
            } else {
                // Construct variables map for SaveMediaListEntry
                val variables = mutableMapOf<String, Any>("id" to id, "status" to aniListStatusString[maxOf(0, type.value)])
                if (score != null) variables["scoreRaw"] = score * 10 // AniList uses score * 10 for POINT_100
                if (progress != null) variables["progress"] = progress
                
                // The query string should refer to variables, not embed them directly for cleaner GraphQL
                // However, the original code embeds them. For minimal changes, keeping that structure.
                // A better way:
                // query = """mutation SaveMediaListEntry(${'$'}mediaId: Int!, ${'$'}status: MediaListStatus, ${'$'}scoreRaw: Int, ${'$'}progress: Int) {
                //   SaveMediaListEntry (mediaId: ${'$'}mediaId, status: ${'$'}status, scoreRaw: ${'$'}scoreRaw, progress: ${'$'}progress) { id status progress score }
                // }"""
                // And then pass 'variables' to postApi.
                // For now, sticking to the original query construction method.
                 """mutation (${'$'}id: Int = $id, ${'$'}status: MediaListStatus = ${
                    aniListStatusString[maxOf(
                        0,
                        type.value
                    )]
                }, ${if (score != null) "${'$'}scoreRaw: Int = ${score * 10}" else ""} , ${if (progress != null) "${'$'}progress: Int = $progress" else ""}) {
                    SaveMediaListEntry (mediaId: ${'$'}id, status: ${'$'}status, scoreRaw: ${'$'}scoreRaw, progress: ${'$'}progress) {
                        id
                        status
                        progress
                        score
                    }
                }"""
            }

        val data = postApi(q)
        return !data.isNullOrBlank()
    }

    private suspend fun getUser(setSettings: Boolean = true): AniListUser? {
        val q = """
				{
  					Viewer {
    					id
    					name
						avatar {
							large
						}
                        favourites {
                            anime {
                                nodes {
                                    id
                                }
                            }
                        }
  					}
				}"""
        val data = postApi(q) // postApi returns String?
        if (data.isNullOrBlank()) return null
        // Assuming parseJson is a robust String to Object parser (like jacksonObjectMapper().readValue)
        val userData = parseJson<AniListRoot>(data) 
        val u = userData.data?.viewer
        val user = AniListUser(
            u?.id,
            u?.name,
            u?.avatar?.large,
        )
        if (setSettings) {
            this.context.setKey(accountId, ANILIST_USER_KEY, user)
            registerAccount()
        }
        /* // TODO FIX FAVS
        for(i in u.favourites.anime.nodes) {
            println("FFAV:" + i.id)
        }*/
        return user
    }

    suspend fun getAllSeasons(id: Int): List<SeasonResponse?> {
        val seasons = mutableListOf<SeasonResponse?>()
        suspend fun getSeasonRecursive(id: Int) {
            val season = getSeason(id)
            seasons.add(season)
            if (season?.data?.media?.format?.startsWith("TV") == true) { // Safe call for season, season.data, season.data.media
                season.data.media.relations?.edges?.forEach { edge -> // edge can be null
                    if (edge?.node?.format != null) { // edge.node can be null
                        if (edge.relationType == "SEQUEL" && edge.node.format.startsWith("TV")) {
                            getSeasonRecursive(edge.node.id) // Assuming edge.node.id is non-null if format is TV
                            return@forEach
                        }
                    }
                }
            }
        }
        getSeasonRecursive(id)
        return seasons.toList()
    }

    data class SeasonResponse(
        @JsonProperty("data") val data: SeasonData?, // Nullable
    )

    data class SeasonData(
        @JsonProperty("Media") val media: SeasonMedia?, // Nullable
    )

    data class SeasonMedia(
        @JsonProperty("id") val id: Int?,
        @JsonProperty("title") val title: MediaTitle?,
        @JsonProperty("idMal") val idMal: Int?,
        @JsonProperty("format") val format: String?,
        @JsonProperty("nextAiringEpisode") val nextAiringEpisode: SeasonNextAiringEpisode?,
        @JsonProperty("relations") val relations: SeasonEdges?,
        @JsonProperty("coverImage") val coverImage: MediaCoverImage?,
        @JsonProperty("duration") val duration: Int?,
        @JsonProperty("episodes") val episodes: Int?,
        @JsonProperty("genres") val genres: List<String?>?, // List elements can be null
        @JsonProperty("synonyms") val synonyms: List<String?>?, // List elements can be null
        @JsonProperty("averageScore") val averageScore: Int?,
        @JsonProperty("isAdult") val isAdult: Boolean?,
        @JsonProperty("trailer") val trailer: MediaTrailer?,
        @JsonProperty("description") val description: String?,
        @JsonProperty("characters") val characters: CharacterConnection?,
        @JsonProperty("recommendations") val recommendations: RecommendationConnection?,
    )

    data class RecommendationConnection(
        @JsonProperty("edges") val edges: List<RecommendationEdge?>? = emptyList(), // List elements can be null
        @JsonProperty("nodes") val nodes: List<Recommendation?>? = emptyList(), // List elements can be null
        //@JsonProperty("pageInfo") val pageInfo: PageInfo,
    )

    data class RecommendationEdge(
        //@JsonProperty("rating") val rating: Int,
        @JsonProperty("node") val node: Recommendation?, // Nullable
    )

    data class Recommendation(
        val id: Long?, // Nullable
        @JsonProperty("mediaRecommendation") val mediaRecommendation: SeasonMedia?,
    )

    data class CharacterName(
        @JsonProperty("name") val first: String?,
        @JsonProperty("middle") val middle: String?,
        @JsonProperty("last") val last: String?,
        @JsonProperty("full") val full: String?,
        @JsonProperty("native") val native: String?,
        @JsonProperty("alternative") val alternative: List<String?>?, // elements can be null
        @JsonProperty("alternativeSpoiler") val alternativeSpoiler: List<String?>?, // elements can be null
        @JsonProperty("userPreferred") val userPreferred: String?,
    )

    data class CharacterImage(
        @JsonProperty("large") val large: String?,
        @JsonProperty("medium") val medium: String?,
    )

    data class Character(
        @JsonProperty("name") val name: CharacterName?,
        @JsonProperty("age") val age: String?,
        @JsonProperty("image") val image: CharacterImage?,
    )

    data class CharacterEdge(
        @JsonProperty("id") val id: Int?,
        /**
        MAIN
        A primary character role in the media

        SUPPORTING
        A supporting character role in the media

        BACKGROUND
        A background character in the media
         */
        @JsonProperty("role") val role: String?,
        @JsonProperty("name") val name: String?, // This name seems redundant if node.name is used
        @JsonProperty("voiceActors") val voiceActors: List<Staff?>?, // elements can be null
        @JsonProperty("favouriteOrder") val favouriteOrder: Int?,
        @JsonProperty("media") val media: List<SeasonMedia?>?, // elements can be null
        @JsonProperty("node") val node: Character?,
    )

    data class StaffImage(
        @JsonProperty("large") val large: String?,
        @JsonProperty("medium") val medium: String?,
    )

    data class StaffName(
        @JsonProperty("name") val first: String?,
        @JsonProperty("middle") val middle: String?,
        @JsonProperty("last") val last: String?,
        @JsonProperty("full") val full: String?,
        @JsonProperty("native") val native: String?,
        @JsonProperty("alternative") val alternative: List<String?>?, // elements can be null
        @JsonProperty("userPreferred") val userPreferred: String?,
    )

    data class Staff(
        @JsonProperty("image") val image: StaffImage?,
        @JsonProperty("name") val name: StaffName?,
        @JsonProperty("age") val age: Int?,
    )

    data class CharacterConnection(
        @JsonProperty("edges") val edges: List<CharacterEdge?>?, // elements can be null
        @JsonProperty("nodes") val nodes: List<Character?>?, // elements can be null
        //@JsonProperty("pageInfo")  pageInfo: PageInfo
    )

    data class MediaTrailer(
        @JsonProperty("id") val id: String?,
        @JsonProperty("site") val site: String?,
        @JsonProperty("thumbnail") val thumbnail: String?,
    )

    data class MediaCoverImage(
        @JsonProperty("extraLarge") val extraLarge: String?,
        @JsonProperty("large") val large: String?,
        @JsonProperty("medium") val medium: String?,
        @JsonProperty("color") val color: String?,
    )

    data class SeasonNextAiringEpisode(
        @JsonProperty("episode") val episode: Int?,
        @JsonProperty("timeUntilAiring") val timeUntilAiring: Int?,
    )

    data class SeasonEdges(
        @JsonProperty("edges") val edges: List<SeasonEdge?>?, // elements can be null
    )

    data class SeasonEdge(
        @JsonProperty("id") val id: Int?,
        @JsonProperty("relationType") val relationType: String?,
        @JsonProperty("node") val node: SeasonNode?,
    )

    data class AniListFavoritesMediaConnection(
        @JsonProperty("nodes") val nodes: List<LikeNode?>, // elements can be null
    )

    data class AniListFavourites(
        @JsonProperty("anime") val anime: AniListFavoritesMediaConnection?, // anime can be null
    )

    data class MediaTitle(
        @JsonProperty("romaji") val romaji: String?,
        @JsonProperty("english") val english: String?,
        @JsonProperty("native") val native: String?,
        @JsonProperty("userPreferred") val userPreferred: String?,
    )

    data class SeasonNode(
        @JsonProperty("id") val id: Int, // Assuming id is non-null
        @JsonProperty("format") val format: String?,
        @JsonProperty("title") val title: Title?, // Title itself can be null now based on other data classes
        @JsonProperty("idMal") val idMal: Int?,
        @JsonProperty("coverImage") val coverImage: CoverImage?,
        @JsonProperty("averageScore") val averageScore: Int?
//        @JsonProperty("nextAiringEpisode") val nextAiringEpisode: SeasonNextAiringEpisode?,
    )

    data class AniListAvatar(
        @JsonProperty("large") val large: String?,
    )

    data class AniListViewer(
        @JsonProperty("id") val id: Int?,
        @JsonProperty("name") val name: String?,
        @JsonProperty("avatar") val avatar: AniListAvatar?,
        @JsonProperty("favourites") val favourites: AniListFavourites?,
    )

    data class AniListData(
        @JsonProperty("Viewer") val viewer: AniListViewer?,
    )

    data class AniListRoot(
        @JsonProperty("data") val data: AniListData?,
    )

    data class AniListUser(
        @JsonProperty("id") val id: Int?,
        @JsonProperty("name") val name: String?,
        @JsonProperty("picture") val picture: String?,
    )

    data class LikeNode(
        @JsonProperty("id") val id: Int?,
        //@JsonProperty("idMal") public int idMal;
    )

    data class LikePageInfo(
        @JsonProperty("total") val total: Int?,
        @JsonProperty("currentPage") val currentPage: Int?,
        @JsonProperty("lastPage") val lastPage: Int?,
        @JsonProperty("perPage") val perPage: Int?,
        @JsonProperty("hasNextPage") val hasNextPage: Boolean?,
    )

    data class LikeAnime(
        @JsonProperty("nodes") val nodes: List<LikeNode?>?, // elements can be null
        @JsonProperty("pageInfo") val pageInfo: LikePageInfo?,
    )

    data class LikeFavourites(
        @JsonProperty("anime") val anime: LikeAnime?,
    )

    data class LikeViewer(
        @JsonProperty("favourites") val favourites: LikeFavourites?,
    )

    data class LikeData(
        @JsonProperty("Viewer") val viewer: LikeViewer?,
    )

    data class LikeRoot(
        @JsonProperty("data") val data: LikeData?,
    )

    data class AniListTitleHolder(
        @JsonProperty("title") val title: Title?, // Title itself can be null
        @JsonProperty("isFavourite") val isFavourite: Boolean?,
        @JsonProperty("id") val id: Int?,
        @JsonProperty("progress") val progress: Int?,
        @JsonProperty("episodes") val episodes: Int?,
        @JsonProperty("score") val score: Int?,
        @JsonProperty("type") val type: AniListStatusType?, // This was AniListStatusType, which is fine.
    )

    data class GetDataMediaListEntry(
        @JsonProperty("progress") val progress: Int?,
        @JsonProperty("status") val status: String?, // status can be null based on usage in fromIntToAnimeStatus
        @JsonProperty("score") val score: Int?,
    )

    data class Nodes( // This Nodes class seems specific to Recommendations
        @JsonProperty("id") val id: Int?,
        @JsonProperty("mediaRecommendation") val mediaRecommendation: MediaRecommendation? // This was SeasonMedia, but MediaRecommendation is more specific
    )

    data class GetDataMedia(
        @JsonProperty("isFavourite") val isFavourite: Boolean?,
        @JsonProperty("episodes") val episodes: Int?,
        @JsonProperty("title") val title: Title?, // Title itself can be null
        @JsonProperty("mediaListEntry") val mediaListEntry: GetDataMediaListEntry?
    )

    data class Recommendations( // This Recommendations class seems specific to GetSearchMedia
        @JsonProperty("nodes") val nodes: List<Nodes?>? // elements can be null
    )

    data class GetDataData(
        @JsonProperty("Media") val media: GetDataMedia?,
    )

    data class GetDataRoot(
        @JsonProperty("data") val data: GetDataData?,
    )

    data class GetSearchTitle(
        @JsonProperty("romaji") val romaji: String?,
    )

    data class TrailerObject(
        @JsonProperty("id") val id: String?,
        @JsonProperty("site") val site: String?,
        @JsonProperty("thumbnail") val thumbnail: String?,
    )

    data class GetSearchMedia(
        @JsonProperty("id") val id: Int, // Assuming id is non-null
        @JsonProperty("idMal") val idMal: Int?,
        @JsonProperty("seasonYear") val seasonYear: Int, // Assuming non-null
        @JsonProperty("title") val title: GetSearchTitle?, // title can be null
        @JsonProperty("startDate") val startDate: StartedAt?, // startDate can be null
        @JsonProperty("averageScore") val averageScore: Int?,
        @JsonProperty("meanScore") val meanScore: Int?,
        @JsonProperty("bannerImage") val bannerImage: String?,
        @JsonProperty("trailer") val trailer: TrailerObject?,
        @JsonProperty("nextAiringEpisode") val nextAiringEpisode: SeasonNextAiringEpisode?,
        @JsonProperty("recommendations") val recommendations: Recommendations?, // This was SeasonEdges before, changed to specific Recommendations
        @JsonProperty("relations") val relations: SeasonEdges?
    )

    data class GetSearchPage( // This was GetSearchData before, renamed for clarity
        @JsonProperty("media") val media: List<GetSearchMedia?>?, // elements can be null
    )

    data class GetSearchData( // This was GetSearchPage before, renamed for clarity
        @JsonProperty("Page") val page: GetSearchPage?, // page can be null
    )

    data class GetSearchRoot(
        @JsonProperty("data") val data: GetSearchData?, // data can be null
    )
}