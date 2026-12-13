package com.alyaai.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small local history store. It stores conversation text on-device only. */
class AlyaMemory(context: Context) {
    private val prefs = context.getSharedPreferences("alya_memory_v1", Context.MODE_PRIVATE)

    fun load(): List<ChatMessage> {
        val raw = prefs.getString("history", "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                ChatMessage(
                    text = item.optString("text"),
                    fromAlya = item.optBoolean("alya"),
                    timestamp = item.optLong("time")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun append(message: ChatMessage) {
        val history = (load() + message).takeLast(100)
        val array = JSONArray()
        history.forEach {
            array.put(JSONObject().put("text", it.text).put("alya", it.fromAlya).put("time", it.timestamp))
        }
        prefs.edit().putString("history", array.toString()).apply()
    }

    fun clear() { prefs.edit().remove("history").apply() }
}
