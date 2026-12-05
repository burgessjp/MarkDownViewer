package com.peng.markdownviewer.data

import android.content.Context
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 图片重写（design D4）纯字符串路径运算：
 * 本地路径 → 虚拟 URL + 映射表；远程图片保持原样。
 * Uri/docId 转换是薄包装层，由运行时行为覆盖。
 */
class HtmlRenderRepositoryTest {

    private val repo = HtmlRenderRepository(mockk<Context>(relaxed = true))

    @Test
    fun `local relative image rewritten to virtual url with mapping`() {
        val html = """<p><img src="pics/a.png" alt="a"></p>"""
        val (rewritten, ids) = repo.rewriteImagesWithParent(html, "/storage/emulated/0/Download/notes")

        assertTrue(rewritten.contains("""src="https://mdview.local/img/0""""))
        assertTrue(rewritten.contains("""data-mv-img="/img/0""""))
        assertEquals(listOf("/storage/emulated/0/Download/notes/pics/a.png"), ids)
    }

    @Test
    fun `http image untouched but gets data attr`() {
        val html = """<p><img src="https://cdn.example.com/a.png" alt="a"></p>"""
        val (rewritten, ids) = repo.rewriteImagesWithParent(html, "/data")

        assertTrue(rewritten.contains("""src="https://cdn.example.com/a.png""""))
        assertTrue(rewritten.contains("""data-mv-img="https://cdn.example.com/a.png""""))
        assertTrue(ids.isEmpty())
    }

    @Test
    fun `no parent directory leaves src as-is`() {
        val html = """<p><img src="pics/a.png" alt="a"></p>"""
        val (rewritten, ids) = repo.rewriteImagesWithParent(html, null)
        assertEquals(html, rewritten)
        assertTrue(ids.isEmpty())
    }

    @Test
    fun `parent traversal resolves outside document dir`() {
        val (rewritten, ids) =
            repo.rewriteImagesWithParent("""<img src="../assets/b.png">""", "/storage/emulated/0/Download/notes")
        assertEquals(listOf("/storage/emulated/0/Download/assets/b.png"), ids)
        assertTrue(rewritten.contains("/img/0"))
    }

    @Test
    fun `dot segments are normalized`() {
        val (_, ids) =
            repo.rewriteImagesWithParent("""<img src="./sub/../c.png">""", "/base/dir")
        assertEquals(listOf("/base/dir/c.png"), ids)
    }

    @Test
    fun `multiple images get sequential indexes`() {
        val (rewritten, ids) = repo.rewriteImagesWithParent(
            """<img src="a.png"><img src="b.png">""",
            "/data",
        )
        assertTrue(rewritten.contains("/img/0"))
        assertTrue(rewritten.contains("/img/1"))
        assertEquals(listOf("/data/a.png", "/data/b.png"), ids)
    }

    @Test
    fun `absolute path resolves without parent`() {
        val (_, ids) = repo.rewriteImagesWithParent("""<img src="/sdcard/pic/d.png">""", null)
        assertEquals(listOf("/sdcard/pic/d.png"), ids)
    }

    @Test
    fun `saf docid parent resolves to docid child`() {
        // content:// 文档的父 docId 路径 "primary:Download/notes"，子图片应得 docId 风格结果
        val (_, ids) = repo.rewriteImagesWithParent("""<img src="pics/a.png">""", "primary:Download/notes")
        assertEquals(listOf("/primary:Download/notes/pics/a.png"), ids)
    }

    @Test
    fun `percent encoded src is decoded`() {
        val (_, ids) = repo.rewriteImagesWithParent("""<img src="my%20pics/a.png">""", "/data")
        assertEquals(listOf("/data/my pics/a.png"), ids)
        assertEquals("a b", repo.percentDecode("a%20b"))
        assertEquals("100%", repo.percentDecode("100%"))
        assertEquals("a%2xb", repo.percentDecode("a%2xb"))
    }

    @Test
    fun `resolve image path edge cases`() {
        assertNull(repo.resolveImagePath("", "/data"))
        assertNull(repo.resolveImagePath("rel.png", null))
    }

    @Test
    fun `sanitize runs before rewrite in prepare pipeline order`() {
        // 组合校验：危险内容净化后图片仍可重写（管线次序不颠倒）
        val dirty = """<p>ok</p><script>alert(1)</script><img src="x.png">"""
        val sanitized = HtmlSanitizer.sanitize(dirty)
        assertFalse(sanitized.contains("script"))
        val (rewritten, _) = repo.rewriteImagesWithParent(sanitized, "/data")
        assertTrue(rewritten.contains("/img/0"))
        assertFalse(rewritten.contains("script"))
    }

    @Test
    fun `cjk inline math span restored to plain dollar text`() {
        // GFM 把 "$599 和 $" 解析为 math span（货币误判），生成侧须还原
        val html = """<p>价格 <span class="math" inline = "true">599 和</span>799 两档。</p>"""
        val out = repo.separateMathSpans(html)
        assertFalse(out.contains("span class=\"math\""))
        assertTrue(out.contains("\$599 和\$"))
    }

    @Test
    fun `pure math spans kept for katex`() {
        val html = """<p><span class="math" inline = "true">E=mc^2</span>" +
            "<span class="math" inline = "false">x + y</span></p>"""
        val out = repo.separateMathSpans(html)
        assertEquals(html, out)
    }

    @Test
    fun `build document embeds theme vars and restore fraction`() {
        val vars = HtmlRenderRepository.ThemeVars(
            background = "#000000", text = "#FFFFFF", secondary = "#AAAAAA",
            codeBackground = "#111111", link = "#0066CC",
            highlight = "#FF000055", highlightCurrent = "#00FF0088",
            fontSizePx = 15, lineHeight = 1.6f, fontFamilyCss = "serif",
        )
        val doc = repo.buildDocument("<p>hi</p>", vars, savedFraction = 0.5f)
        assertTrue(doc.contains("window.MV_THEME="))
        assertTrue(doc.contains(""""--mv-bg":"#000000""""))
        assertTrue(doc.contains("window.MV_RESTORE=0.5"))
        assertTrue(doc.contains("/katex/katex.min.js"))
        assertTrue(doc.contains("/assets/html_viewer.js"))
        assertTrue(doc.contains("window.MV_MERMAID=false"))
        assertTrue(doc.endsWith("</html>"))
    }

    @Test
    fun `build document embeds mermaid flag when enabled`() {
        val vars = HtmlRenderRepository.ThemeVars(
            background = "#FFFFFF", text = "#111111", secondary = "#666666",
            codeBackground = "#F5F5F5", link = "#0066CC",
            highlight = "#FF000055", highlightCurrent = "#00FF0088",
            fontSizePx = 15, lineHeight = 1.55f, fontFamilyCss = "sans-serif",
        )
        val doc = repo.buildDocument("<p>hi</p>", vars, savedFraction = 0f, mermaidEnabled = true)
        assertTrue(doc.contains("window.MV_MERMAID=true"))
    }

    @Test
    fun `transformCallouts converts alert blockquote to styled div`() {
        val html = "<blockquote><p>[!NOTE]\n这里是提示内容</p></blockquote>"
        val out = repo.transformCallouts(html)
        assertTrue(out.contains("""class="mv-callout mv-callout-note""""))
        assertTrue(out.contains("注意"))
        assertTrue(out.contains("这里是提示内容"))
    }

    @Test
    fun `transformCallouts leaves normal blockquote untouched`() {
        val html = "<blockquote><p>普通引用</p></blockquote>"
        assertEquals(html, repo.transformCallouts(html))
    }
}
