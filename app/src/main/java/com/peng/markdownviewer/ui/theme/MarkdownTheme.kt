package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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

val BlockQuoteColorLight = Color(0xFF2AABEE)
val BlockQuoteColorDark = Color(0xFF6EC6F5)

@Composable
fun appMarkdownColor(isDark: Boolean): MarkdownColors = markdownColor(
    text = MaterialTheme.colorScheme.onBackground,
    codeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
    inlineCodeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
    dividerColor = MaterialTheme.colorScheme.outlineVariant,
)

@Composable
fun appMarkdownTypography(baseFontSize: TextUnit = 16.sp): MarkdownTypography {
    val scale = baseFontSize.value / 16f
    return markdownTypography(
        h1 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp * scale, lineHeight = 36.sp * scale),
        h2 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp * scale, lineHeight = 32.sp * scale),
        h3 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp * scale, lineHeight = 28.sp * scale),
        h4 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp * scale, lineHeight = 26.sp * scale),
        h5 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp * scale, lineHeight = 24.sp * scale),
        h6 = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp * scale, lineHeight = 22.sp * scale),
        text = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
        code = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, fontSize = 14.sp * scale, lineHeight = 20.sp * scale),
        inlineCode = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Normal, fontSize = 14.sp * scale, lineHeight = 20.sp * scale),
        paragraph = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
        quote = TextStyle(fontFamily = SerifFontFamily, fontWeight = FontWeight.Normal, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
        ordered = TextStyle(fontFamily = SerifFontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
        bullet = TextStyle(fontFamily = SerifFontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
        list = TextStyle(fontFamily = SerifFontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5f),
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
