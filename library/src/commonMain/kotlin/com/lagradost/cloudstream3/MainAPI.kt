@file:Suppress(
    "UNUSED",
    "UnusedReceiverParameter",
    "MemberVisibilityCanBePrivate"
)

package com.lagradost.cloudstream3

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.json.JsonMapper
import com.fasterxml.jackson.module.kotlin.kotlinModule
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.mvvm.normalSafeApiCall
import com.lagradost.cloudstream3.syncproviders.SyncIdName
import com.lagradost.cloudstream3.utils.*
import com.lagradost.cloudstream3.utils.AppUtils.toJson
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson
import com.lagradost.cloudstream3.utils.Coroutines.mainWork
import com.lagradost.cloudstream3.utils.Coroutines.threadSafeListOf
import com.lagradost.nicehttp.RequestBodyTypes
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.absoluteValue

/** Api has not yet been published to stable, and will cause `NoSuchMethodException` on stable */
@MustBeDocumented // Same as java.lang.annotation.Documented
@Retention(AnnotationRetention.SOURCE) // This is only an IDE hint, and will not be used in the runtime
annotation class Prerelease

/**
 * Defines the constant for the all languages preference, if this is set then it is
 * the equivalent of all languages being set
 **/
const val AllLanguagesName = "universal"

const val USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/116.0.0.0 Safari/537.36"

// Definitions for Provider-Specific Settings
enum class SettingType {
    BOOLEAN, // true / false
    STRING,  // Any text
    INT,     // Integer number
    FLOAT,   // Floating point number
    LIST     // Single choice from a predefined list of options
}

data class SettingDefinition(
    val key: String, // Unique key for storing/retrieving the setting value (e.g., "preferred_quality")
    val name: String, // User-facing name of the setting (e.g., "Preferred Video Quality")
    val description: String? = null, // Optional user-facing description
    val type: SettingType,
    val defaultValue: String, // Default value, always stored and represented as a String. Provider must handle conversion.
                            // For BOOLEAN, "true" or "false". For INT/FLOAT, numeric string. For LIST, one of the option keys.
    val options: List<Pair<String, String>>? = null, // For LIST type: list of (valueToSave, displayNameForOption) pairs.
                                                    // Example: listOf("720" to "HD (720p)", "1080" to "Full HD (1080p)")
    val validationRegex: String? = null // Optional regex for validating STRING, INT, or FLOAT inputs.
                                       // For INT, could be "^-?\d+$". For FLOAT, "^-?\d*\.?\d+$".
)
// End of Definitions for Provider-Specific Settings

class ErrorLoadingException(message: String? = null) : Exception(message)

//val baseHeader = mapOf("User-Agent" to USER_AGENT)
val mapper = JsonMapper.builder().addModule(kotlinModule())
    .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).build()!!

object APIHolder {
    val unixTime: Long
        get() = System.currentTimeMillis() / 1000L
    val unixTimeMS: Long
        get() = System.currentTimeMillis()

    // ConcurrentModificationException is possible!!!
    val allProviders = threadSafeListOf<MainAPI>()

    fun initAll() {
        synchronized(allProviders) {
            for (api in allProviders) {
                api.init()
            }
        }
        apiMap = null
    }

    /** String extension function to Capitalize first char of string.*/
    fun String.capitalize(): String {
        return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    var apis: List<MainAPI> = threadSafeListOf()
    var apiMap: Map<String, Int>? = null

    fun addPluginMapping(plugin: MainAPI) {
        synchronized(apis) {
            apis = apis + plugin
        }
        initMap(true)
    }

    fun removePluginMapping(plugin: MainAPI) {
        synchronized(apis) {
            apis = apis.filter { it != plugin }
        }
        initMap(true)
    }

    private fun initMap(forcedUpdate: Boolean = false) {
        synchronized(apis) {
            if (apiMap == null || forcedUpdate)
                apiMap = apis.mapIndexed { index, api -> api.name to index }.toMap()
        }
    }

    fun getApiFromNameNull(apiName: String?): MainAPI? {
        if (apiName == null) return null
        synchronized(allProviders) {
            initMap()
            synchronized(apis) {
                return apiMap?.get(apiName)?.let { apis.getOrNull(it) }
                // Leave the ?. null check, it can crash regardless
                    ?: allProviders.firstOrNull { it.name == apiName }
            }
        }
    }

    fun getApiFromUrlNull(url: String?): MainAPI? {
        if (url == null) return null
        synchronized(allProviders) {
            allProviders.forEach { api ->
                if (url.startsWith(api.mainUrl)) return api
            }
        }
        return null
    }

    /**
     * Gets the website captcha token
     * discovered originally by https://github.com/ahmedgamal17
     * optimized by https://github.com/justfoolingaround
     *
     * @param url the main url, likely the same website you found the key from.
     * @param key used to fill https://www.google.com/recaptcha/api.js?render=....
     *
     * @param referer the referer for the google.com/recaptcha/api.js... request, optional.
     * */

    // Try document.select("script[src*=https://www.google.com/recaptcha/api.js?render=]").attr("src").substringAfter("render=")
    // To get the key
    suspend fun getCaptchaToken(url: String, key: String, referer: String? = null): String? {
        try {
            val uri = URI.create(url)
            val domain = base64Encode(
                (uri.scheme + "://" + uri.host + ":443").encodeToByteArray(),
            ).replace("\n", "").replace("=", ".")

            val vToken =
                app.get(
                    "https://www.google.com/recaptcha/api.js?render=$key",
                    referer = referer,
                    cacheTime = 0
                )
                    .text
                    .substringAfter("releases/")
                    .substringBefore("/")
            val recapToken =
                app.get("https://www.google.com/recaptcha/api2/anchor?ar=1&hl=en&size=invisible&cb=cs3&k=$key&co=$domain&v=$vToken")
                    .document
                    .selectFirst("#recaptcha-token")?.attr("value")
            if (recapToken != null) {
                return app.post(
                    "https://www.google.com/recaptcha/api2/reload?k=$key",
                    data = mapOf(
                        "v" to vToken,
                        "k" to key,
                        "c" to recapToken,
                        "co" to domain,
                        "sa" to "",
                        "reason" to "q"
                    ), cacheTime = 0
                ).text
                    .substringAfter("rresp\",\"")
                    .substringBefore("\"")
            }
        } catch (e: Exception) {
            logError(e)
        }
        return null
    }

    private var trackerCache: HashMap<String, AniSearch> = hashMapOf()

    /** backwards compatibility, use getTracker4 instead */
    suspend fun getTracker(
        titles: List<String>,
        types: Set<TrackerType>?,
        year: Int?,
    ): Tracker? = getTracker(titles, types, year, false)

    /**
     * Get anime tracker information based on title, year and type.
     * Both titles are attempted to be matched with both Romaji and English title.
     * Uses the anilist api.
     *
     * @param titles uses first index to search, but if you have multiple titles and want extra guarantee to match you can also have that
     * @param types Optional parameter to narrow down the scope to Movies, TV, etc. See TrackerType.getTypes()
     * @param year Optional parameter to only get anime with a specific year
     **/
    suspend fun getTracker(
        titles: List<String>,
        types: Set<TrackerType>?,
        year: Int?,
        lessAccurate: Boolean
    ): Tracker? {
        return try {
            require(titles.isNotEmpty()) { "titles must no be empty when calling getTracker" }

            val mainTitle = titles[0]
            val search =
                trackerCache[mainTitle]
                    ?: searchAnilist(mainTitle)?.also {
                        trackerCache[mainTitle] = it
                    } ?: return null

            val res = search.data?.page?.media?.find { media ->
                val matchingYears = year == null || media.seasonYear == year
                val matchingTitles = media.title?.let { title ->
                    titles.any { userTitle ->
                        title.isMatchingTitles(userTitle)
                    }
                } ?: false

                val matchingTypes = types?.any { it.name.equals(media.format, true) } == true
                if (lessAccurate) matchingTitles || matchingTypes && matchingYears else matchingTitles && matchingTypes && matchingYears
            } ?: return null

            Tracker(
                res.idMal,
                res.id?.toString(),
                res.coverImage?.extraLarge ?: res.coverImage?.large,
                res.bannerImage
            )
        } catch (t: Throwable) {
            logError(t)
            null
        }
    }

    /** Searches Anilist using title.
     * @param title Title string of the show
     * @return [AniSearch] data class holds search info.
     * */
    private suspend fun searchAnilist(
        title: String?,
    ): AniSearch? {
        val query = """
        query (
          ${'$'}page: Int = 1
          ${'$'}search: String
          ${'$'}sort: [MediaSort] = [POPULARITY_DESC, SCORE_DESC]
          ${'$'}type: MediaType
        ) {
          Page(page: ${'$'}page, perPage: 20) {
            media(
              search: ${'$'}search
              sort: ${'$'}sort
              type: ${'$'}type
            ) {
              id
              idMal
              title { romaji english }
              coverImage { extraLarge large }
              bannerImage
              seasonYear
              format
            }
          }
        }
    """.trimIndent().trim()

        val data = mapOf(
            "query" to query,
            "variables" to mapOf(
                "search" to title,
                "sort" to "SEARCH_MATCH",
                "type" to "ANIME",
            )
        ).toJson().toRequestBody(RequestBodyTypes.JSON.toMediaTypeOrNull())

        return app.post("https://graphql.anilist.co", requestBody = data)
            .parsedSafe()
    }
}

/*
// THIS IS WORK IN PROGRESS API
interface ITag {
    val name: UiText
}

data class SimpleTag(override val name: UiText, val data: String) : ITag

enum class SelectType {
    SingleSelect,
    MultiSelect,
    MultiSelectAndExclude,
}

enum class SelectValue {
    Selected,
    Excluded,
}

interface GenreSelector {
    val title: UiText
    val id : Int
}

data class TagSelector(
    override val title: UiText,
    override val id : Int,
    val tags: Set<ITag>,
    val defaultTags : Set<ITag> = setOf(),
    val selectType: SelectType = SelectType.SingleSelect,
) : GenreSelector

data class BoolSelector(
    override val title: UiText,
    override val id : Int,

    val defaultValue : Boolean = false,
) : GenreSelector

data class InputField(
    override val title: UiText,
    override val id : Int,

    val hint : UiText? = null,
) : GenreSelector

// This response describes how a user might filter the homepage or search results
data class GenreResponse(
    val searchSelectors : List<GenreSelector>,
    val filterSelectors: List<GenreSelector> = searchSelectors
) */

/*
0 = Site not good
1 = All good
2 = Slow, heavy traffic
3 = restricted, must donate 30 benenes to use
 */
const val PROVIDER_STATUS_KEY = "PROVIDER_STATUS_KEY"
const val PROVIDER_STATUS_BETA_ONLY = 3
const val PROVIDER_STATUS_SLOW = 2
const val PROVIDER_STATUS_OK = 1
const val PROVIDER_STATUS_DOWN = 0

data class ProvidersInfoJson(
    @JsonProperty("name") var name: String,
    @JsonProperty("url") var url: String,
    @JsonProperty("credentials") var credentials: String? = null,
    @JsonProperty("status") var status: Int,
)

data class SettingsJson(
    @JsonProperty("enableAdult") var enableAdult: Boolean = false,
)


data class MainPageData(
    val name: String,
    val data: String,
    val horizontalImages: Boolean = false
)

data class MainPageRequest(
    val name: String,
    val data: String,
    val horizontalImages: Boolean,
    //TODO genre selection or smth
)

/** Create [MainPageData] from url, name Strings & layout (Horizontal/Vertical) Boolean.
 * @param url page Url string.
 * @param name page Name string.
 * @param horizontalImages Boolean to control item card layout.
 * */
fun mainPage(url: String, name: String, horizontalImages: Boolean = false): MainPageData {
    return MainPageData(name = name, data = url, horizontalImages = horizontalImages)
}

/** return list of MainPageData with url to name, make for more readable code
 * @param elements parameter of [MainPageData] class of data*/
fun mainPageOf(vararg elements: MainPageData): List<MainPageData> {
    return elements.toList()
}

/** return list of MainPageData with url to name, make for more readable code
 * @param elements parameter of <String, String> map of url and name */
fun mainPageOf(vararg elements: Pair<String, String>): List<MainPageData> {
    return elements.map { (url, name) -> MainPageData(name = name, data = url) }
}

fun newHomePageResponse(
    name: String,
    list: List<SearchResponse>,
    hasNext: Boolean? = null,
): HomePageResponse {
    @Suppress("DEPRECATION")
    return HomePageResponse(
        listOf(HomePageList(name, list)),
        hasNext = hasNext ?: list.isNotEmpty()
    )
}

fun newHomePageResponse(
    data: MainPageRequest,
    list: List<SearchResponse>,
    hasNext: Boolean? = null,
): HomePageResponse {
    @Suppress("DEPRECATION")
    return HomePageResponse(
        listOf(HomePageList(data.name, list, data.horizontalImages)),
        hasNext = hasNext ?: list.isNotEmpty()
    )
}

fun newHomePageResponse(list: HomePageList, hasNext: Boolean? = null): HomePageResponse {
    @Suppress("DEPRECATION")
    return HomePageResponse(listOf(list), hasNext = hasNext ?: list.list.isNotEmpty())
}

fun newHomePageResponse(list: List<HomePageList>, hasNext: Boolean? = null): HomePageResponse {
    @Suppress("DEPRECATION")
    return HomePageResponse(list, hasNext = hasNext ?: list.any { it.list.isNotEmpty() })
}

/**
 * Base abstract class for all API providers.
 * Providers should handle exceptions internally or declare them, as they are not caught by default.
 */
abstract class MainAPI {
    companion object {
        /** Overrides for provider data, allowing dynamic changes to name, URL, etc. */
        var overrideData: HashMap<String, ProvidersInfoJson>? = null
        /** Global settings applicable to all providers. */
        var settingsForProvider: SettingsJson = SettingsJson()
    }

