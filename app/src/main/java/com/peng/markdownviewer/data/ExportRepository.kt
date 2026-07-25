package com.peng.markdownviewer.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.html.HtmlGenerator
import org.intellij.markdown.parser.MarkdownParser
import java.io.File

/**
 * 导出用的调色板（CSS 十六进制色值），由阅读主题解析而来。
 */
data class ExportPalette(
    val background: String,
    val text: String,
    val secondary: String,
    val codeBackground: String,
    val link: String,
)

/**
 * 文档导出：Markdown / 纯文本 → 带内联样式的 HTML（可分享，也可供打印为 PDF）。
 * MD→HTML 复用渲染库自带的 intellij-markdown，无需新增依赖。
 */
class ExportRepository(private val context: Context) {

    companion object {
        private const val EXPORT_DIR_NAME = "export_docs"
    }

    fun markdownToHtmlBody(markdown: String): String {
        val flavour = GFMFlavourDescriptor()
        val tree = MarkdownParser(flavour).buildMarkdownTreeFromString(markdown)
        return HtmlGenerator(markdown, tree, flavour).generateHtml()
    }

    fun plainTextToHtmlBody(text: String): String = "<pre>${escapeHtml(text)}</pre>"

    /**
     * 包装为完整 HTML 文档，内联 CSS 跟随阅读主题配色与字号字体设置。
     * @param fontSizeCss 正文字号（px，直接取字号档位的 sp 值，打印场景足够接近）
     */
    fun buildHtmlDocument(
        title: String,
        body: String,
        palette: ExportPalette,
        fontSizeCss: Float,
        fontFamilyCss: String,
    ): String {
        return """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escapeHtml(title)}</title>
<style>
body {
    background: ${palette.background};
    color: ${palette.text};
    font-family: $fontFamilyCss;
    font-size: ${fontSizeCss}px;
    line-height: 1.6;
    padding: 24px;
    max-width: 720px;
    margin: 0 auto;
    word-wrap: break-word;
}
a { color: ${palette.link}; }
pre, code { font-family: monospace; }
code { background: ${palette.codeBackground}; border-radius: 6px; padding: 2px 5px; }
pre { background: ${palette.codeBackground}; border-radius: 12px; padding: 14px; overflow-x: auto; white-space: pre-wrap; }
pre code { background: transparent; padding: 0; }
blockquote { border-left: 3px solid ${palette.secondary}; margin-left: 0; padding-left: 16px; color: ${palette.secondary}; }
table { border-collapse: collapse; }
td, th { border: 1px solid ${palette.secondary}; padding: 6px 12px; }
img { max-width: 100%; }
hr { border: none; border-top: 1px solid ${palette.secondary}; opacity: 0.4; }
</style>
</head>
<body>
$body
</body>
</html>"""
    }

    private fun escapeHtml(text: String): String = buildString(text.length) {
        for (c in text) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(c)
            }
        }
    }

    /** 写入分享缓存目录并通过 FileProvider 返回可分享 Uri。 */
    suspend fun saveHtmlToCache(html: String, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, EXPORT_DIR_NAME)
                if (dir.exists()) {
                    dir.listFiles()?.forEach { it.delete() }
                } else {
                    dir.mkdirs()
                }
                val file = File(dir, fileName.substringBeforeLast('.') + ".html")
                file.writeText(html, Charsets.UTF_8)
                Result.success(
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
