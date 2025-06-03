package com.lagradost.cloudstream3.utils

import android.content.Context
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.APIHolder.unixTimeMS
import com.lagradost.cloudstream3.AcraApplication
import com.lagradost.cloudstream3.AcraApplication.Companion.context
import com.lagradost.cloudstream3.AcraApplication.Companion.getKey
import com.lagradost.cloudstream3.AcraApplication.Companion.getKeys
import com.lagradost.cloudstream3.AcraApplication.Companion.removeKey
import com.lagradost.cloudstream3.AcraApplication.Companion.removeKeys
import com.lagradost.cloudstream3.AcraApplication.Companion.setKey
import android.widget.Toast // Added for showToast
// Attempting to import from com.lagradost.api (library module)
import com.lagradost.cloudstream3.DubStatus // Corrected import
import com.lagradost.cloudstream3.EpisodeResponse // Corrected import
import com.lagradost.cloudstream3.MainActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.SearchQuality // Corrected import
import com.lagradost.cloudstream3.SearchResponse // Corrected import
import com.lagradost.cloudstream3.TvType // Corrected import
import com.lagradost.cloudstream3.syncproviders.AccountManager
import com.lagradost.cloudstream3.syncproviders.SyncAPI
import com.lagradost.cloudstream3.ui.WatchType
import com.lagradost.cloudstream3.ui.SyncWatchType
import com.lagradost.cloudstream3.ui.library.ListSorting
import com.lagradost.cloudstream3.ui.result.EpisodeSortType
import com.lagradost.cloudstream3.ui.result.VideoWatchState
import com.lagradost.cloudstream3.utils.VideoDownloadHelper
import com.lagradost.cloudstream3.utils.UiImage
import java.io.File // Added import
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.jvm.java

/** Key for storing video position and duration data. */
const val VIDEO_POS_DUR = "video_pos_dur"
/** Key for storing video watch state (e.g., watched, watching). */
const val VIDEO_WATCH_STATE = "video_watch_state"
/** Key for storing the overall watch type for a result (e.g., movie, TV show). */
const val RESULT_WATCH_STATE = "result_watch_state"
/** Key for storing detailed bookmarked data for a result. */
const val RESULT_WATCH_STATE_DATA = "result_watch_state_data"
/** Key for storing detailed subscribed data for a result. */
const val RESULT_SUBSCRIBED_STATE_DATA = "result_subscribed_state_data"
/** Key for storing detailed favorites data for a result. */
const val RESULT_FAVORITES_STATE_DATA = "result_favorites_state_data"
/** Key for storing resume watching information (current version). */
const val RESULT_RESUME_WATCHING = "result_resume_watching_2" // changed due to id changes
/** Key for storing resume watching information (old version, for migration). */
const val RESULT_RESUME_WATCHING_OLD = "result_resume_watching"
/** Key to indicate if resume watching data has been migrated from the old key. */
const val RESULT_RESUME_WATCHING_HAS_MIGRATED = "result_resume_watching_migrated"
/** Key for storing the last watched episode number for a series. */
const val RESULT_EPISODE = "result_episode"
/** Key for storing the last watched season number for a series. */
const val RESULT_SEASON = "result_season"
/** Key for storing the preferred dub status for a series. */
const val RESULT_DUB = "result_dub"
/** Key for storing the preferred sort order for episodes in a series. */
const val KEY_RESULT_SORT = "result_sort"

/**
 * A property delegate for managing user preferences stored via [AcraApplication]'s key-value store.
 * This delegate handles getting and setting preference values, using a default value if none is found.
 * The actual storage key is prefixed with the current account identifier from [DataStoreHelper.currentAccount].
 *
 * @param T The type of the preference value.
 * @property key The base key for the preference.
 * @property default The default value to return if no preference is set.
 */
class UserPreferenceDelegate<T : Any>(
    private val key: String, private val default: T //, private val klass: KClass<T>
) {
    private val klass: KClass<out T> = default::class
    private val realKey get() = "${DataStoreHelper.currentAccount}/$key"

    /**
     * Gets the preference value.
     * @param self The object owning the property (unused).
     * @param property The metadata of the property (unused).
     * @return The stored preference value, or [default] if not found.
     */
    operator fun getValue(self: Any?, property: KProperty<*>) =
        AcraApplication.getKeyClass(realKey, klass.java) ?: default

    /**
     * Sets the preference value.
     * If the new value `t` is null, the preference key is removed.
     * @param self The object owning the property (unused).
     * @param property The metadata of the property (unused).
     * @param t The new value to set for the preference.
     */
    operator fun setValue(
        self: Any?,
        property: KProperty<*>,
        t: T?
    ) {
        if (t == null) {
            removeKey(realKey) // Direct call due to import
        } else {
            AcraApplication.setKeyClass(realKey, t) // AcraApplication.is correct as setKeyClass is not individually imported
        }
    }
}

