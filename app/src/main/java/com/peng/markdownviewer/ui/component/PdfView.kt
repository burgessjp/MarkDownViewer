package com.peng.markdownviewer.ui.component

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.collection.LruCache
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_ZOOM = 5f

@Composable
fun PdfView(
    uri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val scope = rememberCoroutineScope()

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

    val listState = rememberLazyListState()
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    // --- 缩放/平移：捏合 + 双击（1x ↔ 2.5x 动画）---
    val scale = remember { Animatable(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    fun coerceOffset(o: Offset, s: Float): Offset {
        if (s <= 1f || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = containerSize.width * (s - 1f) / 2f
        val maxY = containerSize.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scope.launch {
            val newScale = (scale.value * zoomChange).coerceIn(1f, MAX_ZOOM)
            scale.snapTo(newScale)
            offset = coerceOffset(if (newScale == 1f) Offset.Zero else offset + panChange, newScale)
        }
    }

    // --- 页码指示：滚动时显示，静止 2s 后淡出 ---
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
    var pillVisible by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            pillVisible = true
        } else {
            delay(2000)
            pillVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .onSizeChanged { containerSize = it }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            scope.launch {
                                if (scale.value > 1f) {
                                    scale.animateTo(1f, tween(250))
                                    offset = Offset.Zero
                                } else {
                                    val target = DOUBLE_TAP_ZOOM
                                    // 以双击点为中心放大
                                    val center = Offset(
                                        containerSize.width / 2f,
                                        containerSize.height / 2f
                                    )
                                    val targetOffset = (center - tap) * (target - 1f)
                                    offset = coerceOffset(targetOffset, target)
                                    scale.animateTo(target, tween(250))
                                }
                            }
                        }
                    )
                }
                .transformable(state = transformState)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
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

        // 页码 pill：点击弹出跳页
        if (pillVisible || showJumpDialog) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clickable { showJumpDialog = true },
            ) {
                Text(
                    text = "$currentPage / ${state.pageCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }

    if (showJumpDialog) {
        var target by remember { mutableFloatStateOf(currentPage.toFloat()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("跳转到页面") },
            text = {
                Column {
                    Text(
                        text = "第 ${target.roundToInt()} 页 / 共 ${state.pageCount} 页",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (state.pageCount > 1) {
                        Slider(
                            value = target,
                            onValueChange = { target = it },
                            valueRange = 1f..state.pageCount.toFloat(),
                            steps = state.pageCount - 2,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showJumpDialog = false
                    scope.launch {
                        listState.scrollToItem(target.roundToInt() - 1)
                    }
                }) { Text("跳转") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("取消") }
            },
        )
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
            bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow))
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
