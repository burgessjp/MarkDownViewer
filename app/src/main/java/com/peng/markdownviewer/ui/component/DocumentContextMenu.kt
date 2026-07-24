package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * iOS 风格的分组文档 context menu。
 *
 * 与默认 Material3 菜单的差异：
 * - 更宽（[MenuWidth]）、更大圆角、更舒展的内边距，匹配 app 的 iOS 分组卡片观感。
 * - 每个操作项的图标带圆角方块衬底 + 功能色（蓝=打开/分享，橙=收藏，紫=标签，红=删除），
 *   取代默认统一灰色图标，更接近 iOS 的彩色操作菜单。
 * - 分隔线更细更淡，组间留白拉开。
 *
 * 菜单弹窗位置由调用方在锚点 composable 上的定位决定（通常放进一个按触摸坐标偏移
 * 过的 Box 里，使弹窗落在用户长按位置附近）。
 */
@Composable
fun DocumentContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    title: String,
    sections: List<DocumentMenuSection>,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MenuCornerRadius),
        modifier = Modifier.width(MenuWidth),
    ) {
        Column(modifier = Modifier.padding(vertical = MenuVerticalPadding)) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = ItemHorizontalPadding),
                )
                Spacer(modifier = Modifier.height(MenuVerticalPadding))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = DividerAlpha),
                    thickness = DividerThickness,
                )
                Spacer(modifier = Modifier.height(SectionSpacing))
            }
            sections.forEachIndexed { index, section ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(SectionSpacing))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = DividerAlpha),
                        thickness = DividerThickness,
                    )
                    Spacer(modifier = Modifier.height(SectionSpacing))
                }
                section.items.forEach { item ->
                    MenuRow(item = item, onClick = {
                        onDismiss()
                        item.onClick()
                    })
                }
            }
        }
    }
}

@Composable
private fun MenuRow(item: DocumentMenuItem, onClick: () -> Unit) {
    val accent = item.accentColor ?: MaterialTheme.colorScheme.primary
    val labelColor = if (item.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ItemHorizontalPadding, vertical = ItemVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItemIconGap),
    ) {
        if (item.icon != null) {
            Box(
                modifier = Modifier
                    .size(ItemIconBoxSize)
                    .clip(RoundedCornerShape(ItemIconBoxCornerRadius))
                    .background(accent.copy(alpha = IconBoxAlpha)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(ItemIconSize),
                )
            }
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
        )
    }
}

data class DocumentMenuSection(val items: List<DocumentMenuItem>)

data class DocumentMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val accentColor: Color? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

// --- 度量常量（dp）---
private val MenuWidth = 176.dp
private val MenuCornerRadius = 14.dp
private val MenuVerticalPadding = 4.dp
private val SectionSpacing = 4.dp
private const val DividerAlpha = 0.08f
private val DividerThickness = 0.5.dp
private val ItemHorizontalPadding = 12.dp
private val ItemVerticalPadding = 8.dp
private val ItemIconGap = 10.dp
private val ItemIconBoxSize = 24.dp
private val ItemIconSize = 14.dp
private val ItemIconBoxCornerRadius = 6.dp
private const val IconBoxAlpha = 0.14f
