# Markdown 间距与段落层次优化

## 问题

当前 Markdown 渲染存在两个问题：
1. 分割线（ThematicBreak, `---`）上下间距太小，视觉上与相邻内容粘连
2. 段落层次不分明 — Heading 与正文之间、段落与段落之间间距不足，阅读时缺乏节奏感

## 架构约束

项目使用 `MarkwonAdapter` + `RecyclerView` 渲染 Markdown。每个顶层 CommonMark 节点（Heading、Paragraph、ThematicBreak 等）是独立的 RecyclerView item，各自在单独的 `TextView` 中渲染。因此，**节点之间的间距必须通过 `RecyclerView.ItemDecoration` 控制**，而非 Span 级别的字体度量调整。

## 方案

创建自定义 `RecyclerView.ItemDecoration`（`MarkdownSpacingDecoration`），在 `getItemOffsets()` 中根据当前 item 和相邻 item 的 CommonMark 节点类型，动态设置上下 offset。

## 间距规格

| 元素 | 上间距 | 下间距 | 说明 |
|------|--------|--------|------|
| H1/H2 | 24dp | 12dp | 主要章节标题，上方留大间距与前文分隔 |
| H3-H6 | 20dp | 8dp | 次级标题，间距略小于 H1/H2 |
| Paragraph | 4dp | 4dp | 段落间增加呼吸空间 |
| ThematicBreak | 24dp | 24dp | 分割线上下对称大间距 |

特殊规则：
- 第一个 item（position == 0）不添加上间距，避免顶部空白
- 当两个节点的间距重叠时（如 Paragraph 下间距 4dp + Heading 上间距 24dp），取较大值（24dp），不叠加

## 技术实现

### MarkdownSpacingDecoration

创建 `MarkdownSpacingDecoration` 类，继承 `RecyclerView.ItemDecoration`：

构造函数：`MarkdownSpacingDecoration(context: Context, adapter: MarkwonAdapter)`
- 持有 `adapter` 引用，用于在 `getItemOffsets()` 中获取节点信息
- dp 到 px 转换使用 `context.resources.displayMetrics.density`

`getItemOffsets()` 实现：
- 通过 `adapter.getItems()[position]` 获取当前 item 对应的 CommonMark `Node`
- 根据 Node 类型（`Heading`、`Paragraph`、`ThematicBreak`）和 Heading level，查表获取上下间距值
- 对于 Heading，通过 `(node as Heading).level` 区分 H1-H2 和 H3-H6
- 未在间距表中的节点类型（BulletList、OrderedList、HtmlBlock 等）使用 Paragraph 的间距值（4dp/4dp）作为默认值
- 间距折叠策略：**只设置 top offset**，bottom 始终为 0。每个 item 的 top offset = `max(当前节点的 topSpacing, 前一个节点的 bottomSpacing)`。这样天然实现间距折叠，避免叠加

### 注册 ItemDecoration

在 `MarkdownView.kt` 中，创建 adapter 后，将 adapter 传给 `MarkdownSpacingDecoration(ctx, adapter)`，在 RecyclerView factory 中调用 `addItemDecoration()`。

## 文件变动

| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `markdown/MarkdownSpacingDecoration.kt` | 新建 | 自定义 ItemDecoration，根据节点类型设置间距 |
| `ui/component/MarkdownView.kt` | 修改 | 注册 MarkdownSpacingDecoration |

## 不做的事情

- 不修改分割线的颜色/粗细样式
- 不调整 CodeBlock、BlockQuote 的间距（它们已有独立的 Plugin 处理）
- 不修改 `item_markdown_text.xml` 的布局参数
- 不创建 Markwon Plugin（间距通过 ItemDecoration 控制，不需要 Plugin）
