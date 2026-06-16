# 文档库（Library）重设计 + 导航重构

> 日期：2026-06-16
> 分支：feature/ios_style
> 状态：待评审

## 1. 背景与问题

用户对 App 整体的**交互逻辑**不满（非纯视觉）。核心症结：App 同时承担"快速看文件"与"管理文档库"两个场景，但两者被 Home 页面割裂，导航与入口混乱。具体到 Library，存在四类问题：

- **A 找不到东西**：文档列表是无序平铺长列表，无分组、排序选择器从未接入 UI（`SortMode` 在 ViewModel 存在但未被调用）。
- **B 功能断链**：标签管理 sheet `TagManagementSheet` 定义了却无任何入口触发（`tagSheetDocument` 永远 null）；清空全部 dialog 定义了但顶栏无触发入口；`toggleFavorite` / `deleteDocument` / `addTagToDocument` 等 ViewModel 方法 UI 全未接入。
- **C 信息密度薄**：列表项仅显示文件名 + 大小 + 相对时间；`DocumentWithTags` 携带的 tags 未渲染；收藏状态未体现。
- **D 操作手感缺失**：无左滑、无长按菜单，操作要么没有、要么藏得深。

此外 ViewModel 能力其实齐全（排序/筛选/收藏/删除/标签 CRUD 全有），缺的几乎全是 UI 层接线。

## 2. 设计目标

- 让 Library 成为 App 首屏，同时承载"浏览管理文档"与"主动打开本地文件"两个场景。
- 把 ViewModel 已有能力全部接通到 UI，消除断链。
- 列表组织清晰，文档一多也能快速定位。
- 操作手感符合 iOS 习惯：左滑 + 长按菜单 + 常驻星标。

## 3. 导航重构

### 3.1 砍掉 Home，Library 升为首屏

- `startDestination` 由 `HOME` 改为 `LIBRARY`（无 `initialUri` 时）。
- **`HOME` 路由本次断开但不删除文件**：从 `NavHost` 移除 `Routes.HOME` 的 `composable`，`HomeScreen.kt` 保留为孤儿文件，待新 Library 验证稳定后单独一步删除（用户纪律红线：删文件需另行确认）。
- 路由收敛为：`LIBRARY`（首屏）/ `VIEWER` / `SETTINGS`。

### 3.2 首屏 Library 顶栏

首屏无返回箭头。顶栏 large title「文档库」，右上角两个动作按钮：

```
[ 文档库 ]                       [＋]  [⚙]
 large title                 打开文件  设置
```

- **「＋」打开文件**：绑定原 Home 的 `filePickerLauncher`（`ActivityResultContracts.OpenDocument` + `takePersistableUriPermission` + `loadFile` + `navigate(VIEWER)`）。逻辑零改动，仅触发位置从 Home 挪到 Library。这是"App 内主动从本地选文件"的唯一入口。
- **「⚙」设置**：`navigate(SETTINGS)`。
- 原 Home 顶栏的 Library/Settings 入口随之移除。

### 3.3 Viewer 起点调整

Viewer 仍由 Library 项点击或「＋」打开文件进入。`onNavigateBack` 逻辑保持：reset 后 `popBackStack`，无法 pop 时回 `LIBRARY`（原回 `HOME`，改为 `LIBRARY`）。

外部 deep link（`initialUri != null`）仍直达 Viewer，不变。

## 4. Library 列表项设计（C 富信息三行）

每个文档项三行，标签独立成行，视觉权重高：

```
[MD图标]  架构设计文档.md                         ★(收藏星标)
          12 KB · 2 小时前
          [● 工作] [● 技术]
```

- 第一行：文件名 + 右侧收藏星标（常驻可点，点 = `toggleFavorite`）。
- 第二行：大小 · 相对时间。
- 第三行：标签预览 pill（`DocumentWithTags.tags` 渲染，每个带颜色点）。无标签时该行不占位。

文件图标用现有 `IosDocumentIcon`（按扩展名着色）。

## 5. 列表组织：时间分组 + 常驻排序/筛选条（结构方案 C + A）

### 5.1 顶部常驻条（不随滚动消失，但 large title 可滚动收起为 inline）

自上而下常驻：

1. **搜索框**：绑定 `setSearchQuery`，右侧清除按钮（query 非空时出现）。从 LibraryScreen 现有搜索升级，保留样式。
2. **筛选 chip 行**：`全部` / `★ 收藏` / 各标签 chip（横向滚动）。标签 chip 来自 `allTags`，带颜色点。
   - 筛选关系明确化：`收藏` 与标签是 AND（当前 ViewModel 已是 AND 语义，保持）。
3. **排序条**：左侧文档计数（`N 个文档`），右侧「按时间 ▾」入口。
   - 点击弹出排序选择（时间 / 名称 / 大小），绑定 `setSortMode`。

### 5.2 时间分组

