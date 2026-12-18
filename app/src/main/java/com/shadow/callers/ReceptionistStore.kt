package com.shadow.callers

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ReceptionistLine(val speaker: String, val text: String, val timestamp: Long)
data class ReceptionistConversation(
    val id: String,
    val caller: String,
    val startedAt: Long,
    val status: String,
    val lines: List<ReceptionistLine>
)

/**
 * Local transcript cache. Only verified transcript text supplied by a connected
 * telephony/AI backend should be written here. This class does not record calls.
 */
object ReceptionistStore {
    private const val PREFS = "shadow_receptionist"
    private const val KEY_CONVERSATIONS = "conversations"

    fun conversations(context: Context): List<ReceptionistConversation> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CONVERSATIONS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val linesJson = item.optJSONArray("lines") ?: JSONArray()
                    val lines = buildList {
                        for (j in 0 until linesJson.length()) {
                            val line = linesJson.optJSONObject(j) ?: continue
                            add(ReceptionistLine(
                                line.optString("speaker"),
                                line.optString("text"),
                                line.optLong("timestamp")
                            ))
                        }
                    }
                    add(ReceptionistConversation(
                        item.optString("id"),
                        item.optString("caller"),
                        item.optLong("startedAt"),
                        item.optString("status", "completed"),
                        lines
                    ))
                }
            }.sortedByDescending { it.startedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendLine(
        context: Context,
        callId: String,
        caller: String,
        speaker: String,
        text: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (callId.isBlank() || text.isBlank()) return
        val items = conversations(context).toMutableList()
        val index = items.indexOfFirst { it.id == callId }
        val updated = if (index >= 0) {
            val old = items[index]
            old.copy(
                lines = (old.lines + ReceptionistLine(speaker, text, timestamp)).takeLast(300),
                status = "in_progress"
            )
        } else {
            ReceptionistConversation(
                callId, caller, timestamp, "in_progress",
                listOf(ReceptionistLine(speaker, text, timestamp))
            )
        }
        if (index >= 0) items[index] = updated else items.add(updated)
        save(context, items)
    }

    fun finishCall(context: Context, callId: String) {
        val items = conversations(context).map {
            if (it.id == callId) it.copy(status = "completed") else it
        }
        save(context, items)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_CONVERSATIONS).apply()
    }

    private fun save(context: Context, items: List<ReceptionistConversation>) {
        val array = JSONArray()
        items.sortedByDescending { it.startedAt }.take(30).forEach { conversation ->
            val lines = JSONArray()
            conversation.lines.forEach { line ->
                lines.put(JSONObject()
                    .put("speaker", line.speaker)
                    .put("text", line.text)
                    .put("timestamp", line.timestamp))
            }
            array.put(JSONObject()
                .put("id", conversation.id)
                .put("caller", conversation.caller)
                .put("startedAt", conversation.startedAt)
                .put("status", conversation.status)
                .put("lines", lines))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CONVERSATIONS, array.toString()).apply()
    }
}
