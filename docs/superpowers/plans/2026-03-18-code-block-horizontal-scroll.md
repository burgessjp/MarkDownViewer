# 代码块水平滚动 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 代码块不换行，超出宽度时水平滚动，行号固定左侧，集成复制按钮。

**Architecture:** 使用 markwon-recycler 将 Markdown 按块拆分到 RecyclerView。代码块使用自定义 Entry/ViewHolder（固定行号 + HorizontalScrollView + 复制按钮），普通文本使用 SimpleEntry 保持现有样式。截图功能适配 RecyclerView 全量布局。

**Tech Stack:** Markwon 4.6.2 + markwon-recycler, Prism4j 2.0.0, Jetpack Compose AndroidView, RecyclerView

**Spec:** `docs/superpowers/specs/2026-03-17-code-block-horizontal-scroll-design.md`

---

## Chunk 1: 依赖和基础设施

### Task 1: 添加 markwon-recycler 依赖

**Files:**
- Modify: `gradle/libs.versions.toml:25-33`
- Modify: `app/build.gradle.kts:60-66`

- [ ] **Step 1: 在 libs.versions.toml 添加 markwon-recycler 库定义**

在 `[libraries]` 的 markwon 组之后添加：

```toml
markwon-recycler = { group = "io.noties.markwon", name = "recycler", version.ref = "markwon" }
```

- [ ] **Step 2: 在 build.gradle.kts 添加 dependency**

在 `// Markwon` 部分添加：

```kotlin
implementation(libs.markwon.recycler)
```

- [ ] **Step 3: 验证依赖能解析**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew dependencies --configuration debugRuntimeClasspath | grep recycler`
Expected: 输出包含 `io.noties.markwon:recycler:4.6.2`

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts
git commit -m "build: 添加 markwon-recycler 依赖"
```

---

## Chunk 2: 重写 CodeBlockPlugin

### Task 2: 创建代码块自定义布局 XML

**Files:**
- Create: `app/src/main/res/layout/item_code_block.xml`

- [ ] **Step 1: 创建代码块布局文件**

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/code_block_container"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginStart="16dp"
    android:layout_marginEnd="16dp"
    android:layout_marginTop="8dp"
    android:layout_marginBottom="8dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal">

        <TextView
            android:id="@+id/line_numbers"
            android:layout_width="wrap_content"
            android:layout_height="match_parent"
            android:gravity="end"
            android:paddingStart="12dp"
            android:paddingEnd="8dp"
            android:paddingTop="12dp"
            android:paddingBottom="12dp"
            android:fontFamily="monospace"
            android:textSize="14sp"
            android:lineSpacingExtra="2dp" />

        <View
            android:id="@+id/divider"
            android:layout_width="1dp"
            android:layout_height="match_parent" />

        <HorizontalScrollView
            android:id="@+id/code_scroll"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:scrollbars="horizontal"
            android:fadingEdge="horizontal"
            android:fadingEdgeLength="16dp"
            android:fillViewport="true">

            <TextView
                android:id="@+id/code_content"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:paddingStart="8dp"
                android:paddingEnd="12dp"
                android:paddingTop="12dp"
                android:paddingBottom="12dp"
                android:fontFamily="monospace"
                android:textSize="14sp"
                android:lineSpacingExtra="2dp"
                android:textIsSelectable="true" />
        </HorizontalScrollView>
    </LinearLayout>

    <ImageView
        android:id="@+id/copy_button"
        android:layout_width="36dp"
        android:layout_height="36dp"
        android:layout_gravity="top|end"
        android:layout_marginTop="4dp"
        android:layout_marginEnd="4dp"
        android:padding="8dp"
        android:alpha="0.6"
        android:src="@android:drawable/ic_menu_save"
        android:contentDescription="复制代码"
        android:background="?attr/selectableItemBackgroundBorderless" />
</FrameLayout>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/layout/item_code_block.xml
git commit -m "feat: 添加代码块自定义布局 XML"
```

### Task 3: 创建默认文本 item 布局 XML

**Files:**
- Create: `app/src/main/res/layout/item_markdown_text.xml`

SimpleEntry 需要一个自定义布局来保持现有 Serif 字体和样式。

- [ ] **Step 1: 创建默认文本布局文件**

```xml
<?xml version="1.0" encoding="utf-8"?>
<TextView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/text"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:fontFamily="serif"
    android:textIsSelectable="true"
    android:paddingStart="16dp"
    android:paddingEnd="16dp"
    android:lineSpacingMultiplier="1.2" />
