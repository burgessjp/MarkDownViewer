package com.peng.markdownviewer.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.peng.markdownviewer.data.db.FolderEntity
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.LibraryFileEntity
import com.peng.markdownviewer.ui.component.PillSegmentedRow
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.AppMotion
import com.peng.markdownviewer.ui.theme.AppShapes
import com.peng.markdownviewer.ui.theme.FloatingGlassSurface
import com.peng.markdownviewer.ui.theme.largeScreenTitle
import com.peng.markdownviewer.ui.theme.pressScale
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
    val listState = rememberLazyListState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var sortMenuOpened by remember { mutableStateOf(false) }
    var unmountTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var folderDetail by remember { mutableStateOf<FolderEntity?>(null) }

    val isHeaderCompact by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { libraryViewModel.mountFolder(it) }
    }

    LifecycleResumeEffect(Unit) {
        libraryViewModel.refreshFolders()
        onPauseOrDispose { }
    }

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

    folderDetail?.let { folder ->
        val folderFiles = remember(libraryFiles, folder.id) {
            libraryFiles.filter { it.folderId == folder.id }
        }
        FolderBrowserSheet(
            folder = folder,
            files = folderFiles,
            onOpenFile = { docUri ->
                folderDetail = null
                onOpenUri(docUri)
            },
            onRescan = { libraryViewModel.rescanFolder(folder.id) },
            onRemove = {
                folderDetail = null
                unmountTarget = folder
            },
            onDismiss = { folderDetail = null },
        )
    }

    if (sortMenuOpened) {
        OverflowSheet(
            sortMode = sortMode,
            onSortModeChange = { libraryViewModel.setSortMode(it) },
            onNavigateToSettings = onNavigateToSettings,
            onDismiss = { sortMenuOpened = false },
        )
    }

    val hasActiveFilter = showFavoritesOnly || searchQuery.isNotBlank()
    val isLibraryEmpty = documents.isEmpty() && !hasActiveFilter

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                if (selectionMode) {
                    SelectionHeader(
                        count = selectedIds.size,
                        onClose = { libraryViewModel.clearSelection() },
                        onSelectAll = { libraryViewModel.selectAll() },
                        onFavorite = { libraryViewModel.favoriteSelected() },
                        onShare = { libraryViewModel.shareSelected() },
                        onDelete = { showDeleteDialog = true },
                    )
                } else {
                    LibraryHeader(
                        compact = isHeaderCompact,
                        onOpenMenu = { sortMenuOpened = true },
                    )
                }

                if (isLibraryEmpty) {
                    EmptyLibraryView(onOpenFile = onOpenFile)
                } else {
                    val renderDocs = if (searchQuery.isBlank()) {
                        documents.filterNot { it.document.id == lastReading?.id }
                    } else {
                        documents
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 116.dp,
                        ),
                    ) {
                        if (!selectionMode) {
                            lastReading?.takeIf { searchQuery.isBlank() }?.let { doc ->
                                item(key = "continue_reading") {
                                    ContinueReadingCard(
                                        document = doc,
                                        onClick = { onOpenRecord(doc) },
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }

                            item(key = "filter_and_folders") {
                                FilterAndFolderSection(
                                    showFavoritesOnly = showFavoritesOnly,
                                    onToggleFavorites = { wantFav ->
                                        if (wantFav != showFavoritesOnly) {
                                            libraryViewModel.toggleFavoritesFilter()
                                        }
                                    },
                                    totalCount = documents.size,
                                    folders = folders,
                                    onAddFolder = { treeLauncher.launch(null) },
                                    onFolderClick = { folderDetail = it },
                                )
                            }
                        }

                        if (searchQuery.isNotBlank() && libraryFileMatches.isNotEmpty()) {
                            item(key = "lib_folder_matches") {
                                GroupSectionLabel(text = "文件夹命中")
                                GroupedCard {
                                    libraryFileMatches.forEachIndexed { idx, match ->
                                        if (idx > 0) GroupItemDivider()
                                        LibraryFileRow(
                                            match = match,
                                            onClick = { onOpenUri(match.file.docUri) },
                                        )
                                    }
                                }
                            }
                        }

                        if (sortMode == SortMode.TIME) {
                            val now = System.currentTimeMillis()
                            val grouped = groupByDate(renderDocs.map { it.document.timestamp }, now)
                            grouped.forEach { group ->
                                val bucketTimestamps = group.timestamps.toSet()
                                val bucketDocs = renderDocs.filter { it.document.timestamp in bucketTimestamps }
                                if (bucketDocs.isNotEmpty()) {
                                    item(key = "group_${group.bucket}") {
                                        GroupSectionLabel(text = group.bucket.label)
                                        GroupedCard {
                                            bucketDocs.forEachIndexed { idx, match ->
                                                if (idx > 0) GroupItemDivider()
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
                                    }
                                }
                            }
                        } else if (renderDocs.isNotEmpty()) {
                            item(key = "flat_docs") {
                                Spacer(modifier = Modifier.height(6.dp))
                                GroupedCard {
                                    renderDocs.forEachIndexed { idx, match ->
                                        if (idx > 0) GroupItemDivider()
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
                            }
                        }

                        if (documents.isEmpty() && libraryFileMatches.isEmpty()) {
                            item(key = "empty_filter") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "无匹配文档",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 底部悬浮双胶囊 Dock（搜索 + 打开文件）
            AnimatedVisibility(
                visible = !isLibraryEmpty && !selectionMode,
                enter = slideInVertically(
                    animationSpec = AppMotion.springStandard(),
                    initialOffsetY = { it },
                ) + fadeIn(),
                exit = slideOutVertically(
                    animationSpec = AppMotion.springStandard(),
                    targetOffsetY = { it },
                ) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    FloatingLibraryDock(
                        searchQuery = searchQuery,
                        onSearchChange = { libraryViewModel.setSearchQuery(it) },
                        onOpenFile = onOpenFile,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHeader(
    compact: Boolean,
    onOpenMenu: () -> Unit,
) {
    val titleSize by animateFloatAsState(
        targetValue = if (compact) 20f else 28f,
        animationSpec = AppMotion.springStandard(),
        label = "libTitleSize",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "文档",
            style = MaterialTheme.typography.largeScreenTitle().copy(fontSize = titleSize.sp),
            color = MaterialTheme.colorScheme.onBackground,
        )
        CircularHeaderButton(
            onClick = onOpenMenu,
            contentDescription = "排序与设置",
        ) {
            Icon(
                imageVector = AppIcons.DotsThreeVertical,
                contentDescription = "排序与设置",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CircularHeaderButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .pressScale(interaction),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp,
        interactionSource = interaction,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun SelectionHeader(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onFavorite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(AppIcons.X, contentDescription = "退出选择")
        }
        Text(
            text = "已选 $count 项",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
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
    }
}

@Composable
private fun EmptyLibraryView(onOpenFile: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 3.dp,
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.Plus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onOpenFile,
                shape = AppShapes.Pill,
            ) {
                Text("打开文件")
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    document: HistoryEntity,
    onClick: () -> Unit,
) {
    val progress = if (document.contentLength > 0) {
        (document.scrollPosition.toFloat() / document.contentLength).coerceIn(0f, 1f)
    } else 0f
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction),
        shape = AppShapes.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp,
        interactionSource = interaction,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "继续阅读",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = document.fileName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(AppShapes.Pill)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.03f))
                        .height(4.dp)
                        .clip(AppShapes.Pill)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun FilterAndFolderSection(
    showFavoritesOnly: Boolean,
    onToggleFavorites: (Boolean) -> Unit,
    totalCount: Int,
    folders: List<FolderEntity>,
    onAddFolder: () -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PillSegmentedRow(
                options = listOf(false to "全部", true to "收藏"),
                selected = showFavoritesOnly,
                onSelect = onToggleFavorites,
            )
            Text(
                text = "$totalCount 个文档",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            folders.forEach { folder ->
                Surface(
                    onClick = { onFolderClick(folder) },
                    shape = AppShapes.Pill,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = folder.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Surface(
                onClick = onAddFolder,
                shape = AppShapes.Pill,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Plus,
                        contentDescription = "添加文件夹",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "挂载",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun GroupedCard(content: @Composable () -> Unit) {
    Surface(
        shape = AppShapes.Card,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun GroupItemDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun FloatingLibraryDock(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenFile: () -> Unit,
) {
    val fabInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FloatingGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            shape = AppShapes.Pill,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = AppIcons.MagnifyingGlass,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "搜索文件名与正文…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(role = Role.Button) { onSearchChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.X,
                            contentDescription = "清除搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        Surface(
            onClick = onOpenFile,
            modifier = Modifier
                .size(54.dp)
                .pressScale(fabInteraction),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 8.dp,
            interactionSource = fabInteraction,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Plus,
                    contentDescription = "打开文件",
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private fun sortModeLabel(mode: SortMode): String = when (mode) {
    SortMode.TIME -> "最近打开"
    SortMode.NAME -> "文件名 A–Z"
    SortMode.SIZE -> "文件大小"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverflowSheet(
    sortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    onNavigateToSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = AppShapes.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "排序方式",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
            SortMode.entries.forEach { mode ->
                val selected = mode == sortMode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else Color.Transparent
                        )
                        .clickable {
                            onSortModeChange(mode)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp)
                        .height(50.dp),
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
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onNavigateToSettings()
                    }
                    .padding(horizontal = 14.dp)
                    .height(50.dp),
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
                    modifier = Modifier.size(18.dp),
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                else Color.Transparent
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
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
            ) {
                Icon(
                    imageVector = if (record.isFavorited) AppIcons.Star else AppIcons.StarBorder,
                    contentDescription = if (record.isFavorited) "取消收藏" else "收藏",
                    tint = if (record.isFavorited) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun LibraryFileRow(
    match: LibraryFileMatch,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = match.file.displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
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
}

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderBrowserSheet(
    folder: FolderEntity,
    files: List<LibraryFileEntity>,
    onOpenFile: (String) -> Unit,
    onRescan: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var currentDir by remember(folder.id) { mutableStateOf("") }

    val (subDirs, directFiles) = remember(files, currentDir) {
        val dirCounts = linkedMapOf<String, Int>()
        val matchedFiles = mutableListOf<LibraryFileEntity>()
        val prefix = if (currentDir.isEmpty()) "" else "$currentDir/"

        files.forEach { file ->
            val normalized = file.relativePath.trim('/')
            val rel = when {
                prefix.isEmpty() -> normalized
                normalized.startsWith(prefix) -> normalized.removePrefix(prefix)
                else -> return@forEach
            }
            if (rel.isEmpty() || !rel.contains('/')) {
                matchedFiles.add(file)
            } else {
                val childDir = rel.substringBefore('/')
                dirCounts[childDir] = (dirCounts[childDir] ?: 0) + 1
            }
        }
        val sortedDirs = dirCounts.entries
            .sortedBy { it.key.lowercase() }
            .map { it.key to it.value }
        val sortedFiles = matchedFiles.sortedBy { it.displayName.lowercase() }
        sortedDirs to sortedFiles
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = AppShapes.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (currentDir.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            currentDir = currentDir.substringBeforeLast('/', "")
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.ArrowLeft,
                            contentDescription = "返回上级",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Icon(
                        AppIcons.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (currentDir.isEmpty()) folder.displayName else currentDir.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (currentDir.isEmpty()) {
                            "${folderPathLabel(folder.treeUri)} · ${files.size} 个文档"
                        } else {
                            "${folder.displayName}/$currentDir"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onRescan) { Text("重扫") }
                TextButton(onClick = onRemove) {
                    Text("移除", color = MaterialTheme.colorScheme.error)
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )

            if (subDirs.isEmpty() && directFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "当前目录暂无可识别的文档",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                ) {
                    items(subDirs.size, key = { "dir_${subDirs[it].first}" }) { idx ->
                        val (dirName, count) = subDirs[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    currentDir = if (currentDir.isEmpty()) dirName else "$currentDir/$dirName"
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = AppIcons.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = dirName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = AppIcons.CaretRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    items(directFiles.size, key = { "file_${directFiles[it].id}" }) { idx ->
                        val file = directFiles[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenFile(file.docUri) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = AppIcons.FileText,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (file.lastModified > 0L) {
                                    Text(
                                        text = DateUtils.getRelativeTimeSpanString(
                                            file.lastModified,
                                            System.currentTimeMillis(),
                                            DateUtils.MINUTE_IN_MILLIS,
                                        ).toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
