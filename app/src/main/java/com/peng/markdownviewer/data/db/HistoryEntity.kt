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
    val isFavorited: Boolean = false,
    /** 阅读进度：离开时的滚动像素位置（0 = 未读/从头开始） */
    val scrollPosition: Int = 0,
    /** 阅读进度：离开时滚动容器的最大滚动值，用于按比例恢复位置 */
    val contentLength: Int = 0,
    /** 列表摘要：正文前若干非空行拼接，约 300 字 */
    val preview: String = ""
)
