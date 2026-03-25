# 目录大纲导航 (TOC) — 设计文档

## 概述

在 ViewerScreen 中为 Markdown 文件添加目录大纲导航功能。用户可通过 AppBar 按钮打开底部抽屉，查看文档标题结构并快速跳转到指定位置。

## 动机

阅读长 Markdown 文档时，用户缺乏基于标题的快速定位手段，只能手动滚动查找内容。TOC 导航可以显著提升长文档的阅读效率。

## 设计

### 交互方式

采用 Material 3 Modal Bottom Sheet，从底部弹出大纲列表。

### 触发入口

在 ViewerScreen 的 `TopAppBar` 右侧新增一个图标按钮（`Icons.AutoMirrored.Filled.List` 或类似图标），位于 raw source toggle 按钮和溢出菜单（⋮）之间。

**显示条件：**

- 文件类型为 Markdown（`MarkdownUiState.Success`）
- 文档中存在至少一个标题（H1-H6）
- 非 raw source 模式

不满足以上条件时，按钮隐藏。

### 标题提取

使用正则表达式从 Markdown 原文中提取标题，需跳过代码块（fenced code blocks）内的内容：

```kotlin
fun extractHeadings(markdown: String): List<TocHeading> {
    // 先移除 fenced code blocks（``` 或 ~~~ 包围的区域）
    val codeBlockRegex = Regex("^(`{3,}|~{3,}).*?\\n[\\s\\S]*?^\\1", RegexOption.MULTILINE)
    val cleaned = markdown.replace(codeBlockRegex, "")

    val headingRegex = Regex("^(#{1,6})\\s+(.+)$", RegexOption.MULTILINE)
    return headingRegex.findAll(cleaned).mapIndexed { index, match ->
        TocHeading(
            level = match.groupValues[1].length,
            title = match.groupValues[2].stripInlineMarkup(),
            index = index,
            sourceOffset = match.range.first,
        )
    }.toList()
}
```

提取结果为有序列表：

```kotlin
data class TocHeading(
    val level: Int,          // 1-6
    val title: String,       // 标题纯文本（去除 # 前缀和行内格式标记）
    val index: Int,          // 在所有标题中的序号
    val sourceOffset: Int,   // 在源文本中的字符偏移量，用于与渲染组件匹配
)
```

**标题文本清理**：`title` 字段需去除行内格式标记（如 `**bold**` → `bold`、`` `code` `` → `code`、`[text](url)` → `text`）。

**Setext 风格标题**：暂不支持（`===` / `---` 下划线式标题）。实际使用中 ATX 风格（`#` 前缀）占绝大多数，后续如有需求可扩展。

### 标题位置追踪

通过 MMR 的 `markdownComponents` 自定义 heading1-heading6 组件，在每个标题的 `Modifier.onGloballyPositioned` 回调中记录其 Y 坐标。

**Index 匹配策略**：自定义 heading 组件通过 `ASTNode.startOffset` 与 `TocHeading.sourceOffset` 匹配，避免使用可变计数器（Compose 重组可能打乱顺序）：

```kotlin
heading1 = { model ->
    val offset = model.node.startOffset
    val headingIdx = headings.indexOfFirst { it.sourceOffset == offset }
    MarkdownHeader(model, modifier = Modifier.onGloballyPositioned { coords ->
        if (headingIdx >= 0) {
            // positionInRoot() 获取绝对坐标，减去滚动容器在 root 中的偏移
            val y = coords.positionInRoot().y.toInt() - scrollContainerRootY
            headingPositions[headingIdx] = y
        }
    })
}
```

**坐标空间**：使用 `positionInRoot()` 获取全局坐标，减去滚动容器本身在 root 中的 Y 偏移量（通过在滚动容器上也添加 `onGloballyPositioned` 获取）。这样得到的是相对于滚动容器内容区域的绝对偏移量，可直接用于 `scrollState.animateScrollTo()`。

**前置条件**：当前 `ScrollState` 在 `when` 分支内通过 `rememberScrollState()` 创建，需要将其提升到 ViewerScreen 的外层作用域，使 TOC 跳转逻辑和滚动容器共享同一个 `ScrollState` 实例。由于 `verticalScroll` 会一次性布局全部内容，所有标题的位置在首次布局后即可获得。

### 当前位置高亮

根据 `scrollState.value`（当前滚动偏移量），在 `headingPositions` 中查找最后一个 Y 坐标 ≤ 当前偏移量的标题，标记为「当前位置」。

在底部抽屉的 TOC 列表中，当前标题项用主题色（`#2AABEE`）高亮显示。

### 底部抽屉 UI

```
┌─────────────────────────┐
│        ── (拖拽手柄)      │
│  目录                     │
│  ─────────────────────── │
│  ● 项目介绍           ← 高亮 │
│  ● 安装步骤               │
│      ○ 环境要求           │
│      ○ 下载安装           │
│  ● 使用方法               │
│      ○ 打开文件           │
│      ○ 主题设置           │
│  ● 常见问题               │
└─────────────────────────┘
```

- 标题按层级缩进（H1 不缩进，H2 缩进一级，H3 缩进两级，以此类推）
- 不同层级使用不同大小的圆点标记
- 当前位置的标题项使用主题色高亮
- TOC 列表使用 `LazyColumn` 实现，支持内部滚动
- 打开时自动滚动到当前高亮项使其可见
- 底部抽屉最大高度为屏幕 60%，依赖 Material 3 `ModalBottomSheet` 默认行为
- TOC 按钮和列表项需设置 `contentDescription` 以支持无障碍访问

### 跳转行为

1. 用户点击 TOC 列表中的标题项
2. 关闭底部抽屉
3. `scrollState.animateScrollTo(targetY)` 平滑滚动到目标标题位置

### 改动范围

| 文件 | 改动 |
|------|------|
| `ViewerScreen.kt` | 提升 ScrollState；新增 TOC 按钮、Bottom Sheet、跳转逻辑 |
| `MarkdownContent.kt` | 自定义 heading 组件以追踪位置；接收 headingPositions 和 scrollContainerRootY 参数 |
| 新建 `TocModels.kt` | `TocHeading` 数据类、标题提取函数（含代码块过滤和行内标记清理） |

不涉及 ViewModel 层改动——TOC 是纯 UI 层功能，标题提取和位置追踪均在 Composable 内完成。

## 边界情况

- **无标题文件**：隐藏 TOC 按钮
- **纯文本 / PDF**：不显示 TOC 按钮
- **Raw source 模式**：隐藏 TOC 按钮（标题未渲染，无法定位）
- **重复标题文本**：使用 sourceOffset 匹配，不依赖标题文本
- **动态位置变化**：字体大小更改后，`onGloballyPositioned` 会自动重新触发更新位置
- **代码块内的 `#` 行**：标题提取时先移除 fenced code blocks，避免误匹配
- **Setext 标题**：暂不支持，作为已知限制记录
- **长目录文档**：TOC 列表内部可滚动，打开时自动定位到当前高亮项
