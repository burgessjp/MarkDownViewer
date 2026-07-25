package com.peng.markdownviewer.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.FolderDao
import com.peng.markdownviewer.data.db.FolderEntity
import com.peng.markdownviewer.data.db.LibraryFileEntity
import kotlinx.coroutines.flow.Flow

/**
 * 文件夹库：SAF 挂载文件夹的扫描与索引。
 * 差量策略：mtime+size 判断变更；>1MB 的文件只索引文件名；
 * 根目录不可达（权限被撤销等）时放弃本次扫描，避免误清索引。
 */
class FolderRepository(
    private val context: Context,
    private val dao: FolderDao,
) {

    constructor(context: Context) : this(
        context.applicationContext,
        AppDatabase.getInstance(context.applicationContext).folderDao(),
    )

    val folders: Flow<List<FolderEntity>> = dao.getAllFolders()
    val allFiles: Flow<List<LibraryFileEntity>> = dao.getAllFiles()

    /** 全部文件夹库索引内容（Kotlin 侧子串搜索用）。 */
    suspend fun getAllFtsContent() = dao.getAllFtsContent()

    companion object {
        private val INDEXABLE_EXTENSIONS = setOf("md", "markdown", "mdown", "mkd", "txt")
        private const val MAX_INDEX_BYTES = 1_000_000L
        private const val MIN_SCAN_INTERVAL_MS = 10_000L
    }

    @Volatile
    private var lastScanAt = 0L

    /** 挂载文件夹：持久化读权限 + 记录 + 首次扫描。 */
    suspend fun mountFolder(treeUri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
        val displayName = resolveDisplayName(treeUri)
        val id = dao.insertFolder(
            FolderEntity(
                treeUri = treeUri.toString(),
                displayName = displayName,
                addedAt = System.currentTimeMillis(),
            )
        )
        scanFolder(id)
    }

    /** 卸载文件夹：级联清理索引与记录，释放持久化权限。 */
    suspend fun unmountFolder(folderId: Long) {
        val folder = dao.getAllFoldersOnce().firstOrNull { it.id == folderId } ?: return
        dao.deleteFilesForFolder(folderId)
        dao.deleteFtsForFolder(folderId)
        dao.deleteFolder(folderId)
        try {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(folder.treeUri), Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) { }
    }

    /** 回到文档库时调用：超过最小间隔才重扫，避免每次进出都全量扫。 */
    suspend fun refreshIfStale() {
        val now = System.currentTimeMillis()
        if (now - lastScanAt < MIN_SCAN_INTERVAL_MS) return
        lastScanAt = now
        dao.getAllFoldersOnce().forEach { folder ->
            try {
                scanFolder(folder.id)
            } catch (_: Exception) { }
        }
    }

    private fun resolveDisplayName(treeUri: Uri): String {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        return docId.substringAfterLast('/').substringAfterLast(':').ifBlank { "文件夹" }
    }

    /** 差量扫描单个文件夹。 */
    suspend fun scanFolder(folderId: Long) {
        val folder = dao.getAllFoldersOnce().firstOrNull { it.id == folderId } ?: return
        val treeUri = Uri.parse(folder.treeUri)

        val scanned = mutableListOf<ScannedFile>()
        val rootReachable = scanTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
            "",
            scanned,
        )
        if (!rootReachable) return

        val existing = dao.getFilesForFolder(folderId).associateBy { it.docUri }
        val keepUris = scanned.map { it.docUri.toString() }

        for (file in scanned) {
            val key = file.docUri.toString()
            val old = existing[key]
            if (old != null && old.lastModified == file.lastModified && old.size == file.size) {
                continue // 未变更
            }

            val content = if (file.size in 1..MAX_INDEX_BYTES) readText(file.docUri) else null
            val newId = dao.upsertFile(
                LibraryFileEntity(
                    id = old?.id ?: 0,
                    folderId = folderId,
                    docUri = key,
                    displayName = file.displayName,
                    relativePath = file.relativePath,
                    lastModified = file.lastModified,
                    size = file.size,
                    preview = content?.let { makePreview(it) } ?: old?.preview ?: "",
                )
            )
            if (content != null) {
                dao.upsertFts(if (newId > 0) newId else old!!.id, file.displayName, content)
            } else if (old != null) {
                dao.deleteFts(old.id)
            }
        }

        // 已从文件夹消失的文件：清记录与索引
        val removed = existing.values.filter { it.docUri !in keepUris.toSet() }
        removed.forEach { dao.deleteFts(it.id) }
        if (keepUris.isEmpty()) {
            dao.deleteFilesForFolder(folderId)
        } else {
            dao.deleteFilesNotIn(folderId, keepUris)
        }
    }

    private data class ScannedFile(
        val docUri: Uri,
        val displayName: String,
        val relativePath: String,
        val lastModified: Long,
        val size: Long,
    )

    /** 递归遍历 SAF 树。返回 false 表示根目录不可达（调用方应放弃本次扫描）。 */
    private fun scanTree(
        treeUri: Uri,
        parentDocId: String,
        parentPath: String,
        out: MutableList<ScannedFile>,
    ): Boolean {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val cursor = context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            ),
            null, null, null,
        ) ?: return false

        cursor.use {
            while (it.moveToNext()) {
                val docId = it.getString(0) ?: continue
                val name = it.getString(1) ?: continue
                val mime = it.getString(2)
                val mtime = it.getLong(3)
                val size = it.getLong(4)
                val path = if (parentPath.isEmpty()) name else "$parentPath/$name"
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    scanTree(treeUri, docId, path, out)
                } else if (name.substringAfterLast('.', "").lowercase() in INDEXABLE_EXTENSIONS) {
                    out.add(
                        ScannedFile(
                            docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                            displayName = name,
                            relativePath = path,
                            lastModified = mtime,
                            size = size,
                        )
                    )
                }
            }
        }
        return true
    }

    private fun readText(uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }
    } catch (_: Exception) {
        null
    }
}
