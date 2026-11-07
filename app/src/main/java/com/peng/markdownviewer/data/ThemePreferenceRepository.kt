package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.peng.markdownviewer.ui.theme.ReadingTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

enum class FontSize(val markdownSp: Float, val plainTextSp: Float, val label: String) {
    SMALL(12f, 10f, "小"),
    SMALL_MEDIUM(14f, 12f, "偏小"),
    DEFAULT(15f, 13f, "默认"),
    MEDIUM_LARGE(17f, 15f, "偏大"),
    LARGE(19f, 17f, "大")
}

enum class AppFont(val displayName: String) {
    SERIF("衬线"),
    SANS_SERIF("无衬线"),
    MONOSPACE("等宽")
}

/** 文档渲染方式：原生 Compose（默认）/ HTML(WebView+KaTeX)。全局设置，非 per-document。 */
enum class RenderMode(val label: String) {
    NATIVE("原生"),
    HTML("HTML")
}

class ThemePreferenceRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val fontSizeKey = stringPreferencesKey("font_size")
    private val fontFamilyKey = stringPreferencesKey("font_family")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[themeKey]) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val fontSize: Flow<FontSize> = context.dataStore.data.map { prefs ->
        try {
            FontSize.valueOf(prefs[fontSizeKey] ?: "DEFAULT")
        } catch (_: IllegalArgumentException) {
            FontSize.DEFAULT
        }
    }

    val appFont: Flow<AppFont> = context.dataStore.data.map { prefs ->
        try {
            AppFont.valueOf(prefs[fontFamilyKey] ?: "SANS_SERIF")
        } catch (_: IllegalArgumentException) {
            AppFont.SANS_SERIF
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setFontSize(size: FontSize) {
        context.dataStore.edit { prefs ->
            prefs[fontSizeKey] = size.name
        }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { prefs ->
            prefs[fontFamilyKey] = font.name
        }
    }

    // --- 阅读主题（只作用于阅读面，与全局主题独立）---

    private val readingThemeKey = stringPreferencesKey("reading_theme")

    val readingTheme: Flow<ReadingTheme> =
        context.dataStore.data.map { prefs ->
            try {
                ReadingTheme.valueOf(
                    prefs[readingThemeKey] ?: "PAPER"
                )
            } catch (_: IllegalArgumentException) {
                ReadingTheme.PAPER
            }
        }

    suspend fun setReadingTheme(theme: ReadingTheme) {
        context.dataStore.edit { prefs ->
            prefs[readingThemeKey] = theme.name
        }
    }

    // --- 渲染方式（全局，add-html-render-mode）---

    private val renderModeKey = stringPreferencesKey("render_mode")

    val renderMode: Flow<RenderMode> = context.dataStore.data.map { prefs ->
        try {
            RenderMode.valueOf(prefs[renderModeKey] ?: "NATIVE")
        } catch (_: IllegalArgumentException) {
            RenderMode.NATIVE
        }
    }

    suspend fun setRenderMode(mode: RenderMode) {
        context.dataStore.edit { prefs ->
            prefs[renderModeKey] = mode.name
        }
    }
}
