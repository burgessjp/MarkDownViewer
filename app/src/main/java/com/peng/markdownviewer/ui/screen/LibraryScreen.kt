package com.peng.markdownviewer.ui.screen

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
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
import com.peng.markdownviewer.ui.theme.AnimatedFavoriteButton
import com.peng.markdownviewer.ui.theme.AppHaptics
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
import kotlinx.coroutines.launch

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
    val lastReading by libraryViewModel.lastReading.collectAsState()
    val folders by libraryViewModel.folders.collectAsState()
    val libraryFiles by libraryViewModel.libraryFiles.collectAsState()
    val libraryFileMatches by libraryViewModel.libraryFileMatches.collectAsState()

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var sortMenuOpened by remember { mutableStateOf(false) }
    var unmountTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var folderDetail by remember { mutableStateOf<FolderEntity?>(null) }

    val handleSwipeDelete: (HistoryEntity) -> Unit = { record ->
        AppHaptics.click(view)
        libraryViewModel.stageDelete(record)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "已删除 ${record.fileName}",
                actionLabel = "撤销",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                libraryViewModel.cancelPendingDelete(record.id)
            } else {
                libraryViewModel.commitPendingDelete(record.id)
            }
        }
    }

    val headerCollapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 96f).coerceIn(0f, 1f)
            }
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
        SortSheet(
            sortMode = sortMode,
            onSortModeChange = { libraryViewModel.setSortMode(it) },
            onDismiss = { sortMenuOpened = false },
        )
    }

    val hasActiveFilter = showFavoritesOnly || searchQuery.isNotBlank()
    val isLibraryEmpty = documents.isEmpty() && !hasActiveFilter

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                LibraryHeader(
                    collapseFraction = headerCollapseFraction,
                    onNavigateToSettings = onNavigateToSettings,
                )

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
                        lastReading?.takeIf { searchQuery.isBlank() }?.let { doc ->
                            item(key = "continue_reading") {
                                Box(modifier = Modifier.animateItem()) {
                                    Column {
                                        ContinueReadingCard(
                                            document = doc,
                                            onClick = { onOpenRecord(doc) },
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                    }
                                }
                            }
                        }

                        item(key = "filter_and_folders") {
                            Box(modifier = Modifier.animateItem()) {
                                FilterAndFolderSection(
                                    showFavoritesOnly = showFavoritesOnly,
                                    onToggleFavorites = { wantFav ->
                                        if (wantFav != showFavoritesOnly) {
                                            libraryViewModel.toggleFavoritesFilter()
                                        }
                                    },
                                    sortMode = sortMode,
                                    onOpenSort = { sortMenuOpened = true },
                                    folders = folders,
                                    onAddFolder = { treeLauncher.launch(null) },
                                    onFolderClick = { folderDetail = it },
                                )
                            }
                        }

                        if (searchQuery.isNotBlank() && libraryFileMatches.isNotEmpty()) {
                            item(key = "lib_folder_matches") {
                                Column(modifier = Modifier.animateItem()) {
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
                        }

                        if (sortMode == SortMode.TIME) {
                            val now = System.currentTimeMillis()
                            val grouped = groupByDate(renderDocs.map { it.document.timestamp }, now)
                            grouped.forEach { group ->
                                val bucketTimestamps = group.timestamps.toSet()
                                val bucketDocs = renderDocs.filter { it.document.timestamp in bucketTimestamps }
                                if (bucketDocs.isNotEmpty()) {
                                    item(key = "group_${group.bucket}") {
                                        Column(modifier = Modifier.animateItem()) {
                                            GroupSectionLabel(text = group.bucket.label)
                                            GroupedCard {
                                                bucketDocs.forEachIndexed { idx, match ->
                                                    if (idx > 0) GroupItemDivider()
                                                    key(match.document.id) {
                                                        SwipeableDocumentRow(
                                                            match = match,
                                                            onClick = { onOpenRecord(match.document) },
                                                            onToggleFavorite = {
                                                                libraryViewModel.toggleFavorite(match.document.id)
                                                            },
                                                            onSwipeDelete = { handleSwipeDelete(match.document) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (renderDocs.isNotEmpty()) {
                            item(key = "flat_docs") {
                                Column(modifier = Modifier.animateItem()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    GroupedCard {
                                        renderDocs.forEachIndexed { idx, match ->
                                            if (idx > 0) GroupItemDivider()
                                            key(match.document.id) {
                                                SwipeableDocumentRow(
                                                    match = match,
                                                    onClick = { onOpenRecord(match.document) },
                                                    onToggleFavorite = {
                                                        libraryViewModel.toggleFavorite(match.document.id)
                                                    },
                                                    onSwipeDelete = { handleSwipeDelete(match.document) },
                                                )
                                            }
                                        }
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

            // Snackbar 悬浮于底部 Dock 之上，避免被搜索胶囊遮挡
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (isLibraryEmpty) 16.dp else 80.dp),
            )

            // 底部悬浮双胶囊 Dock（搜索 + 打开文件）
            AnimatedVisibility(
                visible = !isLibraryEmpty,
                enter = slideInVertically(
                    animationSpec = AppMotion.springStandard(),
                    initialOffsetY = { it },
                ) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = AppMotion.springStandard(),
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    animationSpec = AppMotion.springStandard(),
                    targetOffsetY = { it },
                ) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = AppMotion.springStandard(),
                ) + fadeOut(tween(140)),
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
    collapseFraction: Float,
    onNavigateToSettings: () -> Unit,
) {
    val titleSize = 28f - 8f * collapseFraction
    val verticalPadding = (12f - 4f * collapseFraction).dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "文档",
            style = MaterialTheme.typography.largeScreenTitle().copy(fontSize = titleSize.sp),
            color = MaterialTheme.colorScheme.onBackground,
        )
        CircularHeaderButton(
            onClick = onNavigateToSettings,
            contentDescription = "设置",
        ) {
            Icon(
                imageVector = AppIcons.GearSix,
                contentDescription = "设置",
                modifier = Modifier.size(19.dp),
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
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            AppHaptics.tick(view)
            onClick()
        },
        modifier = Modifier
            .size(38.dp)
            .pressScale(interaction, targetScale = 0.90f),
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
    val view = LocalView.current
    val progress = if (document.contentLength > 0) {
        (document.scrollPosition.toFloat() / document.contentLength).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceAtLeast(0.03f),
        animationSpec = AppMotion.springStandard(),
        label = "continueProgress",
    )
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            AppHaptics.tick(view)
            onClick()
        },
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, targetScale = 0.972f),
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
                        .fillMaxWidth(animatedProgress)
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
    sortMode: SortMode,
    onOpenSort: () -> Unit,
    folders: List<FolderEntity>,
    onAddFolder: () -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
) {
    val view = LocalView.current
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
            val sortInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    AppHaptics.tick(view)
                    onOpenSort()
                },
                modifier = Modifier.pressScale(sortInteraction, targetScale = 0.93f),
                shape = AppShapes.Pill,
                color = MaterialTheme.colorScheme.surfaceContainer,
                interactionSource = sortInteraction,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = sortModeLabel(sortMode),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = AppIcons.CaretDown,
                        contentDescription = "切换排序",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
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
                val chipInteraction = remember(folder.id) { MutableInteractionSource() }
                Surface(
                    onClick = {
                        AppHaptics.tick(view)
                        onFolderClick(folder)
                    },
                    modifier = Modifier.pressScale(chipInteraction, targetScale = 0.93f),
                    shape = AppShapes.Pill,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    interactionSource = chipInteraction,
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

            val addInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = {
                    AppHaptics.tick(view)
                    onAddFolder()
                },
                modifier = Modifier.pressScale(addInteraction, targetScale = 0.93f),
                shape = AppShapes.Pill,
                color = MaterialTheme.colorScheme.surfaceContainer,
                interactionSource = addInteraction,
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.Card),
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
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val fabInteraction = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    BackHandler(enabled = isFocused) {
        focusManager.clearFocus()
    }

    val searchIconTint by animateColorAsState(
        targetValue = if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "searchIconTint",
    )
    val searchScale by animateFloatAsState(
        targetValue = if (isFocused) 1.012f else 1f,
        animationSpec = AppMotion.springSnappy(),
        label = "searchFocusScale",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FloatingGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .graphicsLayer {
                    scaleX = searchScale
                    scaleY = searchScale
                },
            shape = AppShapes.Pill,
            focused = isFocused,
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
                    tint = searchIconTint,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                if (state.isFocused && !isFocused) {
                                    AppHaptics.tick(view)
                                }
                                isFocused = state.isFocused
                            },
                    )
                }
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = scaleIn(
                        initialScale = 0.6f,
                        animationSpec = AppMotion.springBouncy(),
                    ) + fadeIn(tween(150)),
                    exit = scaleOut(
                        targetScale = 0.6f,
                        animationSpec = AppMotion.springSnappy(),
                    ) + fadeOut(tween(120)),
                ) {
                    val clearInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .pressScale(clearInteraction, targetScale = 0.85f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(
                                interactionSource = clearInteraction,
                                indication = null,
                                role = Role.Button,
                            ) {
                                AppHaptics.tick(view)
                                onSearchChange("")
                            },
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

        AnimatedVisibility(
            visible = !isFocused,
            enter = expandHorizontally(
                animationSpec = AppMotion.springSnappy(),
                expandFrom = Alignment.End,
            ) + scaleIn(
                initialScale = 0.72f,
                animationSpec = AppMotion.springBouncy(),
            ) + fadeIn(tween(180)),
            exit = shrinkHorizontally(
                animationSpec = AppMotion.springSnappy(),
                shrinkTowards = Alignment.End,
            ) + scaleOut(
                targetScale = 0.72f,
                animationSpec = AppMotion.springSnappy(),
            ) + fadeOut(tween(140)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    onClick = {
                        AppHaptics.click(view)
                        onOpenFile()
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .pressScale(fabInteraction, targetScale = 0.90f),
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
    }
}

private fun sortModeLabel(mode: SortMode): String = when (mode) {
    SortMode.TIME -> "最近打开"
    SortMode.NAME -> "文件名 A–Z"
    SortMode.SIZE -> "文件大小"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortSheet(
    sortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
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
                            AppHaptics.tick(view)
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDocumentRow(
    match: DocumentMatch,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onSwipeDelete()
                true
            } else {
                false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.38f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val active = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.72f)
                },
                animationSpec = tween(160),
                label = "swipeDeleteBg",
            )
            val iconScale by animateFloatAsState(
                targetValue = if (active) 1.15f else 0.85f,
                animationSpec = AppMotion.springBouncy(),
                label = "swipeDeleteIconScale",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = AppIcons.Trash,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        },
        content = {
            DocumentRow(
                match = match,
                onClick = onClick,
                onToggleFavorite = onToggleFavorite,
            )
        },
    )
}

@Composable
private fun DocumentRow(
    match: DocumentMatch,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val record = match.document

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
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

        AnimatedFavoriteButton(
            isFavorited = record.isFavorited,
            onToggle = onToggleFavorite,
            iconSize = 19.dp,
            buttonSize = 40.dp,
            inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

            AnimatedContent(
                targetState = currentDir,
                transitionSpec = {
                    val deeper = targetState.length > initialState.length
                    (slideInHorizontally(
                        animationSpec = AppMotion.springStandard(),
                        initialOffsetX = { if (deeper) it / 3 else -it / 3 },
                    ) + fadeIn(tween(180))) togetherWith (slideOutHorizontally(
                        animationSpec = AppMotion.springStandard(),
                        targetOffsetX = { if (deeper) -it / 3 else it / 3 },
                    ) + fadeOut(tween(140)))
                },
                label = "folderDirSlide",
            ) { _ ->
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
}
