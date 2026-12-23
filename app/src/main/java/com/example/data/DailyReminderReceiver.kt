package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                DailyReminderScheduler.rescheduleIfEnabled(context)
            }
            ACTION_DAILY_FOCUS_REMINDER -> {
                val settings = DailyReminderScheduler.loadSettings(context)
                if (settings.enabled) {
                    TgfyNotificationHelper.postNotification(
                        context = context,
                        notificationId = DailyReminderScheduler.NOTIFICATION_ID,
                        title = "TGFY Daily Focus",
                        body = settings.message
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_DAILY_FOCUS_REMINDER = "com.aistudio.tgfy.kxpqrm.DAILY_FOCUS_REMINDER"
    }
}
