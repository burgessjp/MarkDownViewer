package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

/**
 * Standardized document icon: vector glyph + tinted rounded-square background,
 * resolved from the file extension. Single source of truth for all list items.
 */
@Composable
fun DocumentTypeIcon(
    fileName: String,
    modifier: Modifier = Modifier,
) {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val (icon, tint) = when (ext) {
        "pdf" -> AppIcons.FilePdf to MaterialTheme.colorScheme.error
        "md", "markdown", "mdown", "mkd", "txt" -> AppIcons.FileText to MaterialTheme.colorScheme.primary
        else -> AppIcons.FileText to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
