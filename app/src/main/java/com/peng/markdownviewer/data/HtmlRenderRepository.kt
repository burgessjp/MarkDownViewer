package com.peng.markdownviewer.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import com.peng.markdownviewer.ui.component.CalloutType
import com.peng.markdownviewer.ui.component.FrontmatterData
import com.peng.markdownviewer.ui.component.parseFrontmatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.html.HtmlGenerator
import org.intellij.markdown.parser.MarkdownParser
import java.io.File
import java.security.MessageDigest

/** HTML 渲染模式的产物：完整文档 + 虚拟图片 URL 到真实 URI 的映射。 */
data class HtmlViewerPage(
    val html: String,
    /** /img/N → 真实图片 URI（本地文件或 SAF）。http(s)/data 图片不在映射内。 */
    val imageUris: List<Uri>,
)

/**
 * HTML 渲染模式的生成管线（design D2-D4, D7, D8）：
 * Markdown → HtmlGenerator（复用导出路径）→ sanitize（承重墙）
 * → 本地图片重写为虚拟 URL → 按 (内容 MD5 + 文档 URI) 缓存
 * → 组装完整文档（CSS 变量主题 + KaTeX + 内联桥脚本）。
 *
 * 虚拟 URL 走 https://mdview.local/...，由 HtmlWebViewContent 拦截提供，
 * 全程无 file:// 访问。SAF 路径运算是尽力而为（docId 为路径风格的 provider），
 * 打不开的图片由拦截器返回 404 占位，不阻塞渲染。
 */
class HtmlRenderRepository(private val context: Context) {

