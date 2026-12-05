package com.peng.markdownviewer.ui.component

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Stable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.viewinterop.AndroidView
import com.peng.markdownviewer.data.HtmlRenderRepository
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.lang.ref.WeakReference

/**
 * HTML 渲染模式的 UI 侧控制器（tasks 3.2 / 4.x）。
 * 持有 WebView 引用与运行时状态（搜索/进度），命令经 evaluateJavascript 下发，
 * 事件经 Native 桥上行。所有方法线程安全（内部调度到主线程）。
 */
@Stable
class HtmlViewerController {

    internal var webView: WebView? = null
    internal var imageUris: List<Uri> = emptyList()

    var matchCount by mutableIntStateOf(0)
        private set
    var currentMatch by mutableIntStateOf(-1)
        private set
    /** 当前阅读位置比例（0..1），驱动顶部进度细线。 */
    var scrollFraction by mutableFloatStateOf(0f)
        private set
    /** 当前视口顶部对应的标题序号（用于目录高亮同步）。 */
    var activeHeadingIndex by mutableIntStateOf(-1)
        private set
    /** 滚动方向驱动的沉浸状态（向下滚动且离开顶部时为 true）。 */
    var chromeHidden by mutableStateOf(false)
        private set

    /** 图片点击（已解析为真实 URI 或原始 http/data 地址）。 */
    internal var onImageClick: (String) -> Unit = {}
    /** 文内锚点或相对路径 `.md` 链接点击。 */
    internal var onInternalLink: (String) -> Unit = {}
    /** 滚动进度上报（px / 最大 px），由 ViewerScreen 防抖保存。 */
    internal var onScrollChange: (position: Int, maxValue: Int) -> Unit = { _, _ -> }
    /** 代码块一键复制回调。 */
    internal var onCopyText: (String) -> Unit = {}

    internal fun attach(webView: WebView, imageUris: List<Uri>) {
        this.webView = webView
        this.imageUris = imageUris
        matchCount = 0
        currentMatch = -1
        scrollFraction = 0f
        activeHeadingIndex = -1
        chromeHidden = false
    }

    internal fun detach() {
        webView = null
        imageUris = emptyList()
        matchCount = 0
        currentMatch = -1
        scrollFraction = 0f
        activeHeadingIndex = -1
        chromeHidden = false
    }

    internal fun resetForReload() {
        matchCount = 0
        currentMatch = -1
        scrollFraction = 0f
        activeHeadingIndex = -1
        chromeHidden = false
    }

    // --- 命令（Kotlin → JS）---

    fun search(query: String) = js("window.MvViewer && MvViewer.doSearch(${JSONObject.quote(query)})")

    fun clearSearch() = js("window.MvViewer && MvViewer.clearSearch()")

    fun gotoMatch(index: Int) = js("window.MvViewer && MvViewer.gotoMark($index)")

    fun gotoHeading(index: Int) = js("window.MvViewer && MvViewer.gotoHeading($index)")

    /** 主题/排版 CSS 变量热更新（design D7），不触发 reload。 */
    fun applyTheme(varsJson: String) {
        js("window.MvViewer && MvViewer.setTheme($varsJson)")
    }

