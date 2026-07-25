package com.peng.markdownviewer.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history")
    suspend fun getAllOnce(): List<HistoryEntity>

    @Query("SELECT * FROM history WHERE contentMd5 = :md5 LIMIT 1")
    suspend fun findByMd5(md5: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: HistoryEntity): Long

    @Query("UPDATE history SET timestamp = :timestamp, uri = :uri WHERE contentMd5 = :md5")
    suspend fun updateTimestamp(md5: String, uri: String, timestamp: Long)

    @Delete
    suspend fun delete(entity: HistoryEntity)

    @Query("SELECT * FROM history WHERE uri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): HistoryEntity?

    @Query("DELETE FROM history WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM history")
    suspend fun deleteAll()

    @Query("UPDATE history SET isFavorited = NOT isFavorited WHERE id = :id")
    suspend fun toggleFavorite(id: Long)

    @Query("UPDATE history SET isFavorited = :favorited WHERE id = :id")
    suspend fun setFavorite(id: Long, favorited: Boolean)

    @Query("SELECT * FROM history WHERE isFavorited = 1 ORDER BY timestamp DESC")
    fun getFavorites(): Flow<List<HistoryEntity>>

    /** 最近一本有阅读进度的文档，用于「继续阅读」卡片。 */
    @Query("SELECT * FROM history WHERE scrollPosition > 0 AND contentLength > 0 ORDER BY timestamp DESC LIMIT 1")
    fun getLastReading(): Flow<HistoryEntity?>

    @Query("UPDATE history SET scrollPosition = :position, contentLength = :length WHERE id = :id")
    suspend fun updateReadingProgress(id: Long, position: Int, length: Int)

    @Query("UPDATE history SET preview = :preview WHERE id = :id")
    suspend fun updatePreview(id: Long, preview: String)

    // --- FTS index maintenance ---

    @Query("INSERT OR REPLACE INTO history_fts(rowid, fileName, content) VALUES (:docId, :fileName, :content)")
    suspend fun upsertFts(docId: Long, fileName: String, content: String)

    @Query("DELETE FROM history_fts WHERE rowid = :docId")
    suspend fun deleteFts(docId: Long)

    @Query("DELETE FROM history_fts")
    suspend fun deleteAllFts()

    /** 全部索引内容，供 Kotlin 侧子串搜索（兼容中文）。 */
    @Query("SELECT rowid, fileName, content FROM history_fts")
    suspend fun getAllFtsContent(): List<HistoryFtsContent>
}