    /** Initializes the API provider, typically applying any overrides. */
    fun init() {
        overrideData?.get(this.javaClass.simpleName)?.let { data ->
            overrideWithNewData(data)
        }
    }

    /**
     * Overrides the provider's properties with new data.
     * This is only effective if [canBeOverridden] is true.
     * @param data The [ProvidersInfoJson] containing the new data.
     */
    fun overrideWithNewData(data: ProvidersInfoJson) {
        if (!canBeOverridden) return
        this.name = data.name
        if (data.url.isNotBlank() && data.url != "NONE")
            this.mainUrl = data.url
        this.storedCredentials = data.credentials
    }

    /** Name of the provider displayed in the UI. */
    open var name = "NONE"

    /** Main URL of the provider. Can be overridden by clone site settings. */
    open var mainUrl = "NONE"
    /** Optional stored credentials for the provider. */
    open var storedCredentials: String? = null
    /** If true, this provider's properties (like name, mainUrl) can be overridden. */
    open var canBeOverridden: Boolean = true

    /**
     * If true, homepage requests will be made sequentially rather than in parallel.
     * Useful for providers that block too many concurrent requests.
     */
    open var sequentialMainPage: Boolean = false

    /** Delay in milliseconds between sequential homepage requests on initial load. Used if [sequentialMainPage] is true. */
    open var sequentialMainPageDelay: Long = 0L

    /** Delay in milliseconds between sequential homepage requests when scrolling. Used if [sequentialMainPage] is true. */
    open var sequentialMainPageScrollDelay: Long = 0L

    /** Timestamp (Unix milliseconds) of the last homepage request. */
    var lastHomepageRequest: Long = 0L

    /** Primary language code (ISO 639-1) of the provider, e.g., "en". */
    open var lang = "en" // ISO_639_1 check SubtitleHelper

    /** If true, links can be loaded instantly as they are stored directly in the `data` string of [LoadResponse]. */
    open val instantLinkLoading = false

    /** If false, links from this provider may not work with Chromecast (e.g., if they require special referers). */
    open val hasChromecastSupport = true

    /** If false, links from this provider might not be downloadable (e.g., if all links are encrypted). */
    open val hasDownloadSupport = true

    /** If true, this provider relies on WebView functionality. May be disabled if WebView is unavailable. */
    open val usesWebView = false

    /** The filename of the plugin this provider belongs to. Set by the plugin system. */
    var sourcePlugin: String? = null

    /** If true, this provider has a main page (homepage) implementation. */
    open val hasMainPage = false
    /** If true, this provider supports quick search functionality. */
    open val hasQuickSearch = false

    /**
     * Timeout in milliseconds for the `loadLinks` function.
     * Providers can override this to request longer timeouts for complex extractions.
     * This is a hint and may not be strictly respected if the requested timeout is excessively long.
     */
    open val loadLinksTimeoutMs : Long? = null

    /**
     * Timeout in milliseconds for the `getMainPage` function.
     * This is a hint and may not be strictly respected for very long requests.
     */
    open val getMainPageTimeoutMs : Long? = null

    /**
     * Timeout in milliseconds for the `search` function.
     * This is a hint and may not be strictly respected for very long requests.
     */
    open val searchTimeoutMs : Long? = null

    /**
     * Timeout in milliseconds for the `quickSearch` function.
     * This is a hint and may not be strictly respected for very long requests.
     */
    open val quickSearchTimeoutMs : Long? = null

    /**
     * Timeout in milliseconds for the `load` (details page) function.
     * This is a hint and may not be strictly respected for very long requests.
     */
    open val loadTimeoutMs : Long? = null


    /**
     * A set of [SyncIdName] indicating which external ID types (e.g., IMDb, MAL) this provider
     * can use to fetch a page URL via [getLoadUrl].
     */
    open val supportedSyncNames = setOf<SyncIdName>()

    /** The types of media this provider supports (e.g., Movie, TvSeries, Anime). */
    open val supportedTypes = setOf(
        TvType.Movie,
        TvType.TvSeries,
        TvType.Cartoon,
        TvType.Anime,
        TvType.OVA,
    )

    /** Indicates the VPN status requirement for this provider. */
    open val vpnStatus = VPNStatus.None
    /** The type of provider (e.g., DirectProvider, MetaProvider). */
    open val providerType = ProviderType.DirectProvider

    /** List of [MainPageData] defining the structure of the provider's homepage. */
    open val mainPage = listOf(MainPageData("", "", false))

    /**
     * Returns a list of setting definitions for this provider.
     * These settings can be configured by the user in the UI.
     * The 'context' parameter is provided if Android-specific resources (like string resources)
     * are needed for setting names/descriptions, though direct string literals are also common.
     *
     * @param context Optional platform-specific context (e.g., Android Context). Can be null.
     *                Providers should ideally not rely heavily on this for KMP compatibility.
     * @return A list of [SettingDefinition] objects, or null/empty list if no settings are available.
     *         Return an empty list if settings are supported but none are currently defined.
     *         Return null if settings are not supported at all by this provider.
     */
    @Prerelease // This is a new API feature for providers
    open fun getSettings(context: Any? = null): List<SettingDefinition>? {
        return null // Default implementation: no settings
    }

    /**
     * Fetches data for the provider's main page (homepage).
     * @param page The page number to fetch (for pagination).
     * @param request The [MainPageRequest] containing details about the section to load.
     * @return A [HomePageResponse] containing the fetched data, or null on failure.
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun getMainPage(
        page: Int,
        request: MainPageRequest,
    ): HomePageResponse? {
        throw NotImplementedError()
    }

    /**
     * Performs a search query on the provider.
     * @param query The search string.
     * @return A list of [SearchResponse] items, or null on failure.
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun search(query: String): List<SearchResponse>? {
        throw NotImplementedError()
    }

    /**
     * Performs a quick search, typically returning fewer results or less detail than [search].
     * @param query The search string.
     * @return A list of [SearchResponse] items, or null on failure.
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun quickSearch(query: String): List<SearchResponse>? {
        throw NotImplementedError()
    }

    /**
     * Loads detailed information for a specific media item.
     * @param url The URL of the media item, usually obtained from a [SearchResponse].
     * @return A [LoadResponse] containing detailed media information, or null on failure.
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun load(url: String): LoadResponse? {
        throw NotImplementedError()
    }

    /**
     * A background job that can run while a link is playing.
     * Useful for tasks like polling to keep links alive (e.g., sflix).
     * May be updated to include player timestamps or other context in the future.
     * @param extractorData Optional data string specific to the extractor, often from [ExtractorLink.extractorData].
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun extractorVerifierJob(extractorData: String?) {
        throw NotImplementedError()
    }

    /**
     * Loads playback links and subtitles for a given media item.
     * @param data The data URL or identifier for the media, usually from [LoadResponse.dataUrl].
     * @param isCasting True if links are being loaded for Chromecast playback.
     * @param subtitleCallback A callback function to be invoked for each [SubtitleFile] found.
     * @param callback A callback function to be invoked for each [ExtractorLink] found.
     * @return True if the method executed successfully (even if no links were found), false otherwise.
     * @throws NotImplementedError if not overridden by the provider.
     */
    // @WorkerThread
    open suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        throw NotImplementedError()
    }

    /**
     * Provides an OkHttp [Interceptor] that can be used for video playback requests.
     * Useful for adding custom headers or modifying requests for specific extractors.
     * @param extractorLink The [ExtractorLink] for which the interceptor is requested.
     * @return An [Interceptor] instance, or null if no special interceptor is needed.
     */
    open fun getVideoInterceptor(extractorLink: ExtractorLink): Interceptor? {
        return null
    }

    /**
     * Retrieves the provider-specific URL for a media item based on an external ID (e.g., IMDb, MAL).
     * This is used to navigate to a provider's page from an external ID.
     * The provider must declare support for the given [SyncIdName] in [supportedSyncNames].
     * @param name The [SyncIdName] indicating the type of the external ID.
     * @param id The external ID string.
     * @return The provider-specific URL for the media item, or null if not found or not supported.
     */
    open suspend fun getLoadUrl(name: SyncIdName, id: String): String? {
        return null
    }
}

/**
 * Decodes a Base64 encoded string using ISO-8859-1 charset.
 * @param string The Base64 encoded string.
 * @return The decoded string.
 */
fun base64Decode(string: String): String {
    return String(base64DecodeArray(string), Charsets.ISO_8859_1)
}

/**
 * Decodes a Base64 encoded string into a ByteArray.
 * @param string The Base64 encoded string.
 * @return The decoded ByteArray.
 */
@OptIn(ExperimentalEncodingApi::class)
fun base64DecodeArray(string: String): ByteArray {
    return Base64.decode(string)
}

/**
 * Encodes a ByteArray into a Base64 string.
 * @param array The ByteArray to encode.
 * @return The Base64 encoded string.
 */
@OptIn(ExperimentalEncodingApi::class)
fun base64Encode(array: ByteArray): String {
    return Base64.encode(array)
}

/**
 * Fixes a relative URL by prepending the provider's `mainUrl` if necessary.
 * Returns null if the input URL is null or empty.
 * @receiver The [MainAPI] instance providing the `mainUrl`.
 * @param url The URL to fix.
 * @return The absolute URL, or null if the input was null/empty.
 */
fun MainAPI.fixUrlNull(url: String?): String? {
    if (url.isNullOrEmpty()) {
        return null
    }
    return fixUrl(url)
}

/**
 * Fixes a relative URL by prepending the provider's `mainUrl` if necessary.
 * Handles URLs starting with "//" by prepending "https:".
 * If the URL already starts with "http", or is a JSON object/array, it's returned servicio.
 * @receiver The [MainAPI] instance providing the `mainUrl`.
 * @param url The URL to fix.
 * @return The absolute URL.
 */