    private fun js(expr: String) {
        val wv = webView ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            wv.evaluateJavascript(expr, null)
        } else {
            wv.post { wv.evaluateJavascript(expr, null) }
        }
    }

    // --- 事件（JS → Kotlin，桥线程回调，经 post 回主线程）---

    internal fun dispatchSearchResult(count: Int, current: Int) {
        matchCount = count
        currentMatch = current
    }

    internal fun dispatchImageClick(virtualPath: String) {
        val real = resolveImage(virtualPath)
        onImageClick(real ?: virtualPath)
    }

    internal fun dispatchScroll(position: Int, maxValue: Int) {
        if (maxValue > 0) {
            scrollFraction = (position.toFloat() / maxValue).coerceIn(0f, 1f)
        }
        onScrollChange(position, maxValue)
    }

    internal fun dispatchActiveHeading(index: Int) {
        activeHeadingIndex = index
    }

    internal fun dispatchScrollDirection(scrollingDown: Boolean, scrollY: Int) {
        chromeHidden = scrollingDown && scrollY > 48
    }

    internal fun dispatchCopyText(text: String) {
        onCopyText(text)
    }

    private fun resolveImage(virtualPath: String): String? {
        if (!virtualPath.startsWith(HtmlRenderRepository.IMG_PATH_PREFIX)) return null
        val index = virtualPath.removePrefix(HtmlRenderRepository.IMG_PATH_PREFIX)
            .substringBefore('/')
            .toIntOrNull()
            ?: return null
        return imageUris.getOrNull(index)?.toString()
    }
}

/** JS 桥（addJavascriptInterface "Native"），回调发生在 WebView 的 JS 线程。 */
private class NativeBridge(private val controllerRef: WeakReference<HtmlViewerController>) {

    private fun post(block: (HtmlViewerController) -> Unit) {
        val controller = controllerRef.get() ?: return
        val webView = controller.webView
        val runnable = { block(controller) }
        if (webView != null) {
            webView.post(runnable)
        } else {
            android.os.Handler(Looper.getMainLooper()).post(runnable)
        }
    }

    @JavascriptInterface
    fun onSearchResult(count: Int, current: Int) = post { it.dispatchSearchResult(count, current) }

    @JavascriptInterface
    fun onScrollChange(position: Int, maxValue: Int) =
        post { it.dispatchScroll(position, maxValue) }

    @JavascriptInterface
    fun onImageClick(virtualPath: String) = post { it.dispatchImageClick(virtualPath) }

    @JavascriptInterface
    fun onActiveHeadingChange(index: Int) = post { it.dispatchActiveHeading(index) }

    @JavascriptInterface
    fun onScrollDirection(scrollingDown: Boolean, scrollY: Int) =
        post { it.dispatchScrollDirection(scrollingDown, scrollY) }

    @JavascriptInterface
    fun copyText(text: String) = post { it.dispatchCopyText(text) }

    @JavascriptInterface
    fun onBootError(message: String) = post {
        android.util.Log.e("MVJs", "viewer.js boot error: $message")
    }
}

private val MIME_BY_EXT = mapOf(
    "js" to "text/javascript", "css" to "text/css", "woff2" to "font/woff2",
    "png" to "image/png", "jpg" to "image/jpeg", "jpeg" to "image/jpeg",
    "gif" to "image/gif", "webp" to "image/webp", "bmp" to "image/bmp",
    "svg" to "image/svg+xml",
)

private fun mimeOf(path: String): String =
    MIME_BY_EXT[path.substringAfterLast('.', "").lowercase()] ?: "application/octet-stream"

private fun notFound(): WebResourceResponse = WebResourceResponse(
    "text/plain", "utf-8", 404, "Not Found",
    mapOf("Cache-Control" to "no-store"),
    ByteArrayInputStream("not found".toByteArray()),
)

