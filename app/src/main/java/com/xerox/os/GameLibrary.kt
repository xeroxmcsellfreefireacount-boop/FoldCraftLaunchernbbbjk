package com.xerox.os

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class GameLibrary(context: Context) {
    private val prefs = context.getSharedPreferences("xerox_library_v1", Context.MODE_PRIVATE)

    fun all(): List<GameEntry> {
        val raw = prefs.getString("games", "[]") ?: "[]"
        val array = JSONArray(raw)
        return (0 until array.length()).mapNotNull { i ->
            runCatching {
                val o = array.getJSONObject(i)
                GameEntry(
                    id = o.getString("id"), title = o.getString("title"),
                    documentUri = o.getString("documentUri"),
                    box64Preset = o.optString("box64Preset", "COMPATIBILITY"),
                    graphicsDriver = o.optString("graphicsDriver", "AUTO"),
                    resolution = o.optString("resolution", "1280x720"),
                    forceFullscreen = o.optBoolean("forceFullscreen", false),
                    gameFolderUri = o.optString("gameFolderUri", ""),
                    executableRelativePath = o.optString("executableRelativePath", ""),
                    profileName = o.optString("profileName", "COMPATIBILITY"),
                    memoryProfile = o.optString("memoryProfile", "AUTO"),
                    fpsLimit = o.optInt("fpsLimit", 60),
                    inputProfile = o.optString("inputProfile", "TOUCH_DEFAULT")
                )
            }.getOrNull()
        }
    }

    fun add(title: String, uri: Uri): GameEntry {
        val entry = GameEntry(UUID.randomUUID().toString(), title, uri.toString())
        save(all() + entry)
        return entry
    }

    fun update(entry: GameEntry) = save(all().map { if (it.id == entry.id) entry else it })

    fun addFolder(title: String, folderUri: Uri, executableRelativePath: String): GameEntry {
        val entry = GameEntry(UUID.randomUUID().toString(), title, folderUri.toString(),
            gameFolderUri = folderUri.toString(), executableRelativePath = executableRelativePath)
        save(all() + entry)
        return entry
    }
    fun remove(id: String) = save(all().filterNot { it.id == id })

    private fun save(games: List<GameEntry>) {
        val array = JSONArray()
        games.forEach { g ->
            array.put(JSONObject().apply {
                put("id", g.id); put("title", g.title); put("documentUri", g.documentUri)
                put("box64Preset", g.box64Preset); put("graphicsDriver", g.graphicsDriver)
                put("resolution", g.resolution); put("forceFullscreen", g.forceFullscreen)
                put("gameFolderUri", g.gameFolderUri); put("executableRelativePath", g.executableRelativePath)
                put("profileName", g.profileName); put("memoryProfile", g.memoryProfile)
                put("fpsLimit", g.fpsLimit); put("inputProfile", g.inputProfile)
            })
        }
        prefs.edit().putString("games", array.toString()).apply()
    }
}
