package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.ui.component.GlassTopAppBar
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // === Appearance Section ===
            SectionTitle("外观")
            SectionSubtitle("自定义编辑器在你设备上的外观。")
            Spacer(modifier = Modifier.height(12.dp))

            ThemeOptionCard(
                icon = Icons.Rounded.PhoneAndroid,
                label = "跟随系统",
                selected = themeMode == ThemeMode.SYSTEM,
                onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ThemeOptionCard(
                icon = Icons.Rounded.LightMode,
                label = "浅色模式",
                selected = themeMode == ThemeMode.LIGHT,
                onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            ThemeOptionCard(
                icon = Icons.Rounded.DarkMode,
                label = "深色模式",
                selected = themeMode == ThemeMode.DARK,
                onClick = { themeViewModel.setThemeMode(ThemeMode.DARK) }
            )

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

            // Font selection — compact row of 3 cards
            FontSelectionRow(
                appFont = appFont,
                onFontChange = { themeViewModel.setAppFont(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SectionSubtitle(subtitle: String) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun ThemeOptionCard(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun FontSelectionRow(
    appFont: AppFont,
    onFontChange: (AppFont) -> Unit
) {
    val fonts = listOf(
        Triple(AppFont.SERIF, Icons.Rounded.Title, "衬线"),
        Triple(AppFont.SANS_SERIF, Icons.Rounded.TextFields, "无衬线"),
        Triple(AppFont.MONOSPACE, Icons.Rounded.Code, "等宽"),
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
                shape = RoundedCornerShape(12.dp),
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
                        style = MaterialTheme.typography.labelMedium,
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
                style = MaterialTheme.typography.labelSmall,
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
            shape = RoundedCornerShape(12.dp),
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