fun MainAPI.fixUrl(url: String): String {
    if (url.startsWith("http") ||
        // Do not fix JSON objects and arrays when passed as urls.
        url.startsWith("{\"") || url.startsWith("[")
    ) {
        return url
    }
    if (url.isEmpty()) {
        return ""
    }

    val startsWithNoHttp = url.startsWith("//")
    if (startsWithNoHttp) {
        return "https:$url"
    } else {
        if (url.startsWith('/')) {
            return mainUrl + url
        }
        return "$mainUrl/$url"
    }
}

/**
 * Sorts a set of [ExtractorLink]s by quality in descending order.
 * @param urls The set of [ExtractorLink]s to sort.
 * @return A list of [ExtractorLink]s sorted by quality.
 */
fun sortUrls(urls: Set<ExtractorLink>): List<ExtractorLink> {
    return urls.sortedBy { t -> -t.quality }
}

/**
 * Capitalizes the first letter of a string.
 * @param str The string to capitalize.
 * @return The capitalized string. If the input is null, behavior depends on [capitalizeStringNullable].
 * @see capitalizeStringNullable
 */
fun capitalizeString(str: String): String {
    return capitalizeStringNullable(str) ?: str
}

/**
 * Capitalizes the first letter of a nullable string.
 * @param str The nullable string to capitalize.
 * @return The capitalized string, or null if the input was null.
 */
fun capitalizeStringNullable(str: String?): String? {
    if (str == null)
        return null
    return try {
        str.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    } catch (e: Exception) {
        str
    }
}

/**
 * Fixes the casing of a title string by capitalizing the first letter of each word.
 * @param str The title string to fix.
 * @return The title string with each word capitalized.
 */
fun fixTitle(str: String): String {
    return str.split(" ").joinToString(" ") {
        it.lowercase()
            .replaceFirstChar { char -> if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else it }
    }
}

/**
 * Gets a Rhino JavaScript context, ensuring it's initialized on the main thread.
 * The context is set to interpreted mode.
 * @return An initialized Rhino [org.mozilla.javascript.Context].
 */
suspend fun getRhinoContext(): org.mozilla.javascript.Context {
    return Coroutines.mainWork {
        val rhino = org.mozilla.javascript.Context.enter()
        rhino.initSafeStandardObjects()
        rhino.setInterpretedMode(true)
        rhino
    }
}

/**
 * Extracts an IMDb ID (e.g., "tt1234567") from an IMDb URL.
 * @param url The IMDb URL string.
 * @return The extracted IMDb ID, or null if not found.
 * @see imdbUrlToIdNullable
 */
fun imdbUrlToId(url: String): String? {
    return Regex("/title/(tt[0-9]*)").find(url)?.groupValues?.get(1)
        ?: Regex("tt[0-9]{5,}").find(url)?.groupValues?.get(0)
}

/**
 * Extracts an IMDb ID from a nullable IMDb URL string.
 * @param url The nullable IMDb URL string.
 * @return The extracted IMDb ID, or null if the URL is null or ID is not found.
 * @see imdbUrlToId
 */
fun imdbUrlToIdNullable(url: String?): String? {
    if (url == null) return null
    return imdbUrlToId(url)
}

/**
 * Enum defining the type of an API provider.
 */
enum class ProviderType {
    /** Provider that fetches metadata from third-party sites like IMDb or TMDB. */
    MetaProvider,
    /** Provider that sources all its data directly from its own site. */
    DirectProvider,
}

/** Enum defining VPN status requirements for a provider. */
enum class VPNStatus {
    /** VPN is not required. */
    None,
    /** VPN might be needed for optimal access or to bypass restrictions. */
    MightBeNeeded,
    /** VPN is recommended or required, typically for torrent providers. */
    Torrent,
}

/** Enum defining the airing status of a TV show. */
enum class ShowStatus {
    /** The show has finished airing all its episodes. */
    Completed,
    /** The show is currently airing new episodes. */
    Ongoing,
}

/**
 * Enum representing the audio status of a media item, typically for anime.
 * @property id An integer identifier for the status.
 */
enum class DubStatus(val id: Int) {
    /** Status is not specified or not applicable. */
    None(-1),
    /** The media is dubbed in the primary language. */
    Dubbed(1),
    /** The media is subbed (has subtitles) in the primary language. */
    Subbed(0),
}

/**
 * Enum representing the type of media.
 * @param value An internal integer representation (currently unused in constructor).
 */
@Suppress("UNUSED_PARAMETER")
enum class TvType(value: Int?) {
    Movie(1),
    AnimeMovie(2),
    TvSeries(3),
    Cartoon(4),
    Anime(5),
    OVA(6),
    Torrent(7),
    Documentary(8),
    AsianDrama(9),
    Live(10),
    NSFW(11),
    Others(12),
    Music(13),
    AudioBook(14),

    /** Indicates that the media type requires custom player interaction and won't use the built-in player. */
    CustomMedia(15),

    Audio(16),
    Podcast(17),
}

/**
 * Enum defining modes for automatic plugin downloading.
 * @property value Integer representation of the mode.
 */
enum class AutoDownloadMode(val value: Int) {
    /** Automatic downloads are disabled. */
    Disable(0),
    /** Download plugins based on selected language filters. */
    FilterByLang(1),
    /** Download all available plugins. */
    All(2),
    /** Download only plugins marked as NSFW. */
    NsfwOnly(3);

    companion object {
        /**
         * Gets an [AutoDownloadMode] enum from its integer value.
         * @param value The integer value of the mode.
         * @return The corresponding [AutoDownloadMode], or null if not found.
         */
        infix fun getEnum(value: Int): AutoDownloadMode? =
            entries.firstOrNull { it.value == value }
    }
}

/**
 * Checks if the [TvType] is a movie-like type.
 * @return True if the type is [TvType.AnimeMovie], [TvType.Live], [TvType.Movie], or [TvType.Torrent]; false otherwise.
 */
fun TvType.isMovieType(): Boolean {
    return when (this) {
        TvType.AnimeMovie,
        TvType.Live,
        TvType.Movie,
        TvType.Torrent -> true

        else -> false
    }
}

/**
 * Checks if the [TvType] is an audio-based type.
 * @return True if the type is [TvType.Audio], [TvType.AudioBook], [TvType.Music], or [TvType.Podcast]; false otherwise.
 */
fun TvType.isAudioType(): Boolean {
    return when (this) {
        TvType.Audio,
        TvType.AudioBook,
        TvType.Music,
        TvType.Podcast -> true

        else -> false
    }
}

/**
 * Checks if the [TvType] is a live stream.
 * @return True if the type is [TvType.Live]; false otherwise.
 */
fun TvType.isLiveStream(): Boolean {
    return this == TvType.Live
}

/**
 * Checks if the [TvType] typically has an anime-style opening sequence.
 * @return True if the type is [TvType.Anime] or [TvType.OVA]; false otherwise.
 */
fun TvType.isAnimeOp(): Boolean {
    return this == TvType.Anime || this == TvType.OVA
}

/**
 * Represents a subtitle file.
 * @property lang The language code (ISO 639-1 or similar) of the subtitle.
 * @property url The URL from which the subtitle file can be downloaded or loaded.
 */
data class SubtitleFile(val lang: String, val url: String)

/**
 * Represents the response for a homepage request.
 * @property items A list of [HomePageList] items, each representing a section on the homepage.
 * @property hasNext True if there are more pages of homepage content available for pagination.
 */
data class HomePageResponse
@Deprecated("Use newHomePageResponse method", level = DeprecationLevel.WARNING)
constructor(
    val items: List<HomePageList>,
    val hasNext: Boolean = false
)

/**
 * Represents a list of items for a section on the homepage.
 * @property name The display name of the section (e.g., "Trending Movies").
 * @property list A list of [SearchResponse] items to be displayed in this section.
 * @property isHorizontalImages If true, items in this section should be displayed with horizontal image cards. Defaults to false.
 */
data class HomePageList(
    val name: String,
    var list: List<SearchResponse>,
    val isHorizontalImages: Boolean = false
)

/**
 * Enum representing the quality of a search result, often related to video release types.
 * See [Movie release types](https://en.wikipedia.org/wiki/Pirated_movie_release_types).
 * @param value An internal integer representation (currently unused in constructor).
 */
@Suppress("UNUSED_PARAMETER")
enum class SearchQuality(value: Int?) {
    Cam(1),
    CamRip(2),
    HdCam(3),
    Telesync(4), // TS
    WorkPrint(5),
    Telecine(6), // TC
    HQ(7),
    HD(8),
    HDR(9), // high dynamic range
    BlueRay(10),
    DVD(11),
    SD(12),
    FourK(13),
    UHD(14),
    SDR(15), // standard dynamic range
    WebRip(16)
}

/**
 * Converts a string representation of quality (e.g., "HD", "CamRip") to a [SearchQuality] enum.
 * @param string The string to convert.
 * @return The corresponding [SearchQuality] enum, or null if no match is found.
 */
fun getQualityFromString(string: String?): SearchQuality? {
    //Add anything to here if you find a site that uses some specific naming convention
    val check = (string ?: return null).trim().lowercase().replace(" ", "")

    return when (check) {
        "cam" -> SearchQuality.Cam
        "camrip" -> SearchQuality.CamRip
        "hdcam" -> SearchQuality.HdCam
        "hdtc" -> SearchQuality.HdCam
        "hdts" -> SearchQuality.HdCam
        "highquality" -> SearchQuality.HQ
        "hq" -> SearchQuality.HQ
        "highdefinition" -> SearchQuality.HD
        "hdrip" -> SearchQuality.HD
        "hd" -> SearchQuality.HD
        "hdtv" -> SearchQuality.HD
        "rip" -> SearchQuality.CamRip
        "telecine" -> SearchQuality.Telecine
        "tc" -> SearchQuality.Telecine
        "telesync" -> SearchQuality.Telesync
        "ts" -> SearchQuality.Telesync
        "dvd" -> SearchQuality.DVD
        "dvdrip" -> SearchQuality.DVD
        "dvdscr" -> SearchQuality.DVD
        "blueray" -> SearchQuality.BlueRay
        "bluray" -> SearchQuality.BlueRay
        "blu" -> SearchQuality.BlueRay
        "fhd" -> SearchQuality.HD
        "br" -> SearchQuality.BlueRay
        "standard" -> SearchQuality.SD
        "sd" -> SearchQuality.SD
        "4k" -> SearchQuality.FourK
        "uhd" -> SearchQuality.UHD // may also be 4k or 8k
        "blue" -> SearchQuality.BlueRay
        "wp" -> SearchQuality.WorkPrint
        "workprint" -> SearchQuality.WorkPrint
        "webrip" -> SearchQuality.WebRip
        "webdl" -> SearchQuality.WebRip
        "web" -> SearchQuality.WebRip
        "hdr" -> SearchQuality.HDR
        "sdr" -> SearchQuality.SDR
        else -> null
    }
}


/**
 * Updates a URL to use the scheme, host, and port of the provider's `mainUrl`.
 * This is useful for APIs that use `mainUrl` as a prefix for loading content,
 * allowing clone sites to correctly redirect paths.
 *
 * See [URI syntax](https://en.wikipedia.org/wiki/Uniform_Resource_Identifier) for details.
 *
 * @receiver The [MainAPI] instance providing the base `mainUrl`.
 * @param url The original URL to update.
 * @return The updated URL using the provider's `mainUrl` components, or the original URL on error.
 */
fun MainAPI.updateUrl(url: String): String {
    try {
        val original = URI(url)
        val updated = URI(mainUrl)

        // URI(String scheme, String userInfo, String host, int port, String path, String query, String fragment)
        return URI(
            updated.scheme,
            original.userInfo,
            updated.host,
            updated.port,
            original.path,
            original.query,
            original.fragment
        ).toString()
    } catch (t: Throwable) {
        logError(t)
        return url
    }
}

