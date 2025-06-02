package com.lagradost.cloudstream3.ui

/**
 * Placeholder for WatchType enum.
 * Defines different states of how a user has watched content.
 */
enum class WatchType(val internalId: Int) {
    NONE(0),
    WATCHING(1),
    COMPLETED(2),
    ON_HOLD(3),
    DROPPED(4),
    PLAN_TO_WATCH(5);
    // Add other types as needed based on original app logic

    companion object {
        fun fromInternalId(internalId: Int?): WatchType {
            return entries.find { it.internalId == internalId } ?: NONE
        }
    }
}
