package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Material 3 配色，以品牌蓝 #007AFF 为 seed 展开 tonal palette。
// tertiary 保留橙色族，用于收藏星标等强调场景。

// Light tones
private val Blue40 = Color(0xFF0057C9)
private val Blue80 = Color(0xFFA9C7FF)
private val Blue90 = Color(0xFFD6E3FF)
private val Blue10 = Color(0xFF001C3E)

private val Slate40 = Color(0xFF515F70)
private val Slate80 = Color(0xFFB9C7DB)
private val Slate90 = Color(0xFFD5E3F6)
private val Slate20 = Color(0xFF253140)
private val Slate10 = Color(0xFF131C2B)
private val Slate30_ = Color(0xFF3B4858)

private val Orange40 = Color(0xFF8C5000)
private val Orange80 = Color(0xFFFFB871)
private val Orange90 = Color(0xFFFFDCBE)
private val Orange20 = Color(0xFF4A2800)
private val Orange10 = Color(0xFF2E1600)
private val Orange30 = Color(0xFF6B3A00)

// Neutral surface ramp (light)
private val Neutral99 = Color(0xFFFAF9FD)
private val Neutral98 = Color(0xFFF4F3F7)
private val Neutral95 = Color(0xFFEEEDF2)
private val Neutral92 = Color(0xFFE8E7EC)
private val Neutral90 = Color(0xFFE3E2E6)

// Neutral surface ramp (dark)
private val Neutral10 = Color(0xFF1A1C1E)
private val Neutral12 = Color(0xFF1E2022)
private val Neutral15 = Color(0xFF282A2D)
private val Neutral20 = Color(0xFF333538)
private val Neutral4 = Color(0xFF0D0E11)
private val Neutral6 = Color(0xFF121316)

// Neutral variant (content/outline)
private val NV30 = Color(0xFF44474E)
private val NV50 = Color(0xFF74777F)
private val NV60 = Color(0xFF8E9099)
private val NV80 = Color(0xFFC4C6CF)

val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = Blue90,
    onPrimaryContainer = Blue10,
    secondary = Slate40,
    onSecondary = Color.White,
    secondaryContainer = Slate90,
    onSecondaryContainer = Slate10,
    tertiary = Orange40,
    onTertiary = Color.White,
    tertiaryContainer = Orange90,
    onTertiaryContainer = Orange10,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    surfaceVariant = Neutral90,
    onSurfaceVariant = NV30,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Neutral98,
    surfaceContainer = Neutral95,
    surfaceContainerHigh = Neutral92,
    surfaceContainerHighest = Neutral90,
    inverseSurface = Neutral20,
    inverseOnSurface = Neutral95,
    inversePrimary = Blue80,
    outline = NV50,
    outlineVariant = NV80,
)

val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Color(0xFF003064),
    primaryContainer = Color(0xFF004689),
    onPrimaryContainer = Blue90,
    secondary = Slate80,
    onSecondary = Slate20,
    secondaryContainer = Slate30_,
    onSecondaryContainer = Slate90,
    tertiary = Orange80,
    onTertiary = Orange20,
    tertiaryContainer = Orange30,
    onTertiaryContainer = Orange90,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Neutral6,
    onBackground = Neutral90,
    surface = Neutral6,
    onSurface = Neutral90,
    surfaceVariant = NV30,
    onSurfaceVariant = NV80,
    surfaceContainerLowest = Neutral4,
    surfaceContainerLow = Neutral10,
    surfaceContainer = Neutral12,
    surfaceContainerHigh = Neutral15,
    surfaceContainerHighest = Neutral20,
    inverseSurface = Neutral90,
    inverseOnSurface = Neutral10,
    inversePrimary = Blue40,
    outline = NV60,
    outlineVariant = NV30,
)
