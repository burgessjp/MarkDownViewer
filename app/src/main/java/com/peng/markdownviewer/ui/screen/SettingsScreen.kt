package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.BuildConfig
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.ui.component.FontSelectionRow
import com.peng.markdownviewer.ui.component.FontSizeSlider
import com.peng.markdownviewer.ui.component.ThemeModeSelector
import com.peng.markdownviewer.ui.component.accentSegmentedColors
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.brandTitle
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel(),
    onDeleteAll: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {}
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val renderMode by themeViewModel.renderMode.collectAsState()

    var showClearAllDialog by remember { mutableStateOf(false) }
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("清空文档") },
            text = { Text("删除全部文档记录？不可撤销。") },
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", style = MaterialTheme.typography.brandTitle()) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = AppIcons.ArrowLeft,
                            contentDescription = "返回",
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(paddingValues),
        ) {
            SettingsSectionHeader("外观")
            SettingsGroupCard {
                SettingsRow(label = "主题") {
                    ThemeModeSelector(
                        themeMode = themeMode,
                        onThemeModeChange = { themeViewModel.setThemeMode(it) },
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }

            SettingsSectionHeader("排版")
            SettingsGroupCard {
                SettingsRow(label = "字体") {
                    FontSelectionRow(
                        appFont = appFont,
                        onFontChange = { themeViewModel.setAppFont(it) },
                        modifier = Modifier.weight(1.4f),
                    )
                }
                RowDivider()
                SettingsRow(label = "字号") {
                    FontSizeSlider(
                        fontSize = fontSize,
                        onFontSizeChange = { themeViewModel.setFontSize(it) },
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }

            SettingsSectionHeader("渲染")
            SettingsGroupCard {
                SettingsRow(label = "渲染方式") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1.4f)) {
                        RenderMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = mode == renderMode,
                                onClick = { themeViewModel.setRenderMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = RenderMode.entries.size),
                                colors = accentSegmentedColors(),
                            ) { Text(mode.label) }
                        }
                    }
                }
            }

            SettingsSectionHeader("通用")
            SettingsGroupCard {
                SettingsRow(
                    label = "清空文档",
                    labelColor = MaterialTheme.colorScheme.error,
                    onClick = { showClearAllDialog = true },
                )
                RowDivider()
                SettingsRow(
                    label = "开源许可",
                    onClick = onNavigateToLicenses,
                    trailing = {
                        Icon(
                            imageVector = AppIcons.CaretRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }

            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsRow(
    label: String,
    labelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = labelColor,
            modifier = Modifier.padding(end = 16.dp),
        )
        if (content != null) {
            content()
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        trailing?.invoke()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(start = 16.dp),
    )
}
