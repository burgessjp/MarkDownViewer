package com.peng.markdownviewer.data

/**
 * HTML 净化器：HTML 渲染模式的安全承重墙（design D2）。
 *
 * WebView 中开启了 JS（KaTeX 依赖），SAF 打开的文档是不可信输入，
 * intellij HtmlGenerator 对内嵌 raw HTML 直通，这里是进入 WebView 前的唯一防线：
 * - 移除 <script> 块（含未闭合）
 * - 移除 <iframe>/<object>/<embed>/<base>/<link>/<meta>
 * - 移除所有 on* 事件属性
 * - 移除 href/src/action/formaction/xlink:href 中的 javascript:/vbscript:/
 *   data:text/html / data:image/svg 伪协议 URL
 *
 * 纯函数、无 Android 依赖，便于单测。
 */
object HtmlSanitizer {

    // 成对出现的危险标签：<script>...</script>、<iframe>...</iframe>、<object>...</object>
    private val pairedTagRegex = Regex(
        """(?is)<script\b[^>]*>.*?</script\s*>""" +
            """|(?is)<iframe\b[^>]*>.*?</iframe\s*>""" +
            """|(?is)<object\b[^>]*>.*?</object\s*>"""
    )

    // 未闭合的 <script ...>（成对匹配后残留的只能是未闭合，吞到串尾）
    private val unclosedScriptRegex = Regex("(?is)<script\\b[^>]*>.*")

    // 自闭合 / 裸标签：<iframe .../>、<embed ...>、</iframe>、<base ...> 等
    private val bareTagRegex = Regex(
        """(?is)</?(?:iframe|object|embed|base|link|meta)\b[^>]*/?>"""
    )

    // on* 事件属性：onclick="..." / onerror='...' / onload=x
    private val eventAttrRegex = Regex(
        """\son[a-zA-Z]+\s*=\s*("[^"]*"|'[^']*'|[^\s>]*)"""
    )

    // 危险伪协议 URL：引号值（["']...\1 反向引用配对）与不引号值两种形式
    private val dangerousUrlRegex = Regex(
        """\s(?:href|src|action|formaction|xlink:href)\s*=\s*(""" +
            """["'][^"']*(?:(?:javascript|vbscript)\s*:|data\s*:\s*(?:text/html|image/svg))[^"']*["']""" +
            """|(?:(?:javascript|vbscript)\s*:|data\s*:\s*(?:text/html|image/svg))[^\s>]*""" +
            """)""",
        RegexOption.IGNORE_CASE
    )

    /** 净化 HTML 字符串。必须在注入自身脚本/样式之前调用（自产内容不受影响）。 */
    fun sanitize(html: String): String = html
        .replace(pairedTagRegex, "")
        .replace(unclosedScriptRegex, "")
        .replace(bareTagRegex, "")
        .replace(eventAttrRegex, "")
        .replace(dangerousUrlRegex, "")
}
