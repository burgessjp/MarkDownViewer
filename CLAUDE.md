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
- **multiplatform-markdown-renderer 0.39.2** (MMR) for Markdown rendering — pure Compose native, no AndroidView bridge. Bundled `org.jetbrains:markdown` is also used for HTML export (`HtmlGenerator`)
- **dev.snipme:highlights** for syntax highlighting (bundled via MMR code module, no kapt needed)
- **Room 2.7.1** + KSP 2.1.10-1.0.31 (requires `android.disallowKotlinSourceSets=false` in gradle.properties for AGP+KSP compatibility)
- Version catalog at `gradle/libs.versions.toml`
- Testing: JUnit 4, MockK, Turbine, kotlinx-coroutines-test

## Architecture

Single module, MVVM. Package: `com.peng.markdownviewer`.

- `data/` — Repositories: `FileRepository` (ContentResolver file reading + MD5), `ThemePreferenceRepository` (DataStore), `ShareRepository` (bitmap save/share + multi-file copy), `HistoryRepository` (Room-backed history with MD5 dedup, preview/snippet, FTS index maintenance), `ExportRepository` (MD/TXT → styled HTML via intellij-markdown `HtmlGenerator`, no extra deps)
- `data/db/` — Room database (v3): `HistoryEntity` (UNIQUE contentMd5 index, favorite, reading progress `scrollPosition`/`contentLength`, `preview`), `TagEntity`, `DocumentTagCrossRef` (many-to-many), `HistoryFtsEntity` (FTS4 content index, manually synced). Migration 2→3 adds progress/preview columns + FTS table.
- `viewmodel/` — `MarkdownViewModel` (file loading, reading progress save/restore, `fileOpenRequests` for intent-driven navigation, share/export state; DAOs/dispatchers injectable for tests), `ThemeViewModel`, `HistoryViewModel`, `LibraryViewModel` (full-text search with Kotlin-side substring matching over FTS table — FTS MATCH can't tokenize CJK; multi-select mode; batch favorite/tag/delete/share)
- `ui/screen/` — Three screens: `LibraryScreen` (start destination; M3 TopAppBar, contextual selection top bar, FTS search with highlighted snippets, batch tag sheet), `ViewerScreen` (M3 TopAppBar `enterAlwaysScrollBehavior` + BottomAppBar `exitAlwaysScrollBehavior` auto-hiding chrome; in-page search; reading progress bar; TOC sheet; export menu), `SettingsScreen`
- `ui/component/` — `MarkdownContent.kt` (MMR), `PdfView.kt` (PdfRenderer with pinch + double-tap zoom, page pill + jump dialog), `DocumentIcon.kt` (`DocumentTypeIcon`), `ReadingSettings.kt` (shared theme/font controls + `ReadingSettingsSheet` for in-viewer quick settings), `TocModels.kt`
- `ui/util/` — `ComposeCapture.kt` (offscreen ComposeView long-image capture), `PdfExporter.kt` (WebView → PrintManager PDF export with self-destroying adapter), `TextSearch.kt` (`findMatches`), `DateGrouping.kt`
- `ui/theme/` — Material 3 theme seeded from brand blue #007AFF (tertiary orange family for favorites), Serif-leaning typography, status bar adaptation. `MarkdownTheme.kt` configures MMR colors/typography/dimens.
- `ui/icon/` — `AppIcons.kt` (Phosphor Light/Fill vector paths)

## Key Design Decisions

- UI language is **Material 3 native**: M3 TopAppBar/BottomAppBar/ListItem/Cards everywhere; legacy iOS-style components (`Ios*`, `FloatingActionBar`, `SwipeToDeleteRow`, `DocumentContextMenu`) were removed in the 2026 UX overhaul — do not reintroduce them
- Viewer chrome auto-hides on scroll via M3 scroll behaviors; both bars attach their `nestedScrollConnection` to the Scaffold
- Each feature has exactly one entry point: bottom bar = 目录/搜索/收藏/分享(文件); overflow = 源码/复制/导出/阅读设置. "分享" always means share the file; image/HTML/PDF go through "导出"
- MD and TXT share one `contentScrollState` in the viewer (progress/search unified); raw-source view uses a separate scroll state
- Reading progress persisted per document (`scrollPosition`/`contentLength`), restored by scroll fraction, saved with 600ms debounce
- Long-image export renders `MarkdownContent` offscreen via `captureComposable` (attach invisible ComposeView to decorView → poll with Choreographer frames until composition produces real content height — first-frame preDraw is too early, composition is async → measure with unconstrained height → draw), capped at 8192px; works for both MD and TXT
- PDF export: HTML → offscreen WebView → `PrintManager`; HTML export shares `text/html` via FileProvider (`export_docs/` cache dir, declared in `file_paths.xml`)
- Full-text search in library: FTS4 table stores content, but matching is done Kotlin-side (`indexOf` substring) because SQLite's unicode61 tokenizer treats CJK runs as single tokens
- Library management uses M3 selection mode (long-press → contextual top bar); no swipe-to-delete, no finger-following popup menus
- `onNewIntent` file opens go through `MarkdownViewModel.requestOpen()` which emits `fileOpenRequests`; `AppNavigation` collects and navigates to the viewer (fixes silent-load bug)
- History records stored in Room with MD5 content dedup (UNIQUE index on `contentMd5`); non-persistable URIs are copied to local cache with conflict sequence names (`readme.md`, `readme_1.md`)
- `annotations-java5` is excluded globally (`configurations.all { exclude(...) }`) — may be removable now that Markwon is gone

## Known Issues

- Code block line numbers: not yet implemented with MMR. A custom `codeFence` component override is planned.
- In-page search jump for Markdown is approximate (scrolls to nearest preceding heading, not the exact match offset).

## OpenSpec

Specs are at `openspec/specs/` with 4 capabilities: `app-shell`, `file-handling`, `markdown-rendering`, `ui-theme`. All documentation is in Chinese (configured in `openspec/config.yaml`).
