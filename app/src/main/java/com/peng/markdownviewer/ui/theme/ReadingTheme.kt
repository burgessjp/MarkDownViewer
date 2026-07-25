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

/**
 * 阅读主题：只作用于阅读面（查看器内容区、长图/HTML 导出），
 * 不影响全局 M3 主题。PAPER 表示跟随全局主题（无覆写）。
 */
enum class ReadingTheme(val label: String, val darkHint: Boolean) {
    PAPER("白纸", false),
    SEPIA("暖纸", false),
    GRAY("雾灰", true),
    BLACK("墨黑", true),
}

/** 解析当前阅读主题的实际配色。PAPER 回落到 M3 colorScheme。 */
@Composable
fun ReadingTheme.resolveColors(): ReadingColors = when (this) {
    ReadingTheme.PAPER -> ReadingColors(
        background = MaterialTheme.colorScheme.background,
        onBackground = MaterialTheme.colorScheme.onBackground,
        codeBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
        link = MaterialTheme.colorScheme.primary,
    )
    ReadingTheme.SEPIA -> ReadingColors(
        background = Color(0xFFF7F3E9),
        onBackground = Color(0xFF3B3226),
        codeBackground = Color(0xFFEDE5D3),
        link = Color(0xFF8C5A00),
    )
    ReadingTheme.GRAY -> ReadingColors(
        background = Color(0xFF1E2022),
        onBackground = Color(0xFFE3E2E6),
        codeBackground = Color(0xFF2A2D31),
        link = Color(0xFFA9C7FF),
    )
    ReadingTheme.BLACK -> ReadingColors(
        background = Color(0xFF000000),
        onBackground = Color(0xFFE3E2E6),
        codeBackground = Color(0xFF16181A),
        link = Color(0xFFA9C7FF),
    )
}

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
