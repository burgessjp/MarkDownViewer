package com.peng.markdownviewer.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.ui.screen.HomeScreen
import com.peng.markdownviewer.ui.screen.SettingsScreen
import com.peng.markdownviewer.ui.screen.ViewerScreen
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

object Routes {
    const val HOME = "home"
    const val VIEWER = "viewer"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel()
) {
    val navController = rememberNavController()

    val startDestination = if (initialUri != null) Routes.VIEWER else Routes.HOME

    // Load file as a side effect, not during composition
    LaunchedEffect(initialUri) {
        initialUri?.let {
            markdownViewModel.loadFile(it)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            markdownViewModel.loadFile(it)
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
                    filePickerLauncher.launch(arrayOf("text/*", "*/*"))
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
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
    }
}
