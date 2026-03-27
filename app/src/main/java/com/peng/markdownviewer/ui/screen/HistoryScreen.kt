package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import com.peng.markdownviewer.ui.component.GlassTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class DragAnchors { Start, End }

@Composable
private fun DeleteBackground(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0xFFE53935))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "删除",
                tint = Color.White
            )
            Text(
                text = "删除",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SwipeableHistoryItem(
    record: HistoryEntity,
    onClick: () -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    expandedUri: String?,
    onExpandedChange: (String?) -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    val density = LocalDensity.current
    val actionSizePx = with(density) { 72.dp.toPx() }
    val scope = rememberCoroutineScope()

    val anchoredDraggableState = remember {
        AnchoredDraggableState(
            initialValue = DragAnchors.Start,
            anchors = DraggableAnchors {
                DragAnchors.Start at 0f
                DragAnchors.End at -actionSizePx
            },
            positionalThreshold = { distance -> distance * 0.5f },
            velocityThreshold = { with(density) { 125.dp.toPx() } },
            snapAnimationSpec = tween(),
            decayAnimationSpec = exponentialDecay()
        )
    }

    // Auto-close when another item is expanded
    LaunchedEffect(expandedUri) {
        if (expandedUri != record.uri && anchoredDraggableState.currentValue == DragAnchors.End) {
            anchoredDraggableState.animateTo(DragAnchors.Start)
        }
    }

    // Notify parent when this item expands or closes
    LaunchedEffect(anchoredDraggableState.currentValue) {
        when (anchoredDraggableState.currentValue) {
            DragAnchors.End -> onExpandedChange(record.uri)
            DragAnchors.Start -> if (expandedUri == record.uri) onExpandedChange(null)
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = shrinkVertically(animationSpec = tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Background: delete button, right-aligned
            DeleteBackground(
                onClick = {
                    visible = false
                    scope.launch {
                        delay(300)
                        onDelete(record)
                    }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(72.dp)
                    .fillMaxHeight()
            )

            // Foreground: history item
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(anchoredDraggableState.requireOffset().roundToInt(), 0) }
                    .anchoredDraggable(anchoredDraggableState, Orientation.Horizontal)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable {
                        if (anchoredDraggableState.currentValue == DragAnchors.End) {
                            scope.launch { anchoredDraggableState.animateTo(DragAnchors.Start) }
                        } else {
                            onClick()
                        }
                    }
            ) {
                HistoryItem(record = record)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyRecords: List<HistoryEntity>,
    onOpenRecord: (HistoryEntity) -> Unit,
    onDeleteRecord: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    var expandedUri by remember { mutableStateOf<String?>(null) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空历史记录") },
            text = { Text("确定要清空所有历史记录吗？") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    showClearDialog = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = { Text("历史记录") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (historyRecords.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "清空全部"
                            )
                        }
                    }
                },
            )
        }
    ) { paddingValues ->
        if (historyRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无历史记录",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(historyRecords, key = { it.id }) { record ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        SwipeableHistoryItem(
                            record = record,
                            onClick = { onOpenRecord(record) },
                            onDelete = onDeleteRecord,
                            expandedUri = expandedUri,
                            onExpandedChange = { expandedUri = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItem(
    record: HistoryEntity
) {
    val context = LocalContext.current
    val extension = record.fileName.substringAfterLast('.', "").lowercase()
    val (icon, iconTint) = when (extension) {
        "md", "markdown", "mdown", "mkd" -> Icons.Rounded.Description to MaterialTheme.colorScheme.primary
        "pdf" -> Icons.Rounded.PictureAsPdf to Color(0xFFE53935)
        else -> Icons.AutoMirrored.Rounded.TextSnippet to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.fileSize > 0) {
                    Text(
                        text = Formatter.formatShortFileSize(context, record.fileSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = DateUtils.getRelativeTimeSpanString(
                        record.timestamp,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
