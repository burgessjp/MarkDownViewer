package com.peng.markdownviewer.ui.component

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.mikepenz.markdown.compose.components.MarkdownComponent
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.MarkdownComponents
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownBlockQuote
import com.mikepenz.markdown.compose.elements.MarkdownHeader
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import com.peng.markdownviewer.data.HtmlRenderRepository
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.ReadingColors
import com.peng.markdownviewer.ui.theme.appMarkdownColor
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.appMarkdownDimens
import com.peng.markdownviewer.ui.theme.appMarkdownPadding
import com.peng.markdownviewer.ui.theme.appMarkdownTypography
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode

/** 渲染配置：字号/字体/行距/高亮，整页渲染与分块懒渲染共用（阅读面跟随应用主题）。 */
internal data class MarkdownRenderConfig(
    val baseFontSize: TextUnit,
    val fontFamily: FontFamily,
    val lineHeightMultiplier: Float,
    val readingColors: ReadingColors?,
    val highlightsBuilder: Highlights.Builder,
)

@Composable
internal fun rememberMarkdownRenderConfig(
    themeViewModel: ThemeViewModel,
): MarkdownRenderConfig {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val lineSpacing by themeViewModel.lineSpacing.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val highlightsBuilder = remember(isDark) {
        Highlights.Builder().theme(SyntaxThemes.atom(darkMode = isDark))
    }

    return MarkdownRenderConfig(
        baseFontSize = fontSize.markdownSp.sp,
        fontFamily = appFont.fontFamily,
        lineHeightMultiplier = lineSpacing.multiplier,
        readingColors = null,
        highlightsBuilder = highlightsBuilder,
    )
}

/** 链接处理：优先将文内锚点与相对路径交给 onInternalLink，其余外链通过 Custom Tabs 打开。 */
@Composable
internal fun rememberMarkdownUriHandler(
    onInternalLink: (String) -> Boolean = { false },
): UriHandler {
    val context = LocalContext.current
    val currentOnInternalLink = androidx.compose.runtime.rememberUpdatedState(onInternalLink)
    return remember {
        object : UriHandler {
            override fun openUri(uri: String) {
                val trimmed = uri.trim()
                val isExternal = trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) ||
                    trimmed.startsWith("mailto:", ignoreCase = true) ||
                    trimmed.startsWith("tel:", ignoreCase = true)
                if (!isExternal && currentOnInternalLink.value(trimmed)) {
                    return
                }
                try {
                    CustomTabsIntent.Builder()
                        .setShowTitle(true)
                        .build()
                        .launchUrl(context, Uri.parse(trimmed))
                } catch (_: ActivityNotFoundException) {
                    // No browser available
                }
            }
        }
    }
}

private fun trackedHeading(
    headings: List<TocHeading>,
    onHeadingPositioned: (Int, Int) -> Unit,
    style: @Composable (MarkdownComponentModel) -> TextStyle,
): MarkdownComponent = { model ->
    val offset = model.node.startOffset
    val headingIdx = headings.indexOfFirst { it.sourceOffset == offset }
    val resolvedStyle = style(model)
    Box(
        modifier = if (headingIdx >= 0) {
            Modifier.onGloballyPositioned { coords ->
                onHeadingPositioned(headingIdx, coords.positionInRoot().y.toInt())
            }
        } else {
            Modifier
        }
    ) {
        MarkdownHeader(
            content = model.content,
            node = model.node,
            style = resolvedStyle,
        )
    }
}

/** 判断段落是否为「独立图片段」（仅含一个图片节点 + 空白/EOL）。 */
private fun standaloneImageNode(node: ASTNode): ASTNode? {
    val meaningful = node.children.filter {
        it.type != MarkdownTokenTypes.WHITE_SPACE && it.type != MarkdownTokenTypes.EOL
    }
    return meaningful.singleOrNull()?.takeIf { it.type == MarkdownElementTypes.IMAGE }
}

