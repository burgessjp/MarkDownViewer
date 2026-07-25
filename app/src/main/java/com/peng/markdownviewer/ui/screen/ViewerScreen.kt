package com.peng.markdownviewer.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.rememberMarkdownState
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.ui.component.LazyMarkdownContent
import com.peng.markdownviewer.ui.component.MarkdownContent
import com.peng.markdownviewer.ui.component.PdfView
import com.peng.markdownviewer.ui.component.ReadingSettingsSheet
import com.peng.markdownviewer.ui.component.extractHeadings
import com.peng.markdownviewer.ui.component.nodeIndexForOffset
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.AppTheme
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.resolveColors
import com.peng.markdownviewer.ui.theme.toExportPalette
import com.peng.markdownviewer.ui.util.PdfExporter
import com.peng.markdownviewer.ui.util.captureComposable
import com.peng.markdownviewer.ui.util.findMatches
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ShareState
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** 导出长图的高度上限（px），超出截断，防止超大 Bitmap OOM。 */
private const val MAX_EXPORT_HEIGHT_PX = 8192

/** 超过该字符数的 Markdown 走分块懒渲染。 */
private const val LAZY_RENDER_THRESHOLD_CHARS = 48_000

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ViewerScreen(
    markdownViewModel: MarkdownViewModel = viewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by markdownViewModel.uiState.collectAsState()
    val shareState by markdownViewModel.shareState.collectAsState()
    val isFavorited by markdownViewModel.isFavorited.collectAsState()
    val savedProgress by markdownViewModel.savedProgress.collectAsState()
    val currentUri by markdownViewModel.currentUri.collectAsState()
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val readingTheme by themeViewModel.readingTheme.collectAsState()
    val readingColors = readingTheme.resolveColors()

    val fontFamilyCss = when (appFont) {
        AppFont.SERIF -> "serif"
        AppFont.SANS_SERIF -> "sans-serif"
        AppFont.MONOSPACE -> "monospace"
    }

    val backgroundColor = readingColors.background.toArgb()

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var menuExpanded by remember { mutableStateOf(false) }
    var showRawSource by remember { mutableStateOf(false) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // MD 渲染与 TXT 共用一个滚动容器，阅读进度/搜索定位因此统一
    val contentScrollState = rememberScrollState()
    // 长文档（懒渲染）使用 LazyListState，进度按块下标记录
    val lazyListState = rememberLazyListState()
    val headingPositions = remember { mutableStateMapOf<Int, Int>() }
    var scrollContainerRootY by remember { mutableIntStateOf(0) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // --- 页内搜索 ---
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var currentMatchIndex by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }

    val documentContent = when (val state = uiState) {
        is MarkdownUiState.Success -> state.content
        is MarkdownUiState.PlainText -> state.content
        else -> null
    }
    val matches = remember(searchQuery, documentContent) {
        documentContent?.let { findMatches(it, searchQuery) } ?: emptyList()
    }

    val headings = remember(uiState) {
        val state = uiState
        if (state is MarkdownUiState.Success) extractHeadings(state.content) else emptyList()
    }

    // 长文档（懒渲染）：整文一次解析，渲染按顶层节点懒加载
    val bigContent = (uiState as? MarkdownUiState.Success)
        ?.content
        ?.takeIf { it.length > LAZY_RENDER_THRESHOLD_CHARS }
    val lazyStateHolder = if (bigContent != null) {
        rememberMarkdownState(content = bigContent)
    } else null
    val lazyParseState = lazyStateHolder?.state?.collectAsState()
    val lazyState = lazyParseState?.value
    val lazyNodes = (lazyState as? State.Success)?.node?.children

    val matchHighlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val currentMatchHighlightColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)

    fun jumpToMatch(index: Int) {
        if (matches.isEmpty() || index !in matches.indices) return
        val offset = matches[index]
        when (uiState) {
            is MarkdownUiState.Success -> {
                if (showRawSource) showRawSource = false
                val nodes = lazyNodes
                if (nodes != null) {
                    // 懒渲染：按节点下标跳转
                    scope.launch {
                        lazyListState.animateScrollToItem(
                            nodeIndexForOffset(nodes, offset)
                        )
                    }
                } else {
                    // 近似定位：滚动到命中位置之前最近的标题
                    val heading = headings.lastOrNull { it.sourceOffset <= offset }
                    val targetY = heading?.let { headingPositions[it.index] } ?: 0
                    scope.launch {
                        contentScrollState.animateScrollTo((targetY - 16).coerceAtLeast(0))
                    }
                }
            }
            is MarkdownUiState.PlainText -> {
                val layout = textLayoutResult ?: return
                val line = layout.getLineForOffset(offset)
                val y = layout.getLineTop(line).toInt() - 160
                scope.launch {
                    contentScrollState.animateScrollTo(y.coerceAtLeast(0))
                }
            }
            else -> {}
        }
    }

    // 匹配集合变化时回到第一条
    LaunchedEffect(matches) {
        currentMatchIndex = 0
        if (searchActive && matches.isNotEmpty()) jumpToMatch(0)
    }

    // --- chrome 自动隐藏（M3 滚动行为）---
    val topBarBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val bottomBarBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior()

    // --- 沉浸阅读：顶栏完全收起时连状态栏一起隐藏，展开即恢复 ---
    val activity = context as? ComponentActivity
    LaunchedEffect(Unit) {
        snapshotFlow { topBarBehavior.state.collapsedFraction >= 0.99f }
            .collect { hidden ->
                val window = activity?.window ?: return@collect
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (hidden) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
    }

    // --- 阅读进度：恢复 + 防抖保存 ---
    var progressRestored by remember(currentUri) { mutableStateOf(false) }
    LaunchedEffect(savedProgress, contentScrollState.maxValue, lazyNodes, progressRestored) {
        val progress = savedProgress ?: return@LaunchedEffect
        if (progressRestored) return@LaunchedEffect
        val nodes = lazyNodes
        if (nodes != null) {
            lazyListState.scrollToItem(progress.position.coerceIn(0, nodes.lastIndex))
            progressRestored = true
        } else if (contentScrollState.maxValue > 0) {
            val fraction = progress.position.toFloat() / progress.maxValue.toFloat()
            contentScrollState.scrollTo((fraction * contentScrollState.maxValue).toInt())
            progressRestored = true
        }
    }
    // 整页渲染（MD/TXT）：按像素位置保存
    LaunchedEffect(currentUri) {
        snapshotFlow { contentScrollState.value to contentScrollState.maxValue }
            .debounce(600)
            .collect { (value, max) ->
                // maxValue 在未完成测量时是 Int.MAX_VALUE，跳过避免写入垃圾进度
                if (lazyNodes == null && max > 0 && max != Int.MAX_VALUE) {
                    markdownViewModel.saveReadingProgress(value, max)
                }
            }
    }
    // 懒渲染（长文档）：按节点下标保存
    LaunchedEffect(currentUri, lazyNodes?.size) {
        val nodes = lazyNodes ?: return@LaunchedEffect
        snapshotFlow { lazyListState.firstVisibleItemIndex }
            .debounce(600)
            .collect { index ->
                markdownViewModel.saveReadingProgress(index, nodes.size)
            }
    }
    val readingProgress by remember {
        derivedStateOf {
            val nodes = lazyNodes
            if (nodes != null && nodes.isNotEmpty()) {
                ((lazyListState.firstVisibleItemIndex + 1).toFloat() / nodes.size)
                    .coerceIn(0f, 1f)
            } else {
                val max = contentScrollState.maxValue
                if (max > 0 && max != Int.MAX_VALUE) {
                    contentScrollState.value.toFloat() / max
                } else 0f
            }
        }
    }

    // --- 导出长图（离屏 Compose 渲染，MD/TXT 统一）---
    fun exportAsImage() {
        val state = uiState
        if (state !is MarkdownUiState.Success && state !is MarkdownUiState.PlainText) return
        val activity = context as? ComponentActivity ?: return
        scope.launch {
            try {
                val widthPx = context.resources.displayMetrics.widthPixels
                val result = captureComposable(
                    activity = activity,
                    widthPx = widthPx,
                    maxHeightPx = MAX_EXPORT_HEIGHT_PX,
                    backgroundColor = backgroundColor,
                ) {
                    AppTheme(themeViewModel = themeViewModel) {
                        when (state) {
                            is MarkdownUiState.Success -> MarkdownContent(
                                markdown = state.content,
                                themeViewModel = themeViewModel,
                                readingTheme = readingTheme,
                            )
                            is MarkdownUiState.PlainText -> Text(
                                text = state.content,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = fontSize.plainTextSp.sp,
                                ),
                                color = readingColors.onBackground,
                                modifier = Modifier.padding(16.dp),
                            )
                            else -> {}
                        }
                    }
                }
                if (result.truncated) {
                    snackbarHostState.showSnackbar("内容过长，图片已截断")
                }
                markdownViewModel.saveAsImage(result.bitmap)
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("导出图片失败：${e.message ?: "未知错误"}")
            }
        }
    }

    // API 26-28 保存到相册需要存储权限
    var pendingExportAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingExportAfterPermission) {
            exportAsImage()
        } else if (!granted) {
            markdownViewModel.onPermissionDenied()
        }
        pendingExportAfterPermission = false
    }
    fun requestExportAsImage() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            pendingExportAfterPermission = true
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            exportAsImage()
        }
    }

    // --- 分享状态处理 ---
    LaunchedEffect(shareState) {
        when (val state = shareState) {
            is ShareState.SaveSuccess -> {
                snackbarHostState.showSnackbar("已保存到相册")
                markdownViewModel.resetShareState()
            }
            is ShareState.ShareReady -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, state.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "分享图片"))
                markdownViewModel.resetShareState()
            }
            is ShareState.ShareFileReady -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = state.mimeType
                    putExtra(Intent.EXTRA_STREAM, state.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "分享文件"))
                markdownViewModel.resetShareState()
            }
            is ShareState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                markdownViewModel.resetShareState()
            }
            else -> {}
        }
    }

    val title = when (val state = uiState) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.PlainText -> state.fileName
        is MarkdownUiState.PdfReady -> state.fileName
        is MarkdownUiState.Loading -> "加载中..."
        is MarkdownUiState.Error -> "错误"
        else -> "Markdown Viewer"
    }
    val contentReady = uiState is MarkdownUiState.Success ||
            uiState is MarkdownUiState.PlainText ||
            uiState is MarkdownUiState.PdfReady
    val searchable = uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText

    Scaffold(
        modifier = Modifier
            .nestedScroll(topBarBehavior.nestedScrollConnection)
            .nestedScroll(bottomBarBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = AppIcons.ArrowLeft,
                                contentDescription = "返回",
                            )
                        }
                    },
                    actions = {
                        if (contentReady) {
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = AppIcons.DotsThreeVertical,
                                        contentDescription = "更多选项",
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (uiState is MarkdownUiState.Success) {
                                        DropdownMenuItem(
                                            text = { Text(if (showRawSource) "查看渲染" else "查看源码") },
                                            onClick = {
                                                menuExpanded = false
                                                showRawSource = !showRawSource
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (showRawSource) AppIcons.Article else AppIcons.Code,
                                                    contentDescription = null
                                                )
                                            }
                                        )
                                    }
                                    if (searchable) {
                                        DropdownMenuItem(
                                            text = { Text("复制全文") },
                                            onClick = {
                                                menuExpanded = false
                                                val content = documentContent ?: return@DropdownMenuItem
                                                scope.launch {
                                                    clipboard.setClipEntry(
                                                        android.content.ClipData.newPlainText("content", content).toClipEntry()
                                                    )
                                                    snackbarHostState.showSnackbar("已复制到剪贴板")
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(imageVector = AppIcons.Copy, contentDescription = null)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("导出为图片") },
                                            onClick = {
                                                menuExpanded = false
                                                requestExportAsImage()
                                            },
                                            leadingIcon = {
                                                Icon(imageVector = AppIcons.FloppyDisk, contentDescription = null)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("导出为 HTML") },
                                            onClick = {
                                                menuExpanded = false
                                                markdownViewModel.exportAsHtml(
                                                    palette = readingColors.toExportPalette(),
                                                    fontSizeCss = fontSize.markdownSp,
                                                    fontFamilyCss = fontFamilyCss,
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(imageVector = AppIcons.Code, contentDescription = null)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("导出为 PDF") },
                                            onClick = {
                                                menuExpanded = false
                                                val html = markdownViewModel.buildHtml(
                                                    palette = readingColors.toExportPalette(),
                                                    fontSizeCss = fontSize.markdownSp,
                                                    fontFamilyCss = fontFamilyCss,
                                                )
                                                val activity = context as? ComponentActivity
                                                if (html != null && activity != null) {
                                                    PdfExporter.export(activity, html, title)
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(imageVector = AppIcons.FilePdf, contentDescription = null)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("阅读设置") },
                                        onClick = {
                                            menuExpanded = false
                                            showSettingsSheet = true
                                        },
                                        leadingIcon = {
                                            Icon(imageVector = AppIcons.TextAa, contentDescription = null)
                                        }
                                    )
                                }
                            }
                        }
                    },
                    scrollBehavior = topBarBehavior,
                )

                // 页内搜索条
                if (searchActive && searchable) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            placeholder = { Text("在文档中查找") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (matches.isNotEmpty()) {
                                        val next = (currentMatchIndex + 1) % matches.size
                                        currentMatchIndex = next
                                        jumpToMatch(next)
                                    }
                                }
                            ),
                        )
                        Text(
                            text = if (matches.isEmpty()) "0/0" else "${currentMatchIndex + 1}/${matches.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            onClick = {
                                if (matches.isNotEmpty()) {
                                    val prev = (currentMatchIndex - 1 + matches.size) % matches.size
                                    currentMatchIndex = prev
                                    jumpToMatch(prev)
                                }
                            },
                            enabled = matches.isNotEmpty(),
                        ) {
                            Icon(AppIcons.CaretUp, contentDescription = "上一个")
                        }
                        IconButton(
                            onClick = {
                                if (matches.isNotEmpty()) {
                                    val next = (currentMatchIndex + 1) % matches.size
                                    currentMatchIndex = next
                                    jumpToMatch(next)
                                }
                            },
                            enabled = matches.isNotEmpty(),
                        ) {
                            Icon(AppIcons.CaretDown, contentDescription = "下一个")
                        }
                        IconButton(onClick = {
                            searchActive = false
                            searchQuery = ""
                        }) {
                            Icon(AppIcons.X, contentDescription = "关闭搜索")
                        }
                    }
                    LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                }

                // 阅读进度细线（PDF 走页码体系，不显示）
                if (searchable) {
                    LinearProgressIndicator(
                        progress = { readingProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        bottomBar = {
            if (contentReady) {
                BottomAppBar(
                    actions = {
                        if (uiState is MarkdownUiState.Success && headings.isNotEmpty()) {
                            IconButton(onClick = { showTocSheet = true }) {
                                Icon(AppIcons.List, contentDescription = "目录")
                            }
                        }
                        if (searchable) {
                            IconButton(onClick = {
                                searchActive = !searchActive
                                if (!searchActive) searchQuery = ""
                            }) {
                                Icon(AppIcons.MagnifyingGlass, contentDescription = "页内搜索")
                            }
                        }
                        IconButton(onClick = { markdownViewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (isFavorited) AppIcons.Star else AppIcons.StarBorder,
                                contentDescription = if (isFavorited) "取消收藏" else "收藏",
                                tint = if (isFavorited) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { markdownViewModel.shareFile() }) {
                            Icon(AppIcons.ShareNetwork, contentDescription = "分享文件")
                        }
                    },
                    scrollBehavior = bottomBarBehavior,
                )
            }
        }
    ) { paddingValues ->
        LaunchedEffect(uiState) {
            headingPositions.clear()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is MarkdownUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is MarkdownUiState.Success -> {
                    if (showRawSource) {
                        SelectionContainer {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(readingColors.background)
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = state.content,
                                    fontFamily = FontFamily.Monospace,
                                    color = readingColors.onBackground,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    } else {
                        when (val parseState = lazyState) {
                            is State.Success -> {
                                // 长文档：整文一次解析，节点级懒渲染
                                LazyMarkdownContent(
                                    state = parseState,
                                    listState = lazyListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(readingColors.background),
                                    readingTheme = readingTheme,
                                )
                            }
                            is State.Error -> {
                                Box(
                                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Markdown 解析失败",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            is State.Loading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            null -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(readingColors.background)
                                        .onGloballyPositioned { coords ->
                                            scrollContainerRootY = coords.positionInRoot().y.toInt()
                                        }
                                        .verticalScroll(contentScrollState)
                                ) {
                                    MarkdownContent(
                                        markdown = state.content,
                                        modifier = Modifier.fillMaxSize(),
                                        readingTheme = readingTheme,
                                        headings = headings,
                                        onHeadingPositioned = { index, y ->
                                            headingPositions[index] = y - scrollContainerRootY + contentScrollState.value
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                is MarkdownUiState.PlainText -> {
                    // Compose 渲染：搜索命中以背景色高亮，当前命中加深
                    val annotated = remember(state.content, matches, currentMatchIndex, searchQuery, searchActive) {
                        buildAnnotatedString {
                            append(state.content)
                            if (searchActive && searchQuery.isNotBlank()) {
                                matches.forEachIndexed { i, start ->
                                    addStyle(
                                        SpanStyle(
                                            background = if (i == currentMatchIndex) {
                                                currentMatchHighlightColor
                                            } else {
                                                matchHighlightColor
                                            }
                                        ),
                                        start,
                                        start + searchQuery.length,
                                    )
                                }
                            }
                        }
                    }
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(readingColors.background)
                                .verticalScroll(contentScrollState)
                        ) {
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = appFont.fontFamily,
                                    fontSize = fontSize.plainTextSp.sp,
                                ),
                                color = readingColors.onBackground,
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            )
                        }
                    }
                }

                is MarkdownUiState.PdfReady -> {
                    PdfView(
                        uri = state.uri,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                is MarkdownUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                is MarkdownUiState.Idle -> {
                    // Nothing to show
                }
            }

            // Processing overlay
            if (shareState is ShareState.Processing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 目录
        if (showTocSheet && headings.isNotEmpty()) {
            ModalBottomSheet(
                onDismissRequest = { showTocSheet = false },
            ) {
                Text(
                    text = "目录",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                HorizontalDivider()

                val currentHeadingIndex by remember {
                    derivedStateOf {
                        val nodes = lazyNodes
                        if (nodes != null) {
                            val offset = nodes.getOrNull(lazyListState.firstVisibleItemIndex)
                                ?.startOffset ?: 0
                            headings.lastOrNull { it.sourceOffset <= offset }?.index
                                ?: headings.firstOrNull()?.index ?: -1
                        } else {
                            val scrollY = contentScrollState.value
                            headingPositions.entries
                                .filter { it.value <= scrollY + 1 }
                                .maxByOrNull { it.value }
                                ?.key ?: headings.firstOrNull()?.index ?: -1
                        }
                    }
                }

                val tocListState = rememberLazyListState()

                LaunchedEffect(currentHeadingIndex) {
                    if (currentHeadingIndex >= 0) {
                        tocListState.animateScrollToItem(currentHeadingIndex)
                    }
                }

                LazyColumn(
                    state = tocListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                ) {
                    items(headings.size) { i ->
                        val heading = headings[i]
                        val isActive = heading.index == currentHeadingIndex
                        val indent = ((heading.level - 1) * 16).dp

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTocSheet = false
                                    val nodes = lazyNodes
                                    if (nodes != null) {
                                        scope.launch {
                                            lazyListState.animateScrollToItem(
                                                nodeIndexForOffset(nodes, heading.sourceOffset)
                                            )
                                        }
                                    } else {
                                        val targetY = headingPositions[heading.index]
                                        if (targetY != null) {
                                            scope.launch {
                                                contentScrollState.animateScrollTo(targetY)
                                            }
                                        }
                                    }
                                }
                                .padding(start = 16.dp + indent, end = 16.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (heading.level <= 2) 6.dp else 4.dp)
                                    .background(
                                        color = if (isActive) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        shape = CircleShape,
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = heading.title,
                                style = if (heading.level <= 2) MaterialTheme.typography.bodyMedium
                                else MaterialTheme.typography.bodySmall,
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 阅读设置
        if (showSettingsSheet) {
            ReadingSettingsSheet(
                themeMode = themeMode,
                fontSize = fontSize,
                appFont = appFont,
                readingTheme = readingTheme,
                onThemeModeChange = { themeViewModel.setThemeMode(it) },
                onFontSizeChange = { themeViewModel.setFontSize(it) },
                onFontChange = { themeViewModel.setAppFont(it) },
                onReadingThemeChange = { themeViewModel.setReadingTheme(it) },
                onDismiss = { showSettingsSheet = false },
            )
        }
    }
}
