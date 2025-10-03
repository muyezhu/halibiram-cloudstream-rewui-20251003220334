package com.lagradost.cloudstream3.data.repository

import com.lagradost.cloudstream3.ui.home.ContentItem
import com.lagradost.cloudstream3.ui.home.ContentItemEnhanced
import com.lagradost.cloudstream3.ui.home.ContentType
import com.lagradost.cloudstream3.ui.home.HomePageList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Repository for managing content data
 * This would typically connect to your API/database
 */
class ContentRepository {
    
    // Cache for storing loaded content
    private val contentCache = mutableMapOf<String, List<ContentItem>>()
    private val detailsCache = mutableMapOf<String, ContentItemEnhanced>()
    
    /**
     * Get home page content with caching
     */
    suspend fun getHomeContent(): Result<List<HomePageList>> = withContext(Dispatchers.IO) {
        try {
            // Simulate network call
            delay(800)
            
            // Check if we have cached data
            if (contentCache.isNotEmpty()) {
                // Return cached data immediately, but still fetch fresh data
                val cachedLists = buildHomePageLists(contentCache)
                return@withContext Result.success(cachedLists)
            }
            
            // Fetch fresh data
            val homeLists = fetchHomeContent()
            
            // Update cache
            homeLists.forEach { list ->
                contentCache[list.title] = list.items
            }
            
            Result.success(homeLists)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Get content details
     */
    suspend fun getContentDetails(contentId: String): Result<ContentItemEnhanced> = withContext(Dispatchers.IO) {
        try {
            // Check cache first
            detailsCache[contentId]?.let {
                return@withContext Result.success(it)
            }
            
            // Simulate network call
            delay(500)
            
            val details = fetchContentDetails(contentId)
            detailsCache[contentId] = details
            
            Result.success(details)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Search content
     */
    suspend fun searchContent(query: String): Flow<List<ContentItem>> = flow {
        // Emit cached results immediately if available
        val cachedResults = contentCache.values.flatten()
            .filter { it.title.contains(query, ignoreCase = true) }
        
        if (cachedResults.isNotEmpty()) {
            emit(cachedResults)
        }
        
        // Simulate network search
        delay(1000)
        
        val searchResults = performSearch(query)
        emit(searchResults)
    }
    
    /**
     * Get content by genre
     */
    suspend fun getContentByGenre(genre: String): List<ContentItem> = withContext(Dispatchers.IO) {
        delay(500)
        generateGenreSpecificContent(genre)
    }
    
    /**
     * Get trending content with real-time updates
     */
    fun getTrendingContent(): Flow<List<ContentItem>> = flow {
        while (true) {
            val trending = fetchTrendingContent()
            emit(trending)
            delay(30000) // Update every 30 seconds
        }
    }
    
    /**
     * Mark content as watched
     */
    suspend fun markAsWatched(contentId: String, progress: Float) {
        // Store watch progress (would typically sync with backend)
        // For now, just update local cache
    }
    
    /**
     * Get continue watching list
     */
    suspend fun getContinueWatching(): List<ContentItem> = withContext(Dispatchers.IO) {
        delay(300)
        generateContinueWatchingContent()
    }
    
    // Private helper methods
    
    private fun buildHomePageLists(cache: Map<String, List<ContentItem>>): List<HomePageList> {
        return cache.map { (title, items) ->
            HomePageList(title, items)
        }
    }
    
    private suspend fun fetchHomeContent(): List<HomePageList> {
        return listOf(
            HomePageList("Featured", generateFeaturedContent()),
            HomePageList("Trending Now", fetchTrendingContent()),
            HomePageList("New Releases", generateNewReleases()),
            HomePageList("Popular Movies", generatePopularMovies()),
            HomePageList("Top Rated TV Shows", generateTopRatedTVShows()),
            HomePageList("Anime", generateAnimeContent()),
            HomePageList("Continue Watching", generateContinueWatchingContent()),
            HomePageList("Action & Adventure", generateGenreSpecificContent("Action")),
            HomePageList("Comedy", generateGenreSpecificContent("Comedy")),
            HomePageList("Drama", generateGenreSpecificContent("Drama"))
        )
    }
    
    private fun fetchContentDetails(contentId: String): ContentItemEnhanced {
        // Generate detailed content based on ID
        val baseTitle = when {
            contentId.startsWith("featured") -> "Dune: Part Two"
            contentId.startsWith("trending") -> "The Last of Us"
            contentId.startsWith("anime") -> "Attack on Titan"
            else -> "Unknown Content"
        }
        
        return ContentItemEnhanced(
            id = contentId,
            title = baseTitle,
            posterUrl = "https://picsum.photos/seed/$contentId/400/600",
            backdropUrl = "https://picsum.photos/seed/${contentId}_backdrop/1280/720",
            year = 2023,
            rating = 8.5f,
            genres = listOf("Action", "Sci-Fi", "Drama"),
            type = if (contentId.contains("tv") || contentId.contains("anime")) ContentType.TV_SHOW else ContentType.MOVIE,
            duration = "2h 35min",
            seasons = if (contentId.contains("tv")) 4 else null,
            episodes = if (contentId.contains("tv")) 40 else null,
            description = "An epic saga that spans across time and space, featuring stunning visuals and compelling storytelling that will keep you engaged from start to finish."
        )
    }
    
    private fun performSearch(query: String): List<ContentItem> {
        // Simulate search results
        val allContent = listOf(
            generateFeaturedContent(),
            fetchTrendingContent(),
            generatePopularMovies(),
            generateAnimeContent()
        ).flatten()
        
        return allContent.filter { 
            it.title.contains(query, ignoreCase = true) 
        }.take(20)
    }
    
    private fun generateFeaturedContent(): List<ContentItem> {
        val titles = listOf(
            "Dune: Part Two", "Oppenheimer", "The Batman", 
            "Spider-Man: Across the Spider-Verse", "Guardians of the Galaxy Vol. 3"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "featured_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                backdropUrl = "https://picsum.photos/seed/${title}_backdrop/800/450",
                year = 2023,
                rating = (7.5 + Random.nextDouble() * 2).toFloat(),
                genres = listOf("Action", "Sci-Fi", "Adventure"),
                type = ContentType.MOVIE
            )
        }
    }
    
    private fun fetchTrendingContent(): List<ContentItem> {
        val titles = listOf(
            "The Last of Us", "House of the Dragon", "Wednesday", 
            "The Mandalorian", "Stranger Things"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "trending_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2023,
                rating = (8.0 + Random.nextDouble() * 1.5).toFloat(),
                genres = listOf("Drama", "Thriller"),
                type = ContentType.TV_SHOW,
                seasons = Random.nextInt(1, 6)
            )
        }
    }
    
    private fun generateNewReleases(): List<ContentItem> {
        val titles = listOf(
            "Napoleon", "The Killer", "Aquaman 2", "The Marvels", "Wish"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "new_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2024,
                rating = (6.5 + Random.nextDouble() * 2.5).toFloat(),
                type = ContentType.MOVIE,
                isNew = true
            )
        }
    }
    
    private fun generatePopularMovies(): List<ContentItem> {
        val titles = listOf(
            "Inception", "Interstellar", "The Dark Knight", "Pulp Fiction"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "popular_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2010 + index,
                rating = (8.5 + Random.nextDouble()).toFloat(),
                type = ContentType.MOVIE
            )
        }
    }
    
