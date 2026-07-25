package com.peng.markdownviewer.ui.screen

import android.content.Intent
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagEntity
import com.peng.markdownviewer.ui.component.DocumentTypeIcon
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.util.groupByDate
import com.peng.markdownviewer.viewmodel.DocumentWithTags
import com.peng.markdownviewer.viewmodel.LibraryEvent
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.SortMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel,
    onOpenRecord: (HistoryEntity) -> Unit,
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val documents by libraryViewModel.documents.collectAsState()
    val allTags by libraryViewModel.allTags.collectAsState()
    val selectedTagIds by libraryViewModel.selectedTagIds.collectAsState()
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val showFavoritesOnly by libraryViewModel.showFavoritesOnly.collectAsState()
    val sortMode by libraryViewModel.sortMode.collectAsState()
    val selectedIds by libraryViewModel.selectedIds.collectAsState()
    val selectionMode by libraryViewModel.selectionMode.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var sortMenuOpened by remember { mutableStateOf(false) }

    // 分享/提示事件
    LaunchedEffect(Unit) {
        libraryViewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.ShareFiles -> {
                    val intent = if (event.uris.size == 1) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = event.mimeType
                            putExtra(Intent.EXTRA_STREAM, event.uris.first())
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    } else {
                        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = event.mimeType
                            putParcelableArrayListExtra(
                                Intent.EXTRA_STREAM,
                                ArrayList(event.uris)
                            )
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    }
                    context.startActivity(Intent.createChooser(intent, "分享文件"))
                }
                is LibraryEvent.Message ->
                    Toast.makeText(context, event.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = selectionMode) { libraryViewModel.clearSelection() }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除文档") },
            text = { Text("确定要删除选中的 ${selectedIds.size} 个文档吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    libraryViewModel.deleteSelected()
                    showDeleteDialog = false
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            },
        )
    }

    if (showTagSheet) {
        val selectedDocs = documents.filter { it.document.id in selectedIds }
        TagSelectionSheet(
            selectedCount = selectedDocs.size,
            allTags = allTags,
            isTagAppliedToAll = { tagId ->
                selectedDocs.isNotEmpty() && selectedDocs.all { dwt -> dwt.tags.any { it.id == tagId } }
            },
            onToggleTag = { tagId, appliedToAll ->
                if (appliedToAll) libraryViewModel.removeTagFromSelected(tagId)
                else libraryViewModel.addTagToSelected(tagId)
            },
            onCreateTag = { name, color -> libraryViewModel.createTag(name, color) },
            onDismiss = { showTagSheet = false },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selectionMode) {
                SelectionTopBar(
                    count = selectedIds.size,
                    onClose = { libraryViewModel.clearSelection() },
                    onSelectAll = { libraryViewModel.selectAll() },
                    onTag = { showTagSheet = true },
                    onFavorite = { libraryViewModel.favoriteSelected() },
                    onShare = { libraryViewModel.shareSelected() },
                    onDelete = { showDeleteDialog = true },
                )
            } else {
                TopAppBar(
                    title = { Text("文档库") },
                    actions = {
                        IconButton(onClick = onOpenFile) {
                            Icon(AppIcons.Plus, contentDescription = "打开文件", tint = MaterialTheme.colorScheme.primary)
                        }
                        Box {
                            IconButton(onClick = { sortMenuOpened = true }) {
                                Icon(AppIcons.DotsThreeVertical, contentDescription = "排序与更多")
                            }
                            DropdownMenu(
                                expanded = sortMenuOpened,
                                onDismissRequest = { sortMenuOpened = false },
                            ) {
                                SortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text("按${sortModeLabel(mode)}排序") },
                                        onClick = {
                                            libraryViewModel.setSortMode(mode)
                                            sortMenuOpened = false
                                        },
                                        trailingIcon = {
                                            if (mode == sortMode) {
                                                Icon(
                                                    AppIcons.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("设置") },
                                    onClick = {
                                        sortMenuOpened = false
                                        onNavigateToSettings()
                                    },
                                    leadingIcon = {
                                        Icon(AppIcons.GearSix, contentDescription = null)
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        // 是否激活了任何筛选：区分"库真空"与"筛选无结果"
        val hasActiveFilter = showFavoritesOnly || selectedTagIds.isNotEmpty() || searchQuery.isNotBlank()
        val isLibraryEmpty = documents.isEmpty() && !hasActiveFilter

        if (isLibraryEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = AppIcons.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "还没有文档\n点右上角「＋」打开文件",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            if (!selectionMode) {
                item {
                    SearchAndFilters(
                        searchQuery = searchQuery,
                        onSearchChange = { libraryViewModel.setSearchQuery(it) },
                        showFavoritesOnly = showFavoritesOnly,
                        onToggleFavorites = { libraryViewModel.toggleFavoritesFilter() },
                        allTags = allTags,
                        selectedTagIds = selectedTagIds,
                        onToggleTag = { libraryViewModel.toggleTagFilter(it) },
                    )
                }
                item {
                    Text(
                        text = "${documents.size} 个文档",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
            }

            if (sortMode == SortMode.TIME) {
                val now = System.currentTimeMillis()
                val grouped = groupByDate(documents.map { it.document.timestamp }, now)
                grouped.forEach { group ->
                    item(key = "header_${group.bucket}") {
                        Text(
                            text = group.bucket.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp),
                        )
                    }
                    val bucketTimestamps = group.timestamps.toSet()
                    val bucketDocs = documents.filter { it.document.timestamp in bucketTimestamps }
                    items(
                        items = bucketDocs,
                        key = { "doc_${it.document.id}" },
                    ) { docWithTags ->
                        DocumentRow(
                            docWithTags = docWithTags,
                            selectionMode = selectionMode,
                            selected = docWithTags.document.id in selectedIds,
                            onClick = {
                                if (selectionMode) {
                                    libraryViewModel.toggleSelection(docWithTags.document.id)
                                } else {
                                    onOpenRecord(docWithTags.document)
                                }
                            },
                            onLongClick = {
                                libraryViewModel.toggleSelection(docWithTags.document.id)
                            },
                            onToggleFavorite = {
                                libraryViewModel.toggleFavorite(docWithTags.document.id)
                            },
                        )
                    }
                }
            } else {
                items(
                    items = documents,
                    key = { "doc_${it.document.id}" },
                ) { docWithTags ->
                    DocumentRow(
                        docWithTags = docWithTags,
                        selectionMode = selectionMode,
                        selected = docWithTags.document.id in selectedIds,
                        onClick = {
                            if (selectionMode) {
                                libraryViewModel.toggleSelection(docWithTags.document.id)
                            } else {
                                onOpenRecord(docWithTags.document)
                            }
                        },
                        onLongClick = {
                            libraryViewModel.toggleSelection(docWithTags.document.id)
                        },
                        onToggleFavorite = {
                            libraryViewModel.toggleFavorite(docWithTags.document.id)
                        },
                    )
                }
            }

            if (documents.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "没有匹配的文档",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onTag: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    TopAppBar(
        title = { Text("已选 $count 项") },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(AppIcons.X, contentDescription = "退出选择")
            }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(AppIcons.Check, contentDescription = "全选")
            }
            IconButton(onClick = onTag) {
                Icon(AppIcons.Tag, contentDescription = "添加标签")
            }
            IconButton(onClick = onFavorite) {
                Icon(AppIcons.Star, contentDescription = "收藏")
            }
            IconButton(onClick = onShare) {
                Icon(AppIcons.ShareNetwork, contentDescription = "分享")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    AppIcons.Trash,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
    )
}

private fun sortModeLabel(mode: SortMode): String = when (mode) {
    SortMode.TIME -> "时间"
    SortMode.NAME -> "名称"
    SortMode.SIZE -> "大小"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentRow(
    docWithTags: DocumentWithTags,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val record = docWithTags.document
    val context = LocalContext.current

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (selectionMode) {
                // 选择指示：已选实心对勾，未选空心圆
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .border(
                            BorderStroke(
                                1.5.dp,
                                if (selected) Color.Transparent
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            AppIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                DocumentTypeIcon(fileName = record.fileName)
            }

            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // 搜索命中摘要优先，其次文档预览
                val snippet = docWithTags.snippet
                val previewText = when {
                    snippet != null -> highlightSnippet(snippet)
                    record.preview.isNotBlank() -> AnnotatedString(record.preview)
                    else -> null
                }
                if (previewText != null) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                val sizeStr = if (record.fileSize > 0) Formatter.formatShortFileSize(context, record.fileSize) else ""
                val timeStr = DateUtils.getRelativeTimeSpanString(
                    record.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                ).toString()
                Text(
                    text = if (sizeStr.isNotEmpty()) "$sizeStr · $timeStr" else timeStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )

                if (docWithTags.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        docWithTags.tags.take(4).forEach { tag ->
                            val tagColor = Color(tag.color)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tagColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Box(modifier = Modifier.size(8.dp).background(tagColor, CircleShape))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    tag.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagTextColor(tagColor),
                                )
                            }
                        }
                        if (docWithTags.tags.size > 4) {
                            Text(
                                text = "+${docWithTags.tags.size - 4}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!selectionMode) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.Top),
                ) {
                    Icon(
                        imageVector = if (record.isFavorited) AppIcons.Star else AppIcons.StarBorder,
                        contentDescription = if (record.isFavorited) "取消收藏" else "收藏",
                        tint = if (record.isFavorited) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** 把 FTS 摘要中的《命中词》渲染为加粗主题色。 */
@Composable
private fun highlightSnippet(snippet: String): AnnotatedString {
    val highlightColor = MaterialTheme.colorScheme.primary
    return remember(snippet, highlightColor) {
        buildAnnotatedString {
            var remaining = snippet
            while (true) {
                val start = remaining.indexOf('《')
                val end = remaining.indexOf('》')
                if (start < 0 || end < 0 || end <= start) {
                    append(remaining)
                    break
                }
                append(remaining.substring(0, start))
                withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                    append(remaining.substring(start + 1, end))
                }
                remaining = remaining.substring(end + 1)
            }
        }
    }
}

/** 浅色标签（如黄色）直接作文字色对比度不足，按亮度压暗以保证可读。 */
private fun tagTextColor(color: Color): Color {
    val luma = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (luma > 0.7f) {
        Color(color.red * 0.62f, color.green * 0.62f, color.blue * 0.62f)
    } else {
        color
    }
}

@Composable
private fun SearchAndFilters(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showFavoritesOnly: Boolean,
    onToggleFavorites: () -> Unit,
    allTags: List<TagEntity>,
    selectedTagIds: Set<Long>,
    onToggleTag: (Long) -> Unit,
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.primary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
    )
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索文件名与内容...") },
            leadingIcon = { Icon(AppIcons.MagnifyingGlass, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(AppIcons.X, contentDescription = "清除搜索")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !showFavoritesOnly,
                onClick = { if (showFavoritesOnly) onToggleFavorites() },
                label = { Text("全部") },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
                colors = chipColors,
            )
            FilterChip(
                selected = showFavoritesOnly,
                onClick = { if (!showFavoritesOnly) onToggleFavorites() },
                label = { Text("收藏") },
                leadingIcon = {
                    Icon(AppIcons.Star, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
                colors = chipColors,
            )
        }
        if (allTags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                allTags.forEach { tag ->
                    val isSelected = tag.id in selectedTagIds
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleTag(tag.id) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(tag.color), CircleShape),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tag.name)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                        colors = chipColors,
                    )
                }
            }
        }
    }
}

// --- 批量标签 sheet ---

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
private fun TagSelectionSheet(
    selectedCount: Int,
    allTags: List<TagEntity>,
    isTagAppliedToAll: (Long) -> Boolean,
    onToggleTag: (Long, Boolean) -> Unit,
    onCreateTag: (name: String, color: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    var showNewTagInput by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(TAG_COLORS.first()) }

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
                text = "为 $selectedCount 个文档添加标签",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            allTags.forEach { tag ->
                val appliedToAll = isTagAppliedToAll(tag.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTag(tag.id, appliedToAll) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                if (appliedToAll) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .border(
                                BorderStroke(
                                    1.5.dp,
                                    if (appliedToAll) Color.Transparent
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (appliedToAll) {
                            Icon(
                                AppIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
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
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("标签名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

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
                        imageVector = AppIcons.Plus,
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
