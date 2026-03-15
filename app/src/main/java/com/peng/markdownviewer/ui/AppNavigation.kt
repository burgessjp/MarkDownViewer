package com.peng.markdownviewer.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.data.FileRepository
import com.peng.markdownviewer.ui.screen.HistoryScreen
import com.peng.markdownviewer.ui.screen.HomeScreen
import com.peng.markdownviewer.ui.screen.SettingsScreen
import com.peng.markdownviewer.ui.screen.ViewerScreen
import com.peng.markdownviewer.viewmodel.HistoryViewModel
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

object Routes {
    const val HOME = "home"
    const val VIEWER = "viewer"
    const val SETTINGS = "settings"
    const val HISTORY = "history"
}

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val startDestination = if (initialUri != null) Routes.VIEWER else Routes.HOME

    // 是否从历史记录打开（用于错误处理）
    var openedFromHistory by remember { mutableStateOf(false) }

    val fileRepository = remember { FileRepository(context.applicationContext) }

    // 监听文件加载状态，currentUri 和 uriPersisted 由 MarkdownViewModel 管理
    val uiState by markdownViewModel.uiState.collectAsState()
    val currentUri by markdownViewModel.currentUri.collectAsState()
    val uriPersisted by markdownViewModel.uriPersisted.collectAsState()
    LaunchedEffect(uiState) {
        val uri = currentUri
        when {
            uiState is MarkdownUiState.Success && uri != null -> {
                val success = uiState as MarkdownUiState.Success
                val historyUri = if (uriPersisted) {
                    uri.toString()
                } else {
                    // 权限无法持久化，复制文件到本地
                    try {
                        fileRepository.copyToLocal(uri, success.fileName).toString()
                    } catch (_: Exception) {
                        uri.toString() // 复制失败则保存原 URI
                    }
                }
                historyViewModel.addRecord(success.fileName, historyUri)
                openedFromHistory = false
            }
            uiState is MarkdownUiState.PlainText && uri != null -> {
                val plainText = uiState as MarkdownUiState.PlainText
                val historyUri = if (uriPersisted) {
                    uri.toString()
                } else {
                    try {
                        fileRepository.copyToLocal(uri, plainText.fileName).toString()
                    } catch (_: Exception) {
                        uri.toString()
                    }
                }
                historyViewModel.addRecord(plainText.fileName, historyUri)
                openedFromHistory = false
            }
            uiState is MarkdownUiState.PdfReady && uri != null -> {
                val pdfReady = uiState as MarkdownUiState.PdfReady
                val historyUri = if (uriPersisted) {
                    uri.toString()
                } else {
                    try {
                        fileRepository.copyToLocal(uri, pdfReady.fileName).toString()
                    } catch (_: Exception) {
                        uri.toString()
                    }
                }
                historyViewModel.addRecord(pdfReady.fileName, historyUri)
                openedFromHistory = false
            }
            uiState is MarkdownUiState.Error && openedFromHistory && uri != null -> {
                Toast.makeText(context, "文件不可访问，已从历史记录中移除", Toast.LENGTH_SHORT).show()
                historyViewModel.removeRecord(uri.toString())
                openedFromHistory = false
                navController.popBackStack()
            }
        }
    }

    // Load file from intent as a side effect
    LaunchedEffect(initialUri) {
        initialUri?.let {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            markdownViewModel.loadFile(it, persisted)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            openedFromHistory = false
            markdownViewModel.loadFile(it, persisted)
            navController.navigate(Routes.VIEWER)
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenFile = {
                    filePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "application/pdf"))
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.HISTORY)
                }
            )
        }

        composable(Routes.VIEWER) {
            ViewerScreen(
                markdownViewModel = markdownViewModel,
                onNavigateBack = {
                    markdownViewModel.reset()
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                themeViewModel = themeViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.HISTORY) {
            val historyRecords by historyViewModel.historyRecords.collectAsState()
            HistoryScreen(
                historyRecords = historyRecords,
                onOpenRecord = { record ->
                    val uri = Uri.parse(record.uri)
                    openedFromHistory = true
                    markdownViewModel.loadFile(uri, persisted = true) // 历史记录已保存可用 URI
                    navController.navigate(Routes.VIEWER) {
                        popUpTo(Routes.HOME)
                    }
                },
                onDeleteRecord = { uri ->
                    try {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                    historyViewModel.removeRecord(uri)
                },
                onClearAll = {
                    historyViewModel.clearAll { uris ->
                        uris.forEach { uri ->
                            try {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            } catch (_: SecurityException) { }
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
