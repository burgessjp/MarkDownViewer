package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.peng.markdownviewer.data.AccentSeed

// 方案 B 配色体系（spec: docs/design-system.md）：
// 中性低彩度纸阶（冷白 / 石墨 / OLED 纯黑）+ 5 组克制种子强调色 / Android 12+ 动态主色。
// 正文与卡片表面保持近灰纯净，不被种子色染花。

// --- 浅色「冷白」中性表面 ---
private val Paper = Color(0xFFF5F6F8)
private val PaperLowest = Color(0xFFFFFFFF)
private val PaperLow = Color(0xFFF0F2F5)
private val PaperContainer = Color(0xFFECEEF2)
private val PaperContainerHigh = Color(0xFFE4E7EC)
private val PaperContainerHighest = Color(0xFFDCE0E7)
private val Ink = Color(0xFF16181D)
private val InkSecondary = Color(0xFF6F7582)
private val Hairline = Color(0xFFE5E7EC)
private val InkOutline = Color(0xFFA1A7B3)
private val PaperRed = Color(0xFFC83E37)
private val PaperRedContainer = Color(0xFFF7DFDD)
private val OnPaperRedContainer = Color(0xFF4A1410)
private val PaperGold = Color(0xFFC28A24)
private val PaperGoldContainer = Color(0xFFF3E8CF)
private val OnPaperGoldContainer = Color(0xFF3E2E0F)

// --- 深色「石墨」中性表面 ---
private val NightPaper = Color(0xFF111215)
private val NightLowest = Color(0xFF1A1C21)
private val NightLow = Color(0xFF1E2027)
private val NightContainer = Color(0xFF22252C)
private val NightContainerHigh = Color(0xFF2B2F38)
private val NightContainerHighest = Color(0xFF343944)
private val NightInk = Color(0xFFF2F3F7)
private val NightInkSecondary = Color(0xFF858C9B)
private val NightHairline = Color(0xFF262932)
private val NightOutline = Color(0xFF535966)
private val NightRed = Color(0xFFF0625D)
private val NightRedContainer = Color(0xFF4A1D20)
private val OnNightRedContainer = Color(0xFFF6D9DA)
private val NightGold = Color(0xFFDDA94B)
private val NightGoldContainer = Color(0xFF4A3A1E)
private val OnNightGoldContainer = Color(0xFFE8D5AC)

// --- 纯黑「OLED」中性表面 ---
private val OledPaper = Color(0xFF000000)
private val OledLowest = Color(0xFF101114)
private val OledLow = Color(0xFF15171C)
private val OledContainer = Color(0xFF181A1F)
private val OledContainerHigh = Color(0xFF22252C)
private val OledContainerHighest = Color(0xFF2B2F38)
private val OledHairline = Color(0xFF1E2028)

private data class AccentTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
)

private fun accentTokensFor(
    seed: AccentSeed,
    isDark: Boolean,
    dynamicPrimary: Color? = null,
    dynamicOnPrimary: Color? = null,
    dynamicContainer: Color? = null,
    dynamicOnContainer: Color? = null,
): AccentTokens {
    if (seed == AccentSeed.DYNAMIC && dynamicPrimary != null && dynamicOnPrimary != null) {
        return AccentTokens(
            primary = dynamicPrimary,
            onPrimary = dynamicOnPrimary,
            primaryContainer = dynamicContainer ?: dynamicPrimary.copy(alpha = if (isDark) 0.22f else 0.14f),
            onPrimaryContainer = dynamicOnContainer ?: if (isDark) NightInk else Ink,
        )
    }
    return if (!isDark) {
        when (seed) {
            AccentSeed.BLUE, AccentSeed.DYNAMIC -> AccentTokens(
                primary = Color(0xFF0057C9),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFDDE8FA),
                onPrimaryContainer = Color(0xFF0D2E5E),
            )
            AccentSeed.GREEN -> AccentTokens(
                primary = Color(0xFF0D7A5F),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFD8F1E9),
                onPrimaryContainer = Color(0xFF06382B),
            )
            AccentSeed.AMBER -> AccentTokens(
                primary = Color(0xFFB35C00),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFF9E5CE),
                onPrimaryContainer = Color(0xFF472300),
            )
            AccentSeed.VIOLET -> AccentTokens(
                primary = Color(0xFF6347D6),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE7E2FA),
                onPrimaryContainer = Color(0xFF241566),
            )
            AccentSeed.MONO -> AccentTokens(
                primary = Color(0xFF18181B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE4E4E7),
                onPrimaryContainer = Color(0xFF18181B),
            )
        }
    } else {
        when (seed) {
            AccentSeed.BLUE, AccentSeed.DYNAMIC -> AccentTokens(
                primary = Color(0xFF6DA3FF),
                onPrimary = Color(0xFF091830),
                primaryContainer = Color(0xFF1E3252),
                onPrimaryContainer = Color(0xFFD7E6FF),
            )
            AccentSeed.GREEN -> AccentTokens(
                primary = Color(0xFF4DD0AE),
                onPrimary = Color(0xFF062119),
                primaryContainer = Color(0xFF153B31),
                onPrimaryContainer = Color(0xFFCFF6EB),
            )
            AccentSeed.AMBER -> AccentTokens(
                primary = Color(0xFFF5A742),
                onPrimary = Color(0xFF261400),
                primaryContainer = Color(0xFF462E11),
                onPrimaryContainer = Color(0xFFFDE6C7),
            )
            AccentSeed.VIOLET -> AccentTokens(
                primary = Color(0xFFA993FF),
                onPrimary = Color(0xFF180E3E),
                primaryContainer = Color(0xFF2E2459),
                onPrimaryContainer = Color(0xFFE8E1FF),
            )
            AccentSeed.MONO -> AccentTokens(
                primary = Color(0xFFF4F4F5),
                onPrimary = Color(0xFF111114),
                primaryContainer = Color(0xFF2E3038),
                onPrimaryContainer = Color(0xFFF4F4F5),
            )
        }
    }
}

