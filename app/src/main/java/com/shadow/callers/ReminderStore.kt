package com.shadow.callers

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject

data class ShadowReminder(
    val id: Long,
    val title: String,
    val triggerAt: Long,
    val repeat: String
)

object ReminderStore {
    private const val PREFS = "shadow_reminders"
    private const val KEY = "items"

    fun all(context: Context): List<ShadowReminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                ShadowReminder(o.optLong("id"), o.optString("title"), o.optLong("triggerAt"), o.optString("repeat", "ONCE"))
            }.sortedBy { it.triggerAt }
        } catch (_: Exception) { emptyList() }
    }

    private fun save(context: Context, items: List<ShadowReminder>) {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title).put("triggerAt", it.triggerAt).put("repeat", it.repeat)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, title: String, triggerAt: Long, repeat: String): Boolean {
        if (title.isBlank() || triggerAt <= System.currentTimeMillis()) return false
        val item = ShadowReminder(System.currentTimeMillis(), title.trim(), triggerAt, repeat)
        val items = all(context).toMutableList()
        items.add(item)
        save(context, items)
        ReminderScheduler.schedule(context, item)
        return true
    }

    fun update(context: Context, reminder: ShadowReminder) {
        save(context, all(context).map { if (it.id == reminder.id) reminder else it })
    }

    fun delete(context: Context, id: Long) {
        ReminderScheduler.cancel(context, id)
        save(context, all(context).filterNot { it.id == id })
    }

    fun clear(context: Context) {
        all(context).forEach { ReminderScheduler.cancel(context, it.id) }
        save(context, emptyList())
    }
}

object ReminderScheduler {
    fun schedule(context: Context, reminder: ShadowReminder) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("reminder_id", reminder.id)
        val pending = PendingIntent.getBroadcast(context, reminder.id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAt, pending)
    }

    fun cancel(context: Context, id: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("reminder_id", id)
        val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }

    fun rescheduleAll(context: Context) {
        ReminderStore.all(context).forEach { schedule(context, it) }
    }
}
