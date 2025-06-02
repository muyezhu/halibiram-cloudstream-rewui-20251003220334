package com.lagradost.cloudstream3.ui.library

/**
 * Placeholder for ListSorting enum.
 * Defines different ways a list (e.g., library, search results) can be sorted.
 */
enum class ListSorting {
    AlphabeticalA, // A-Z
    AlphabeticalZ, // Z-A
    Rating,
    DateAdded,
    LastWatched,
    None; // Or other sorting options as needed

    // Example: A companion object function to get a default or based on preference
    // companion object {
    //     fungetDefault(): ListSorting = AlphabeticalA
    // }
}
