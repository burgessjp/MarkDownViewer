package com.peng.markdownviewer.ui.component

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.compose.components.MarkdownComponent
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHeader
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import com.mikepenz.markdown.m3.Markdown
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.theme.appMarkdownColor
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.appMarkdownDimens
import com.peng.markdownviewer.ui.theme.appMarkdownPadding
import com.peng.markdownviewer.ui.theme.appMarkdownTypography
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes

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

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    headings: List<TocHeading> = emptyList(),
    onHeadingPositioned: (index: Int, yPosition: Int) -> Unit = { _, _ -> },
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val highlightsBuilder = remember(isDark) {
        Highlights.Builder().theme(SyntaxThemes.atom(darkMode = isDark))
    }

    val context = LocalContext.current
    val customTabsUriHandler = remember {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    CustomTabsIntent.Builder()
                        .setShowTitle(true)
                        .build()
                        .launchUrl(context, Uri.parse(uri))
                } catch (_: ActivityNotFoundException) {
                    // No browser available
                }
            }
        }
    }

    CompositionLocalProvider(LocalUriHandler provides customTabsUriHandler) {
        SelectionContainer {
            Markdown(
                content = markdown,
                modifier = modifier.padding(horizontal = 16.dp),
                colors = appMarkdownColor(isDark),
                typography = appMarkdownTypography(baseFontSize = fontSize.markdownSp.sp, fontFamily = appFont.fontFamily),
                padding = appMarkdownPadding(),
                dimens = appMarkdownDimens(),
                components = markdownComponents(
                    codeFence = {
                        MarkdownHighlightedCodeFence(
                            content = it.content,
                            node = it.node,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    },
                    codeBlock = {
                        MarkdownHighlightedCodeBlock(
                            content = it.content,
                            node = it.node,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    },
                    heading1 = trackedHeading(headings, onHeadingPositioned) { it.typography.h1 },
                    heading2 = trackedHeading(headings, onHeadingPositioned) { it.typography.h2 },
                    heading3 = trackedHeading(headings, onHeadingPositioned) { it.typography.h3 },
                    heading4 = trackedHeading(headings, onHeadingPositioned) { it.typography.h4 },
                    heading5 = trackedHeading(headings, onHeadingPositioned) { it.typography.h5 },
                    heading6 = trackedHeading(headings, onHeadingPositioned) { it.typography.h6 },
                ),
            )
        }
    }
}
