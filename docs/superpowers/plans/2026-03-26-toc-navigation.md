# TOC 大纲导航 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a Table of Contents bottom sheet to ViewerScreen that extracts headings from Markdown content and enables quick scroll-to-heading navigation with current position highlighting.

**Architecture:** Pure UI-layer feature. A utility function extracts headings from raw Markdown via regex (skipping code blocks). Custom MMR heading components track Y positions via `onGloballyPositioned`. A Modal Bottom Sheet displays the TOC with current-heading highlighting, and tapping an item scrolls to that heading.

**Tech Stack:** Jetpack Compose, Material 3 `ModalBottomSheet`, MMR `markdownComponents` custom heading overrides, `onGloballyPositioned` for position tracking.

**Spec:** `docs/superpowers/specs/2026-03-26-toc-navigation-design.md`

---

## File Structure

| File | Responsibility |
|------|---------------|
| Create: `app/src/main/java/com/peng/markdownviewer/ui/component/TocModels.kt` | `TocHeading` data class + `extractHeadings()` + `stripInlineMarkup()` |
| Create: `app/src/test/java/com/peng/markdownviewer/ui/component/TocModelsTest.kt` | Unit tests for heading extraction |
| Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt` | Add heading position tracking via custom heading components |
| Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt` | Hoist ScrollState, add TOC button + Bottom Sheet + jump logic |

---

## Chunk 1: Heading Extraction

### Task 1: TocHeading data class and extractHeadings()

