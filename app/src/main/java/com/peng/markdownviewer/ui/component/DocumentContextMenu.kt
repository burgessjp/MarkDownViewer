package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * 分组的文档 context menu。标题区显示文件名，下方按 [sections] 分组排列操作，
 * 组间用分隔线。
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
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            maxLines = 1,
        )
        sections.forEachIndexed { index, section ->
            if (index > 0) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            section.items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    leadingIcon = item.icon?.let {
                        {
                            Icon(
                                it,
                                contentDescription = null,
                                tint = item.tint ?: MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    onClick = {
                        onDismiss()
                        item.onClick()
                    },
                )
            }
        }
    }
}

data class DocumentMenuSection(val items: List<DocumentMenuItem>)

data class DocumentMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val tint: Color? = null,
    val onClick: () -> Unit,
)
