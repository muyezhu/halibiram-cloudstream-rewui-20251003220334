package com.lagradost.cloudstream3.events

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object GlobalAppEvents {
    // For bookmarks updates
    private val _bookmarksUpdatedFlow = MutableSharedFlow<Boolean>(replay = 0) // No need to replay, only live events
    val bookmarksUpdatedFlow = _bookmarksUpdatedFlow.asSharedFlow()

    fun postBookmarksUpdated(updated: Boolean) {
        _bookmarksUpdatedFlow.tryEmit(updated)
    }

    // For library reload
    private val _libraryReloadFlow = MutableSharedFlow<Boolean>(replay = 0)
    val libraryReloadFlow = _libraryReloadFlow.asSharedFlow()

    fun postLibraryReload(shouldReload: Boolean) {
        _libraryReloadFlow.tryEmit(shouldReload)
    }

    // For home screen reload
    private val _homeReloadFlow = MutableSharedFlow<Boolean>(replay = 0)
    val homeReloadFlow = _homeReloadFlow.asSharedFlow()

    fun postHomeReload(shouldReload: Boolean) {
        _homeReloadFlow.tryEmit(shouldReload)
    }
}
