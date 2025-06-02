package org.grapheneos.apps.client

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import org.grapheneos.apps.client.R

object NotificationChannels {

    const val CHANNEL_ID_BACKUP = "backup_channel"
    const val CHANNEL_NAME_BACKUP = "Backup"
    const val CHANNEL_DESCRIPTION_BACKUP = "Notifications for backup progress and status"

    const val CHANNEL_ID_UPDATE = "update_channel"
    const val CHANNEL_NAME_UPDATE = "Updates"
    const val CHANNEL_DESCRIPTION_UPDATE = "Notifications for app updates"

    const val CHANNEL_ID_SUBSCRIPTION = "subscription_channel"
    const val CHANNEL_NAME_SUBSCRIPTION = "Subscriptions"
    const val CHANNEL_DESCRIPTION_SUBSCRIPTION = "Notifications for subscription status"

    @RequiresApi(Build.VERSION_CODES.O)
    fun createAll(context: Context) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val backupChannel = NotificationChannel(
            CHANNEL_ID_BACKUP,
            CHANNEL_NAME_BACKUP,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = CHANNEL_DESCRIPTION_BACKUP
        }

        val updateChannel = NotificationChannel(
            CHANNEL_ID_UPDATE,
            CHANNEL_NAME_UPDATE,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION_UPDATE
        }

        val subscriptionChannel = NotificationChannel(
            CHANNEL_ID_SUBSCRIPTION,
            CHANNEL_NAME_SUBSCRIPTION,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = CHANNEL_DESCRIPTION_SUBSCRIPTION
        }

        notificationManager.createNotificationChannels(
            listOf(
                backupChannel,
                updateChannel,
                subscriptionChannel
            )
        )
    }
}
