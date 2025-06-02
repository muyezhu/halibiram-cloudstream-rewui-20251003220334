package com.lagradost.cloudstream3.syncproviders.providers

import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.TvType
// import com.lagradost.cloudstream3.app // Replaced with APIHolder.ktorClient
import com.lagradost.cloudstream3.subtitles.AbstractSubProvider
import com.lagradost.cloudstream3.subtitles.AbstractSubtitleEntities
import com.lagradost.cloudstream3.subtitles.SubtitleResource
import com.lagradost.cloudstream3.utils.AppUtils.parseJson
import com.lagradost.cloudstream3.utils.AppUtils.toJson
import com.lagradost.cloudstream3.utils.SubtitleHelper
import com.lagradost.cloudstream3.APIHolder.ktorClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class SubSourceApi : AbstractSubProvider {
    override val idPrefix = "subsource"
    val name = "SubSource"

    companion object {
        const val APIURL = "https://api.subsource.net/api"
        const val DOWNLOADENDPOINT = "https://api.subsource.net/api/downloadSub"
    }

    override suspend fun search(query: AbstractSubtitleEntities.SubtitleSearch): List<AbstractSubtitleEntities.SubtitleEntity>? {

        //Only supports Imdb Id search for now
        if (query.imdbId == null) return null
        val queryLang = SubtitleHelper.fromTwoLettersToLanguage(query.lang!!)
        val type = if ((query.seasonNumber ?: 0) > 0) TvType.TvSeries else TvType.Movie

        val searchRes = ktorClient.post("$APIURL/searchMovie") {
            contentType(ContentType.Application.Json) // Assuming JSON, though original used `data` which implies form or auto-detection
            setBody(mapOf("query" to query.imdbId!!))
        }.body<ApiSearch>() // Using .body<Type>() directly, add error handling if needed (e.g. bodyOrNull)

        if (!searchRes.success || searchRes.found.isEmpty()) return null


        val postData = if (type == TvType.TvSeries) {
            mapOf(
                "langs" to "[]", // This seems to be a JSON array as a string, ensure server expects this.
                "movieName" to searchRes.found.first().linkName,
                "season" to "season-${query.seasonNumber}"
            )
        } else {
            mapOf(
                "langs" to "[]",
                "movieName" to searchRes.found.first().linkName,
            )
        }

        val apiResponse = ktorClient.post("$APIURL/getMovie") {
            contentType(ContentType.Application.Json) // Assuming JSON
            setBody(postData)
        }.body<ApiResponse>()

        val getMovieRes = if (apiResponse.success) {
            if (type == TvType.Movie) {
                apiResponse.subs.filter { sub ->
                    sub.lang == queryLang
                }
            } else {
                apiResponse.subs.filter { sub ->
                    sub.releaseName!!.contains(
                        String.format(
                            // Locale.US might be safer for String.format if default locale can vary
                            java.util.Locale.US,
                            "E%02d",
                            query.epNumber
                        )
                    ) && sub.lang == queryLang
                }
            }
        } else {
            return null
        }

        return getMovieRes.map { subtitle ->
            AbstractSubtitleEntities.SubtitleEntity(
                idPrefix = this.idPrefix,
                name = subtitle.releaseName!!,
                lang = subtitle.lang!!,
                data = SubData(
                    movie = subtitle.linkName!!,
                    lang = subtitle.lang,
                    id = subtitle.subId.toString(),
                ).toJson(),
                type = type,
                source = this.name,
                epNumber = query.epNumber,
                seasonNumber = query.seasonNumber,
                isHearingImpaired = subtitle.hi == 1,
            )
        }
    }

    override suspend fun SubtitleResource.getResources(data: AbstractSubtitleEntities.SubtitleEntity) {

        val parsedSub = parseJson<SubData>(data.data)

        val subRes = ktorClient.post("$APIURL/getSub") {
            contentType(ContentType.Application.Json) // Assuming JSON
            setBody(mapOf(
                "movie" to parsedSub.movie,
                "lang" to data.lang, // Assuming data.lang is already correct two-letter code
                "id" to parsedSub.id
            ))
        }.body<SubTitleLink>() // Using .body<Type>(), add error handling if needed

        if (!subRes.sub.downloadToken.isNullOrBlank()) {
            this.addZipUrl(
                "$DOWNLOADENDPOINT/${subRes.sub.downloadToken}"
            ) { name, _ ->
                name
            }
        }
    }

    data class ApiSearch(
        @JsonProperty("success") val success: Boolean,
        @JsonProperty("found") val found: List<Found>,
    )

    data class Found(
        @JsonProperty("id") val id: Long,
        @JsonProperty("title") val title: String,
        @JsonProperty("seasons") val seasons: Long,
        @JsonProperty("type") val type: String,
        @JsonProperty("releaseYear") val releaseYear: Long,
        @JsonProperty("linkName") val linkName: String,
    )

    data class ApiResponse(
        @JsonProperty("success") val success: Boolean,
        @JsonProperty("movie") val movie: Movie?, // Made nullable for safety
        @JsonProperty("subs") val subs: List<Sub>,
    )

    data class Movie(
        @JsonProperty("id") val id: Long? = null,
        @JsonProperty("type") val type: String? = null,
        @JsonProperty("year") val year: Long? = null,
        @JsonProperty("fullName") val fullName: String? = null,
    )

    data class Sub(
        @JsonProperty("hi") val hi: Int? = null,
        @JsonProperty("fullLink") val fullLink: String? = null,
        @JsonProperty("linkName") val linkName: String? = null,
        @JsonProperty("lang") val lang: String? = null,
        @JsonProperty("releaseName") val releaseName: String? = null,
        @JsonProperty("subId") val subId: Long? = null,
    )

    data class SubData(
        @JsonProperty("movie") val movie: String,
        @JsonProperty("lang") val lang: String,
        @JsonProperty("id") val id: String,
    )

    data class SubTitleLink(
        @JsonProperty("sub") val sub: SubToken, // Made non-nullable assuming 'sub' is always present on success
    )

    data class SubToken(
        @JsonProperty("downloadToken") val downloadToken: String?, // Made nullable for safety
    )
}
        ) { name, _ ->
            name
        }
    }

    data class ApiSearch(
        @JsonProperty("success") val success: Boolean,
        @JsonProperty("found") val found: List<Found>,
    )

    data class Found(
        @JsonProperty("id") val id: Long,
        @JsonProperty("title") val title: String,
        @JsonProperty("seasons") val seasons: Long,
        @JsonProperty("type") val type: String,
        @JsonProperty("releaseYear") val releaseYear: Long,
        @JsonProperty("linkName") val linkName: String,
    )

    data class ApiResponse(
        @JsonProperty("success") val success: Boolean,
        @JsonProperty("movie") val movie: Movie,
        @JsonProperty("subs") val subs: List<Sub>,
    )

    data class Movie(
        @JsonProperty("id") val id: Long? = null,
        @JsonProperty("type") val type: String? = null,
        @JsonProperty("year") val year: Long? = null,
        @JsonProperty("fullName") val fullName: String? = null,
    )

    data class Sub(
        @JsonProperty("hi") val hi: Int? = null,
        @JsonProperty("fullLink") val fullLink: String? = null,
        @JsonProperty("linkName") val linkName: String? = null,
        @JsonProperty("lang") val lang: String? = null,
        @JsonProperty("releaseName") val releaseName: String? = null,
        @JsonProperty("subId") val subId: Long? = null,
    )

    data class SubData(
        @JsonProperty("movie") val movie: String,
        @JsonProperty("lang") val lang: String,
        @JsonProperty("id") val id: String,
    )

    data class SubTitleLink(
        @JsonProperty("sub") val sub: SubToken,
    )

    data class SubToken(
        @JsonProperty("downloadToken") val downloadToken: String,
    )
}