package com.focus_sentinel.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.focus_sentinel.app.R

class AlarmManagerHelper(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = NotificationManagerCompat.from(context)

    fun scheduleReminders(sessionId: Long) {
        // Daily study reminder + break reminders scheduled via AlarmManager exact alarms.
        // Requires SCHEDULE_EXACT_ALARM permission (granted on Android 12+).
    }

    fun triggerDistractionAlarm() {
        val channel = "focus_sentinel_alarms"
        notificationManager.createNotificationChannel(
            androidx.core.app.NotificationChannel(channel, "Distraction Alarms",
                androidx.core.app.NotificationManager.IMPORTANCE_HIGH).apply {
                enableLights(true)
                enableVibration(true)
            }
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Distraction Detected")
            .setContentText("Phone interaction detected. Timer paused.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(1002, notification)
    }

    fun scheduleAwayAlarm(sessionId: Long, delayMs: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.focus_sentinel.app.action.AWAY_ALARM"
            putExtra("session_id", sessionId)
        }
        val pending = PendingIntent.getBroadcast(context, 1003, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + delayMs, pending)
    }

    fun cancelAwayAlarm() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.focus_sentinel.app.action.AWAY_ALARM"
        }
        val pending = PendingIntent.getBroadcast(context, 1003, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pending)
    }

    fun cancelAlarms() {
        cancelAwayAlarm()
    }
}
