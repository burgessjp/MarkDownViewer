# 查看 Markdown 原文 — 设计文档

## 概述

在 ViewerScreen 中为 Markdown 文件添加"查看原文"功能，允许用户在渲染视图和原始 Markdown 文本之间切换。

## 动机

用户在阅读渲染后的 Markdown 时，有时需要查看原始语法（如检查格式、复制原始链接等）。当前没有入口查看原文。

## 设计

### 改动范围

仅修改 `ViewerScreen.kt`。不涉及 ViewModel、数据层、导航或其他 Screen。

### 状态管理

在 `ViewerScreen` composable 内部声明本地状态：

```kotlin
var showRawSource by remember { mutableStateOf(false) }
```

- 默认 `false`（渲染模式）
- 每次进入 ViewerScreen 自动重置
- 不跨文件、不持久化

### TopAppBar 切换按钮

在现有下拉菜单按钮（三点图标）**左侧**添加一个 `IconButton`：

- 仅在 `MarkdownUiState.Success` 状态下显示
- 渲染模式（`showRawSource = false`）：显示 `Icons.Default.Code` 图标
- 原文模式（`showRawSource = true`）：显示 `Icons.AutoMirrored.Filled.Article` 图标
- 点击切换 `showRawSource` 的值

### 内容区域

在 `MarkdownUiState.Success` 分支中，根据 `showRawSource` 分支渲染：

- `false`：现有的 `MarkdownContent(markdown = state.content)` 渲染，不变
- `true`：
  ```kotlin
  SelectionContainer {
      Box(
          modifier = Modifier
              .fillMaxSize()
              .horizontalScroll(rememberScrollState())
              .verticalScroll(rememberScrollState())
              .padding(16.dp)
      ) {
          Text(
              text = state.content,
              fontFamily = FontFamily.Monospace,
              style = MaterialTheme.typography.bodyMedium,
          )
      }
  }
  ```

### 不受影响的部分

- `PlainText`、`PdfReady`、`Error`、`Idle`、`Loading` 状态 — 无变化
- 下拉菜单功能（复制全部、分享文件等）— 原文模式下同样可用
- MarkdownViewModel、数据层 — 无改动

## 测试策略

- 手动验证：打开 Markdown 文件，点击切换按钮，确认原文/渲染正确切换
- 确认切换按钮仅在 Success 状态下出现
- 确认 PlainText 文件不显示切换按钮
- 确认原文模式下文本可选中复制
- 确认原文模式下长行可水平滚动
