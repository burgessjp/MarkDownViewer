package com.peng.markdownviewer.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import com.peng.markdownviewer.markdown.MarkwonProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ShareRepository(private val context: Context) {

    companion object {
        private const val MAX_HEIGHT = 30000
        private const val CANVAS_MAX_HEIGHT = 16384
        private const val CACHE_DIR_NAME = "share_images"
    }

    /**
     * Render markdown content to a Bitmap.
     * Must be called from main thread (Markwon/View operations).
     */
    fun renderToBitmap(markdown: String, isDark: Boolean, width: Int): Result<Bitmap> {
        return try {
            val markwonProvider = MarkwonProvider(context)
            val markwon = markwonProvider.get(isDark)

            val textView = TextView(context).apply {
                typeface = Typeface.SERIF
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                val padding = (16 * context.resources.displayMetrics.density).toInt()
                setPadding(padding, padding, padding, padding)

                if (isDark) {
                    setTextColor(Color.parseColor("#E0E0E0"))
                } else {
                    setTextColor(Color.parseColor("#1A1A1A"))
                }
                setLinkTextColor(Color.parseColor("#2AABEE"))
            }

            markwon.setMarkdown(textView, markdown)

            val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            textView.measure(widthSpec, heightSpec)

            val measuredHeight = textView.measuredHeight
            if (measuredHeight > MAX_HEIGHT) {
                return Result.failure(IllegalStateException("文档过长，无法生成图片"))
            }

            textView.layout(0, 0, width, measuredHeight)

            val backgroundColor = if (isDark) Color.parseColor("#1A1A1A") else Color.WHITE

            val bitmap = if (measuredHeight <= CANVAS_MAX_HEIGHT) {
                renderSingle(textView, width, measuredHeight, backgroundColor)
            } else {
                renderChunked(textView, width, measuredHeight, backgroundColor)
            }

            Result.success(bitmap)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderSingle(
        textView: TextView,
        width: Int,
        height: Int,
        backgroundColor: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)
        textView.draw(canvas)
        return bitmap
    }

    /**
     * Chunked rendering: render each chunk to a temporary bitmap, then copy
     * pixels into the final bitmap via getPixels/setPixels.
     * This avoids creating a Canvas for the final tall bitmap (which would
     * exceed the Canvas size limit on most devices).
     */
    private fun renderChunked(
        textView: TextView,
        width: Int,
        totalHeight: Int,
        backgroundColor: Int
    ): Bitmap {
        val finalBitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.RGB_565)

        var yOffset = 0
        while (yOffset < totalHeight) {
            val chunkHeight = minOf(CANVAS_MAX_HEIGHT, totalHeight - yOffset)
            val chunk = Bitmap.createBitmap(width, chunkHeight, Bitmap.Config.RGB_565)
            val chunkCanvas = Canvas(chunk)
            chunkCanvas.drawColor(backgroundColor)
            chunkCanvas.translate(0f, -yOffset.toFloat())
            textView.draw(chunkCanvas)

            val pixels = IntArray(width * chunkHeight)
            chunk.getPixels(pixels, 0, width, 0, 0, width, chunkHeight)
            finalBitmap.setPixels(pixels, 0, width, 0, yOffset, width, chunkHeight)
            chunk.recycle()

            yOffset += chunkHeight
        }

        return finalBitmap
    }

    suspend fun saveBitmapToGallery(bitmap: Bitmap, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val displayName = fileName.substringBeforeLast('.') + "_${System.currentTimeMillis()}.png"

                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                ) ?: return@withContext Result.failure(IllegalStateException("无法创建图片文件"))

                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: return@withContext Result.failure(IllegalStateException("无法写入图片"))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, contentValues, null, null)
                }

                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveBitmapToCache(bitmap: Bitmap, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val cacheDir = File(context.cacheDir, CACHE_DIR_NAME)
                if (cacheDir.exists()) {
                    cacheDir.listFiles()?.forEach { it.delete() }
                } else {
                    cacheDir.mkdirs()
                }

                val displayName = fileName.substringBeforeLast('.') + ".png"
                val file = File(cacheDir, displayName)
                file.outputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }

                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