/**
 * Base interface for search results.
 * @property name The primary name or title of the search result.
 * @property url The URL to load more details for this result.
 * @property apiName The name of the API provider that returned this result.
 * @property type The [TvType] of the media (e.g., Movie, TvSeries). Can be null.
 * @property posterUrl Optional URL for the poster image.
 * @property posterHeaders Optional map of headers for fetching the poster image.
 * @property id Optional unique identifier for the result.
 * @property quality Optional [SearchQuality] indicating the quality of the media.
 */
interface SearchResponse {
    val name: String
    val url: String
    val apiName: String
    var type: TvType?
    var posterUrl: String?
    var posterHeaders: Map<String, String>?
    var id: Int?
    var quality: SearchQuality?
}

/**
 * Factory function to create a [TorrentSearchResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the torrent.
 * @param url The URL to the torrent details or magnet link.
 * @param type The [TvType], defaults to [TvType.Torrent].
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @param initializer A lambda to further initialize the [TorrentSearchResponse] properties.
 * @return An initialized [TorrentSearchResponse].
 */
fun MainAPI.newTorrentSearchResponse(
    name: String,
    url: String,
    type: TvType = TvType.Torrent,
    fix: Boolean = true,
    initializer: TorrentSearchResponse.() -> Unit = { },
): TorrentSearchResponse {
    @Suppress("DEPRECATION")
    val builder = TorrentSearchResponse(
        name = name,
        url = if (fix) fixUrl(url) else url,
        apiName = this.name,
        type = type,
        // The initializer will handle this
        posterUrl = null
    )
    builder.initializer()
    return builder
}

/**
 * Factory function to create a [MovieSearchResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the movie.
 * @param url The URL to the movie details.
 * @param type The [TvType], defaults to [TvType.Movie].
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @param initializer A lambda to further initialize the [MovieSearchResponse] properties.
 * @return An initialized [MovieSearchResponse].
 */
fun MainAPI.newMovieSearchResponse(
    name: String,
    url: String,
    type: TvType = TvType.Movie,
    fix: Boolean = true,
    initializer: MovieSearchResponse.() -> Unit = { },
): MovieSearchResponse {
    @Suppress("DEPRECATION")
    val builder = MovieSearchResponse(name, if (fix) fixUrl(url) else url, this.name, type)
    builder.initializer()

    return builder
}

/**
 * Factory function to create a [LiveSearchResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the live stream.
 * @param url The URL to the live stream details.
 * @param type The [TvType], defaults to [TvType.Live].
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @param initializer A lambda to further initialize the [LiveSearchResponse] properties.
 * @return An initialized [LiveSearchResponse].
 */
fun MainAPI.newLiveSearchResponse(
    name: String,
    url: String,
    type: TvType = TvType.Live,
    fix: Boolean = true,
    initializer: LiveSearchResponse.() -> Unit = { },
): LiveSearchResponse {
    @Suppress("DEPRECATION")
    val builder = LiveSearchResponse(
        name = name,
        url = if (fix) fixUrl(url) else url,
        apiName = this.name,
        type = type
    )
    builder.initializer()
    return builder
}

/**
 * Factory function to create a [TvSeriesSearchResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the TV series.
 * @param url The URL to the TV series details.
 * @param type The [TvType], defaults to [TvType.TvSeries].
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @param initializer A lambda to further initialize the [TvSeriesSearchResponse] properties.
 * @return An initialized [TvSeriesSearchResponse].
 */
fun MainAPI.newTvSeriesSearchResponse(
    name: String,
    url: String,
    type: TvType = TvType.TvSeries,
    fix: Boolean = true,
    initializer: TvSeriesSearchResponse.() -> Unit = { },
): TvSeriesSearchResponse {
    @Suppress("DEPRECATION")
    val builder = TvSeriesSearchResponse(name, if (fix) fixUrl(url) else url, this.name, type)
    builder.initializer()

    return builder
}

/**
 * Factory function to create an [AnimeSearchResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the anime.
 * @param url The URL to the anime details.
 * @param type The [TvType], defaults to [TvType.Anime].
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @param initializer A lambda to further initialize the [AnimeSearchResponse] properties.
 * @return An initialized [AnimeSearchResponse].
 */
fun MainAPI.newAnimeSearchResponse(
    name: String,
    url: String,
    type: TvType = TvType.Anime,
    fix: Boolean = true,
    initializer: AnimeSearchResponse.() -> Unit = { },
): AnimeSearchResponse {
    @Suppress("DEPRECATION")
    val builder = AnimeSearchResponse(name, if (fix) fixUrl(url) else url, this.name, type)
    builder.initializer()

    return builder
}

/**
 * Extension function to add quality information to a [SearchResponse].
 * @param quality A string representation of the quality (e.g., "HD", "CAM").
 */
fun SearchResponse.addQuality(quality: String) {
    this.quality = getQualityFromString(quality)
}

/**
 * Extension function to add a poster URL and optional headers to a [SearchResponse].
 * @param url The URL of the poster image. Can be null.
 * @param headers Optional map of HTTP headers for fetching the poster.
 */
fun SearchResponse.addPoster(url: String?, headers: Map<String, String>? = null) {
    this.posterUrl = url
    this.posterHeaders = headers
}

/**
 * Extension function to add a poster URL and optional headers to a [LoadResponse].
 * @param url The URL of the poster image. Can be null.
 * @param headers Optional map of HTTP headers for fetching the poster.
 */
fun LoadResponse.addPoster(url: String?, headers: Map<String, String>? = null) {
    this.posterUrl = url
    this.posterHeaders = headers
}

/** Enum representing the role of an actor in a media production. */
enum class ActorRole {
    Main,
    Supporting,
    Background,
}

/**
 * Represents an actor's personal information.
 * @property name The name of the actor.
 * @property image Optional URL to the actor's image.
 */
data class Actor(
    val name: String,
    val image: String? = null,
)

/**
 * Represents an actor's role in a media production, including voice actor information if applicable.
 * @property actor The [Actor] object containing personal information.
 * @property role Optional [ActorRole] (e.g., Main, Supporting).
 * @property roleString Optional string describing the role (e.g., character name).
 * @property voiceActor Optional [Actor] object for the voice actor, if applicable (e.g., for animations).
 */
data class ActorData(
    val actor: Actor,
    val role: ActorRole? = null,
    val roleString: String? = null,
    val voiceActor: Actor? = null,
)

/**
 * Data class for anime search results, extending [SearchResponse].
 * @see newAnimeSearchResponse
 */
data class AnimeSearchResponse
@Deprecated("Use newAnimeSearchResponse", level = DeprecationLevel.WARNING)
constructor(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override var type: TvType? = null,

    override var posterUrl: String? = null,
    var year: Int? = null,
    var dubStatus: EnumSet<DubStatus>? = null,

    var otherName: String? = null,
    var episodes: MutableMap<DubStatus, Int> = mutableMapOf(),

    override var id: Int? = null,
    override var quality: SearchQuality? = null,
    override var posterHeaders: Map<String, String>? = null,
) : SearchResponse

/** Adds a dub status and optionally the number of episodes for that status to an [AnimeSearchResponse]. */
fun AnimeSearchResponse.addDubStatus(status: DubStatus, episodes: Int? = null) {
    this.dubStatus = dubStatus?.also { it.add(status) } ?: EnumSet.of(status)
    if (this.type?.isMovieType() != true)
        if (episodes != null && episodes > 0)
            this.episodes[status] = episodes
}

/** Convenience function to add dub status based on a boolean flag. */
fun AnimeSearchResponse.addDubStatus(isDub: Boolean, episodes: Int? = null) {
    addDubStatus(if (isDub) DubStatus.Dubbed else DubStatus.Subbed, episodes)
}

/** Adds dubbed status with the specified number of episodes. */
fun AnimeSearchResponse.addDub(episodes: Int?) {
    if (episodes == null || episodes <= 0) return
    addDubStatus(DubStatus.Dubbed, episodes)
}

/** Adds subbed status with the specified number of episodes. */
fun AnimeSearchResponse.addSub(episodes: Int?) {
    if (episodes == null || episodes <= 0) return
    addDubStatus(DubStatus.Subbed, episodes)
}

/** Adds both dubbed and subbed statuses with their respective episode counts. */
fun AnimeSearchResponse.addDubStatus(
    dubExist: Boolean,
    subExist: Boolean,
    dubEpisodes: Int? = null,
    subEpisodes: Int? = null
) {
    if (dubExist)
        addDubStatus(DubStatus.Dubbed, dubEpisodes)

    if (subExist)
        addDubStatus(DubStatus.Subbed, subEpisodes)
}

/** Adds dub status based on a string containing "(dub)" or "(sub)". */
fun AnimeSearchResponse.addDubStatus(status: String, episodes: Int? = null) {
    if (status.contains("(dub)", ignoreCase = true)) {
        addDubStatus(DubStatus.Dubbed, episodes)
    } else if (status.contains("(sub)", ignoreCase = true)) {
        addDubStatus(DubStatus.Subbed, episodes)
    }
}

/**
 * Data class for torrent search results, extending [SearchResponse].
 * @see newTorrentSearchResponse
 */
data class TorrentSearchResponse
@Deprecated("Use newTorrentSearchResponse", level = DeprecationLevel.WARNING)
constructor(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override var type: TvType?,

    override var posterUrl: String? = null,
    override var id: Int? = null,
    override var quality: SearchQuality? = null,
    override var posterHeaders: Map<String, String>? = null,
) : SearchResponse

/**
 * Data class for movie search results, extending [SearchResponse].
 * @see newMovieSearchResponse
 */
data class MovieSearchResponse
@Deprecated("Use newMovieSearchResponse", level = DeprecationLevel.WARNING)
constructor(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override var type: TvType? = null,

    override var posterUrl: String? = null,
    var year: Int? = null,
    override var id: Int? = null,
    override var quality: SearchQuality? = null,
    override var posterHeaders: Map<String, String>? = null
) : SearchResponse

/**
 * Data class for live stream search results, extending [SearchResponse].
 * @see newLiveSearchResponse
 */
data class LiveSearchResponse
@Deprecated("Use newLiveSearchResponse", level = DeprecationLevel.WARNING)
constructor(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override var type: TvType? = null,

    override var posterUrl: String? = null,
    override var id: Int? = null,
    override var quality: SearchQuality? = null,
    override var posterHeaders: Map<String, String>? = null,
    var lang: String? = null,
) : SearchResponse

/**
 * Data class for TV series search results, extending [SearchResponse].
 * @see newTvSeriesSearchResponse
 */
data class TvSeriesSearchResponse
@Deprecated("Use newTvSeriesSearchResponse", level = DeprecationLevel.WARNING)
constructor(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override var type: TvType? = null,

    override var posterUrl: String? = null,
    var year: Int? = null,
    var episodes: Int? = null,
    override var id: Int? = null,
    override var quality: SearchQuality? = null,
    override var posterHeaders: Map<String, String>? = null,
) : SearchResponse

/**
 * Represents data for a trailer.
 * @property extractorUrl The URL from which the trailer video can be extracted or played directly.
 * @property referer Optional referer URL for the network request.
 * @property raw If true, [extractorUrl] is a direct link to the video file. If false, it needs extraction.
 * @property headers Optional map of HTTP headers for fetching the trailer.
 */
data class TrailerData(
    val extractorUrl: String,
    val referer: String?,
    val raw: Boolean,
    val headers: Map<String, String> = mapOf(),
    // var mirrors: List<ExtractorLink>,
    // var subtitles: List<SubtitleFile> = emptyList(),
)

/**
 * Base interface for detailed media load responses.
 * Contains common properties for movies, TV series, anime, etc.
 */
