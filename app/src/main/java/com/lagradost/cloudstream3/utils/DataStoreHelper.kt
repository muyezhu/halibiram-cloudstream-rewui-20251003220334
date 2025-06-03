package com.lagradost.cloudstream3.utils

import android.content.Context
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.APIHolder.unixTimeMS
// import com.lagradost.cloudstream3.AcraApplication // To be removed
// import com.lagradost.cloudstream3.AcraApplication.Companion.context // To be removed
import com.lagradost.cloudstream3.utils.DataStore.getKey
import com.lagradost.cloudstream3.utils.DataStore.getKeys
import com.lagradost.cloudstream3.utils.DataStore.removeKey
import com.lagradost.cloudstream3.utils.DataStore.removeKeys
import com.lagradost.cloudstream3.utils.DataStore.setKey
import android.widget.Toast // Added for showToast
import com.lagradost.cloudstream3.DubStatus // Corrected import
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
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

const val VIDEO_POS_DUR = "video_pos_dur"
const val VIDEO_WATCH_STATE = "video_watch_state"
const val RESULT_WATCH_STATE = "result_watch_state"
const val RESULT_WATCH_STATE_DATA = "result_watch_state_data"
const val RESULT_SUBSCRIBED_STATE_DATA = "result_subscribed_state_data"
const val RESULT_FAVORITES_STATE_DATA = "result_favorites_state_data"
const val RESULT_RESUME_WATCHING = "result_resume_watching_2" // changed due to id changes
const val RESULT_RESUME_WATCHING_OLD = "result_resume_watching"
const val RESULT_RESUME_WATCHING_HAS_MIGRATED = "result_resume_watching_migrated"
const val RESULT_EPISODE = "result_episode"
const val RESULT_SEASON = "result_season"
const val RESULT_DUB = "result_dub"
const val KEY_RESULT_SORT = "result_sort"

// Changed to class and added inject constructor
class DataStoreHelper @Inject constructor(@ApplicationContext private val context: Context) {
    // Made inner class to access outer context
    inner class UserPreferenceDelegate<T : Any>(
        private val key: String, private val default: T //, private val klass: KClass<T>
    ) {
        private val klass: KClass<out T> = default::class
        private val realKey get() = "${this@DataStoreHelper.currentAccount}/$key" // Use outer class currentAccount
        operator fun getValue(self: Any?, property: KProperty<*>) =
            this@DataStoreHelper.context.getKey(realKey, klass.java) ?: default // Use outer class context and its getKey

        operator fun setValue(
            self: Any?,
            property: KProperty<*>,
            t: T?
        ) {
            if (t == null) {
                this@DataStoreHelper.context.removeKey(realKey) // Use outer class context and its removeKey
            } else {
                this@DataStoreHelper.context.setKey(realKey, t) // Use outer class context and its setKey
            }
        }
    }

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

    private var searchPreferenceProvidersStrings : List<String> by UserPreferenceDelegate(
        /** java moment right here, as listOf()::class.java != List(0) { "" }::class.java */
        "search_pref_providers", List(0) { "" }
    )

    private fun serializeTv(data : List<TvType>) : List<String> = data.map { it.name }

    private fun deserializeTv(data : List<String>) : List<TvType> {
        return data.mapNotNull { listName ->
            TvType.values().firstOrNull { it.name == listName }
        }
    }

    var searchPreferenceProviders : List<String>
        get() {
            val ret = searchPreferenceProvidersStrings
            return if (ret.isNotEmpty()) ret else {
                // TODO: Re-implement logic for default providers if necessary,
                // as AppContextUtils.filterProviderByPreferredMedia is unavailable.
                emptyList()
            }
        } set(value) {
            searchPreferenceProvidersStrings = value
        }

    private var searchPreferenceTagsStrings : List<String> by UserPreferenceDelegate("search_pref_tags", listOf(TvType.Movie, TvType.TvSeries).map { it.name })
    var searchPreferenceTags : List<TvType>
        get() = deserializeTv(searchPreferenceTagsStrings)
        set(value) {
            searchPreferenceTagsStrings = serializeTv(value)
        }


    private var homePreferenceStrings : List<String> by UserPreferenceDelegate("home_pref_homepage", listOf(TvType.Movie, TvType.TvSeries).map { it.name })
    var homePreference : List<TvType>
        get() = deserializeTv(homePreferenceStrings)
        set(value) {
            homePreferenceStrings = serializeTv(value)
        }