/**
 * Singleton object providing helper functions and properties for managing application data,
 * user preferences, and cached information related to media items.
 * It interacts extensively with [AcraApplication]'s key-value store.
 */
object DataStoreHelper {
    /** Array of drawable resource IDs for user profile images. Order might be relevant for account image indexing. */
    // be aware, don't change the index of these as Account uses the index for the art
    val profileImages = arrayOf(
        R.drawable.profile_bg_dark_blue,
        R.drawable.profile_bg_blue,
        R.drawable.profile_bg_orange,
        R.drawable.profile_bg_pink,
        R.drawable.profile_bg_purple,
        R.drawable.profile_bg_red,
        R.drawable.profile_bg_teal
    )

    /** List of preferred provider names for search functionality. */
    var searchPreferenceProviders : List<String> by UserPreferenceDelegate(
        /** java moment right here, as listOf()::class.java != List(0) { "" }::class.java */
        "search_pref_providers", List(0) { "" }
    )

    private fun serializeTv(data : List<TvType>) : List<String> = data.map { it.name }

    private fun deserializeTv(data : List<String>) : List<TvType> {
        return data.mapNotNull { listName ->
            TvType.values().firstOrNull { it.name == listName }
        }
    }

    /** List of preferred [TvType]s for search tags. Defaults to Movie and TvSeries. */
    var searchPreferenceTags : List<TvType> by UserPreferenceDelegate("search_pref_tags", listOf(TvType.Movie, TvType.TvSeries).map { it.name })
//        get() = deserializeTv(searchPreferenceTagsStrings)
//        set(value) {
//            searchPreferenceTagsStrings = serializeTv(value)
//        }


    private var homePreferenceStrings : List<String> by UserPreferenceDelegate("home_pref_homepage", listOf(TvType.Movie, TvType.TvSeries).map { it.name })
    /** List of preferred [TvType]s to display on the homepage. Defaults to Movie and TvSeries. */
    var homePreference : List<TvType>
        get() = deserializeTv(homePreferenceStrings)
        set(value) {
            homePreferenceStrings = serializeTv(value)
        }

    /** Array of integers representing bookmarked lists on the homepage. */
    var homeBookmarkedList : IntArray by UserPreferenceDelegate("home_bookmarked_last_list", IntArray(0))
    /** Preferred playback speed. Defaults to 1.0f. */
    var playBackSpeed : Float by UserPreferenceDelegate("playback_speed", 1.0f)
    /** Preferred video resize mode. Defaults to 0. */
    var resizeMode : Int by UserPreferenceDelegate("resize_mode", 0)
    /** Preferred sorting mode for the library. Defaults to AlphabeticalA. */
    var librarySortingMode : Int by UserPreferenceDelegate("library_sorting_mode", ListSorting.AlphabeticalA.ordinal)
    private var _resultsSortingMode : Int by UserPreferenceDelegate("results_sorting_mode", EpisodeSortType.NUMBER_ASC.ordinal)
    /** Preferred sorting mode for episodes in results. Defaults to NUMBER_ASC. */
    var resultsSortingMode : EpisodeSortType
        get() = EpisodeSortType.entries.getOrNull(_resultsSortingMode) ?: EpisodeSortType.NUMBER_ASC
        set(value) {
            _resultsSortingMode = value.ordinal
        }

    /** Enum representing available application themes. */
    enum class AppTheme {
        LightTheme,
        DarkTheme,
        SystemDefault
    }

    /** Current application theme preference. Defaults to SystemDefault. */
    var appTheme: AppTheme by UserPreferenceDelegate("app_theme", AppTheme.SystemDefault)
    /** Whether dynamic color (Material You) is enabled. Defaults to true. */
    var dynamicColorEnabled: Boolean by UserPreferenceDelegate("dynamic_color_enabled", true)