```

注意：文字颜色、链接颜色、字号将在 MarkdownView 的 update 回调中动态设置。

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/layout/item_markdown_text.xml
git commit -m "feat: 添加默认 Markdown 文本 item 布局"
```

### Task 4: 重写 CodeBlockPlugin.kt

**Files:**
- Rewrite: `app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt`

完全重写此文件。删除 `beforeRender`（行号注入）、`configureSpansFactory`（LineBackgroundSpan）、`CodeBlockWithLineNumbersSpan` 类和 `createCopyOverlay` 函数。保留 `configureTheme`。新增 `CodeBlockEntry` 类。

- [ ] **Step 1: 重写 CodeBlockPlugin.kt**

```kotlin
package com.peng.markdownviewer.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.peng.markdownviewer.R
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.recycler.MarkwonAdapter
import io.noties.prism4j.Prism4j
import io.noties.markwon.syntax.Prism4jSyntaxHighlight
import io.noties.markwon.syntax.Prism4jTheme
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Node

class CodeBlockPlugin(
    private val context: Context,
    private val isDarkTheme: Boolean
) : AbstractMarkwonPlugin() {

    private val density = context.resources.displayMetrics.density
    private val scaledDensity = context.resources.displayMetrics.scaledDensity

    override fun configureTheme(builder: MarkwonTheme.Builder) {
        builder
            .codeBlockTypeface(Typeface.MONOSPACE)
            .codeTypeface(Typeface.MONOSPACE)
            .codeBlockTextSize((14 * scaledDensity).toInt())
            .codeTextSize((14 * scaledDensity).toInt())
            .codeBlockMargin((8 * density).toInt())
    }
}

class CodeBlockEntry(
    private val isDarkTheme: Boolean,
    private val prism4j: Prism4j,
    private val prism4jTheme: Prism4jTheme
) : MarkwonAdapter.Entry<Node, CodeBlockEntry.Holder>() {

    private val bgColor = if (isDarkTheme) 0xFF1E1E2E.toInt() else 0xFFF5F5F5.toInt()
    private val borderColor = if (isDarkTheme) 0xFF313244.toInt() else 0xFFE0E0E0.toInt()
    private val lineNumBgColor = if (isDarkTheme) 0xFF181825.toInt() else 0xFFEBEBEB.toInt()
    private val lineNumTextColor = if (isDarkTheme) 0xFF6C7086.toInt() else 0xFF999999.toInt()
    private val dividerColor = if (isDarkTheme) 0xFF313244.toInt() else 0xFFDDDDDD.toInt()
    private val codeTextColor = if (isDarkTheme) 0xFFCDD6F4.toInt() else 0xFF1A1A1A.toInt()
    private val cornerRadius = 12f

    private val highlighter = Prism4jSyntaxHighlight.create(prism4j, prism4jTheme)

    class Holder(itemView: View) : MarkwonAdapter.Holder(itemView) {
        val container: FrameLayout = itemView.findViewById(R.id.code_block_container)
        val lineNumbers: TextView = itemView.findViewById(R.id.line_numbers)
        val divider: View = itemView.findViewById(R.id.divider)
        val codeScroll: HorizontalScrollView = itemView.findViewById(R.id.code_scroll)
        val codeContent: TextView = itemView.findViewById(R.id.code_content)
        val copyButton: ImageView = itemView.findViewById(R.id.copy_button)
    }

    override fun createHolder(inflater: LayoutInflater, parent: ViewGroup): Holder {
        val view = inflater.inflate(R.layout.item_code_block, parent, false)
        return Holder(view)
    }

    override fun bindHolder(markwon: Markwon, holder: Holder, node: Node) {
        val code = when (node) {
            is FencedCodeBlock -> node.literal?.trimEnd('\n') ?: ""
            is IndentedCodeBlock -> node.literal?.trimEnd('\n') ?: ""
            else -> ""
        }
        val language = if (node is FencedCodeBlock) node.info?.takeIf { it.isNotBlank() } else null

        val lines = code.split("\n")
        val density = holder.itemView.context.resources.displayMetrics.density

        // --- Container background ---
        val bgDrawable = GradientDrawable().apply {
            setColor(bgColor)
            setStroke((1 * density).toInt(), borderColor)
            this.cornerRadius = this@CodeBlockEntry.cornerRadius * density
        }
        holder.container.background = bgDrawable

        // --- Line numbers ---
        val lineNumWidth = maxOf(2, lines.size.toString().length)
        val lineNumbersText = lines.indices.joinToString("\n") { i ->
            "%${lineNumWidth}d".format(i + 1)
        }
        holder.lineNumbers.text = lineNumbersText
        holder.lineNumbers.setTextColor(lineNumTextColor)
        holder.lineNumbers.setBackgroundColor(lineNumBgColor)

        // --- Divider ---
        holder.divider.setBackgroundColor(dividerColor)

        // --- Code content with syntax highlighting ---
        val highlighted = if (language != null) {
            highlighter.highlight(language, code)
        } else {
            code
        }
        holder.codeContent.text = highlighted
        holder.codeContent.setTextColor(codeTextColor)

        // Reset scroll position
        holder.codeScroll.scrollTo(0, 0)

        // --- Copy button ---
        holder.copyButton.setOnClickListener {
            val clipboard = holder.itemView.context.getSystemService(Context.CLIPBOARD_SERVICE)
                as ClipboardManager
            val clip = ClipData.newPlainText("code", code)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(holder.itemView.context, "已复制", Toast.LENGTH_SHORT).show()
        }
    }
}
```