/** 递归查找首个指定类型的子节点（MMR 的同名工具是 internal，这里自行实现）。 */
private fun ASTNode.findRecursive(type: org.intellij.markdown.IElementType): ASTNode? {
    if (this.type == type) return this
    return children.firstNotNullOfOrNull { it.findRecursive(type) }
}

/** 从 CODE_FENCE 节点提取纯代码正文（剥离首尾围栏行）。 */
internal fun extractFenceCodeText(content: String, node: ASTNode): String {
    val raw = node.getTextInNode(content).toString()
    val lines = raw.lines()
    if (lines.size <= 2) return ""
    val first = lines.first().trimStart()
    val last = lines.last().trim()
    val hasOpenFence = first.startsWith("```") || first.startsWith("~~~")
    val hasCloseFence = last.startsWith("```") || last.startsWith("~~~")
    val startIdx = if (hasOpenFence) 1 else 0
    val endIdx = if (hasCloseFence && lines.size > startIdx + 1) lines.size - 1 else lines.size
    return lines.subList(startIdx, endIdx).joinToString("\n")
}

/** 从 CODE_FENCE 节点提取语言标识。 */
private fun extractFenceLanguage(content: String, node: ASTNode): String {
    val langNode = node.children.firstOrNull { it.type == MarkdownTokenTypes.FENCE_LANG }
    return langNode?.getTextInNode(content)?.toString()?.trim().orEmpty()
}

/** 带语言标签和一键复制按钮的代码块头部。 */
@Composable
private fun CodeBlockHeader(
    language: String,
    codeText: String,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember(codeText) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = language.ifBlank { "CODE" }.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipData.newPlainText("code", codeText).toClipEntry()
                        )
                        copied = true
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.Copy,
                contentDescription = "复制代码",
                tint = if (copied) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (copied) "已复制" else "复制",
                style = MaterialTheme.typography.labelSmall,
                color = if (copied) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 共享的 MMR 组件覆写：独立图片段（含相对路径解析）+ Callout + 代码高亮与复制 + 标题位置追踪。 */
