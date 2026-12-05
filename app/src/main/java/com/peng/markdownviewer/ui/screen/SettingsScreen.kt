package com.peng.markdownviewer.ui.screen

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.BuildConfig
import com.peng.markdownviewer.data.AccentSeed
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.FontSelectionRow
import com.peng.markdownviewer.ui.component.FontSizeSlider
import com.peng.markdownviewer.ui.component.LineSpacingSelectionRow
import com.peng.markdownviewer.ui.component.PillSegmentedRow
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.AppHaptics
import com.peng.markdownviewer.ui.theme.AppMotion
import com.peng.markdownviewer.ui.theme.AppShapes
import com.peng.markdownviewer.ui.theme.LocalAppChromeConfig
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.pressScale
import com.peng.markdownviewer.ui.theme.previewSwatch
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel(),
    onDeleteAll: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {}
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val accentSeed by themeViewModel.accentSeed.collectAsState()
    val pureBlackDark by themeViewModel.pureBlackDark.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val lineSpacing by themeViewModel.lineSpacing.collectAsState()
    val renderMode by themeViewModel.renderMode.collectAsState()
    val mermaidEnabled by themeViewModel.mermaidEnabled.collectAsState()
    val chrome = LocalAppChromeConfig.current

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
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            // 顶部圆形返回钮 + 标题
            val view = LocalView.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val backInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        AppHaptics.tick(view)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .pressScale(backInteraction, targetScale = 0.90f),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 2.dp,
                    interactionSource = backInteraction,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.ArrowLeft,
                            contentDescription = "返回",
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // 外观分组块
            SettingsBlock(title = "外观") {
                SettingsRow(label = "主题") {
                    PillSegmentedRow(
                        options = listOf(
                            ThemeMode.SYSTEM to "系统",
                            ThemeMode.LIGHT to "浅色",
                            ThemeMode.DARK to "深色",
                        ),
                        selected = themeMode,
                        onSelect = { themeViewModel.setThemeMode(it) },
                    )
                }
                RowDivider()
                SettingsRow(
                    label = "主题色",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "低彩度表面，支持动态取色" else "低彩度表面",
                ) {
                    AccentSeedPicker(
                        selected = accentSeed,
                        isDark = chrome.isDark,
                        onSelect = { themeViewModel.setAccentSeed(it) },
                    )
                }
                RowDivider()
                SettingsRow(
                    label = "纯黑深色模式",
                    subtitle = "OLED 屏幕深色底纯黑",
                ) {
                    SettingsSwitch(
                        checked = pureBlackDark,
                        onCheckedChange = { themeViewModel.setPureBlackDark(it) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 排版分组块（带实时预览）
            SettingsBlock(title = "排版") {
                val animatedFontSp by animateFloatAsState(
                    targetValue = fontSize.markdownSp,
                    animationSpec = AppMotion.springSnappy(),
                    label = "previewFontSp",
                )
                val animatedLineHeightSp by animateFloatAsState(
                    targetValue = fontSize.markdownSp * lineSpacing.multiplier,
                    animationSpec = AppMotion.springSnappy(),
                    label = "previewLineHeightSp",
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .animateContentSize(animationSpec = AppMotion.springSnappy()),
                ) {
                    Text(
                        text = "风急天高猿啸哀，渚清沙白鸟飞回。",
                        fontFamily = appFont.fontFamily,
                        fontSize = animatedFontSp.sp,
                        lineHeight = animatedLineHeightSp.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                SettingsRow(label = "字号") {
                    FontSizeSlider(
                        fontSize = fontSize,
                        onFontSizeChange = { themeViewModel.setFontSize(it) },
                        modifier = Modifier.width(176.dp),
                    )
                }
                RowDivider()
                SettingsRow(label = "字体") {
                    FontSelectionRow(
                        appFont = appFont,
                        onFontChange = { themeViewModel.setAppFont(it) },
                    )
                }
                RowDivider()
                SettingsRow(label = "行距") {
                    LineSpacingSelectionRow(
                        lineSpacing = lineSpacing,
                        onLineSpacingChange = { themeViewModel.setLineSpacing(it) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 渲染与数据分组块
            SettingsBlock(title = "渲染与数据") {
                SettingsRow(
                    label = "渲染方式",
                    subtitle = "自动检测公式与内嵌 HTML",
                ) {
                    PillSegmentedRow(
                        options = RenderMode.entries.map { it to it.label },
                        selected = renderMode,
                        onSelect = { themeViewModel.setRenderMode(it) },
                    )
                }
                RowDivider()
                SettingsRow(
                    label = "Mermaid 图表",
                    subtitle = "需联网按需加载，不增加安装包体积",
                ) {
                    SettingsSwitch(
                        checked = mermaidEnabled,
                        onCheckedChange = { themeViewModel.setMermaidEnabled(it) },
                    )
                }
                RowDivider()
                SettingsRow(
                    label = "清空全部文档",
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
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }

            Text(
                text = "Markdown Viewer · v${BuildConfig.VERSION_NAME}",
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
private fun AccentSeedPicker(
    selected: AccentSeed,
    isDark: Boolean,
    onSelect: (AccentSeed) -> Unit,
) {
    val seeds = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                AccentSeed.BLUE,
                AccentSeed.GREEN,
                AccentSeed.AMBER,
                AccentSeed.VIOLET,
                AccentSeed.MONO,
                AccentSeed.DYNAMIC,
            )
        } else {
            listOf(
                AccentSeed.BLUE,
                AccentSeed.GREEN,
                AccentSeed.AMBER,
                AccentSeed.VIOLET,
                AccentSeed.MONO,
            )
        }
    }

    val view = LocalView.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        seeds.forEach { seed ->
            val isSelected = seed == selected
            val interaction = remember(seed) { MutableInteractionSource() }
            if (seed == AccentSeed.DYNAMIC) {
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = tween(180),
                    label = "dynBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "dynText",
                )
                Box(
                    modifier = Modifier
                        .pressScale(interaction, targetScale = 0.90f)
                        .clip(AppShapes.Pill)
                        .background(bg)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (!isSelected) {
                                AppHaptics.tick(view)
                                onSelect(seed)
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "动态",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                    )
                }
            } else {
                val swatch = seed.previewSwatch(isDark)
                val innerPadding by animateDpAsState(
                    targetValue = if (isSelected) 3.dp else 0.dp,
                    animationSpec = AppMotion.springBouncy(),
                    label = "swatchInset",
                )
                val swatchScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = AppMotion.springPop(),
                    label = "swatchScale",
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = swatchScale
                            scaleY = swatchScale
                        }
                        .pressScale(interaction, targetScale = 0.86f)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, swatch, CircleShape)
                            } else Modifier
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (!isSelected) {
                                AppHaptics.tick(view)
                                onSelect(seed)
                            }
                        }
                        .padding(innerPadding)
                        .clip(CircleShape)
                        .background(swatch),
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            AppHaptics.tick(view)
            onCheckedChange(next)
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Composable
private fun SettingsBlock(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = AppShapes.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    subtitle: String? = null,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}
