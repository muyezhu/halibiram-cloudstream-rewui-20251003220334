package com.lagradost.cloudstream3.syncproviders.providers

import com.lagradost.cloudstream3.TvType
// import com.lagradost.cloudstream3.app // Replaced with APIHolder.ktorClient
import com.lagradost.cloudstream3.subtitles.AbstractSubApi
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities
import com.lagradost.cloudstream3.utils.SubtitleHelper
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
import org.jsoup.Jsoup

class Addic7ed : AbstractSubApi {
    override val name = "Addic7ed"
    override val idPrefix = "addic7ed"
    override val requiresLogin = false
    override val icon: Nothing? = null
    override val createAccountUrl: Nothing? = null

    override fun loginInfo(): Nothing? = null

    override fun logOut() {}

    companion object {
        const val HOST = "https://www.addic7ed.com"
        const val TAG = "ADDIC7ED"
    }

    private fun fixUrl(url: String): String {
        return if (url.startsWith("/")) HOST + url
        else if (!url.startsWith("http")) "$HOST/$url"
        else url

    }

    override suspend fun search(query: AbstractSubtitleEntities.SubtitleSearch): List<AbstractSubtitleEntities.SubtitleEntity> {
        val lang = query.lang
        val queryLang = SubtitleHelper.fromTwoLettersToLanguage(lang.toString())
        val queryText = query.query.trim()
        val epNum = query.epNumber ?: 0
        val seasonNum = query.seasonNumber ?: 0
        val yearNum = query.year ?: 0

        fun cleanResources(
            results: MutableList<AbstractSubtitleEntities.SubtitleEntity>,
            name: String,
            link: String,
            headers: Map<String, String>,
            isHearingImpaired: Boolean
        ) {
            results.add(
                AbstractSubtitleEntities.SubtitleEntity(
                    idPrefix = idPrefix,
                    name = name,
                    lang = queryLang.toString(),
                    data = link,
                    source = this.name,
                    type = if (seasonNum > 0) TvType.TvSeries else TvType.Movie,
                    epNumber = epNum,
                    seasonNumber = seasonNum,
                    year = yearNum,
                    headers = headers,
                    isHearingImpaired = isHearingImpaired
                )
            )
        }

        val title = queryText.substringBefore("(").trim()
        val url = "$HOST/search.php?search=${title}&Submit=Search"

        val hostDocumentText = KtorClient.instance.get(url).bodyAsText()
        val hostDocument = Jsoup.parse(hostDocumentText)

        var searchResult = ""
        if (!hostDocument.select("span:contains($title)").isNullOrEmpty()) {
            searchResult = url
        } else if (!hostDocument.select("table.tabel").isNullOrEmpty()) {
            searchResult = hostDocument.select("a:contains($title)").attr("href").toString()
        } else {
            val show = hostDocument.selectFirst("#sl button")?.attr("onmouseup")?.substringAfter("(")?.substringBefore(",")
            if (show != null) {
                val ajaxUrl = "$HOST/ajax_loadShow.php?show=$show&season=$seasonNum&langs=&hd=undefined&hi=undefined"
                val docText = KtorClient.instance.get(ajaxUrl) {
                    headers { append("Referer", "$HOST/") }
                }.bodyAsText()
                val doc = Jsoup.parse(docText)

                doc.select("#season tr:contains($queryLang)").mapNotNull { node ->
                    if (node.selectFirst("td")?.text()?.toIntOrNull() == seasonNum &&
                        node.select("td:eq(1)").text().toIntOrNull() == epNum) {
                        searchResult = fixUrl(node.select("a").attr("href"))
                    }
                }
            }
        }

        val results = mutableListOf<AbstractSubtitleEntities.SubtitleEntity>()
        if (searchResult.isBlank()) return results // Avoid trying to fetch an empty URL

        val documentText = KtorClient.instance.get(fixUrl(searchResult)).bodyAsText()
        val document = Jsoup.parse(documentText)

        document.select(".tabel95 .tabel95 tr:contains($queryLang)").mapNotNull { node ->
            val parentNode = node.parent()
            val newsTitleText = parentNode?.select(".NewsTitle")?.text()?.substringAfter("Version")?.substringBefore(", Duration") ?: ""
            val name = if (seasonNum > 0) "${document.select(".titulo").text().replace("Subtitle","").trim()}$newsTitleText"
            else "${document.select(".titulo").text().replace("Subtitle","").trim()}$newsTitleText"
            val link = fixUrl(node.select("a.buttonDownload").attr("href"))
            val isHearingImpaired =
                parentNode?.select("tr:last-child [title=\"Hearing Impaired\"]")?.isNullOrEmpty() == false
            cleanResources(results, name, link, mapOf("referer" to "$HOST/"), isHearingImpaired)
        }
        return results
    }

    override suspend fun load(data: AbstractSubtitleEntities.SubtitleEntity): String {
        return data.data
    }
}