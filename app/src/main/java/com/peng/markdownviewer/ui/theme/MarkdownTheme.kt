package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownColors
import com.mikepenz.markdown.model.MarkdownDimens
import com.mikepenz.markdown.model.MarkdownPadding
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownPadding

@Composable
fun appMarkdownColor(readingColors: ReadingColors? = null): MarkdownColors {
    val themeText = MaterialTheme.colorScheme.onBackground
    val themeCodeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    return markdownColor(
        text = readingColors?.onBackground ?: themeText,
        codeBackground = readingColors?.codeBackground ?: themeCodeBg,
        inlineCodeBackground = readingColors?.codeBackground ?: themeCodeBg,
        dividerColor = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun appMarkdownTypography(
    baseFontSize: TextUnit = 15.sp,
    fontFamily: FontFamily = FontFamily.Serif,
    lineHeightMultiplier: Float = 1.55f,
): MarkdownTypography {
    val scale = baseFontSize.value / 15f
    return markdownTypography(
        h1 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp * scale, lineHeight = 32.sp * scale),
        h2 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 21.sp * scale, lineHeight = 29.sp * scale),
        h3 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp * scale, lineHeight = 26.sp * scale),
        h4 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp * scale, lineHeight = 24.sp * scale),
        h5 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp * scale, lineHeight = 22.sp * scale),
        h6 = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp * scale, lineHeight = 21.sp * scale),
        text = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
        code = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, fontSize = 13.sp * scale, lineHeight = 19.sp * scale),
        inlineCode = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, fontSize = 13.sp * scale, lineHeight = 19.sp * scale),
        paragraph = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
        quote = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
        ordered = TextStyle(fontFamily = fontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
        bullet = TextStyle(fontFamily = fontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
        list = TextStyle(fontFamily = fontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * lineHeightMultiplier),
    )
}

@Composable
fun appMarkdownPadding(): MarkdownPadding = markdownPadding(
    block = 4.dp,
    list = 4.dp,
    listItemTop = 4.dp,
    listItemBottom = 4.dp,
    listIndent = 8.dp,
)

@Composable
fun appMarkdownDimens(): MarkdownDimens = markdownDimens(
    dividerThickness = 1.dp,
    codeBackgroundCornerSize = 12.dp,
    blockQuoteThickness = 3.dp,
)