    /**
     * Represents a user account.
     * @property keyIndex Unique numerical index for the account.
     * @property name Display name for the account.
     * @property customImage Optional path to a custom profile image.
     * @property defaultImageIndex Index into [profileImages] for the default profile image.
     * @property lockPin Optional PIN for locking the account.
     */
    data class Account(
        @JsonProperty("keyIndex")
        val keyIndex: Int,
        @JsonProperty("name")
        val name: String,
        @JsonProperty("customImage")
        val customImage: String? = null,
        @JsonProperty("defaultImageIndex")
        val defaultImageIndex: Int,
        @JsonProperty("lockPin")
        val lockPin: String? = null,
    ) {
        /** Returns the [UiImage] for the account, preferring customImage if set. */
        val image get() = customImage?.let { UiImage.Image(it) } ?: profileImages.getOrNull(defaultImageIndex)?.let { UiImage.Drawable(it) } ?: UiImage.Drawable(profileImages.first())
    }

    /** Tag used for logging related to DataStoreHelper. */
    const val TAG = "data_store_helper"
    /** Array of user accounts. */
    var accounts by UserPreferenceDelegate("$TAG/account", arrayOf<Account>())
    /** The keyIndex of the currently selected user account. */
    var selectedKeyIndex by UserPreferenceDelegate("$TAG/account_key_index", 0)
    /** String representation of the current account's keyIndex, used for namespacing keys. */
    val currentAccount: String get() = selectedKeyIndex.toString()

    /**
     * Gets or sets the preferred homepage API name for the current account.
     * Setting this to null removes the preference.
     * Note: Changing this does not automatically trigger a homepage reload.
     */
    var currentHomePage: String?
        get() = getKey<String?>("$currentAccount/$USER_SELECTED_HOMEPAGE_API") // Direct call + Type Arg
        set(value) {
            val key = "$currentAccount/$USER_SELECTED_HOMEPAGE_API"
            if (value == null) {
                removeKey(key) // Direct call
            } else {
                setKey(key, value) // Direct call
            }
        }

    /**
     * Sets the current active account and triggers UI updates.
     * If the homepage preference differs from the previous account, it signals a homepage reload.
     * @param account The [Account] to set as current.
     */
    fun setAccount(account: Account) {
        val homepage = currentHomePage

        selectedKeyIndex = account.keyIndex
        // val message = context?.get()?.getString(R.string.logged_account, account.name) ?: account.name // Direct context
        // context?.get()?.let { Toast.makeText(it, message, Toast.LENGTH_SHORT).show() } // Direct context
        MainActivity.bookmarksUpdatedEvent(true)
        MainActivity.reloadLibraryEvent(true)
        val oldAccount = accounts.find { it.keyIndex == account.keyIndex }
        if (oldAccount != null && currentHomePage != homepage) {
            // This is not a new account, and the homepage has changed, reload it
            MainActivity.reloadHomeEvent(true)
        }
    }

    /**
     * Retrieves the default account (keyIndex 0).
     * If it doesn't exist, a default "Default Account" is created in memory but not saved.
     * @param context Android context to access string resources.
     * @return The default [Account].
     */
    fun getDefaultAccount(context: Context): Account {
        return accounts.let { currentAccounts ->
            currentAccounts.getOrNull(currentAccounts.indexOfFirst { it.keyIndex == 0 }) ?: Account(
                keyIndex = 0,
                name = context.getString(R.string.default_account),
                defaultImageIndex = 0
            )
        }
    }

    /**
     * Retrieves a list of all user accounts, ensuring the default account is always first.
     * @param context Android context.
     * @return A list of [Account]s.
     */
    fun getAccounts(context: Context): List<Account> {
        return accounts.toMutableList().apply {
            val item = getDefaultAccount(context)
            remove(item)
            add(0, item)
        }
    }

    /**
     * Gets the currently selected [Account].
     * May return null if context is unavailable and the current account is the default one (which might not be in the stored list yet).
     * @return The current [Account], or null.
     */
    fun getCurrentAccount(): Account? {
        return (context?.let {
            getAccounts(it)
        } ?: accounts.toList()).firstNotNullOfOrNull { account ->
            if (account.keyIndex == selectedKeyIndex) {
                account
            } else {
                null
            }
        }
    }

    /**
     * Data class to store playback position and total duration of a video.
     * @property position Current playback position in milliseconds.
     * @property duration Total duration of the video in milliseconds.
     */
    data class PosDur(
        @JsonProperty("position") val position: Long,
        @JsonProperty("duration") val duration: Long
    )

