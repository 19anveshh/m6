package com.m6.tracker.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.m6.tracker.MainActivity
import com.m6.tracker.R

object NotificationHelper {
    const val CHANNEL_TIMER = "m6_active_timers"
    const val CHANNEL_ALERTS = "m6_screen_alerts"
    const val ONGOING_NOTIFICATION_ID = 1001
    const val ALERT_2H_NOTIFICATION_ID = 2001
    const val ALERT_2H30_NOTIFICATION_ID = 2002

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Active Timers",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps M6 Study and Walk timers accurate while screen is off."
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Screen Time Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts at 2h 00m and 2h 30m daily phone usage."
        }

        manager.createNotificationChannel(timerChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildTimerNotification(
        context: Context,
        title: String,
        content: String
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_notification_m6)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .build()
    }

    fun sendScreenTimeWarning(context: Context, isLimitReached: Boolean, usedMinutes: Int) {
        if (!canPostNotifications(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val openAppIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hours = usedMinutes / 60
        val mins = usedMinutes % 60
        val formatted = "${hours}h ${mins.toString().padStart(2, '0')}m"

        val title = if (isLimitReached) {
            "M6 Limit Hit: 2h 30m Reached"
        } else {
            "M6 Warning: 30m Screen Time Left"
        }
        val body = if (isLimitReached) {
            "Phone usage is $formatted today (excluding M6). Lock your phone and lock in."
        } else {
            "Phone usage is $formatted today (excluding M6). Strict cap is 2h 30m."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_m6)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val id = if (isLimitReached) ALERT_2H30_NOTIFICATION_ID else ALERT_2H_NOTIFICATION_ID
        manager.notify(id, notification)
    }
}
