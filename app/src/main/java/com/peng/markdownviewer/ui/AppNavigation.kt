package com.peng.markdownviewer.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.ui.screen.LibraryScreen
import com.peng.markdownviewer.ui.screen.LicensesScreen
import com.peng.markdownviewer.ui.screen.SettingsScreen
import com.peng.markdownviewer.ui.screen.ViewerScreen
import com.peng.markdownviewer.ui.theme.AppMotion
import com.peng.markdownviewer.viewmodel.HistoryViewModel
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

object Routes {
    const val VIEWER = "viewer"
    const val SETTINGS = "settings"
    const val LIBRARY = "library"
    const val LICENSES = "licenses"
}

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel(),
    libraryViewModel: LibraryViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val uiState by markdownViewModel.uiState.collectAsState()
    var openedFromHistory by remember { mutableStateOf(false) }

    // Handle file access errors from history
    LaunchedEffect(uiState) {
        if (uiState is MarkdownUiState.Error && openedFromHistory) {
            val uri = markdownViewModel.currentUri.value
            Toast.makeText(context, "文件无法访问，已从记录中移除", Toast.LENGTH_SHORT).show()
            if (uri != null) historyViewModel.deleteByUri(uri.toString())
            openedFromHistory = false
            markdownViewModel.reset()
            navController.popBackStack(Routes.LIBRARY, false)
        }
    }

    // Load initial URI if provided (deep link / intent)
    LaunchedEffect(initialUri) {
        if (initialUri != null) {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    initialUri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            markdownViewModel.loadFile(initialUri, persisted)
        }
    }

    // 运行中收到的新文件（onNewIntent，如微信再次分享）：加载后导航到查看器
    LaunchedEffect(Unit) {
        markdownViewModel.fileOpenRequests.collect {
            navController.navigate(Routes.VIEWER) {
                launchSingleTop = true
            }
        }
    }

    // File picker
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            openedFromHistory = false
            markdownViewModel.loadFile(it, persisted)
            navController.navigate(Routes.VIEWER) {
                launchSingleTop = true
            }
        }
    }

    val openFilePicker = {
        filePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "application/pdf"))
    }

    val openRecord = { record: HistoryEntity ->
        openedFromHistory = true
        val recordUri = Uri.parse(record.uri)
        markdownViewModel.loadFile(recordUri, persisted = false)
        navController.navigate(Routes.VIEWER) {
            launchSingleTop = true
        }
    }

    // 文件夹库文件：tree 权限已持久化，直接按文档 URI 打开
    val openUri = { uriString: String ->
        openedFromHistory = false
        markdownViewModel.loadFile(Uri.parse(uriString), persisted = true)
        navController.navigate(Routes.VIEWER) {
            launchSingleTop = true
        }
    }

    val startDestination = if (initialUri != null) Routes.VIEWER else Routes.LIBRARY

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(320, easing = AppMotion.EmphasizedDecelerate),
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                targetOffset = { it / 4 },
                animationSpec = tween(320, easing = AppMotion.EmphasizedDecelerate),
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                initialOffset = { it / 4 },
                animationSpec = tween(300, easing = AppMotion.EmphasizedDecelerate),
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300, easing = AppMotion.EmphasizedDecelerate),
            )
        },
    ) {
        composable(Routes.LIBRARY) {
            LibraryScreen(
                libraryViewModel = libraryViewModel,
                onOpenRecord = openRecord,
                onOpenUri = openUri,
                onOpenFile = openFilePicker,
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.VIEWER) {
            ViewerScreen(
                markdownViewModel = markdownViewModel,
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        markdownViewModel.reset()
                        navController.navigate(Routes.LIBRARY) {
                            popUpTo(Routes.LIBRARY) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                themeViewModel = themeViewModel,
                onDeleteAll = { libraryViewModel.deleteAll() },
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLicenses = { navController.navigate(Routes.LICENSES) }
            )
        }

        composable(Routes.LICENSES) {
            LicensesScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
