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
        fileSize: Long
    ) {
        val existing = dao.findByMd5(contentMd5)
        if (existing != null) {
            dao.updateTimestamp(contentMd5, uri, System.currentTimeMillis())
        } else {
            dao.insert(
                HistoryEntity(
                    uri = uri,
                    fileName = fileName,
                    contentMd5 = contentMd5,
                    localCachePath = localCachePath,
                    fileSize = fileSize,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun findByMd5(contentMd5: String): HistoryEntity? {
        return dao.findByMd5(contentMd5)
    }

    suspend fun deleteRecord(entity: HistoryEntity) {
        dao.delete(entity)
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
