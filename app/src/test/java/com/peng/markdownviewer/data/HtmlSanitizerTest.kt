package com.peng.markdownviewer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * XSS 向量清单（design D2 / tasks 2.2）：
 * script 标签、事件属性、伪协议 URL、data:text/html、嵌套构造。
 */
class HtmlSanitizerTest {

    private fun clean(html: String) = HtmlSanitizer.sanitize(html)

    // --- script 标签 ---

    @Test
    fun `removes script block`() {
        val out = clean("""<p>hi</p><script>alert(1)</script><p>ok</p>""")
        assertEquals("""<p>hi</p><p>ok</p>""", out)
    }

    @Test
    fun `removes script with attributes and case insensitive`() {
        val out = clean("""<SCRIPT SRC="https://evil.example/x.js"></SCRIPT >""")
        assertEquals("", out)
    }

    @Test
    fun `removes unclosed script to end`() {
        val out = clean("""<p>a</p><script>never closed""")
        assertEquals("""<p>a</p>""", out)
    }

    @Test
    fun `removes multiline script content`() {
        val out = clean("<p>a</p>\n<script>\nalert(1)\nalert(2)\n</script>\n<p>b</p>")
        assertEquals("<p>a</p>\n\n<p>b</p>", out)
    }

    @Test
    fun `nested script construction leaves inert text`() {
        // 经典绕过：拆分标签名。成对 <script>ipt>...</script> 被移除后剩余 <scr（无效标签文本）
        val out = clean("""<scr<script>ipt>alert(1)</script>""")
        assertFalse(out.contains("script", ignoreCase = true))
        assertFalse(out.contains("</script>"))
    }

    // --- iframe / object / embed ---

    @Test
    fun `removes iframe block`() {
        val out = clean("""<iframe src="https://evil.example"></iframe>""")
        assertEquals("", out)
    }

    @Test
    fun `removes bare iframe and embed tags`() {
        val out = clean("""<iframe src="x"/><embed src="y"></iframe>""")
        assertFalse(out.contains("iframe"))
        assertFalse(out.contains("embed"))
    }

    @Test
    fun `removes object block`() {
        val out = clean("""<object data="x"></object>""")
        assertEquals("", out)
    }

    // --- on* 事件属性 ---

    @Test
    fun `removes event handler attributes`() {
        val out = clean("""<img src="ok.png" onerror="alert(1)">""")
        assertEquals("""<img src="ok.png">""", out)
    }

    @Test
    fun `removes single quoted and unquoted handlers`() {
        val out = clean("""<div onclick='x' onmouseover=y class="keep">t</div>""")
        assertEquals("""<div class="keep">t</div>""", out)
    }

    // --- 伪协议 URL ---

    @Test
    fun `removes javascript url in href`() {
        val out = clean("""<a href="javascript:alert(1)">x</a>""")
        assertEquals("""<a>x</a>""", out)
    }

    @Test
    fun `removes javascript url case insensitive and mixed quotes`() {
        val out = clean("""<a href='JaVaScRiPt:alert(1)'>x</a>""")
        assertEquals("""<a>x</a>""", out)
    }

    @Test
    fun `removes unquoted javascript url`() {
        val out = clean("""<a href=javascript:alert(1)>x</a>""")
        assertEquals("""<a>x</a>""", out)
    }

    @Test
    fun `removes data text html url`() {
        val out = clean("""<a href="data:text/html,<script>alert(1)</script>">x</a>""")
        assertFalse(out.contains("data:"))
        assertFalse(out.contains("script"))
    }

    @Test
    fun `removes data svg url in img src`() {
        val out = clean("""<img src="data:image/svg+xml;base64,AAAA">""")
        assertFalse(out.contains("src"))
    }

    @Test
    fun `keeps data image url`() {
        val out = clean("""<img src="data:image/png;base64,AAAA">""")
        assertTrue(out.contains("""src="data:image/png;base64,AAAA""""))
    }

    @Test
    fun `keeps http url`() {
        val out = clean("""<a href="https://example.com/page?x=1">x</a>""")
        assertEquals("""<a href="https://example.com/page?x=1">x</a>""", out)
    }

    // --- 正常内容不受影响 ---

    @Test
    fun `keeps tables code and images`() {
        val html = """<table><tr><td>a</td></tr></table><pre><code>let x = 1</code></pre><img src="img.png">"""
        assertEquals(html, clean(html))
    }

    @Test
    fun `keeps escaped script text from markdown source`() {
        // markdown 正文里的 <script> 会被 HtmlGenerator 转义为 &lt;script&gt;，净化不应破坏它
        val html = """<p>&lt;script&gt;alert(1)&lt;/script&gt;</p>"""
        assertEquals(html, clean(html))
    }

    @Test
    fun `keeps katex math markup`() {
        val html = """<p><span class="katex">E=mc^2</span></p>"""
        assertEquals(html, clean(html))
    }
}
