package com.shadow.callers

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ShadowNote(val id: Long, val text: String, val createdAt: Long)

object NoteStore {
    private const val PREFS = "shadow_quick_notes"
    private const val KEY = "notes"

    fun getAll(context: Context): List<ShadowNote> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                ShadowNote(item.optLong("id"), item.optString("text"), item.optLong("createdAt"))
            }.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(context: Context, text: String): Boolean {
        val clean = text.trim()
        if (clean.isBlank()) return false
        val notes = getAll(context).toMutableList()
        notes.add(0, ShadowNote(System.currentTimeMillis(), clean, System.currentTimeMillis()))
        val array = JSONArray()
        notes.take(200).forEach { note ->
            array.put(JSONObject().put("id", note.id).put("text", note.text).put("createdAt", note.createdAt))
        }
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).commit()
    }

    fun delete(context: Context, id: Long) {
        val array = JSONArray()
        getAll(context).filterNot { it.id == id }.forEach { note ->
            array.put(JSONObject().put("id", note.id).put("text", note.text).put("createdAt", note.createdAt))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
