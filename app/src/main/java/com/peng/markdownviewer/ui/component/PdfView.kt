package com.peng.markdownviewer.ui.component

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.collection.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfView(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val backgroundColor = MaterialTheme.colorScheme.background

    val pdfState = remember { mutableStateOf<PdfState?>(null) }

    DisposableEffect(uri) {
        val fd = context.contentResolver.openFileDescriptor(uri, "r")
        if (fd != null) {
            val renderer = PdfRenderer(fd)
            val pageAspectRatios = FloatArray(renderer.pageCount)
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                pageAspectRatios[i] = page.width.toFloat() / page.height.toFloat()
                page.close()
            }
            pdfState.value = PdfState(fd, renderer, pageAspectRatios)
        }

        onDispose {
            pdfState.value?.close()
            pdfState.value = null
        }
    }

    val state = pdfState.value ?: return

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale == 1f) Offset.Zero else offset + panChange
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .transformable(state = transformState)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(state.pageCount) { index ->
                PdfPage(
                    pdfState = state,
                    pageIndex = index,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(state.pageAspectRatios[index])
                )
                if (index < state.pageCount - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PdfPage(
    pdfState: PdfState,
    pageIndex: Int,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(pageIndex) { mutableStateOf(pdfState.getCached(pageIndex)) }

    LaunchedEffect(pageIndex) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                pdfState.renderPage(pageIndex)
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Page ${pageIndex + 1}",
            modifier = modifier,
            contentScale = ContentScale.FillWidth
        )
    } else {
        Box(modifier = modifier.background(Color.White))
    }
}

private class PdfState(
    private val fd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val pageAspectRatios: FloatArray
) {
    val pageCount: Int = renderer.pageCount

    private val cache = object : LruCache<Int, Bitmap>(10) {
        override fun entryRemoved(
            evicted: Boolean,
            key: Int,
            oldValue: Bitmap,
            newValue: Bitmap?
        ) {
            if (evicted) oldValue.recycle()
        }
    }

    fun getCached(index: Int): Bitmap? = cache[index]

    @Synchronized
    fun renderPage(index: Int): Bitmap? {
        cache[index]?.let { return it }
        return try {
            val page = renderer.openPage(index)
            val scale = 2
            val bitmap = Bitmap.createBitmap(
                page.width * scale,
                page.height * scale,
                Bitmap.Config.ARGB_8888
            )
            bitmap.eraseColor(android.graphics.Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            cache.put(index, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun close() {
        cache.evictAll()
        renderer.close()
        fd.close()
    }
}
