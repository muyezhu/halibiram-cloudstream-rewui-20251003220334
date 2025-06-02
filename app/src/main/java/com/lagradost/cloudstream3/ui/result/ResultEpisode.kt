package com.lagradost.cloudstream3.ui.result

/**
 * Placeholder for ResultEpisode data class.
 * Represents an episode, typically used in UI display or lists.
 */
data class ResultEpisode(
    val id: Int, // Used as a key in cachedStamps, likely an Int
    val episode: Int, // The episode number
    val name: String? = null, // Optional name of the episode
    val description: String? = null, // Optional description
    val posterUrl: String? = null, // Optional poster URL for the episode
    val season: Int? = null, // Optional season number this episode belongs to
    // Add other relevant fields like airDate, duration, etc. as needed
)
