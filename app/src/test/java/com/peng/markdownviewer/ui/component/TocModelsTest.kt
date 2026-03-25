package com.peng.markdownviewer.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class TocModelsTest {

    @Test
    fun `extractHeadings returns empty list for content without headings`() {
        assertEquals(emptyList<TocHeading>(), extractHeadings(""))
        assertEquals(emptyList<TocHeading>(), extractHeadings("Hello world\nNo headings here"))
    }

    @Test
    fun `extractHeadings extracts ATX headings with correct levels`() {
        val markdown = """
            # Title
            ## Section
            ### Subsection
        """.trimIndent()
        val result = extractHeadings(markdown)
        assertEquals(3, result.size)
        assertEquals(TocHeading(level = 1, title = "Title", index = 0, sourceOffset = 0), result[0])
        assertEquals(2, result[1].level)
        assertEquals("Section", result[1].title)
        assertEquals(3, result[2].level)
        assertEquals("Subsection", result[2].title)
    }

    @Test
    fun `extractHeadings skips headings inside fenced code blocks`() {
        val markdown = "# Real Heading\n```\n# Not a heading\n## Also not a heading\n```\n## Another Real Heading"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals("Real Heading", result[0].title)
        assertEquals("Another Real Heading", result[1].title)
    }

    @Test
    fun `extractHeadings sourceOffset matches original text positions`() {
        val markdown = "# Title\n```\n# Fake\n```\n## Section"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals(0, result[0].sourceOffset)
        assertEquals(markdown.indexOf("## Section"), result[1].sourceOffset)
    }

    @Test
    fun `extractHeadings skips headings inside tilde code blocks`() {
        val markdown = "# Real\n~~~\n# Fake\n~~~\n## Also Real"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals("Real", result[0].title)
        assertEquals("Also Real", result[1].title)
    }

    @Test
    fun `extractHeadings handles all six heading levels`() {
        val markdown = (1..6).joinToString("\n") { level ->
            "${"#".repeat(level)} Heading $level"
        }
        val result = extractHeadings(markdown)
        assertEquals(6, result.size)
        result.forEachIndexed { i, heading ->
            assertEquals(i + 1, heading.level)
            assertEquals("Heading ${i + 1}", heading.title)
        }
    }

    @Test
    fun `extractHeadings assigns sequential indices`() {
        val markdown = "# A\n## B\n# C"
        val result = extractHeadings(markdown)
        assertEquals(0, result[0].index)
        assertEquals(1, result[1].index)
        assertEquals(2, result[2].index)
    }

    @Test
    fun `stripInlineMarkup removes bold markers`() {
        assertEquals("bold text", stripInlineMarkup("**bold text**"))
        assertEquals("bold text", stripInlineMarkup("__bold text__"))
    }

    @Test
    fun `stripInlineMarkup removes italic markers`() {
        assertEquals("italic", stripInlineMarkup("*italic*"))
        assertEquals("italic", stripInlineMarkup("_italic_"))
    }

    @Test
    fun `stripInlineMarkup removes inline code markers`() {
        assertEquals("code", stripInlineMarkup("`code`"))
    }

    @Test
    fun `stripInlineMarkup extracts link text`() {
        assertEquals("link text", stripInlineMarkup("[link text](url)"))
    }

    @Test
    fun `stripInlineMarkup handles mixed formatting`() {
        assertEquals("bold and code", stripInlineMarkup("**bold** and `code`"))
    }

    @Test
    fun `stripInlineMarkup removes image syntax`() {
        assertEquals("alt text", stripInlineMarkup("![alt text](image.png)"))
    }

    @Test
    fun `extractHeadings strips inline markup from titles`() {
        val markdown = "# **Bold Title**\n## `Code` Section"
        val result = extractHeadings(markdown)
        assertEquals("Bold Title", result[0].title)
        assertEquals("Code Section", result[1].title)
    }

    @Test
    fun `extractHeadings ignores lines with more than 6 hashes`() {
        val markdown = "####### Not a heading\n# Real"
        val result = extractHeadings(markdown)
        assertEquals(1, result.size)
        assertEquals("Real", result[0].title)
    }

    @Test
    fun `extractHeadings requires space after hashes`() {
        val markdown = "#NoSpace\n# With Space"
        val result = extractHeadings(markdown)
        assertEquals(1, result.size)
        assertEquals("With Space", result[0].title)
    }
}
