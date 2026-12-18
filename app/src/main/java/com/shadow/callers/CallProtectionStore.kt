package com.shadow.callers

import android.content.Context

/** Local-only call protection storage. No phone numbers are uploaded. */
object CallProtectionStore {
    private const val PREFS = "shadow_call_protection"
    private const val KEY_BLOCKED = "blocked_numbers"
    private const val KEY_SPAM = "reported_spam_numbers"
    private const val KEY_LAST_NUMBER = "last_incoming_number"
    private const val KEY_LAST_TIME = "last_incoming_time"
    private const val KEY_LAST_BLOCKED = "last_call_was_blocked"
    private const val KEY_HISTORY = "screened_call_history"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun normalize(number: String): String =
        number.filter { it.isDigit() || it == '+' }

    fun blockedNumbers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED, emptySet())?.toSet() ?: emptySet()

    fun addBlocked(context: Context, number: String): Boolean {
        val normalized = normalize(number)
        if (normalized.length < 7) return false
        val updated = blockedNumbers(context).toMutableSet().apply { add(normalized) }
        prefs(context).edit().putStringSet(KEY_BLOCKED, updated).apply()
        return true
    }

    fun removeBlocked(context: Context, number: String) {
        val updated = blockedNumbers(context).toMutableSet().apply { remove(number) }
        prefs(context).edit().putStringSet(KEY_BLOCKED, updated).apply()
    }

    fun reportedSpamNumbers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_SPAM, emptySet())?.toSet() ?: emptySet()

    fun reportSpam(context: Context, number: String): Boolean {
        val normalized = normalize(number)
        if (normalized.length < 7) return false
        val updated = reportedSpamNumbers(context).toMutableSet().apply { add(normalized) }
        prefs(context).edit().putStringSet(KEY_SPAM, updated).apply()
        return true
    }

    fun removeSpamReport(context: Context, number: String) {
        val updated = reportedSpamNumbers(context).toMutableSet().apply { remove(number) }
        prefs(context).edit().putStringSet(KEY_SPAM, updated).apply()
    }

    fun isReportedSpam(context: Context, number: String): Boolean {
        val normalized = normalize(number)
        return reportedSpamNumbers(context).any { saved ->
            saved == normalized || (saved.length >= 10 && normalized.endsWith(saved.takeLast(10)))
        }
    }

    fun isBlocked(context: Context, number: String): Boolean {
        val normalized = normalize(number)
        return blockedNumbers(context).any { saved ->
            saved == normalized || (saved.length >= 10 && normalized.endsWith(saved.takeLast(10)))
        }
    }

    data class ScreenedCall(val number: String, val timestamp: Long, val blocked: Boolean, val displayName: String = "")

    fun callHistory(context: Context): List<ScreenedCall> =
        prefs(context).getStringSet(KEY_HISTORY, emptySet()).orEmpty()
            .mapNotNull { row ->
                val parts = row.split("|", limit = 4)
                if (parts.size < 3) null else {
                    val timestamp = parts[0].toLongOrNull() ?: return@mapNotNull null
                    ScreenedCall(parts[2], timestamp, parts[1] == "1", parts.getOrElse(3) { "" })
                }
            }
            .sortedByDescending { it.timestamp }

    fun saveIncoming(context: Context, number: String, blocked: Boolean, displayName: String = "") {
        val now = System.currentTimeMillis()
        val history = callHistory(context).toMutableList()
        history.add(ScreenedCall(number, now, blocked, displayName))
        val rows = history.sortedByDescending { it.timestamp }.take(50)
            .map { it.timestamp.toString() + "|" + (if (it.blocked) "1" else "0") + "|" + it.number + "|" + it.displayName.replace("|", " ") }.toSet()
        prefs(context).edit()
            .putString(KEY_LAST_NUMBER, number)
            .putString("last_incoming_name", displayName)
            .putLong(KEY_LAST_TIME, now)
            .putBoolean(KEY_LAST_BLOCKED, blocked)
            .putStringSet(KEY_HISTORY, rows)
            .apply()
    }

    fun clearAll(context: Context) {
        prefs(context).edit()
            .remove(KEY_BLOCKED)
            .remove(KEY_SPAM)
            .remove(KEY_HISTORY)
            .remove(KEY_LAST_NUMBER)
            .remove("last_incoming_name")
            .remove(KEY_LAST_TIME)
            .remove(KEY_LAST_BLOCKED)
            .apply()
    }

    fun clearCallHistory(context: Context) {
        prefs(context).edit()
            .remove(KEY_HISTORY)
            .remove(KEY_LAST_NUMBER)
            .remove("last_incoming_name")
            .remove(KEY_LAST_TIME)
            .remove(KEY_LAST_BLOCKED)
            .apply()
    }

    fun lastIncoming(context: Context): String =
        prefs(context).getString(KEY_LAST_NUMBER, "").orEmpty()

    fun lastIncomingName(context: Context): String =
        prefs(context).getString("last_incoming_name", "").orEmpty()

    fun lastCallWasBlocked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LAST_BLOCKED, false)
}
