# Markdown 间距与段落层次优化 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 通过自定义 RecyclerView.ItemDecoration，为 Markdown 渲染的各类节点（Heading、Paragraph、ThematicBreak）添加合理的间距，改善阅读层次感。

**Architecture:** 创建 `MarkdownSpacingDecoration` 继承 `RecyclerView.ItemDecoration`，在 `getItemOffsets()` 中通过 `parent.adapter` 获取 `MarkwonAdapter` 引用并调用 `getItems()` 获取节点类型，按查表方式设置 top offset。间距折叠策略为只设 top，取 `max(当前节点上间距, 前节点下间距)`。通过 `parent.adapter` 动态获取引用，避免主题切换时 adapter 重建导致引用过期。

**Tech Stack:** Kotlin, RecyclerView.ItemDecoration, Markwon 4.6.2 MarkwonAdapter, CommonMark Node API

---

## Chunk 1: Implementation

### Task 1: Create MarkdownSpacingDecoration

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/markdown/MarkdownSpacingDecoration.kt`

- [ ] **Step 1: Create MarkdownSpacingDecoration.kt**

```kotlin
package com.peng.markdownviewer.markdown

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import io.noties.markwon.recycler.MarkwonAdapter
import org.commonmark.node.Heading
import org.commonmark.node.Paragraph
import org.commonmark.node.ThematicBreak

class MarkdownSpacingDecoration(
    context: Context
) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density

    // Spacing values in dp: Pair(topDp, bottomDp)
    private val headingMajorSpacing = Pair(24f, 12f)   // H1, H2
    private val headingMinorSpacing = Pair(20f, 8f)    // H3-H6
    private val paragraphSpacing = Pair(4f, 4f)
    private val thematicBreakSpacing = Pair(24f, 24f)
    private val defaultSpacing = Pair(4f, 4f)

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val adapter = parent.adapter as? MarkwonAdapter ?: return
        val items = adapter.getItems()
        if (position >= items.size) return

        val currentNode = items[position]
        val currentSpacing = getSpacing(currentNode)

        // First item: no top spacing
        if (position == 0) {
            outRect.top = 0
            return
        }

        // Collapse margins: top = max(current.top, previous.bottom)
        val previousNode = items[position - 1]
        val previousSpacing = getSpacing(previousNode)
        val collapsedTop = maxOf(currentSpacing.first, previousSpacing.second)
        outRect.top = dpToPx(collapsedTop)
    }

    private fun getSpacing(node: org.commonmark.node.Node): Pair<Float, Float> {
        return when (node) {
            is Heading -> if (node.level <= 2) headingMajorSpacing else headingMinorSpacing
            is Paragraph -> paragraphSpacing
            is ThematicBreak -> thematicBreakSpacing
            else -> defaultSpacing
        }
    }

    private fun dpToPx(dp: Float): Int {
        return (dp * density + 0.5f).toInt()
    }
}
```

- [ ] **Step 2: Verify file compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin 2>&1 | tail -5`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/markdown/MarkdownSpacingDecoration.kt
git commit -m "feat: 添加 MarkdownSpacingDecoration 实现节点间距控制"
```

### Task 2: Register ItemDecoration in MarkdownView

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt`

- [ ] **Step 1: Add import and register decoration**

Add import at the top of MarkdownView.kt:
```kotlin
import com.peng.markdownviewer.markdown.MarkdownSpacingDecoration
```

In the `AndroidView` factory block (line 78), after `this.adapter = adapter`, add the decoration:
```kotlin
addItemDecoration(MarkdownSpacingDecoration(ctx))
```

The factory block should look like:
```kotlin
factory = { ctx ->
    RecyclerView(ctx).apply {
        layoutManager = LinearLayoutManager(ctx)
        this.adapter = adapter
        addItemDecoration(MarkdownSpacingDecoration(ctx))
        isNestedScrollingEnabled = true
        // ... rest unchanged
    }
}
```

- [ ] **Step 2: Build and verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | tail -5`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt
git commit -m "feat: 注册 MarkdownSpacingDecoration 到 RecyclerView"
```
