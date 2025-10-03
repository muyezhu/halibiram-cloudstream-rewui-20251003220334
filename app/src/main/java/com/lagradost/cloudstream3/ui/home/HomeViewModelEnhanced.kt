package com.lagradost.cloudstream3.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Enhanced HomeViewModel with better data management and realistic content
 */
class HomeViewModelEnhanced : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()
    
    // Filter states
    private val _selectedGenre = MutableStateFlow<String?>(null)
    private val _selectedContentType = MutableStateFlow<ContentType>(ContentType.ALL)
    
    init {
        loadHomeScreenData()
        setupFilters()
    }
    
    private fun setupFilters() {
        combine(
            _selectedGenre,
            _selectedContentType
        ) { genre, type ->
            Pair(genre, type)
        }.onEach { (genre, type) ->
            applyFilters(genre, type)
        }.launchIn(viewModelScope)
    }
    
    private fun applyFilters(genre: String?, type: ContentType) {
        // Apply filters to the current data
        val currentState = _uiState.value
        if (!currentState.isLoading && currentState.homeLists.isNotEmpty()) {
            val filteredLists = currentState.homeLists.map { list ->
                list.copy(
                    items = list.items.filter { item ->
                        (genre == null || item.genres?.contains(genre) == true) &&
                        (type == ContentType.ALL || item.type == type)
                    }
                )
            }.filter { it.items.isNotEmpty() }
            
            _uiState.value = currentState.copy(homeLists = filteredLists)
        }
    }
    
    fun loadHomeScreenData() {
        viewModelScope.launch {
            _uiState.value = HomeState(isLoading = true)
            
            try {
                // Simulate network delay
                delay(1500)
                
                val homeLists = generateRealisticContent()
                _uiState.value = HomeState(
                    isLoading = false,
                    homeLists = homeLists,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = HomeState(
                    isLoading = false,
                    error = e.message ?: "Unknown error occurred"
                )
            }
        }
    }
    
    fun refresh() {
        if (!_uiState.value.isLoading) {
            loadHomeScreenData()
        }
    }
    
    fun setGenreFilter(genre: String?) {
        _selectedGenre.value = genre
    }
    
    fun setContentTypeFilter(type: ContentType) {
        _selectedContentType.value = type
    }
    
    private fun generateRealisticContent(): List<HomePageList> {
        return listOf(
            HomePageList(
                title = "Featured",
                items = generateFeaturedContent()
            ),
            HomePageList(
                title = "Trending Now",
                items = generateTrendingContent()
            ),
            HomePageList(
                title = "New Releases",
                items = generateNewReleases()
            ),
            HomePageList(
                title = "Popular Movies",
                items = generatePopularMovies()
            ),
            HomePageList(
                title = "Top Rated TV Shows",
                items = generateTopRatedTVShows()
            ),
            HomePageList(
                title = "Anime",
                items = generateAnimeContent()
            ),
            HomePageList(
                title = "Continue Watching",
                items = generateContinueWatching()
            ),
            HomePageList(
                title = "Action & Adventure",
                items = generateGenreContent("Action")
            ),
            HomePageList(
                title = "Comedy",
                items = generateGenreContent("Comedy")
            ),
            HomePageList(
                title = "Drama",
                items = generateGenreContent("Drama")
            )
        )
    }
    
    private fun generateFeaturedContent(): List<ContentItem> {
        val titles = listOf(
            "Dune: Part Two", "Oppenheimer", "The Batman", "Spider-Man: Across the Spider-Verse",
            "Guardians of the Galaxy Vol. 3", "Avatar: The Way of Water", "Top Gun: Maverick"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "featured_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                backdropUrl = "https://picsum.photos/seed/${title}_backdrop/800/450",
                year = 2023 + Random.nextInt(-2, 1),
                rating = (7.5 + Random.nextDouble() * 2).toFloat(),
                genres = listOf("Action", "Sci-Fi", "Adventure").shuffled().take(2),
                type = ContentType.MOVIE,
                duration = "${90 + Random.nextInt(60)} min",
                description = "An epic adventure that takes you on a journey through spectacular worlds and thrilling action sequences."
            )
        }
    }
    
    private fun generateTrendingContent(): List<ContentItem> {
        val titles = listOf(
            "The Last of Us", "House of the Dragon", "Wednesday", "The Mandalorian",
            "Stranger Things", "The Boys", "Succession", "Breaking Bad", "Better Call Saul"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "trending_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                backdropUrl = "https://picsum.photos/seed/${title}_back/800/450",
                year = 2023 + Random.nextInt(-3, 1),
                rating = (8.0 + Random.nextDouble() * 1.5).toFloat(),
                genres = listOf("Drama", "Thriller", "Mystery").shuffled().take(2),
                type = ContentType.TV_SHOW,
                seasons = Random.nextInt(1, 6),
                episodes = Random.nextInt(6, 24),
                description = "A gripping series that keeps you on the edge of your seat with every episode."
            )
        }
    }
    
    private fun generateNewReleases(): List<ContentItem> {
        val titles = listOf(
            "Napoleon", "The Killer", "Aquaman 2", "The Marvels", "Wish", 
            "Hunger Games: Ballad of Songbirds", "Wonka", "Migration"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "new_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2024,
                rating = (6.5 + Random.nextDouble() * 2.5).toFloat(),
                genres = listOf("Action", "Adventure", "Fantasy", "Drama").shuffled().take(2),
                type = if (Random.nextBoolean()) ContentType.MOVIE else ContentType.TV_SHOW,
                isNew = true
            )
        }
    }
    
    private fun generatePopularMovies(): List<ContentItem> {
        val titles = listOf(
            "Inception", "Interstellar", "The Dark Knight", "Pulp Fiction",
            "The Matrix", "Fight Club", "Forrest Gump", "The Shawshank Redemption"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "popular_movie_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 1994 + Random.nextInt(30),
                rating = (8.5 + Random.nextDouble() * 1).toFloat(),
                genres = listOf("Drama", "Thriller", "Sci-Fi", "Action").shuffled().take(2),
                type = ContentType.MOVIE,
                duration = "${120 + Random.nextInt(60)} min"
            )
        }
    }
    
    private fun generateTopRatedTVShows(): List<ContentItem> {
        val titles = listOf(
            "Breaking Bad", "The Wire", "The Sopranos", "Game of Thrones",
            "True Detective", "Sherlock", "Peaky Blinders", "Mad Men"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "top_tv_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2008 + Random.nextInt(15),
                rating = (8.8 + Random.nextDouble() * 0.7).toFloat(),
                genres = listOf("Drama", "Crime", "Thriller").shuffled().take(2),
                type = ContentType.TV_SHOW,
                seasons = Random.nextInt(3, 8),
                episodes = Random.nextInt(8, 13) * Random.nextInt(3, 8)
            )
        }
    }
    
    private fun generateAnimeContent(): List<ContentItem> {
        val titles = listOf(
            "Attack on Titan", "Death Note", "One Piece", "Naruto",
            "Demon Slayer", "My Hero Academia", "Jujutsu Kaisen", "One Punch Man"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "anime_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2015 + Random.nextInt(9),
                rating = (8.2 + Random.nextDouble() * 1.3).toFloat(),
                genres = listOf("Anime", "Action", "Adventure", "Fantasy").shuffled().take(3),
                type = ContentType.ANIME,
                episodes = Random.nextInt(12, 500),
                isDubbed = Random.nextBoolean(),
                isSubbed = true
            )
        }
    }
    
    private fun generateContinueWatching(): List<ContentItem> {
        val titles = listOf(
            "The Crown S4E6", "Stranger Things S3E4", "The Witcher S2E3"
        )
        return titles.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "continue_$index",
                title = title.substringBefore(" S"),
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                backdropUrl = "https://picsum.photos/seed/${title}_wide/800/450",
                year = 2023,
                rating = (7.8 + Random.nextDouble() * 1.2).toFloat(),
                type = ContentType.TV_SHOW,
                watchProgress = Random.nextFloat() * 0.8f + 0.1f,
                currentEpisode = title.substringAfter(" "),
                remainingTime = "${Random.nextInt(10, 50)} min left"
            )
        }
    }
    
    private fun generateGenreContent(genre: String): List<ContentItem> {
        val baseTitle = when (genre) {
            "Action" -> listOf("Die Hard", "Mad Max", "John Wick", "Mission Impossible")
            "Comedy" -> listOf("The Hangover", "Superbad", "Ted", "Bridesmaids")
            "Drama" -> listOf("The Pianist", "12 Years a Slave", "Moonlight", "Manchester by the Sea")
            else -> listOf("Movie 1", "Movie 2", "Movie 3", "Movie 4")
        }
        
        return baseTitle.mapIndexed { index, title ->
            ContentItemEnhanced(
                id = "${genre.lowercase()}_$index",
                title = title,
                posterUrl = "https://picsum.photos/seed/$title/400/600",
                year = 2010 + Random.nextInt(14),
                rating = (6.0 + Random.nextDouble() * 3).toFloat(),
                genres = listOf(genre),
                type = ContentType.MOVIE
            )
        }
    }
}

// Enhanced ContentItem with more properties
data class ContentItemEnhanced(
    override val id: String,
    override val title: String,
    override val posterUrl: String,
    val backdropUrl: String? = null,
    val year: Int? = null,
    val rating: Float? = null,
    val genres: List<String>? = null,
    val type: ContentType = ContentType.MOVIE,
    val duration: String? = null,
    val seasons: Int? = null,
    val episodes: Int? = null,
    val description: String? = null,
    val isNew: Boolean = false,
    val watchProgress: Float? = null,
    val currentEpisode: String? = null,
    val remainingTime: String? = null,
    val isDubbed: Boolean = false,
    val isSubbed: Boolean = false
) : ContentItem(id, title, posterUrl)

enum class ContentType {
    ALL,
    MOVIE,
    TV_SHOW,
    ANIME
}