**Files:**
- Create: `app/src/test/java/com/peng/markdownviewer/ui/component/TocModelsTest.kt`
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/TocModels.kt`

- [ ] **Step 1: Write failing tests for heading extraction**

Create test file with comprehensive tests:

```kotlin
package com.peng.markdownviewer.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class TocModelsTest {

    @Test
    fun `extractHeadings returns empty list for content without headings`() {
        val result = extractHeadings("Hello world\nNo headings here")
        assertEquals(emptyList<TocHeading>(), result)
    }

    @Test
    fun `extractHeadings extracts ATX headings with correct levels`() {
        val markdown = """
            # Title
            ## Section
            ### Subsection
        """.trimIndent()
        val result = extractHeadings(markdown)
        assertEquals(3, result.size)
        assertEquals(TocHeading(level = 1, title = "Title", index = 0, sourceOffset = 0), result[0])
        assertEquals(2, result[1].level)
        assertEquals("Section", result[1].title)
        assertEquals(3, result[2].level)
        assertEquals("Subsection", result[2].title)
    }

    @Test
    fun `extractHeadings skips headings inside fenced code blocks`() {
        val markdown = "# Real Heading\n```\n# Not a heading\n## Also not a heading\n```\n## Another Real Heading"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals("Real Heading", result[0].title)
        assertEquals("Another Real Heading", result[1].title)
    }

    @Test
    fun `extractHeadings sourceOffset matches original text positions`() {
        val markdown = "# Title\n```\n# Fake\n```\n## Section"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals(0, result[0].sourceOffset) // "# Title" at start
        assertEquals(markdown.indexOf("## Section"), result[1].sourceOffset) // after code block
    }

    @Test
    fun `extractHeadings skips headings inside tilde code blocks`() {
        val markdown = "# Real\n~~~\n# Fake\n~~~\n## Also Real"
        val result = extractHeadings(markdown)
        assertEquals(2, result.size)
        assertEquals("Real", result[0].title)
        assertEquals("Also Real", result[1].title)
    }

    @Test
    fun `extractHeadings handles all six heading levels`() {
        val markdown = (1..6).joinToString("\n") { level ->
            "${"#".repeat(level)} Heading $level"
        }
        val result = extractHeadings(markdown)
        assertEquals(6, result.size)
        result.forEachIndexed { i, heading ->
            assertEquals(i + 1, heading.level)
            assertEquals("Heading ${i + 1}", heading.title)
        }
    }

    @Test
    fun `extractHeadings assigns sequential indices`() {
        val markdown = "# A\n## B\n# C"
        val result = extractHeadings(markdown)
        assertEquals(0, result[0].index)
        assertEquals(1, result[1].index)
        assertEquals(2, result[2].index)
    }

    @Test
    fun `stripInlineMarkup removes bold markers`() {
        assertEquals("bold text", stripInlineMarkup("**bold text**"))
        assertEquals("bold text", stripInlineMarkup("__bold text__"))
    }

    @Test
    fun `stripInlineMarkup removes italic markers`() {
        assertEquals("italic", stripInlineMarkup("*italic*"))
        assertEquals("italic", stripInlineMarkup("_italic_"))
    }

    @Test
    fun `stripInlineMarkup removes inline code markers`() {
        assertEquals("code", stripInlineMarkup("`code`"))
    }

    @Test
    fun `stripInlineMarkup extracts link text`() {
        assertEquals("link text", stripInlineMarkup("[link text](url)"))
    }

    @Test
    fun `stripInlineMarkup handles mixed formatting`() {
        assertEquals("bold and code", stripInlineMarkup("**bold** and `code`"))
    }

    @Test
    fun `extractHeadings strips inline markup from titles`() {
        val markdown = "# **Bold Title**\n## `Code` Section"
        val result = extractHeadings(markdown)
        assertEquals("Bold Title", result[0].title)
        assertEquals("Code Section", result[1].title)
    }

    @Test
    fun `extractHeadings ignores lines with more than 6 hashes`() {
        val markdown = "####### Not a heading\n# Real"
        val result = extractHeadings(markdown)
        assertEquals(1, result.size)
        assertEquals("Real", result[0].title)
    }

    @Test
    fun `extractHeadings requires space after hashes`() {
        val markdown = "#NoSpace\n# With Space"
        val result = extractHeadings(markdown)
        assertEquals(1, result.size)
        assertEquals("With Space", result[0].title)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew testDebugUnitTest --tests "com.peng.markdownviewer.ui.component.TocModelsTest" 2>&1 | tail -20`
Expected: Compilation error — `TocHeading` and `extractHeadings` not defined.

- [ ] **Step 3: Implement TocModels.kt**

Note: `sourceOffset` must be the character offset in the **original** markdown text (not cleaned text), because `ASTNode.startOffset` from MMR's parser operates on the original text. The extraction iterates line-by-line over the original text, tracking code block state, and records the original character offset for each heading found.

```kotlin
package com.peng.markdownviewer.ui.component

data class TocHeading(
    val level: Int,
    val title: String,
    val index: Int,
    val sourceOffset: Int,
)

private val headingRegex = Regex("^(#{1,6})\\s+(.+)$")
private val fenceOpenRegex = Regex("^\\s*(`{3,}|~{3,})")

/**
 * Extract ATX-style headings from Markdown content, skipping fenced code blocks.
 * sourceOffset is the character position in the original text (matches ASTNode.startOffset).
 */
fun extractHeadings(markdown: String): List<TocHeading> {
    val headings = mutableListOf<TocHeading>()
    var inCodeBlock = false
    var fenceChar = ' '
    var fenceLen = 0
    var charOffset = 0

    for (line in markdown.lines()) {
        val trimmed = line.trimStart()
        if (!inCodeBlock) {
            val fenceMatch = fenceOpenRegex.find(trimmed)
            if (fenceMatch != null) {
                inCodeBlock = true
                fenceChar = fenceMatch.groupValues[1][0]
                fenceLen = fenceMatch.groupValues[1].length
            } else {
                val headingMatch = headingRegex.find(line)
                if (headingMatch != null) {
                    headings.add(
                        TocHeading(
                            level = headingMatch.groupValues[1].length,
                            title = stripInlineMarkup(headingMatch.groupValues[2].trim()),
                            index = headings.size,
                            sourceOffset = charOffset,
                        )
                    )
                }
            }
        } else {
            // Check for closing fence: same char, at least same length, only that char (+ whitespace)
            if (trimmed.length >= fenceLen
                && trimmed.all { it == fenceChar || it.isWhitespace() }
                && trimmed.count { it == fenceChar } >= fenceLen
            ) {
                inCodeBlock = false
            }
        }
        charOffset += line.length + 1 // +1 for the newline
    }
    return headings
}

/**
 * Strip inline Markdown formatting from text for clean TOC display.
 */
fun stripInlineMarkup(text: String): String {
    var result = text
    // Links: [text](url) -> text
    result = result.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
    // Images: ![alt](url) -> alt
    result = result.replace(Regex("!\\[([^]]*)]\\([^)]+\\)"), "$1")
    // Bold: **text** or __text__
    result = result.replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
    result = result.replace(Regex("__(.+?)__"), "$1")
    // Italic: *text* or _text_
    result = result.replace(Regex("\\*(.+?)\\*"), "$1")
    result = result.replace(Regex("_(.+?)_"), "$1")
    // Inline code: `text`
    result = result.replace(Regex("`(.+?)`"), "$1")
    // Strikethrough: ~~text~~
    result = result.replace(Regex("~~(.+?)~~"), "$1")
    return result.trim()
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew testDebugUnitTest --tests "com.peng.markdownviewer.ui.component.TocModelsTest" 2>&1 | tail -20`
Expected: All tests PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/TocModels.kt \
       app/src/test/java/com/peng/markdownviewer/ui/component/TocModelsTest.kt
git commit -m "feat(toc): add heading extraction with tests"
```

---

## Chunk 2: MarkdownContent Heading Position Tracking

### Task 2: Add heading position tracking to MarkdownContent

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt`

- [ ] **Step 1: Add parameters for heading position tracking**

Add new parameters to `MarkdownContent`:

```kotlin
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    headings: List<TocHeading> = emptyList(),
    onHeadingPositioned: (index: Int, yPosition: Int) -> Unit = { _, _ -> },
)
```

- [ ] **Step 2: Create helper function for custom heading components**

Inside `MarkdownContent`, before the `SelectionContainer`, add a helper to create a heading component that wraps the default `MarkdownHeader` and adds position tracking:

```kotlin
// Import these at top of file:
// import androidx.compose.ui.layout.onGloballyPositioned
// import androidx.compose.ui.layout.positionInRoot
// import com.mikepenz.markdown.compose.elements.MarkdownHeader
// import org.intellij.markdown.MarkdownTokenTypes

fun trackedHeading(
    headings: List<TocHeading>,
    onHeadingPositioned: (Int, Int) -> Unit,
    style: @Composable (MarkdownComponentModel) -> TextStyle,
): MarkdownComponent = { model ->
    val offset = model.node.startOffset
    val headingIdx = headings.indexOfFirst { it.sourceOffset == offset }
    val resolvedStyle = style(model)
    Box(
        modifier = if (headingIdx >= 0) {
            Modifier.onGloballyPositioned { coords ->
                onHeadingPositioned(headingIdx, coords.positionInRoot().y.toInt())
            }
        } else {
            Modifier
        }
    ) {
        MarkdownHeader(
            content = model.content,
            node = model.node,
            style = resolvedStyle,
        )
    }
}
```

- [ ] **Step 3: Wire custom heading components into markdownComponents()**

Update the `markdownComponents()` call to include heading overrides:

```kotlin
components = markdownComponents(
    codeFence = { /* existing code */ },
    codeBlock = { /* existing code */ },
    heading1 = trackedHeading(headings, onHeadingPositioned) { it.typography.h1 },
    heading2 = trackedHeading(headings, onHeadingPositioned) { it.typography.h2 },
    heading3 = trackedHeading(headings, onHeadingPositioned) { it.typography.h3 },
    heading4 = trackedHeading(headings, onHeadingPositioned) { it.typography.h4 },
    heading5 = trackedHeading(headings, onHeadingPositioned) { it.typography.h5 },
    heading6 = trackedHeading(headings, onHeadingPositioned) { it.typography.h6 },
),
```

- [ ] **Step 4: Build to verify compilation**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | tail -10`
Expected: BUILD SUCCESSFUL. Existing callers without new params still compile (defaults used).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt
git commit -m "feat(toc): add heading position tracking to MarkdownContent"
```

---

## Chunk 3: ViewerScreen TOC Integration

### Task 3: Hoist ScrollState and add TOC button + Bottom Sheet

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Hoist ScrollState**

Move `rememberScrollState()` from inside the `when` branches to the top of the `ViewerScreen` composable, near other state declarations (around line 100):

```kotlin
val markdownScrollState = rememberScrollState()
```

Replace the three `rememberScrollState()` calls inside the `when` branches:
- Line 306 (raw source): keep its own `rememberScrollState()` — raw source doesn't need TOC
- Line 321 (Markdown rendered): use `markdownScrollState`
- Line 335 (PlainText): keep its own `rememberScrollState()` — no TOC for plaintext

Only the Markdown rendered branch (line 321) should reference `markdownScrollState`.

- [ ] **Step 2: Add TOC state management**

Add state variables after the existing `showRawSource` declaration:

```kotlin
var showTocSheet by remember { mutableStateOf(false) }
val headingPositions = remember { mutableStateMapOf<Int, Int>() }
var scrollContainerRootY by remember { mutableIntStateOf(0) }
```

Clear stale positions when content changes:

```kotlin
LaunchedEffect(uiState) {
    headingPositions.clear()
}
```

Compute headings from content (inside the Scaffold, derived from uiState):

```kotlin
val headings = remember(uiState) {
    val state = uiState
    if (state is MarkdownUiState.Success) extractHeadings(state.content) else emptyList()
}
```

- [ ] **Step 3: Add TOC button to AppBar actions**

Insert between the raw source toggle block and the overflow menu block (between line 188 and 189), add:

```kotlin
if (uiState is MarkdownUiState.Success && !showRawSource && headings.isNotEmpty()) {
    IconButton(onClick = { showTocSheet = true }) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.List,
            contentDescription = "目录"
        )
    }
}
```

Add import: `import androidx.compose.material.icons.automirrored.filled.List`

- [ ] **Step 4: Add onGloballyPositioned to scroll container**

Update the Markdown rendered branch to track scroll container position and pass heading tracking. Note: `positionInRoot()` returns on-screen position which changes as the user scrolls. To get the absolute content offset (suitable for `scrollState.animateScrollTo()`), we must add the current scroll offset:

```kotlin
// Replace the Box wrapping MarkdownContent:
Box(
    modifier = Modifier
        .fillMaxSize()
        .onGloballyPositioned { coords ->
            scrollContainerRootY = coords.positionInRoot().y.toInt()
        }
        .verticalScroll(markdownScrollState)
) {
    MarkdownContent(
        markdown = state.content,
        modifier = Modifier.fillMaxSize(),
        headings = headings,
        onHeadingPositioned = { index, y ->
            // y is positionInRoot (on-screen), convert to absolute content offset
            headingPositions[index] = y - scrollContainerRootY + markdownScrollState.value
        },
    )
}
```

Add imports:
```kotlin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateMapOf
```

- [ ] **Step 5: Add Modal Bottom Sheet for TOC**

After the processing overlay `Box` (after line 391), add the bottom sheet:

```kotlin
if (showTocSheet && headings.isNotEmpty()) {
    ModalBottomSheet(
        onDismissRequest = { showTocSheet = false },
    ) {
        Text(
            text = "目录",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        HorizontalDivider()

        // Find current active heading based on scroll position
        val currentHeadingIndex by remember {
            derivedStateOf {
                val scrollY = markdownScrollState.value
                headingPositions.entries
                    .filter { it.value <= scrollY + 1 } // +1 for rounding tolerance
                    .maxByOrNull { it.value }
                    ?.key ?: headings.firstOrNull()?.index ?: -1
            }
        }

        val tocListState = rememberLazyListState()

        // Auto-scroll TOC list to current heading
        LaunchedEffect(currentHeadingIndex) {
            if (currentHeadingIndex >= 0) {
                tocListState.animateScrollToItem(currentHeadingIndex)
            }
        }

        LazyColumn(
            state = tocListState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp),
        ) {
            items(headings.size) { i ->
                val heading = headings[i]
                val isActive = heading.index == currentHeadingIndex
                val indent = ((heading.level - 1) * 16).dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showTocSheet = false
                            val targetY = headingPositions[heading.index]
                            if (targetY != null) {
                                scope.launch {
                                    markdownScrollState.animateScrollTo(targetY)
                                }
                            }
                        }
                        .padding(start = 16.dp + indent, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (heading.level <= 2) 6.dp else 4.dp)
                            .background(
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = CircleShape,
                            )
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = heading.title,
                        style = if (heading.level <= 2) MaterialTheme.typography.bodyMedium
                               else MaterialTheme.typography.bodySmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
```

Add imports:
```kotlin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.derivedStateOf
import com.peng.markdownviewer.ui.component.TocHeading
import com.peng.markdownviewer.ui.component.extractHeadings
```

- [ ] **Step 6: Build and verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | tail -10`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat(toc): add TOC bottom sheet with heading navigation"
```

---

## Chunk 4: Final Verification

### Task 4: End-to-end verification

- [ ] **Step 1: Run all unit tests**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew testDebugUnitTest 2>&1 | tail -20`
Expected: All tests PASS.

- [ ] **Step 2: Run full debug build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | tail -10`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Update CLAUDE.md known issues (if needed)**

No changes needed — TOC is a new feature, not a fix for a known issue.
