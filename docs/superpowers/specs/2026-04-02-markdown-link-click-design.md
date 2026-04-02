# Markdown Link Click Handling Design

## Goal

Enable clickable links in rendered Markdown content to open in Chrome Custom Tabs within the app, instead of being non-interactive.

## Background

MMR 0.39.2 renders links as `LinkAnnotation.Url` via Compose's `AnnotatedString`. Click handling flows through `annotatorSettings()` which creates a `LinkInteractionListener` that calls `UriHandler.openUri()` on click. The default `UriHandler` (from `LocalUriHandler`) opens URLs in the system browser via `Intent(ACTION_VIEW)`. Currently, links inside `SelectionContainer` are not clickable because the default `UriHandler` launches an external browser, and `SelectionContainer` may interfere with link click detection.

## Approach

Override `LocalUriHandler` with a custom `UriHandler` that uses `CustomTabsIntent` to open URLs in Chrome Custom Tabs. Wrap the `Markdown` composable (and its `SelectionContainer`) with `CompositionLocalProvider` to supply the custom handler.

### Why this approach

- **Zero MMR API changes needed** — uses Compose's built-in dependency injection (`CompositionLocalProvider`)
- **Single file change** — only `MarkdownContent.kt` is modified
- **Chrome Custom Tabs** — lightweight, fast loading, shares Chrome's cookie/session state, customizable theme color
- **No breaking changes** — existing rendering, components, and navigation remain untouched

## Changes

### 1. Add dependency: `androidx.browser:browser`

Add to version catalog (`gradle/libs.versions.toml`):

```toml
[versions]
browser = "1.9.0"

[libraries]
androidx-browser = { group = "androidx.browser", name = "browser", version.ref = "browser" }
```

Add to `app/build.gradle.kts`:

```kotlin
implementation(libs.androidx.browser)
```

### 2. Modify `MarkdownContent.kt`

Replace the current `SelectionContainer { Markdown(...) }` block with:

```kotlin
val context = LocalContext.current
val customTabsUriHandler = remember {
    object : UriHandler {
        override fun openUri(uri: String) {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setUrlBarHidingEnabled(false)
                .setShowTitle(true)
                .build()
            customTabsIntent.launchUrl(context, Uri.parse(uri))
        } catch (e: android.content.ActivityNotFoundException) {
            // No browser available — silently ignore
        }
    }
}

CompositionLocalProvider(LocalUriHandler provides customTabsUriHandler) {
    SelectionContainer {
        Markdown(
            content = markdown,
            // ... existing parameters unchanged
        )
    }
}
```

### Files changed

| File | Change |
|------|--------|
| `gradle/libs.versions.toml` | Add `browser` version and library entry |
| `app/build.gradle.kts` | Add `androidx.browser` dependency |
| `ui/component/MarkdownContent.kt` | Add `LocalUriHandler` override with Chrome Custom Tabs |

### Files NOT changed

- `ViewerScreen.kt` — no changes needed
- `AppNavigation.kt` — no changes needed
- `MarkdownTheme.kt` — no changes needed
- MMR version — stays at 0.39.2

## Error handling

- If Chrome Custom Tabs is not available (no Chrome installed), the system will fall back to the default browser via the standard intent resolution mechanism — `CustomTabsIntent.launchUrl()` handles this gracefully
- Malformed URLs will be caught by `Uri.parse()` and handled by the browser's own error handling

## Testing

- Manual verification with markdown containing various link types:
  - `[text](https://example.com)` — standard links
  - `https://example.com` — autolinks
  - `[text](http://example.com)` — HTTP links
- Verify link tap works inside `SelectionContainer`
- Verify back navigation returns to the markdown viewer
- Verify behavior on devices without Chrome installed (should fall back to default browser)
