package com.lagradost.cloudstream3.utils

import android.content.Context
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.* // Wildcard import
import com.google.android.gms.cast.* // Wildcard import
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import com.google.android.gms.cast.MediaInfo // Specific import, also covered by wildcard
// import com.google.android.gms.cast.framework.CastButtonFactory // Covered by wildcard
// import com.google.android.gms.cast.framework.CastContext // Covered by wildcard
// import com.google.android.gms.cast.framework.CastSession // Covered by wildcard
// import com.google.android.gms.cast.framework.SessionManager // Covered by wildcard
// import com.google.android.gms.cast.framework.SessionManagerListener // Covered by wildcard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CastStatus(
    val isConnected: Boolean = false,
    val deviceName: String? = null,
    val deviceVolume: Double? = null, // Added for device volume
    val isDeviceMuted: Boolean? = null  // Added for device mute status
)

class CastHelper @Inject constructor(@ApplicationContext private val context: Context) {

    private var castContext: CastContext? = null
    private var sessionManager: SessionManager? = null
    private var castSession: CastSession? = null

    private var castListener: Cast.Listener? = null
    private val _castStatus = MutableStateFlow(CastStatus())
    val castStatus: StateFlow<CastStatus> = _castStatus.asStateFlow()

    private val sessionManagerListener = object : SessionManagerListener<CastSession> {
        override fun onSessionEnded(session: CastSession, error: Int) {
            onDisconnected()
        }

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            onConnected(session)
        }

        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            onDisconnected()
        }

        override fun onSessionStarted(session: CastSession, sessionId: String) {
            onConnected(session)
        }

        override fun onSessionStartFailed(session: CastSession, error: Int) {
            onDisconnected()
        }

        override fun onSessionStarting(session: CastSession) {
            _castStatus.value = CastStatus(isConnected = false, deviceName = session.castDevice.friendlyName)
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            onDisconnected() // Treat suspension as disconnection for simplicity for now
        }

        override fun onSessionEnding(session: CastSession) {}
        override fun onSessionResuming(session: CastSession, sessionId: String) {
            _castStatus.value = CastStatus(isConnected = false, deviceName = session.castDevice.friendlyName)
        }
    }

    init {
        try {
            // Initialize CastContext lazily or ensure it's called on the main thread.
            // For now, assuming it's safe here or handled by the SDK.
            castContext = CastContext.getSharedInstance(context.applicationContext)
            sessionManager = castContext?.sessionManager
            castSession = sessionManager?.currentCastSession
            sessionManager?.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
            updateCastStatus()
        } catch (e: Exception) {
            // Handle CastContext initialization errors, e.g., Google Play services not available
            _castStatus.value = CastStatus(isConnected = false, deviceName = "Error initializing Cast")
        }
    }

    private fun onConnected(session: CastSession) {
        castSession = session
        _castStatus.value = CastStatus(isConnected = true, deviceName = session.castDevice.friendlyName)
        // Initialize with current device volume and mute state
        _castStatus.value = _castStatus.value.copy(
            deviceVolume = session.volume,
            isDeviceMuted = session.isMute
        )

        // Add Cast.Listener to listen for volume changes on the session
        castListener = object : Cast.Listener() {
            override fun onVolumeChanged() {
                castSession?.let { activeSession -> // Ensure session is still valid
                    _castStatus.value = _castStatus.value.copy(
                        deviceVolume = activeSession.volume,
                        isDeviceMuted = activeSession.isMute
                    )
                }
            }
        }
        session.addCastListener(castListener!!)
    }

    private fun onDisconnected() {
        castSession?.removeCastListener(castListener) // Remove listener
        castListener = null // Clear the listener
        castSession = null
        _castStatus.value = CastStatus(
            isConnected = false,
            deviceName = null,
            deviceVolume = null, // Reset device volume/mute state
            isDeviceMuted = null
        )
    }

    private fun updateCastStatus() {
        if (castSession != null && castSession.isConnected) {
            onConnected(castSession)
        } else {
            onDisconnected()
        }
    }

    fun getCastContext(): CastContext? = castContext

    fun getCastSession(): CastSession? = castSession

    fun setUpMediaRouteButton(context: Context, mediaRouteButton: MediaRouteButton) {
        castContext?.let {
            try {
                CastButtonFactory.setUpMediaRouteButton(context.applicationContext, mediaRouteButton)
            } catch (e: Exception) {
                // Log error or handle cases where Cast SDK might not be fully initialized
                // For example, if Google Play Services are missing or outdated.
                // It's also possible for CastContext.getSharedInstance to throw an exception
                // if called at the wrong time or if Play Services are unavailable.
                // Consider logging e.printStackTrace() or using a proper logger.
            }
        }
    }

    // Call this when the lifecycle of the component using CastHelper ends
    fun onCleared() {
        sessionManager?.removeSessionManagerListener(sessionManagerListener, CastSession::class.java)
        castSession = null
        sessionManager = null
        castContext = null
    }

    fun setDeviceVolume(volume: Double) {
        castSession?.setVolume(volume.coerceIn(0.0, 1.0))
        // The Cast.Listener's onVolumeChanged should then update _castStatus
    }

    fun setDeviceMute(muted: Boolean) {
        castSession?.setMute(muted)
        // The Cast.Listener's onVolumeChanged should then update _castStatus
    }
}
