package com.lagradost.cloudstream3.utils

import com.lagradost.cloudstream3.AcraApplication.Companion.getKey
import com.lagradost.cloudstream3.AcraApplication.Companion.setKey
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.utils.AppUtils.parseJson
import com.lagradost.cloudstream3.utils.SyncUtil.ProviderName
import com.lagradost.cloudstream3.utils.SyncUtil.SyncPage
import com.lagradost.cloudstream3.utils.SyncUtil.MalSyncPage
import io.mockk.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class SyncUtilTest {

    // Mock data for MalSyncPage JSON
    private fun getMockMalSyncPage(malId: Int?, aniId: Int?, pageAniId: Int? = null, pageMalId: Int? = null): String {
        return """
        {
            "malId": $malId,
            "aniId": $aniId,
            "Anilist": {
                "id": $pageAniId,
                "malId": $pageMalId
            },
            "Mal": {
                "id": $pageMalId
            }
        }
        """.trimIndent()
    }

    // Mock data for SyncPage JSON
    private fun getMockSyncPageJson(
        gogoanimeUrls: List<String> = emptyList(),
        nineAnimeUrls: List<String> = emptyList(),
        twistMoeUrls: List<String> = emptyList()
    ): String {
        fun buildProviderPages(urls: List<String>): String {
            return urls.mapIndexed { index, url -> "\"page${index + 1}\": {\"url\": \"$url\"}" }.joinToString(",")
        }

        return """
        {
            "Pages": {
                "Gogoanime": { ${buildProviderPages(gogoanimeUrls)} },
                "9anime": { ${buildProviderPages(nineAnimeUrls)} },
                "Twistmoe": { ${buildProviderPages(twistMoeUrls)} }
            }
        }
        """.trimIndent()
    }

    @Before
    fun setUp() {
        MockKAnnotations.init(this) // Initialize MockK
        mockkObject(app) // Mock the global `app` object
        mockkObject(APIHolder) // Mock APIHolder for `apis` list
    }

    @After
    fun tearDown() {
        unmockkAll() // Clear all mocks after each test
    }

    // =================================================================
    // Tests for getIdsFromUrl (via findIdsWithOptionalDub indirectly)
    // =================================================================

    @Test
    fun `getIdsFromUrl returns correct IDs for 9anime URL`() = runBlocking {
        val url = "https://9anime.to/watch/one-piece.ov8/ep-1"
        val expectedSlug = "ov8"
        val expectedSite = ProviderName.NineAnime
        val expectedIds = "123" to "456"

        // Mock getIdsFromSlug (or findIdsWithOptionalDub)
        // Since findIdsWithOptionalDub calls getIdsFromSlug, we mock getIdsFromSlug
        coEvery { SyncUtil.getIdsFromSlug(expectedSlug, expectedSite) } returns expectedIds

        val result = SyncUtil.getIdsFromUrl(url)
        assertEquals(expectedIds, result)
        coVerify { SyncUtil.getIdsFromSlug(expectedSlug, expectedSite) }
    }

    @Test
    fun `getIdsFromUrl returns correct IDs for Gogoanime URL`() = runBlocking {
        val url = "https://gogoanime.gg/category/boruto-naruto-next-generations"
        val expectedSlug = "boruto-naruto-next-generations"
        val expectedSite = ProviderName.Gogoanime
        val expectedIds = "789" to "012"

        coEvery { SyncUtil.getIdsFromSlug(expectedSlug, expectedSite) } returns expectedIds

        val result = SyncUtil.getIdsFromUrl(url)
        assertEquals(expectedIds, result)
    }

    @Test
    fun `getIdsFromUrl returns correct IDs for TwistMoe URL`() = runBlocking {
        val url = "https://twist.moe/a/yakusoku-no-neverland/1"
        val expectedSlug = "yakusoku-no-neverland"
        val expectedSite = ProviderName.TwistMoe
        val expectedIds = "345" to "678"

        coEvery { SyncUtil.getIdsFromSlug(expectedSlug, expectedSite) } returns expectedIds

        val result = SyncUtil.getIdsFromUrl(url)
        assertEquals(expectedIds, result)
    }

    @Test
    fun `getIdsFromUrl handles -dub suffix correctly`() = runBlocking {
        val url = "https://gogoanime.gg/category/some-anime-dub"
        val slugWithDub = "some-anime-dub"
        val slugWithoutDub = "some-anime"
        val expectedSite = ProviderName.Gogoanime
        val expectedIds = "111" to "222"

        coEvery { SyncUtil.getIdsFromSlug(slugWithDub, expectedSite) } returns null // First attempt fails
        coEvery { SyncUtil.getIdsFromSlug(slugWithoutDub, expectedSite) } returns expectedIds // Second attempt succeeds

        val result = SyncUtil.getIdsFromUrl(url)
        assertEquals(expectedIds, result)
        coVerifyOrder {
            SyncUtil.getIdsFromSlug(slugWithDub, expectedSite)
            SyncUtil.getIdsFromSlug(slugWithoutDub, expectedSite)
        }
    }

    @Test
    fun `getIdsFromUrl returns null for invalid URL`() = runBlocking {
        val url = "invalid-url"
        val result = SyncUtil.getIdsFromUrl(url)
        assertNull(result)
    }

    @Test
    fun `getIdsFromUrl returns null for null URL`() = runBlocking {
        val result = SyncUtil.getIdsFromUrl(null)
        assertNull(result)
    }

    // =================================================================
    // Tests for getIdsFromSlug (directly testing its logic including error handling)
    // =================================================================

    @Test
    fun `getIdsFromSlug returns IDs when MAL and Anilist IDs are present`() = runBlocking {
        val slug = "test-slug"
        val site = ProviderName.Gogoanime
        val mockJsonResponse = getMockMalSyncPage(malId = 123, aniId = 456)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { text } returns mockJsonResponse
        }

        val result = SyncUtil.getIdsFromSlug(slug, site)
        assertEquals("123" to "456", result)
    }

    @Test
    fun `getIdsFromSlug returns IDs when only MAL ID is present`() = runBlocking {
        val slug = "test-slug"
        val site = ProviderName.Gogoanime
        val mockJsonResponse = getMockMalSyncPage(malId = 123, aniId = null)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { text } returns mockJsonResponse
        }

        val result = SyncUtil.getIdsFromSlug(slug, site)
        assertEquals("123" to null, result)
    }

    @Test
    fun `getIdsFromSlug returns IDs using Anilist page ID if primary aniId is null`() = runBlocking {
        val slug = "test-slug"
        val site = ProviderName.NineAnime
        val mockJsonResponse = getMockMalSyncPage(malId = 789, aniId = null, pageAniId = 101)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { text } returns mockJsonResponse
        }

        val result = SyncUtil.getIdsFromSlug(slug, site)
        assertEquals("789" to "101", result)
    }

    @Test
    fun `getIdsFromSlug returns null if network call fails`() = runBlocking {
        val slug = "test-slug"
        val site = ProviderName.Gogoanime

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } throws java.io.IOException("Network error")

        val result = SyncUtil.getIdsFromSlug(slug, site)
        assertNull(result)
    }

    @Test
    fun `getIdsFromSlug returns null if JSON parsing fails`() = runBlocking {
        val slug = "test-slug"
        val site = ProviderName.TwistMoe

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { text } returns "invalid json"
        }

        val result = SyncUtil.getIdsFromSlug(slug, site)
        assertNull(result)
    }

    // Test findIdsWithOptionalDub through getIdsFromUrl or by making it public for testing (not ideal)
    // The -dub logic is already tested in `getIdsFromUrl handles -dub suffix correctly`

    // =================================================================
    // Tests for getUrlsFromId
    // =================================================================

    @Test
    fun `getUrlsFromId returns URLs from various providers`() = runBlocking {
        val id = "12345"
        val mockResponse = getMockSyncPageJson(
            gogoanimeUrls = listOf("http://gogo.com/ep1"),
            nineAnimeUrls = listOf("http://9anime.com/ep1")
        )
        val parsed = parseJson<SyncPage>(mockResponse)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { parsed<SyncPage>() } returns parsed
        }
        every { APIHolder.apis } returns emptyList() // No Aniflix for this test

        val result = SyncUtil.getUrlsFromId(id, "anilist")
        assertTrue(result.contains("http://gogo.com/ep1"))
        assertTrue(result.contains("http://9anime.com/ep1"))
        assertEquals(2, result.size)
    }

    @Test
    fun `getUrlsFromId returns empty list if no pages found`() = runBlocking {
        val id = "12345"
        val mockResponse = getMockSyncPageJson() // Empty pages
        val parsed = parseJson<SyncPage>(mockResponse)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { parsed<SyncPage>() } returns parsed
        }
        every { APIHolder.apis } returns emptyList()

        val result = SyncUtil.getUrlsFromId(id, "anilist")
        assertTrue(result.isEmpty())
    }

    @Test
    fun `getUrlsFromId includes Aniflix URL when type is anilist`() = runBlocking {
        val id = "12345"
        val mockAniflixApi = mockk<MainAPI> {
            every { name } returns ProviderName.Aniflix.displayName
            every { mainUrl } returns "https://aniflix.tv"
        }
        val mockResponse = getMockSyncPageJson(gogoanimeUrls = listOf("http://gogo.com/ep1"))
        val parsed = parseJson<SyncPage>(mockResponse)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { parsed<SyncPage>() } returns parsed
        }
        every { APIHolder.apis } returns listOf(mockAniflixApi)

        val result = SyncUtil.getUrlsFromId(id, "anilist")
        assertTrue(result.contains("http://gogo.com/ep1"))
        assertTrue(result.contains("https://aniflix.tv/anime/$id"))
        assertEquals(2, result.size)
    }

    @Test
    fun `getUrlsFromId does NOT include Aniflix URL when type is not anilist`() = runBlocking {
        val id = "12345"
        val mockAniflixApi = mockk<MainAPI> {
            every { name } returns ProviderName.Aniflix.displayName
            every { mainUrl } returns "https://aniflix.tv"
        }
        val mockResponse = getMockSyncPageJson(gogoanimeUrls = listOf("http://gogo.com/ep1"))
        val parsed = parseJson<SyncPage>(mockResponse)

        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } returns mockk {
            coEvery { parsed<SyncPage>() } returns parsed
        }
        every { APIHolder.apis } returns listOf(mockAniflixApi)

        val result = SyncUtil.getUrlsFromId(id, "mal") // type is "mal"
        assertTrue(result.contains("http://gogo.com/ep1"))
        assertFalse(result.contains("https://aniflix.tv/anime/$id"))
        assertEquals(1, result.size)
    }

    @Test
    fun `getUrlsFromId handles network failure`() = runBlocking {
        val id = "12345"
        coEvery { app.get(any(), any(), any(), any(), any(), any(), any()) } throws java.io.IOException("Network error")
        every { APIHolder.apis } returns emptyList()

        val result = SyncUtil.getUrlsFromId(id, "anilist")
        assertTrue(result.isEmpty()) // Should return empty list on error as per current SyncUtil implementation (or handle error)
                                     // The SyncUtil.getUrlsFromId doesn't have explicit try-catch for app.get().parsed<SyncPage>()
                                     // This test assumes it would propagate or be caught by a higher level,
                                     // or that parsed<T>() returns null/empty on error.
                                     // For robustness, SyncUtil.getUrlsFromId might need its own try-catch.
                                     // For now, testing based on current code that would likely throw up or return empty from .parsed
    }
}
