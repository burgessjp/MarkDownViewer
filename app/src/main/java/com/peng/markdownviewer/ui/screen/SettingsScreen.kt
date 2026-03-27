package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.ui.component.GlassTopAppBar
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.viewmodel.ThemeViewModel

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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            SectionHeader("主题")

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                val themeOptions = listOf(
                    ThemeMode.SYSTEM to "跟随系统",
                    ThemeMode.LIGHT to "浅色模式",
                    ThemeMode.DARK to "深色模式"
                )
                themeOptions.forEachIndexed { index, (mode, label) ->
                    RadioOption(
                        label = label,
                        selected = themeMode == mode,
                        onClick = { themeViewModel.setThemeMode(mode) }
                    )
                    // No divider — No-Line Rule
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SectionHeader("字体大小")

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                FontSize.entries.forEachIndexed { index, size ->
                    SegmentedButton(
                        selected = fontSize == size,
                        onClick = { themeViewModel.setFontSize(size) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = FontSize.entries.size
                        )
                    ) {
                        Text(size.label)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SectionHeader("字体")

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                AppFont.entries.forEachIndexed { index, font ->
                    SegmentedButton(
                        selected = appFont == font,
                        onClick = { themeViewModel.setAppFont(font) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AppFont.entries.size
                        )
                    ) {
                        Text(font.displayName)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun RadioOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}
