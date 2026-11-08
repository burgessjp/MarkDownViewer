package com.peng.markdownviewer.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.peng.markdownviewer.data.HtmlRenderRepository
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.HtmlViewerController
import com.peng.markdownviewer.ui.component.HtmlWebViewContent
import com.peng.markdownviewer.ui.component.ImageViewerDialog
import com.peng.markdownviewer.ui.component.LazyMarkdownContent
import com.peng.markdownviewer.ui.component.MarkdownContent
import com.peng.markdownviewer.ui.component.PdfView
import com.peng.markdownviewer.ui.component.ReadingSettingsSheet
import com.peng.markdownviewer.ui.component.extractHeadings
import com.peng.markdownviewer.ui.component.nodeIndexForOffset
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.AppTheme
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.ReadingTheme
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val renderMode by themeViewModel.renderMode.collectAsState()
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

    // --- HTML 渲染模式（add-html-render-mode）---
    // 全局设置分流：仅 Markdown 文档、非源码视图时启用 WebView 路径
    val htmlMode = renderMode == RenderMode.HTML &&
            uiState is MarkdownUiState.Success && !showRawSource
    val htmlController = remember { HtmlViewerController() }
    val htmlRenderRepository = remember(context) { HtmlRenderRepository(context) }
    var htmlPage by remember(currentUri) {
        mutableStateOf<Pair<String, List<android.net.Uri>>?>(null)
    }
    var webviewGeneration by remember(currentUri) { mutableIntStateOf(0) }
    var htmlImageUrl by remember { mutableStateOf<String?>(null) }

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
    // 搜索计数/导航统一入口：HTML 模式来自 JS 桥，原生模式来自 Kotlin 匹配
    val searchTotal = if (htmlMode) htmlController.matchCount else matches.size
    val searchCurrent = if (htmlMode) htmlController.currentMatch else currentMatchIndex

    val headings = remember(uiState) {
        val state = uiState
        if (state is MarkdownUiState.Success) extractHeadings(state.content) else emptyList()
    }

    // 长文档（懒渲染）：整文一次解析，渲染按顶层节点懒加载；HTML 模式不走懒渲染
    val bigContent = (uiState as? MarkdownUiState.Success)
        ?.content
        ?.takeIf { renderMode == RenderMode.NATIVE && it.length > LAZY_RENDER_THRESHOLD_CHARS }
    val lazyStateHolder = if (bigContent != null) {
        rememberMarkdownState(content = bigContent)
    } else null
    val lazyParseState = lazyStateHolder?.state?.collectAsState()
    val lazyState = lazyParseState?.value
    val lazyNodes = (lazyState as? State.Success)?.node?.children

    val matchHighlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val currentMatchHighlightColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)

    fun jumpToMatch(index: Int) {
        if (htmlMode) {
            if (index in 0 until htmlController.matchCount) htmlController.gotoMatch(index)
            return
        }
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

    // 匹配集合变化时回到第一条（HTML 模式由 JS 侧自动跳首条，无需这里处理）
    LaunchedEffect(matches, htmlMode) {
        currentMatchIndex = 0
        if (!htmlMode && searchActive && matches.isNotEmpty()) jumpToMatch(0)
    }

    // --- chrome 自动隐藏（M3 滚动行为）---
    val topBarBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val bottomBarBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior()

    // --- 沉浸阅读：顶栏完全收起时连状态栏一起隐藏，展开即恢复 ---
    val activity = context as? ComponentActivity
    // 状态栏图标明暗随阅读面（暖纸=深图标、墨黑=浅图标），离开查看器恢复 app 主题逻辑
    val systemDark = isSystemInDarkTheme()
    DisposableEffect(readingTheme, themeMode) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val readingLight = when (readingTheme) {
            ReadingTheme.PAPER -> when (themeMode) {
                ThemeMode.LIGHT -> true
                ThemeMode.DARK -> false
                ThemeMode.SYSTEM -> !systemDark
            }
            else -> !readingTheme.darkHint
        }
        controller?.isAppearanceLightStatusBars = readingLight
        onDispose {
            val appLight = when (themeMode) {
                ThemeMode.LIGHT -> true
                ThemeMode.DARK -> false
                ThemeMode.SYSTEM -> !systemDark
            }
            controller?.isAppearanceLightStatusBars = appLight
        }
    }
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
    val readingProgress by remember(htmlMode) {
        derivedStateOf {
            when {
                htmlMode -> htmlController.scrollFraction
                else -> {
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
        }
    }

    // --- HTML 模式：页面构建（含进度恢复分数）→ 主题热更 → 进度防抖保存 → 图片点击 ---

    val htmlThemeVars = remember(readingColors, fontSize, appFont, matchHighlightColor, currentMatchHighlightColor) {
        val palette = readingColors.toExportPalette()
        HtmlRenderRepository.ThemeVars(
            background = palette.background,
            text = palette.text,
            secondary = palette.secondary,
            codeBackground = palette.codeBackground,
            link = palette.link,
            highlight = matchHighlightColor.toCssRgba(),
            highlightCurrent = currentMatchHighlightColor.toCssRgba(),
            fontSizePx = fontSize.markdownSp.toInt(),
            lineHeight = 1.6f,
            fontFamilyCss = fontFamilyCss,
        )
    }

    LaunchedEffect(documentContent, currentUri, htmlMode) {
        if (!htmlMode) {
            htmlPage = null
            return@LaunchedEffect
        }
        val content = documentContent ?: return@LaunchedEffect
        val saved = savedProgress
        val fraction = if (saved != null && saved.maxValue > 0) {
            (saved.position.toFloat() / saved.maxValue).coerceIn(0f, 1f)
        } else 0f
        val (body, imageUris) = htmlRenderRepository.prepareBody(content, currentUri)
        htmlPage = htmlRenderRepository.buildDocument(body, htmlThemeVars, fraction) to imageUris
    }

    // 主题/字号/阅读主题切换：CSS 变量热更新，不 reload、滚动位置保持（spec: 主题即时切换）
    LaunchedEffect(htmlThemeVars, htmlPage) {
        if (htmlMode && htmlPage != null) htmlController.applyTheme(htmlThemeVars.toJson())
    }

    // 页内搜索：输入防抖后下发 JS（spec: 搜索与遍历 / 关闭清除高亮）
    LaunchedEffect(searchQuery, htmlMode, htmlPage) {
        if (!htmlMode || htmlPage == null) return@LaunchedEffect
        delay(300)
        if (searchQuery.isBlank()) htmlController.clearSearch() else htmlController.search(searchQuery)
    }

    // 进度保存：JS 上报 → 600ms 防抖落库（与原生节奏一致）
    LaunchedEffect(Unit) {
        var saveJob: Job? = null
        htmlController.onScrollChange = { position, maxValue ->
            if (maxValue > 0) {
                saveJob?.cancel()
                saveJob = scope.launch {
                    delay(600)
                    markdownViewModel.saveReadingProgress(position, maxValue)
                }
            }
        }
        htmlController.onImageClick = { url -> htmlImageUrl = url }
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
                    title = {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = readingColors.background,
                        scrolledContainerColor = readingColors.background,
                        titleContentColor = readingColors.onBackground,
                        navigationIconContentColor = readingColors.onBackground,
                        actionIconContentColor = readingColors.onBackground,
                    ),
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
                            TextButton(
                                onClick = { showSettingsSheet = true },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                Text(
                                    text = "Aa",
                                    modifier = Modifier.semantics { contentDescription = "阅读设置" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = readingColors.onBackground,
                                )
                            }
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
                                            text = {
                                                Text(
                                                    if (renderMode == RenderMode.HTML) "切换为原生渲染"
                                                    else "切换为 HTML 渲染"
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                themeViewModel.setRenderMode(
                                                    if (renderMode == RenderMode.HTML) RenderMode.NATIVE
                                                    else RenderMode.HTML
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = AppIcons.Code,
                                                    contentDescription = null
                                                )
                                            }
                                        )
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
                                            // HTML 模式下长图导出为原生专属能力（spec: 降级明示）
                                            enabled = !htmlMode,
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
                            .background(readingColors.background)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            leadingIcon = {
                                Icon(
                                    AppIcons.MagnifyingGlass,
                                    contentDescription = null,
                                    tint = readingColors.onBackground.copy(alpha = 0.65f),
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = readingColors.onBackground.copy(alpha = 0.06f),
                                unfocusedContainerColor = readingColors.onBackground.copy(alpha = 0.06f),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = readingColors.link,
                                focusedTextColor = readingColors.onBackground,
                                unfocusedTextColor = readingColors.onBackground,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchTotal > 0) {
                                        val next = (searchCurrent + 1) % searchTotal
                                        if (htmlMode) htmlController.gotoMatch(next) else {
                                            currentMatchIndex = next
                                            jumpToMatch(next)
                                        }
                                    }
                                }
                            ),
                        )
                        Text(
                            text = if (searchTotal == 0) "0/0" else "${searchCurrent + 1}/$searchTotal",
                            style = MaterialTheme.typography.bodySmall,
                            color = readingColors.onBackground.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            onClick = {
                                if (searchTotal > 0) {
                                    val prev = (searchCurrent - 1 + searchTotal) % searchTotal
                                    if (htmlMode) htmlController.gotoMatch(prev) else {
                                        currentMatchIndex = prev
                                        jumpToMatch(prev)
                                    }
                                }
                            },
                            enabled = searchTotal > 0,
                        ) {
                            Icon(
                                AppIcons.CaretUp,
                                contentDescription = "上一个",
                                tint = readingColors.onBackground.copy(alpha = 0.65f),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (searchTotal > 0) {
                                    val next = (searchCurrent + 1) % searchTotal
                                    if (htmlMode) htmlController.gotoMatch(next) else {
                                        currentMatchIndex = next
                                        jumpToMatch(next)
                                    }
                                }
                            },
                            enabled = searchTotal > 0,
                        ) {
                            Icon(
                                AppIcons.CaretDown,
                                contentDescription = "下一个",
                                tint = readingColors.onBackground.copy(alpha = 0.65f),
                            )
                        }
                        IconButton(onClick = {
                            searchActive = false
                            searchQuery = ""
                        }) {
                            Icon(
                                AppIcons.X,
                                contentDescription = "关闭搜索",
                                tint = readingColors.onBackground.copy(alpha = 0.65f),
                            )
                        }
                    }
                    LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                }

                // 阅读进度细线：1.5dp，onBackground 8% 轨道 + link 色进度（PDF 走页码体系，不显示）
                if (searchable) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(readingColors.onBackground.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(readingProgress)
                                .height(1.5.dp)
                                .background(readingColors.link),
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (contentReady) {
                BottomAppBar(
                    containerColor = readingColors.background,
                    contentColor = readingColors.onBackground,
                    actions = {
                        if (uiState is MarkdownUiState.Success && headings.isNotEmpty()) {
                            IconButton(onClick = { showTocSheet = true }) {
                                Icon(
                                    AppIcons.List,
                                    contentDescription = "目录",
                                    tint = readingColors.onBackground.copy(alpha = 0.65f),
                                )
                            }
                        }
                        if (searchable) {
                            IconButton(onClick = {
                                searchActive = !searchActive
                                if (!searchActive) searchQuery = ""
                            }) {
                                Icon(
                                    AppIcons.MagnifyingGlass,
                                    contentDescription = "页内搜索",
                                    tint = readingColors.onBackground.copy(alpha = 0.65f),
                                )
                            }
                        }
                        IconButton(onClick = { markdownViewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (isFavorited) AppIcons.Star else AppIcons.StarBorder,
                                contentDescription = if (isFavorited) "取消收藏" else "收藏",
                                tint = if (isFavorited) MaterialTheme.colorScheme.tertiary
                                else readingColors.onBackground.copy(alpha = 0.65f),
                            )
                        }
                        IconButton(onClick = { markdownViewModel.shareFile() }) {
                            Icon(
                                AppIcons.ShareNetwork,
                                contentDescription = "分享文件",
                                tint = readingColors.onBackground.copy(alpha = 0.65f),
                            )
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
                    } else if (htmlMode) {
                        // HTML 渲染模式：WebView 路径（生成完成后加载）
                        val page = htmlPage
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(readingColors.background)
                        ) {
                            if (page != null) {
                                key(webviewGeneration) {
                                    HtmlWebViewContent(
                                        html = page.first,
                                        imageUris = page.second,
                                        controller = htmlController,
                                        backgroundColor = backgroundColor,
                                        onRenderCrash = {
                                            webviewGeneration++
                                            scope.launch {
                                                snackbarHostState.showSnackbar("渲染进程异常，已重新加载")
                                            }
                                        },
                                    )
                                }
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = MaterialTheme.colorScheme.primary,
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
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    ),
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
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    showTocSheet = false
                                    if (htmlMode) {
                                        htmlController.gotoHeading(heading.index)
                                        return@clickable
                                    }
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
                fontSize = fontSize,
                appFont = appFont,
                readingTheme = readingTheme,
                onFontSizeChange = { themeViewModel.setFontSize(it) },
                onFontChange = { themeViewModel.setAppFont(it) },
                onReadingThemeChange = { themeViewModel.setReadingTheme(it) },
                onDismiss = { showSettingsSheet = false },
            )
        }

        // HTML 模式图片全屏缩放（复用原生查看器，coil 直读真实 URI）
        htmlImageUrl?.let { url ->
            ImageViewerDialog(
                imageUrl = url,
                onDismiss = { htmlImageUrl = null },
            )
        }
    }
}

/** Compose Color → CSS #RRGGBBAA（搜索高亮两档色）。 */
private fun Color.toCssRgba(): String {
    val argb = toArgb()
    return "#%02X%02X%02X%02X".format(
        (argb shr 16) and 0xFF,
        (argb shr 8) and 0xFF,
        argb and 0xFF,
        (argb shr 24) and 0xFF,
    )
}