interface LoadResponse {
    /** The primary name or title of the media. */
    var name: String
    /** The original URL used to load this media item. */
    var url: String
    /** The name of the API provider that supplied this data. */
    var apiName: String
    /** The [TvType] of the media. */
    var type: TvType
    /** Optional URL for the poster image. */
    var posterUrl: String?
    /** Optional year of release or first airing. */
    var year: Int?
    /** Optional plot summary or description. */
    var plot: String?
    /** Optional rating, typically on a scale of 0-10000. */
    var rating: Int? // 0-10000
    /** Optional list of genre tags. */
    var tags: List<String>?
    /** Optional duration in minutes. */
    var duration: Int? // in minutes
    /** Mutable list of [TrailerData] for the media. */
    var trailers: MutableList<TrailerData>

    /** Optional list of recommended [SearchResponse] items. */
    var recommendations: List<SearchResponse>?
    /** Optional list of [ActorData] for cast members. */
    var actors: List<ActorData>?
    /** True if the media is not yet released or aired. */
    var comingSoon: Boolean
    /** Mutable map for storing synchronization IDs from various services (e.g., MAL ID, IMDb ID). */
    var syncData: MutableMap<String, String>
    /** Optional map of HTTP headers for fetching the poster image. */
    var posterHeaders: Map<String, String>?
    /** Optional URL for a background poster or fanart image. */
    var backgroundPosterUrl: String?
    /** Optional content rating string (e.g., "PG-13", "R"). */
    var contentRating: String?

    companion object {
        /** Prefix for MyAnimeList ID in [syncData]. */
        var malIdPrefix = "" //malApi.idPrefix
        /** Prefix for AniList ID in [syncData]. */
        var aniListIdPrefix = "" //aniListApi.idPrefix
        /** Prefix for Simkl ID composite data in [syncData]. */
        var simklIdPrefix = "" //simklApi.idPrefix
        /** Global flag to enable or disable trailer loading. */
        var isTrailersEnabled = true

        /**
         * Adds an external ID from a specific database service to a composite ID string.
         * The composite ID string is a JSON map storing multiple external IDs.
         * @param idString The existing composite ID string (JSON map), or null.
         * @param database The [SimklSyncServices] enum representing the database (e.g., IMDb, TMDB).
         * @param id The external ID to add. If null, [idString] is returned unchanged.
         * @return The updated composite ID string (JSON map), or null if [id] was null and [idString] was null.
         */
        fun addIdToString(idString: String?, database: SimklSyncServices, id: String?): String? {
            if (id == null) return idString
            return (readIdFromString(idString) + mapOf(database to id)).toJson()
        }

        /**
         * Reads a composite ID string (JSON map) and returns a map of [SimklSyncServices] to their respective IDs.
         * @param idString The composite ID string to parse.
         * @return A map of database services to their IDs. Returns an empty map if parsing fails or [idString] is null.
         */
        fun readIdFromString(idString: String?): Map<SimklSyncServices, String> {
            return tryParseJson(idString) ?: return emptyMap()
        }

        /** Checks if the [LoadResponse] represents a movie-like type. */
        fun LoadResponse.isMovie(): Boolean {
            return this.type.isMovieType() || this is MovieLoadResponse
        }

        /** Adds a list of actor names to the [LoadResponse]. Each actor will have no image or specific role. */
        @JvmName("addActorNames")
        fun LoadResponse.addActors(actors: List<String>?) {
            this.actors = actors?.map { ActorData(Actor(it)) }
        }

        /** Adds a list of actors with their role/character string to the [LoadResponse]. */
        @JvmName("addActors")
        fun LoadResponse.addActors(actors: List<Pair<Actor, String?>>?) {
            this.actors = actors?.map { (actor, role) -> ActorData(actor, roleString = role) }
        }

        /** Adds a list of actors with their [ActorRole] to the [LoadResponse]. */
        @JvmName("addActorsRole")
        fun LoadResponse.addActors(actors: List<Pair<Actor, ActorRole?>>?) {
            this.actors = actors?.map { (actor, role) -> ActorData(actor, role = role) }
        }

        /**
         * Internal helper to add an ID from a specific service to the Simkl composite ID.
         */
        private fun LoadResponse.addSimklId(
            database: SimklSyncServices,
            id: String?
        ) {
            normalSafeApiCall {
                this.syncData[simklIdPrefix] =
                    addIdToString(this.syncData[simklIdPrefix], database, id)
                        ?: return@normalSafeApiCall
            }
        }

        /** Adds a list of actors (without roles) to the [LoadResponse]. */
        @JvmName("addActorsOnly")
        fun LoadResponse.addActors(actors: List<Actor>?) {
            this.actors = actors?.map { actor -> ActorData(actor) }
        }

        /** Retrieves the MyAnimeList ID from [syncData]. */
        fun LoadResponse.getMalId(): String? {
            return this.syncData[malIdPrefix]
        }

        /** Retrieves the AniList ID from [syncData]. */
        fun LoadResponse.getAniListId(): String? {
            return this.syncData[aniListIdPrefix]
        }

        /** Retrieves the IMDb ID from the Simkl composite ID in [syncData]. */
        fun LoadResponse.getImdbId(): String? {
            return normalSafeApiCall {
                readIdFromString(this.syncData[simklIdPrefix])[SimklSyncServices.Imdb]
            }
        }

        /** Retrieves the TMDb ID from the Simkl composite ID in [syncData]. */
        fun LoadResponse.getTMDbId(): String? {
            return normalSafeApiCall {
                readIdFromString(this.syncData[simklIdPrefix])[SimklSyncServices.Tmdb]
            }
        }

        /** Adds a MyAnimeList ID to [syncData] and also to the Simkl composite ID. */
        fun LoadResponse.addMalId(id: Int?) {
            this.syncData[malIdPrefix] = (id ?: return).toString()
            this.addSimklId(SimklSyncServices.Mal, id.toString())
        }

        /** Adds an AniList ID to [syncData] and also to the Simkl composite ID. */
        fun LoadResponse.addAniListId(id: Int?) {
            this.syncData[aniListIdPrefix] = (id ?: return).toString()
            this.addSimklId(SimklSyncServices.AniList, id.toString())
        }

        /** Adds a Simkl ID to the Simkl composite ID in [syncData]. */
        fun LoadResponse.addSimklId(id: Int?) {
            this.addSimklId(SimklSyncServices.Simkl, id.toString())
        }

        /** Adds an IMDb ID (extracted from a URL) to the Simkl composite ID in [syncData]. */
        fun LoadResponse.addImdbUrl(url: String?) {
            addImdbId(imdbUrlToIdNullable(url))
        }

        /**
         * Adds a single trailer to the [LoadResponse].
         * @param trailerUrl The URL of the trailer.
         * @param referer Optional referer for the trailer request.
         * @param addRaw If true, treats [trailerUrl] as a direct video link. Otherwise, it might need extraction.
         */
        @Suppress("RedundantSuspendModifier")
        suspend fun LoadResponse.addTrailer(
            trailerUrl: String?,
            referer: String? = null,
            addRaw: Boolean = false
        ) {
            if (!isTrailersEnabled || trailerUrl.isNullOrBlank()) return
            this.trailers.add(TrailerData(trailerUrl, referer, addRaw))
            /*val links = arrayListOf<ExtractorLink>()
            val subs = arrayListOf<SubtitleFile>()
            if (!loadExtractor(
                    trailerUrl,
                    referer,
                    { subs.add(it) },
                    { links.add(it) }) && addRaw
            ) {
                this.trailers.add(
                    TrailerData(
                        listOf(
                            ExtractorLink(
                                "",
                                "Trailer",
                                trailerUrl,
                                referer ?: "",
                                Qualities.Unknown.value,
                                trailerUrl.contains(".m3u8")
                            )
                        ), listOf()
                    )
                )
            } else {
                this.trailers.add(TrailerData(links, subs))
            }*/
        }

        /*
        fun LoadResponse.addTrailer(newTrailers: List<ExtractorLink>) {
            trailers.addAll(newTrailers.map { TrailerData(listOf(it)) })
        }*/

        /**
         * Adds a single trailer with custom headers to the [LoadResponse].
         * @param trailerUrl The URL of the trailer.
         * @param referer Optional referer for the trailer request.
         * @param addRaw If true, treats [trailerUrl] as a direct video link.
         * @param headers Custom HTTP headers for the trailer request.
         */
        @Suppress("RedundantSuspendModifier")
        suspend fun LoadResponse.addTrailer(
            trailerUrl: String?,
            referer: String? = null,
            addRaw: Boolean = false,
            headers: Map<String, String> = mapOf()
        ) {
            if (!isTrailersEnabled || trailerUrl.isNullOrBlank()) return
            this.trailers.add(TrailerData(trailerUrl, referer, addRaw, headers))
        }

        /**
         * Adds a list of trailers to the [LoadResponse].
         * @param trailerUrls A list of trailer URLs.
         * @param referer Optional referer for all trailer requests.
         * @param addRaw If true, treats all URLs as direct video links.
         */
        @Suppress("RedundantSuspendModifier")
        suspend fun LoadResponse.addTrailer(
            trailerUrls: List<String>?,
            referer: String? = null,
            addRaw: Boolean = false
        ) {
            if (!isTrailersEnabled || trailerUrls == null) return
            trailers.addAll(trailerUrls.map { TrailerData(it, referer, addRaw) })
            /*val trailers = trailerUrls.filter { it.isNotBlank() }.amap { trailerUrl ->
                val links = arrayListOf<ExtractorLink>()
                val subs = arrayListOf<SubtitleFile>()
                if (!loadExtractor(
                        trailerUrl,
                        referer,
                        { subs.add(it) },
                        { links.add(it) }) && addRaw
                ) {
                    arrayListOf(
                        ExtractorLink(
                            "",
                            "Trailer",
                            trailerUrl,
                            referer ?: "",
                            Qualities.Unknown.value,
                            trailerUrl.contains(".m3u8")
                        )
                    ) to arrayListOf()
                } else {
                    links to subs
                }
            }.map { (links, subs) -> TrailerData(links, subs) }
            this.trailers.addAll(trailers)*/
        }

        /** Adds an IMDb ID to the Simkl composite ID in [syncData]. (Also marked as TODO for direct IMDb sync). */
        fun LoadResponse.addImdbId(id: String?) {
            // TODO add imdb sync
            this.addSimklId(SimklSyncServices.Imdb, id)
        }

        /** Placeholder for adding a Trakt ID to [syncData]. (Marked as TODO). */
        @Suppress("UNUSED_PARAMETER")
        fun LoadResponse.addTrackId(id: String?) {
            // TODO add trackt sync
        }

        /** Placeholder for adding a Kitsu ID to [syncData]. (Marked as TODO). */
        @Suppress("UNUSED_PARAMETER")
        fun LoadResponse.addkitsuId(id: String?) {
            // TODO add kitsu sync
        }

        /** Adds a TMDb ID to the Simkl composite ID in [syncData]. (Also marked as TODO for direct TMDb sync). */
        fun LoadResponse.addTMDbId(id: String?) {
            // TODO add TMDb sync
            this.addSimklId(SimklSyncServices.Tmdb, id)
        }

        /** Adds a rating to the [LoadResponse] from a string (e.g., "8.5/10" -> 8500). */
        fun LoadResponse.addRating(text: String?) {
            addRating(text.toRatingInt())
        }

        /** Adds a rating (0-10000) to the [LoadResponse]. Validates the range. */
        fun LoadResponse.addRating(value: Int?) {
            if ((value ?: return) < 0 || value > 10000) {
                return
            }
            this.rating = value
        }

        /** Adds duration in minutes to the [LoadResponse] from a string (e.g., "2h 30m", "150m"). */
        fun LoadResponse.addDuration(input: String?) {
            this.duration = getDurationFromString(input) ?: this.duration
        }
    }
}