    private fun generateTopRatedTVShows(): List<ContentItem> {
        val titles = listOf(
            "Breaking Bad", "The Wire", "The Sopranos", "Game of Thrones"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "top_tv_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                rating = (8.8 + Random.nextDouble() * 0.7).toFloat(),
                type = ContentType.TV_SHOW,
                seasons = Random.nextInt(3, 8)
            )
        }
    }
    
    private fun generateAnimeContent(): List<ContentItem> {
        val titles = listOf(
            "Attack on Titan", "Death Note", "One Piece", "Naruto"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "anime_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                rating = (8.2 + Random.nextDouble() * 1.3).toFloat(),
                type = ContentType.ANIME,
                isDubbed = Random.nextBoolean(),
                isSubbed = true
            )
        }
    }
    
    private fun generateContinueWatchingContent(): List<ContentItem> {
        val titles = listOf(
            "The Crown", "Stranger Things", "The Witcher"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "continue_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                type = ContentType.TV_SHOW,
                watchProgress = Random.nextFloat() * 0.8f + 0.1f,
                currentEpisode = "S${Random.nextInt(1, 5)}E${Random.nextInt(1, 10)}",
                remainingTime = "${Random.nextInt(10, 50)} min left"
            )
        }
    }
    
    private fun generateGenreSpecificContent(genre: String): List<ContentItem> {
        val titles = when (genre) {
            "Action" -> listOf("Die Hard", "Mad Max", "John Wick")
            "Comedy" -> listOf("The Hangover", "Superbad", "Ted")
            "Drama" -> listOf("The Pianist", "12 Years a Slave", "Moonlight")
            else -> listOf("Movie 1", "Movie 2", "Movie 3")
        }
        
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "${genre.lowercase()}_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                genres = listOf(genre),
                type = ContentType.MOVIE
            )
        }
    }
}