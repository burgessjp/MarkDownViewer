package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.ReadingTheme
import com.peng.markdownviewer.ui.theme.resolveColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeModeSelector(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val options = listOf(
        Triple(ThemeMode.SYSTEM, AppIcons.DeviceMobile, "跟随系统"),
        Triple(ThemeMode.LIGHT, AppIcons.Sun, "浅色"),
        Triple(ThemeMode.DARK, AppIcons.Moon, "深色"),
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, icon, label) ->
            SegmentedButton(
                selected = themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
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
    onFontChange: (AppFont) -> Unit
) {
    val fonts = listOf(
        Triple(AppFont.SERIF, AppIcons.TextT, "衬线"),
        Triple(AppFont.SANS_SERIF, AppIcons.TextAa, "无衬线"),
        Triple(AppFont.MONOSPACE, AppIcons.Code, "等宽"),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        fonts.forEach { (font, icon, label) ->
            val selected = appFont == font
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onFontChange(font) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun FontSizeSlider(
    fontSize: FontSize,
    onFontSizeChange: (FontSize) -> Unit
) {
    val entries = FontSize.entries
    val currentIndex = entries.indexOf(fontSize)

    Column {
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
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            entries.forEach { size ->
                Text(
                    text = size.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (size == fontSize) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 查看器内的快捷阅读设置面板：主题 / 阅读主题 / 字号 / 字体即时生效，
 * 不用再离开文档进入设置页。与 SettingsScreen 共用同一组控件。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsSheet(
    themeMode: ThemeMode,
    fontSize: FontSize,
    appFont: AppFont,
    readingTheme: ReadingTheme,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (FontSize) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onReadingThemeChange: (ReadingTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "阅读设置",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "主题",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ThemeModeSelector(themeMode = themeMode, onThemeModeChange = onThemeModeChange)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "阅读主题",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ReadingThemeRow(readingTheme = readingTheme, onThemeChange = onReadingThemeChange)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "字号",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FontSizeSlider(fontSize = fontSize, onFontSizeChange = onFontSizeChange)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "字体",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FontSelectionRow(appFont = appFont, onFontChange = onFontChange)
        }
    }
}

/** 阅读主题四选一：色块预览 + 名称。 */
@Composable
private fun ReadingThemeRow(
    readingTheme: ReadingTheme,
    onThemeChange: (ReadingTheme) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReadingTheme.entries.forEach { theme ->
            val selected = readingTheme == theme
            val colors = theme.resolveColors()
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onThemeChange(theme) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.background)
                            .border(
                                BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                RoundedCornerShape(6.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "文",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = theme.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