    /**
     * Adjusts the visual playback position.
     * If position is within the first 1% or 5% of duration, it's snapped to 0 or 5% respectively.
     * If position is within the last 5% of duration, it's snapped to full duration.
     * @return Adjusted [PosDur].
     */
    fun PosDur.fixVisual(): PosDur {
        if (duration <= 0) return PosDur(0, duration)
        val percentage = position * 100 / duration
        if (percentage <= 1) return PosDur(0, duration)
        if (percentage <= 5) return PosDur(5 * duration / 100, duration)
        if (percentage >= 95) return PosDur(duration, duration)
        return this
    }

    /** Converts an integer year to a [Date] object representing the start of that year. */
    fun Int.toYear() : Date = GregorianCalendar.getInstance().also { it.set(Calendar.YEAR, this) }.time

    /**
     * Abstract base class for items stored in the user's library (bookmarks, subscriptions, favorites).
     * Contains common properties for these items.
     * Used to display notifications on new episodes and posters in library.
     * @property id Unique internal ID of the media item.
     * @property latestUpdatedTime Timestamp of the last update for this item.
     * @property name Name of the media.
     * @property url URL to the media.
     * @property apiName Name of the API provider.
     * @property type [TvType] of the media.
     * @property posterUrl URL of the poster image.
     * @property year Release year of the media.
     * @property syncData Map of synchronization IDs (e.g., IMDb, MAL).
     * @property quality [SearchQuality] of the media.
     * @property posterHeaders HTTP headers for fetching the poster.
     * @property plot Plot summary of the media.
     * @property rating Rating of the media.
     * @property tags List of genre tags.
     */
    abstract class LibrarySearchResponse(
        @JsonProperty("id") override var id: Int?,
        @JsonProperty("latestUpdatedTime") open val latestUpdatedTime: Long,
        @JsonProperty("name") override val name: String,
        @JsonProperty("url") override val url: String,
        @JsonProperty("apiName") override val apiName: String,
        @JsonProperty("type") override var type: TvType?,
        @JsonProperty("posterUrl") override var posterUrl: String?,
        @JsonProperty("year") open val year: Int?,
        @JsonProperty("syncData") open val syncData: Map<String, String>?,
        @JsonProperty("quality") override var quality: SearchQuality?,
        @JsonProperty("posterHeaders") override var posterHeaders: Map<String, String>?,
        @JsonProperty("plot") open val plot : String? = null,
        @JsonProperty("rating") open val rating : Int? = null,
        @JsonProperty("tags") open val tags : List<String>? = null,
    ) : SearchResponse

    /**
     * Data class representing a subscribed media item.
     * @property subscribedTime Timestamp when the item was subscribed.
     * @property lastSeenEpisodeCount Map of [DubStatus] to the last seen episode number for that status.
     */
    data class SubscribedData(
        @JsonProperty("subscribedTime") val subscribedTime: Long,
        @JsonProperty("lastSeenEpisodeCount") val lastSeenEpisodeCount: Map<DubStatus, Int?>,
        override var id: Int?,
        override val latestUpdatedTime: Long,
        override val name: String,
        override val url: String,
        override val apiName: String,
        override var type: TvType?,
        override var posterUrl: String?,
        override val year: Int?,
        override val syncData: Map<String, String>? = null,
        override var quality: SearchQuality? = null,
        override var posterHeaders: Map<String, String>? = null,
        override val plot: String? = null,
        override val rating: Int? = null,
        override val tags: List<String>? = null,
    ) : LibrarySearchResponse(id, latestUpdatedTime, name, url, apiName, type, posterUrl, year, syncData, quality, posterHeaders, plot,rating,tags) {
        /** Converts this [SubscribedData] to a [SyncAPI.LibraryItem]. */
        fun toLibraryItem(): SyncAPI.LibraryItem? {
            return SyncAPI.LibraryItem(
                name,
                url,
                id?.toString() ?: return null,
                null,
                null,
                null,
                latestUpdatedTime,
                apiName, type, posterUrl, posterHeaders, quality, year?.toYear(), this.id, plot = this.plot, rating = this.rating, tags = this.tags
            )
        }
    }

