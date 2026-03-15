package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

enum class FontSize(val markdownSp: Float, val plainTextSp: Float, val label: String) {
    SMALL(13f, 11f, "小"),
    SMALL_MEDIUM(15f, 13f, "偏小"),
    DEFAULT(16f, 14f, "默认"),
    MEDIUM_LARGE(18f, 16f, "偏大"),
    LARGE(20f, 18f, "大")
}

class ThemePreferenceRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val fontSizeKey = stringPreferencesKey("font_size")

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
}
