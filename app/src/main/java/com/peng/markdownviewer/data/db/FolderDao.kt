package com.peng.markdownviewer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY addedAt ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY addedAt ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    // --- library_files ---

    @Query("SELECT * FROM library_files WHERE folderId = :folderId")
    suspend fun getFilesForFolder(folderId: Long): List<LibraryFileEntity>

    @Query("SELECT * FROM library_files ORDER BY displayName ASC")
    fun getAllFiles(): Flow<List<LibraryFileEntity>>

    @Query("SELECT * FROM library_files")
    suspend fun getAllFilesOnce(): List<LibraryFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFile(file: LibraryFileEntity): Long

    @Query("DELETE FROM library_files WHERE folderId = :folderId AND docUri NOT IN (:keepUris)")
    suspend fun deleteFilesNotIn(folderId: Long, keepUris: List<String>)

    @Query("DELETE FROM library_files WHERE folderId = :folderId")
    suspend fun deleteFilesForFolder(folderId: Long)

    // --- library_fts ---

    @Query("INSERT OR REPLACE INTO library_fts(rowid, fileName, content) VALUES (:fileId, :fileName, :content)")
    suspend fun upsertFts(fileId: Long, fileName: String, content: String)

    @Query("DELETE FROM library_fts WHERE rowid = :fileId")
    suspend fun deleteFts(fileId: Long)

    @Query("DELETE FROM library_fts WHERE rowid IN (SELECT id FROM library_files WHERE folderId = :folderId)")
    suspend fun deleteFtsForFolder(folderId: Long)

    /** 全部文件夹库索引内容，供 Kotlin 侧子串搜索（兼容中文）。 */
    @Query("SELECT rowid, fileName, content FROM library_fts")
    suspend fun getAllFtsContent(): List<HistoryFtsContent>
}
