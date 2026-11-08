package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 冷白/石墨配色（spec: docs/superpowers/specs/2026-11-08-ui-reduction-design.md）：
// 冷白底 + 墨色文字 + 单一蓝强调（蓝只做主行动与状态色）；tertiary 暖金留给收藏星标。
// 强调蓝与桌面图标同源：浅色直接取 icon 的 #0057C9（M3 Blue40），深色为同色相提亮变体。

// --- 浅色「冷白」 ---
private val Paper = Color(0xFFFAFAFA)
private val PaperLowest = Color(0xFFFFFFFF)
private val PaperSunken = Color(0xFFF4F4F5)
private val PaperContainer = Color(0xFFF0F0F2)
private val PaperContainerHigh = Color(0xFFEBEBEE)
private val PaperContainerHighest = Color(0xFFE4E4E7)
private val Ink = Color(0xFF18181B)
private val InkSecondary = Color(0xFF71717A)
private val Hairline = Color(0xFFE4E4E7)
private val InkOutline = Color(0xFFA1A1AA)
private val InkBlue = Color(0xFF0057C9)
private val OnInkBlue = Color(0xFFFDFCF9)
private val InkBlueSubtle = Color(0xFFDCE6F6)
private val OnInkBlueSubtle = Color(0xFF10305C)
private val PaperSecondaryContainer = Color(0xFFE4E4E7)
private val OnPaperSecondaryContainer = Color(0xFF26221C)
private val PaperRed = Color(0xFFC0453E)
private val PaperRedContainer = Color(0xFFF6DEDC)
private val OnPaperRedContainer = Color(0xFF4A1410)
private val PaperGold = Color(0xFFB8892F)
private val PaperGoldContainer = Color(0xFFF2E7CF)
private val OnPaperGoldContainer = Color(0xFF3E2E0F)

// --- 深色「石墨」 ---
private val NightPaper = Color(0xFF131316)
private val NightLowest = Color(0xFF17171A)
private val NightSunken = Color(0xFF212125)
private val NightContainer = Color(0xFF1F1F23)
private val NightContainerHigh = Color(0xFF232327)
private val NightContainerHighest = Color(0xFF27272C)
private val NightInk = Color(0xFFE9E9EC)
private val NightInkSecondary = Color(0xFF8E8E96)
private val NightHairline = Color(0xFF27272C)
private val NightOutline = Color(0xFF52525B)
private val NightBlue = Color(0xFF7CA4DE)
private val OnNightBlue = Color(0xFF10151C)
private val NightBlueSubtle = Color(0xFF2A3A52)
private val OnNightBlueSubtle = Color(0xFFD6E3F6)
private val NightSecondaryContainer = Color(0xFF27272C)
private val OnNightSecondaryContainer = Color(0xFFE9E9EC)
private val NightRed = Color(0xFFE5484D)
private val NightRedContainer = Color(0xFF4A1D20)
private val OnNightRedContainer = Color(0xFFF6D9DA)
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
    inverseSurface = Color(0xFF1B1B1E),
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
