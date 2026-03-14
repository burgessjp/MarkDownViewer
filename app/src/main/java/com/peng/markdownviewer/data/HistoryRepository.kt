package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class HistoryRecord(
    val uri: String,
    val fileName: String,
    val timestamp: Long
)

class HistoryRepository(private val context: Context) {

    companion object {
        private const val MAX_RECORDS = 20
        private val historyKey = stringPreferencesKey("history_records")
    }

    val historyRecords: Flow<List<HistoryRecord>> = context.dataStore.data.map { prefs ->
        val json = prefs[historyKey] ?: "[]"
        parseRecords(json)
    }

    suspend fun addRecord(fileName: String, uri: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            val records = parseRecords(json).toMutableList()

            // 移除已存在的相同 URI 记录
            records.removeAll { it.uri == uri }

            // 插入到顶部
            records.add(0, HistoryRecord(uri, fileName, System.currentTimeMillis()))

            // 保留最多 MAX_RECORDS 条
            val trimmed = records.take(MAX_RECORDS)

            prefs[historyKey] = serializeRecords(trimmed)
        }
    }

    suspend fun removeRecord(uri: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            val records = parseRecords(json).filterNot { it.uri == uri }
            prefs[historyKey] = serializeRecords(records)
        }
    }

    suspend fun clearAll(): List<String> {
        var uris = emptyList<String>()
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            uris = parseRecords(json).map { it.uri }
            prefs[historyKey] = "[]"
        }
        return uris
    }

    private fun parseRecords(json: String): List<HistoryRecord> {
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                HistoryRecord(
                    uri = obj.getString("uri"),
                    fileName = obj.getString("fileName"),
                    timestamp = obj.getLong("timestamp")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeRecords(records: List<HistoryRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().apply {
                put("uri", record.uri)
                put("fileName", record.fileName)
                put("timestamp", record.timestamp)
            })
        }
        return array.toString()
    }
}
