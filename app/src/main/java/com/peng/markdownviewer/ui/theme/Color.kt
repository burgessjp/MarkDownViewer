package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Midnight Editorial — Dark palette
val DarkSurface = Color(0xFF0E0E0E)
val DarkSurfaceContainerLow = Color(0xFF131313)
val DarkSurfaceContainer = Color(0xFF1A1A1A)
val DarkSurfaceContainerHigh = Color(0xFF212121)
val DarkSurfaceContainerHighest = Color(0xFF262626)
val DarkSurfaceVariant = Color(0xFF262626)
val DarkOnSurfaceVariant = Color(0xFFADAAAA)
val DarkPrimary = Color(0xFF5FB6EF)
val DarkPrimaryContainer = Color(0xFF50A9E0)
val DarkOnPrimary = Color.White
val DarkOnPrimaryContainer = Color.White
val DarkSecondary = Color(0xFF49ACFF)
val DarkOnSecondary = Color.White
val DarkSecondaryContainer = Color(0xFF1A3A5C)
val DarkOnSecondaryContainer = Color(0xFFC8E6FF)
val DarkOnSurface = Color(0xFFE8E6E3)
val DarkOutline = Color(0xFF3A3A3A)
val DarkOutlineVariant = Color(0xFF2A2A2A)
val DarkSurfaceTint = Color(0xFF5FB6EF)
val DarkError = Color(0xFFFF6B6B)
val DarkOnError = Color.White
val DarkErrorContainer = Color(0xFF3D1212)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
val DarkBackground = Color(0xFF0E0E0E)
val DarkOnBackground = Color(0xFFE8E6E3)

// Midnight Editorial — Light palette (symmetric flip)
val LightSurface = Color(0xFFFAFAFA)
val LightSurfaceContainerLow = Color(0xFFF5F5F5)
val LightSurfaceContainer = Color(0xFFEFEFEF)
val LightSurfaceContainerHigh = Color(0xFFE8E8E8)
val LightSurfaceContainerHighest = Color(0xFFE0E0E0)
val LightSurfaceVariant = Color(0xFFE8E8E8)
val LightOnSurfaceVariant = Color(0xFF6B6B6B)
val LightPrimary = Color(0xFF2A8FCC)
val LightPrimaryContainer = Color(0xFF2483BC)
val LightOnPrimary = Color.White
val LightOnPrimaryContainer = Color.White
val LightSecondary = Color(0xFF1A7AB5)
val LightOnSecondary = Color.White
val LightSecondaryContainer = Color(0xFFD0EAFF)
val LightOnSecondaryContainer = Color(0xFF0E1D2A)
val LightOnSurface = Color(0xFF1A1A1A)
val LightOutline = Color(0xFFD0D0D0)
val LightOutlineVariant = Color(0xFFE0E0E0)
val LightSurfaceTint = Color(0xFF2A8FCC)
val LightError = Color(0xFFD32F2F)
val LightOnError = Color.White
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)
val LightBackground = Color(0xFFFAFAFA)
val LightOnBackground = Color(0xFF1A1A1A)

val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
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
