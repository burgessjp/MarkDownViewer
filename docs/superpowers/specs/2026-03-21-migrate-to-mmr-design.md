# 迁移到 multiplatform-markdown-renderer (MMR)

## 背景

当前 Markdown 渲染使用 Markwon 4.6.2 + Prism4j 2.0.0，通过 `AndroidView` 将 `RecyclerView` + `MarkwonAdapter` 桥接到 Jetpack Compose。存在以下问题：

1. **排版精细度不足** — 整体视觉效果与 Typora/GitHub 等有差距
2. **维护成本高** — Markwon 已停止维护（最后更新 2023-02），自定义插件代码量大且复杂
3. **Compose 集成割裂** — `AndroidView` 桥接 `TextView`/`RecyclerView` 导致主题切换、交互等有割裂感
4. **构建开销** — 需要 `kapt` 注解处理器生成 Prism4j 语法定义

## 方案

完全替换 Markwon 为 [multiplatform-markdown-renderer](https://github.com/mikepenz/multiplatform-markdown-renderer)（以下简称 MMR），使用 Compose 原生渲染。

### 为什么选 MMR

- **纯 Compose 原生** — 无需 `AndroidView` 桥接
- **活跃维护** — 2026 年 3 月仍有活跃开发
- **内置功能丰富** — 代码块 Copy 按钮 + 语言标签 + 水平滚动开箱即用
- **组件可完全替换** — 每个 Markdown 元素都能用自定义 Composable 替换
- **Material 3 原生支持** — 主题集成自然
- **异步解析 + LazyColumn** — 大文件性能好
- **无需 kapt** — 语法高亮使用 Highlights 库，纯 Kotlin

### 已知限制

- **不支持 HTML 标签** — 用户确认 Markdown 文件基本不含 HTML，可接受
- **不支持代码块行号** — 需自定义组件实现
- **0.x 版本** — API 可能变化，但核心 API 已趋于稳定

## 依赖变更

### 移除

```toml
# libs.versions.toml
markwon = "4.6.2"        # 删除
prism4j = "2.0.0"        # 删除

markwon-core             # 删除
markwon-tables           # 删除
markwon-strikethrough    # 删除
markwon-html             # 删除
markwon-syntax-highlight # 删除
markwon-image            # 删除
markwon-recycler         # 删除
prism4j                  # 删除
prism4j-bundler          # 删除
```

### 新增

```toml
# libs.versions.toml
[versions]
mmr = "0.39.2"

[libraries]
mmr-m3 = { group = "com.mikepenz", name = "multiplatform-markdown-renderer-m3", version.ref = "mmr" }
mmr-code = { group = "com.mikepenz", name = "multiplatform-markdown-renderer-code", version.ref = "mmr" }
```

### 构建配置

- 移除 `com.android.legacy-kapt` 插件
- 移除 `kapt` 依赖配置
- `configurations.all { exclude("annotations-java5") }` — 验证是否仅因 Markwon 引入，确认安全后再移除
- 检查 ProGuard/R8 规则 — MMR 及其传递依赖（commonmark-java、Highlights）可能需要 keep 规则，避免 release 构建崩溃

## 删除的文件

| 文件 | 说明 |
|------|------|
| `markdown/MarkwonProvider.kt` | Markwon 实例工厂 |
| `markdown/CodeBlockPlugin.kt` | 代码块插件 + CodeBlockEntry |
| `markdown/BlockQuotePlugin.kt` | 引用块插件 |
| `markdown/CustomTablePlugin.kt` | 表格插件（空壳） |
| `markdown/MarkdownSpacingDecoration.kt` | RecyclerView 间距 |
| `markdown/PrismLanguages.java` | Prism4j 注解定义 |
| `ui/component/MarkdownView.kt` | AndroidView 桥接层 |
| `res/layout/item_code_block.xml` | 代码块 XML 布局 |
| `res/layout/item_markdown_text.xml` | 文本 XML 布局 |

## 新增/修改的文件

### 1. `ui/component/MarkdownContent.kt`（新建）

核心渲染组件，替代原有的 `MarkdownView.kt`。

```kotlin
@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme() // 或从 ThemeViewModel 获取

    Markdown(
        content = markdown,
        modifier = modifier,
        colors = markdownColor(/* 自定义颜色 */),
        typography = markdownTypography(/* 自定义排版 */),
        padding = markdownPadding(/* 自定义间距 */),
        components = markdownComponents(
            codeFence = { CustomCodeFence(it) },
            codeBlock = { CustomCodeBlock(it) },
        ),
    )
}
```

注意：MMR 使用独立工厂函数 `markdownColor()`（单数）、`markdownTypography()`、`markdownPadding()`，不存在 `MarkdownDefaults` 对象。还有 `markdownDimens()` 参数用于控制元素尺寸（与 padding 不同）。

### 2. `ui/component/CustomCodeFence.kt`（新建）

自定义代码块组件，在 MMR 默认基础上增加行号支持。

功能：
- 语法高亮（使用 MMR 的 Highlights 模块）
- 语言标签 + Copy 按钮（MMR 内置）
- 水平滚动（MMR 内置）
- 行号显示（自定义实现）
- 深色/浅色主题适配
- 圆角背景 + 边框（延续现有风格）

### 3. `ui/theme/MarkdownTheme.kt`（新建）

集中管理 Markdown 渲染的 Colors、Typography、Padding 配置。

```kotlin
// 颜色配置
fun appMarkdownColor(isDark: Boolean) = markdownColor(
    codeBackground = if (isDark) Color(0xFF1E1E1E) else Color(0xFFF5F5F5),
    // ... 其他颜色
)

// 排版配置 — 对齐现有 Serif 字体族 + 间距规格
// 需支持动态 fontSize（来自 ThemeViewModel.fontSize），参数化 baseFontSize
fun appMarkdownTypography(baseFontSize: TextUnit = 16.sp) = markdownTypography(
    h1 = TextStyle(fontFamily = SerifFontFamily, fontSize = baseFontSize * 1.75, fontWeight = FontWeight.Bold),
    // H1-H6 递减尺寸
    paragraph = TextStyle(fontFamily = SerifFontFamily, fontSize = baseFontSize, lineHeight = baseFontSize * 1.5),
    // ...
)

// 间距配置
fun appMarkdownPadding() = markdownPadding(
    block = 8.dp,        // 段落间距
    list = 8.dp,         // 列表间距
    // ...
)
```

### 4. `ui/screen/ViewerScreen.kt`（修改）

将 `MarkdownView(markdown = state.content)` 替换为 `MarkdownContent(markdown = state.content)`。

移除对 `MarkdownView` 相关参数（textColor、linkColor、fontSize 等）的传递，这些由 `MarkdownTheme.kt` 中的 CompositionLocal 统一管理。

**重要：保存为图片/分享为图片功能需要适配。** 当前实现依赖 `View` 引用（`markdownView` 状态变量）和 `ShareRepository.captureBitmap()` 的 `RecyclerView` 特定逻辑。迁移后没有 `View` 引用，需要改为 Compose 的截图方式（如 `GraphicsLayer.toImageBitmap()` 或 `Modifier.drawToBitmap()`）。

**PlainText 路径不受影响** — `MarkdownUiState.PlainText` 状态的 `AndroidView`/`TextView` 渲染路径保持不变。

### 5. `data/ShareRepository.kt`（修改）

`captureBitmap()` 方法需要适配：从接收 `View` 参数改为接收 `ImageBitmap` 或使用 Compose 的 `GraphicsLayer` API 进行截图。

### 6. `viewmodel/MarkdownViewModel.kt`（修改）

`saveAsImage()` 和 `shareAsImage()` 的方法签名需要调整，不再接收 `View` 参数。

## 排版规格

延续现有间距设计（来自 `MarkdownSpacingDecoration`），通过 `MarkdownPadding` 和自定义组件的 `Modifier.padding()` 实现：

| 元素 | 上间距 | 下间距 |
|------|--------|--------|
| H1/H2 | 24dp | 12dp |
| H3-H6 | 20dp | 8dp |
| Paragraph | 4dp | 4dp |
| ThematicBreak | 24dp | 24dp |
| CodeBlock | 8dp | 8dp |
| BlockQuote | 4dp | 4dp |

字体：
- 正文：Serif 字体族，16sp，行高 1.5
- 代码：Monospace，14sp
- H1: 28sp Bold → H6: 16sp SemiBold，递减

颜色（沿用 Telegram 风格）：
- 主色：`#2AABEE`
- 引用块侧边栏：`#2AABEE`（浅色）/ `#6EC6F5`（深色）
- 代码块背景：`#F5F5F5`（浅色）/ `#1E1E1E`（深色）

## 代码块行号实现

MMR 不内置行号，需自定义 `codeFence` 组件：

```
┌─────────────────────────────────┐
│ kotlin                    📋    │  ← 语言标签 + Copy 按钮（MMR 内置 header）
├────┬────────────────────────────┤
│  1 │ fun main() {              │  ← 行号区（固定宽度） + 代码区（水平滚动）
│  2 │     println("Hello")      │
│  3 │ }                         │
└────┴────────────────────────────┘
```

实现方式：
- 替换 MMR 默认的 `codeFence` 组件
- `Row` 布局：左侧行号列（固定宽度 `Text`）+ 右侧代码内容（`horizontalScroll`）
- 行号根据代码行数动态计算宽度
- 保留 MMR 的语法高亮和 header（语言标签 + Copy）

## 迁移步骤

1. 更新 `libs.versions.toml` — 替换依赖声明
2. 更新 `build.gradle.kts` — 移除 kapt 插件，替换依赖引用，检查 ProGuard 规则
3. 创建 `ui/theme/MarkdownTheme.kt` — 定义排版/颜色/间距
4. 创建 `ui/component/MarkdownContent.kt` — 核心渲染组件
5. 创建 `ui/component/CustomCodeFence.kt` — 自定义代码块（行号 + 样式）
6. 修改 `ViewerScreen.kt` — 替换渲染调用
7. 适配保存/分享为图片 — 修改 `ShareRepository.kt` 和 `MarkdownViewModel.kt`
8. 删除旧文件 — Markwon 相关所有文件
9. 验证 — 使用多种 Markdown 文件测试渲染效果，包括 release 构建

## 风险

- **MMR 0.x 版本稳定性** — 关注后续版本升级是否有 breaking changes
- **渲染细节差异** — 某些边缘 Markdown 语法的渲染可能与 Markwon 不同，需充分测试
- **文本选择** — 当前方案有文本选择支持，需确认 MMR 的 Compose Text 是否支持同等功能
- **ProGuard/R8** — release 构建需验证 MMR 及传递依赖的混淆规则
- **保存/分享为图片** — Compose 截图方案的效果和性能需验证
- **动态字号** — 用户可调节字号（ThemeViewModel.fontSize），需确保 Typography 能响应变化
- **图片渲染** — 如果 Markdown 文件包含图片引用，可能需要添加 MMR 的 coil3 扩展模块
