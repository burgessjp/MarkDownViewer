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
- **Markwon 4.6.2** for Markdown rendering (native Spannable, not WebView)
- **Prism4j 2.0.0** for syntax highlighting (uses `kapt` via `com.android.legacy-kapt` plugin, annotation processor generates `GrammarLocatorDef`)
- Version catalog at `gradle/libs.versions.toml`

## Architecture

Single module, MVVM. Package: `com.peng.markdownviewer`.

- `data/` — Repositories: `FileRepository` (ContentResolver file reading), `ThemePreferenceRepository` (DataStore)
- `viewmodel/` — `MarkdownViewModel` (sealed `MarkdownUiState`: Idle/Loading/Success/Error), `ThemeViewModel` (ThemeMode: LIGHT/DARK/SYSTEM)
- `ui/screen/` — Three screens: HomeScreen, ViewerScreen, SettingsScreen. Navigation via `AppNavigation.kt` with Navigation Compose
- `ui/theme/` — Telegram-style theme (primary `#2AABEE`), Serif font family, light/dark color schemes
- `ui/component/MarkdownView.kt` — Bridges Markwon (TextView) into Compose via `AndroidView`
- `markdown/` — `MarkwonProvider` builds Markwon instance with plugins. Custom plugins: `CodeBlockPlugin` (background + line numbers), `BlockQuotePlugin` (blue sidebar), `CustomTablePlugin`

## Key Design Decisions

- Markwon renders to native `Spanned`/`TextView`, bridged into Compose via `AndroidView` — no WebView
- `PrismLanguages.java` must stay as **Java** (not Kotlin) for the `@PrismBundle` annotation processor to work
- Duplicate class conflict: `annotations-java5` is excluded globally (`configurations.all { exclude(...) }`)
- File intent handling extracts URI from `intent.data`, `EXTRA_STREAM`, and `clipData` fallback (for WeChat compatibility)
- Theme preference persisted via DataStore, applied at Compose root via `AppTheme`

## Known Issues

- Code block line numbers: ten-digit numbers get clipped and wrap-continued lines show duplicate numbers. The `LineBackgroundSpan` approach has canvas clipping limitations. Needs a fundamentally different approach (e.g., injecting line number text directly into the code content).

## OpenSpec

Specs are at `openspec/specs/` with 4 capabilities: `app-shell`, `file-handling`, `markdown-rendering`, `ui-theme`. All documentation is in Chinese (configured in `openspec/config.yaml`).
