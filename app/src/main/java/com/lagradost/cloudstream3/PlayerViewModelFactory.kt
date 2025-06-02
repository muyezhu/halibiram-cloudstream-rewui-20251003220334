package com.lagradost.cloudstream3

import android.app.Application
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.savedstate.SavedStateRegistryOwner
// Removed: import com.google.android.gms.cast.framework.CastContext
import com.lagradost.cloudstream3.ui.player.PlayerViewModel
// Add if CastHelper is in a different package, e.g.
import com.lagradost.cloudstream3.utils.CastHelper // Added


class PlayerViewModelFactory(
    private val application: Application,
    owner: SavedStateRegistryOwner, // This is passed to AbstractSavedStateViewModelFactory
    private val castHelper: CastHelper // Will be changed to CastHelper
    // If CastHelper is not nullable, ensure it's always provided.
    // For now, assuming CastHelper can be instantiated and passed.
) : AbstractSavedStateViewModelFactory(owner, null) {

    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle // This is the SavedStateHandle for the ViewModel
    ): T {
        if (modelClass.isAssignableFrom(PlayerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            // The castContext will be replaced with castHelper here
            // Make sure PlayerViewModel's constructor matches this call
            return PlayerViewModel(application, handle, castHelper) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
