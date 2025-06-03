package com.lagradost.cloudstream3.utils

import android.util.Log
import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.APIHolder.apis
//import com.lagradost.cloudstream3.animeproviders.AniflixProvider
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.utils.AppUtils.parseJson
import java.util.concurrent.TimeUnit
import java.io.IOException
import com.fasterxml.jackson.core.JsonProcessingException

object SyncUtil {
    private val regexs = listOf(
        Regex("""(9anime)\.(?:to|center|id)/watch/.*?\.([^/?]*)"""),
        Regex("""(gogoanime|gogoanimes)\..*?/category/([^/?]*)"""),
        Regex("""(twist\.moe)/a/([^/?]*)"""),
    )

    private const val TAG = "SYNCUTIL"

    sealed class ProviderName(val displayName: String) {
        object Gogoanime : ProviderName("Gogoanime")
        object NineAnime : ProviderName("9anime")
        object TwistMoe : ProviderName("Twistmoe")
        object Aniflix : ProviderName("Aniflix")
    }

    private val matchList =
        mapOf(
            "9anime" to ProviderName.NineAnime,
            "gogoanime" to ProviderName.Gogoanime,
            "gogoanimes" to ProviderName.Gogoanime,
            "twist.moe" to ProviderName.TwistMoe
        )

    suspend fun getIdsFromUrl(url: String?): Pair<String?, String?>? {
        if (url == null) return null
        Log.i(TAG, "getIdsFromUrl $url")

        for (regex in regexs) {
            regex.find(url)?.let { match ->
                if (match.groupValues.size == 3) {
                    val site = match.groupValues[1]
                    val slug = match.groupValues[2]
                    matchList[site]?.let { realSite ->
                        findIdsWithOptionalDub(slug, realSite)?.let {
                            return it
                        }
                    }
                }
            }
        }
        return null
    }

    private suspend fun findIdsWithOptionalDub(slug: String, site: ProviderName): Pair<String?, String?>? {
        val primaryResult = getIdsFromSlug(slug, site)
        if (primaryResult != null) {
            return primaryResult
        }

        if (slug.endsWith("-dub")) {
            // Log.d(TAG, "Attempting to find IDs for non-dub version of $slug for site ${site.displayName}") // Optional: more formal logging
            return getIdsFromSlug(slug.removeSuffix("-dub"), site)
        }

        return null
    }

    /** first. Mal, second. Anilist,
     * valid sites are: Gogoanime, Twistmoe and 9anime*/
    private suspend fun getIdsFromSlug(
        slug: String,
        site: ProviderName = ProviderName.Gogoanime
    ): Pair<String?, String?>? {
        Log.i(TAG, "getIdsFromSlug $slug ${site.displayName}")
        try {
            //Gogoanime, Twistmoe and 9anime
            val url =
                "https://raw.githubusercontent.com/MALSync/MAL-Sync-Backup/master/data/pages/${site.displayName}/$slug.json"
            val response = app.get(url, cacheTime = 1, cacheUnit = TimeUnit.DAYS).text
            val mapped = parseJson<MalSyncPage?>(response)

            val overrideMal = mapped?.malId ?: mapped?.mal?.id ?: mapped?.anilist?.malId
            val overrideAnilist = mapped?.aniId ?: mapped?.anilist?.id

            if (overrideMal != null) {
                return overrideMal.toString() to overrideAnilist?.toString()
            }
            return null
        } catch (e: IOException) {
            Log.e(TAG, "IOException when trying to get slug $slug for site ${site.displayName}: ${e.message}")
            logError(e)
        } catch (e: JsonProcessingException) {
            Log.e(TAG, "JsonProcessingException when trying to parse slug $slug for site ${site.displayName}: ${e.message}")
            logError(e)
        } catch (e: Exception) {
            Log.e(TAG, "Generic exception when trying to get slug $slug for site ${site.displayName}: ${e.message}")
            logError(e)
        }
        return null
    }

