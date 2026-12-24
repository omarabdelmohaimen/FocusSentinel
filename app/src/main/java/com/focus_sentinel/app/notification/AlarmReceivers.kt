package com.focus_sentinel.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.focus_sentinel.app.R

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        when (action) {
            "com.focus_sentinel.app.action.AWAY_ALARM" -> showAwayAlarm(context)
            else -> { /* ignore */ }
        }
    }

    private fun showAwayAlarm(context: Context) {
        val channel = "focus_sentinel_alarms"
        val nm = NotificationManagerCompat.from(context)
        nm.createNotificationChannel(
            androidx.core.app.NotificationChannel(channel, "Distraction Alarms",
                androidx.core.app.NotificationManager.IMPORTANCE_HIGH).apply {
                enableLights(true)
                enableVibration(true)
            }
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Away from desk")
            .setContentText("You've been away from your desk. Timer paused.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        nm.notify(1004, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Daily study reminder / goal completion / break reminder
        val channel = "focus_sentinel_reminders"
        val nm = NotificationManagerCompat.from(context)
        nm.createNotificationChannel(
            androidx.core.app.NotificationChannel(channel, "Study Reminders",
                androidx.core.app.NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Daily study reminders and goal notifications"
            }
        )
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("FocusSentinel")
            .setContentText("Time to study. Keep your focus streak alive.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        nm.notify(1005, n)
    }
}
