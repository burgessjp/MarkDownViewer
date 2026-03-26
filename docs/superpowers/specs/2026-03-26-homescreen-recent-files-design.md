# HomeScreen 最近打开文件列表

## 概述

在首页添加"最近打开"文件列表，展示最近 3 条历史记录，减少进入历史记录页的路径深度，提升首页引导感。

## 设计决策

| 决策项 | 选择 | 理由 |
|--------|------|------|
| 展示数量 | 最近 3 条 | 保持首页轻量 |
| 展示形式 | 列表式（List） | 与历史页风格一致 |
| Logo 保留 | 保留 MD Logo + 副标题（紧凑型） | 维持品牌识别 |
| 空状态处理 | 隐藏整个"最近打开"区域 | 首次使用体验与现有一致 |
| 滑动删除 | 不支持，仅点击打开 | 简化首页交互 |

## 实现方案：HomeScreen 内嵌最近列表

### 数据流

- 复用现有 `HistoryViewModel.historyRecords`（`StateFlow<List<HistoryEntity>>`）
- `AppNavigation` 中 collect 该 Flow，取 `.take(3)` 传入 `HomeScreen`
- 不需要新的 ViewModel、DAO 查询或 Repository 方法

### HomeScreen 参数变更

新增参数：
- `recentRecords: List<HistoryEntity>` — 最近 3 条记录
- `onOpenRecord: (HistoryEntity) -> Unit` — 点击打开记录

已有参数 `onNavigateToHistory` 复用为"查看全部"入口。

### UI 布局

**有历史记录时：**
- `Column` 从 `Arrangement.Center` 改为 `Arrangement.Top`
- 顶部留 ~60dp 间距
- MD Logo（缩小到 48sp）+ 副标题
- 间距
- "打开文件"按钮
- 24dp 间距
- "最近打开"标题行：左侧标题文字 + 右侧"查看全部" `TextButton`
- 3 条列表项

**无历史记录时：**
- 保持现有布局不变（居中 Logo + 按钮）
- "最近打开"区域完全不渲染

### 组件复用

- `HistoryScreen.kt` 中 `HistoryItem` 从 `private` 改为 `internal`
- `HomeScreen` 直接 import 复用，保证两个页面视觉一致

### 涉及文件

| 文件 | 变更 |
|------|------|
| `HomeScreen.kt` | 新增参数、条件布局、嵌入最近列表 |
| `HistoryScreen.kt` | `HistoryItem` 可见性从 `private` 改为 `internal` |
| `AppNavigation.kt` | collect historyRecords，取前 3 条传入 HomeScreen |

### 不涉及的变更

- 无新文件创建
- 无 ViewModel / DAO / Repository 变更
- 无数据库 migration