fun getDurationFromString(input: String?): Int? {
    val cleanInput = input?.trim()?.replace(" ", "") ?: return null
    //Use first as sometimes the text passes on the 2 other Regex, but failed to provide accurate return value
    Regex("(\\d+\\shr)|(\\d+\\shour)|(\\d+\\smin)|(\\d+\\ssec)").findAll(input).let { values ->
        var seconds = 0
        values.forEach {
            val timeText = it.value
            if (timeText.isNotBlank()) {
                val time = timeText.filter { s -> s.isDigit() }.trim().toInt()
                val scale = timeText.filter { s -> !s.isDigit() }.trim()
                //println("Scale: $scale")
                val timeval = when (scale) {
                    "hr", "hour" -> time * 60 * 60
                    "min" -> time * 60
                    "sec" -> time
                    else -> 0
                }
                seconds += timeval
            }
        }
        if (seconds > 0) {
            return seconds / 60
        }
    }
    Regex("([0-9]*)h.*?([0-9]*)m").find(cleanInput)?.groupValues?.let { values ->
        if (values.size == 3) {
            val hours = values[1].toIntOrNull()
            val minutes = values[2].toIntOrNull()
            if (minutes != null && hours != null) {
                return hours * 60 + minutes
            }
        }
    }
    Regex("([0-9]*)m").find(cleanInput)?.groupValues?.let { values ->
        if (values.size == 2) {
            val returnValue = values[1].toIntOrNull()
            if (returnValue != null) {
                return returnValue
            }
        }
    }
    return null
}

/** Extension function of [LoadResponse] to check if it's Episode based.
 * @return True if the response is [EpisodeResponse] and its type is Episode based.
 * */
fun LoadResponse?.isEpisodeBased(): Boolean {
    if (this == null) return false
    return this is EpisodeResponse && this.type.isEpisodeBased()
}

/** Extension function of [LoadResponse] to check if it's Anime based.
 * @return True if the response type is Anime or OVA.
 * @see TvType
 * */
fun LoadResponse?.isAnimeBased(): Boolean {
    if (this == null) return false
    return (this.type == TvType.Anime || this.type == TvType.OVA) // && (this is AnimeLoadResponse)
}

/**
 * Extension function to determine if the [TvType] is episode-based.
 * This function checks if the type corresponds to an episode-based format. Episode-based types will be placed
 * in subfolders that include the sanitized title name. This check is used for other logic as well.
 *
 * @return true if the [TvType] is episode-based, otherwise false.
 */
fun TvType?.isEpisodeBased(): Boolean {
    return when (this) {
        TvType.Anime,
        TvType.AsianDrama,
        TvType.Cartoon,
        TvType.TvSeries -> true

        else -> false
    }
}

/**
 * Extension function to get the folder prefix based on the [TvType].
 * Non-episode-based types will return a base folder name, while episode-based types will
 * have their files placed in subfolders using a sanitized title name.
 *
 * For the actual folder path, refer to `ResultViewModel2().getFolder()`, which combines
 * the folder prefix and, if necessary, the sanitized name to a sub-folder. The folder prefix
 * will be used in the root directory of the configured downloads directory.
 *
 * @return the folder prefix corresponding to the [TvType], which is used as the root directory.
 */
fun TvType.getFolderPrefix(): String {
    return when (this) {
        TvType.Anime -> "Anime"
        TvType.AnimeMovie -> "Movies"
        TvType.AsianDrama -> "AsianDramas"
        TvType.Audio -> "Audio"
        TvType.AudioBook -> "AudioBooks"
        TvType.Cartoon -> "Cartoons"
        TvType.CustomMedia -> "Media"
        TvType.Documentary -> "Documentaries"
        TvType.Live -> "LiveStreams"
        TvType.Movie -> "Movies"
        TvType.Music -> "Music"
        TvType.NSFW -> "NSFW"
        TvType.OVA -> "OVAs"
        TvType.Others -> "Others"
        TvType.Podcast -> "Podcasts"
        TvType.Torrent -> "Torrents"
        TvType.TvSeries -> "TVSeries"
    }
}

/** Data class holds next airing Episode info.
 * @param episode Next airing Episode number.
 * @param unixTime Next airing Time in Unix time format.
 * @param season Season number of next airing episode (Optional).
 * */
data class NextAiring(
    val episode: Int,
    val unixTime: Long,
    val season: Int? = null,
) {
    /**
     * Secondary constructor for backwards compatibility without season.
     *  TODO Remove this constructor after there is a new stable release and extensions are updated to support season.
     */
    constructor(
        episode: Int,
        unixTime: Long,
    ) : this(
        episode,
        unixTime,
        null
    )
}

/** Data class holds season info.
 * @param season To be mapped with episode season, not shown in UI if displaySeason is defined
 * @param name To be shown next to the season like "Season $displaySeason $name" but if displaySeason is null then "$name"
 * @param displaySeason What to be displayed next to the season name, if null then the name is the only thing shown.
 * */
data class SeasonData(
    val season: Int,
    val name: String? = null,
    val displaySeason: Int? = null, // will use season if null
)

/** Abstract interface of EpisodeResponse */
interface EpisodeResponse {
    var showStatus: ShowStatus?
    var nextAiring: NextAiring?
    var seasonNames: List<SeasonData>?
    fun getLatestEpisodes(): Map<DubStatus, Int?>

    /** Count all episodes in all previous seasons up until this episode to get a total count.
     * Example:
     *      Season 1: 10 episodes.
     *      Season 2: 6 episodes.
     *
     * getTotalEpisodeIndex(episode = 3, season = 2) -> 10 + 3 = 13
     * */
    fun getTotalEpisodeIndex(episode: Int, season: Int): Int
}

@JvmName("addSeasonNamesString")
fun EpisodeResponse.addSeasonNames(names: List<String>) {
    this.seasonNames = if (names.isEmpty()) null else names.mapIndexed { index, s ->
        SeasonData(
            season = index + 1,
            s
        )
    }
}

@JvmName("addSeasonNamesSeasonData")
fun EpisodeResponse.addSeasonNames(names: List<SeasonData>) {
    this.seasonNames = names.ifEmpty { null }
}

/** Data class of [LoadResponse] interface for Torrent.
 * @see newTorrentLoadResponse
 */
data class TorrentLoadResponse
@Deprecated("Use newTorrentLoadResponse method", level = DeprecationLevel.WARNING)
constructor(
    override var name: String,
    override var url: String,
    override var apiName: String,
    var magnet: String?,
    var torrent: String?,
    override var plot: String?,
    override var type: TvType = TvType.Torrent,
    override var posterUrl: String? = null,
    override var year: Int? = null,
    override var rating: Int? = null,
    override var tags: List<String>? = null,
    override var duration: Int? = null,
    override var trailers: MutableList<TrailerData> = mutableListOf(),
    override var recommendations: List<SearchResponse>? = null,
    override var actors: List<ActorData>? = null,
    override var comingSoon: Boolean = false,
    override var syncData: MutableMap<String, String> = mutableMapOf(),
    override var posterHeaders: Map<String, String>? = null,
    override var backgroundPosterUrl: String? = null,
    override var contentRating: String? = null,
) : LoadResponse {
    /**
     * Secondary constructor for backwards compatibility without contentRating.
     * Remove this constructor after there is a new stable release and extensions are updated to support contentRating.
     */
    @Suppress("DEPRECATION")
    @Deprecated(
        "Use newTorrentLoadResponse method with contentRating included",
        level = DeprecationLevel.WARNING
    )
    constructor(
        name: String,
        url: String,
        apiName: String,
        magnet: String?,
        torrent: String?,
        plot: String?,
        type: TvType = TvType.Torrent,
        posterUrl: String? = null,
        year: Int? = null,
        rating: Int? = null,
        tags: List<String>? = null,
        duration: Int? = null,
        trailers: MutableList<TrailerData> = mutableListOf(),
        recommendations: List<SearchResponse>? = null,
        actors: List<ActorData>? = null,
        comingSoon: Boolean = false,
        syncData: MutableMap<String, String> = mutableMapOf(),
        posterHeaders: Map<String, String>? = null,
        backgroundPosterUrl: String? = null,
    ) : this(
        name,
        url,
        apiName,
        magnet,
        torrent,
        plot,
        type,
        posterUrl,
        year,
        rating,
        tags,
        duration,
        trailers,
        recommendations,
        actors,
        comingSoon,
        syncData,
        posterHeaders,
        backgroundPosterUrl,
        null
    )
}

/**
 * Factory function to create a [TorrentLoadResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the torrent.
 * @param url The URL related to the torrent.
 * @param magnet Optional magnet URI for the torrent.
 * @param torrent Optional URL to the .torrent file.
 * @param initializer A lambda to further initialize the [TorrentLoadResponse] properties.
 * @return An initialized [TorrentLoadResponse]. `comingSoon` is true if both magnet and torrent are blank.
 */
suspend fun MainAPI.newTorrentLoadResponse(
    name: String,
    url: String,
    magnet: String? = null,
    torrent: String? = null,
    initializer: suspend TorrentLoadResponse.() -> Unit = { }
): TorrentLoadResponse {
    @Suppress("DEPRECATION")
    val builder = TorrentLoadResponse(
        name = name,
        url = url,
        apiName = this.name,
        magnet = magnet,
        torrent = torrent,
        // The initializer will handle this
        plot = null,
        comingSoon = magnet.isNullOrBlank() && torrent.isNullOrBlank()
    )
    builder.initializer()
    return builder
}

/**
 * Data class for anime load responses, extending [LoadResponse] and [EpisodeResponse].
 * @see newAnimeLoadResponse
 */
data class AnimeLoadResponse
@Deprecated("Use newAnimeLoadResponse method", level = DeprecationLevel.WARNING)
constructor(
    var engName: String? = null,
    var japName: String? = null,
    override var name: String,
    override var url: String,
    override var apiName: String,
    override var type: TvType,

    override var posterUrl: String? = null,
    override var year: Int? = null,

    var episodes: MutableMap<DubStatus, List<Episode>> = mutableMapOf(),
    override var showStatus: ShowStatus? = null,

    override var plot: String? = null,
    override var tags: List<String>? = null,
    var synonyms: List<String>? = null,

    override var rating: Int? = null,
    override var duration: Int? = null,
    override var trailers: MutableList<TrailerData> = mutableListOf(),
    override var recommendations: List<SearchResponse>? = null,
    override var actors: List<ActorData>? = null,
    override var comingSoon: Boolean = false,
    override var syncData: MutableMap<String, String> = mutableMapOf(),
    override var posterHeaders: Map<String, String>? = null,
    override var nextAiring: NextAiring? = null,
    override var seasonNames: List<SeasonData>? = null,
    override var backgroundPosterUrl: String? = null,
    override var contentRating: String? = null,
) : LoadResponse, EpisodeResponse {
    override fun getLatestEpisodes(): Map<DubStatus, Int?> {
        return episodes.map { (status, episodes) ->
            val maxSeason = episodes.maxOfOrNull { it.season ?: Int.MIN_VALUE }
                .takeUnless { it == Int.MIN_VALUE }
            status to episodes
                .filter { it.season == maxSeason }
                .maxOfOrNull { it.episode ?: Int.MIN_VALUE }
                .takeUnless { it == Int.MIN_VALUE }
        }.toMap()
    }

    override fun getTotalEpisodeIndex(episode: Int, season: Int): Int {
        val displayMap = this.seasonNames?.associate { it.season to it.displaySeason } ?: emptyMap()

        return this.episodes.maxOf { (_, episodes) ->
            episodes.count { episodeData ->
                // Prioritize display season as actual season may be something random to fit multiple seasons into one.
                val episodeSeason =
                    displayMap[episodeData.season] ?: episodeData.season ?: Int.MIN_VALUE
                // Count all episodes from season 1 to below the current season.
                episodeSeason in 1..<season
            }
        } + episode
    }

    /**
     * Secondary constructor for backwards compatibility without contentRating.
     * Remove this constructor after there is a new stable release and extensions are updated to support contentRating.
     */
    @Suppress("DEPRECATION")
    @Deprecated(
        "Use newAnimeLoadResponse method with contentRating included",
        level = DeprecationLevel.WARNING
    )
    constructor(
        engName: String? = null,
        japName: String? = null,
        name: String,
        url: String,
        apiName: String,
        type: TvType,
        posterUrl: String? = null,
        year: Int? = null,
        episodes: MutableMap<DubStatus, List<Episode>> = mutableMapOf(),
        showStatus: ShowStatus? = null,
        plot: String? = null,
        tags: List<String>? = null,
        synonyms: List<String>? = null,
        rating: Int? = null,
        duration: Int? = null,
        trailers: MutableList<TrailerData> = mutableListOf(),
        recommendations: List<SearchResponse>? = null,
        actors: List<ActorData>? = null,
        comingSoon: Boolean = false,
        syncData: MutableMap<String, String> = mutableMapOf(),
        posterHeaders: Map<String, String>? = null,
        nextAiring: NextAiring? = null,
        seasonNames: List<SeasonData>? = null,
        backgroundPosterUrl: String? = null,
    ) : this(
        engName,
        japName,
        name,
        url,
        apiName,
        type,
        posterUrl,
        year,
        episodes,
        showStatus,
        plot,
        tags,
        synonyms,
        rating,
        duration,
        trailers,
        recommendations,
        actors,
        comingSoon,
        syncData,
        posterHeaders,
        nextAiring,
        seasonNames,
        backgroundPosterUrl,
        null
    )
}

