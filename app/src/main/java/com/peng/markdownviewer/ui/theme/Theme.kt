package com.peng.markdownviewer.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AccentSeed
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@Composable
fun AppTheme(
    themeViewModel: ThemeViewModel = viewModel(),
    content: @Composable () -> Unit
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val accentSeed by themeViewModel.accentSeed.collectAsState()
    val pureBlackDark by themeViewModel.pureBlackDark.collectAsState()
    val floatingGlass by themeViewModel.floatingGlass.collectAsState()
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
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
        onDispose {}
    }

    val dynamicScheme = if (accentSeed == AccentSeed.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val colorScheme = buildColorScheme(
        isDark = isDark,
        pureBlack = pureBlackDark,
        seed = accentSeed,
        dynamicPrimary = dynamicScheme?.primary,
        dynamicOnPrimary = dynamicScheme?.onPrimary,
        dynamicContainer = dynamicScheme?.primaryContainer,
        dynamicOnContainer = dynamicScheme?.onPrimaryContainer,
    )

    val chromeConfig = AppChromeConfig(
        isDark = isDark,
        pureBlack = pureBlackDark && isDark,
        floatingGlass = floatingGlass,
    )

    CompositionLocalProvider(LocalAppChromeConfig provides chromeConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(appFont.fontFamily),
            content = content
        )
    }
}
