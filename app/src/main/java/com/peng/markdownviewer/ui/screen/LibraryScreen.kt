package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagEntity
import com.peng.markdownviewer.viewmodel.DocumentWithTags
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.component.IosLargeTitleAppBar
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosFileIcon
import com.peng.markdownviewer.ui.component.IosChevron
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel,
    onOpenRecord: (HistoryEntity) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val documents by libraryViewModel.documents.collectAsState()
    val allTags by libraryViewModel.allTags.collectAsState()
    val selectedTagIds by libraryViewModel.selectedTagIds.collectAsState()
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val showFavoritesOnly by libraryViewModel.showFavoritesOnly.collectAsState()

    var showClearDialog by remember { mutableStateOf(false) }
    var tagSheetDocument by remember { mutableStateOf<DocumentWithTags?>(null) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空所有记录") },
            text = { Text("确定要删除所有历史记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    libraryViewModel.deleteAll()
                    showClearDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            }
        )
    }

    if (tagSheetDocument != null) {
        TagManagementSheet(
            documentWithTags = tagSheetDocument!!,
            allTags = allTags,
            onDismiss = { tagSheetDocument = null },
            onToggleTag = { docId, tagId, hasTag ->
                if (hasTag) {
                    libraryViewModel.removeTagFromDocument(docId, tagId)
                } else {
                    libraryViewModel.addTagToDocument(docId, tagId)
                }
            },
            onCreateTag = { name, color ->
                libraryViewModel.createTag(name, color)
            }
        )
    }

    Scaffold(
        topBar = {
            IosInlineAppBar(
                title = "文档库",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {

        // 2. Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { libraryViewModel.setSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("搜索文档...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { libraryViewModel.setSearchQuery("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清除搜索"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Filter chips: 全部 / 收藏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showFavoritesOnly,
                onClick = {
                    if (showFavoritesOnly) libraryViewModel.toggleFavoritesFilter()
                },
                label = { Text("全部") },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
            )
            FilterChip(
                selected = showFavoritesOnly,
                onClick = {
                    if (!showFavoritesOnly) libraryViewModel.toggleFavoritesFilter()
                },
                label = { Text("收藏") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
            )
        }

        // 4. Tag filter chips
        if (allTags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTags.forEach { tag ->
                    val isSelected = tag.id in selectedTagIds
                    FilterChip(
                        selected = isSelected,
                        onClick = { libraryViewModel.toggleTagFilter(tag.id) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(tag.color), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tag.name)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 5. Document list or empty state
        if (documents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无文档",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            IosGroupedCard(
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                documents.forEachIndexed { index, docWithTags ->
                    val context = LocalContext.current
                    IosGroupedItem(
                        showDivider = index > 0,
                        onClick = { onOpenRecord(docWithTags.document) },
                    ) {
                        val record = docWithTags.document
                        val ext = record.fileName.substringAfterLast('.', "").lowercase()
                        val bgColor = when (ext) {
                            "pdf" -> Color(0xFFFF3B30).copy(alpha = 0.1f)
                            "md", "markdown", "txt" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else -> Color(0xFF8E8E93).copy(alpha = 0.1f)
                        }
                        IosFileIcon(
                            icon = {
                                Text(
                                    text = when (ext) { "pdf" -> "📑" else -> "📄" },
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
                            val sizeStr = if (record.fileSize > 0) {
                                Formatter.formatShortFileSize(context, record.fileSize)
                            } else ""
                            val timeStr = DateUtils.getRelativeTimeSpanString(
                                record.timestamp,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS
                            ).toString()
                            Text(
                                text = if (sizeStr.isNotEmpty()) "$sizeStr · $timeStr" else timeStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IosChevron()
                    }
                }
            }
        }
        }
    }
}

// --- Swipe-to-delete components ---

private enum class LibraryDragAnchors { Start, End }

@Composable
private fun DeleteBackground(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFF3B30))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "删除",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("删除", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SwipeableLibraryItem(
    docWithTags: DocumentWithTags,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLongPress: () -> Unit,
    expandedUri: String?,
    onExpandedChange: (String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val actionWidth = with(density) { 72.dp.toPx() }
    var isRemoving by remember { mutableStateOf(false) }
    val record = docWithTags.document

    val state = remember(record.uri) {
        AnchoredDraggableState(
            initialValue = LibraryDragAnchors.Start,
            positionalThreshold = { it * 0.5f },
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            snapAnimationSpec = tween(),
            decayAnimationSpec = exponentialDecay(),
            anchors = DraggableAnchors {
                LibraryDragAnchors.Start at 0f
                LibraryDragAnchors.End at -actionWidth
            }
        )
    }

    LaunchedEffect(expandedUri) {
        if (expandedUri != record.uri && state.currentValue == LibraryDragAnchors.End) {
            state.animateTo(LibraryDragAnchors.Start)
        }
    }

    LaunchedEffect(state.currentValue) {
        if (state.currentValue == LibraryDragAnchors.End) {
            onExpandedChange(record.uri)
        }
    }

    AnimatedVisibility(
        visible = !isRemoving,
        exit = shrinkVertically(tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            DeleteBackground(
                onClick = {
                    isRemoving = true
                    scope.launch {
                        delay(300)
                        onDelete()
                    }
                }
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(state.requireOffset().roundToInt(), 0) }
                    .anchoredDraggable(state, Orientation.Horizontal)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongPress
                    )
            ) {
                LibraryItem(
                    docWithTags = docWithTags,
                    onToggleFavorite = onToggleFavorite
                )
            }
        }
    }
}

@Composable
private fun LibraryItem(
    docWithTags: DocumentWithTags,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val record = docWithTags.document
    val tags = docWithTags.tags
    val ext = record.fileName.substringAfterLast('.', "").lowercase()
    val (icon, iconTint) = when (ext) {
        "md", "markdown", "mdown", "mkd" -> Icons.Rounded.Description to MaterialTheme.colorScheme.primary
        "pdf" -> Icons.Rounded.PictureAsPdf to Color(0xFFFF3B30)
        else -> Icons.AutoMirrored.Rounded.TextSnippet to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // File type icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconTint.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))

        // File name + metadata + tag chips
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row {
                if (record.fileSize > 0) {
                    Text(
                        text = Formatter.formatShortFileSize(context, record.fileSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = " · ",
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
            // Tag chips
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayTags = tags.take(2)
                    val remaining = tags.size - displayTags.size
                    displayTags.forEach { tag ->
                        val tagColor = Color(tag.color)
                        Surface(
                            color = tagColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = tagColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (remaining > 0) {
                        Text(
                            text = "+$remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Favorite button
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (record.isFavorited) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = if (record.isFavorited) "取消收藏" else "收藏",
                tint = if (record.isFavorited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// --- Tag management bottom sheet ---

private val TAG_COLORS = listOf(
    0xFFFF3B30.toInt(), // Red
    0xFFFB8C00.toInt(), // Orange
    0xFFFDD835.toInt(), // Yellow
    0xFF43A047.toInt(), // Green
    0xFF1E88E5.toInt(), // Blue
    0xFF8E24AA.toInt(), // Purple
    0xFF00ACC1.toInt(), // Cyan
    0xFF6D4C41.toInt()  // Brown
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagManagementSheet(
    documentWithTags: DocumentWithTags,
    allTags: List<TagEntity>,
    onDismiss: () -> Unit,
    onToggleTag: (documentId: Long, tagId: Long, hasTag: Boolean) -> Unit,
    onCreateTag: (name: String, color: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    var showNewTagInput by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(TAG_COLORS.first()) }
    val documentTagIds = remember(documentWithTags.tags) {
        documentWithTags.tags.map { it.id }.toSet()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "管理标签",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Existing tags with checkboxes
            allTags.forEach { tag ->
                val hasTag = tag.id in documentTagIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onToggleTag(documentWithTags.document.id, tag.id, hasTag)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = hasTag,
                        onCheckedChange = {
                            onToggleTag(documentWithTags.document.id, tag.id, hasTag)
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(Color(tag.color), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            if (showNewTagInput) {
                // New tag creation inline
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("标签名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Color picker row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TAG_COLORS.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .then(
                                    if (color == selectedColor) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = {
                        showNewTagInput = false
                        newTagName = ""
                    }) { Text("取消") }
                    TextButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                onCreateTag(newTagName.trim(), selectedColor)
                                newTagName = ""
                                showNewTagInput = false
                            }
                        },
                        enabled = newTagName.isNotBlank()
                    ) { Text("创建") }
                }
            } else {
                TextButton(
                    onClick = { showNewTagInput = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("新建标签")
                }
            }
        }
    }
}
