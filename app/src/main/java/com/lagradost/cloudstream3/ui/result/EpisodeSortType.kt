package com.lagradost.cloudstream3.ui.result

/**
 * Placeholder for EpisodeSortType enum.
 * Defines how episodes within a season or show are sorted.
 */
enum class EpisodeSortType {
    NUMBER_ASC,    // Episode 1, 2, 3...
    NUMBER_DESC,   // Episode ...3, 2, 1
    DATE_UPLOADED_ASC,
    DATE_UPLOADED_DESC,
    NONE;

    // Example: A companion object function to get a default
    // companion object {
    //     fun getDefault(): EpisodeSortType = NUMBER_ASC
    // }
}
