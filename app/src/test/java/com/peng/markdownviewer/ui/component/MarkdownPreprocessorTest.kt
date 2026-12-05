package com.peng.markdownviewer.ui.component

import com.peng.markdownviewer.ui.screen.needsHtmlRendering
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPreprocessorTest {

    @Test
    fun `parseFrontmatter extracts key values and list values`() {
        val md = """
            ---
            title: "Android 架构笔记"
            date: 2026-12-05
            tags:
              - Android
              - Compose
            ---

            # 正文标题
            内容段落
        """.trimIndent()

        val parsed = parseFrontmatter(md)
        assertNotNull(parsed.frontmatter)
        assertEquals(
            listOf(
                "title" to "Android 架构笔记",
                "date" to "2026-12-05",
                "tags" to "Android, Compose",
            ),
            parsed.frontmatter!!.entries,
        )
        assertTrue(parsed.body.startsWith("# 正文标题"))
    }

    @Test
    fun `parseFrontmatter ignores horizontal rule without key value`() {
        val md = """
            ---
            这是一段普通文本
            ---
            下文
        """.trimIndent()

        val parsed = parseFrontmatter(md)
        assertNull(parsed.frontmatter)
        assertEquals(md, parsed.body)
    }

    @Test
    fun `parseFrontmatter ignores document not starting with delimiter`() {
        val md = "# 标题\n---\nkey: val\n---"
        val parsed = parseFrontmatter(md)
        assertNull(parsed.frontmatter)
        assertEquals(md, parsed.body)
    }

    @Test
    fun `parseCallout parses standard GitHub alert`() {
        val raw = "> [!WARNING]\n> 这是警告内容\n> 第二行"
        val callout = parseCallout(raw)
        assertNotNull(callout)
        assertEquals(CalloutType.WARNING, callout!!.type)
        assertEquals("警告", callout.title)
        assertEquals("这是警告内容\n第二行", callout.body)
    }

    @Test
    fun `parseCallout supports custom title and lowercase`() {
        val raw = "> [!tip] 实用技巧\n> 用快捷键更快"
        val callout = parseCallout(raw)
        assertNotNull(callout)
        assertEquals(CalloutType.TIP, callout!!.type)
        assertEquals("实用技巧", callout.title)
        assertEquals("用快捷键更快", callout.body)
    }

    @Test
    fun `parseCallout returns null for normal blockquote`() {
        assertNull(parseCallout("> 普通引用段落"))
        assertNull(parseCallout("> [!UNKNOWN]\n> 不支持的类型"))
    }

    @Test
    fun `needsHtmlRendering respects mermaid toggle`() {
        val md = """
            # 流程图
            ```mermaid
            graph TD
              A --> B
            ```
        """.trimIndent()
        assertFalse(needsHtmlRendering(md, mermaidEnabled = false))
        assertTrue(needsHtmlRendering(md, mermaidEnabled = true))
    }
}
