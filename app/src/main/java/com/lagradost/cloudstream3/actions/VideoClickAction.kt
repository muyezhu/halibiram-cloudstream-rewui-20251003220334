package com.lagradost.cloudstream3.actions

import android.content.Context

/**
 * Defines an action that can be triggered when a user clicks on specific video-related UI elements.
 * Plugins can register implementations of this interface to provide custom behaviors.
 */
interface VideoClickAction {
    /**
     * The display name of this action, which might be shown in UI elements.
     */
    val name: String

    /**
     * The filename of the plugin that registered this action.
     * This is typically set by the plugin system when the action is registered.
     */
    var sourcePlugin: String?

    /**
     * Executes the action.
     *
     * @param context The Android context.
     * @param data Relevant data for the action, e.g., video ID, URL, or other metadata.
     *             The exact type and structure of this data will depend on the specific action
     *             and what information it needs to perform its task.
     */
    fun handle(context: Context, data: Any) // `data` type might need to be more specific if possible
}