- [ ] **Step 2: 验证编译通过**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt
git commit -m "feat: 重写 CodeBlockPlugin，新增 CodeBlockEntry 支持水平滚动和固定行号"
```

---

## Chunk 3: MarkdownView 和 MarkwonProvider 改造

### Task 5: 修改 MarkwonProvider 暴露 Prism4j 和 Theme

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/markdown/MarkwonProvider.kt`

`CodeBlockEntry` 需要 `Prism4j` 实例和 `Prism4jTheme`，需要从 `MarkwonProvider` 暴露出来。

- [ ] **Step 1: 修改 MarkwonProvider 暴露 prism4j 和 prism4jTheme**

```kotlin
package com.peng.markdownviewer.markdown

import android.content.Context
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.Prism4jThemeDefault
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.markwon.syntax.Prism4jTheme
import io.noties.prism4j.Prism4j

class MarkwonProvider(private val context: Context) {

    val prism4j = Prism4j(GrammarLocatorDef())

    fun getPrismTheme(isDarkTheme: Boolean): Prism4jTheme {
        return if (isDarkTheme) {
            Prism4jThemeDarkula.create()
        } else {
            Prism4jThemeDefault.create()
        }
    }

    fun get(isDarkTheme: Boolean): Markwon {
        val prismTheme = getPrismTheme(isDarkTheme)

        return Markwon.builder(context)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(HtmlPlugin.create())
            .usePlugin(SyntaxHighlightPlugin.create(prism4j, prismTheme))
            .usePlugin(CodeBlockPlugin(context, isDarkTheme))
            .usePlugin(CustomTablePlugin(context, isDarkTheme))
            .usePlugin(BlockQuotePlugin(context, isDarkTheme))
            .build()
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/markdown/MarkwonProvider.kt
git commit -m "refactor: MarkwonProvider 暴露 prism4j 和 prism4jTheme"
```

### Task 6: 重写 MarkdownView 使用 RecyclerView

**Files:**
- Rewrite: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt`

从单一 TextView 改为 RecyclerView + MarkwonAdapter。

- [ ] **Step 1: 重写 MarkdownView.kt**

```kotlin
package com.peng.markdownviewer.ui.component

import android.text.method.LinkMovementMethod
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.peng.markdownviewer.R
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.markdown.CodeBlockEntry
import com.peng.markdownviewer.markdown.MarkwonProvider
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import io.noties.markwon.recycler.MarkwonAdapter
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.IndentedCodeBlock

