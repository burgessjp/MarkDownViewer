package com.peng.markdownviewer.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/**
 * 全文内容索引表（FTS4，独立维护）：打开 MD/TXT 文档时写入正文，
 * 删除文档时同步清除。rowid 与 history.id 一一对应。
 *
 * 注：FTS 默认分词器对中文按整段成词，MATCH 对中文子串无效，
 * 因此搜索不走 MATCH，而是读出后在 Kotlin 侧做不区分大小写的子串匹配。
 */
@Fts4
@Entity(tableName = "history_fts")
data class HistoryFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowId: Long,
    val fileName: String,
    val content: String,
)

/** FTS 表内容投影，用于 Kotlin 侧搜索。 */
data class HistoryFtsContent(
    @ColumnInfo(name = "rowid") val docId: Long,
    val fileName: String,
    val content: String,
)
