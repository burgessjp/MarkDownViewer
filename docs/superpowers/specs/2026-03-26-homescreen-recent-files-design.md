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
| TopAppBar 历史图标 | 保留 | 无论是否有最近记录，图标始终可见，提供一致的导航入口 |

## 实现方案：HomeScreen 内嵌最近列表

### 数据流

- 复用现有 `HistoryViewModel.historyRecords`（`StateFlow<List<HistoryEntity>>`）
- 在 `Routes.HOME` 的 `composable { }` 块中 collect `historyRecords`（与 `Routes.HISTORY` 中的模式一致），然后对 collected 的 `List` 调用 `.take(3)` 传入 `HomeScreen`
- DAO 的 `getAll()` 已按 `timestamp DESC` 排序，因此 list 前 3 条即为最近打开的文件
- 不需要新的 ViewModel、DAO 查询或 Repository 方法

### HomeScreen 参数变更

新增参数：
- `recentRecords: List<HistoryEntity>` — 最近 3 条记录
- `onOpenRecord: (HistoryEntity) -> Unit` — 点击打开记录

已有参数 `onNavigateToHistory` 复用为"查看全部"入口。

### 打开记录的行为

`onOpenRecord` 回调必须复用 `Routes.HISTORY` 中打开记录的完整逻辑：
- 设置 `openedFromHistory = true`（这是 `AppNavigation` 作用域中的已有共享变量，无需额外 reset 逻辑，现有的 Success/PlainText/PdfReady 分支已负责 reset）
- 调用 `markdownViewModel.loadFile(uri, persisted = true)`
- 导航到 `Routes.VIEWER`，`popUpTo(Routes.HOME) { inclusive = false }`（默认值，显式写出避免歧义）

`popUpTo(Routes.HOME) { inclusive = false }` 会移除 HOME 之上的所有 destination 后再 push VIEWER。从 HOME 调用时 HOME 之上无内容，效果等同于直接 push VIEWER。

这样当文件不可访问时，已有的错误处理（Toast 提示 + 从历史记录中移除 + popBackStack）能正常触发。

### UI 布局

使用两个独立的布局分支，根据 `recentRecords` 是否为空切换：

**有历史记录时：**
- `Column`（非 `LazyColumn`，因为固定 ≤3 项）使用 `Arrangement.Top` + `verticalScroll` modifier 防止小屏溢出
- Spacer ~60dp（在 Scaffold paddingValues 之外额外添加）
- MD Logo（缩小到 48sp）+ 副标题
- 间距
- "打开文件"按钮
- 24dp 间距
- "最近打开"标题行（`Row`）：左侧标题文字 + 右侧"查看全部" `TextButton`
- 3 条列表项，每条用 `HistoryItem` 包裹在 `clickable` modifier 中处理点击
- 列表项之间添加 `HorizontalDivider`，与 HistoryScreen 保持一致

**无历史记录时：**
- 保持现有布局不变（`Arrangement.Center`，居中 Logo + 按钮）
- "最近打开"区域完全不渲染

### 组件复用

- `HistoryScreen.kt` 中 `HistoryItem` 去掉 `private` 修饰符（Kotlin 默认为 `public`）
- `HomeScreen` 在调用处用 `clickable` modifier 包裹 `HistoryItem` 处理点击事件（`HistoryItem` 本身是纯展示组件，无 `onClick` 参数）
- 只复用纯展示的 `HistoryItem`，不复用带滑动删除的 `SwipeableHistoryItem`

### 涉及文件

| 文件 | 变更 |
|------|------|
| `HomeScreen.kt` | 新增参数、两分支条件布局、嵌入最近列表（clickable + HorizontalDivider） |
| `HistoryScreen.kt` | `HistoryItem` 可见性从 `private` 改为 `public`（去掉 `private` 修饰符） |
| `AppNavigation.kt` | 在 `Routes.HOME` composable 块中 collect historyRecords，取前 3 条传入 HomeScreen；onOpenRecord 回调复用打开历史记录逻辑 |

### 不涉及的变更

- 无新文件创建
- 无 ViewModel / DAO / Repository 变更
- 无数据库 migration
