package com.example.brewlab.data.sync

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.brewlab.R

/** Posts the "offline changes synced" notification after a background sync uploaded something. */
object SyncNotifications {

    private const val CHANNEL_ID = "brewlab_sync"
    private const val NOTIFICATION_ID = 1001

    fun showSyncComplete(context: Context, syncedChanges: Int) {
        // Android 13+ (API 33): notifications need the runtime permission. If the user tapped
        // "Not now" on NotificationPermissionBanner we silently skip instead of crashing.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = NotificationManagerCompat.from(context)
        // Creating a channel that already exists is a no-op, so this is safe on every call.
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.sync_channel_name))
                .setDescription(context.getString(R.string.sync_channel_description))
                .build()
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(context.getString(R.string.sync_notification_title))
            .setContentText(
                context.resources.getQuantityString(
                    R.plurals.sync_notification_text,
                    syncedChanges,
                    syncedChanges,
                )
            )
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
