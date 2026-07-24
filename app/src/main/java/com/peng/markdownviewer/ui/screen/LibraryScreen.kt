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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagEntity
import com.peng.markdownviewer.ui.component.DocumentContextMenu
import com.peng.markdownviewer.ui.component.DocumentMenuItem
import com.peng.markdownviewer.ui.component.DocumentMenuSection
import com.peng.markdownviewer.ui.component.IosDocumentIcon
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.SwipeToDeleteRow
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.util.DateBucket
import com.peng.markdownviewer.ui.util.groupByDate
import com.peng.markdownviewer.viewmodel.DocumentWithTags
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.SortMode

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
    // 长按菜单相对其默认锚点的横/纵向偏移，让菜单跟随手指位置而非固定贴左边。
    var menuOffsetX by remember { mutableStateOf(0f) }
    var menuOffsetY by remember { mutableStateOf(0f) }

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
                    items(
                        items = bucketDocs,
                        key = { "doc_${it.document.id}" },
                    ) { docWithTags ->
                        DocumentCardItem(
                            docWithTags = docWithTags,
                            isMenuActive = menuOpened && menuDoc?.document?.id == docWithTags.document.id,
                            menuOffsetX = with(LocalDensity.current) { menuOffsetX.toDp() },
                            menuOffsetY = with(LocalDensity.current) { menuOffsetY.toDp() },
                            onMenuDismiss = { menuOpened = false },
                            onClick = { onOpenRecord(docWithTags.document) },
                            onLongClick = { x, y ->
                                menuDoc = docWithTags
                                menuOffsetX = x
                                menuOffsetY = y
                                menuOpened = true
                            },
                            onToggleFavorite = {
                                libraryViewModel.toggleFavorite(docWithTags.document.id)
                            },
                            onSwipeDelete = { deleteTarget = docWithTags.document },
                            menuSections = documentMenuSections(
                                docWithTags,
                                onOpen = onOpenRecord,
                                onToggleFavorite = libraryViewModel::toggleFavorite,
                                onManageTags = { tagSheetDocument = it },
                                onDelete = { deleteTarget = it },
                            ),
                        )
                    }
                }
            } else {
                items(
                    items = documents,
                    key = { "doc_${it.document.id}" },
                ) { docWithTags ->
                    DocumentCardItem(
                        docWithTags = docWithTags,
                        isMenuActive = menuOpened && menuDoc?.document?.id == docWithTags.document.id,
                        menuOffsetX = with(LocalDensity.current) { menuOffsetX.toDp() },
                        menuOffsetY = with(LocalDensity.current) { menuOffsetY.toDp() },
                        onMenuDismiss = { menuOpened = false },
                        onClick = { onOpenRecord(docWithTags.document) },
                        onLongClick = { x, y ->
                            menuDoc = docWithTags
                            menuOffsetX = x
                            menuOffsetY = y
                            menuOpened = true
                        },
                        onToggleFavorite = {
                            libraryViewModel.toggleFavorite(docWithTags.document.id)
                        },
                        onSwipeDelete = { deleteTarget = docWithTags.document },
                        menuSections = documentMenuSections(
                            docWithTags,
                            onOpen = onOpenRecord,
                            onToggleFavorite = libraryViewModel::toggleFavorite,
                            onManageTags = { tagSheetDocument = it },
                            onDelete = { deleteTarget = it },
                        ),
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
    // 长按 context menu 现在由被长按的那一行内部承载（见 DocumentRow）：
    // 菜单的 DropdownMenu 锚点天然落在该行左上角，再叠加触摸点的本地坐标偏移，
    // 即可让菜单跟随手指位置，且不受列表滚动/顶栏高度影响。这里只持有状态。
}

/**
 * 构造某个文档的 context menu 分组。提取为独立函数，供被长按的行在内部渲染菜单时复用。
 */
@Composable
private fun documentMenuSections(
    doc: DocumentWithTags,
    onOpen: (HistoryEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onManageTags: (DocumentWithTags) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
): List<DocumentMenuSection> {
    // iOS 风格的功能色：每个操作一个语义色，用于菜单图标圆角衬底 + 图标 tint。
    val openColor = MaterialTheme.colorScheme.primary          // 蓝
    val shareColor = MaterialTheme.colorScheme.primary          // 蓝
    val favoriteColor = MaterialTheme.colorScheme.tertiary      // 橙
    val tagColor = MaterialTheme.colorScheme.secondary          // 紫
    return listOf(
        DocumentMenuSection(
            listOf(
                DocumentMenuItem("打开阅读", AppIcons.Article, accentColor = openColor) { onOpen(doc.document) },
                DocumentMenuItem("分享", AppIcons.PaperPlaneTilt, accentColor = shareColor) { /* 文档分享待接 ShareRepository */ },
            ),
        ),
        DocumentMenuSection(
            listOf(
                DocumentMenuItem(
                    if (doc.document.isFavorited) "取消收藏" else "添加收藏",
                    AppIcons.Star,
                    accentColor = favoriteColor,
                ) { onToggleFavorite(doc.document.id) },
                DocumentMenuItem("管理标签", AppIcons.Tag, accentColor = tagColor) { onManageTags(doc) },
            ),
        ),
        DocumentMenuSection(
            listOf(
                DocumentMenuItem(
                    "删除",
                    AppIcons.Trash,
                    accentColor = MaterialTheme.colorScheme.error,
                    destructive = true,
                ) { onDelete(doc.document) },
            ),
        ),
    )
}

@Composable
private fun LibraryTopBar(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    IosInlineAppBar(
        title = "文档库",
        actions = {
            IconButton(onClick = onOpenFile) {
                Icon(AppIcons.Plus, contentDescription = "打开文件", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(AppIcons.GearSix, contentDescription = "设置", tint = MaterialTheme.colorScheme.primary)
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

@Composable
private fun SortBar(
    count: Int,
    sortMode: SortMode,
    onSortClick: () -> Unit,
    sortMenuOpened: Boolean,
    onSortDismiss: () -> Unit,
    onSortSelect: (SortMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$count 个文档", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // 把 DropdownMenu 放进一个仅包裹"按时间▾"标签的 Box，使菜单锚点跟随
        // 标签位置（行右端），而不是默认锚定到整行左边缘——避免菜单总出现在左边。
        Box {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSortClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "按${sortModeLabel(sortMode)} ▾",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            DropdownMenu(
                expanded = sortMenuOpened,
                onDismissRequest = onSortDismiss,
                shape = RoundedCornerShape(14.dp),
            ) {
                SortMode.values().forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(sortModeLabel(mode)) },
                        onClick = { onSortSelect(mode) },
                    )
                }
            }
        }
    }
}

private fun sortModeLabel(mode: SortMode): String = when (mode) {
    SortMode.TIME -> "时间"
    SortMode.NAME -> "名称"
    SortMode.SIZE -> "大小"
}

/**
 * 单个文档作为独立的圆角卡片行。每个文档是 LazyColumn 的独立 item（带稳定 key），
 * 避免筛选切换时整组重建导致的闪烁。每行独立圆角卡片，行间留白分隔。
 */
@Composable
private fun DocumentCardItem(
    docWithTags: DocumentWithTags,
    isMenuActive: Boolean,
    menuOffsetX: Dp,
    menuOffsetY: Dp,
    onMenuDismiss: () -> Unit,
    menuSections: List<DocumentMenuSection>,
    onClick: () -> Unit,
    onLongClick: (x: Float, y: Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeDelete: () -> Unit,
) {
    IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
        DocumentRow(
            docWithTags = docWithTags,
            isMenuActive = isMenuActive,
            menuOffsetX = menuOffsetX,
            menuOffsetY = menuOffsetY,
            onMenuDismiss = onMenuDismiss,
            menuSections = menuSections,
            onClick = onClick,
            onLongClick = onLongClick,
            onToggleFavorite = onToggleFavorite,
            onSwipeDelete = onSwipeDelete,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentRow(
    docWithTags: DocumentWithTags,
    isMenuActive: Boolean,
    menuOffsetX: Dp,
    menuOffsetY: Dp,
    onMenuDismiss: () -> Unit,
    menuSections: List<DocumentMenuSection>,
    onClick: () -> Unit,
    onLongClick: (x: Float, y: Float) -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeDelete: () -> Unit,
) {
    val record = docWithTags.document
    val context = LocalContext.current
    SwipeToDeleteRow(onDelete = onSwipeDelete) {
        // 记录最近一次按下的本地坐标。combinedClickable 的 onLongClick 不回传坐标，
        // 这里用一个只观察、不消费事件的 pointerInput 在按下时捕获位置，再交给
        // combinedClickable 触发实际的点击/长按——这样既保留了原本与外层滑动删除
        // 共存的长按行为，又能拿到触摸点坐标用于菜单定位。
        var lastDownX by remember { mutableStateOf(0f) }
        var lastDownY by remember { mutableStateOf(0f) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    // 用 Initial pass 在任何手势消费者之前观察到按下事件，
                    // 确保即使外层 anchoredDraggable / combinedClickable 后续消费了
                    // 手势，这里也能先拿到准确的按下坐标。
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.pressed && !change.previousPressed) {
                                lastDownX = change.position.x
                                lastDownY = change.position.y
                            }
                        }
                    }
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { onLongClick(lastDownX, lastDownY) },
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IosDocumentIcon(fileName = record.fileName)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        docWithTags.tags.take(4).forEach { tag ->
                            // 用标签自身颜色做淡填充，使其与卡片背景拉开区分度；
                            // 文字用同色加深，保证可读性。圆点保留作强化标识。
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
        // 长按菜单由本行承载。DropdownMenu 的弹窗位置由其锚点 composable 在屏幕上的
        // 位置决定——给锚点套一层按触摸坐标偏移的 Box，弹窗便落在手指附近，且不受列表
        // 滚动/顶栏高度影响。注意：直接给 DropdownMenu 内容加 Modifier.offset 只会平移
        // 弹窗内部、不会改变弹窗窗口位置，所以偏移必须加在锚点 Box 上。
        Box(modifier = Modifier.offset(x = menuOffsetX, y = menuOffsetY)) {
            DocumentContextMenu(
                expanded = isMenuActive,
                onDismiss = onMenuDismiss,
                title = record.fileName,
                sections = menuSections,
            )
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