@Composable
fun MarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
    onViewCreated: ((View) -> Unit)? = null
) {
    val context = LocalContext.current
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val textColor = MaterialTheme.colorScheme.onBackground.toArgb()
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()

    val markwonProvider = remember(context) { MarkwonProvider(context) }
    val markwon = remember(isDark) { markwonProvider.get(isDark) }

    val adapter = remember(isDark) {
        val prismTheme = markwonProvider.getPrismTheme(isDark)
        val codeBlockEntry = CodeBlockEntry(isDark, markwonProvider.prism4j, prismTheme)
        MarkwonAdapter.builder(R.layout.item_markdown_text, R.id.text)
            .include(FencedCodeBlock::class.java, codeBlockEntry)
            .include(IndentedCodeBlock::class.java, codeBlockEntry)
            .build()
    }

    AndroidView(
        factory = { ctx ->
            RecyclerView(ctx).apply {
                layoutManager = LinearLayoutManager(ctx)
                this.adapter = adapter
                isNestedScrollingEnabled = true
                onViewCreated?.invoke(this)
            }
        },
        update = { recyclerView ->
            // Update text styles on all visible default text items
            for (i in 0 until recyclerView.childCount) {
                val child = recyclerView.getChildAt(i)
                val textView = child?.findViewById<TextView>(R.id.text)
                if (textView != null) {
                    textView.setTextColor(textColor)
                    textView.setLinkTextColor(linkColor)
                    textView.movementMethod = LinkMovementMethod.getInstance()
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSize.markdownSp)
                }
            }

            // Set markdown content
            adapter.setMarkdown(markwon, markdown)
            adapter.notifyDataSetChanged()
        },
        modifier = modifier.fillMaxSize()
    )
}
```

- [ ] **Step 2: 验证编译通过**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt
git commit -m "feat: MarkdownView 改用 RecyclerView + MarkwonAdapter"
```

### Task 7: 修改 ViewerScreen 移除外层 verticalScroll

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt:252-263`

RecyclerView 自带滚动，不需要外层 Compose 的 verticalScroll。

- [ ] **Step 1: 移除 MarkdownUiState.Success 分支的 verticalScroll**

将 ViewerScreen.kt 中的：

```kotlin
is MarkdownUiState.Success -> {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        MarkdownView(
            markdown = state.content,
            modifier = Modifier.fillMaxSize(),
            onViewCreated = { view -> markdownView = view }
        )
    }
}
```

改为：

```kotlin
is MarkdownUiState.Success -> {
    MarkdownView(
        markdown = state.content,
        modifier = Modifier.fillMaxSize(),
        onViewCreated = { view -> markdownView = view }
    )
}
```

- [ ] **Step 2: 清理不再需要的 import**

如果 `rememberScrollState` 和 `verticalScroll` 只在 Success 分支使用（PlainText 分支仍需要），检查后保留或删除。PlainText 分支仍使用 verticalScroll，所以 import 保留。

- [ ] **Step 3: 验证编译通过**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "refactor: ViewerScreen 移除 Markdown 视图的外层 verticalScroll"
```

---

## Chunk 4: 截图兼容和构建验证

