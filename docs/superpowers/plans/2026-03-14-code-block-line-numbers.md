# Code Block Line Numbers Fix — Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix code block line numbers that are clipped and duplicated by injecting line numbers as text into code strings before rendering, instead of drawing them on canvas.

**Architecture:** Override `beforeRender(Node)` in `CodeBlockPlugin` to walk the AST and prepend formatted line numbers to `FencedCodeBlock` and `IndentedCodeBlock` literals. Remove all canvas-based line number drawing from `CodeBlockWithLineNumbersSpan`, keeping only background/border rendering.

**Tech Stack:** Kotlin, Markwon 4.6.2, CommonMark AST, Android LineBackgroundSpan

**Spec:** `docs/superpowers/specs/2026-03-14-code-block-line-numbers-design.md`

---

## Chunk 1: Fix Line Numbers

### Task 1: Add `beforeRender()` line number injection to `CodeBlockPlugin`

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt`

- [ ] **Step 1: Add imports for AST traversal**

Add these imports to `CodeBlockPlugin.kt`:

```kotlin
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Node
```

- [ ] **Step 2: Add `prependLineNumbers()` helper function**

Add this private function inside `CodeBlockPlugin` class, after the property declarations (after line 34):

```kotlin
private fun prependLineNumbers(code: String?): String? {
    if (code.isNullOrEmpty()) return code
    val hasTrailingNewline = code.endsWith("\n")
    val lines = if (hasTrailingNewline) code.dropLast(1).split("\n") else code.split("\n")
    if (lines.isEmpty()) return code
    val width = maxOf(2, lines.size.toString().length)
    val result = lines.mapIndexed { index, line ->
        "%${width}d │ %s".format(index + 1, line)
    }.joinToString("\n")
    return if (hasTrailingNewline) "$result\n" else result
}
```

- [ ] **Step 3: Add `beforeRender()` override**

Add this override to `CodeBlockPlugin`, after the `prependLineNumbers` function:

```kotlin
override fun beforeRender(node: Node) {
    node.accept(object : AbstractVisitor() {
        override fun visit(fencedCodeBlock: FencedCodeBlock) {
            fencedCodeBlock.literal = prependLineNumbers(fencedCodeBlock.literal)
        }
        override fun visit(indentedCodeBlock: IndentedCodeBlock) {
            indentedCodeBlock.literal = prependLineNumbers(indentedCodeBlock.literal)
        }
    })
}
```

- [ ] **Step 4: Reduce `codeBlockMargin` in `configureTheme()`**

Change line 43 from:
```kotlin
.codeBlockMargin((48 * density).toInt())
```
to:
```kotlin
.codeBlockMargin((8 * density).toInt())
```

### Task 2: Remove canvas-based line number drawing from `CodeBlockWithLineNumbersSpan`

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt`

- [ ] **Step 1: Remove `lineNumColor` from `CodeBlockPlugin` properties and span construction**

Remove line 30:
```kotlin
private val lineNumColor = if (isDarkTheme) 0xFF6C7086.toInt() else 0xFFAAAAAA.toInt()
```

Change span construction in `configureSpansFactory` (lines 48-49 and 53-54) from:
```kotlin
CodeBlockWithLineNumbersSpan(bgColor, borderColor, lineNumColor, cornerRadius, density, scaledDensity)
```
to:
```kotlin
CodeBlockWithLineNumbersSpan(bgColor, borderColor, cornerRadius, density)
```

- [ ] **Step 2: Simplify `CodeBlockWithLineNumbersSpan` constructor and fields**

Replace the class declaration and fields (lines 60-80) with:

```kotlin
class CodeBlockWithLineNumbersSpan(
    private val bgColor: Int,
    private val borderColor: Int,
    private val cornerRadius: Float,
    private val density: Float
) : LineBackgroundSpan {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = borderColor
    }
```

This removes: `lineNumColor` param, `scaledDensity` param, `numPaint`.

- [ ] **Step 3: Remove line number drawing from `drawBackground()`**

Delete everything from line 138 ("// --- Draw line number ---") through line 152 (the `drawText` call). This removes:
- `isFirstVisualLine` detection
- `textBefore` / `lineNum` calculation
- `numX` / `drawText` call

The method should end after the background `when` block (after line 136's closing `}`), then just close with `}`.

- [ ] **Step 4: Verify no unused imports**

Check that all imports in the file are still used. `Typeface` is still needed for `configureTheme()`. No removals expected.

### Task 3: Build and verify

- [ ] **Step 1: Build the project**

Run:
```bash
cd /Users/peng/Documents/AI/MarkDownApp && ./gradlew assembleDebug
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt
git commit -m "fix: inject line numbers as text instead of canvas drawing

Line numbers were clipped by Android's canvas clip bounds when drawn
in the margin area via LineBackgroundSpan. Now prepend line numbers
directly into code block text in beforeRender(), making them part of
the rendered content and immune to canvas clipping."
```
