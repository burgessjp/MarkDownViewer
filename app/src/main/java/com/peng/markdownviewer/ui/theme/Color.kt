package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 纸感配色（spec: docs/superpowers/specs/2026-11-07-paper-design-system-design.md）：
// 暖纸底 + 墨色文字 + 单一墨蓝强调；tertiary 暖金留给收藏星标。

// --- 浅色「纸」 ---
private val Paper = Color(0xFFFAF7F2)
private val PaperLowest = Color(0xFFFDFCF9)
private val PaperSunken = Color(0xFFF4F0E8)
private val PaperContainer = Color(0xFFEFEAE0)
private val PaperContainerHigh = Color(0xFFEAE4D8)
private val PaperContainerHighest = Color(0xFFE4DED1)
private val Ink = Color(0xFF2B2620)
private val InkSecondary = Color(0xFF6E675C)
private val Hairline = Color(0xFFE5DFD3)
private val InkOutline = Color(0xFFA9A195)
private val InkBlue = Color(0xFF3A6EA5)
private val OnInkBlue = Color(0xFFFDFCF9)
private val InkBlueSubtle = Color(0xFFE3EAF2)
private val OnInkBlueSubtle = Color(0xFF1E3A5C)
private val PaperSecondaryContainer = Color(0xFFE7E2D6)
private val OnPaperSecondaryContainer = Color(0xFF26221C)
private val PaperRed = Color(0xFFA5423A)
private val PaperRedContainer = Color(0xFFF2DDD8)
private val OnPaperRedContainer = Color(0xFF4A1410)
private val PaperGold = Color(0xFFA87B2E)
private val PaperGoldContainer = Color(0xFFF2E7CF)
private val OnPaperGoldContainer = Color(0xFF3E2E0F)

// --- 深色「夜纸」 ---
private val NightPaper = Color(0xFF1B1916)
private val NightLowest = Color(0xFF161310)
private val NightSunken = Color(0xFF24211C)
private val NightContainer = Color(0xFF2A2620)
private val NightContainerHigh = Color(0xFF312D26)
private val NightContainerHighest = Color(0xFF3A352D)
private val NightInk = Color(0xFFE8E2D6)
private val NightInkSecondary = Color(0xFFA39C8F)
private val NightHairline = Color(0xFF33302A)
private val NightOutline = Color(0xFF857F72)
private val NightBlue = Color(0xFF7FA8D9)
private val OnNightBlue = Color(0xFF12253C)
private val NightBlueSubtle = Color(0xFF2A3542)
private val OnNightBlueSubtle = Color(0xFFD6E3F6)
private val NightSecondaryContainer = Color(0xFF33302A)
private val OnNightSecondaryContainer = Color(0xFFE7E2D6)
private val NightRed = Color(0xFFE08B84)
private val NightRedContainer = Color(0xFF5A2A25)
private val OnNightRedContainer = Color(0xFFF6DDD8)
private val NightGold = Color(0xFFC9A35C)
private val NightGoldContainer = Color(0xFF4A3A1E)
private val OnNightGoldContainer = Color(0xFFE8D5AC)

val LightColorScheme = lightColorScheme(
    primary = InkBlue,
    onPrimary = OnInkBlue,
    primaryContainer = InkBlueSubtle,
    onPrimaryContainer = OnInkBlueSubtle,
    secondary = InkSecondary,
    onSecondary = Paper,
    secondaryContainer = PaperSecondaryContainer,
    onSecondaryContainer = OnPaperSecondaryContainer,
    tertiary = PaperGold,
    onTertiary = Paper,
    tertiaryContainer = PaperGoldContainer,
    onTertiaryContainer = OnPaperGoldContainer,
    error = PaperRed,
    onError = Paper,
    errorContainer = PaperRedContainer,
    onErrorContainer = OnPaperRedContainer,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperContainerHigh,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PaperLowest,
    surfaceContainerLow = PaperSunken,
    surfaceContainer = PaperContainer,
    surfaceContainerHigh = PaperContainerHigh,
    surfaceContainerHighest = PaperContainerHighest,
    inverseSurface = Color(0xFF33302A),
    inverseOnSurface = Paper,
    inversePrimary = NightBlue,
    outline = InkOutline,
    outlineVariant = Hairline,
)

val DarkColorScheme = darkColorScheme(
    primary = NightBlue,
    onPrimary = OnNightBlue,
    primaryContainer = NightBlueSubtle,
    onPrimaryContainer = OnNightBlueSubtle,
    secondary = NightInkSecondary,
    onSecondary = NightPaper,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = OnNightSecondaryContainer,
    tertiary = NightGold,
    onTertiary = NightPaper,
    tertiaryContainer = NightGoldContainer,
    onTertiaryContainer = OnNightGoldContainer,
    error = NightRed,
    onError = NightPaper,
    errorContainer = NightRedContainer,
    onErrorContainer = OnNightRedContainer,
    background = NightPaper,
    onBackground = NightInk,
    surface = NightPaper,
    onSurface = NightInk,
    surfaceVariant = NightContainerHigh,
    onSurfaceVariant = NightInkSecondary,
    surfaceContainerLowest = NightLowest,
    surfaceContainerLow = NightSunken,
    surfaceContainer = NightContainer,
    surfaceContainerHigh = NightContainerHigh,
    surfaceContainerHighest = NightContainerHighest,
    inverseSurface = NightInk,
    inverseOnSurface = Ink,
    inversePrimary = InkBlue,
    outline = NightOutline,
    outlineVariant = NightHairline,
)
