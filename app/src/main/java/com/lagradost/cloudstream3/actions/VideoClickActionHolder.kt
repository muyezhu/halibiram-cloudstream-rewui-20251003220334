package com.lagradost.cloudstream3.actions

import java.util.Collections

/**
 * Holds a list of registered [VideoClickAction] instances.
 * This allows plugins to register custom actions and the main application
 * to discover and invoke them.
 */
object VideoClickActionHolder {
    /**
     * A thread-safe list of all registered video click actions.
     * Plugins add their actions to this list.
     */
    val allVideoClickActions: MutableList<VideoClickAction> =
        Collections.synchronizedList(mutableListOf<VideoClickAction>())
}