    suspend fun getUrlsFromId(id: String, type: String = "anilist"): List<String> {
        val url =
            "https://raw.githubusercontent.com/MALSync/MAL-Sync-Backup/master/data/$type/anime/$id.json"
        val response = app.get(url, cacheTime = 1, cacheUnit = TimeUnit.DAYS).parsed<SyncPage>()
        val pages = response.pages ?: return emptyList()
        val current =
            pages.gogoanime.values.union(pages.nineanime.values).union(pages.twistmoe.values)
                .mapNotNull { it.url }.toMutableList()

        // Special handling for Aniflix if the ID type is "anilist"
        if (type == "anilist") {
            synchronized(apis) {
                apis.filter { api -> api.name.equals(ProviderName.Aniflix.displayName, ignoreCase = true) }
                    .forEach { aniflixApi ->
                        current.add("${aniflixApi.mainUrl}/anime/$id")
                    }
            }
        }
        return current
    }

    data class SyncPage(
        @JsonProperty("Pages") val pages: SyncPages?,
    )

    data class SyncPages(
        @JsonProperty(ProviderName.NineAnime.displayName) val nineanime: Map<String, ProviderPage> = emptyMap(),
        @JsonProperty(ProviderName.Gogoanime.displayName) val gogoanime: Map<String, ProviderPage> = emptyMap(),
        @JsonProperty(ProviderName.TwistMoe.displayName) val twistmoe: Map<String, ProviderPage> = emptyMap(),
    )

    data class ProviderPage(
        @JsonProperty("url") val url: String?,
    )

    data class MalSyncPage(
        @JsonProperty("identifier") val identifier: String?,
        @JsonProperty("type") val type: String?,
        @JsonProperty("page") val page: String?,
        @JsonProperty("title") val title: String?,
        @JsonProperty("url") val url: String?,
        @JsonProperty("image") val image: String?,
        @JsonProperty("hentai") val hentai: Boolean?,
        @JsonProperty("sticky") val sticky: Boolean?,
        @JsonProperty("active") val active: Boolean?,
        @JsonProperty("actor") val actor: String?,
        @JsonProperty("malId") val malId: Int?,
        @JsonProperty("aniId") val aniId: Int?,
        @JsonProperty("createdAt") val createdAt: String?,
        @JsonProperty("updatedAt") val updatedAt: String?,
        @JsonProperty("deletedAt") val deletedAt: String?,
        @JsonProperty("Mal") val mal: Mal?,
        @JsonProperty("Anilist") val anilist: Anilist?,
        @JsonProperty("malUrl") val malUrl: String?
    )

    data class Anilist(
//            @JsonProperty("altTitle") val altTitle: List<String>?,
//            @JsonProperty("externalLinks") val externalLinks: List<String>?,
        @JsonProperty("id") val id: Int?,
        @JsonProperty("malId") val malId: Int?,
        @JsonProperty("type") val type: String?,
        @JsonProperty("title") val title: String?,
        @JsonProperty("url") val url: String?,
        @JsonProperty("image") val image: String?,
        @JsonProperty("category") val category: String?,
        @JsonProperty("hentai") val hentai: Boolean?,
        @JsonProperty("createdAt") val createdAt: String?,
        @JsonProperty("updatedAt") val updatedAt: String?,
        @JsonProperty("deletedAt") val deletedAt: String?
    )

    data class Mal(
//            @JsonProperty("altTitle") val altTitle: List<String>?,
        @JsonProperty("id") val id: Int?,
        @JsonProperty("type") val type: String?,
        @JsonProperty("title") val title: String?,
        @JsonProperty("url") val url: String?,
        @JsonProperty("image") val image: String?,
        @JsonProperty("category") val category: String?,
        @JsonProperty("hentai") val hentai: Boolean?,
        @JsonProperty("createdAt") val createdAt: String?,
        @JsonProperty("updatedAt") val updatedAt: String?,
        @JsonProperty("deletedAt") val deletedAt: String?
    )
}