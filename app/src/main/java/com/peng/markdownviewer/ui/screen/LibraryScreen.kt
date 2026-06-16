package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import android.text.format.Formatter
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagEntity
import com.peng.markdownviewer.ui.component.DocumentContextMenu
import com.peng.markdownviewer.ui.component.DocumentMenuItem
import com.peng.markdownviewer.ui.component.DocumentMenuSection
import com.peng.markdownviewer.ui.component.IosDocumentIcon
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.SwipeToDeleteRow
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.util.DateBucket
import com.peng.markdownviewer.ui.util.groupByDate
import com.peng.markdownviewer.viewmodel.DocumentWithTags
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.SortMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel,
    onOpenRecord: (HistoryEntity) -> Unit,
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateBack: () -> Unit = {},
) {
    val documents by libraryViewModel.documents.collectAsState()
    val allTags by libraryViewModel.allTags.collectAsState()
    val selectedTagIds by libraryViewModel.selectedTagIds.collectAsState()
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val showFavoritesOnly by libraryViewModel.showFavoritesOnly.collectAsState()
    val sortMode by libraryViewModel.sortMode.collectAsState()

    var deleteTarget by remember { mutableStateOf<HistoryEntity?>(null) }
    var tagSheetDocument by remember { mutableStateOf<DocumentWithTags?>(null) }
    var menuDoc by remember { mutableStateOf<DocumentWithTags?>(null) }
    var menuOpened by remember { mutableStateOf(false) }
    var sortMenuOpened by remember { mutableStateOf(false) }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除文档") },
            text = { Text("确定要删除「${target.fileName}」吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    libraryViewModel.deleteDocument(target)
                    deleteTarget = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("取消") }
            },
        )
    }

    if (tagSheetDocument != null) {
        TagManagementSheet(
            documentWithTags = tagSheetDocument!!,
            allTags = allTags,
            onDismiss = { tagSheetDocument = null },
            onToggleTag = { docId, tagId, hasTag ->
                if (hasTag) libraryViewModel.removeTagFromDocument(docId, tagId)
                else libraryViewModel.addTagToDocument(docId, tagId)
            },
            onCreateTag = { name, color -> libraryViewModel.createTag(name, color) },
        )
    }

    Scaffold(
        topBar = {
            LibraryTopBar(
                onOpenFile = onOpenFile,
                onNavigateToSettings = onNavigateToSettings,
            )
        },
    ) { paddingValues ->
        // 是否激活了任何筛选：区分"库真空"与"筛选无结果"。
        // 只有库真空闲时才显示引导空状态；筛选无结果保留筛选条，列表区显示"无匹配"。
        val hasActiveFilter = showFavoritesOnly || selectedTagIds.isNotEmpty() || searchQuery.isNotBlank()
        val isLibraryEmpty = documents.isEmpty() && !hasActiveFilter

        if (isLibraryEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "还没有文档\n点右上角「＋」打开文件",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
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
                SortBar(
                    count = documents.size,
                    sortMode = sortMode,
                    onSortClick = { sortMenuOpened = true },
                    sortMenuOpened = sortMenuOpened,
                    onSortDismiss = { sortMenuOpened = false },
                    onSortSelect = {
                        libraryViewModel.setSortMode(it)
                        sortMenuOpened = false
                    },
                )
            }

            if (sortMode == SortMode.TIME) {
                val now = System.currentTimeMillis()
                val grouped = groupByDate(documents.map { it.document.timestamp }, now)
                grouped.forEach { group ->
                    item(key = "header_${group.bucket}") {
                        IosSectionHeader(
                            title = group.bucket.label,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp),
                        )
                    }
                    val bucketTimestamps = group.timestamps.toSet()
                    val bucketDocs = documents.filter { it.document.timestamp in bucketTimestamps }
                    item(key = "card_${group.bucket}") {
                        IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                            bucketDocs.forEachIndexed { index, docWithTags ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 56.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                                DocumentRow(
                                    docWithTags = docWithTags,
                                    onClick = { onOpenRecord(docWithTags.document) },
                                    onLongClick = {
                                        menuDoc = docWithTags
                                        menuOpened = true
                                    },
                                    onToggleFavorite = {
                                        libraryViewModel.toggleFavorite(docWithTags.document.id)
                                    },
                                    onSwipeDelete = { deleteTarget = docWithTags.document },
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        documents.forEachIndexed { index, docWithTags ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 56.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                            DocumentRow(
                                docWithTags = docWithTags,
                                onClick = { onOpenRecord(docWithTags.document) },
                                onLongClick = {
                                    menuDoc = docWithTags
                                    menuOpened = true
                                },
                                onToggleFavorite = {
                                    libraryViewModel.toggleFavorite(docWithTags.document.id)
                                },
                                onSwipeDelete = { deleteTarget = docWithTags.document },
                            )
                        }
                    }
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

    // 长按 context menu
    DocumentContextMenu(
        expanded = menuOpened,
        onDismiss = { menuOpened = false },
        title = menuDoc?.document?.fileName ?: "",
        sections = menuDoc?.let { doc ->
            listOf(
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem("打开阅读", AppIcons.Article) { onOpenRecord(doc.document) },
                        DocumentMenuItem("分享", AppIcons.PaperPlaneTilt) { /* 文档分享待接 ShareRepository */ },
                    ),
                ),
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem(
                            if (doc.document.isFavorited) "取消收藏" else "添加收藏",
                            AppIcons.Star,
                        ) { libraryViewModel.toggleFavorite(doc.document.id) },
                        DocumentMenuItem("管理标签", AppIcons.Tag) { tagSheetDocument = doc },
                    ),
                ),
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem("删除", AppIcons.Trash, tint = MaterialTheme.colorScheme.error) {
                            deleteTarget = doc.document
                        },
                    ),
                ),
            )
        } ?: emptyList(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTopBar(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = "文档库",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        actions = {
            IconButton(onClick = onOpenFile) {
                Icon(AppIcons.Plus, contentDescription = "打开文件", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(AppIcons.GearSix, contentDescription = "设置", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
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
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索文档...") },
            leadingIcon = { Icon(AppIcons.MagnifyingGlass, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(AppIcons.X, contentDescription = "清除搜索")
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
                    )
                }
            }
        }
    }
}

@Composable
private fun SortBar(
    count: Int,
    sortMode: SortMode,
    onSortClick: () -> Unit,
    sortMenuOpened: Boolean,
    onSortDismiss: () -> Unit,
    onSortSelect: (SortMode) -> Unit,
) {
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSortClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$count 个文档", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "按${sortModeLabel(sortMode)} ▾",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        DropdownMenu(expanded = sortMenuOpened, onDismissRequest = onSortDismiss) {
            SortMode.values().forEach { mode ->
                DropdownMenuItem(
                    text = { Text(sortModeLabel(mode)) },
                    onClick = { onSortSelect(mode) },
                )
            }
        }
    }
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeDelete: () -> Unit,
) {
    val record = docWithTags.document
    val context = LocalContext.current
    SwipeToDeleteRow(onDelete = onSwipeDelete) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IosDocumentIcon(fileName = record.fileName, modifier = Modifier.padding(top = 1.dp))
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                val sizeStr = if (record.fileSize > 0) Formatter.formatShortFileSize(context, record.fileSize) else ""
                val timeStr = DateUtils.getRelativeTimeSpanString(
                    record.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                ).toString()
                Text(
                    text = if (sizeStr.isNotEmpty()) "$sizeStr · $timeStr" else timeStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (docWithTags.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        docWithTags.tags.take(4).forEach { tag ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(Color(tag.color), CircleShape))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(tag.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Icon(
                imageVector = if (record.isFavorited) AppIcons.Star else AppIcons.StarBorder,
                contentDescription = if (record.isFavorited) "取消收藏" else "收藏",
                tint = if (record.isFavorited) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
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
