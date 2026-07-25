package com.peng.markdownviewer.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.HistoryDao
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class HistoryRepository(
    private val dao: HistoryDao,
    private val appContext: Context
) {

    constructor(context: Context) : this(
        AppDatabase.getInstance(context.applicationContext).historyDao(),
        context.applicationContext
    )

    val historyRecords: Flow<List<HistoryEntity>> = dao.getAll()

    suspend fun addOrUpdateRecord(
        uri: String,
        fileName: String,
        contentMd5: String,
        localCachePath: String?,
        fileSize: Long,
        content: String? = null
    ) {
        val existing = dao.findByMd5(contentMd5)
        if (existing != null) {
            dao.updateTimestamp(contentMd5, uri, System.currentTimeMillis())
            if (content != null) {
                dao.updatePreview(existing.id, makePreview(content))
                dao.upsertFts(existing.id, fileName, content)
            }
        } else {
            val id = dao.insert(
                HistoryEntity(
                    uri = uri,
                    fileName = fileName,
                    contentMd5 = contentMd5,
                    localCachePath = localCachePath,
                    fileSize = fileSize,
                    timestamp = System.currentTimeMillis(),
                    preview = content?.let { makePreview(it) } ?: ""
                )
            )
            if (content != null && id > 0) {
                dao.upsertFts(id, fileName, content)
            }
        }
    }

    suspend fun updateReadingProgress(id: Long, position: Int, length: Int) {
        dao.updateReadingProgress(id, position, length)
    }

    /** 列表摘要：前若干非空行去 Markdown 标记后拼接。 */
    private fun makePreview(content: String): String {
        return content.lineSequence()
            .map { it.trim().trimStart('#', '>', '-', '*', '+').trim() }
            .filter { it.isNotEmpty() && !it.startsWith("```") }
            .take(4)
            .joinToString(" ")
            .take(300)
    }

    suspend fun findByMd5(contentMd5: String): HistoryEntity? {
        return dao.findByMd5(contentMd5)
    }

    suspend fun deleteRecord(entity: HistoryEntity) {
        dao.delete(entity)
        dao.deleteFts(entity.id)
        entity.localCachePath?.let { path ->
            withContext(Dispatchers.IO) {
                File(path).delete()
            }
        }
        releasePermission(entity.uri)
    }

    suspend fun deleteByUri(uri: String) {
        val entity = dao.findByUri(uri)
        dao.deleteByUri(uri)
        entity?.let { dao.deleteFts(it.id) }
        entity?.localCachePath?.let { path ->
            withContext(Dispatchers.IO) {
                File(path).delete()
            }
        }
        releasePermission(uri)
    }

    suspend fun deleteAll() {
        val records = dao.getAllOnce()
        dao.deleteAll()
        dao.deleteAllFts()

        withContext(Dispatchers.IO) {
            val cacheDir = File(appContext.filesDir, "history_cache")
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        }

        records.forEach { releasePermission(it.uri) }
    }

    private fun releasePermission(uriString: String) {
        try {
            appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString), Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) { }
    }
}