    /**
     * Data class representing a bookmarked media item.
     * @property bookmarkedTime Timestamp when the item was bookmarked.
     */
    data class BookmarkedData(
        @JsonProperty("bookmarkedTime") val bookmarkedTime: Long,
        override var id: Int?,
        override val latestUpdatedTime: Long,
        override val name: String,
        override val url: String,
        override val apiName: String,
        override var type: TvType?,
        override var posterUrl: String?,
        override val year: Int?,
        override val syncData: Map<String, String>? = null,
        override var quality: SearchQuality? = null,
        override var posterHeaders: Map<String, String>? = null,
        override val plot: String? = null,
        override val rating: Int? = null,
        override val tags: List<String>? = null,
    ) : LibrarySearchResponse(id, latestUpdatedTime, name, url, apiName, type, posterUrl, year, syncData, quality, posterHeaders, plot) {
        /** Converts this [BookmarkedData] to a [SyncAPI.LibraryItem].
         * @param externalId The external ID to use for the library item.
         */
        fun toLibraryItem(externalId: String): SyncAPI.LibraryItem {
            return SyncAPI.LibraryItem(
                name,
                url,
                externalId,
                null,
                null,
                null,
                latestUpdatedTime,
                apiName, type, posterUrl, posterHeaders, quality, year?.toYear(), this.id, plot = this.plot, rating = this.rating, tags = this.tags
            )
        }
    }

    /**
     * Data class representing a favorited media item.
     * @property favoritesTime Timestamp when the item was favorited.
     */
    data class FavoritesData(
        @JsonProperty("favoritesTime") val favoritesTime: Long,
        override var id: Int?,
        override val latestUpdatedTime: Long,
        override val name: String,
        override val url: String,
        override val apiName: String,
        override var type: TvType?,
        override var posterUrl: String?,
        override val year: Int?,
        override val syncData: Map<String, String>? = null,
        override var quality: SearchQuality? = null,
        override var posterHeaders: Map<String, String>? = null,
        override val plot: String? = null,
        override val rating: Int? = null,
        override val tags: List<String>? = null,
    ) : LibrarySearchResponse(id, latestUpdatedTime, name, url, apiName, type, posterUrl, year, syncData, quality, posterHeaders,plot) {
        /** Converts this [FavoritesData] to a [SyncAPI.LibraryItem]. */
        fun toLibraryItem(): SyncAPI.LibraryItem? {
            return SyncAPI.LibraryItem(
                name,
                url,
                id?.toString() ?: return null,
                null,
                null,
                null,
                latestUpdatedTime,
                apiName, type, posterUrl, posterHeaders, quality, year?.toYear(), this.id, plot = this.plot, rating = this.rating, tags = this.tags
            )
        }
    }

    /**
     * Data class representing an item in the "Resume Watching" list.
     * @property parentId The ID of the parent media (e.g., TV show ID).
     * @property episodeId Optional ID of the specific episode.
     * @property episode Optional episode number.
     * @property season Optional season number.
     * @property isFromDownload True if the item is from local downloads.
     * Inherits properties from [SearchResponse].
     */
    data class ResumeWatchingResult(
        @JsonProperty("name") override val name: String,
        @JsonProperty("url") override val url: String,
        @JsonProperty("apiName") override val apiName: String,
        @JsonProperty("type") override var type: TvType? = null,
        @JsonProperty("posterUrl") override var posterUrl: String?,
        @JsonProperty("watchPos") val watchPos: PosDur?,
        @JsonProperty("id") override var id: Int?,
        @JsonProperty("parentId") val parentId: Int?,
        @JsonProperty("episode") val episode: Int?,
        @JsonProperty("season") val season: Int?,
        @JsonProperty("isFromDownload") val isFromDownload: Boolean,
        @JsonProperty("quality") override var quality: SearchQuality? = null,
        @JsonProperty("posterHeaders") override var posterHeaders: Map<String, String>? = null,
    ) : SearchResponse

    /**
     * A datastore wide account for future implementations of a multiple account system
     * // TODO: This comment seems to refer to `currentAccount` or the general account system. Clarify or integrate.
     **/

