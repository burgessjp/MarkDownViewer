package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 阅读面配色：背景、正文、代码块底、链接色。 */
data class ReadingColors(
    val background: Color,
    val onBackground: Color,
    val codeBackground: Color,
    val link: Color,
)

/** 阅读面跟随应用主题（浅色冷白 / 深色石墨），无独立阅读主题。 */
@Composable
fun readingColors(): ReadingColors = ReadingColors(
    background = MaterialTheme.colorScheme.background,
    onBackground = MaterialTheme.colorScheme.onBackground,
    codeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
    link = MaterialTheme.colorScheme.primary,
)

/** 导出 HTML 用的调色板。 */
fun ReadingColors.toExportPalette(): com.peng.markdownviewer.data.ExportPalette =
    com.peng.markdownviewer.data.ExportPalette(
        background = background.toCssHex(),
        text = onBackground.toCssHex(),
        secondary = onBackground.copy(alpha = 0.7f).toCssHex(),
        codeBackground = codeBackground.toCssHex(),
        link = link.toCssHex(),
    )

private fun Color.toCssHex(): String {
    val r = (red * 255).toInt()
    val g = (green * 255).toInt()
    val b = (blue * 255).toInt()
    return "#%02X%02X%02X".format(r, g, b)
}
