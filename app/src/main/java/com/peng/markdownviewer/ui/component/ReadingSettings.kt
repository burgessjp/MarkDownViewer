package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.ReadingTheme
import com.peng.markdownviewer.ui.theme.resolveColors
import kotlin.math.roundToInt

/** 分段选中态：primary 实底（与页签/FAB/滑杆同一选中语义，全局唯一强调色）。 */
@Composable
fun accentSegmentedColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary,
    activeContentColor = MaterialTheme.colorScheme.onPrimary,
    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun ThemeModeSelector(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        Triple(ThemeMode.SYSTEM, AppIcons.DeviceMobile, "系统"),
        Triple(ThemeMode.LIGHT, AppIcons.Sun, "浅色"),
        Triple(ThemeMode.DARK, AppIcons.Moon, "深色"),
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, icon, label) ->
            SegmentedButton(
                selected = themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = accentSegmentedColors(),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            ) {
                Text(label)
            }
        }
    }
}

@Composable
fun FontSelectionRow(
    appFont: AppFont,
    onFontChange: (AppFont) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fonts = listOf(
        AppFont.SERIF to "衬线",
        AppFont.SANS_SERIF to "无衬线",
        AppFont.MONOSPACE to "等宽",
    )

    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        fonts.forEachIndexed { index, (font, label) ->
            SegmentedButton(
                selected = appFont == font,
                onClick = { onFontChange(font) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = fonts.size),
                colors = accentSegmentedColors(),
            ) {
                Text(
                    text = label,
                    fontFamily = when (font) {
                        AppFont.SERIF -> FontFamily.Serif
                        AppFont.MONOSPACE -> FontFamily.Monospace
                        else -> null
                    },
                )
            }
        }
    }
}

@Composable
fun FontSizeSlider(
    fontSize: FontSize,
    onFontSizeChange: (FontSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = FontSize.entries
    val currentIndex = entries.indexOf(fontSize)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "A",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = currentIndex.toFloat(),
            onValueChange = { value ->
                val index = value.roundToInt().coerceIn(0, entries.lastIndex)
                onFontSizeChange(entries[index])
            },
            valueRange = 0f..(entries.lastIndex).toFloat(),
            steps = entries.size - 2,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = "A",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Aa 阅读设置面板：无标题无分组，色签/字号/字体三行。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsSheet(
    fontSize: FontSize,
    appFont: AppFont,
    readingTheme: ReadingTheme,
    onFontSizeChange: (FontSize) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onReadingThemeChange: (ReadingTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            ReadingThemeRow(readingTheme = readingTheme, onThemeChange = onReadingThemeChange)
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 14.dp),
            )
            FontSizeSlider(fontSize = fontSize, onFontSizeChange = onFontSizeChange)
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 14.dp),
            )
            FontSelectionRow(appFont = appFont, onFontChange = onFontChange)
        }
    }
}

/** 阅读主题四选一：色签即主题，名称进 contentDescription。 */
@Composable
private fun ReadingThemeRow(
    readingTheme: ReadingTheme,
    onThemeChange: (ReadingTheme) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReadingTheme.entries.forEach { theme ->
            val selected = readingTheme == theme
            val colors = theme.resolveColors()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .border(
                        if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        RoundedCornerShape(10.dp),
                    )
                    .semantics { contentDescription = theme.label }
                    .clickable { onThemeChange(theme) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "文",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Serif,
                    color = colors.onBackground,
                )
            }
        }
    }
}
