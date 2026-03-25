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

使用正则表达式从 Markdown 原文中提取标题：

```kotlin
val headingRegex = Regex("^(#{1,6})\\s+(.+)$", RegexOption.MULTILINE)
```

提取结果为有序列表：

```kotlin
data class TocHeading(
    val level: Int,      // 1-6
    val title: String,   // 标题文本（去除 # 前缀）
    val index: Int,      // 在所有标题中的序号，用于匹配位置
)
```

### 标题位置追踪

通过 MMR 的 `markdownComponents` 自定义 heading1-heading6 组件，在每个标题的 `Modifier.onGloballyPositioned` 回调中记录其 Y 坐标：

```kotlin
// 存储标题位置的状态
val headingPositions = remember { mutableStateMapOf<Int, Int>() }

// 自定义 heading 组件示例
heading1 = { content ->
    // 渲染默认标题样式
    DefaultMarkdownHeader(content, modifier = Modifier.onGloballyPositioned { coords ->
        val y = coords.positionInParent().y.toInt()
        headingPositions[headingIndex] = y
    })
}
```

注意：需要将 `onGloballyPositioned` 获取的位置转换为相对于滚动容器的绝对偏移量。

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

### 跳转行为

1. 用户点击 TOC 列表中的标题项
2. 关闭底部抽屉
3. `scrollState.animateScrollTo(targetY)` 平滑滚动到目标标题位置

### 改动范围

| 文件 | 改动 |
|------|------|
| `ViewerScreen.kt` | 新增 TOC 按钮、Bottom Sheet、标题位置状态管理、跳转逻辑 |
| `MarkdownContent.kt` | 自定义 heading 组件以追踪位置，暴露 headingPositions 参数 |
| 新建 `TocModels.kt` | `TocHeading` 数据类、标题提取工具函数 |

不涉及 ViewModel 层改动——TOC 是纯 UI 层功能，标题提取和位置追踪均在 Composable 内完成。

## 边界情况

- **无标题文件**：隐藏 TOC 按钮
- **纯文本 / PDF**：不显示 TOC 按钮
- **Raw source 模式**：隐藏 TOC 按钮（标题未渲染，无法定位）
- **重复标题文本**：使用 index 而非标题文本作为标识，避免歧义
- **动态位置变化**：字体大小更改后，`onGloballyPositioned` 会自动重新触发更新位置
