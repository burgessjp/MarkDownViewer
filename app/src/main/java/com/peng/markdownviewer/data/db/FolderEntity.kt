package com.peng.markdownviewer.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/** 用户通过 SAF 挂载的文件夹。 */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeUri: String,
    val displayName: String,
    val addedAt: Long,
)

/** 挂载文件夹内索引到的 Markdown/TXT 文件。 */
@Entity(
    tableName = "library_files",
    indices = [Index(value = ["docUri"], unique = true)]
)
data class LibraryFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val docUri: String,
    val displayName: String,
    val relativePath: String,
    val lastModified: Long,
    val size: Long,
    val preview: String = "",
)

/** 文件夹库全文内容索引（FTS4 存储，Kotlin 侧子串匹配，兼容中文）。 */
@Fts4
@Entity(tableName = "library_fts")
data class LibraryFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowId: Long,
    val fileName: String,
    val content: String,
)