- **时间排序时**（`SortMode.TIME`，默认）：文档按"今天 / 昨天 / 本周 / 更早"分组，每组一个小标题（section header）+ grouped card。分组为纯 UI 层计算，不改 ViewModel。
- **名称 / 大小排序时**：退化为单一平铺 grouped card（不分时间段），避免分组无意义。
- 分组边界用现有 `IosGroupedCard` + section header 组件。

## 6. 操作手感（组合方案 B）

### 6.1 收藏星标（常驻）

列表项右侧星标直接可点 → `toggleFavorite(document.id)`。填充态 vs 空心态区分收藏与否。

### 6.2 左滑：单键删除

- 列表项左滑仅露出一个红色「删除」按钮。
- 收藏不占用滑动位（已有常驻星标，避免重复）。
- 点击删除 → 二次确认 dialog（防误删）→ `deleteDocument(entity)`。

### 6.3 长按：分组的 Context Menu

长按文档项弹出分组菜单（iOS DropdownMenu / ContextMenu 风格）：

```
        架构设计文档.md            ← 文件名标题
─────────────────────────
  📖  打开阅读
  ↗   分享
─────────────────────────       ← 分区分隔
  ★   取消收藏 / 添加收藏        ← 文本随当前态切换
  🏷   管理标签                   ← 触发 TagManagementSheet（补上断链）
─────────────────────────
  🗑   删除                       ← 红色 danger
```

- 「打开阅读」= `onOpenRecord`。
- 「分享」= 现有分享能力（ShareRepository）。
- 「收藏」文本随 `isFavorited` 切换。
- 「管理标签」= 设置 `tagSheetDocument` 触发已存在的 `TagManagementSheet`（接通断链）。
- 「删除」= 同 6.2。

## 7. 补齐的断链清单（B）

| 能力 | 现状 | 本设计接入点 |
|---|---|---|
| `setSortMode` | ViewModel 有，UI 未调用 | 5.1 排序条「按时间 ▾」 |
| `toggleFavorite` | 未接入 | 6.1 常驻星标 + 6.3 菜单 |
| `deleteDocument` | 未接入 | 6.2 左滑 + 6.3 菜单 |
| `TagManagementSheet` | 定义了无入口 | 6.3 菜单「管理标签」 |
| `deleteAll`（清空全部） | dialog 有，无触发 | 6.3 菜单不放；放入 SETTINGS 或排序条 overflow（见下） |

**清空全部入口**：放在设置页 SETTINGS（危险操作归集到设置，不在 Library 主流暴露），或排序条右侧的 overflow 菜单。倾向放 SETTINGS。

## 8. 空状态

文档为空时列表区显示：「还没有文档」+ 提示从顶栏「＋」打开。**不**做居中大按钮引导（已排除方案 C 的过度设计）。

## 9. 不做的事（YAGNI）

- 不做卡片网格 / 信息流等列表形态切换（保留 grouped list 壳）。
- 不做拖拽排序。
- 不做标签的批量管理页（标签 CRUD 仍走单文档 sheet）。
- 不做 FAB（已排除方案 B）。
- 本次不动 ViewerScreen / SettingsScreen 的内部布局，只接「清空全部」入口与起点回退目标。

## 10. 影响范围

| 文件 | 改动 |
|---|---|
| `ui/AppNavigation.kt` | startDestination 改 LIBRARY；移除 HOME 路由；「打开文件」launcher/逻辑移交 LibraryScreen 触发；Viewer 回退目标改 LIBRARY |
| `ui/screen/LibraryScreen.kt` | 整体重写：顶栏、搜索、筛选、排序条、时间分组、富信息项、左滑、长按菜单、接通 ViewModel |
| `ui/screen/SettingsScreen.kt` | 新增「清空全部文档」入口（触发 `deleteAll`） |
| `ui/component/` | 新增左滑行组件、长按菜单组件、排序选择器；复用 `IosGroupedCard` / `IosDocumentIcon` |
| `ui/screen/HomeScreen.kt` | 本次不动（断开导航，保留文件） |
| ViewModel / 数据层 | 无逻辑改动，仅 UI 接线 |

## 11. 验证标准

- [ ] 启动 App（无外部 intent）默认落 Library，无 Home 中转。
- [ ] Library 顶栏「＋」可弹系统文件选择器，选中文件进入 Viewer 正常渲染。
- [ ] 从微信/文件管理器分享文件仍直达 Viewer（deep link 不回归）。
- [ ] 时间排序时可见「今天/昨天/本周/更早」分组；切名称/大小排序退化为平铺。
- [ ] 排序条可切换三种排序并生效。
- [ ] 搜索、收藏筛选、标签筛选（AND）均生效。
- [ ] 常驻星标点击切换收藏态并持久化。
- [ ] 左滑出红色删除，二次确认后删除生效。
- [ ] 长按出分组菜单，5 类操作全部可达；「管理标签」能打开 sheet 并成功打标签。
- [ ] 设置页可清空全部文档。
- [ ] 编译通过：`ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
