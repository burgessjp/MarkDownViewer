package com.peng.markdownviewer.ui.component

import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

/** 原生渲染修复的纯函数检测逻辑（AST 解析与生产同源：markdown-jvm 0.7.3 GFM）。 */
class NativeMarkdownFixesTest {

    private fun tree(src: String): ASTNode =
        MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(src)

    /** 递归查找首个指定类型节点（markdown-jvm 0.7.3 中列表/公式节点不在根直接子级）。 */
    private fun findFirst(node: ASTNode, type: IElementType): ASTNode? {
        if (node.type == type) return node
        for (child in node.children) findFirst(child, type)?.let { return it }
        return null
    }

    // --- 行内/块级公式（mathLiteral：原文还原，节点范围已含 $ 定界符） ---

    @Test
    fun `inline math literal restores dollars`() {
        val src = "质能方程 \$E=mc^2\$ 与欧拉公式"
        val para = tree(src).children.first { it.type == MarkdownElementTypes.PARAGRAPH }
        val math = para.children.first { it.type == GFMElementTypes.INLINE_MATH }
        assertEquals("\$E=mc^2\$", mathLiteral(src, math))
    }

    @Test
    fun `price pair round-trips to original text`() {
        // "$599 和 $799" 被 GFM 配对成一个 span（内容 "599 和 "），
        // 节点原文还原（含定界符）后与后续文本拼接 = 原文
        val src = "这台手机 \$599 和 \$799 两档价格。"
        val para = tree(src).children.first { it.type == MarkdownElementTypes.PARAGRAPH }
        val math = para.children.firstOrNull { it.type == GFMElementTypes.INLINE_MATH }
        assertNotNull(math)
        val restored = src.replaceRange(math!!.startOffset, math.endOffset, mathLiteral(src, math)!!)
        assertEquals(src, restored)
    }

    @Test
    fun `block math literal keeps dollar delimiters`() {
        val src = "\$\$E = mc^2\$\$\n\n正文段落"
        val blockMath = findFirst(tree(src), GFMElementTypes.BLOCK_MATH)
        assertNotNull(blockMath)
        assertEquals("\$\$E = mc^2\$\$", mathLiteral(src, blockMath!!))
        val restored = src.replaceRange(blockMath.startOffset, blockMath.endOffset, mathLiteral(src, blockMath)!!)
        assertEquals(src, restored)
    }

    @Test
    fun `non math node returns null`() {
        val src = "普通 **加粗** 文本"
        val para = tree(src).children.first { it.type == MarkdownElementTypes.PARAGRAPH }
        val strong = para.children.first { it.type == MarkdownElementTypes.STRONG }
        assertNull(mathLiteral(src, strong))
    }

    // --- 任务列表标记（markdown-jvm 0.7.3 把 [x] 解析为 LIST_ITEM 下的单个 CHECK_BOX token） ---

    @Test
    fun `checked task mark detected`() {
        val src = "- [x] 渲染管线"
        val box = findFirst(tree(src), GFMTokenTypes.CHECK_BOX)
        assertNotNull(box)
        assertEquals("[x] ", box!!.getTextInNode(src).toString())
        assertEquals(MarkdownElementTypes.LIST_ITEM, box.parent!!.type)
        assertEquals("☑ ", taskMarkGlyph(src, box))
    }

    @Test
    fun `uppercase checked task mark detected`() {
        val src = "- [X] 离线数学渲染"
        val box = findFirst(tree(src), GFMTokenTypes.CHECK_BOX)
        assertNotNull(box)
        assertEquals("☑ ", taskMarkGlyph(src, box!!))
    }

    @Test
    fun `unchecked task mark detected`() {
        val src = "- [ ] 长图导出降级"
        val box = findFirst(tree(src), GFMTokenTypes.CHECK_BOX)
        assertNotNull(box)
        assertEquals("☐ ", taskMarkGlyph(src, box!!))
    }

    @Test
    fun `bracket not at list item is not a mark`() {
        // 顶层段落里的 [x] 被解析为 SHORT_REFERENCE_LINK，不是 CHECK_BOX
        val src = "[x] 顶层段落无列表父节点"
        val link = findFirst(tree(src), MarkdownElementTypes.SHORT_REFERENCE_LINK)
        assertNotNull(link)
        assertNull(taskMarkGlyph(src, link!!))
    }

    @Test
    fun `mid text bracket is not a mark`() {
        val src = "普通文本 [x] 不算标记"
        val link = findFirst(tree(src), MarkdownElementTypes.SHORT_REFERENCE_LINK)
        assertNotNull(link)
        assertNull(taskMarkGlyph(src, link!!))
    }

    @Test
    fun `invalid mark char is rejected`() {
        // [!] 不构成合法任务标记，解析器不产出 CHECK_BOX
        val src = "- [!] 非任务标记"
        assertNull(findFirst(tree(src), GFMTokenTypes.CHECK_BOX))
        val link = findFirst(tree(src), MarkdownElementTypes.SHORT_REFERENCE_LINK)
        assertNotNull(link)
        assertNull(taskMarkGlyph(src, link!!))
    }
}
