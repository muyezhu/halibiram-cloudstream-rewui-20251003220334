package com.lagradost.cloudstream3.utils

import android.content.Context
import androidx.media3.cast.CastOptions
import androidx.media3.cast.CastUtils
import androidx.media3.common.OptionsProvider
import androidx.media3.cast.SessionProvider
// Unused imports related to old notification/media options.
// import com.lagradost.cloudstream3.R
// import com.lagradost.cloudstream3.ui.ControllerActivity
import java.util.*

class CastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions {
        // Notification and expanded controller configuration is handled differently in Media3,
        // likely via MediaNotification.Provider and potentially not in CastOptions directly.
        // val name = ControllerActivity::class.qualifiedName!!
        // val mediaOptions = androidx.media3.cast.CastMediaOptions.Builder()
        //     .setExpandedControllerActivityClassName(name)
        //     .build()

        return CastOptions.Builder()
            .setReceiverApplicationId(CastUtils.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
            //.setReceiverApplicationId("") // Example custom receiver ID
            //  C0868879 = SAMPLE, CHANGE TO A NICE ID at https://developers.google.com/cast/docs/registration
            .setStopReceiverApplicationWhenEndingSession(true)
            // .setCastMediaOptions(mediaOptions) // This method doesn't exist in Media3 CastOptions.Builder
            .build()
    }

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> { // Changed MutableList to List
        return Collections.emptyList()
    }
}