    companion object {
        const val VIRTUAL_HOST = "https://mdview.local"
        const val IMG_PATH_PREFIX = "/img/"
        private const val CACHE_DIR = "html_render"
        private const val CACHE_MAX_ENTRIES = 20
        private const val CACHE_VERSION = "v2:"

        /**
         * 供原生模式复用的图片路径解析：将 Markdown 中的相对路径解析为真实本地/SAF URI，
         * 网络/data/已有 scheme 地址原样返回。
         */
        fun resolveLocalImageUrl(rawUrl: String, documentUri: Uri?): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() ||
                trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("data:", ignoreCase = true) ||
                trimmed.startsWith("content://", ignoreCase = true) ||
                trimmed.startsWith("file://", ignoreCase = true)
            ) {
                return trimmed
            }
            val parentDir = parentDirectoryPathStatic(documentUri)
            val resolved = resolveImagePathStatic(trimmed, parentDir) ?: return trimmed
            return toResolvedUriStatic(resolved, documentUri).toString()
        }

        internal fun resolveImagePathStatic(src: String, parentDir: String?): String? {
            if (src.isEmpty()) return null
            val decoded = percentDecodeStatic(src)
            if (decoded.startsWith("/")) return decoded
            val base = parentDir ?: return null
            val parts = base.split('/').filter { it.isNotEmpty() }.toMutableList()
            decoded.split('/').forEach { segment ->
                when (segment) {
                    "", "." -> {}
                    ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.size - 1)
                    else -> parts.add(segment)
                }
            }
            if (parts.isEmpty()) return null
            return "/" + parts.joinToString("/")
        }

        internal fun percentDecodeStatic(value: String): String {
            if (!value.contains('%')) return value
            return buildString(value.length) {
                var i = 0
                while (i < value.length) {
                    val c = value[i]
                    if (c == '%' && i + 2 < value.length) {
                        val hex = value.substring(i + 1, i + 3)
                        val code = hex.toIntOrNull(16)
                        if (code != null) {
                            append(code.toChar())
                            i += 3
                            continue
                        }
                    }
                    append(c)
                    i++
                }
            }
        }

        private fun parentDirectoryPathStatic(documentUri: Uri?): String? {
            if (documentUri == null) return null
            return when (documentUri.scheme) {
                "file" -> File(documentUri.path ?: return null).parent?.takeIf { it.isNotEmpty() }
                "content" -> runCatching {
                    val docId = DocumentsContract.getDocumentId(documentUri)
                    if (docId.contains('/')) {
                        docId.substringBeforeLast('/')
                    } else {
                        docId.substringBefore(':', docId).ifEmpty { return@runCatching null } + ":"
                    }
                }.getOrNull()
                else -> null
            }
        }

        private fun toResolvedUriStatic(idOrPath: String, ref: Uri?): Uri = when (ref?.scheme) {
            "content" -> DocumentsContract.buildDocumentUri(
                ref.authority,
                idOrPath.removePrefix("/"),
            )
            else -> File(idOrPath).toUri()
        }
    }

    /** 主题/排版 CSS 变量（design D7），文档组装与运行时换肤共用。 */
    data class ThemeVars(
        val background: String,
        val text: String,
        val secondary: String,
        val codeBackground: String,
        val link: String,
        val highlight: String,
        val highlightCurrent: String,
        val fontSizePx: Int,
        val lineHeight: Float,
        val fontFamilyCss: String,
    ) {
        fun toJson(): String = buildString {
            append("{")
            append(""""--mv-bg":"$background",""")
            append(""""--mv-fg":"$text",""")
            append(""""--mv-secondary":"$secondary",""")
            append(""""--mv-code-bg":"$codeBackground",""")
            append(""""--mv-link":"$link",""")
            append(""""--mv-hl":"$highlight",""")
            append(""""--mv-hl-cur":"$highlightCurrent",""")
            append(""""--mv-font-size":"${fontSizePx}px",""")
            append(""""--mv-line-height":"$lineHeight",""")
            append(""""--mv-font-family":"$fontFamilyCss"""")
            append("}")
        }
    }

    /**
     * 生成正文（解析 → 净化 → 图片重写），按内容 MD5 + 文档 URI 缓存。
     * 二次打开相同文档直接复用，绕过 intellij-markdown 解析耗时（design D8）。
     */
    suspend fun prepareBody(markdown: String, documentUri: Uri?): Pair<String, List<Uri>> =
        withContext(Dispatchers.IO) {
            val key = cacheKey(markdown, documentUri)
            val cacheDir = File(context.cacheDir, CACHE_DIR)
            val bodyFile = File(cacheDir, "$key.html")
            val mapFile = File(cacheDir, "$key.map")
            if (bodyFile.exists() && mapFile.exists()) {
                val body = bodyFile.readText(Charsets.UTF_8)
                val uris = mapFile.readLines().filter { it.isNotBlank() }.map { it.toUri() }
                bodyFile.setLastModified(System.currentTimeMillis())
                return@withContext body to uris
            }
            val parsed = parseFrontmatter(markdown)
            val bodyMarkdown = parsed.body
            val raw = runCatching {
                val flavour = GFMFlavourDescriptor()
                val tree = MarkdownParser(flavour).buildMarkdownTreeFromString(bodyMarkdown)
                HtmlGenerator(bodyMarkdown, tree, flavour).generateHtml()
            }.getOrElse {
                // 极端解析失败：退化为转义文本，保证文档仍可读
                "<pre>" + it.message?.let { m -> "<!-- $m -->" } +
                    bodyMarkdown.replace("&", "&amp;").replace("<", "&lt;") + "</pre>"
            }

            val sanitized = HtmlSanitizer.sanitize(raw)
            val calloutHandled = transformCallouts(sanitized)
            val mathHandled = separateMathSpans(calloutHandled)
            val frontmatterHtml = parsed.frontmatter?.let { renderFrontmatterHtml(it) }.orEmpty()
            val (rewritten, imageUris) = rewriteImages(frontmatterHtml + mathHandled, documentUri)

            cacheDir.mkdirs()
            bodyFile.writeText(rewritten, Charsets.UTF_8)
            mapFile.writeText(imageUris.joinToString("\n") { it.toString() }, Charsets.UTF_8)
            trimCache()
            rewritten to imageUris
        }

    /** 组装完整查看文档。轻量字符串拼接，主题/字号变化时重复调用成本可忽略。 */
    fun buildDocument(
        body: String,
        vars: ThemeVars,
        savedFraction: Float,
        mermaidEnabled: Boolean = false,
    ): String {
        val restore = savedFraction.coerceIn(0f, 1f)
        return """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="stylesheet" href="/katex/katex.min.css">
<script>window.MV_THEME=${vars.toJson()};window.MV_RESTORE=$restore;window.MV_MERMAID=$mermaidEnabled;</script>
<style>
html{background:var(--mv-bg)}
body{background:var(--mv-bg);color:var(--mv-fg);font-family:var(--mv-font-family);
font-size:var(--mv-font-size);line-height:var(--mv-line-height);
padding:16px 16px 88px;max-width:720px;margin:0 auto;word-wrap:break-word}
a{color:var(--mv-link)}
pre,code{font-family:monospace}
code{background:var(--mv-code-bg);border-radius:6px;padding:2px 5px}
pre{background:var(--mv-code-bg);border-radius:12px;padding:14px;overflow-x:auto;white-space:pre;-webkit-overflow-scrolling:touch;margin:0}
pre code{background:transparent;padding:0}
.mv-code-wrap{margin:12px 0;border-radius:12px;background:var(--mv-code-bg);overflow:hidden}
.mv-code-wrap pre{border-radius:0;padding:12px 14px}
.mv-code-wrap.mv-wrap pre{white-space:pre-wrap;word-break:break-word}
.mv-code-header{display:flex;align-items:center;justify-content:space-between;padding:6px 10px 4px 14px;font-size:12px;color:var(--mv-secondary);border-bottom:1px solid rgba(128,128,128,.14)}
.mv-code-lang{text-transform:uppercase;letter-spacing:.4px;font-family:sans-serif;font-weight:600}
.mv-code-actions{display:flex;gap:6px}
.mv-code-btn{background:transparent;border:1px solid rgba(128,128,128,.25);color:var(--mv-secondary);border-radius:6px;padding:2px 8px;font-size:11px;cursor:pointer;font-family:sans-serif}
.mv-code-btn.mv-active{color:var(--mv-link);border-color:var(--mv-link)}
blockquote{border-left:3px solid var(--mv-secondary);margin-left:0;padding-left:16px;color:var(--mv-secondary)}
.mv-table-wrap{overflow-x:auto;-webkit-overflow-scrolling:touch;margin:12px 0}
table{border-collapse:collapse;min-width:100%}
td,th{border:1px solid var(--mv-secondary);padding:6px 12px;white-space:nowrap}
img{max-width:100%}
hr{border:none;border-top:1px solid var(--mv-secondary);opacity:.4}
mark[data-mv]{background:var(--mv-hl);color:inherit;border-radius:2px}
mark.mv-cur{background:var(--mv-hl-cur)}
.katex-display{overflow-x:auto;overflow-y:hidden;padding:4px 0}
.mv-frontmatter{background:var(--mv-code-bg);border-radius:12px;padding:10px 14px;margin:0 0 16px;font-size:.88em}
.mv-frontmatter summary{cursor:pointer;font-weight:600;color:var(--mv-secondary)}
.mv-fm-list{margin:8px 0 0;padding-top:8px;border-top:1px solid rgba(128,128,128,.2)}
.mv-fm-row{display:flex;gap:10px;padding:2px 0}
.mv-fm-key{color:var(--mv-secondary);min-width:76px;flex-shrink:0}
.mv-fm-val{color:var(--mv-fg);word-break:break-word}
.mv-callout{border-left:3.5px solid #2F81F7;background:rgba(47,129,247,.08);border-radius:10px;padding:10px 14px;margin:12px 0}
.mv-callout-title{font-weight:600;font-size:.92em;margin-bottom:4px;color:#2F81F7}
.mv-callout-tip{border-left-color:#2DA44E;background:rgba(45,164,78,.08)}.mv-callout-tip .mv-callout-title{color:#2DA44E}
.mv-callout-important{border-left-color:#8957E5;background:rgba(137,87,229,.08)}.mv-callout-important .mv-callout-title{color:#8957E5}
.mv-callout-warning{border-left-color:#D29922;background:rgba(210,153,34,.09)}.mv-callout-warning .mv-callout-title{color:#D29922}
.mv-callout-caution{border-left-color:#DA3633;background:rgba(218,54,51,.08)}.mv-callout-caution .mv-callout-title{color:#DA3633}
.mv-callout p:last-child{margin-bottom:0}
.mv-mermaid{overflow-x:auto;text-align:center;margin:14px 0}
</style>
</head>
<body>
$body
<script src="/katex/katex.min.js"></script>
<script src="/katex/auto-render.min.js"></script>
<script src="/assets/html_viewer.js"></script>
</body>
</html>"""
    }

    // --- Frontmatter 与 Callout HTML 渲染 ---

    private fun renderFrontmatterHtml(frontmatter: FrontmatterData): String = buildString {
        append("""<details class="mv-frontmatter"><summary>文档属性 (${frontmatter.entries.size})</summary><div class="mv-fm-list">""")
        frontmatter.entries.forEach { (k, v) ->
            append("""<div class="mv-fm-row"><span class="mv-fm-key">${escapeHtml(k)}</span><span class="mv-fm-val">${escapeHtml(v)}</span></div>""")
        }
        append("</div></details>")
    }

    private val calloutBlockRegex = Regex(
        """<blockquote>\s*<p>\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\](?:[ \t]+([^\n<]*))?(?:\r?\n|<br\s*/?>)?([\s\S]*?)</blockquote>""",
        RegexOption.IGNORE_CASE,
    )

    internal fun transformCallouts(html: String): String =
        calloutBlockRegex.replace(html) { match ->
            val typeName = match.groupValues[1].uppercase()
            val type = runCatching { CalloutType.valueOf(typeName) }.getOrNull() ?: CalloutType.NOTE
            val customTitle = match.groupValues[2].trim()
            val title = customTitle.ifEmpty { type.defaultLabel }
            val rest = match.groupValues[3].trimStart()
            val typeClass = type.name.lowercase()
            """<div class="mv-callout mv-callout-$typeClass"><div class="mv-callout-title">${escapeHtml(title)}</div><p>$rest</div>"""
        }

    // --- 数学 span 处理（design D3）---
    // GFM flavour 自带数学解析：$...$ / $$...$$ 生成 <span class="math" inline="...">。
    // 1) 含 CJK 的 inline span 是货币类误判（如 "$599 和$"），还原为 $...$ 纯文本；
    // 2) 其余 span 保留，由运行时 KaTeX 直接 render（不依赖定界符扫描）。

    private val mathSpanRegex = Regex("""<span class="math" inline = "(true|false)">(.*?)</span>""")
    private val cjkRegex = Regex("[㐀-鿿぀-ヿ가-힯]")

    internal fun separateMathSpans(html: String): String =
        mathSpanRegex.replace(html) { match ->
            val inline = match.groupValues[1] == "true"
            val tex = match.groupValues[2]
            if (inline && cjkRegex.containsMatchIn(tex)) {
                "$" + escapeHtml(tex) + "$"
            } else {
                match.value
            }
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

    // --- 图片重写（design D4）---
    // 路径运算为纯字符串逻辑（rewriteImagesWithParent / resolveImagePath / percentDecode），
    // 可在 JVM 单测覆盖；Uri/docId 转换留在薄包装层。

    private val imgSrcRegex = Regex("""(?i)(<img\b[^>]*?\bsrc=")([^"]*)(")""")

    /**
     * 本地图片 src → https://mdview.local/img/N（虚拟 URL + 路径映射表）；
     * http(s)/data 图片保持原 src。所有 img 追加 data-mv-img 供点击缩放回传。
     */
    internal fun rewriteImages(html: String, documentUri: Uri?): Pair<String, List<Uri>> {
        val parentDir = parentDirectoryPath(documentUri)
        val (rewritten, ids) = rewriteImagesWithParent(html, parentDir)
        return rewritten to ids.map { toResolvedUri(it, documentUri) }
    }

    /** 纯字符串重写（单测入口）：parentDir 为文档所在目录路径或 SAF docId 路径。 */
    internal fun rewriteImagesWithParent(html: String, parentDir: String?): Pair<String, List<String>> {
        val imageIds = mutableListOf<String>()
        val result = imgSrcRegex.replace(html) { match ->
            val src = match.groupValues[2]
            when {
                src.startsWith("http://") || src.startsWith("https://") || src.startsWith("data:") ->
                    match.value + """ data-mv-img="$src""""
                else -> {
                    val resolved = resolveImagePath(src, parentDir)
                        ?: return@replace match.value // 无父目录信息，保留原 src，缺失由占位兜底
                    val index = imageIds.size
                    imageIds.add(resolved)
                    match.groupValues[1] + "$VIRTUAL_HOST$IMG_PATH_PREFIX$index" +
                        match.groupValues[3] + """ data-mv-img="$IMG_PATH_PREFIX$index""""
                }
            }
        }
        return result to imageIds
    }

    /** 相对/绝对本地路径 → 基于 parentDir 的绝对路径（. 与 .. 归一）。失败返回 null。 */
    internal fun resolveImagePath(src: String, parentDir: String?): String? =
        resolveImagePathStatic(src, parentDir)

    /** 路径百分号解码（%20 → 空格）；无框架依赖，单测可覆盖。 */
    internal fun percentDecode(value: String): String =
        percentDecodeStatic(value)

    /** 文档 URI → 父目录路径（file:// 为文件路径；content:// 为 SAF docId 路径）。 */
    private fun parentDirectoryPath(documentUri: Uri?): String? =
        when (documentUri?.scheme) {
            "file" -> File(documentUri.path ?: "").parent?.takeIf { it.isNotEmpty() }
            "content" -> runCatching {
                val docId = DocumentsContract.getDocumentId(documentUri)
                if (docId.contains('/')) {
                    docId.substringBeforeLast('/')
                } else {
                    docId.substringBefore(':', docId).ifEmpty { return@runCatching null } + ":"
                }
            }.getOrNull()
            else -> null
        }

    /** 解析结果（路径或 docId）→ 真实 URI。 */
    private fun toResolvedUri(idOrPath: String, ref: Uri?): Uri = when (ref?.scheme) {
        "content" -> DocumentsContract.buildDocumentUri(
            ref.authority,
            idOrPath.removePrefix("/"),
        )
        // file:// 文档或无参照（绝对路径 src）→ 文件 URI
        else -> File(idOrPath).toUri()
    }

    // --- 缓存（design D8 / tasks 2.6）---

    private fun cacheKey(markdown: String, documentUri: Uri?): String {
        val digest = MessageDigest.getInstance("MD5")
        val input = CACHE_VERSION.toByteArray(Charsets.UTF_8) +
            markdown.toByteArray(Charsets.UTF_8) +
            (documentUri?.toString()?.toByteArray(Charsets.UTF_8) ?: ByteArray(0))
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    /** 简单 LRU：按 lastModified 只保留最新 CACHE_MAX_ENTRIES 个缓存条目。 */
    private fun trimCache() {
        val dir = File(context.cacheDir, CACHE_DIR)
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= CACHE_MAX_ENTRIES * 2) return
        files.sortedByDescending { it.lastModified() }
            .drop(CACHE_MAX_ENTRIES)
            .forEach { it.delete() }
    }
}
