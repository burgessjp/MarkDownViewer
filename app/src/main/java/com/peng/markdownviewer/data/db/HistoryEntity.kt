package com.peng.markdownviewer.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history",
    indices = [Index(value = ["contentMd5"], unique = true)]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val fileName: String,
    val contentMd5: String,
    val localCachePath: String? = null,
    val fileSize: Long = 0,
    val timestamp: Long,
    val isFavorited: Boolean = false
)
