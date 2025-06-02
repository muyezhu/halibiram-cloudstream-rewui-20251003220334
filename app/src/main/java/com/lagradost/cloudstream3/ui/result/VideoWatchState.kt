package com.lagradost.cloudstream3.ui.result

/**
 * Placeholder for VideoWatchState enum.
 * Represents the specific watch progress of a single video/episode.
 */
enum class VideoWatchState {
    None,          // Not watched at all
    Watched,       // Fully watched
    Watching,      // Partially watched
    Pending;       // Marked to watch, but not started (if different from None)

    // Example utility function
    // fun isCompleted(): Boolean = this == Watched
}
