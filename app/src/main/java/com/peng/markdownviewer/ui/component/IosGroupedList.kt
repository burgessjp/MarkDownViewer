package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        content = content,
    )
}

@Composable
fun IosGroupedItem(
    showDivider: Boolean = true,
    dividerIndent: Float = 44f,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = dividerIndent.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
    val modifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun IosFileIcon(
    icon: @Composable () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

/**
 * Standardized document icon: vector glyph + tinted rounded-square background,
 * resolved from the file extension. Single source of truth for all list items —
 * replaces the per-call-site emoji/vector divergence.
 */
@Composable
fun IosDocumentIcon(
    fileName: String,
    modifier: Modifier = Modifier,
) {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val (icon, tint) = when (ext) {
        "pdf" -> AppIcons.FilePdf to MaterialTheme.colorScheme.error
        "md", "markdown", "mdown", "mkd", "txt" -> AppIcons.FileText to MaterialTheme.colorScheme.primary
        else -> AppIcons.FileText to MaterialTheme.colorScheme.onSurfaceVariant
    }
    IosFileIcon(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        },
        backgroundColor = tint.copy(alpha = 0.1f),
        modifier = modifier,
    )
}

@Composable
fun IosChevron() {
    Icon(
        imageVector = AppIcons.CaretRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 6.dp),
    )
}
