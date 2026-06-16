package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel(),
    onDeleteAll: () -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()

    var showClearAllDialog by remember { mutableStateOf(false) }
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("清空全部文档") },
            text = { Text("将删除文档库中所有记录，此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAll()
                    showClearAllDialog = false
                }) {
                    Text("清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) { Text("取消") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IosInlineAppBar(
            title = "设置",
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = AppIcons.ArrowLeft,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // === Appearance Section ===
            SectionTitle("外观")
            SectionSubtitle("自定义编辑器在你设备上的外观。")
            Spacer(modifier = Modifier.height(12.dp))

            IosGroupedCard {
                IosThemeOption(
                    icon = AppIcons.DeviceMobile,
                    label = "跟随系统",
                    selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM) },
                    showDivider = true,
                )
                IosThemeOption(
                    icon = AppIcons.Sun,
                    label = "浅色模式",
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT) },
                    showDivider = true,
                )
                IosThemeOption(
                    icon = AppIcons.Moon,
                    label = "深色模式",
                    selected = themeMode == ThemeMode.DARK,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.DARK) },
                    showDivider = false,
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // === Typography Section ===
            SectionTitle("排版")
            SectionSubtitle("调整阅读体验，让你更舒适。")
            Spacer(modifier = Modifier.height(12.dp))

            // Font preview
            FontPreviewCard(appFont = appFont, fontSize = fontSize)

            Spacer(modifier = Modifier.height(16.dp))

            // Font size slider
            FontSizeSlider(
                fontSize = fontSize,
                onFontSizeChange = { themeViewModel.setFontSize(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Font selection
            FontSelectionRow(
                appFont = appFont,
                onFontChange = { themeViewModel.setAppFont(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // === Danger Zone ===
            SectionTitle("数据")
            Spacer(modifier = Modifier.height(12.dp))

            IosGroupedCard {
                IosGroupedItem(
                    showDivider = false,
                    onClick = { showClearAllDialog = true },
                ) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "清空全部文档",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun IosThemeOption(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean,
) {
    IosGroupedItem(
        showDivider = showDivider,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SectionSubtitle(subtitle: String) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun FontSelectionRow(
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
            val border = if (selected) {
                BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            }

            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = border,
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
private fun FontPreviewCard(appFont: AppFont, fontSize: FontSize) {
    val fontFamily = appFont.fontFamily
    val fontLabel = appFont.displayName + " · " + fontSize.label

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "预览",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 2.sp
            )
            Text(
                text = fontLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "风急天高猿啸哀，\n渚清沙白鸟飞回。",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = fontSize.plainTextSp.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            )
        }
    }
}

@Composable
private fun FontSizeSlider(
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
