package com.peng.markdownviewer.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.BufferedReader
import java.io.InputStreamReader

data class MarkdownFile(
    val fileName: String,
    val content: String
)

class FileRepository(private val context: Context) {

    fun readMarkdownFile(uri: Uri): Result<MarkdownFile> {
        return try {
            val fileName = getFileName(uri)
            val content = readContent(uri)
            Result.success(MarkdownFile(fileName, content))
        } catch (e: Exception) {
            Result.failure(e)
        }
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
