package com.a0768_1.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class HistoryItem(
    val id: String,
    val type: String, // "puzzle" or "crop"
    val title: String,
    val path: String?,
    val timestamp: Long,
    val extra: String? = null
)

class HistoryRepository(private val context: Context) {

    private val file: File
        get() = File(context.filesDir, "history.json")

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun loadAll(): List<HistoryItem> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                HistoryItem(
                    id = o.getString("id"),
                    type = o.getString("type"),
                    title = o.getString("title"),
                    path = o.optString("path", null),
                    timestamp = o.getLong("timestamp"),
                    extra = o.optString("extra", null)
                )
            }.sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun search(query: String): List<HistoryItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return loadAll()
        return loadAll().filter {
            it.title.lowercase().contains(q) ||
            it.type.lowercase().contains(q) ||
            (it.extra?.lowercase()?.contains(q) == true)
        }
    }

    fun add(type: String, title: String, path: String? = null, extra: String? = null) {
        val list = loadAll().toMutableList()
        list.add(
            0,
            HistoryItem(
                id = UUID.randomUUID().toString(),
                type = type,
                title = title,
                path = path,
                timestamp = System.currentTimeMillis(),
                extra = extra
            )
        )
        // keep last 200
        val trimmed = list.take(200)
        save(trimmed)
    }

    fun clear() {
        if (file.exists()) file.delete()
    }

    fun delete(id: String) {
        save(loadAll().filter { it.id != id })
    }

    private fun save(items: List<HistoryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("type", item.type)
                put("title", item.title)
                put("path", item.path ?: JSONObject.NULL)
                put("timestamp", item.timestamp)
                put("extra", item.extra ?: JSONObject.NULL)
            })
        }
        file.writeText(arr.toString())
    }

    fun formatTime(ts: Long): String = dateFormat.format(Date(ts))
}