/**
 * HTML 渲染模式的阅读面（tasks 3.1/3.3/3.4）。
 *
 * 安全基线（design D2/D4）：JS 开（KaTeX）但 allowFileAccess/allowContentAccess 全关，
 * 本地图片与 KaTeX 资产全部经 shouldInterceptRequest 从虚拟域（https://mdview.local/）
 * 提供；外链 http(s) 走 Custom Tabs，其余 scheme 及虚拟域主框架导航一律拦截。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlWebViewContent(
    html: String,
    imageUris: List<Uri>,
    controller: HtmlViewerController,
    backgroundColor: Int,
    onRenderCrash: () -> Unit,
) {
    val virtualBase = HtmlRenderRepository.VIRTUAL_HOST + "/"

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    domStorageEnabled = false
                    databaseEnabled = false
                    saveFormData = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mediaPlaybackRequiresUserGesture = true
                }
                addJavascriptInterface(NativeBridge(WeakReference(controller)), "Native")
                setBackgroundColor(backgroundColor)
                webViewClient = object : WebViewClient() {

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        val url = request.url
                        return when {
                            // 虚拟域只允许子资源（图片/资产），主框架导航一律拦截并转交文内/相对链接处理
                            url.host == "mdview.local" -> {
                                if (request.isForMainFrame) {
                                    val path = url.path.orEmpty().trimStart('/')
                                    val fragment = url.fragment.orEmpty()
                                    val target = when {
                                        path.isNotEmpty() -> path
                                        fragment.isNotEmpty() -> "#$fragment"
                                        else -> ""
                                    }
                                    if (target.isNotEmpty()) {
                                        view.post { controller.onInternalLink(target) }
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            url.scheme == "http" || url.scheme == "https" -> {
                                try {
                                    CustomTabsIntent.Builder().setShowTitle(true).build()
                                        .launchUrl(context, url)
                                } catch (_: ActivityNotFoundException) {
                                    // 无浏览器可用则留在原地
                                }
                                true
                            }
                            else -> true
                        }
                    }

                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? {
                        if (request.url.host != "mdview.local") return null
                        val path = request.url.path ?: return null
                        return when {
                            path.startsWith(HtmlRenderRepository.IMG_PATH_PREFIX) ->
                                interceptImage(view, controller, path)
                            else -> interceptAsset(view, path)
                        }
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: RenderProcessGoneDetail,
                    ): Boolean {
                        // 应用自处理：销毁并回调重建，不 crash 宿主进程（design 风险表）
                        view.destroy()
                        controller.detach()
                        onRenderCrash()
                        return true
                    }
                }
                controller.attach(this, imageUris)
                loadDataWithBaseURL(virtualBase, html, "text/html", "utf-8", null)
                tag = html
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                controller.resetForReload()
                webView.setBackgroundColor(backgroundColor)
                webView.loadDataWithBaseURL(virtualBase, html, "text/html", "utf-8", null)
            }
        },
        onRelease = { webView ->
            controller.detach()
            // 渲染进程崩溃路径可能已 destroy，二次调用兜底
            try {
                webView.destroy()
            } catch (_: Exception) {
            }
        },
    )
}

/** 虚拟图片 URL → ContentResolver 读取真实 SAF/file URI；打不开返回 404 占位。 */
private fun interceptImage(
    view: WebView,
    controller: HtmlViewerController,
    path: String,
): WebResourceResponse? {
    val index = path.removePrefix(HtmlRenderRepository.IMG_PATH_PREFIX)
        .substringBefore('/')
        .toIntOrNull()
        ?: return notFound()
    val uri = controller.imageUris.getOrNull(index) ?: return notFound()
    return try {
        val resolver = view.context.contentResolver
        val stream = resolver.openInputStream(uri) ?: return notFound()
        WebResourceResponse(
            resolver.getType(uri) ?: mimeOf(uri.toString()), null, 200, "OK",
            mapOf("Cache-Control" to "no-cache"),
            stream,
        )
    } catch (_: Exception) {
        notFound()
    }
}

/** 打包资产（KaTeX / 运行时 JS）→ assets 流。响应显式禁缓存，防 WebView 持久化陈旧/失败结果。 */
private fun interceptAsset(view: WebView, path: String): WebResourceResponse? {
    // URL /assets/html_viewer.js → APK assets/html_viewer.js（剥离 assets/ 目录段）
    val assetPath = path.removePrefix("/").removePrefix("assets/")
    return try {
        val stream = view.context.assets.open(assetPath)
        WebResourceResponse(
            mimeOf(assetPath), null, 200, "OK",
            mapOf("Cache-Control" to "no-cache"),
            stream,
        )
    } catch (_: Exception) {
        notFound()
    }
}
