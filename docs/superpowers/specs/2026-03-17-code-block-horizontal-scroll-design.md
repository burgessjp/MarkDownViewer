# 代码块水平滚动设计文档

## 目标

Markdown 预览中的代码块不换行，超出宽度时支持水平滚动。行号固定在左侧不随代码滚动。同时集成复制按钮功能。

## 方案

使用 Markwon 官方 `markwon-recycler` 模块，将 Markdown 内容按块拆分到 `RecyclerView` 的不同 item 中。代码块使用自定义 ViewHolder 实现独立的水平滚动布局。

### 选择理由

- `markwon-recycler` 是 Markwon 官方为此类需求提供的模块，API 成熟稳定
- 代码块用自定义 ViewHolder 可以干净地实现固定行号 + 水平滚动 + 复制按钮
- 长文档可获得 RecyclerView 回收机制带来的性能提升

## 架构设计

### 代码块 ViewHolder 布局

```
FrameLayout (代码块容器，GradientDrawable 圆角背景 + 边框)
├── LinearLayout (horizontal)
│   ├── TextView (行号，固定宽度，不可滚动)
│   └── HorizontalScrollView
│       └── TextView (代码内容，不换行)
└── ImageView (复制按钮，右上角悬浮)
```

- 行号 `TextView`：monospace 字体，右对齐，背景略深于代码区，与代码区有分隔线
- 代码 `TextView`：monospace 字体，`scrollHorizontally = true`，不自动换行
- 复制按钮：半透明悬浮在右上角，点击复制纯代码内容（不含行号和语言标识）

### 语法高亮

`markwon-recycler` 的自定义 Entry 接收的是 CommonMark `Node`（原始 AST），而非 Markwon 已渲染的 `Spanned` 文本。因此 `SyntaxHighlightPlugin` 对自定义 Entry 不会自动生效。

解决方案：在 `CodeBlockEntry` 中手动调用 Prism4j 进行语法高亮：
- `CodeBlockEntry` 持有 `Prism4j` 实例和 `Prism4jTheme` 引用（通过构造函数传入）
- 从 `FencedCodeBlock.info` 获取语言名称，调用 `prism4j.grammar(language)` 获取语法规则
- 用 `Prism4jTheme.apply()` 将高亮 span 应用到代码 `TextView` 的 `SpannableStringBuilder`
- `IndentedCodeBlock` 无语言信息，直接用纯文本 monospace 渲染（不高亮）

### CodeBlockPlugin 改造

当前职责：
1. `beforeRender` — 注入行号到代码文本
2. `configureTheme` — 设置代码字体、字号
3. `configureSpansFactory` — 用 `LineBackgroundSpan` 画背景

改造后：
- **删除** `beforeRender` 中的行号注入 — 行号改由 ViewHolder 中独立的 TextView 生成
- **删除** `CodeBlockWithLineNumbersSpan` — 背景/圆角/边框改由 ViewHolder 容器的 `GradientDrawable` 实现
- **保留** `configureTheme` — 代码字体和字号配置仍需要
- **新增** `CodeBlockEntry` 类 — 实现 `MarkwonAdapter.Entry`，创建和绑定 `CodeBlockViewHolder`

`CodeBlockEntry` 负责：
- 从 CommonMark 节点提取原始代码文本和语言信息
- 拆分为行号和代码内容
- 绑定到固定行号 + 水平滚动代码的布局
- 复制按钮只复制纯代码（不含行号）

### MarkdownView 改造

从单一 `TextView` 改为 `RecyclerView` + `MarkwonAdapter`：
- `MarkwonAdapter` 配置：默认 entry 用 `SimpleEntry`（普通文本），`FencedCodeBlock` 和 `IndentedCodeBlock` 用 `CodeBlockEntry`
- `SimpleEntry` 使用自定义布局，保持现有样式：Serif 字体、正确的文字颜色、链接颜色、padding
- `onViewCreated` 回调传出 `RecyclerView` 引用
- 外层 Compose 的 `verticalScroll` 移除（RecyclerView 自带滚动）
- `RecyclerView` 设置 `nestedScrollingEnabled = true` 确保与 Compose 手势系统协调
- 主题变更（暗色/亮色切换）触发重建 `MarkwonAdapter` 并重新设置到 `RecyclerView`（与现有 `remember(isDark)` 模式一致）
- 字号变更通过 `adapter.notifyDataSetChanged()` 刷新所有 item

### 已知限制

- **文本跨 item 选择**：RecyclerView 中文本选择无法跨越不同 item（如从普通文本选到代码块）。这是 RecyclerView 的固有限制。每个 item 内部仍可正常选择文本。复制按钮弥补了代码块的复制需求。

### 截图兼容方案

`RecyclerView` 默认只渲染可见 item，直接截图会丢失屏幕外内容。

解决方案：在 `ShareRepository.captureBitmap` 中，当传入 View 为 `RecyclerView` 时：
1. 用完整内容高度重新 `measure()` + `layout()`，强制所有 item 实例化
2. 遍历所有代码块 ViewHolder，将内部 `HorizontalScrollView` 也扩展到完整内容宽度，确保水平滚动区域不被裁剪
3. 绘制到 Canvas
4. 恢复：对 RecyclerView 调用 `requestLayout()` 触发重新布局回到正常显示状态

注意：由于强制全量布局后 RecyclerView 内部状态可能不一致，恢复时需要通过 `adapter.notifyDataSetChanged()` + `scrollToPosition()` 恢复到截图前的滚动位置。

接口不变（`captureBitmap` 接收 `View` 类型），不需要修改 ViewModel 或 ViewerScreen 的调用方式。

## 依赖变更

新增 `markwon-recycler`：`io.noties.markwon:recycler:4.6.2`

## 文件变更清单

| 文件 | 变更类型 | 说明 |
|------|---------|------|
| `gradle/libs.versions.toml` | 修改 | 新增 markwon-recycler 库定义 |
| `app/build.gradle.kts` | 修改 | 新增 markwon-recycler dependency |
| `CodeBlockPlugin.kt` | 重写 | 删除行号注入和 LineBackgroundSpan，新增 CodeBlockEntry/CodeBlockViewHolder；删除 `createCopyOverlay()` 函数（功能移入 ViewHolder） |
| `MarkdownView.kt` | 重写 | 从 TextView 改为 RecyclerView + MarkwonAdapter |
| `ViewerScreen.kt` | 修改 | 去掉外层 verticalScroll |
| `ShareRepository.kt` | 修改 | captureBitmap 增加 RecyclerView 完整布局截图逻辑 |
| `MarkwonProvider.kt` | 无变更 | plugin 注册方式不变 |

## 主题适配

代码块容器颜色沿用现有配色：
- 暗色主题：背景 `#1E1E2E`，边框 `#313244`
- 亮色主题：背景 `#F5F5F5`，边框 `#E0E0E0`
- 行号区域背景略深：暗色 `#181825`，亮色 `#EBEBEB`
- 行号文字颜色：暗色 `#6C7086`，亮色 `#999999`
