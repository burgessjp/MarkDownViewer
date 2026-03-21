# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

```bash
# Build debug APK
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug

# Build release APK (with ProGuard)
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleRelease

# Clean build
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Tech Stack

- **AGP 9.1.0** — Kotlin is built-in (do NOT apply `org.jetbrains.kotlin.android` plugin, it conflicts)
- **Gradle 9.3.1**, JDK 17+, compileSdk/targetSdk 36, minSdk 26
- **Kotlin 2.1.10** + Jetpack Compose (BOM 2026.03.00) + Material 3
- **multiplatform-markdown-renderer 0.39.2** (MMR) for Markdown rendering — pure Compose native, no AndroidView bridge
- **dev.snipme:highlights** for syntax highlighting (bundled via MMR code module, no kapt needed)
- Version catalog at `gradle/libs.versions.toml`

## Architecture

Single module, MVVM. Package: `com.peng.markdownviewer`.

- `data/` — Repositories: `FileRepository` (ContentResolver file reading), `ThemePreferenceRepository` (DataStore), `ShareRepository` (bitmap save/share)
- `viewmodel/` — `MarkdownViewModel` (sealed `MarkdownUiState`: Idle/Loading/Success/Error), `ThemeViewModel` (ThemeMode: LIGHT/DARK/SYSTEM)
- `ui/screen/` — Three screens: HomeScreen, ViewerScreen, SettingsScreen. Navigation via `AppNavigation.kt` with Navigation Compose
- `ui/theme/` — Telegram-style theme (primary `#2AABEE`), Serif font family, light/dark color schemes. `MarkdownTheme.kt` configures MMR colors/typography/padding/dimens
- `ui/component/MarkdownContent.kt` — Compose-native Markdown rendering via MMR's `Markdown()` Composable with custom theme and syntax highlighting

## Key Design Decisions

- MMR renders Markdown as pure Compose Composables — no AndroidView, no TextView, no WebView
- Syntax highlighting uses `dev.snipme:highlights` (Atom theme) via MMR's code module
- `annotations-java5` is excluded globally (`configurations.all { exclude(...) }`) — may be removable now that Markwon is gone
- File intent handling extracts URI from `intent.data`, `EXTRA_STREAM`, and `clipData` fallback (for WeChat compatibility)
- Theme preference persisted via DataStore, applied at Compose root via `AppTheme`
- Save/share as image for Markdown content is temporarily disabled (only works for PlainText). Compose screenshot support to be added later

## Known Issues

- Code block line numbers: not yet implemented with MMR. The previous Markwon implementation had clipping issues. A custom `codeFence` component override is planned.
- Save/share as image: only works for PlainText content currently. Markdown content needs Compose-based screenshot approach (GraphicsLayer or similar).

## OpenSpec

Specs are at `openspec/specs/` with 4 capabilities: `app-shell`, `file-handling`, `markdown-rendering`, `ui-theme`. All documentation is in Chinese (configured in `openspec/config.yaml`).