/**
 * Appends a list of episodes to the existing list for a given [DubStatus].
 * If no episodes exist for the status, a new list is created.
 * @receiver The [AnimeLoadResponse] to modify.
 * @param status The [DubStatus] of the episodes to add.
 * @param episodes The list of [Episode]s to add. If null or empty, no action is taken.
 */
fun AnimeLoadResponse.addEpisodes(status: DubStatus, episodes: List<Episode>?) {
    if (episodes.isNullOrEmpty()) return
    this.episodes[status] = (this.episodes[status] ?: emptyList()) + episodes
}

/**
 * Factory function to create an [AnimeLoadResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The primary name of the anime.
 * @param url The URL to the anime details.
 * @param type The [TvType] of the anime.
 * @param comingSoonIfNone If true (default), sets `comingSoon` to true if no episodes are provided in the initializer.
 * @param initializer A lambda to further initialize the [AnimeLoadResponse] properties.
 * @return An initialized [AnimeLoadResponse].
 */
suspend fun MainAPI.newAnimeLoadResponse(
    name: String,
    url: String,
    type: TvType,
    comingSoonIfNone: Boolean = true,
    initializer: suspend AnimeLoadResponse.() -> Unit = { },
): AnimeLoadResponse {
    @Suppress("DEPRECATION")
    val builder = AnimeLoadResponse(name = name, url = url, apiName = this.name, type = type)
    builder.initializer()
    if (comingSoonIfNone) {
        builder.comingSoon = true
        for (key in builder.episodes.keys)
            if (!builder.episodes[key].isNullOrEmpty()) {
                builder.comingSoon = false
                break
            }
    }
    return builder
}

/**
 * Data class for live stream load responses, extending [LoadResponse].
 * @see newLiveStreamLoadResponse
 */
data class LiveStreamLoadResponse
@Deprecated("Use newLiveStreamLoadResponse method", level = DeprecationLevel.WARNING)
constructor(
    override var name: String,
    override var url: String,
    override var apiName: String,
    var dataUrl: String,

    override var posterUrl: String? = null,
    override var year: Int? = null,
    override var plot: String? = null,

    override var type: TvType = TvType.Live,
    override var rating: Int? = null,
    override var tags: List<String>? = null,
    override var duration: Int? = null,
    override var trailers: MutableList<TrailerData> = mutableListOf(),
    override var recommendations: List<SearchResponse>? = null,
    override var actors: List<ActorData>? = null,
    override var comingSoon: Boolean = false,
    override var syncData: MutableMap<String, String> = mutableMapOf(),
    override var posterHeaders: Map<String, String>? = null,
    override var backgroundPosterUrl: String? = null,
    override var contentRating: String? = null,
) : LoadResponse {
    /**
     * Secondary constructor for backwards compatibility without contentRating.
     * Remove this constructor after there is a new stable release and extensions are updated to support contentRating.
     */
    @Suppress("DEPRECATION")
    @Deprecated(
        "Use newLiveStreamLoadResponse method with contentRating included",
        level = DeprecationLevel.WARNING
    )
    constructor(
        name: String,
        url: String,
        apiName: String,
        dataUrl: String,
        posterUrl: String? = null,
        year: Int? = null,
        plot: String? = null,
        type: TvType = TvType.Live,
        rating: Int? = null,
        tags: List<String>? = null,
        duration: Int? = null,
        trailers: MutableList<TrailerData> = mutableListOf(),
        recommendations: List<SearchResponse>? = null,
        actors: List<ActorData>? = null,
        comingSoon: Boolean = false,
        syncData: MutableMap<String, String> = mutableMapOf(),
        posterHeaders: Map<String, String>? = null,
        backgroundPosterUrl: String? = null,
    ) : this(
        name, url, apiName, dataUrl, posterUrl, year, plot, type, rating, tags, duration, trailers,
        recommendations, actors, comingSoon, syncData, posterHeaders, backgroundPosterUrl, null
    )
}

/**
 * Factory function to create a [LiveStreamLoadResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the live stream.
 * @param url The URL to the live stream details.
 * @param dataUrl The data URL or identifier used to load the stream links.
 * @param initializer A lambda to further initialize the [LiveStreamLoadResponse] properties.
 * @return An initialized [LiveStreamLoadResponse]. `comingSoon` is true if `dataUrl` is blank.
 */
suspend fun MainAPI.newLiveStreamLoadResponse(
    name: String,
    url: String,
    dataUrl: String,
    initializer: suspend LiveStreamLoadResponse.() -> Unit = { }
): LiveStreamLoadResponse {
    @Suppress("DEPRECATION")
    val builder = LiveStreamLoadResponse(
        name = name,
        url = url,
        apiName = this.name,
        dataUrl = dataUrl,
        comingSoon = dataUrl.isBlank()
    )
    builder.initializer()
    return builder
}

/**
 * Data class for movie load responses, extending [LoadResponse].
 * @see newMovieLoadResponse
 */
data class MovieLoadResponse
@Deprecated("Use newMovieLoadResponse method", level = DeprecationLevel.WARNING)
constructor(
    override var name: String,
    override var url: String,
    override var apiName: String,
    override var type: TvType,
    var dataUrl: String,

    override var posterUrl: String? = null,
    override var year: Int? = null,
    override var plot: String? = null,

    override var rating: Int? = null,
    override var tags: List<String>? = null,
    override var duration: Int? = null,
    override var trailers: MutableList<TrailerData> = mutableListOf(),
    override var recommendations: List<SearchResponse>? = null,
    override var actors: List<ActorData>? = null,
    override var comingSoon: Boolean = false,
    override var syncData: MutableMap<String, String> = mutableMapOf(),
    override var posterHeaders: Map<String, String>? = null,
    override var backgroundPosterUrl: String? = null,
    override var contentRating: String? = null,
) : LoadResponse {
    /**
     * Secondary constructor for backwards compatibility without contentRating.
     * Remove this constructor after there is a new stable release and extensions are updated to support contentRating.
     */
    @Suppress("DEPRECATION")
    @Deprecated(
        "Use newMovieLoadResponse method with contentRating included",
        level = DeprecationLevel.WARNING
    )
    constructor(
        name: String,
        url: String,
        apiName: String,
        type: TvType,
        dataUrl: String,
        posterUrl: String? = null,
        year: Int? = null,
        plot: String? = null,
        rating: Int? = null,
        tags: List<String>? = null,
        duration: Int? = null,
        trailers: MutableList<TrailerData> = mutableListOf(),
        recommendations: List<SearchResponse>? = null,
        actors: List<ActorData>? = null,
        comingSoon: Boolean = false,
        syncData: MutableMap<String, String> = mutableMapOf(),
        posterHeaders: Map<String, String>? = null,
        backgroundPosterUrl: String? = null,
    ) : this(
        name, url, apiName, type, dataUrl, posterUrl, year, plot, rating, tags, duration, trailers,
        recommendations, actors, comingSoon, syncData, posterHeaders, backgroundPosterUrl, null
    )
}

/**
 * Factory function to create a [MovieLoadResponse] using a generic data object (which will be serialized to JSON).
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the movie.
 * @param url The URL to the movie details.
 * @param type The [TvType] of the movie.
 * @param data A generic data object that will be converted to a JSON string for `dataUrl`.
 * @param initializer A lambda to further initialize the [MovieLoadResponse] properties.
 * @return An initialized [MovieLoadResponse]. `comingSoon` is true if the serialized `data` is blank.
 */
suspend fun <T> MainAPI.newMovieLoadResponse(
    name: String,
    url: String,
    type: TvType,
    data: T?,
    initializer: suspend MovieLoadResponse.() -> Unit = { }
): MovieLoadResponse {
    // just in case
    if (data is String) return newMovieLoadResponse(
        name,
        url,
        type,
        dataUrl = data,
        initializer = initializer
    )
    val dataUrl = data?.toJson() ?: ""

    @Suppress("DEPRECATION")
    val builder = MovieLoadResponse(
        name = name,
        url = url,
        apiName = this.name,
        type = type,
        dataUrl = dataUrl,
        comingSoon = dataUrl.isBlank()
    )
    builder.initializer()
    return builder
}

/**
 * Factory function to create a [MovieLoadResponse] using a string for `dataUrl`.
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the movie.
 * @param url The URL to the movie details.
 * @param type The [TvType] of the movie.
 * @param dataUrl The data URL or identifier used to load the movie links.
 * @param initializer A lambda to further initialize the [MovieLoadResponse] properties.
 * @return An initialized [MovieLoadResponse]. `comingSoon` is true if `dataUrl` is blank.
 */
suspend fun MainAPI.newMovieLoadResponse(
    name: String,
    url: String,
    type: TvType,
    dataUrl: String,
    initializer: suspend MovieLoadResponse.() -> Unit = { }
): MovieLoadResponse {
    @Suppress("DEPRECATION")
    val builder = MovieLoadResponse(
        name = name,
        url = url,
        apiName = this.name,
        type = type,
        dataUrl = dataUrl,
        comingSoon = dataUrl.isBlank()
    )
    builder.initializer()
    return builder
}

/**
 * Represents information for a single episode.
 * @property data The data string (often a URL or JSON) used by `loadLinks` to fetch playback links for this episode.
 * @property name Optional name of the episode.
 * @property season Optional season number.
 * @property episode Optional episode number within the season.
 * @property posterUrl Optional URL for the episode's thumbnail or poster.
 * @property rating Optional rating for the episode.
 * @property description Optional plot summary or description of the episode.
 * @property date Optional air date of the episode as a Unix timestamp (milliseconds).
 * @property runTime Optional runtime of the episode in seconds.
 * @see newEpisode
 */
data class Episode
@Deprecated("Use newEpisode", level = DeprecationLevel.WARNING)
constructor(
    var data: String,
    var name: String? = null,
    var season: Int? = null,
    var episode: Int? = null,
    var posterUrl: String? = null,
    var rating: Int? = null,
    var description: String? = null,
    var date: Long? = null,
    var runTime: Int? = null,
) {
    /**
     * Secondary constructor for backwards compatibility without runTime.
     *  TODO Remove this constructor after there is a new stable release and extensions are updated to support runTime.
     */
    @Suppress("DEPRECATION")
    @Deprecated("Use newEpisode with runTime included", level = DeprecationLevel.WARNING)
    constructor(
        data: String,
        name: String? = null,
        season: Int? = null,
        episode: Int? = null,
        posterUrl: String? = null,
        rating: Int? = null,
        description: String? = null,
        date: Long? = null,
    ) : this(
        data, name, season, episode, posterUrl, rating, description, date, null
    )
}

