package com.peng.markdownviewer.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.LineSpacing
import com.peng.markdownviewer.ui.theme.AppHaptics
import com.peng.markdownviewer.ui.theme.AppMotion
import com.peng.markdownviewer.ui.theme.AppShapes
import com.peng.markdownviewer.ui.theme.pressScale
import kotlin.math.roundToInt

/**
 * 滑动胶囊分段控件（方案 B 全局统一分段语言，spec: docs/design-system.md）：
 * 中性胶囊槽底 + 真实按宽度与偏移弹簧滑移的 primary 实底指示块。
 */
@Composable
fun <T> PillSegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    labelFontFamily: ((T) -> FontFamily?)? = null,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val itemBounds = remember(options) { mutableStateMapOf<Int, Pair<Int, Int>>() }
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val activeBound = itemBounds[selectedIndex]

    val indicatorOffsetX by animateDpAsState(
        targetValue = with(density) { (activeBound?.first ?: 0).toDp() },
        animationSpec = AppMotion.springSnappy(),
        label = "pillOffset",
    )
    val indicatorWidth by animateDpAsState(
        targetValue = with(density) { (activeBound?.second ?: 0).toDp() },
        animationSpec = AppMotion.springSnappy(),
        label = "pillWidth",
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(3.dp),
    ) {
        if (activeBound != null && activeBound.second > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                    .width(indicatorWidth)
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, (value, label) ->
                val active = value == selected
                val textColor by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = AppMotion.springStandard(),
                    label = "pillTextColor",
                )
                val itemInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .pressScale(itemInteraction, targetScale = 0.94f)
                        .clip(RoundedCornerShape(50))
                        .onGloballyPositioned { coords ->
                            val x = coords.positionInParent().x.roundToInt()
                            val w = coords.size.width
                            val prev = itemBounds[index]
                            if (prev == null || prev.first != x || prev.second != w) {
                                itemBounds[index] = x to w
                            }
                        }
                        .clickable(
                            interactionSource = itemInteraction,
                            indication = null,
                        ) {
                            if (!active) {
                                AppHaptics.tick(view)
                                onSelect(value)
                            }
                        }
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = labelFontFamily?.invoke(value),
                        color = textColor,
                        maxLines = 1,
                    )
                }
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
    PillSegmentedRow(
        options = listOf(
            AppFont.SERIF to "衬线",
            AppFont.SANS_SERIF to "无衬线",
            AppFont.MONOSPACE to "等宽",
        ),
        selected = appFont,
        onSelect = onFontChange,
        modifier = modifier,
        labelFontFamily = { font ->
            when (font) {
                AppFont.SERIF -> FontFamily.Serif
                AppFont.MONOSPACE -> FontFamily.Monospace
                else -> null
            }
        },
    )
}

@Composable
fun FontSizeSlider(
    fontSize: FontSize,
    onFontSizeChange: (FontSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = FontSize.entries
    val currentIndex = entries.indexOf(fontSize)
    val haptic = LocalHapticFeedback.current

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
                val next = entries[index]
                if (next != fontSize) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFontSizeChange(next)
                }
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

@Composable
fun LineSpacingSelectionRow(
    lineSpacing: LineSpacing,
    onLineSpacingChange: (LineSpacing) -> Unit,
    modifier: Modifier = Modifier,
) {
    PillSegmentedRow(
        options = LineSpacing.entries.map { it to it.label },
        selected = lineSpacing,
        onSelect = onLineSpacingChange,
        modifier = modifier,
    )
}

/** Aa 阅读设置面板：轻遮罩 + 大圆角底单，调整字号/字体/行距/常亮时上方正文实时可见。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingSettingsSheet(
    fontSize: FontSize,
    appFont: AppFont,
    lineSpacing: LineSpacing,
    keepScreenOn: Boolean,
    onFontSizeChange: (FontSize) -> Unit,
    onFontChange: (AppFont) -> Unit,
    onLineSpacingChange: (LineSpacing) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = AppShapes.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        scrimColor = Color.Black.copy(alpha = 0.16f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            FontSizeSlider(fontSize = fontSize, onFontSizeChange = onFontSizeChange)
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 14.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "字体",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FontSelectionRow(appFont = appFont, onFontChange = onFontChange)
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 14.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "行距",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LineSpacingSelectionRow(
                    lineSpacing = lineSpacing,
                    onLineSpacingChange = onLineSpacingChange,
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 14.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "保持屏幕常亮",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Switch(
                    checked = keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}
