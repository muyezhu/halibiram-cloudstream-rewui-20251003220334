package com.lagradost.cloudstream3.ui

/**
 * Placeholder for SyncWatchType enum.
 * This might be similar to WatchType but specifically for synchronization purposes
 * with external services like MAL, AniList, etc.
 * The actual values would depend on what those services support or how the app maps them.
 */
enum class SyncWatchType(val internalId: Int) {
    WATCHING(0),
    COMPLETED(1),
    ON_HOLD(2),
    DROPPED(3),
    PLAN_TO_WATCH(4),
    REWATCHING(5), // Consistent with AniListApi usage if it maps REPEATING to 5
    NONE(-1); // Added for completeness, similar to WatchType

    // Conversion from app's WatchType could be useful here if they differ.
    // fun fromWatchType(watchType: WatchType): SyncWatchType { ... }

    companion object {
        fun fromInternalId(internalId: Int?): SyncWatchType {
            return entries.find { it.internalId == internalId } ?: NONE
        }
    }
}
