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

- `data/` — Repositories: `FileRepository` (ContentResolver file reading + MD5), `ThemePreferenceRepository` (DataStore: theme/font/readingTheme), `ShareRepository` (bitmap save/share + multi-file copy), `HistoryRepository` (Room-backed history with MD5 dedup, preview/snippet, FTS index maintenance), `ExportRepository` (MD/TXT → styled HTML via intellij-markdown `HtmlGenerator`, no extra deps), `FolderRepository` (SAF folder mounting, diff-scan by mtime+size, content indexing >1MB name-only). `makePreview` shared in `TextPreview.kt`
- `data/db/` — Room database (v5): `HistoryEntity` (UNIQUE contentMd5 index, favorite, reading progress `scrollPosition`/`contentLength`, `preview`), `HistoryFtsEntity` (FTS content store), `FolderEntity`/`LibraryFileEntity`/`LibraryFtsEntity` (mounted folders + per-file index). Migrations: 1→2 (legacy), 2→3 progress/preview/FTS, 3→4 folder library, 4→5 tag system dropped
- `viewmodel/` — `MarkdownViewModel` (file loading, reading progress save/restore, `fileOpenRequests` for intent-driven navigation, share/export state; DAOs/dispatchers injectable), `ThemeViewModel` (theme/font + `readingTheme`), `HistoryViewModel`, `LibraryViewModel` (dual-source full-text search history+folders with Kotlin-side substring matching — FTS MATCH can't tokenize CJK; multi-select mode; batch ops; folder mount/unmount/refresh)
- `ui/screen/` — Three screens: `LibraryScreen` (M3 TopAppBar, continue-reading card, contextual selection top bar, folder chips + SAF mount, dual-source search results), `ViewerScreen` (auto-hiding M3 chrome + system bars; in-page search; progress bar; TOC sheet; reading settings sheet; export menu), `SettingsScreen`
- `ui/component/` — `MarkdownContent.kt` (MMR full-page + shared render config/components), `LazyMarkdownContent.kt` (node-level lazy rendering for docs >48K chars), `PdfView.kt` (PdfRenderer pinch/double-tap zoom, page pill + jump), `ImageViewerDialog.kt` (full-screen zoomable image), `DocumentIcon.kt`, `ReadingSettings.kt` (shared theme/font/reading-theme controls), `TocModels.kt`
- `ui/util/` — `ComposeCapture.kt` (offscreen long-image capture, Choreographer frame-polling until composed), `PdfExporter.kt` (WebView → PrintManager), `TextSearch.kt`, `DateGrouping.kt`
- `ui/theme/` — Material 3 theme seeded from #007AFF; `ReadingTheme.kt` (4 reading-surface themes 白纸/暖纸/雾灰/墨黑 + ExportPalette mapping); `MarkdownTheme.kt` (MMR colors/typography with reading-theme override)
- `ui/icon/` — `AppIcons.kt` (Material Symbols Rounded vector paths, viewport 960 + translationY 960)

## Key Design Decisions

- UI language is **Material 3 native**; legacy iOS-style components were removed — do not reintroduce them
- Viewer chrome auto-hides on scroll (M3 scroll behaviors); when the top bar fully collapses, system bars hide too (`WindowInsetsControllerCompat`) — first hide triggers Android's one-time immersive tutorial overlay
- Each feature has exactly one entry point: bottom bar = 目录/搜索/收藏/分享(文件); overflow = 源码/复制/导出/阅读设置
- **Reading themes** (`ReadingTheme`) recolor only the reading surface (viewer content, TXT, raw source, exported image/HTML), never the app chrome; `PAPER` = follow app theme (no override); persisted via DataStore
- Reading progress has two coordinate systems: px position for full-page rendering, **node index for lazy rendering** (>48K chars) — both stored in `scrollPosition`/`contentLength`; saves guarded against `Int.MAX_VALUE` (unmeasured ScrollState)
- **Lazy rendering**: docs >48K chars use `rememberMarkdownState` (single async parse) + `LazyColumn` over top-level AST nodes via public `MarkdownElement`; must provide ALL MMR CompositionLocals (colors/typography/padding/dimens/referenceLinkHandler/imageTransformer/annotator/extendedSpans/inlineContent/components/animations) or it crashes
- **Markdown images**: MMR 0.39 ships `NoOpImageTransformer` and its paragraph component is text-only, so standalone images would never render. We intercept "standalone image paragraphs" in the `paragraph` component override and render with coil2 (`io.coil-kt:coil-compose`, explicit dep) + tap-to-zoom `ImageViewerDialog`. Requires `android.permission.INTERNET` (declared). Inline images inside text flow still render as alt text only
- Long-image export renders offscreen via `captureComposable` (attach invisible ComposeView → poll with Choreographer frames until composition produces real height → measure unconstrained → draw), capped at 8192px
- PDF export: HTML → offscreen WebView → `PrintManager`; HTML export shares `text/html` via FileProvider
- Full-text search everywhere uses FTS4 tables as content stores + Kotlin-side `indexOf` matching (SQLite unicode61 treats CJK runs as single tokens)
- Folder library: SAF `OpenDocumentTree` mount (persistable permission), diff-scan via `DocumentsContract` (fast), abort scan when tree root unreachable (never wipes index on transient failures), re-scan throttled to 10s on library resume; tapping a folder chip opens a detail sheet (purpose + document count + manual rescan + remove) — no hidden long-press gestures for destructive actions
- Library management uses M3 selection mode (long-press → contextual top bar)
- `onNewIntent` file opens go through `MarkdownViewModel.requestOpen()` → `fileOpenRequests` → navigate to viewer
- History records stored in Room with MD5 content dedup; non-persistable URIs copied to local cache with conflict sequence names
- `annotations-java5` is excluded globally — may be removable now that Markwon is gone

## Known Issues

- Code block line numbers: not yet implemented with MMR. A custom `codeFence` component override is planned.
- In-page search jump for Markdown is approximate in full-page mode (nearest preceding heading); exact (node-level) in lazy mode
- Very large documents (~300KB) take ~10-15s for MMR's async parse on first open (single parse, cached afterwards); inline images mixed into text flow are not rendered (standalone images are)

## OpenSpec

Specs are at `openspec/specs/` with 4 capabilities: `app-shell`, `file-handling`, `markdown-rendering`, `ui-theme`. All documentation is in Chinese (configured in `openspec/config.yaml`).
