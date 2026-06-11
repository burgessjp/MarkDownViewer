package com.peng.markdownviewer.ui.screen

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Code
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import android.content.ClipData
import android.content.ClipDescription
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.theme.typeface
import kotlinx.coroutines.launch
import com.peng.markdownviewer.ui.component.FloatingActionBar
import com.peng.markdownviewer.ui.component.FloatingAction
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.component.MarkdownContent
import com.peng.markdownviewer.ui.component.PdfView
import com.peng.markdownviewer.ui.component.TocHeading
import com.peng.markdownviewer.ui.component.extractHeadings
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ShareState
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    markdownViewModel: MarkdownViewModel = viewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by markdownViewModel.uiState.collectAsState()
    val shareState by markdownViewModel.shareState.collectAsState()
    val isFavorited by markdownViewModel.isFavorited.collectAsState()
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val backgroundColor = if (isDark) AndroidColor.parseColor("#0E0E0E") else AndroidColor.parseColor("#FAFAFA")
    val textColor = if (isDark) AndroidColor.parseColor("#E8E6E3") else AndroidColor.parseColor("#1A1A1A")

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var menuExpanded by remember { mutableStateOf(false) }
    var showRawSource by remember { mutableStateOf(false) }
    val markdownScrollState = rememberScrollState()
    var showTocSheet by remember { mutableStateOf(false) }
    val headingPositions = remember { mutableStateMapOf<Int, Int>() }
    var scrollContainerRootY by remember { mutableIntStateOf(0) }

    val headings = remember(uiState) {
        val state = uiState
        if (state is MarkdownUiState.Success) extractHeadings(state.content) else emptyList()
    }

    // Hold reference to the rendered markdown View for screenshot capture
    var plainTextView by remember { mutableStateOf<View?>(null) }

    // Permission launcher for API 26-28 save to gallery
    var pendingSaveAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingSaveAfterPermission) {
            pendingSaveAfterPermission = false
            plainTextView?.let { markdownViewModel.saveAsImage(it, backgroundColor) }
        } else if (!granted) {
            pendingSaveAfterPermission = false
            markdownViewModel.onPermissionDenied()
        }
    }

    // Handle share state changes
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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            IosInlineAppBar(
                title = title,
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "更多选项",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText) {
                                    DropdownMenuItem(
                                        text = { Text("复制全文") },
                                        onClick = {
                                            menuExpanded = false
                                            val content = when (val state = uiState) {
                                                is MarkdownUiState.Success -> state.content
                                                is MarkdownUiState.PlainText -> state.content
                                                else -> return@DropdownMenuItem
                                            }
                                            scope.launch {
                                                clipboard.setClipEntry(
                                                    ClipData.newPlainText("content", content).toClipEntry()
                                                )
                                                snackbarHostState.showSnackbar("已复制到剪贴板")
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }
                                if (uiState is MarkdownUiState.PlainText) {
                                    DropdownMenuItem(
                                        text = { Text("保存为图片") },
                                        onClick = {
                                            menuExpanded = false
                                            val view = plainTextView ?: return@DropdownMenuItem
                                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                                pendingSaveAfterPermission = true
                                                permissionLauncher.launch(
                                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                                )
                                            } else {
                                                markdownViewModel.saveAsImage(view, backgroundColor)
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Save,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("分享图片") },
                                        onClick = {
                                            menuExpanded = false
                                            val view = plainTextView ?: return@DropdownMenuItem
                                            markdownViewModel.shareAsImage(view, backgroundColor)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("分享文件") },
                                    onClick = {
                                        menuExpanded = false
                                        markdownViewModel.shareFile()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
            )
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
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = state.content,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { coords ->
                                    scrollContainerRootY = coords.positionInRoot().y.toInt()
                                }
                                .verticalScroll(markdownScrollState)
                        ) {
                            MarkdownContent(
                                markdown = state.content,
                                modifier = Modifier.fillMaxSize(),
                                headings = headings,
                                onHeadingPositioned = { index, y ->
                                    headingPositions[index] = y - scrollContainerRootY + markdownScrollState.value
                                },
                            )
                        }
                    }
                }

                is MarkdownUiState.PlainText -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                TextView(ctx).apply {
                                    typeface = appFont.typeface
                                    setTextIsSelectable(true)
                                    setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.plainTextSp)
                                    setTextColor(textColor)
                                    val padding = (16 * ctx.resources.displayMetrics.density).toInt()
                                    setPadding(padding, padding, padding, padding)
                                    plainTextView = this
                                }
                            },
                            update = { textView ->
                                textView.setTextColor(textColor)
                                textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.plainTextSp)
                                textView.typeface = appFont.typeface
                                textView.text = state.content
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                is MarkdownUiState.PdfReady -> {
                    PdfView(
                        uri = state.uri,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                is MarkdownUiState.Error -> {
                    ErrorContent(
                        message = state.message,
                        modifier = Modifier.align(Alignment.Center)
                    )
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
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Floating action bar
            if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
                FloatingActionBar(
                    actions = buildList {
                        add(FloatingAction(
                            icon = {
                                Icon(
                                    imageVector = if (isFavorited) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFavorited) "取消收藏" else "收藏",
                                    tint = if (isFavorited) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = "收藏",
                            onClick = { markdownViewModel.toggleFavorite() },
                        ))
                        if (uiState is MarkdownUiState.Success) {
                            add(FloatingAction(
                                icon = {
                                    Icon(
                                        imageVector = if (showRawSource) Icons.AutoMirrored.Rounded.Article else Icons.Rounded.Code,
                                        contentDescription = if (showRawSource) "查看渲染" else "查看原文",
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = "源码",
                                onClick = { showRawSource = !showRawSource },
                            ))
                        }
                        if (uiState is MarkdownUiState.Success && !showRawSource && headings.isNotEmpty()) {
                            add(FloatingAction(
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.List,
                                        contentDescription = "目录",
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = "目录",
                                onClick = { showTocSheet = true },
                            ))
                        }
                        add(FloatingAction(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "分享",
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = "分享",
                            onClick = {
                                if (uiState is MarkdownUiState.PlainText) {
                                    val view = plainTextView
                                    if (view != null) markdownViewModel.shareAsImage(view, backgroundColor)
                                } else {
                                    markdownViewModel.shareFile()
                                }
                            },
                        ))
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp),
                )
            }
        }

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
                        val scrollY = markdownScrollState.value
                        headingPositions.entries
                            .filter { it.value <= scrollY + 1 }
                            .maxByOrNull { it.value }
                            ?.key ?: headings.firstOrNull()?.index ?: -1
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
                                    val targetY = headingPositions[heading.index]
                                    if (targetY != null) {
                                        scope.launch {
                                            markdownScrollState.animateScrollTo(targetY)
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
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
    }
}
