package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Telegram-style colors
val TelegramBlue = Color(0xFF2AABEE)
val TelegramBlueDark = Color(0xFF1E96D1)
val TelegramBlueLight = Color(0xFF6EC6F5)
val TelegramBlueSurface = Color(0xFFE3F2FD)

// Light theme colors
val LightPrimary = TelegramBlue
val LightOnPrimary = Color.White
val LightPrimaryContainer = Color(0xFFD0EAFF)
val LightOnPrimaryContainer = Color(0xFF001E36)
val LightSecondary = Color(0xFF526070)
val LightOnSecondary = Color.White
val LightSecondaryContainer = Color(0xFFD5E4F7)
val LightOnSecondaryContainer = Color(0xFF0E1D2A)
val LightBackground = Color.White
val LightOnBackground = Color(0xFF1A1C1E)
val LightSurface = Color.White
val LightOnSurface = Color(0xFF1A1C1E)
val LightSurfaceVariant = Color(0xFFF0F2F5)
val LightOnSurfaceVariant = Color(0xFF42474E)
val LightOutline = Color(0xFFC2C7CF)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color.White

// Dark theme colors
val DarkPrimary = TelegramBlueLight
val DarkOnPrimary = Color(0xFF003355)
val DarkPrimaryContainer = Color(0xFF004A79)
val DarkOnPrimaryContainer = Color(0xFFD0EAFF)
val DarkSecondary = Color(0xFFB9C8DA)
val DarkOnSecondary = Color(0xFF243240)
val DarkSecondaryContainer = Color(0xFF3A4857)
val DarkOnSecondaryContainer = Color(0xFFD5E4F7)
val DarkBackground = Color(0xFF1A1C1E)
val DarkOnBackground = Color(0xFFE2E2E6)
val DarkSurface = Color(0xFF1A1C1E)
val DarkOnSurface = Color(0xFFE2E2E6)
val DarkSurfaceVariant = Color(0xFF2C2F33)
val DarkOnSurfaceVariant = Color(0xFFC2C7CF)
val DarkOutline = Color(0xFF8C9199)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)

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
    outline = LightOutline,
    error = LightError,
    onError = LightOnError,
)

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
    outline = DarkOutline,
    error = DarkError,
    onError = DarkOnError,
)
