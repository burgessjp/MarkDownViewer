package com.peng.markdownviewer.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.ui.screen.HomeScreen
import com.peng.markdownviewer.ui.screen.LibraryScreen
import com.peng.markdownviewer.ui.screen.SettingsScreen
import com.peng.markdownviewer.ui.screen.ViewerScreen
import com.peng.markdownviewer.viewmodel.HistoryViewModel
import com.peng.markdownviewer.viewmodel.LibraryViewModel
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

object Routes {
    const val HOME = "home"
    const val VIEWER = "viewer"
    const val SETTINGS = "settings"
    const val LIBRARY = "library"
}

private sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    data object Home : BottomNavItem(Routes.HOME, Icons.Rounded.Home, "首页")
    data object Library : BottomNavItem(Routes.LIBRARY, Icons.Rounded.FolderOpen, "文档库")
    data object Settings : BottomNavItem(Routes.SETTINGS, Icons.Rounded.Settings, "设置")
}

private val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Library,
    BottomNavItem.Settings
)

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel(),
    libraryViewModel: LibraryViewModel = viewModel()
) {
    val rootNavController = rememberNavController()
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
            rootNavController.popBackStack("main", false)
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
            rootNavController.navigate(Routes.VIEWER) {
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
        rootNavController.navigate(Routes.VIEWER) {
            launchSingleTop = true
        }
    }

    NavHost(
        navController = rootNavController,
        startDestination = if (initialUri != null) Routes.VIEWER else "main"
    ) {
        // Main screen with bottom nav
        composable("main") {
            MainScreen(
                markdownViewModel = markdownViewModel,
                historyViewModel = historyViewModel,
                libraryViewModel = libraryViewModel,
                themeViewModel = themeViewModel,
                onOpenFile = openFilePicker,
                onOpenRecord = openRecord
            )
        }

        // Full-screen viewer (no bottom nav)
        composable(Routes.VIEWER) {
            ViewerScreen(
                markdownViewModel = markdownViewModel,
                onNavigateBack = {
                    markdownViewModel.reset()
                    if (!rootNavController.popBackStack()) {
                        rootNavController.navigate("main") {
                            popUpTo(rootNavController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MainScreen(
    markdownViewModel: MarkdownViewModel,
    historyViewModel: HistoryViewModel,
    libraryViewModel: LibraryViewModel,
    themeViewModel: ThemeViewModel,
    onOpenFile: () -> Unit,
    onOpenRecord: (HistoryEntity) -> Unit
) {
    val tabNavController = rememberNavController()
    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val historyRecords by historyViewModel.historyRecords.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            if (currentRoute != item.route) {
                                tabNavController.navigate(item.route) {
                                    popUpTo(tabNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenFile = onOpenFile,
                    recentRecords = historyRecords.take(3),
                    onOpenRecord = onOpenRecord
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    libraryViewModel = libraryViewModel,
                    onOpenRecord = onOpenRecord
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    themeViewModel = themeViewModel
                )
            }
        }
    }
}
