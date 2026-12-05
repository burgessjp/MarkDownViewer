package com.peng.markdownviewer.ui.component

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownDimens
import com.mikepenz.markdown.compose.LocalMarkdownPadding
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.LocalImageTransformer
import com.mikepenz.markdown.compose.LocalMarkdownAnnotator
import com.mikepenz.markdown.compose.LocalMarkdownAnimations
import com.mikepenz.markdown.compose.LocalMarkdownComponents
import com.mikepenz.markdown.compose.LocalMarkdownExtendedSpans
import com.mikepenz.markdown.compose.LocalMarkdownInlineContent
import com.mikepenz.markdown.compose.LocalReferenceLinkHandler
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.model.NoOpImageTransformerImpl
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.markdownAnimations
import com.mikepenz.markdown.model.markdownExtendedSpans
import com.mikepenz.markdown.model.markdownInlineContent
import com.peng.markdownviewer.ui.theme.appMarkdownColor
import com.peng.markdownviewer.ui.theme.appMarkdownDimens
import com.peng.markdownviewer.ui.theme.appMarkdownPadding
import com.peng.markdownviewer.ui.theme.appMarkdownTypography
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import org.intellij.markdown.ast.ASTNode

/**
 * 长文档懒渲染（纯渲染层）：整文只解析一次（由调用方持有 rememberMarkdownState），
 * 这里按顶层 AST 节点懒加载。滚动/进度/目录定位全部按节点下标换算。
 */
@Composable
fun LazyMarkdownContent(
    state: State.Success,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    onInternalLink: (String) -> Boolean = { false },
    documentUri: Uri? = null,
    frontmatter: FrontmatterData? = null,
    searchQuery: String = "",
    activeMatchOffset: Int = -1,
    matchHighlightColor: Color = Color.Transparent,
    currentMatchHighlightColor: Color = Color.Transparent,
) {
    val config = rememberMarkdownRenderConfig(themeViewModel)
    val uriHandler = rememberMarkdownUriHandler(onInternalLink = onInternalLink)
    val mathAnnotator = remember(searchQuery, activeMatchOffset, matchHighlightColor, currentMatchHighlightColor) {
        markdownMathAnnotator(
            searchQuery = searchQuery,
            activeMatchOffset = activeMatchOffset,
            matchHighlightColor = matchHighlightColor,
            currentMatchHighlightColor = currentMatchHighlightColor,
        )
    }
    val components = remember(config.highlightsBuilder, documentUri) {
        markdownRenderingComponents(
            highlightsBuilder = config.highlightsBuilder,
            headings = emptyList(),
            onHeadingPositioned = { _, _ -> },
            documentUri = documentUri,
        )
    }
    val nodes = state.node.children

    CompositionLocalProvider(
        LocalUriHandler provides uriHandler,
        LocalReferenceLinkHandler provides state.referenceLinkHandler,
        LocalMarkdownColors provides appMarkdownColor(config.readingColors),
        LocalMarkdownTypography provides appMarkdownTypography(
            baseFontSize = config.baseFontSize,
            fontFamily = config.fontFamily,
            lineHeightMultiplier = config.lineHeightMultiplier,
        ),
        LocalMarkdownPadding provides appMarkdownPadding(),
        LocalMarkdownDimens provides appMarkdownDimens(),
        LocalImageTransformer provides NoOpImageTransformerImpl(),
        LocalMarkdownAnnotator provides mathAnnotator,
        LocalMarkdownExtendedSpans provides markdownExtendedSpans(),
        LocalMarkdownInlineContent provides markdownInlineContent(),
        LocalMarkdownComponents provides components,
        LocalMarkdownAnimations provides markdownAnimations(),
    ) {
        SelectionContainer {
            LazyColumn(
                state = listState,
                modifier = modifier,
            ) {
                if (frontmatter != null) {
                    item(key = "frontmatter") {
                        FrontmatterCard(frontmatter = frontmatter)
                    }
                }
                items(
                    count = nodes.size,
                    key = { index -> nodes[index].startOffset },
                ) { index ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MarkdownElement(
                            node = nodes[index],
                            components = components,
                            content = state.content,
                        )
                    }
                }
            }
        }
    }
}

/** 全局源文偏移 → 顶层节点下标（最后一个 startOffset <= offset 的节点）。 */
fun nodeIndexForOffset(nodes: List<ASTNode>, offset: Int): Int {
    var index = 0
    for (i in nodes.indices) {
        if (nodes[i].startOffset <= offset) index = i else break
    }
    return index
}
