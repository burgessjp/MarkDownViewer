package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.ui.component.GradientButton
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosChevron
import com.peng.markdownviewer.ui.component.IosFileIcon
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.component.IosLargeTitleAppBar

@Composable
fun HomeScreen(
    onOpenFile: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    recentRecords: List<HistoryEntity> = emptyList(),
    onOpenRecord: (HistoryEntity) -> Unit = {}
) {
    Scaffold(
        topBar = {
            IosLargeTitleAppBar(
                sectionLabel = "",
                title = "MD Viewer",
                applyStatusBarPadding = false,
                actions = {
                    IconButton(onClick = onNavigateToLibrary) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "文档库",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        if (recentRecords.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MD",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "轻量级 Markdown 查看器",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(48.dp))

                GradientButton(
                    text = "打开文件",
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(40.dp))

                Text(
                    text = "MD",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "轻量级 Markdown 查看器",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(32.dp))

                GradientButton(
                    text = "打开文件",
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                )

                Spacer(modifier = Modifier.height(24.dp))

                // "最近打开" section — iOS grouped list style
                IosSectionHeader(
                    title = "最近打开",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )

                IosGroupedCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    recentRecords.forEachIndexed { index, record ->
                        IosGroupedItem(
                            showDivider = index > 0,
                            onClick = { onOpenRecord(record) },
                        ) {
                            val ext = record.fileName.substringAfterLast('.', "").lowercase()
                            val bgColor = when (ext) {
                                "pdf" -> Color(0xFFFF3B30).copy(alpha = 0.1f)
                                "md", "markdown", "txt" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                else -> Color(0xFF8E8E93).copy(alpha = 0.1f)
                            }
                            IosFileIcon(
                                icon = {
                                    Text(
                                        text = when (ext) {
                                            "pdf" -> "📑"
                                            else -> "📄"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                backgroundColor = bgColor,
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {
                                Text(
                                    text = record.fileName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                )
                                Text(
                                    text = record.timestamp.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IosChevron()
                        }
                    }
                }

                if (recentRecords.size >= 3) {
                    TextButton(
                        onClick = onNavigateToLibrary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("查看全部")
                    }
                }
            }
        }
    }
}
