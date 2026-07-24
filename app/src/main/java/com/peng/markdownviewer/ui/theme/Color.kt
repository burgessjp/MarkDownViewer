package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// iOS 18 — Dark palette
val DarkSurface = Color(0xFF000000)
val DarkSurfaceContainerLow = Color(0xFF1C1C1E)
val DarkSurfaceContainer = Color(0xFF1C1C1E)
val DarkSurfaceContainerHigh = Color(0xFF2C2C2E)
val DarkSurfaceContainerHighest = Color(0xFF3A3A3C)
val DarkSurfaceVariant = Color(0xFF1C1C1E)
val DarkOnSurfaceVariant = Color(0xFF8E8E93)
val DarkPrimary = Color(0xFF0A84FF)
val DarkOnPrimary = Color.White
val DarkPrimaryContainer = Color(0xFF123A5C)
val DarkOnPrimaryContainer = Color(0xFFCFE5FF)
val DarkSecondary = Color(0xFF5E5CE6)
val DarkOnSecondary = Color.White
val DarkSecondaryContainer = Color(0xFF123A5C)
val DarkOnSecondaryContainer = Color(0xFFCFE5FF)
val DarkTertiary = Color(0xFFFF9F0A)
val DarkOnTertiary = Color.White
val DarkOnSurface = Color(0xFFF2F2F7)
val DarkOutline = Color.White.copy(alpha = 0.20f)
val DarkOutlineVariant = Color.White.copy(alpha = 0.08f)
val DarkSurfaceTint = Color(0xFF0A84FF)
val DarkError = Color(0xFFFF453A)
val DarkOnError = Color.White
val DarkErrorContainer = Color(0xFF3D1212)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
val DarkBackground = Color(0xFF000000)
val DarkOnBackground = Color(0xFFF2F2F7)

// iOS 18 — Light palette
val LightSurface = Color(0xFFF2F2F7)
val LightSurfaceContainerLow = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFE5E5EA)
val LightSurfaceContainerHighest = Color(0xFFD1D1D6)
val LightSurfaceVariant = Color(0xFFFFFFFF)
val LightOnSurfaceVariant = Color(0xFF8E8E93)
val LightPrimary = Color(0xFF007AFF)
val LightOnPrimary = Color.White
val LightPrimaryContainer = Color(0xFFDCEAFF)
val LightOnPrimaryContainer = Color(0xFF007AFF)
val LightSecondary = Color(0xFF5856D6)
val LightOnSecondary = Color.White
val LightSecondaryContainer = Color(0xFFDCEAFF)
val LightOnSecondaryContainer = Color(0xFF007AFF)
val LightTertiary = Color(0xFFFF9500)
val LightOnTertiary = Color.White
val LightOnSurface = Color(0xFF1C1C1E)
val LightOutline = Color.Black.copy(alpha = 0.20f)
val LightOutlineVariant = Color.Black.copy(alpha = 0.08f)
val LightSurfaceTint = Color(0xFF007AFF)
val LightError = Color(0xFFFF3B30)
val LightOnError = Color.White
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)
val LightBackground = Color(0xFFF2F2F7)
val LightOnBackground = Color(0xFF1C1C1E)

val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceTint = DarkSurfaceTint,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    surfaceTint = LightSurfaceTint,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)
