package com.peng.markdownviewer.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import com.mikepenz.markdown.model.MarkdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotator
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

/**
 * 原生渲染的两个 GFM 缺口修复（spec 顺带修复项）：
 * 1. 数学公式：MMR 内联遍历（buildMarkdownAnnotatedString 的 when 链）没有 else 兜底，
 *    INLINE_MATH/BLOCK_MATH 被静默跳过 → 经 MarkdownAnnotator 还原为 $...$ / $$...$$ 原文；
 * 2. 任务列表：markdown-jvm 0.7.3 把 `- [x]` 解析为 LIST_ITEM 下的单个 CHECK_BOX token，
 *    MMR 默认渲染为裸 "x" 文本 → 经 markdownComponents 的 checkbox 槽位替换为 ☑/☐ glyph。
 *
 * 数学修复走 annotator（返回 true 即接管该节点，默认遍历跳过）；任务标记走组件槽位
 * （CHECK_BOX 是 LIST_ITEM 直接子节点，不经过内联文本遍历，annotator 拦不到）。
 * 检测逻辑为纯函数，JVM 单测覆盖。
 */

/** INLINE_MATH / BLOCK_MATH → 原文（节点范围已含 $ 与 $$ 定界符，直接取节点文本即可）。 */
internal fun mathLiteral(content: CharSequence, node: ASTNode): String? =
    if (node.type == GFMElementTypes.INLINE_MATH || node.type == GFMElementTypes.BLOCK_MATH) {
        node.getTextInNode(content).toString()
    } else {
        null
    }

/**
 * 任务标记 glyph 判定。仅当节点为 LIST_ITEM 直接子级的 CHECK_BOX token 时返回
 * "☑ "（[x]/[X]）或 "☐ "（其余），非标记节点返回 null。
 */
internal fun taskMarkGlyph(content: CharSequence, node: ASTNode): String? {
    if (node.type != GFMTokenTypes.CHECK_BOX) return null
    val parent = node.parent ?: return null
    if (parent.type != MarkdownElementTypes.LIST_ITEM) return null
    val checked = node.getTextInNode(content).toString().contains("[x]", ignoreCase = true)
    return if (checked) "☑ " else "☐ "
}

/** 带数学公式原文还原与页内搜索高亮的 annotator：其余节点返回 false 走默认渲染。 */
// annotate 实为扩展函数类型 AnnotatedString.Builder.(content, node) -> Boolean，接收者即 builder。
internal fun markdownMathAnnotator(
    searchQuery: String = "",
    activeMatchOffset: Int = -1,
    matchHighlightColor: Color = Color.Transparent,
    currentMatchHighlightColor: Color = Color.Transparent,
): MarkdownAnnotator = markdownAnnotator { content, node ->
    val literal = mathLiteral(content, node)
    if (literal != null) {
        append(literal)
        true
    } else if (searchQuery.isNotBlank() && node.type == MarkdownTokenTypes.TEXT) {
        val text = node.getTextInNode(content).toString()
        val firstHit = text.indexOf(searchQuery, ignoreCase = true)
        if (firstHit < 0) {
            false
        } else {
            var cursor = 0
            var hit = firstHit
            while (hit >= 0) {
                if (hit > cursor) {
                    append(text.substring(cursor, hit))
                }
                val globalOffset = node.startOffset + hit
                val bg = if (globalOffset == activeMatchOffset) {
                    currentMatchHighlightColor
                } else {
                    matchHighlightColor
                }
                withStyle(SpanStyle(background = bg)) {
                    append(text.substring(hit, hit + searchQuery.length))
                }
                cursor = hit + searchQuery.length
                hit = text.indexOf(searchQuery, startIndex = cursor, ignoreCase = true)
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
            true
        }
    } else {
        false
    }
}
