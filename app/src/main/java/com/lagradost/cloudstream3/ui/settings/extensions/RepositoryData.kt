package com.lagradost.cloudstream3.ui.settings.extensions

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Data class representing a repository for extensions/plugins.
 */
data class RepositoryData(
    @JsonProperty("name") val name: String, // Name of the repository
    @JsonProperty("url") val url: String,   // URL to the repository's manifest or plugin list
    @JsonProperty("isPinned") val isPinned: Boolean = false // Optional: whether the user has pinned this repo
)