/**
 * Sets the air date of an episode from a date string.
 * @param date The date string.
 * @param format The date format string (default: "yyyy-MM-dd").
 */
fun Episode.addDate(date: String?, format: String = "yyyy-MM-dd") {
    try {
        this.date = SimpleDateFormat(format).parse(date ?: return)?.time
    } catch (e: Exception) {
        logError(e)
    }
}

/** Sets the air date of an episode from a [Date] object. */
fun Episode.addDate(date: Date?) {
    this.date = date?.time
}

/**
 * Factory function to create an [Episode] using a URL for its data.
 * @receiver The [MainAPI] instance creating this episode.
 * @param url The URL that will be used as the `data` property for loading links.
 * @param initializer A lambda to further initialize the [Episode] properties.
 * @param fix If true (default), applies [MainAPI.fixUrl] to the URL.
 * @return An initialized [Episode].
 */
fun MainAPI.newEpisode(
    url: String,
    initializer: Episode.() -> Unit = { },
    fix: Boolean = true,
): Episode {
    @Suppress("DEPRECATION")
    val builder = Episode(
        data = if (fix) fixUrl(url) else url
    )
    builder.initializer()
    return builder
}

/**
 * Factory function to create an [Episode] using a generic data object (which will be serialized to JSON).
 * @receiver The [MainAPI] instance creating this episode.
 * @param data A generic data object that will be converted to a JSON string for the `data` property.
 * @param initializer A lambda to further initialize the [Episode] properties.
 * @return An initialized [Episode]. Throws [ErrorLoadingException] if `data` is null or serialization fails.
 */
fun <T> MainAPI.newEpisode(
    data: T,
    initializer: Episode.() -> Unit = { }
): Episode {
    if (data is String) return newEpisode(
        url = data,
        initializer = initializer
    ) // just in case java is wack

    @Suppress("DEPRECATION")
    val builder = Episode(
        data = data?.toJson() ?: throw ErrorLoadingException("invalid newEpisode")
    )
    builder.initializer()
    return builder
}

/**
 * Interface defining the minimum properties required for a downloadable item.
 */
interface IDownloadableMinimum {
    /** The URL of the downloadable content. */
    val url: String
    /** The referer URL to be used for the download request. */
    val referer: String
    /** A map of HTTP headers to be used for the download request. */
    val headers: Map<String, String>
}

/**
 * Generates a unique integer ID for a downloadable item based on its URL's hash code.
 * @receiver The [IDownloadableMinimum] item.
 * @return An integer ID.
 */
fun IDownloadableMinimum.getId(): Int {
    return url.hashCode()
}

/**
 * Enum representing various synchronization services that Simkl can integrate with.
 * See [Simkl ID Lookup](https://simkl.docs.apiary.io/#reference/search/id-lookup/get-items-by-id).
 * @property originalName The name of the service as used by Simkl API.
 */
enum class SimklSyncServices(val originalName: String) {
    Simkl("simkl"),
    Imdb("imdb"),
    Tmdb("tmdb"),
    AniList("anilist"),
    Mal("mal"),
}

/** Data class of [LoadResponse] interface for Tv series.
 * @see newTvSeriesLoadResponse
 * */
data class TvSeriesLoadResponse
@Deprecated("Use newTvSeriesLoadResponse method", level = DeprecationLevel.WARNING)
constructor(
    override var name: String,
    override var url: String,
    override var apiName: String,
    override var type: TvType,
    var episodes: List<Episode>,

    override var posterUrl: String? = null,
    override var year: Int? = null,
    override var plot: String? = null,

    override var showStatus: ShowStatus? = null,
    override var rating: Int? = null,
    override var tags: List<String>? = null,
    override var duration: Int? = null,
    override var trailers: MutableList<TrailerData> = mutableListOf(),
    override var recommendations: List<SearchResponse>? = null,
    override var actors: List<ActorData>? = null,
    override var comingSoon: Boolean = false,
    override var syncData: MutableMap<String, String> = mutableMapOf(),
    override var posterHeaders: Map<String, String>? = null,
    override var nextAiring: NextAiring? = null,
    override var seasonNames: List<SeasonData>? = null,
    override var backgroundPosterUrl: String? = null,
    override var contentRating: String? = null,
) : LoadResponse, EpisodeResponse {
    override fun getLatestEpisodes(): Map<DubStatus, Int?> {
        val maxSeason =
            episodes.maxOfOrNull { it.season ?: Int.MIN_VALUE }.takeUnless { it == Int.MIN_VALUE }
        val max = episodes
            .filter { it.season == maxSeason }
            .maxOfOrNull { it.episode ?: Int.MIN_VALUE }
            .takeUnless { it == Int.MIN_VALUE }
        return mapOf(DubStatus.None to max)
    }

    override fun getTotalEpisodeIndex(episode: Int, season: Int): Int {
        val displayMap = this.seasonNames?.associate { it.season to it.displaySeason } ?: emptyMap()

        return episodes.count { episodeData ->
            // Prioritize display season as actual season may be something random to fit multiple seasons into one.
            val episodeSeason =
                displayMap[episodeData.season] ?: episodeData.season ?: Int.MIN_VALUE
            // Count all episodes from season 1 to below the current season.
            episodeSeason in 1..<season
        } + episode
    }

    /**
     * Secondary constructor for backwards compatibility without contentRating.
     * Remove this constructor after there is a new stable release and extensions are updated to support contentRating.
     */
    @Suppress("DEPRECATION")
    @Deprecated(
        "Use newTvSeriesLoadResponse method with contentRating included",
        level = DeprecationLevel.WARNING
    )
    constructor(
        name: String,
        url: String,
        apiName: String,
        type: TvType,
        episodes: List<Episode>,
        posterUrl: String? = null,
        year: Int? = null,
        plot: String? = null,
        showStatus: ShowStatus? = null,
        rating: Int? = null,
        tags: List<String>? = null,
        duration: Int? = null,
        trailers: MutableList<TrailerData> = mutableListOf(),
        recommendations: List<SearchResponse>? = null,
        actors: List<ActorData>? = null,
        comingSoon: Boolean = false,
        syncData: MutableMap<String, String> = mutableMapOf(),
        posterHeaders: Map<String, String>? = null,
        nextAiring: NextAiring? = null,
        seasonNames: List<SeasonData>? = null,
        backgroundPosterUrl: String? = null,
    ) : this(
        name,
        url,
        apiName,
        type,
        episodes,
        posterUrl,
        year,
        plot,
        showStatus,
        rating,
        tags,
        duration,
        trailers,
        recommendations,
        actors,
        comingSoon,
        syncData,
        posterHeaders,
        nextAiring,
        seasonNames,
        backgroundPosterUrl,
        null
    )
}

/**
 * Factory function to create a [TvSeriesLoadResponse].
 * @receiver The [MainAPI] instance creating this response.
 * @param name The name of the TV series.
 * @param url The URL to the TV series details.
 * @param type The [TvType] of the series.
 * @param episodes A list of [Episode]s for the series.
 * @param initializer A lambda to further initialize the [TvSeriesLoadResponse] properties.
 * @return An initialized [TvSeriesLoadResponse]. `comingSoon` is true if the `episodes` list is empty.
 */
suspend fun MainAPI.newTvSeriesLoadResponse(
    name: String,
    url: String,
    type: TvType,
    episodes: List<Episode>,
    initializer: suspend TvSeriesLoadResponse.() -> Unit = { }
): TvSeriesLoadResponse {
    @Suppress("DEPRECATION")
    val builder = TvSeriesLoadResponse(
        name = name,
        url = url,
        apiName = this.name,
        type = type,
        episodes = episodes,
        comingSoon = episodes.isEmpty(),
    )
    builder.initializer()
    return builder
}

/**
 * Fetches all URLs from a given text.
 * @param text The text to search for URLs.
 * @return A list of found URLs. Returns an empty list if [text] is null or empty.
 */
fun fetchUrls(text: String?): List<String> {
    if (text.isNullOrEmpty()) {
        return listOf()
    }
    val linkRegex =
        Regex("""(https?://(www\.)?[-a-zA-Z0-9@:%._+~#=]{1,256}\.[a-zA-Z0-9()]{1,6}\b([-a-zA-Z0-9()@:%_+.~#?&/=]*))""")
    return linkRegex.findAll(text).map { it.value.trim().removeSurrounding("\"") }.toList()
}

/**
 * Converts a rating string (e.g., "8.5/10", "75%") to an integer representation (0-10000).
 * @receiver Nullable string containing the rating.
 * @return The rating as an integer (0-10000), or null if parsing fails.
 */
fun String?.toRatingInt(): Int? =
    this?.replace(" ", "")?.trim()?.toDoubleOrNull()?.absoluteValue?.times(1000f)?.toInt()

/**
 * Data class representing tracker information for a media item.
 * @property malId Optional MyAnimeList ID.
 * @property aniId Optional AniList ID.
 * @property image Optional URL for a smaller image/poster.
 * @property cover Optional URL for a larger cover/banner image.
 */
data class Tracker(
    val malId: Int? = null,
    val aniId: String? = null,
    val image: String? = null,
    val cover: String? = null,
)

/** Data class representing the structure of an AniList search API response. */
data class AniSearch(
    @JsonProperty("data") var data: Data? = Data()
) {
    /** Nested data structure within [AniSearch]. */
    data class Data(
        @JsonProperty("Page") var page: Page? = Page()
    ) {
        /** Nested page structure within [AniSearch.Data]. */
        data class Page(
            @JsonProperty("media") var media: ArrayList<Media> = arrayListOf()
        ) {
            /** Represents a single media item in AniList search results. */
            data class Media(
                @JsonProperty("title") var title: Title? = null,
                @JsonProperty("id") var id: Int? = null,
                @JsonProperty("idMal") var idMal: Int? = null,
                @JsonProperty("seasonYear") var seasonYear: Int? = null,
                @JsonProperty("format") var format: String? = null,
                @JsonProperty("coverImage") var coverImage: CoverImage? = null,
                @JsonProperty("bannerImage") var bannerImage: String? = null,
            ) {
                /** Holds URLs for cover images of different sizes. */
                data class CoverImage(
                    @JsonProperty("extraLarge") var extraLarge: String? = null,
                    @JsonProperty("large") var large: String? = null,
                )

                /** Holds romaji and English titles for a media item. */
                data class Title(
                    @JsonProperty("romaji") var romaji: String? = null,
                    @JsonProperty("english") var english: String? = null,
                ) {
                    /** Checks if this title matches a given user title (case-insensitive). */
                    fun isMatchingTitles(title: String?): Boolean {
                        if (title == null) return false
                        return english.equals(title, true) || romaji.equals(title, true)
                    }
                }
            }
        }
    }
}

/**
 * Enum representing different types of media for tracker services like AniList.
 */
enum class TrackerType {
    MOVIE,
    TV,
    TV_SHORT,
    ONA, // Original Net Animation
    OVA, // Original Video Animation
    SPECIAL,
    MUSIC;

    companion object {
        /**
         * Gets a set of relevant [TrackerType]s based on a [TvType].
         * @param type The [TvType] of the media.
         * @return A set of corresponding [TrackerType]s.
         */
        fun getTypes(type: TvType): Set<TrackerType> {
            return when (type) {
                TvType.Movie -> setOf(MOVIE)
                TvType.AnimeMovie -> setOf(MOVIE)
                TvType.TvSeries -> setOf(TV, TV_SHORT)
                TvType.Anime -> setOf(TV, TV_SHORT, ONA, OVA)
                TvType.OVA -> setOf(OVA, SPECIAL, ONA)
                TvType.Others -> setOf(MUSIC)
                else -> emptySet()
            }
        }
    }
}