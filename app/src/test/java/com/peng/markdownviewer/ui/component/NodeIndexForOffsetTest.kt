package com.peng.markdownviewer.ui.component

import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Test

class NodeIndexForOffsetTest {

    private fun parseNodes(content: String) =
        MarkdownParser(GFMFlavourDescriptor())
            .buildMarkdownTreeFromString(content)
            .children

    @Test
    fun `offset inside second block maps to its index`() {
        val content = "# 一\n\n正文一。\n\n## 二\n\n正文二。\n"
        val nodes = parseNodes(content)

        val heading2Offset = content.indexOf("## 二")
        val idx = nodeIndexForOffset(nodes, heading2Offset)
        assertEquals(nodes[idx].startOffset, heading2Offset)
    }

    @Test
    fun `offset before first block maps to zero`() {
        val nodes = parseNodes("# 标题\n\n正文。\n")
        assertEquals(0, nodeIndexForOffset(nodes, 0))
    }

    @Test
    fun `offset beyond last block maps to last index`() {
        val content = "# 标题\n\n正文。\n"
        val nodes = parseNodes(content)
        assertEquals(nodes.lastIndex, nodeIndexForOffset(nodes, content.length + 100))
    }
}