    var homeBookmarkedList : IntArray by UserPreferenceDelegate("home_bookmarked_last_list", IntArray(0))
    var playBackSpeed : Float by UserPreferenceDelegate("playback_speed", 1.0f)
    var resizeMode : Int by UserPreferenceDelegate("resize_mode", 0)
    var librarySortingMode : Int by UserPreferenceDelegate("library_sorting_mode", ListSorting.AlphabeticalA.ordinal)
    private var _resultsSortingMode : Int by UserPreferenceDelegate("results_sorting_mode", EpisodeSortType.NUMBER_ASC.ordinal)
    var resultsSortingMode : EpisodeSortType
        get() = EpisodeSortType.entries.getOrNull(_resultsSortingMode) ?: EpisodeSortType.NUMBER_ASC
        set(value) {
            _resultsSortingMode = value.ordinal
        }

    enum class AppTheme {
        LightTheme,
        DarkTheme,
        SystemDefault
    }

    var appTheme: AppTheme by UserPreferenceDelegate("app_theme", AppTheme.SystemDefault)
    var dynamicColorEnabled: Boolean by UserPreferenceDelegate("dynamic_color_enabled", true)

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
        val image get() = customImage?.let { UiImage.Image(it) } ?: profileImages.getOrNull(defaultImageIndex)?.let { UiImage.Drawable(it) } ?: UiImage.Drawable(profileImages.first())
    }

    val TAG = "data_store_helper" // No longer const as it's in a class
    var accounts by UserPreferenceDelegate("$TAG/account", arrayOf<Account>())
    var selectedKeyIndex by UserPreferenceDelegate("$TAG/account_key_index", 0)
    val currentAccount: String get() = selectedKeyIndex.toString()

    /**
     * Get or set the current account homepage.
     * Setting this does not automatically reload the homepage.
     */
    var currentHomePage: String?
        get() = context.getKey<String?>("$currentAccount/$USER_SELECTED_HOMEPAGE_API") // Use injected context
        set(value) {
            val key = "$currentAccount/$USER_SELECTED_HOMEPAGE_API"
            if (value == null) {
                context.removeKey(key) // Use injected context
            } else {
                context.setKey(key, value) // Use injected context
            }
        }

    fun setAccount(account: Account) {
        val homepage = currentHomePage

        selectedKeyIndex = account.keyIndex
        // val message = this.context.getString(R.string.logged_account, account.name) ?: account.name // Use injected context
        // this.context.let { Toast.makeText(it, message, Toast.LENGTH_SHORT).show() } // Use injected context
        MainActivity.bookmarksUpdatedEvent(true)
        MainActivity.reloadLibraryEvent(true)
        val oldAccount = accounts.find { it.keyIndex == account.keyIndex }
        if (oldAccount != null && currentHomePage != homepage) {
            // This is not a new account, and the homepage has changed, reload it
            MainActivity.reloadHomeEvent(true)
        }
    }

    fun getDefaultAccount(context: Context): Account {
        return accounts.let { currentAccounts ->
            currentAccounts.getOrNull(currentAccounts.indexOfFirst { it.keyIndex == 0 }) ?: Account(
                keyIndex = 0,
                name = context.getString(R.string.default_account),
                defaultImageIndex = 0
            )
        }
    }

    fun getAccounts(context: Context): List<Account> {
        return accounts.toMutableList().apply {
            val item = getDefaultAccount(context)
            remove(item)
            add(0, item)
        }
    }

    /** Gets the current selected account (or default), may return null if context is null and the user is using the default account */
    fun getCurrentAccount(): Account? {
        // AcraApplication.context replaced by this.context
        return (this.context.let {
            getAccounts(it)
        } ?: accounts.toList()).firstNotNullOfOrNull { account ->
            if (account.keyIndex == selectedKeyIndex) {
                account
            } else {
                null
            }
        }
    }

    data class PosDur(
        @JsonProperty("position") val position: Long,
        @JsonProperty("duration") val duration: Long
    )

    fun PosDur.fixVisual(): PosDur {
        if (duration <= 0) return PosDur(0, duration)
        val percentage = position * 100 / duration
        if (percentage <= 1) return PosDur(0, duration)
        if (percentage <= 5) return PosDur(5 * duration / 100, duration)
        if (percentage >= 95) return PosDur(duration, duration)
        return this
    }

    fun Int.toYear() : Date = GregorianCalendar.getInstance().also { it.set(Calendar.YEAR, this) }.time

    /**
     * Used to display notifications on new episodes and posters in library.
     **/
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
     **/

    fun getAllWatchStateIds(): List<Int>? {
        val folder = "$currentAccount/$RESULT_WATCH_STATE"
        return context.getKeys(folder)?.mapNotNull { // Use injected context
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    fun deleteAllResumeStateIds() {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING"
        context.removeKeys(folder) // Use injected context
    }

    fun deleteBookmarkedData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        context.removeKey("$currentAccount/$RESULT_WATCH_STATE", id.toString()) // Use injected context
        context.removeKey("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString()) // Use injected context
    }

    fun getAllResumeStateIds(): List<Int>? {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING"
        return context.getKeys(folder)?.mapNotNull { // Use injected context
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    private fun getAllResumeStateIdsOld(): List<Int>? {
        val folder = "$currentAccount/$RESULT_RESUME_WATCHING_OLD"
        return context.getKeys(folder)?.mapNotNull { // Use injected context
            it.removePrefix("$folder/").toIntOrNull()
        }
    }

    fun migrateResumeWatching() {
        // if (context.getKey<Boolean>(RESULT_RESUME_WATCHING_HAS_MIGRATED, false) != true) { // Use injected context
        context.setKey(RESULT_RESUME_WATCHING_HAS_MIGRATED, true) // Use injected context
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

    fun setLastWatched(
        parentId: Int?,
        episodeId: Int?,
        episode: Int?,
        season: Int?,
        isFromDownload: Boolean = false,
        updateTime: Long? = null,
    ) {
        if (parentId == null) return
        context.setKey( // Use injected context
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
        context.removeKey("$currentAccount/$RESULT_RESUME_WATCHING_OLD", parentId.toString()) // Use injected context
    }

    fun removeLastWatched(parentId: Int?) {
        if (parentId == null) return
        context.removeKey("$currentAccount/$RESULT_RESUME_WATCHING", parentId.toString()) // Use injected context
    }

    fun getLastWatched(id: Int?): VideoDownloadHelper.ResumeWatching? {
        if (id == null) return null
        return context.getKey<VideoDownloadHelper.ResumeWatching>( // Use injected context
            "$currentAccount/$RESULT_RESUME_WATCHING",
            id.toString(),
        )
    }

    private fun getLastWatchedOld(id: Int?): VideoDownloadHelper.ResumeWatching? {
        if (id == null) return null
        return context.getKey<VideoDownloadHelper.ResumeWatching>( // Use injected context
            "$currentAccount/$RESULT_RESUME_WATCHING_OLD",
            id.toString(),
        )
    }

    fun setBookmarkedData(id: Int?, data: BookmarkedData) {
        if (id == null) return
        context.setKey("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString(), data) // Use injected context
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    fun getBookmarkedData(id: Int?): BookmarkedData? {
        if (id == null) return null
        return context.getKey<BookmarkedData>("$currentAccount/$RESULT_WATCH_STATE_DATA", id.toString()) // Use injected context
    }

    fun getAllBookmarkedData(): List<BookmarkedData> {
        return context.getKeys("$currentAccount/$RESULT_WATCH_STATE_DATA")?.mapNotNull { // Use injected context
            context.getKey<BookmarkedData>(it) // Use injected context
        } ?: emptyList()
    }

    fun getAllSubscriptions(): List<SubscribedData> {
        return context.getKeys("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA")?.mapNotNull { // Use injected context
            context.getKey<SubscribedData>(it) // Use injected context
        } ?: emptyList()
    }

    fun removeSubscribedData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        context.removeKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString()) // Use injected context
    }

    /**
     * Set new seen episodes and update time
     **/
    fun updateSubscribedData(id: Int?, data: SubscribedData?, episodeResponse: EpisodeResponse?) {
        if (id == null || data == null || episodeResponse == null) return
        val newData = data.copy(
            latestUpdatedTime = unixTimeMS,
            lastSeenEpisodeCount = episodeResponse.getLatestEpisodes()
        )
        context.setKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString(), newData) // Use injected context
    }

    fun setSubscribedData(id: Int?, data: SubscribedData) {
        if (id == null) return
        context.setKey("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString(), data) // Use injected context
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    fun getSubscribedData(id: Int?): SubscribedData? {
        if (id == null) return null
        return context.getKey<SubscribedData>("$currentAccount/$RESULT_SUBSCRIBED_STATE_DATA", id.toString()) // Use injected context
    }

    fun getAllFavorites(): List<FavoritesData> {
        return context.getKeys("$currentAccount/$RESULT_FAVORITES_STATE_DATA")?.mapNotNull { // Use injected context
            context.getKey<FavoritesData>(it) // Use injected context
        } ?: emptyList()
    }

    fun removeFavoritesData(id: Int?) {
        if (id == null) return
        AccountManager.localListApi.requireLibraryRefresh = true
        context.removeKey("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString()) // Use injected context
    }

    fun setFavoritesData(id: Int?, data: FavoritesData) {
        if (id == null) return
        context.setKey("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString(), data) // Use injected context
        AccountManager.localListApi.requireLibraryRefresh = true
    }

    fun getFavoritesData(id: Int?): FavoritesData? {
        if (id == null) return null
        return context.getKey<FavoritesData>("$currentAccount/$RESULT_FAVORITES_STATE_DATA", id.toString()) // Use injected context
    }

    fun setViewPos(id: Int?, pos: Long, dur: Long) {
        if (id == null) return
        if (dur < 30_000) return // too short
        context.setKey("$currentAccount/$VIDEO_POS_DUR", id.toString(), PosDur(pos, dur)) // Use injected context
    }

    fun getViewPos(id: Int?): PosDur? {
        if (id == null) return null
        return context.getKey<PosDur>("$currentAccount/$VIDEO_POS_DUR", id.toString(), null) // Use injected context
    }

    fun getVideoWatchState(id: Int?): VideoWatchState? {
        if (id == null) return null
        return context.getKey<VideoWatchState>("$currentAccount/$VIDEO_WATCH_STATE", id.toString(), null) // Use injected context
    }

    fun setVideoWatchState(id: Int?, watchState: VideoWatchState) {
        if (id == null) return

        // None == No key
        if (watchState == VideoWatchState.None) {
            context.removeKey("$currentAccount/$VIDEO_WATCH_STATE", id.toString()) // Use injected context
        } else {
            context.setKey("$currentAccount/$VIDEO_WATCH_STATE", id.toString(), watchState) // Use injected context
        }
    }

    fun getDub(id: Int): DubStatus? {
        return DubStatus.values()
            .getOrNull(context.getKey<Int>("$currentAccount/$RESULT_DUB", id.toString(), -1) ?: -1) // Use injected context
    }

    fun setDub(id: Int, status: DubStatus) {
        context.setKey("$currentAccount/$RESULT_DUB", id.toString(), status.ordinal) // Use injected context
    }

    fun setResultWatchState(id: Int?, status: Int) {
        if (id == null) return
        if (status == WatchType.NONE.internalId) {
            deleteBookmarkedData(id)
        } else {
            context.setKey("$currentAccount/$RESULT_WATCH_STATE", id.toString(), status) // Use injected context
        }
    }

    fun getResultWatchState(id: Int): WatchType {
        return WatchType.fromInternalId(
            context.getKey<Int>( // Use injected context
                "$currentAccount/$RESULT_WATCH_STATE",
                id.toString(),
                null
            )
        )
    }

    fun getResultSeason(id: Int): Int? {
        return context.getKey<Int?>("$currentAccount/$RESULT_SEASON", id.toString(), null) // Use injected context
    }

    fun setResultSeason(id: Int, value: Int?) {
        context.setKey("$currentAccount/$RESULT_SEASON", id.toString(), value) // Use injected context
    }

    fun getResultEpisode(id: Int): Int? {
        return context.getKey<Int?>("$currentAccount/$RESULT_EPISODE", id.toString(), null) // Use injected context
    }

    fun setResultEpisode(id: Int, value: Int?) {
        context.setKey("$currentAccount/$RESULT_EPISODE", id.toString(), value) // Use injected context
    }

    fun addSync(id: Int, idPrefix: String, url: String) {
        context.setKey("${idPrefix}_sync", id.toString(), url) // Use injected context
    }

    fun getSync(id: Int, idPrefixes: List<String>): List<String?> {
        return idPrefixes.map { idPrefix ->
            context.getKey<String?>("${idPrefix}_sync", id.toString()) // Use injected context
        }
    }
}
