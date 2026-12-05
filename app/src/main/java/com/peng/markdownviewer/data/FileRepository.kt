package com.peng.markdownviewer.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID

enum class FileType {
    MARKDOWN, PDF, PLAIN_TEXT
}

data class MarkdownFile(
    val fileName: String,
    val content: String
)

data class ReadResult(
    val content: String,
    val md5: String,
    val fileSize: Long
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
            val readResult = readContent(uri)
            Result.success(MarkdownFile(fileName, readResult.content))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readContent(uri: Uri): ReadResult {
        val digest = MessageDigest.getInstance("MD5")

        val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            DigestInputStream(inputStream, digest).use { dis ->
                BufferedReader(InputStreamReader(dis, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        } ?: throw IllegalStateException("无法打开文件")

        val md5 = digest.digest().joinToString("") { "%02x".format(it) }
        return ReadResult(content, md5, content.toByteArray(Charsets.UTF_8).size.toLong())
    }

    fun computeMd5(uri: Uri): Pair<String, Long> {
        val digest = MessageDigest.getInstance("MD5")
        var size = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            DigestInputStream(input, digest).use { dis ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (dis.read(buffer).also { bytesRead = it } != -1) {
                    size += bytesRead
                }
            }
        } ?: throw IllegalStateException("无法打开文件")
        val md5 = digest.digest().joinToString("") { "%02x".format(it) }
        return Pair(md5, size)
    }

    fun isPdf(uri: Uri): Boolean {
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType == "application/pdf") return true
        val fileName = getFileName(uri)
        return fileName.lowercase().endsWith(".pdf")
    }

    fun getFileDisplayName(uri: Uri): String = getFileName(uri)

    /** 轻量查询文件元数据指纹（lastModified to size），用于检测外部修改。 */
    fun getFileFingerprint(uri: Uri): Pair<Long, Long>? {
        return try {
            if (uri.scheme == "file") {
                val file = uri.path?.let { File(it) } ?: return null
                if (!file.exists()) return null
                file.lastModified() to file.length()
            } else if (uri.scheme == "content") {
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                        OpenableColumns.SIZE,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        val mod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else -1L
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else -1L
                        if (mod >= 0L || size >= 0L) mod to size else null
                    } else null
                }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun copyToLocal(uri: Uri, fileName: String): Uri {
        val cacheDir = File(context.filesDir, "history_cache")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val localFile = findAvailableFile(cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            localFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("无法打开文件")

        return localFile.toUri()
    }

    private fun findAvailableFile(dir: File, fileName: String): File {
        val base = fileName.substringBeforeLast(".", fileName)
        val ext = if (fileName.contains(".")) ".${fileName.substringAfterLast(".")}" else ""

        val candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate

        for (i in 1..1000) {
            val numbered = File(dir, "${base}_$i$ext")
            if (!numbered.exists()) return numbered
        }

        return File(dir, "${UUID.randomUUID()}$ext")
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
