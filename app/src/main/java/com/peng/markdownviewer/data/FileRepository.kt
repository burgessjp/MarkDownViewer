package com.peng.markdownviewer.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

enum class FileType {
    MARKDOWN, PDF, PLAIN_TEXT
}

data class MarkdownFile(
    val fileName: String,
    val content: String
)

class FileRepository(private val context: Context) {

    fun getFileType(uri: Uri): FileType {
        val fileName = getFileName(uri).lowercase()
        val mimeType = context.contentResolver.getType(uri)

        return when {
            fileName.endsWith(".pdf") || mimeType == "application/pdf" -> FileType.PDF
            fileName.endsWith(".txt") || fileName.endsWith(".html") || fileName.endsWith(".htm") -> FileType.PLAIN_TEXT
            mimeType == "text/html" -> FileType.PLAIN_TEXT
            else -> FileType.MARKDOWN
        }
    }

    fun readMarkdownFile(uri: Uri): Result<MarkdownFile> {
        return try {
            val fileName = getFileName(uri)
            val content = readContent(uri)
            Result.success(MarkdownFile(fileName, content))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isPdf(uri: Uri): Boolean {
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType == "application/pdf") return true
        val fileName = getFileName(uri)
        return fileName.lowercase().endsWith(".pdf")
    }

    fun getFileDisplayName(uri: Uri): String = getFileName(uri)

    /**
     * 将 URI 指向的文件复制到 App 私有目录，返回本地文件 URI。
     * 用于不支持持久化权限的外部 URI（如微信分享）。
     */
    fun copyToLocal(uri: Uri, fileName: String): Uri {
        val cacheDir = File(context.filesDir, "history_cache")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        // 用时间戳避免文件名冲突
        val localFile = File(cacheDir, "${System.currentTimeMillis()}_$fileName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            localFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("无法打开文件")

        return localFile.toUri()
    }

    private fun readContent(uri: Uri): String {
        val contentResolver: ContentResolver = context.contentResolver
        return contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } ?: throw IllegalStateException("无法打开文件")
    }

    private fun getFileName(uri: Uri): String {
        var name = "untitled.md"

        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        name = cursor.getString(nameIndex)
                    }
                }
            }
        } else {
            name = uri.lastPathSegment ?: name
        }

        return name
    }
}
