# Code Block Line Numbers Fix — Design Spec

## Problem

Code block line numbers are broken in two ways:
1. **Clipped**: Two-digit numbers only show the ones digit (e.g., "10" shows as "0") because Android's canvas is clipped to the text content area in `LineBackgroundSpan.drawBackground()`, and line numbers are drawn in the margin zone outside the clip bounds.
2. **Duplicated on wrap**: Soft-wrapped lines trigger the drawing callback again, causing the same line number to appear twice.

Three prior attempts using `LineBackgroundSpan` and `LeadingMarginSpan` all failed due to the fundamental canvas clipping constraint.

## Solution: Preprocess Line Number Injection

Inject line numbers as plain text into the code string **before** Markwon renders it. This completely bypasses canvas clipping because line numbers become part of the rendered text content.

## Architecture

### Flow

```
Markdown source
  → CommonMark parser produces AST (FencedCodeBlock / IndentedCodeBlock nodes)
  → CodeBlockPlugin.beforeRender() walks AST, modifies node.literal in-place
  → CorePlugin's visitor reads modified literal, calls SyntaxHighlight.highlight()
  → Prism4j applies syntax highlighting to code (line number prefix gets default color)
  → CodeBlockWithLineNumbersSpan draws background only (no line numbers)
```

### Why `beforeRender()` (not `configureVisitor()`)

Markwon's visitor registry uses a HashMap — the last plugin to register a visitor for a node type **replaces** all prior ones. Using `configureVisitor()` would override CorePlugin's `FencedCodeBlock` visitor, breaking syntax highlighting.

`SyntaxHighlightPlugin` works by registering a `SyntaxHighlight` implementation via `configureConfiguration()`, which CorePlugin's built-in visitor calls. It does NOT register its own visitor.

The `beforeRender(Node)` hook runs after parsing but before visiting, so we can modify `node.literal` in-place and CorePlugin's visitor will see the modified text.

### Line Number Format

```
 1 │ public class Foo {
 2 │     int x = 1;
10 │ // line ten
```

- Right-aligned, width = number of digits in total line count (min 2)
- Separator: `│` (U+2502 BOX DRAWINGS LIGHT VERTICAL)
- One space after separator before code

### Changes to CodeBlockPlugin.kt

1. **Add `beforeRender(Node)` override** — Walk the AST using `AbstractVisitor`, visit `FencedCodeBlock` and `IndentedCodeBlock` nodes. For each:
   - Get `node.literal` (the raw code text)
   - Split by `\n`, drop trailing empty line if present
   - Compute width = max(2, digits in line count)
   - Prepend formatted line number to each line: `"%${width}d │ %s"`
   - Re-join with `\n` and set `node.literal`

2. **Simplify `CodeBlockWithLineNumbersSpan`** — Remove all line-number drawing logic:
   - Remove `numPaint`
   - Remove `isFirstVisualLine` detection
   - Remove `drawText` call
   - Remove `lineNumColor` parameter
   - Keep only background + border drawing

3. **Reduce `codeBlockMargin`** — From 48dp to 8dp (only need a small left padding for the background, no longer reserving space for hand-drawn line numbers)

4. **Clean up `CodeBlockPlugin` constructor** — Remove `lineNumColor` field since it's no longer used.

### Edge Cases

- **Null or empty literal**: Skip injection, return as-is
- **Trailing newline**: Most code blocks end with `\n`; strip before splitting, re-add after joining to avoid an empty numbered line
- **Very long code (100+ lines)**: Width auto-adjusts to 3 digits
- **Single-line code blocks**: Still get a line number (`" 1 │ code"`) — consistent behavior
- **Both block types**: `FencedCodeBlock` and `IndentedCodeBlock` both get line numbers
- **Syntax highlighting on prefixes**: The `│` character (U+2502) is not a valid token in any Prism4j grammar, so line number prefixes will not be colorized by syntax highlighting. Digits before `│` may occasionally match number literals in some grammars — acceptable visual variance

### Copy Behavior

The copy overlay (`createCopyOverlay`) copies `textView.text.toString()`, which will now include line number prefixes. This is acceptable for a viewer app — the primary use case is reading, not copying code.

### What We're NOT Doing

- No separate coloring for line numbers (they get the default code text color)
- No stripping of line numbers on copy (acceptable trade-off)
- No changes to `MarkwonProvider.kt` plugin registration order (not needed)
