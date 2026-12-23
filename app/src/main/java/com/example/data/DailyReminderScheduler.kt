package com.example.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar
import java.util.Locale

data class DailyReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 7,
    val minute: Int = 0,
    val message: String = "Check in on your daily habits and active growth challenges!"
) {
    fun formattedTime(): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", displayHour, minute, amPm)
    }
}

object DailyReminderScheduler {
    private const val PREFS_NAME = "tgfy_daily_reminder_prefs"
    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"
    private const val KEY_MESSAGE = "reminder_message"
    private const val REQUEST_CODE = 4201
    const val NOTIFICATION_ID = 4202
    const val DEFAULT_MESSAGE = "Check in on your daily habits and active growth challenges!"

    fun loadSettings(context: Context): DailyReminderSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DailyReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            hour = prefs.getInt(KEY_HOUR, 7).coerceIn(0, 23),
            minute = prefs.getInt(KEY_MINUTE, 0).coerceIn(0, 59),
            message = prefs.getString(KEY_MESSAGE, DEFAULT_MESSAGE)
                ?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE
        )
    }

    fun saveAndSchedule(context: Context, settings: DailyReminderSettings) {
        val clean = settings.copy(
            hour = settings.hour.coerceIn(0, 23),
            minute = settings.minute.coerceIn(0, 59),
            message = settings.message.trim().ifBlank { DEFAULT_MESSAGE }.take(180)
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, clean.enabled)
            .putInt(KEY_HOUR, clean.hour)
            .putInt(KEY_MINUTE, clean.minute)
            .putString(KEY_MESSAGE, clean.message)
            .apply()

        if (clean.enabled) {
            schedule(context, clean)
        } else {
            cancel(context)
        }
    }

    fun rescheduleIfEnabled(context: Context) {
        val settings = loadSettings(context)
        if (settings.enabled) {
            schedule(context, settings)
        }
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = DailyReminderReceiver.ACTION_DAILY_FOCUS_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun schedule(context: Context, settings: DailyReminderSettings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.hour)
            set(Calendar.MINUTE, settings.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }.timeInMillis

        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                AlarmManager.INTERVAL_DAY,
                reminderPendingIntent(context)
            )
        }
    }

    private fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            alarmManager.cancel(reminderPendingIntent(context))
        }
    }

    fun sendTestReminder(context: Context) {
        val settings = loadSettings(context)
        TgfyNotificationHelper.postNotification(
            context = context,
            notificationId = NOTIFICATION_ID,
            title = "TGFY Daily Focus",
            body = settings.message
        )
    }
}
