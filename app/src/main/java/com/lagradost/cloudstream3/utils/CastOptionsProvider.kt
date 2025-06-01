package com.lagradost.cloudstream3.utils

import android.content.Context
import androidx.media3.cast.CastOptions
import androidx.media3.cast.CastUtils
import androidx.media3.common.OptionsProvider
import androidx.media3.cast.SessionProvider
import java.util.*

class CastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions {
        // Notification ve expanded controller Media3'te farklı şekilde ayarlanır.
        return CastOptions.Builder()
            .setReceiverApplicationId(CastUtils.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
            // .setReceiverApplicationId("ÖZEL_RECEIVER_ID") // Özelleştirmek isterseniz
            .setStopReceiverApplicationWhenEndingSession(true)
            .build()
    }

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> {
        return emptyList()
    }
}