    /** Returns a list of all stored watch state IDs for the current account. */
    fun getAllWatchStateIds(): List<Int>? {
        val folder = "$currentAccount/$RESULT_WATCH_STATE"
        return getKeys(folder)?.mapNotNull { // Direct call
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    /** Deletes all resume watching states for the current account. */
    fun deleteAllResumeStateIds() {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING"
        removeKeys(folder) // Direct call
    }

    /**
     * Deletes bookmarked data for a given ID.
     * @param id The ID of the bookmark to delete.
     */
    fun deleteBookmarkedData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        removeKey("$currentAccount/$RESULT_WATCH_STATE", id.toString()) // Direct call
        removeKey("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString()) // Direct call
    }

    /** Returns a list of all resume watching state IDs for the current account. */
    fun getAllResumeStateIds(): List<Int>? {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING"
        return getKeys(folder)?.mapNotNull { // Direct call
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    private fun getAllResumeStateIdsOld(): List<Int>? {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING_OLD"
        return getKeys(folder)?.mapNotNull { // Direct call
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    /** Migrates resume watching data from an old storage key to the new one. */
    fun migrateResumeWatching() {
        // if (getKey<Boolean>(RESULT_RESUME_WATCHING_HAS_MIGRATED, false) != true) { // Direct call + Type Arg
        setKey(RESULT_RESUME_WATCHING_HAS_MIGRATED, true) // Direct call
        getAllResumeStateIdsOld()?.forEach { id ->
            getLastWatchedOld(id)?.let {
                setLastWatched(
                    it.parentId,
                    null,
                    it.episode,
                    it.season,
                    it.isFromDownload,
                    it.updateTime
                )
                removeLastWatchedOld(it.parentId)
            }
        }
        //}
    }

    /**
     * Sets or updates the last watched information for a media item.
     * @param parentId The ID of the parent media (e.g., TV show ID). Required.
     * @param episodeId Optional ID of the specific episode.
     * @param episode Optional episode number.
     * @param season Optional season number.
     * @param isFromDownload True if the media is being watched from local downloads. Defaults to false.
     * @param updateTime Optional timestamp of when this information is updated. Defaults to current system time.
     */
    fun setLastWatched(
        parentId: Int?,
        episodeId: Int?,
        episode: Int?,
        season: Int?,
        isFromDownload: Boolean = false,
        updateTime: Long? = null,
    ) {
        if (parentId == null) return
        setKey( // Direct call
            "$currentAccount/$RESULT_RESUME_WATCHING",
            parentId.toString(),
            VideoDownloadHelper.ResumeWatching(
                parentId,
                episodeId,
                episode,
                season,
                updateTime ?: System.currentTimeMillis(),
                isFromDownload
            )
        )
    }

    private fun removeLastWatchedOld(parentId: Int?) {
        if (parentId == null) return
        removeKey("$currentAccount/$RESULT_RESUME_WATCHING_OLD", parentId.toString()) // Direct call
    }

    /**
     * Removes the last watched information for a given parent ID.
     * @param parentId The ID of the parent media whose last watched info should be removed.
     */
    fun removeLastWatched(parentId: Int?) {
        if (parentId == null) return
        removeKey("$currentAccount/$RESULT_RESUME_WATCHING", parentId.toString()) // Direct call
    }

    /**
     * Retrieves the last watched (resume watching) information for a given ID.
     * @param id The ID of the media item (usually parent ID for series).
     * @return [VideoDownloadHelper.ResumeWatching] data, or null if not found.
     */
    fun getLastWatched(id: Int?): VideoDownloadHelper.ResumeWatching? {
        if (id == null) return null
        return getKey<VideoDownloadHelper.ResumeWatching>( // Direct call + Type Arg
            "$currentAccount/$RESULT_RESUME_WATCHING",
            id.toString(),
        )
    }

    private fun getLastWatchedOld(id: Int?): VideoDownloadHelper.ResumeWatching? {
        if (id == null) return null
        return getKey<VideoDownloadHelper.ResumeWatching>( // Direct call + Type Arg
            "$currentAccount/$RESULT_RESUME_WATCHING_OLD",
            id.toString(),
        )
    }

    /**
     * Sets or updates bookmarked data for a media item.
     * @param id The ID of the media item.
     * @param data The [BookmarkedData] to store.
     */
    fun setBookmarkedData(id: Int?, data: BookmarkedData) {
        if (id == null) return
        setKey("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString(), data) // Direct call
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    /**
     * Retrieves bookmarked data for a given ID.
     * @param id The ID of the media item.
     * @return [BookmarkedData], or null if not found.
     */
    fun getBookmarkedData(id: Int?): BookmarkedData? {
        if (id == null) return null
        return getKey<BookmarkedData>("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString()) // Direct call + Type Arg
    }

    /** Returns a list of all bookmarked data for the current account. */
    fun getAllBookmarkedData(): List<BookmarkedData> {
        return getKeys("$currentAccount/$RESULT_WATCH_STATE_DATA")?.mapNotNull { // Direct call
            getKey<BookmarkedData>(it) // Direct call + Type Arg
        } ?: emptyList()
    }

    /** Returns a list of all subscribed data for the current account. */
    fun getAllSubscriptions(): List<SubscribedData> {
        return getKeys("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA")?.mapNotNull { // Direct call
            getKey<SubscribedData>(it) // Direct call + Type Arg
        } ?: emptyList()
    }

    /**
     * Removes subscribed data for a given ID.
     * @param id The ID of the subscription to remove.
     */
    fun removeSubscribedData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        removeKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString()) // Direct call
    }

    /**
     * Updates existing subscribed data with new episode information.
     * Typically called when new episodes are detected.
     * @param id The ID of the subscribed media.
     * @param data The existing [SubscribedData].
     * @param episodeResponse The [EpisodeResponse] containing latest episode info.
     */
    fun updateSubscribedData(id: Int?, data: SubscribedData?, episodeResponse: EpisodeResponse?) {
        if (id == null || data == null || episodeResponse == null) return
        val newData = data.copy(
            latestUpdatedTime = unixTimeMS,
            lastSeenEpisodeCount = episodeResponse.getLatestEpisodes()
        )
        setKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString(), newData) // Direct call
    }

    /**
     * Sets or adds new subscribed data for a media item.
     * @param id The ID of the media item.
     * @param data The [SubscribedData] to store.
     */
    fun setSubscribedData(id: Int?, data: SubscribedData) {
        if (id == null) return
        setKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString(), data) // Direct call
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    /**
     * Retrieves subscribed data for a given ID.
     * @param id The ID of the media item.
     * @return [SubscribedData], or null if not found.
     */
    fun getSubscribedData(id: Int?): SubscribedData? {
        if (id == null) return null
        return getKey<SubscribedData>("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString()) // Direct call + Type Arg
    }

    /** Returns a list of all favorited data for the current account. */
    fun getAllFavorites(): List<FavoritesData> {
        return getKeys("$currentAccount/$RESULT_FAVORITES_STATE_DATA")?.mapNotNull { // Direct call
            getKey<FavoritesData>(it) // Direct call + Type Arg
        } ?: emptyList()
    }

    /**
     * Removes favorited data for a given ID.
     * @param id The ID of the favorite to remove.
     */
    fun removeFavoritesData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        removeKey("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString()) // Direct call
    }

    /**
     * Sets or adds new favorited data for a media item.
     * @param id The ID of the media item.
     * @param data The [FavoritesData] to store.
     */
    fun setFavoritesData(id: Int?, data: FavoritesData) {
        if (id == null) return
        setKey("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString(), data) // Direct call
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    /**
     * Retrieves favorited data for a given ID.
     * @param id The ID of the media item.
     * @return [FavoritesData], or null if not found.
     */
    fun getFavoritesData(id: Int?): FavoritesData? {
        if (id == null) return null
        return getKey<FavoritesData>("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString()) // Direct call + Type Arg
    }

    /**
     * Sets the playback position and duration for a given video ID.
     * Does not store if duration is less than 30 seconds.
     * @param id The ID of the video.
     * @param pos The current playback position in milliseconds.
     * @param dur The total duration of the video in milliseconds.
     */
    fun setViewPos(id: Int?, pos: Long, dur: Long) {
        if (id == null) return
        if (dur < 30_000) return // too short
        setKey("$currentAccount/$VIDEO_POS_DUR", id.toString(), PosDur(pos, dur)) // Direct call
    }

    /**
     * Retrieves the stored playback position and duration for a given video ID.
     * @param id The ID of the video.
     * @return [PosDur] containing position and duration, or null if not found.
     */
    fun getViewPos(id: Int?): PosDur? {
        if (id == null) return null
        return getKey<PosDur>("$currentAccount/$VIDEO_POS_DUR", id.toString(), null) // Direct call + Type Arg
    }

    /**
     * Retrieves the [VideoWatchState] for a given video ID.
     * @param id The ID of the video.
     * @return The [VideoWatchState], or null if not set.
     */
    fun getVideoWatchState(id: Int?): VideoWatchState? {
        if (id == null) return null
        return getKey<VideoWatchState>("$currentAccount/$VIDEO_WATCH_STATE", id.toString(), null) // Direct call + Type Arg
    }

    /**
     * Sets the [VideoWatchState] for a given video ID.
     * If the state is [VideoWatchState.None], the key is removed.
     * @param id The ID of the video.
     * @param watchState The [VideoWatchState] to set.
     */
    fun setVideoWatchState(id: Int?, watchState: VideoWatchState) {
        if (id == null) return

        // None == No key
        if (watchState == VideoWatchState.None) {
            removeKey("$currentAccount/$VIDEO_WATCH_STATE", id.toString()) // Direct call
        } else {
            setKey("$currentAccount/$VIDEO_WATCH_STATE", id.toString(), watchState) // Direct call
        }
    }

    /**
     * Retrieves the preferred [DubStatus] for a given media ID.
     * @param id The ID of the media.
     * @return The [DubStatus], or null if not set.
     */
    fun getDub(id: Int): DubStatus? {
        return DubStatus.values()
            .getOrNull(getKey<Int>("$currentAccount/$RESULT_DUB", id.toString(), -1) ?: -1) // Direct call + Type Arg
    }

    /**
     * Sets the preferred [DubStatus] for a given media ID.
     * @param id The ID of the media.
     * @param status The [DubStatus] to set.
     */
    fun setDub(id: Int, status: DubStatus) {
        setKey("$currentAccount/$RESULT_DUB", id.toString(), status.ordinal) // Direct call
    }

    /**
     * Sets the overall watch state (e.g., Watching, Completed) for a result ID.
     * If status is [WatchType.NONE], bookmarked data for this ID is deleted.
     * @param id The ID of the result.
     * @param status The internal ID of the [WatchType].
     */
    fun setResultWatchState(id: Int?, status: Int) {
        if (id == null) return
        if (status == WatchType.NONE.internalId) {
            deleteBookmarkedData(id)
        } else {
            setKey("$currentAccount/$RESULT_WATCH_STATE", id.toString(), status) // Direct call
        }
    }

    /**
     * Retrieves the [WatchType] for a given result ID.
     * @param id The ID of the result.
     * @return The [WatchType].
     */
    fun getResultWatchState(id: Int): WatchType {
        return WatchType.fromInternalId(
            getKey<Int>( // Direct call + Type Arg
                "$currentAccount/$RESULT_WATCH_STATE",
                id.toString(),
                null
            )
        )
    }

    /**
     * Retrieves the last watched season number for a given result ID.
     * @param id The ID of the result.
     * @return The season number, or null if not set.
     */
    fun getResultSeason(id: Int): Int? {
        return getKey<Int?>("$currentAccount/$RESULT_SEASON", id.toString(), null) // Direct call + Type Arg
    }

    /**
     * Sets the last watched season number for a given result ID.
     * @param id The ID of the result.
     * @param value The season number to set.
     */
    fun setResultSeason(id: Int, value: Int?) {
        setKey("$currentAccount/$RESULT_SEASON", id.toString(), value) // Direct call
    }

    /**
     * Retrieves the last watched episode number for a given result ID.
     * @param id The ID of the result.
     * @return The episode number, or null if not set.
     */
    fun getResultEpisode(id: Int): Int? {
        return getKey<Int?>("$currentAccount/$RESULT_EPISODE", id.toString(), null) // Direct call + Type Arg
    }

    /**
     * Sets the last watched episode number for a given result ID.
     * @param id The ID of the result.
     * @param value The episode number to set.
     */
    fun setResultEpisode(id: Int, value: Int?) {
        setKey("$currentAccount/$RESULT_EPISODE", id.toString(), value) // Direct call
    }

    /**
     * Stores a sync URL for a given media ID and sync service prefix.
     * @param id The media ID.
     * @param idPrefix The prefix identifying the sync service (e.g., MAL, AniList).
     * @param url The URL to store for synchronization.
     */
    fun addSync(id: Int, idPrefix: String, url: String) {
        setKey("${idPrefix}_sync", id.toString(), url) // Direct call
    }

    /**
     * Retrieves stored sync URLs for a given media ID across multiple sync services.
     * @param id The media ID.
     * @param idPrefixes A list of prefixes for the sync services.
     * @return A list of nullable URLs corresponding to each prefix.
     */
    fun getSync(id: Int, idPrefixes: List<String>): List<String?> {
        return idPrefixes.map { idPrefix ->
            getKey<String?>("${idPrefix}_sync", id.toString()) // Direct call + Type Arg
        }
    }
}
