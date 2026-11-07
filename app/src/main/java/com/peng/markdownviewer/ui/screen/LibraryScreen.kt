package com.peng.markdownviewer.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.peng.markdownviewer.data.db.FolderEntity
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.ui.component.DocumentTypeIcon
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.brandTitle
import com.peng.markdownviewer.ui.util.groupByDate
import com.peng.markdownviewer.viewmodel.DocumentMatch
import com.peng.markdownviewer.viewmodel.LibraryEvent
import com.peng.markdownviewer.viewmodel.LibraryFileMatch
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.SortMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel,
    onOpenRecord: (HistoryEntity) -> Unit,
    onOpenUri: (String) -> Unit,
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val documents by libraryViewModel.documents.collectAsState()
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val showFavoritesOnly by libraryViewModel.showFavoritesOnly.collectAsState()
    val sortMode by libraryViewModel.sortMode.collectAsState()
    val selectedIds by libraryViewModel.selectedIds.collectAsState()
    val selectionMode by libraryViewModel.selectionMode.collectAsState()
    val lastReading by libraryViewModel.lastReading.collectAsState()
    val folders by libraryViewModel.folders.collectAsState()
    val libraryFiles by libraryViewModel.libraryFiles.collectAsState()
    val libraryFileMatches by libraryViewModel.libraryFileMatches.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var sortMenuOpened by remember { mutableStateOf(false) }
    var unmountTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var folderDetail by remember { mutableStateOf<FolderEntity?>(null) }

    // 挂载文件夹（SAF 树选择器）
    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { libraryViewModel.mountFolder(it) }
    }

    // 回到文档库时刷新文件夹索引（内部有节流）
    LifecycleResumeEffect(Unit) {
        libraryViewModel.refreshFolders()
        onPauseOrDispose { }
    }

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

    unmountTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { unmountTarget = null },
            title = { Text("移除文件夹") },
            text = { Text("移除「${folder.displayName}」及其搜索索引？设备上的文件不会被删除。") },
            confirmButton = {
                TextButton(onClick = {
                    libraryViewModel.unmountFolder(folder.id)
                    unmountTarget = null
                }) { Text("移除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { unmountTarget = null }) { Text("取消") }
            },
        )
    }

    // 文件夹详情：说明作用 + 重新扫描 + 移除入口
    folderDetail?.let { folder ->
        FolderDetailSheet(
            folder = folder,
            documentCount = libraryFiles.count { it.folderId == folder.id },
            onRescan = { libraryViewModel.rescanFolder(folder.id) },
            onRemove = {
                folderDetail = null
                unmountTarget = folder
            },
            onDismiss = { folderDetail = null },
        )
    }

    val topBarBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selectionMode) {
                SelectionTopBar(
                    count = selectedIds.size,
                    onClose = { libraryViewModel.clearSelection() },
                    onSelectAll = { libraryViewModel.selectAll() },
                    onFavorite = { libraryViewModel.favoriteSelected() },
                    onShare = { libraryViewModel.shareSelected() },
                    onDelete = { showDeleteDialog = true },
                )
            } else {
                TopAppBar(
                    title = { Text("文档库", style = MaterialTheme.typography.brandTitle()) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                    actions = {
                        IconButton(onClick = onOpenFile) {
                            Icon(AppIcons.Plus, contentDescription = "打开文件")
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
                                )
                            }
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        // 是否激活了任何筛选：区分"库真空"与"筛选无结果"
        val hasActiveFilter = showFavoritesOnly || searchQuery.isNotBlank()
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
                        style = MaterialTheme.typography.brandTitle(),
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
                    lastReading?.let { doc ->
                        ContinueReadingCard(
                            document = doc,
                            onClick = { onOpenRecord(doc) },
                        )
                    }
                }
                item {
                    SearchAndFilters(
                        searchQuery = searchQuery,
                        onSearchChange = { libraryViewModel.setSearchQuery(it) },
                        showFavoritesOnly = showFavoritesOnly,
                        onToggleFavorites = { libraryViewModel.toggleFavoritesFilter() },
                        folders = folders,
                        onAddFolder = { treeLauncher.launch(null) },
                        onFolderClick = { folderDetail = it },
                    )
                }
                item {
                    Text(
                        text = "${documents.size} 个文档",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
            }

            // 文件夹库搜索命中（第二来源，含从未打开过的文件）
            if (searchQuery.isNotBlank() && libraryFileMatches.isNotEmpty()) {
                item(key = "lib_header") {
                    Text(
                        text = "文件夹（${libraryFileMatches.size}）",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp),
                    )
                }
                items(
                    items = libraryFileMatches,
                    key = { "lib_${it.file.id}" },
                ) { match ->
                    LibraryFileRow(
                        match = match,
                        onClick = { onOpenUri(match.file.docUri) },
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
                    ) { match ->
                        DocumentRow(
                            match = match,
                            selectionMode = selectionMode,
                            selected = match.document.id in selectedIds,
                            onClick = {
                                if (selectionMode) {
                                    libraryViewModel.toggleSelection(match.document.id)
                                } else {
                                    onOpenRecord(match.document)
                                }
                            },
                            onLongClick = {
                                libraryViewModel.toggleSelection(match.document.id)
                            },
                            onToggleFavorite = {
                                libraryViewModel.toggleFavorite(match.document.id)
                            },
                        )
                    }
                }
            } else {
                items(
                    items = documents,
                    key = { "doc_${it.document.id}" },
                ) { match ->
                    DocumentRow(
                        match = match,
                        selectionMode = selectionMode,
                        selected = match.document.id in selectedIds,
                        onClick = {
                            if (selectionMode) {
                                libraryViewModel.toggleSelection(match.document.id)
                            } else {
                                onOpenRecord(match.document)
                            }
                        },
                        onLongClick = {
                            libraryViewModel.toggleSelection(match.document.id)
                        },
                        onToggleFavorite = {
                            libraryViewModel.toggleFavorite(match.document.id)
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
    match: DocumentMatch,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val record = match.document
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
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
                val snippet = match.snippet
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
                        maxLines = 1,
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
        HorizontalDivider(
            modifier = Modifier.padding(start = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

/** 文件夹库搜索结果行：名称 + 路径/文件夹徽标 + 命中摘要。 */
@Composable
private fun LibraryFileRow(
    match: LibraryFileMatch,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DocumentTypeIcon(fileName = match.file.displayName)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = match.file.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (match.snippet != null) {
                    Text(
                        text = highlightSnippet(match.snippet),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                } else if (match.file.preview.isNotBlank()) {
                    Text(
                        text = match.file.preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = "${match.folderName} · ${match.file.relativePath}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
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

/** 「继续阅读」书签条：accent 竖线 + 文件名 + 细进度线，替代原大色块卡。 */
@Composable
private fun ContinueReadingCard(
    document: HistoryEntity,
    onClick: () -> Unit,
) {
    val progress = if (document.contentLength > 0) {
        (document.scrollPosition.toFloat() / document.contentLength).coerceIn(0f, 1f)
    } else 0f
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(3.dp, 32.dp)
                    .background(accent, RoundedCornerShape(2.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "继续阅读",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
                Text(
                    text = document.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(accent.copy(alpha = 0.15f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(1.5.dp)
                    .background(accent),
            )
        }
    }
}

@Composable
private fun SearchAndFilters(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showFavoritesOnly: Boolean,
    onToggleFavorites: () -> Unit,
    folders: List<FolderEntity>,
    onAddFolder: () -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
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
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !showFavoritesOnly,
                onClick = { if (showFavoritesOnly) onToggleFavorites() },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            ) { Text("全部") }
            SegmentedButton(
                selected = showFavoritesOnly,
                onClick = { if (!showFavoritesOnly) onToggleFavorites() },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(AppIcons.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                },
            ) { Text("收藏") }
        }
        // 文件夹 chips：点击查看详情（作用说明/重新扫描/移除）
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            folders.forEach { folder ->
                FilterChip(
                    selected = false,
                    onClick = { onFolderClick(folder) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(folder.displayName)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = chipColors,
                )
            }
            FilterChip(
                selected = false,
                onClick = onAddFolder,
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            AppIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("文件夹")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = chipColors,
            )
        }

        // 未挂载任何文件夹时，给一句用途说明
        if (folders.isEmpty()) {
            Text(
                text = "添加文件夹，自动全文搜索 Markdown/TXT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** 把 treeUri 的 docId 转成人可读路径："primary:Documents/notes" → "内部存储/Documents/notes"。 */
private fun folderPathLabel(treeUri: String): String {
    return try {
        val docId = DocumentsContract.getTreeDocumentId(Uri.parse(treeUri))
        when {
            docId.startsWith("primary:") -> "内部存储/" + docId.removePrefix("primary:")
            else -> docId
        }
    } catch (_: Exception) {
        treeUri
    }
}

/**
 * 文件夹详情 sheet：说明这个挂载点的作用（多少文件已纳入搜索），
 * 并提供重新扫描与移除入口（替代原来不可发现的长按移除）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderDetailSheet(
    folder: FolderEntity,
    documentCount: Int,
    onRescan: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    AppIcons.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = folder.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = folderPathLabel(folder.treeUri),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "该文件夹中的 $documentCount 个 Markdown/TXT 文件已纳入全文搜索。文件变动会在回到文档库时自动同步。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onRescan) { Text("重新扫描") }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onRemove) {
                    Text("移除文件夹", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

