package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

/**
 * Standardized document icon: outline glyph in muted tint, resolved from the
 * file extension. Single source of truth for all list items.
 */
@Composable
fun DocumentTypeIcon(
    fileName: String,
    modifier: Modifier = Modifier,
) {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val icon = if (ext == "pdf") AppIcons.FilePdf else AppIcons.FileText
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(22.dp),
    )
}
