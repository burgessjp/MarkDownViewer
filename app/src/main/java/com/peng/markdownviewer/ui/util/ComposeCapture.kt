package com.peng.markdownviewer.ui.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** 离屏渲染结果：位图 + 是否因高度上限被截断。 */
data class CaptureResult(
    val bitmap: Bitmap,
    val truncated: Boolean,
)

/** 等待 composition 产出内容的帧数上限（约 1s @60Hz）。 */
private const val MAX_WAIT_FRAMES = 60

/**
 * 将任意 Composable 离屏渲染为长图 Bitmap。
 *
 * ComposeView 的 composition 依赖 Recomposer 帧回调驱动，是异步的：
 * 首帧 preDraw 时内容往往尚未产出（测得高度为 0）。因此挂到 decorView 后，
 * 逐帧（Choreographer，不依赖界面重绘）手动测量，直到内容高度就绪再绘制。
 *
 * @param widthPx 输出图片宽度（通常取屏幕宽度）
 * @param maxHeightPx 高度上限，超出部分截断
 * @param backgroundColor 底色（跟随阅读背景，避免透明底）
 */
suspend fun captureComposable(
    activity: ComponentActivity,
    widthPx: Int,
    maxHeightPx: Int,
    backgroundColor: Int,
    content: @Composable () -> Unit,
): CaptureResult = withContext(Dispatchers.Main) {
    val decorView = activity.window.decorView as ViewGroup
    val composeView = ComposeView(activity).apply {
        visibility = View.INVISIBLE
        setContent { content() }
    }
    decorView.addView(
        composeView,
        ViewGroup.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
    )
    try {
        val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

        // 逐帧等待 composition 产出真实内容高度
        var fullHeight = 0
        repeat(MAX_WAIT_FRAMES) {
            if (fullHeight > 1) return@repeat
            awaitFrame()
            composeView.measure(widthSpec, heightSpec)
            fullHeight = composeView.measuredHeight
        }
        check(fullHeight > 1) { "离屏渲染失败：内容未产出" }

        val cappedHeight = fullHeight.coerceAtMost(maxHeightPx)
        composeView.layout(0, 0, widthPx, cappedHeight)

        val bitmap = Bitmap.createBitmap(widthPx, cappedHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)
        composeView.draw(canvas)

        CaptureResult(bitmap = bitmap, truncated = fullHeight > maxHeightPx)
    } finally {
        decorView.removeView(composeView)
        composeView.disposeComposition()
    }
}

/** 挂起直到下一个 vsync。Choreographer 帧回调不要求界面发生重绘。 */
private suspend fun awaitFrame() = suspendCancellableCoroutine<Long> { cont ->
    val callback = Choreographer.FrameCallback { frameTimeNanos ->
        if (cont.isActive) cont.resume(frameTimeNanos)
    }
    Choreographer.getInstance().postFrameCallback(callback)
    cont.invokeOnCancellation {
        Choreographer.getInstance().removeFrameCallback(callback)
    }
}
