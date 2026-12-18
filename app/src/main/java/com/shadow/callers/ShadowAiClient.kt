package com.shadow.callers

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ShadowAiClient {
    const val ENDPOINT = "https://shadow-ai-api.udaannewsnetwork.workers.dev/api/chat"
    private const val PREFS = "shadow_ai_connection"
    private const val KEY_TOKEN = "api_token"

    fun token(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TOKEN, "") ?: ""

    fun saveToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TOKEN, token.trim()).apply()
    }

    fun clearToken(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_TOKEN).apply()
    }

    fun chat(context: Context, messages: List<Pair<String, String>>): String {
        val token = token(context)
        require(token.isNotBlank()) { "AI connection key is not configured." }
        val payload = JSONObject().put("messages", JSONArray().apply {
            messages.takeLast(20).forEach { (role, content) ->
                put(JSONObject().put("role", role).put("content", content))
            }
        })
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = JSONObject(response.ifBlank { "{}" })
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("error").ifBlank { "AI service error ($code)" })
            }
            return json.optString("reply").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("AI service returned an empty reply.")
        } finally {
            connection.disconnect()
        }
    }
}
