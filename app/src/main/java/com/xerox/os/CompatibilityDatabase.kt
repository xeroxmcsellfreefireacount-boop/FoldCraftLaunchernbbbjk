package com.xerox.os

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Local, device-specific compatibility notes. A process start is never recorded as a playable result. */
class CompatibilityDatabase(context: Context) {
    private val prefs = context.getSharedPreferences("xerox_compatibility_db_v1", Context.MODE_PRIVATE)

    data class Record(
        val id: String, val gameId: String, val gameTitle: String, val status: String,
        val device: String, val gpu: String, val android: String, val abi: String,
        val details: String, val timestamp: Long
    )

    fun all(): List<Record> {
        val a = JSONArray(prefs.getString("records", "[]") ?: "[]")
        return (0 until a.length()).mapNotNull { i -> runCatching {
            val o = a.getJSONObject(i)
            Record(o.getString("id"), o.getString("gameId"), o.getString("gameTitle"),
                o.getString("status"), o.getString("device"), o.getString("gpu"),
                o.getString("android"), o.getString("abi"), o.optString("details"), o.getLong("timestamp"))
        }.getOrNull() }
    }

    fun record(game: GameEntry, status: String, gpu: String, details: String) {
        val item = Record(UUID.randomUUID().toString(), game.id, game.title, status,
            "${Build.MANUFACTURER} ${Build.MODEL} (${Build.HARDWARE})", gpu,
            "Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}",
            Build.SUPPORTED_ABIS.joinToString(), details, System.currentTimeMillis())
        val next = (listOf(item) + all()).take(500)
        val a = JSONArray()
        next.forEach { r -> a.put(JSONObject().apply {
            put("id", r.id); put("gameId", r.gameId); put("gameTitle", r.gameTitle)
            put("status", r.status); put("device", r.device); put("gpu", r.gpu)
            put("android", r.android); put("abi", r.abi); put("details", r.details); put("timestamp", r.timestamp)
        }) }
        prefs.edit().putString("records", a.toString()).apply()
    }
}
