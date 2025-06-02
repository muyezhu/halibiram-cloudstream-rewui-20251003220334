package com.lagradost.cloudstream3.ui

/**
 * Placeholder for SyncWatchType enum.
 * This might be similar to WatchType but specifically for synchronization purposes
 * with external services like MAL, AniList, etc.
 * The actual values would depend on what those services support or how the app maps them.
 */
enum class SyncWatchType {
    WATCHING,
    COMPLETED,
    ON_HOLD,
    DROPPED,
    PLAN_TO_WATCH,
    REWATCHING; // Example value

    // Conversion from app's WatchType could be useful here if they differ.
    // fun fromWatchType(watchType: WatchType): SyncWatchType { ... }
}
