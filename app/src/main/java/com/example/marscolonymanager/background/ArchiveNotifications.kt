package com.example.marscolonymanager.background

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.marscolonymanager.MainActivity
import com.example.marscolonymanager.R

internal object ArchiveNotifications {
    const val OPEN_ARCHIVE_ACTION = "com.example.marscolonymanager.OPEN_ARCHIVE"
    private const val CHANNEL_ID = "archive_refresh"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "Archive refreshes", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "Alerts when a requested Mars Archive refresh is ready"
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun showRefreshComplete(context: Context, count: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled() ||
            (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED)
        ) return

        val intent = Intent(context, MainActivity::class.java)
            .setAction(OPEN_ARCHIVE_ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openArchive = PendingIntent.getActivity(context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val message = when (count) {
            0 -> "NASA returned no panoramas for this search."
            1 -> "One panorama record is available offline."
            else -> "$count panorama records are available offline."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_archive)
            .setContentTitle("Mars Archive refreshed")
            .setContentText(message)
            .setContentIntent(openArchive)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(101, notification)
        } catch (_: SecurityException) {
            // The permission can change after it is checked.
        }
    }
}