internal fun markdownRenderingComponents(
    highlightsBuilder: Highlights.Builder,
    headings: List<TocHeading>,
    onHeadingPositioned: (Int, Int) -> Unit,
    documentUri: Uri? = null,
): MarkdownComponents = markdownComponents(
    paragraph = { model ->
        // MMR 0.39 的段落组件只渲染文本，独立图片会被吞掉；
        // 这里拦截「独立图片段」，支持相对路径本地图片解析，用 coil2 渲染并支持点击全屏
        val imageNode = standaloneImageNode(model.node)
        val rawUrl = imageNode
            ?.findRecursive(MarkdownElementTypes.LINK_DESTINATION)
            ?.getUnescapedTextInNode(model.content)
        if (imageNode != null && rawUrl != null) {
            val resolvedUrl = remember(rawUrl, documentUri) {
                HtmlRenderRepository.resolveLocalImageUrl(rawUrl, documentUri)
            }
            var showViewer by remember { mutableStateOf(false) }
            AsyncImage(
                model = resolvedUrl,
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showViewer = true },
            )
            if (showViewer) {
                ImageViewerDialog(
                    imageUrl = resolvedUrl,
                    onDismiss = { showViewer = false },
                )
            }
        } else {
            MarkdownParagraph(content = model.content, node = model.node)
        }
    },
    blockQuote = { model ->
        val rawQuote = model.node.getTextInNode(model.content).toString()
        val callout = remember(rawQuote) { parseCallout(rawQuote) }
        if (callout != null) {
            CalloutBlock(callout = callout)
        } else {
            MarkdownBlockQuote(
                content = model.content,
                node = model.node,
                style = model.typography.quote,
            )
        }
    },
    checkbox = { model ->
        // markdown-jvm 0.7.3 把 `- [x]` 解析为 LIST_ITEM 下的 CHECK_BOX token（不经过内联
        // 文本遍历），MMR 默认渲染为裸 "x" 文本；这里替换为纸感勾选框 glyph。
        // 兜底用节点原文：识别失败时保留原貌，不误标勾选状态
        Text(
            text = taskMarkGlyph(model.content, model.node)
                ?: model.node.getTextInNode(model.content).toString(),
            style = model.typography.text,
        )
    },
    codeFence = { model ->
        val lang = extractFenceLanguage(model.content, model.node)
        val codeText = extractFenceCodeText(model.content, model.node)
        Column(modifier = Modifier.fillMaxWidth()) {
            CodeBlockHeader(language = lang, codeText = codeText)
            MarkdownHighlightedCodeFence(
                content = model.content,
                node = model.node,
                highlightsBuilder = highlightsBuilder,
                showHeader = false,
            )
        }
    },
    codeBlock = { model ->
        val codeText = model.node.getTextInNode(model.content).toString()
        Column(modifier = Modifier.fillMaxWidth()) {
            CodeBlockHeader(language = "", codeText = codeText)
            MarkdownHighlightedCodeBlock(
                content = model.content,
                node = model.node,
                highlightsBuilder = highlightsBuilder,
                showHeader = false,
            )
        }
    },
    heading1 = trackedHeading(headings, onHeadingPositioned) { it.typography.h1 },
    heading2 = trackedHeading(headings, onHeadingPositioned) { it.typography.h2 },
    heading3 = trackedHeading(headings, onHeadingPositioned) { it.typography.h3 },
    heading4 = trackedHeading(headings, onHeadingPositioned) { it.typography.h4 },
    heading5 = trackedHeading(headings, onHeadingPositioned) { it.typography.h5 },
    heading6 = trackedHeading(headings, onHeadingPositioned) { it.typography.h6 },
)

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    headings: List<TocHeading> = emptyList(),
    onHeadingPositioned: (index: Int, yPosition: Int) -> Unit = { _, _ -> },
    onInternalLink: (String) -> Boolean = { false },
    documentUri: Uri? = null,
    searchQuery: String = "",
    activeMatchOffset: Int = -1,
    matchHighlightColor: Color = Color.Transparent,
    currentMatchHighlightColor: Color = Color.Transparent,
) {
    val config = rememberMarkdownRenderConfig(themeViewModel)
    val uriHandler = rememberMarkdownUriHandler(onInternalLink = onInternalLink)
    // MMR 内联遍历对 INLINE_MATH/BLOCK_MATH 无兜底（公式内容静默消失）；
    // 必须经参数显式传入 annotator——m3 Markdown 会无条件重新 provide
    // LocalMarkdownAnnotator，外层 provider 会被遮蔽失效
    val mathAnnotator = remember(searchQuery, activeMatchOffset, matchHighlightColor, currentMatchHighlightColor) {
        markdownMathAnnotator(
            searchQuery = searchQuery,
            activeMatchOffset = activeMatchOffset,
            matchHighlightColor = matchHighlightColor,
            currentMatchHighlightColor = currentMatchHighlightColor,
        )
    }

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        SelectionContainer {
            Markdown(
                content = markdown,
                modifier = modifier.padding(horizontal = 16.dp),
                colors = appMarkdownColor(config.readingColors),
                typography = appMarkdownTypography(
                    baseFontSize = config.baseFontSize,
                    fontFamily = config.fontFamily,
                    lineHeightMultiplier = config.lineHeightMultiplier,
                ),
                padding = appMarkdownPadding(),
                dimens = appMarkdownDimens(),
                annotator = mathAnnotator,
                components = markdownRenderingComponents(
                    highlightsBuilder = config.highlightsBuilder,
                    headings = headings,
                    onHeadingPositioned = onHeadingPositioned,
                    documentUri = documentUri,
                ),
            )
        }
    }
}