### Task 8: 修改 ShareRepository 支持 RecyclerView 截图

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt:31-57`

当传入 View 是 RecyclerView 时，需要先强制全量布局再截图。

- [ ] **Step 1: 添加 RecyclerView 截图支持**

在 `ShareRepository` 的 `captureBitmap` 方法中，检测 RecyclerView 并做特殊处理。在 `captureBitmap` 方法之前添加 import：

在文件顶部添加：

```kotlin
import android.widget.HorizontalScrollView
import androidx.recyclerview.widget.RecyclerView
```

将 `captureBitmap` 方法替换为：

```kotlin
fun captureBitmap(view: View, backgroundColor: Int): Result<Bitmap> {
    return try {
        if (view is RecyclerView) {
            captureRecyclerView(view, backgroundColor)
        } else {
            captureSimpleView(view, backgroundColor)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun captureSimpleView(view: View, backgroundColor: Int): Result<Bitmap> {
    val width = view.width
    val height = view.height

    if (width <= 0 || height <= 0) {
        return Result.failure(IllegalStateException("视图尚未渲染"))
    }
    if (height > MAX_HEIGHT) {
        return Result.failure(IllegalStateException("文档过长，无法生成图片"))
    }

    val bitmap = if (height <= CANVAS_MAX_HEIGHT) {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)
        view.draw(canvas)
        bmp
    } else {
        renderChunked(view, width, height, backgroundColor)
    }

    return Result.success(bitmap)
}

private fun captureRecyclerView(
    recyclerView: RecyclerView,
    backgroundColor: Int
): Result<Bitmap> {
    val adapter = recyclerView.adapter ?: return Result.failure(
        IllegalStateException("RecyclerView 没有 adapter")
    )
    val width = recyclerView.width
    if (width <= 0) {
        return Result.failure(IllegalStateException("视图尚未渲染"))
    }

    // Save current scroll position
    val layoutManager = recyclerView.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
    val savedPosition = layoutManager?.findFirstVisibleItemPosition() ?: 0
    val savedOffset = layoutManager?.findViewByPosition(savedPosition)?.top ?: 0

    // Measure RecyclerView with unspecified height to get full content height
    val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
    val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
    recyclerView.measure(widthSpec, heightSpec)
    val fullHeight = recyclerView.measuredHeight

    if (fullHeight <= 0) {
        return Result.failure(IllegalStateException("视图尚未渲染"))
    }
    if (fullHeight > MAX_HEIGHT) {
        return Result.failure(IllegalStateException("文档过长，无法生成图片"))
    }

    // Layout with full height to force all items to be created
    recyclerView.layout(recyclerView.left, recyclerView.top,
        recyclerView.left + width, recyclerView.top + fullHeight)

    // Expand all HorizontalScrollViews to full content width for capture
    expandHorizontalScrollViews(recyclerView)

    val bitmap = if (fullHeight <= CANVAS_MAX_HEIGHT) {
        val bmp = Bitmap.createBitmap(width, fullHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        canvas.drawColor(backgroundColor)
        recyclerView.draw(canvas)
        bmp
    } else {
        renderChunked(recyclerView, width, fullHeight, backgroundColor)
    }

    // Restore: trigger re-layout to normal size
    recyclerView.requestLayout()
    recyclerView.post {
        layoutManager?.scrollToPositionWithOffset(savedPosition, savedOffset)
    }

    return Result.success(bitmap)
}

private fun expandHorizontalScrollViews(viewGroup: android.view.ViewGroup) {
    for (i in 0 until viewGroup.childCount) {
        val child = viewGroup.getChildAt(i)
        if (child is HorizontalScrollView) {
            val scrollChild = child.getChildAt(0) ?: continue
            // Measure child at full (unconstrained) width
            val childWidthSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            val childHeightSpec = View.MeasureSpec.makeMeasureSpec(
                scrollChild.height, View.MeasureSpec.EXACTLY
            )
            scrollChild.measure(childWidthSpec, childHeightSpec)
            val fullWidth = scrollChild.measuredWidth
            // Layout child at full width
            scrollChild.layout(0, 0, fullWidth, scrollChild.measuredHeight)
            // Also expand HorizontalScrollView itself to prevent clipping during draw
            child.layout(child.left, child.top, child.left + fullWidth, child.bottom)
        } else if (child is android.view.ViewGroup) {
            expandHorizontalScrollViews(child)
        }
    }
}
```

- [ ] **Step 2: 验证编译通过**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt
git commit -m "feat: ShareRepository 支持 RecyclerView 完整截图"
```

### Task 9: 构建完整 APK 验证

**Files:** 无新文件

- [ ] **Step 1: 完整构建 debug APK**

Run: `cd /Users/peng/Documents/AI/MarkDownApp && ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL，APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`

- [ ] **Step 2: 如果构建失败，修复问题并重新构建**

常见可能的问题：
- `R.id.text` / `R.id.code_block_container` 等 ID 找不到 → 检查 XML 布局文件
- markwon-recycler API 不匹配 → 检查 import 和方法签名
- Prism4jTheme.apply 签名不对 → 查阅 Prism4jTheme 接口确认参数

- [ ] **Step 3: 构建成功后最终 commit**

```bash
git add -A
git commit -m "feat: 代码块水平滚动功能完成"
```
