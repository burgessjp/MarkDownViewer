package com.peng.markdownviewer.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.rememberMarkdownState
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.HtmlRenderRepository
import com.peng.markdownviewer.data.RenderMode
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.FrontmatterCard
import com.peng.markdownviewer.ui.component.HtmlViewerController
import com.peng.markdownviewer.ui.component.HtmlWebViewContent
import com.peng.markdownviewer.ui.component.ImageViewerDialog
import com.peng.markdownviewer.ui.component.LazyMarkdownContent
import com.peng.markdownviewer.ui.component.MarkdownContent
import com.peng.markdownviewer.ui.component.PdfView
import com.peng.markdownviewer.ui.component.ReadingSettingsSheet
import com.peng.markdownviewer.ui.component.extractHeadings
import com.peng.markdownviewer.ui.component.nodeIndexForOffset
import com.peng.markdownviewer.ui.component.parseFrontmatter
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.theme.AnimatedFavoriteButton
import com.peng.markdownviewer.ui.theme.AppHaptics
import com.peng.markdownviewer.ui.theme.AppMotion
import com.peng.markdownviewer.ui.theme.AppShapes
import com.peng.markdownviewer.ui.theme.AppTheme
import com.peng.markdownviewer.ui.theme.DockIconButton
import com.peng.markdownviewer.ui.theme.FloatingGlassSurface
import com.peng.markdownviewer.ui.theme.pressScale
import com.peng.markdownviewer.ui.theme.readingColors
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.ui.theme.toExportPalette
import com.peng.markdownviewer.ui.util.PdfExporter
import com.peng.markdownviewer.ui.util.captureComposable
import com.peng.markdownviewer.ui.util.findMatches
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ShareState
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 导出长图的高度上限（px），超出截断，防止超大 Bitmap OOM。 */
private const val MAX_EXPORT_HEIGHT_PX = 8192

