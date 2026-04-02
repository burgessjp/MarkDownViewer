# Markdown Link Click Handling — Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make markdown links open in Chrome Custom Tabs instead of being non-interactive.

**Architecture:** Override Compose's `LocalUriHandler` with a custom `UriHandler` that uses `CustomTabsIntent`. Wrap the `Markdown` composable with `CompositionLocalProvider` to inject this handler. MMR 0.39.2 already calls `UriHandler.openUri()` on link clicks — we just intercept it.

**Tech Stack:** AndroidX Browser (Chrome Custom Tabs), Compose `CompositionLocalProvider`, existing MMR 0.39.2

---

## File Structure

| File | Action | Responsibility |
|------|--------|----------------|
| `gradle/libs.versions.toml` | Modify | Add `browser = "1.9.0"` version + `androidx-browser` library entry |
| `app/build.gradle.kts` | Modify | Add `implementation(libs.androidx.browser)` dependency |
| `ui/component/MarkdownContent.kt` | Modify | Add `LocalUriHandler` override with Chrome Custom Tabs |

---

## Chunk 1: Dependency + Implementation

### Task 1: Add browser dependency

**Files:**
- Modify: `gradle/libs.versions.toml` (line 16 area, after `turbine` version)
- Modify: `app/build.gradle.kts` (line 97 area, after `core-ktx`)

- [ ] **Step 1: Add browser version and library to version catalog**

In `gradle/libs.versions.toml`, add to `[versions]` section (after `turbine` line):

```toml
browser = "1.9.0"
```

Add to `[libraries]` section (after `turbine` line):

```toml
androidx-browser = { group = "androidx.browser", name = "browser", version.ref = "browser" }
```

- [ ] **Step 2: Add dependency in build.gradle.kts**

In `app/build.gradle.kts`, add after `implementation(libs.core.ktx)`:

```kotlin
    // Chrome Custom Tabs
    implementation(libs.androidx.browser)
```

- [ ] **Step 3: Verify build syncs**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit dependency addition**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts
git commit -m "build: add androidx.browser dependency for Chrome Custom Tabs"
```

---

### Task 2: Implement LocalUriHandler override

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt` (lines 83-117)

- [ ] **Step 1: Add imports to MarkdownContent.kt**

Add these imports at the top of the file:

```kotlin
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
```

- [ ] **Step 2: Replace SelectionContainer block in MarkdownContent function**

In the `MarkdownContent` composable function body, **after** the `highlightsBuilder` val (line 81), replace the entire `SelectionContainer { ... }` block (lines 83-117) with:

```kotlin
    val context = LocalContext.current
    val customTabsUriHandler = remember {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    CustomTabsIntent.Builder()
                        .setShowTitle(true)
                        .build()
                        .launchUrl(context, Uri.parse(uri))
                } catch (_: ActivityNotFoundException) {
                    // No browser available
                }
            }
        }
    }

    CompositionLocalProvider(LocalUriHandler provides customTabsUriHandler) {
        SelectionContainer {
            Markdown(
                content = markdown,
                modifier = modifier.padding(horizontal = 16.dp),
                colors = appMarkdownColor(isDark),
                typography = appMarkdownTypography(baseFontSize = fontSize.markdownSp.sp, fontFamily = appFont.fontFamily),
                padding = appMarkdownPadding(),
                dimens = appMarkdownDimens(),
                components = markdownComponents(
                    codeFence = {
                        MarkdownHighlightedCodeFence(
                            content = it.content,
                            node = it.node,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    },
                    codeBlock = {
                        MarkdownHighlightedCodeBlock(
                            content = it.content,
                            node = it.node,
                            highlightsBuilder = highlightsBuilder,
                            showHeader = true,
                        )
                    },
                    heading1 = trackedHeading(headings, onHeadingPositioned) { it.typography.h1 },
                    heading2 = trackedHeading(headings, onHeadingPositioned) { it.typography.h2 },
                    heading3 = trackedHeading(headings, onHeadingPositioned) { it.typography.h3 },
                    heading4 = trackedHeading(headings, onHeadingPositioned) { it.typography.h4 },
                    heading5 = trackedHeading(headings, onHeadingPositioned) { it.typography.h5 },
                    heading6 = trackedHeading(headings, onHeadingPositioned) { it.typography.h6 },
                ),
            )
        }
    }
```

Note: All parameters inside `Markdown(...)` remain identical to the current code. Only the wrapping changes: `SelectionContainer` is now nested inside `CompositionLocalProvider`.

- [ ] **Step 3: Build and verify compilation**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit implementation**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt
git commit -m "feat: open markdown links in Chrome Custom Tabs"
```

---

## Manual Testing Checklist

After implementing, install the debug APK and verify:

- [ ] Open a markdown file containing `[GitHub](https://github.com)` — tapping opens Chrome Custom Tab
- [ ] Open a markdown file containing an autolink `https://example.com` — tapping opens Chrome Custom Tab
- [ ] Press back from Custom Tab — returns to the markdown viewer
- [ ] Text selection still works (long-press to select text)
- [ ] Code blocks, headings, TOC navigation still function correctly
