package com.peng.markdownviewer.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.peng.markdownviewer.data.db.FolderEntity
import com.peng.markdownviewer.data.db.HistoryEntity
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
            text = { Text("删除 ${selectedIds.size} 个文档？不可撤销。") },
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
            text = { Text("移除「${folder.displayName}」及搜索索引？设备文件保留。") },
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
            onRescan = { libraryViewModel.rescanFolder(folder.id) },
            onRemove = {
                folderDetail = null
                unmountTarget = folder
            },
            onDismiss = { folderDetail = null },
        )
    }

    // ⋮ 底部动作单：排序三选 + 设置
    if (sortMenuOpened) {
        OverflowSheet(
            sortMode = sortMode,
            onSortModeChange = { libraryViewModel.setSortMode(it) },
            onNavigateToSettings = onNavigateToSettings,
            onDismiss = { sortMenuOpened = false },
        )
    }

    val topBarBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // 是否激活了任何筛选：区分"库真空"与"筛选无结果"
    val hasActiveFilter = showFavoritesOnly || searchQuery.isNotBlank()
    val isLibraryEmpty = documents.isEmpty() && !hasActiveFilter

    Scaffold(
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isLibraryEmpty) {
                FloatingActionButton(
                    onClick = onOpenFile,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(AppIcons.Plus, contentDescription = "打开文件")
                }
            }
        },
        topBar = {
            if (selectionMode) {
                SelectionTopBar(
                    count = selectedIds.size,
                    scrollBehavior = topBarBehavior,
                    onClose = { libraryViewModel.clearSelection() },
                    onSelectAll = { libraryViewModel.selectAll() },
                    onFavorite = { libraryViewModel.favoriteSelected() },
                    onShare = { libraryViewModel.shareSelected() },
                    onDelete = { showDeleteDialog = true },
                )
            } else {
                TopAppBar(
                    title = { Text("文档", style = MaterialTheme.typography.brandTitle()) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
                    scrollBehavior = topBarBehavior,
                    actions = {
                        IconButton(onClick = { sortMenuOpened = true }) {
                            Icon(AppIcons.DotsThreeVertical, contentDescription = "排序与更多")
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        if (isLibraryEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Plus,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onOpenFile) {
                        Text("打开文件")
                    }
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
                        ContinueReadingRow(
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
            }

            // 文件夹库搜索命中（第二来源，含从未打开过的文件）
            if (searchQuery.isNotBlank() && libraryFileMatches.isNotEmpty()) {
                item(key = "lib_header") {
                    Text(
                        text = "文件夹",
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
                            text = "无结果",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    scrollBehavior: TopAppBarScrollBehavior,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    TopAppBar(
        scrollBehavior = scrollBehavior,
        title = { Text("$count") },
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

/** ⋮ 底部动作单：排序单选（选中=蓝字右勾）+ 分隔 + 设置行，无标题无说明。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverflowSheet(
    sortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    onNavigateToSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            SortMode.entries.forEach { mode ->
                val selected = mode == sortMode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSortModeChange(mode)
                            onDismiss()
                        }
                        .padding(horizontal = 26.dp)
                        .height(54.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sortModeLabel(mode),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (selected) FontWeight.SemiBold else null,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = "当前排序",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onNavigateToSettings()
                    }
                    .padding(horizontal = 26.dp)
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = AppIcons.CaretRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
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
                        .size(22.dp)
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
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = if (selectionMode) 12.dp else 0.dp)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // 搜索命中摘要（砍装饰性预览，保功能性摘要）
                match.snippet?.let { snippet ->
                    Text(
                        text = highlightSnippet(snippet),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Text(
                    text = DateUtils.getRelativeTimeSpanString(
                        record.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                    ).toString(),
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

/** 文件夹库搜索结果行：名称 + 命中摘要/预览。 */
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
            Column(modifier = Modifier.weight(1f)) {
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

/** 首行书签：accent 竖线 + 文件名 + 相对时间 + 百分比 + 底部进度线，无文字标签。 */
@Composable
private fun ContinueReadingRow(
    document: HistoryEntity,
    onClick: () -> Unit,
) {
    val progress = if (document.contentLength > 0) {
        (document.scrollPosition.toFloat() / document.contentLength).coerceIn(0f, 1f)
    } else 0f
    val accent = MaterialTheme.colorScheme.primary
    val timeStr = DateUtils.getRelativeTimeSpanString(
        document.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
    ).toString()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(3.dp, 30.dp)
                    .background(accent, RoundedCornerShape(2.dp)),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = document.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.5.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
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
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索") },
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
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScopeTab("全部", selected = !showFavoritesOnly) {
                if (showFavoritesOnly) onToggleFavorites()
            }
            Spacer(modifier = Modifier.width(20.dp))
            ScopeTab("收藏", selected = showFavoritesOnly) {
                if (!showFavoritesOnly) onToggleFavorites()
            }
            Spacer(modifier = Modifier.width(20.dp))
            folders.forEach { folder ->
                FolderPill(folder.displayName, AppIcons.FolderOpen) { onFolderClick(folder) }
                Spacer(modifier = Modifier.width(8.dp))
            }
            FolderPill("文件夹", AppIcons.Plus) { onAddFolder() }
        }
    }
}

@Composable
private fun ScopeTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(top = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(1.dp),
                ),
        )
    }
}

@Composable
private fun FolderPill(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
 * 文件夹详情 sheet：展示挂载点路径，
 * 并提供重新扫描与移除入口（替代原来不可发现的长按移除）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderDetailSheet(
    folder: FolderEntity,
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

