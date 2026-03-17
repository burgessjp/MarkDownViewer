package com.peng.markdownviewer.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.HorizontalScrollView
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ShareRepository(private val context: Context) {

    companion object {
        private const val MAX_HEIGHT = 100000
        private const val CANVAS_MAX_HEIGHT = 16384
        private const val CACHE_DIR_NAME = "share_images"
        private const val SHARE_FILES_DIR_NAME = "share_files"
    }

    /**
     * Capture an already-rendered View to a Bitmap.
     * The view must have been measured and laid out (i.e., on-screen).
     * Must be called from main thread.
     */
    fun captureBitmap(view: View, backgroundColor: Int): Result<Bitmap> {
        return try {
            if (view is RecyclerView) {
                captureRecyclerView(view, backgroundColor)
            } else {
                captureSimpleView(view, backgroundColor)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun captureSimpleView(view: View, backgroundColor: Int): Result<Bitmap> {
        val width = view.width
        val height = view.height

        if (width <= 0 || height <= 0) {
            return Result.failure(IllegalStateException("视图尚未渲染"))
        }
        if (height > MAX_HEIGHT) {
            return Result.failure(IllegalStateException("文档过长，无法生成图片"))
        }

        val bitmap = if (height <= CANVAS_MAX_HEIGHT) {
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            canvas.drawColor(backgroundColor)
            view.draw(canvas)
            bmp
        } else {
            renderChunked(view, width, height, backgroundColor)
        }

        return Result.success(bitmap)
    }

    private fun captureRecyclerView(
        recyclerView: RecyclerView,
        backgroundColor: Int
    ): Result<Bitmap> {
        val adapter = recyclerView.adapter ?: return Result.failure(
            IllegalStateException("RecyclerView 没有 adapter")
        )
        val width = recyclerView.width
        if (width <= 0) {
            return Result.failure(IllegalStateException("视图尚未渲染"))
        }

        // Save current scroll position
        val layoutManager = recyclerView.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
        val savedPosition = layoutManager?.findFirstVisibleItemPosition() ?: 0
        val savedOffset = layoutManager?.findViewByPosition(savedPosition)?.top ?: 0

        // Measure RecyclerView with unspecified height to get full content height
        val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        recyclerView.measure(widthSpec, heightSpec)
        val fullHeight = recyclerView.measuredHeight

        if (fullHeight <= 0) {
            return Result.failure(IllegalStateException("视图尚未渲染"))
        }
        if (fullHeight > MAX_HEIGHT) {
            return Result.failure(IllegalStateException("文档过长，无法生成图片"))
        }

        // Layout with full height to force all items to be created
        recyclerView.layout(recyclerView.left, recyclerView.top,
            recyclerView.left + width, recyclerView.top + fullHeight)

        // Expand all HorizontalScrollViews to full content width for capture
        expandHorizontalScrollViews(recyclerView)

        val bitmap = if (fullHeight <= CANVAS_MAX_HEIGHT) {
            val bmp = Bitmap.createBitmap(width, fullHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            canvas.drawColor(backgroundColor)
            recyclerView.draw(canvas)
            bmp
        } else {
            renderChunked(recyclerView, width, fullHeight, backgroundColor)
        }

        // Restore: trigger re-layout to normal size
        recyclerView.requestLayout()
        recyclerView.post {
            layoutManager?.scrollToPositionWithOffset(savedPosition, savedOffset)
        }

        return Result.success(bitmap)
    }

    private fun expandHorizontalScrollViews(viewGroup: android.view.ViewGroup) {
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            if (child is HorizontalScrollView) {
                val scrollChild = child.getChildAt(0) ?: continue
                // Measure child at full (unconstrained) width
                val childWidthSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                val childHeightSpec = View.MeasureSpec.makeMeasureSpec(
                    scrollChild.height, View.MeasureSpec.EXACTLY
                )
                scrollChild.measure(childWidthSpec, childHeightSpec)
                val fullWidth = scrollChild.measuredWidth
                // Layout child at full width
                scrollChild.layout(0, 0, fullWidth, scrollChild.measuredHeight)
                // Also expand HorizontalScrollView itself to prevent clipping during draw
                child.layout(child.left, child.top, child.left + fullWidth, child.bottom)
            } else if (child is android.view.ViewGroup) {
                expandHorizontalScrollViews(child)
            }
        }
    }

    private fun renderChunked(
        view: View,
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
            view.draw(chunkCanvas)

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

    suspend fun copyFileToCache(sourceUri: Uri, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val cacheDir = File(context.cacheDir, SHARE_FILES_DIR_NAME)
                if (cacheDir.exists()) {
                    cacheDir.listFiles()?.forEach { it.delete() }
                } else {
                    cacheDir.mkdirs()
                }

                val file = File(cacheDir, fileName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("无法读取文件"))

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
