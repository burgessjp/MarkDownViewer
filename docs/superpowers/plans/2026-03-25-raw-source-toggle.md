# Raw Source Toggle Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a toggle button in ViewerScreen's TopAppBar to switch between rendered Markdown and raw source text.

**Architecture:** Single-file change to `ViewerScreen.kt`. Local Compose state (`remember { mutableStateOf(false) }`) controls which view is shown. No ViewModel or data layer changes.

**Tech Stack:** Jetpack Compose, Material 3, Material Icons Extended

**Spec:** `docs/superpowers/specs/2026-03-25-raw-source-toggle-design.md`

---

## Chunk 1: Implementation

### Task 1: Add raw source toggle to ViewerScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Add imports**

Add these imports after line 19 (`import androidx.compose.foundation.verticalScroll`):

```kotlin
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Code
import androidx.compose.ui.text.font.FontFamily
```

- [ ] **Step 2: Add local state**

After line 94 (`var menuExpanded by remember { mutableStateOf(false) }`), add:

```kotlin
var showRawSource by remember { mutableStateOf(false) }
```

- [ ] **Step 3: Add toggle IconButton in TopAppBar actions**

Inside the `actions` block, before the existing `if (uiState is MarkdownUiState.Success || ...)` check at line 175, add:

```kotlin
if (uiState is MarkdownUiState.Success) {
    IconButton(onClick = { showRawSource = !showRawSource }) {
        Icon(
            imageVector = if (showRawSource) Icons.AutoMirrored.Filled.Article else Icons.Default.Code,
            contentDescription = if (showRawSource) "查看渲染" else "查看原文"
        )
    }
}
```

- [ ] **Step 4: Add raw source view in Success branch**

Replace the `MarkdownUiState.Success` branch (lines 286-297) with:

```kotlin
is MarkdownUiState.Success -> {
    if (showRawSource) {
        SelectionContainer {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    text = state.content,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            MarkdownContent(
                markdown = state.content,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
```

Note: `horizontalScroll` is on the `Text` (not the outer `Box`) so vertical swipe gestures work naturally without accidental horizontal scroll.

- [ ] **Step 5: Build and verify**

Run:
```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: add raw source toggle for Markdown files in ViewerScreen"
```
