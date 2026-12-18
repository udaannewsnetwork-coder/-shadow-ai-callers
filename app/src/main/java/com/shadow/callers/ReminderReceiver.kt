package com.shadow.callers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", -1L)
        val reminder = ReminderStore.all(context).firstOrNull { it.id == id } ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("shadow_reminders", "SHADOW Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val notification = NotificationCompat.Builder(context, "shadow_reminders")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("SHADOW Reminder")
            .setContentText(reminder.title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.title))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) } catch (_: SecurityException) { }

        if (reminder.repeat == "DAILY" || reminder.repeat == "WEEKLY") {
            val next = Calendar.getInstance().apply {
                timeInMillis = reminder.triggerAt
                if (reminder.repeat == "DAILY") add(Calendar.DAY_OF_YEAR, 1) else add(Calendar.WEEK_OF_YEAR, 1)
                while (timeInMillis <= System.currentTimeMillis()) {
                    if (reminder.repeat == "DAILY") add(Calendar.DAY_OF_YEAR, 1) else add(Calendar.WEEK_OF_YEAR, 1)
                }
            }.timeInMillis
            val updated = reminder.copy(triggerAt = next)
            ReminderStore.update(context, updated)
            ReminderScheduler.schedule(context, updated)
        } else {
            ReminderStore.delete(context, reminder.id)
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) ReminderScheduler.rescheduleAll(context)
    }
}