/** 供设置页圆点预览展示各预设种子的主色。 */
fun AccentSeed.previewSwatch(isDark: Boolean): Color = accentTokensFor(this, isDark).primary

fun buildColorScheme(
    isDark: Boolean,
    pureBlack: Boolean = false,
    seed: AccentSeed = AccentSeed.BLUE,
    dynamicPrimary: Color? = null,
    dynamicOnPrimary: Color? = null,
    dynamicContainer: Color? = null,
    dynamicOnContainer: Color? = null,
): ColorScheme {
    val accent = accentTokensFor(
        seed = seed,
        isDark = isDark,
        dynamicPrimary = dynamicPrimary,
        dynamicOnPrimary = dynamicOnPrimary,
        dynamicContainer = dynamicContainer,
        dynamicOnContainer = dynamicOnContainer,
    )
    val inverseAccent = accentTokensFor(seed = seed, isDark = !isDark).primary

    return if (!isDark) {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = accent.onPrimary,
            primaryContainer = accent.primaryContainer,
            onPrimaryContainer = accent.onPrimaryContainer,
            secondary = InkSecondary,
            onSecondary = PaperLowest,
            secondaryContainer = PaperContainerHigh,
            onSecondaryContainer = Ink,
            tertiary = PaperGold,
            onTertiary = PaperLowest,
            tertiaryContainer = PaperGoldContainer,
            onTertiaryContainer = OnPaperGoldContainer,
            error = PaperRed,
            onError = PaperLowest,
            errorContainer = PaperRedContainer,
            onErrorContainer = OnPaperRedContainer,
            background = Paper,
            onBackground = Ink,
            surface = Paper,
            onSurface = Ink,
            surfaceVariant = PaperContainerHigh,
            onSurfaceVariant = InkSecondary,
            surfaceContainerLowest = PaperLowest,
            surfaceContainerLow = PaperLow,
            surfaceContainer = PaperContainer,
            surfaceContainerHigh = PaperContainerHigh,
            surfaceContainerHighest = PaperContainerHighest,
            inverseSurface = Color(0xFF1B1C20),
            inverseOnSurface = Paper,
            inversePrimary = inverseAccent,
            outline = InkOutline,
            outlineVariant = Hairline,
        )
    } else {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = accent.onPrimary,
            primaryContainer = accent.primaryContainer,
            onPrimaryContainer = accent.onPrimaryContainer,
            secondary = NightInkSecondary,
            onSecondary = if (pureBlack) OledPaper else NightPaper,
            secondaryContainer = if (pureBlack) OledContainerHigh else NightContainerHigh,
            onSecondaryContainer = NightInk,
            tertiary = NightGold,
            onTertiary = if (pureBlack) OledPaper else NightPaper,
            tertiaryContainer = NightGoldContainer,
            onTertiaryContainer = OnNightGoldContainer,
            error = NightRed,
            onError = if (pureBlack) OledPaper else NightPaper,
            errorContainer = NightRedContainer,
            onErrorContainer = OnNightRedContainer,
            background = if (pureBlack) OledPaper else NightPaper,
            onBackground = NightInk,
            surface = if (pureBlack) OledPaper else NightPaper,
            onSurface = NightInk,
            surfaceVariant = if (pureBlack) OledContainerHigh else NightContainerHigh,
            onSurfaceVariant = NightInkSecondary,
            surfaceContainerLowest = if (pureBlack) OledLowest else NightLowest,
            surfaceContainerLow = if (pureBlack) OledLow else NightLow,
            surfaceContainer = if (pureBlack) OledContainer else NightContainer,
            surfaceContainerHigh = if (pureBlack) OledContainerHigh else NightContainerHigh,
            surfaceContainerHighest = if (pureBlack) OledContainerHighest else NightContainerHighest,
            inverseSurface = NightInk,
            inverseOnSurface = Ink,
            inversePrimary = inverseAccent,
            outline = NightOutline,
            outlineVariant = if (pureBlack) OledHairline else NightHairline,
        )
    }
}

val LightColorScheme: ColorScheme = buildColorScheme(isDark = false)
val DarkColorScheme: ColorScheme = buildColorScheme(isDark = true)
