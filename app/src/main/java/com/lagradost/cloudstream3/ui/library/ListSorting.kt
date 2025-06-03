package com.lagradost.cloudstream3.ui.library

/**
 * Placeholder for ListSorting enum.
 * Defines different ways a list (e.g., library, search results) can be sorted.
 */
enum class ListSorting {
    Query, // Added
    RatingHigh, // Added
    RatingLow, // Added
    AlphabeticalA, // A-Z
    AlphabeticalZ, // Z-A
    UpdatedNew, // Added
    UpdatedOld, // Added
    ReleaseDateNew, // Added
    ReleaseDateOld, // Added
    DateAdded, // Existing (might be redundant or map to Updated/ReleaseDate)
    LastWatched, // Existing
    Rating, // Existing (might be redundant with High/Low, or a general rating sort)
    None;

    // Example: A companion object function to get a default or based on preference
    // companion object {
    //     fungetDefault(): ListSorting = AlphabeticalA
    // }
}
