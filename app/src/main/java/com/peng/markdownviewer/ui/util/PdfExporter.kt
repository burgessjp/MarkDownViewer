package com.peng.markdownviewer.ui.util

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity

/**
 * 通过系统打印框架把 HTML 导出为 PDF：离屏 WebView 加载完成后
 * 唤起 PrintManager（用户选「保存为 PDF」或打印机）。
 *
 * WebView 的打印 adapter 异步渲染，不能立即销毁；这里用代理 adapter
 * 在 onFinish/onCancel 时销毁 WebView，避免泄漏。
 */
object PdfExporter {

    fun export(activity: ComponentActivity, html: String, jobName: String) {
        val webView = WebView(activity)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager =
                    activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val delegate = webView.createPrintDocumentAdapter(jobName)
                printManager.print(
                    jobName,
                    AutoDestroyPrintAdapter(webView, delegate),
                    PrintAttributes.Builder().build()
                )
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private class AutoDestroyPrintAdapter(
        private val webView: WebView,
        private val delegate: PrintDocumentAdapter,
    ) : PrintDocumentAdapter() {

        override fun onStart() = delegate.onStart()

        override fun onLayout(
            oldAttributes: PrintAttributes,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) = delegate.onLayout(oldAttributes, newAttributes, cancellationSignal, callback, extras)

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: WriteResultCallback,
        ) = delegate.onWrite(pages, destination, cancellationSignal, callback)

        override fun onFinish() {
            delegate.onFinish()
            webView.destroy()
        }
    }
}
