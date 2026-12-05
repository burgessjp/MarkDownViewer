package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

/** 主题强调色种子：低彩度中性表面 + 选定主强调色，DYNAMIC 仅在 Android 12+ 生效。 */
enum class AccentSeed(val label: String) {
    BLUE("冷蓝"),
    GREEN("松绿"),
    AMBER("琥珀"),
    VIOLET("紫罗兰"),
    MONO("极简墨"),
    DYNAMIC("动态")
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

/** 正文行距档位：紧凑 / 标准 / 宽松。 */
enum class LineSpacing(val multiplier: Float, val label: String) {
    COMPACT(1.35f, "紧凑"),
    NORMAL(1.55f, "标准"),
    RELAXED(1.80f, "宽松")
}

/** 文档渲染方式：自动分流（默认）/ 原生 Compose / HTML(WebView+KaTeX)。 */
enum class RenderMode(val label: String) {
    AUTO("自动"),
    NATIVE("原生"),
    HTML("HTML")
}

class ThemePreferenceRepository(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val accentSeedKey = stringPreferencesKey("accent_seed")
    private val pureBlackKey = booleanPreferencesKey("pure_black_dark")
    private val floatingGlassKey = booleanPreferencesKey("floating_glass")
    private val fontSizeKey = stringPreferencesKey("font_size")
    private val fontFamilyKey = stringPreferencesKey("font_family")
    private val lineSpacingKey = stringPreferencesKey("line_spacing")
    private val keepScreenOnKey = booleanPreferencesKey("keep_screen_on")
    private val renderModeKey = stringPreferencesKey("render_mode")
    private val mermaidEnabledKey = booleanPreferencesKey("mermaid_enabled")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[themeKey]) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val accentSeed: Flow<AccentSeed> = context.dataStore.data.map { prefs ->
        try {
            AccentSeed.valueOf(prefs[accentSeedKey] ?: AccentSeed.BLUE.name)
        } catch (_: IllegalArgumentException) {
            AccentSeed.BLUE
        }
    }

    val pureBlackDark: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[pureBlackKey] ?: false
    }

    val floatingGlass: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[floatingGlassKey] ?: true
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

    val lineSpacing: Flow<LineSpacing> = context.dataStore.data.map { prefs ->
        try {
            LineSpacing.valueOf(prefs[lineSpacingKey] ?: LineSpacing.NORMAL.name)
        } catch (_: IllegalArgumentException) {
            LineSpacing.NORMAL
        }
    }

    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keepScreenOnKey] ?: false
    }

    val renderMode: Flow<RenderMode> = context.dataStore.data.map { prefs ->
        try {
            RenderMode.valueOf(prefs[renderModeKey] ?: RenderMode.AUTO.name)
        } catch (_: IllegalArgumentException) {
            RenderMode.AUTO
        }
    }

    val mermaidEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[mermaidEnabledKey] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[themeKey] = mode.name }
    }

    suspend fun setAccentSeed(seed: AccentSeed) {
        context.dataStore.edit { prefs -> prefs[accentSeedKey] = seed.name }
    }

    suspend fun setPureBlackDark(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[pureBlackKey] = enabled }
    }

    suspend fun setFloatingGlass(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[floatingGlassKey] = enabled }
    }

    suspend fun setFontSize(size: FontSize) {
        context.dataStore.edit { prefs -> prefs[fontSizeKey] = size.name }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { prefs -> prefs[fontFamilyKey] = font.name }
    }

    suspend fun setLineSpacing(spacing: LineSpacing) {
        context.dataStore.edit { prefs -> prefs[lineSpacingKey] = spacing.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[keepScreenOnKey] = enabled }
    }

    suspend fun setRenderMode(mode: RenderMode) {
        context.dataStore.edit { prefs -> prefs[renderModeKey] = mode.name }
    }

    suspend fun setMermaidEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[mermaidEnabledKey] = enabled }
    }
}
