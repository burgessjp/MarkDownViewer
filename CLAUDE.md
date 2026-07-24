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

# Run unit tests
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test

# Run single test class
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test --tests "com.peng.markdownviewer.viewmodel.MarkdownViewModelTest"
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Tech Stack

- **AGP 9.1.0** — Kotlin is built-in (do NOT apply `org.jetbrains.kotlin.android` plugin, it conflicts)
- **Gradle 9.3.1**, JDK 17+, compileSdk/targetSdk 36, minSdk 26
- **Kotlin 2.1.10** + Jetpack Compose (BOM 2026.03.00) + Material 3
- **multiplatform-markdown-renderer 0.39.2** (MMR) for Markdown rendering — pure Compose native, no AndroidView bridge
- **dev.snipme:highlights** for syntax highlighting (bundled via MMR code module, no kapt needed)
- **Room 2.7.1** + KSP 2.1.10-1.0.31 for history record storage (requires `android.disallowKotlinSourceSets=false` in gradle.properties for AGP+KSP compatibility)
- Version catalog at `gradle/libs.versions.toml`
- Testing: JUnit 4, MockK, Turbine, kotlinx-coroutines-test

## Architecture

Single module, MVVM. Package: `com.peng.markdownviewer`.

- `data/` — Repositories: `FileRepository` (ContentResolver file reading + MD5 computation), `ThemePreferenceRepository` (DataStore), `ShareRepository` (bitmap save/share), `HistoryRepository` (Room-backed history with MD5 dedup)
- `data/db/` — Room database (v2): `HistoryEntity` (UNIQUE contentMd5 index, favorite flag), `TagEntity` (preset tags with colors), `DocumentTagCrossRef` (many-to-many). Migration 1→2 adds tagging system.
- `viewmodel/` — `MarkdownViewModel` (sealed `MarkdownUiState`: Idle/Loading/Success/Error; owns history recording with MD5 dedup), `ThemeViewModel` (ThemeMode: LIGHT/DARK/SYSTEM, font size/family), `HistoryViewModel` (delete/clear), `LibraryViewModel` (tags, favorites, search, sort)
- `ui/screen/` — Three screens: `LibraryScreen` (start destination, document management), `ViewerScreen`, `SettingsScreen`. Navigation via `AppNavigation.kt` (routes: VIEWER, SETTINGS, LIBRARY).
- `ui/component/` — `MarkdownContent.kt` (Compose-native Markdown via MMR), `PdfView.kt` (PdfRenderer zoom/pan), `GlassTopAppBar.kt` (`IosInlineAppBar`, the shared iOS-style top bar used by all screens), `IosGroupedList.kt` (grouped card/item/section header + `IosChevron`/`IosDocumentIcon`), `DocumentContextMenu.kt`, `FloatingActionBar.kt`, `SwipeToDeleteRow.kt`, `TocModels.kt` (TOC heading extraction)
- `ui/theme/` — iOS 18-style theme (primary `#007AFF` light / `#0A84FF` dark, tertiary orange `#FF9500`/`#FF9F0A` for favorites), Serif font family, light/dark color schemes. `Theme.kt` handles status bar icon color via `WindowCompat.getInsetsController`. `MarkdownTheme.kt` configures MMR colors/typography/padding/dimens.

## Key Design Decisions

- MMR renders Markdown as pure Compose Composables — no AndroidView, no TextView, no WebView
- Plain text uses AndroidView with TextView; PDF uses `PdfRenderer` with gesture zoom/pan
- Syntax highlighting uses `dev.snipme:highlights` (Atom theme) via MMR's code module
- `annotations-java5` is excluded globally (`configurations.all { exclude(...) }`) — may be removable now that Markwon is gone
- File intent handling extracts URI from `intent.data`, `EXTRA_STREAM`, and `clipData` fallback (for WeChat compatibility)
- Theme preference persisted via DataStore, applied at Compose root via `AppTheme`
- Status bar icon color adapts to theme via `DisposableEffect` in `AppTheme` — light icons in dark mode, dark icons in light mode
- History records stored in Room with MD5 content dedup (UNIQUE index on `contentMd5`). MarkdownViewModel computes MD5 during file read via `DigestInputStream` and records history
- Tag system: preset tags (工作/学习/技术/笔记/参考) seeded on DB creation, custom tags with color picker, many-to-many via `DocumentTagCrossRef`
- All screens use the shared `IosInlineAppBar` for consistent top bar styling
- Local cache files for non-persistable URIs use original filename with conflict sequence (`readme.md`, `readme_1.md`), not timestamp prefixes

## Known Issues

- Code block line numbers: not yet implemented with MMR. A custom `codeFence` component override is planned.
- Save/share as image: only works for PlainText content currently. Markdown content needs Compose-based screenshot approach (GraphicsLayer or similar).

## OpenSpec

Specs are at `openspec/specs/` with 4 capabilities: `app-shell`, `file-handling`, `markdown-rendering`, `ui-theme`. All documentation is in Chinese (configured in `openspec/config.yaml`).
