package com.peng.markdownviewer.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, name ASC")
    fun getAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Query("UPDATE tags SET name = :name, color = :color WHERE id = :id")
    suspend fun update(id: Long, name: String, color: Int)

    @Query("DELETE FROM tags WHERE id = :id AND isPreset = 0")
    suspend fun deleteIfNotPreset(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: DocumentTagCrossRef)

    @Query("DELETE FROM document_tag_cross_ref WHERE documentId = :documentId AND tagId = :tagId")
    suspend fun deleteCrossRef(documentId: Long, tagId: Long)

    @Query("SELECT t.* FROM tags t INNER JOIN document_tag_cross_ref ref ON t.id = ref.tagId WHERE ref.documentId = :documentId ORDER BY t.sortOrder ASC")
    suspend fun getTagsForDocument(documentId: Long): List<TagEntity>

    @Query("SELECT t.* FROM tags t INNER JOIN document_tag_cross_ref ref ON t.id = ref.tagId WHERE ref.documentId = :documentId ORDER BY t.sortOrder ASC")
    fun getTagsForDocumentFlow(documentId: Long): Flow<List<TagEntity>>
}