/** 超过该字符数的 Markdown 走分块懒渲染，避免整页一次性 Compose/测量阻塞主线程。 */
private const val LAZY_RENDER_THRESHOLD_CHARS = 8_000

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
    val lineSpacing by themeViewModel.lineSpacing.collectAsState()
    val keepScreenOn by themeViewModel.keepScreenOn.collectAsState()
    val renderMode by themeViewModel.renderMode.collectAsState()
    val mermaidEnabled by themeViewModel.mermaidEnabled.collectAsState()
    val readingColors = readingColors()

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
    // 当前文档临时渲染模式覆写（不修改全局设置）
    var sessionHtmlOverride by remember(currentUri) { mutableStateOf<Boolean?>(null) }

    val handleNavigateBack = {
        if (!markdownViewModel.popLinkedDocument()) {
            onNavigateBack()
        }
    }
    BackHandler { handleNavigateBack() }

    // 推入转场（~300ms）期间暂缓挂载重型正文/WebView，让滑入动画满帧跑完再平滑浮现正文
    var contentMountReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(240)
        contentMountReady = true
    }

    // 回到查看器前台时检测外部文件变更并静默刷新
    LifecycleResumeEffect(currentUri) {
        markdownViewModel.reloadIfModified()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        markdownViewModel.fileReloadedEvents.collect {
            snackbarHostState.showSnackbar("检测到文件已更新，已自动刷新")
        }
    }

    // --- Frontmatter 拆分与渲染分流：AUTO 自动检测公式/内嵌 HTML/（可选）Mermaid ---
    val parsedMarkdown = remember(uiState) {
        (uiState as? MarkdownUiState.Success)?.content?.let { parseFrontmatter(it) }
    }
    val displayMarkdown = parsedMarkdown?.body
    val autoNeedsHtml = remember(uiState, mermaidEnabled) {
        (uiState as? MarkdownUiState.Success)?.content?.let {
            needsHtmlRendering(it, mermaidEnabled = mermaidEnabled)
        } ?: false
    }
    val htmlMode = uiState is MarkdownUiState.Success && !showRawSource && when (sessionHtmlOverride) {
        true -> true
        false -> false
        null -> when (renderMode) {
            RenderMode.AUTO -> autoNeedsHtml
            RenderMode.HTML -> true
            RenderMode.NATIVE -> false
        }
    }
    val htmlController = remember { HtmlViewerController() }
    val htmlRenderRepository = remember(context) { HtmlRenderRepository(context) }
    var htmlPage by remember(currentUri) {
        mutableStateOf<Pair<String, List<android.net.Uri>>?>(null)
    }
    var webviewGeneration by remember(currentUri) { mutableIntStateOf(0) }
    var htmlImageUrl by remember { mutableStateOf<String?>(null) }

    // MD 渲染与 TXT 共用一个滚动容器，阅读进度/搜索定位因此统一
    val contentScrollState = rememberScrollState()
    val rawScrollState = rememberScrollState()
    // 长文档（懒渲染）使用 LazyListState，进度按块下标记录
    val lazyListState = rememberLazyListState()
    val headingPositions = remember { mutableStateMapOf<Int, Int>() }
    var scrollContainerRootY by remember { mutableIntStateOf(0) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var rawTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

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
    // 搜索源文：源码模式搜原文；渲染模式搜剥离 Frontmatter 后的正文，确保偏移精确对齐
    val searchSourceContent = when (val state = uiState) {
        is MarkdownUiState.Success -> if (showRawSource) state.content else (displayMarkdown ?: state.content)
        is MarkdownUiState.PlainText -> state.content
        else -> null
    }
    val matches = remember(searchQuery, searchSourceContent) {
        searchSourceContent?.let { findMatches(it, searchQuery) } ?: emptyList()
    }
    // 搜索计数/导航统一入口：HTML 模式来自 JS 桥，原生模式来自 Kotlin 匹配
    val searchTotal = if (htmlMode) htmlController.matchCount else matches.size
    val searchCurrent = if (htmlMode) htmlController.currentMatch else currentMatchIndex
    val activeMatchOffset = if (!htmlMode && searchActive && searchQuery.isNotBlank()) {
        matches.getOrNull(currentMatchIndex) ?: -1
    } else -1

    val headings = remember(displayMarkdown) {
        displayMarkdown?.let { extractHeadings(it) } ?: emptyList()
    }

    // 长文档（懒渲染）：整文一次解析，渲染按顶层节点懒加载；AUTO 走原生时同样生效
    val bigContent = displayMarkdown
        ?.takeIf { !htmlMode && !showRawSource && it.length > LAZY_RENDER_THRESHOLD_CHARS }
    val lazyStateHolder = if (bigContent != null) {
        rememberMarkdownState(content = bigContent)
    } else null
    val lazyParseState = lazyStateHolder?.state?.collectAsState()
    val lazyState = lazyParseState?.value
    val lazyNodes = (lazyState as? State.Success)?.node?.children
    val lazyHeaderCount = if (parsedMarkdown?.frontmatter != null) 1 else 0

    // 页内搜索高亮：蓝 = 状态（四色职责）；当前匹配加深透明度区分
    val matchHighlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    val currentMatchHighlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)

    fun jumpToMatch(index: Int) {
        if (htmlMode) {
            if (index in 0 until htmlController.matchCount) htmlController.gotoMatch(index)
            return
        }
        if (matches.isEmpty() || index !in matches.indices) return
        val offset = matches[index]
        when (uiState) {
            is MarkdownUiState.Success -> {
                if (showRawSource) {
                    val layout = rawTextLayoutResult ?: return
                    val line = layout.getLineForOffset(offset.coerceIn(0, layout.layoutInput.text.length))
                    val y = layout.getLineTop(line).toInt() - 160
                    scope.launch {
                        rawScrollState.animateScrollTo(y.coerceAtLeast(0))
                    }
                    return
                }
                val nodes = lazyNodes
                if (nodes != null) {
                    // 懒渲染：按节点下标跳转（含 Frontmatter 头部偏移）
                    scope.launch {
                        lazyListState.animateScrollToItem(
                            nodeIndexForOffset(nodes, offset) + lazyHeaderCount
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

    // --- chrome 自动隐藏（M3 滚动行为 + HTML 滚动方向 + 悬浮胶囊联动）---
    val topBarBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val dockVisible by remember(htmlMode) {
        derivedStateOf {
            searchActive || if (htmlMode) {
                !htmlController.chromeHidden
            } else {
                topBarBehavior.state.collapsedFraction < 0.55f
            }
        }
    }

    // --- 沉浸阅读：顶栏完全收起或 HTML 向下滚动时隐藏系统栏；阅读期可选保持常亮 ---
    val activity = context as? ComponentActivity
    DisposableEffect(keepScreenOn, activity) {
        val window = activity?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    // 状态栏图标明暗随应用主题（阅读面已无独立主题）
    val systemDark = isSystemInDarkTheme()
    DisposableEffect(themeMode, systemDark) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val light = when (themeMode) {
            ThemeMode.LIGHT -> true
            ThemeMode.DARK -> false
            ThemeMode.SYSTEM -> !systemDark
        }
        controller?.isAppearanceLightStatusBars = light
        onDispose {
            controller?.isAppearanceLightStatusBars = light
        }
    }
    LaunchedEffect(htmlMode) {
        snapshotFlow {
            if (htmlMode) {
                !searchActive && htmlController.chromeHidden
            } else {
                topBarBehavior.state.collapsedFraction >= 0.99f
            }
        }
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
            lazyListState.scrollToItem(progress.position.coerceIn(0, nodes.lastIndex) + lazyHeaderCount)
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
    LaunchedEffect(currentUri, lazyNodes?.size, lazyHeaderCount) {
        val nodes = lazyNodes ?: return@LaunchedEffect
        snapshotFlow { lazyListState.firstVisibleItemIndex }
            .debounce(600)
            .collect { index ->
                val nodeIdx = (index - lazyHeaderCount).coerceIn(0, (nodes.size - 1).coerceAtLeast(0))
                markdownViewModel.saveReadingProgress(nodeIdx, nodes.size)
            }
    }
    val readingProgress by remember(htmlMode, lazyHeaderCount) {
        derivedStateOf {
            when {
                htmlMode -> htmlController.scrollFraction
                else -> {
                    val nodes = lazyNodes
                    if (nodes != null && nodes.isNotEmpty()) {
                        val nodeIdx = (lazyListState.firstVisibleItemIndex - lazyHeaderCount).coerceAtLeast(0)
                        ((nodeIdx + 1).toFloat() / nodes.size)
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

    val htmlThemeVars = remember(readingColors, fontSize, appFont, lineSpacing, matchHighlightColor, currentMatchHighlightColor) {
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
            lineHeight = lineSpacing.multiplier,
            fontFamilyCss = fontFamilyCss,
        )
    }

    LaunchedEffect(documentContent, currentUri, htmlMode, mermaidEnabled) {
        if (!htmlMode) {
            htmlPage = null
            return@LaunchedEffect
        }
        val content = documentContent ?: return@LaunchedEffect
        val saved = savedProgress
        val fraction = if (saved != null && saved.maxValue > 0) {
            (saved.position.toFloat() / saved.maxValue).coerceIn(0f, 1f)
        } else 0f
        val (body, imageUris) = withContext(Dispatchers.Default) {
            htmlRenderRepository.prepareBody(content, currentUri)
        }
        val builtHtml = withContext(Dispatchers.Default) {
            htmlRenderRepository.buildDocument(body, htmlThemeVars, fraction, mermaidEnabled)
        }
        htmlPage = builtHtml to imageUris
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
    val handleInternalLink: (String) -> Boolean = { rawHref ->
        val href = rawHref.trim()
        when {
            href.startsWith("#") -> {
                val targetSlug = normalizeAnchorSlug(href.removePrefix("#"))
                val heading = headings.firstOrNull { normalizeAnchorSlug(it.title) == targetSlug }
                    ?: headings.firstOrNull { normalizeAnchorSlug(it.title).contains(targetSlug) }
                if (heading != null) {
                    if (htmlMode) {
                        htmlController.gotoHeading(heading.index)
                    } else {
                        val nodes = lazyNodes
                        if (nodes != null) {
                            scope.launch {
                                lazyListState.animateScrollToItem(
                                    nodeIndexForOffset(nodes, heading.sourceOffset) + lazyHeaderCount
                                )
                            }
                        } else {
                            val targetY = headingPositions[heading.index]
                            if (targetY != null) {
                                scope.launch { contentScrollState.animateScrollTo(targetY) }
                            }
                        }
                    }
                    true
                } else false
            }
            else -> {
                scope.launch {
                    val resolved = markdownViewModel.resolveRelativeMarkdownUri(href)
                    if (resolved != null) {
                        markdownViewModel.navigateToLinkedDocument(resolved, persisted = true)
                    } else {
                        snackbarHostState.showSnackbar("未在已挂载文件夹中找到 $href")
                    }
                }
                true
            }
        }
    }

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
        htmlController.onCopyText = { text ->
            scope.launch {
                clipboard.setClipEntry(
                    android.content.ClipData.newPlainText("code", text).toClipEntry()
                )
            }
        }
    }
    htmlController.onInternalLink = { href -> handleInternalLink(href) }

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
                                markdown = displayMarkdown ?: state.content,
                                themeViewModel = themeViewModel,
                                documentUri = currentUri,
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
        modifier = Modifier.nestedScroll(topBarBehavior.nestedScrollConnection),
        containerColor = readingColors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                AnimatedVisibility(
                    visible = !htmlMode || searchActive || !htmlController.chromeHidden,
                    enter = slideInVertically(
                        animationSpec = AppMotion.springStandard(),
                        initialOffsetY = { -it },
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        animationSpec = AppMotion.springStandard(),
                        targetOffsetY = { -it },
                    ) + fadeOut(),
                ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val readingHint = remember(documentContent, readingProgress, searchable) {
                                if (!searchable || documentContent.isNullOrBlank()) null
                                else formatReadingStatus(documentContent.length, readingProgress)
                            }
                            if (readingHint != null) {
                                Text(
                                    text = readingHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = readingColors.onBackground.copy(alpha = 0.56f),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = readingColors.background,
                        scrolledContainerColor = readingColors.background,
                        titleContentColor = readingColors.onBackground,
                        navigationIconContentColor = readingColors.onBackground,
                        actionIconContentColor = readingColors.onBackground,
                    ),
                    navigationIcon = {
                        val backInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = handleNavigateBack,
                            modifier = Modifier
                                .padding(start = 10.dp, end = 6.dp)
                                .size(36.dp)
                                .pressScale(backInteraction),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shadowElevation = 2.dp,
                            interactionSource = backInteraction,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.ArrowLeft,
                                    contentDescription = "返回",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    scrollBehavior = topBarBehavior,
                )
                }

                // 阅读进度细线：2dp，onBackground 8% 轨道 + link 色进度（PDF 走页码体系，不显示）
                if (searchable) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(readingColors.onBackground.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(readingProgress)
                                .height(2.dp)
                                .background(readingColors.link),
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        LaunchedEffect(uiState) {
            headingPositions.clear()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AnimatedVisibility(
                visible = contentMountReady,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(80)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is MarkdownUiState.Loading -> {
                    var showSpinner by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(150)
                        showSpinner = true
                    }
                    if (showSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                is MarkdownUiState.Success -> {
                    if (showRawSource) {
                        val rawAnnotated = remember(state.content, matches, currentMatchIndex, searchQuery, searchActive) {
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
                                            (start + searchQuery.length).coerceAtMost(state.content.length),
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
                                    .verticalScroll(rawScrollState)
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = rawAnnotated,
                                    fontFamily = FontFamily.Monospace,
                                    color = readingColors.onBackground,
                                    style = MaterialTheme.typography.bodyMedium,
                                    onTextLayout = { rawTextLayoutResult = it },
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
                                    onInternalLink = handleInternalLink,
                                    documentUri = currentUri,
                                    frontmatter = parsedMarkdown?.frontmatter,
                                    searchQuery = if (searchActive) searchQuery else "",
                                    activeMatchOffset = activeMatchOffset,
                                    matchHighlightColor = matchHighlightColor,
                                    currentMatchHighlightColor = currentMatchHighlightColor,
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
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(readingColors.background)
                                        .onGloballyPositioned { coords ->
                                            scrollContainerRootY = coords.positionInRoot().y.toInt()
                                        }
                                        .verticalScroll(contentScrollState)
                                ) {
                                    parsedMarkdown?.frontmatter?.let { fm ->
                                        FrontmatterCard(frontmatter = fm)
                                    }
                                    MarkdownContent(
                                        markdown = displayMarkdown ?: state.content,
                                        modifier = Modifier.fillMaxWidth(),
                                        headings = headings,
                                        onHeadingPositioned = { index, y ->
                                            headingPositions[index] = y - scrollContainerRootY + contentScrollState.value
                                        },
                                        onInternalLink = handleInternalLink,
                                        documentUri = currentUri,
                                        searchQuery = if (searchActive) searchQuery else "",
                                        activeMatchOffset = activeMatchOffset,
                                        matchHighlightColor = matchHighlightColor,
                                        currentMatchHighlightColor = currentMatchHighlightColor,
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
                                    lineHeight = (fontSize.plainTextSp * lineSpacing.multiplier).sp,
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
                }
            }

            // 底部居中悬浮毛玻璃胶囊工具条（支持原地形变搜索 + 滚动弹性收起）
            if (contentReady) {
                AnimatedVisibility(
                    visible = dockVisible,
                    enter = slideInVertically(
                        animationSpec = AppMotion.springStandard(),
                        initialOffsetY = { it * 2 },
                    ) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = AppMotion.springStandard(),
                    ) + fadeIn(tween(180)),
                    exit = slideOutVertically(
                        animationSpec = AppMotion.springStandard(),
                        targetOffsetY = { it * 2 },
                    ) + scaleOut(
                        targetScale = 0.92f,
                        animationSpec = AppMotion.springStandard(),
                    ) + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        FloatingViewerDock(
                        searchActive = searchActive && searchable,
                        searchQuery = searchQuery,
                        searchCurrent = searchCurrent,
                        searchTotal = searchTotal,
                        searchFocusRequester = searchFocusRequester,
                        showToc = uiState is MarkdownUiState.Success && headings.isNotEmpty(),
                        searchable = searchable,
                        isFavorited = isFavorited,
                        onOpenToc = { showTocSheet = true },
                        onOpenSearch = { searchActive = true },
                        onSearchQueryChange = { searchQuery = it },
                        onPrevMatch = {
                            if (searchTotal > 0) {
                                val prev = (searchCurrent - 1 + searchTotal) % searchTotal
                                if (htmlMode) htmlController.gotoMatch(prev) else {
                                    currentMatchIndex = prev
                                    jumpToMatch(prev)
                                }
                            }
                        },
                        onNextMatch = {
                            if (searchTotal > 0) {
                                val next = (searchCurrent + 1) % searchTotal
                                if (htmlMode) htmlController.gotoMatch(next) else {
                                    currentMatchIndex = next
                                    jumpToMatch(next)
                                }
                            }
                        },
                        onCloseSearch = {
                            searchActive = false
                            searchQuery = ""
                        },
                        onToggleFavorite = { markdownViewModel.toggleFavorite() },
                        onOpenSettings = { showSettingsSheet = true },
                        onOpenMore = { menuExpanded = true },
                    )
                    }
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

        // 更多操作底单
        if (menuExpanded && contentReady) {
            val actions = buildList {
                if (uiState is MarkdownUiState.Success) {
                    add(SheetAction(
                        label = if (htmlMode) "切换为原生渲染" else "切换为 HTML 渲染",
                        icon = AppIcons.Code,
                    ) {
                        sessionHtmlOverride = !htmlMode
                    })
                    add(SheetAction(
                        label = if (showRawSource) "查看渲染" else "查看源码",
                        icon = if (showRawSource) AppIcons.Article else AppIcons.Code,
                    ) { showRawSource = !showRawSource })
                }
                add(SheetAction("分享原文件", AppIcons.ShareNetwork) {
                    markdownViewModel.shareFile()
                })
                if (searchable) {
                    add(SheetAction("复制全文", AppIcons.Copy) {
                        val content = documentContent ?: return@SheetAction
                        scope.launch {
                            clipboard.setClipEntry(
                                android.content.ClipData.newPlainText("content", content).toClipEntry()
                            )
                            snackbarHostState.showSnackbar("已复制到剪贴板")
                        }
                    })
                    add(SheetAction(
                        label = "导出为图片",
                        icon = AppIcons.FloppyDisk,
                        enabled = !htmlMode,
                    ) { requestExportAsImage() })
                    add(SheetAction("导出为 PDF", AppIcons.FilePdf) {
                        val html = markdownViewModel.buildHtml(
                            palette = readingColors.toExportPalette(),
                            fontSizeCss = fontSize.markdownSp,
                            fontFamilyCss = fontFamilyCss,
                        )
                        val activity = context as? ComponentActivity
                        if (html != null && activity != null) {
                            PdfExporter.export(activity, html, title)
                        }
                    })
                }
            }
            ViewerActionSheet(actions = actions, onDismiss = { menuExpanded = false })
        }

        // 目录
        if (showTocSheet && headings.isNotEmpty()) {
            ModalBottomSheet(
                onDismissRequest = { showTocSheet = false },
                shape = AppShapes.Sheet,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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

                val currentHeadingIndex by remember(htmlMode, lazyHeaderCount) {
                    derivedStateOf {
                        if (htmlMode) {
                            htmlController.activeHeadingIndex.takeIf { it >= 0 }
                                ?: headings.firstOrNull()?.index ?: -1
                        } else {
                            val nodes = lazyNodes
                            if (nodes != null) {
                                val nodeIdx = (lazyListState.firstVisibleItemIndex - lazyHeaderCount).coerceAtLeast(0)
                                val offset = nodes.getOrNull(nodeIdx)?.startOffset ?: 0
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
                                    if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh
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
                                                nodeIndexForOffset(nodes, heading.sourceOffset) + lazyHeaderCount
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
                lineSpacing = lineSpacing,
                keepScreenOn = keepScreenOn,
                onFontSizeChange = { themeViewModel.setFontSize(it) },
                onFontChange = { themeViewModel.setAppFont(it) },
                onLineSpacingChange = { themeViewModel.setLineSpacing(it) },
                onKeepScreenOnChange = { themeViewModel.setKeepScreenOn(it) },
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

private val MATH_BLOCK_REGEX = Regex("""\$\$[\s\S]+?\$\$""")
private val MATH_INLINE_REGEX = Regex("""(?<!\\)\$(?!\s)([^$\n]+?)(?<!\s)\$""")
private val EMBEDDED_HTML_REGEX = Regex(
    """<(table|div|img|details|summary|iframe|svg|br|sup|sub|span|center|figure)\b""",
    RegexOption.IGNORE_CASE,
)
private val MERMAID_FENCE_REGEX = Regex("""(?m)^\s*`{3,}\s*mermaid\b""", RegexOption.IGNORE_CASE)

/** 自动分流检测：含块级/行内数学公式、常见内嵌 HTML 或（开启时）Mermaid 代码块返回 true。 */
internal fun needsHtmlRendering(markdown: String, mermaidEnabled: Boolean = false): Boolean {
    if (markdown.isBlank()) return false
    return MATH_BLOCK_REGEX.containsMatchIn(markdown) ||
        MATH_INLINE_REGEX.containsMatchIn(markdown) ||
        EMBEDDED_HTML_REGEX.containsMatchIn(markdown) ||
        (mermaidEnabled && MERMAID_FENCE_REGEX.containsMatchIn(markdown))
}

/** 将标题文本或 #anchor 标准化为可比对 slug（兼容中英文）。 */
internal fun normalizeAnchorSlug(raw: String): String {
    val decoded = try {
        java.net.URLDecoder.decode(raw, "UTF-8")
    } catch (_: Exception) {
        raw
    }
    return decoded.trim()
        .lowercase()
        .replace(Regex("""[\s_]+"""), "-")
        .replace(Regex("""[^\p{L}\p{N}\-]"""), "")
        .trim('-')
}

/** 轻量阅读状态文案：百分比 + 预计剩余阅读时间（按约 400 字/分钟估算）。 */
internal fun formatReadingStatus(charCount: Int, progress: Float): String {
    val pct = (progress.coerceIn(0f, 1f) * 100).toInt()
    val remainingChars = (charCount * (1f - progress.coerceIn(0f, 1f))).toInt()
    val remainMinutes = ((remainingChars + 399) / 400).coerceAtLeast(if (pct >= 99) 0 else 1)
    return if (remainMinutes <= 0) "已读完" else "$pct% · 约剩余 $remainMinutes 分钟"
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

/** 底部动作单项。 */
private data class SheetAction(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** 查看器底部动作单：与文档库溢出单同一语言（54dp 行、置灰禁用、无分组）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerActionSheet(
    actions: List<SheetAction>,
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
            actions.forEach { action ->
                val contentColor = if (action.enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = action.enabled, onClickLabel = action.label) {
                            action.onClick()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

/** 查看器底部悬浮毛玻璃胶囊：支持紧凑工具条与全宽页内搜索栏弹簧原地形变。 */
@Composable
private fun FloatingViewerDock(
    searchActive: Boolean,
    searchQuery: String,
    searchCurrent: Int,
    searchTotal: Int,
    searchFocusRequester: FocusRequester,
    showToc: Boolean,
    searchable: Boolean,
    isFavorited: Boolean,
    onOpenToc: () -> Unit,
    onOpenSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onCloseSearch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMore: () -> Unit,
) {
    var isSearchFocused by remember { mutableStateOf(false) }

    FloatingGlassSurface(
        modifier = Modifier.height(54.dp),
        shape = AppShapes.Pill,
        focused = searchActive && isSearchFocused,
    ) {
        AnimatedContent(
            targetState = searchActive,
            modifier = Modifier.animateContentSize(animationSpec = AppMotion.springSnappy()),
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = AppMotion.springSnappy(),
                )) togetherWith (fadeOut(tween(120)) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = AppMotion.springSnappy(),
                ))
            },
            contentAlignment = Alignment.Center,
            label = "viewerDockMorph",
        ) { inSearch ->
            if (inSearch) {
                LaunchedEffect(Unit) { searchFocusRequester.requestFocus() }
                val iconTint by animateColorAsState(
                    targetValue = if (isSearchFocused) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(180),
                    label = "viewerSearchIconTint",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.MagnifyingGlass,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "页内查找…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onNextMatch() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { isSearchFocused = it.isFocused },
                        )
                    }
                    AnimatedVisibility(
                        visible = searchQuery.isNotBlank(),
                        enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.85f),
                    ) {
                        val matchLabel = if (searchTotal > 0) "${searchCurrent + 1}/$searchTotal" else "0/0"
                        AnimatedContent(
                            targetState = matchLabel,
                            transitionSpec = {
                                (fadeIn(tween(120)) + slideInVertically { it / 2 }) togetherWith
                                    (fadeOut(tween(90)) + slideOutVertically { -it / 2 })
                            },
                            label = "matchCounter",
                        ) { countText ->
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    DockMiniAction(
                        enabled = searchTotal > 0,
                        onClick = onPrevMatch,
                    ) {
                        Icon(
                            imageVector = AppIcons.CaretUp,
                            contentDescription = "上一个",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    DockMiniAction(
                        enabled = searchTotal > 0,
                        onClick = onNextMatch,
                    ) {
                        Icon(
                            imageVector = AppIcons.CaretDown,
                            contentDescription = "下一个",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    DockMiniAction(
                        enabled = true,
                        onClick = {
                            isSearchFocused = false
                            onCloseSearch()
                        },
                    ) {
                        Icon(
                            imageVector = AppIcons.X,
                            contentDescription = "关闭搜索",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .height(54.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (showToc) {
                        DockIconButton(onClick = onOpenToc) {
                            Icon(
                                imageVector = AppIcons.List,
                                contentDescription = "目录",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (searchable) {
                        DockIconButton(onClick = onOpenSearch) {
                            Icon(
                                imageVector = AppIcons.MagnifyingGlass,
                                contentDescription = "页内搜索",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    AnimatedFavoriteButton(
                        isFavorited = isFavorited,
                        onToggle = onToggleFavorite,
                        iconSize = 20.dp,
                        buttonSize = 42.dp,
                        inactiveTint = MaterialTheme.colorScheme.onSurface,
                    )
                    DockIconButton(onClick = onOpenSettings) {
                        Text(
                            text = "Aa",
                            modifier = Modifier.semantics { contentDescription = "阅读设置" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    DockIconButton(onClick = onOpenMore) {
                        Icon(
                            imageVector = AppIcons.DotsThreeVertical,
                            contentDescription = "更多选项",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMiniAction(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            AppHaptics.tick(view)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        interactionSource = interaction,
        modifier = Modifier
            .size(32.dp)
            .pressScale(interaction, targetScale = 0.86f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
