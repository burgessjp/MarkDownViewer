package com.peng.markdownviewer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@Composable
fun AppTheme(
    themeViewModel: ThemeViewModel = viewModel(),
    content: @Composable () -> Unit
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val appFont by themeViewModel.appFont.collectAsState()

    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    DisposableEffect(isDark) {
        val window = (context as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !isDark
        }
        onDispose {}
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    // M3 type scale + 全局字体设置（设置页可切换衬线/无衬线/等宽，默认无衬线）
    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography(appFont.fontFamily),
        content = content
    )
}
