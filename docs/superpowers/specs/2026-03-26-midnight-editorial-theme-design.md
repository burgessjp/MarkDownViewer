# Midnight Editorial 主题重写

## 概述

将 App 视觉风格从当前 Telegram-style 主题全面重写为 "Midnight Editorial" 风格。覆盖亮色 + 暗色两套主题，包含新配色体系、Glassmorphism 特效、渐变按钮、无边框卡片、以及圆角图标风格。

## 设计决策

| 决策项 | 选择 | 理由 |
|--------|------|------|
| 主题范围 | 亮色 + 暗色都重做 | 视觉一致性 |
| 亮色方案 | 对称翻转暗色 | Editorial 风格延伸到全模式 |
| 字体 | 保留现有 Serif | 中文 App，英文字体对中文无覆盖 |
| Glassmorphism | 实现（API 31+ blur，低版本 fallback） | DESIGN.md 核心视觉特征 |
| 渐变按钮 | 实现 | DESIGN.md 核心组件规范 |
| 图标 | Icons.Rounded（material-icons-extended） | 圆润现代，接近 Material Symbols Rounded |
| 实现策略 | 全量一次性重写 | 避免半新半旧的过渡状态 |

## 配色体系

所有 token 必须在 `darkColorScheme()` / `lightColorScheme()` 构造调用中显式传入，包括当前代码已有的和新增的字段。

### 暗色主题 (Dark)

基于 DESIGN.md "Pitch Black" 体系：

| Token | 色值 | 用途 |
|-------|------|------|
| `surface` | `#0E0E0E` | 主背景 |
| `surfaceContainerLow` | `#131313` | 列表项/卡片背景 |
| `surfaceContainer` | `#1A1A1A` | 持久导航 |
| `surfaceContainerHigh` | `#212121` | hover/pressed 状态 |
| `surfaceContainerHighest` | `#262626` | 活跃卡片/模态 |
| `surfaceVariant` | `#262626` | Glassmorphism 基色（60% opacity） |
| `onSurfaceVariant` | `#ADAAAA` | 次要文本/图标 |
| `primary` | `#5FB6EF` | 主强调色（Electric Blue） |
| `primaryContainer` | `#50A9E0` | 渐变终点色 |
| `onPrimary` | `#FFFFFF` | primary 上的文本 |
| `onPrimaryContainer` | `#FFFFFF` | primaryContainer 上的文本 |
| `secondary` | `#49ACFF` | 语法高亮变量色（DESIGN.md 指定） |
| `onSecondary` | `#FFFFFF` | secondary 上的文本 |
| `secondaryContainer` | `#1A3A5C` | secondary 容器 |
| `onSecondaryContainer` | `#C8E6FF` | secondaryContainer 上的文本 |
| `onSurface` | `#E8E6E3` | 主文本（柔白，非纯白） |
| `outline` | `#3A3A3A` | Ghost Border（15% opacity 使用） |
| `outlineVariant` | `#2A2A2A` | 极淡分隔（必须显式传入构造器） |
| `surfaceTint` | `#5FB6EF` | 阴影发光色 |
| `error` | `#FF6B6B` | 错误状态 |
| `onError` | `#FFFFFF` | 错误文本 |
| `errorContainer` | `#3D1212` | 错误容器 |
| `onErrorContainer` | `#FFB4AB` | 错误容器文本 |
| `background` | `#0E0E0E` | 同 surface |
| `onBackground` | `#E8E6E3` | 同 onSurface |

### 亮色主题 (Light) — 对称翻转

| Token | 色值 | 用途 |
|-------|------|------|
| `surface` | `#FAFAFA` | 主背景 |
| `surfaceContainerLow` | `#F5F5F5` | 列表项/卡片背景 |
| `surfaceContainer` | `#EFEFEF` | 持久导航 |
| `surfaceContainerHigh` | `#E8E8E8` | hover/pressed |
| `surfaceContainerHighest` | `#E0E0E0` | 活跃卡片/模态 |
| `surfaceVariant` | `#E8E8E8` | Glassmorphism 基色（与 outlineVariant 区分） |
| `onSurfaceVariant` | `#6B6B6B` | 次要文本/图标 |
| `primary` | `#2A8FCC` | 主强调色（比暗色稍深保持对比度） |
| `primaryContainer` | `#2483BC` | 渐变终点 |
| `onPrimary` | `#FFFFFF` | primary 上的文本 |
| `onPrimaryContainer` | `#FFFFFF` | primaryContainer 上的文本 |
| `secondary` | `#1A7AB5` | 语法高亮变量色 |
| `onSecondary` | `#FFFFFF` | secondary 上的文本 |
| `secondaryContainer` | `#D0EAFF` | secondary 容器 |
| `onSecondaryContainer` | `#0E1D2A` | secondaryContainer 上的文本 |
| `onSurface` | `#1A1A1A` | 主文本 |
| `outline` | `#D0D0D0` | Ghost Border |
| `outlineVariant` | `#E0E0E0` | 极淡分隔 |
| `surfaceTint` | `#2A8FCC` | 阴影发光 |
| `error` | `#D32F2F` | 错误状态 |
| `onError` | `#FFFFFF` | 错误文本 |
| `errorContainer` | `#FFDAD6` | 错误容器 |
| `onErrorContainer` | `#410002` | 错误容器文本 |
| `background` | `#FAFAFA` | 同 surface |
| `onBackground` | `#1A1A1A` | 同 onSurface |

## 组件特效

### Glassmorphism TopAppBar

- 新建 `ui/component/GlassEffect.kt`
- **实现方式**：不使用 `Modifier.graphicsLayer { renderEffect }` （这只模糊自身内容，不是 backdrop blur）。正确方案：
  - TopAppBar 设置 `containerColor = Color.Transparent`
  - 在 `Scaffold` 外层用 `Box` 将内容区和 TopAppBar 叠放在同一层级
  - TopAppBar 的背景使用一个 `Box`，API 31+ 对该 Box 应用 `graphicsLayer { renderEffect = createBlurEffect(20f, 20f, ...) }` + `surfaceVariant.copy(alpha = 0.6f)` 叠加色
  - API < 31 fallback：纯色 `surfaceVariant.copy(alpha = 0.9f)`
- 提供 `GlassTopAppBar` composable 封装上述逻辑
- 所有 Screen 的 TopAppBar 统一换用 `GlassTopAppBar`

### 渐变按钮 (GradientButton)

- 新建 `ui/component/GradientButton.kt`
- 渐变方向 135°：`Brush.linearGradient(colors = listOf(primary, primaryContainer), start = Offset(0f, Float.POSITIVE_INFINITY), end = Offset(Float.POSITIVE_INFINITY, 0f))` （左下 → 右上）
- 圆角：`12.dp`
- 文字：`titleSmall` 风格，白色
- 替换 HomeScreen 中的 "打开文件" Button

### 无边框卡片 (No-Line Rule)

**HistoryScreen 列表：**
- `SwipeableHistoryItem` 中去掉 `HorizontalDivider`（line 179）
- 在 `LazyColumn` 的 `items` 中，每个 item 外层加 `Modifier.padding(horizontal = 12.dp, vertical = 3.dp)` 间距
- item 背景 `surfaceContainerLow` + `RoundedCornerShape(8.dp)` + `clip`
- `SwipeableHistoryItem` 的 `Column` 不再需要 divider，间距通过 LazyColumn item 间的 padding 产生

**HomeScreen 最近文件列表：**
- 去掉 `forEachIndexed` 中的 `HorizontalDivider`
- 每个 item 的 `Box` 添加 `Modifier.padding(horizontal = 12.dp, vertical = 3.dp).clip(RoundedCornerShape(8.dp)).background(surfaceContainerLow)`
- `clickable` modifier 放在 `clip` 之后，使 ripple 受圆角裁剪

### Ambient Shadow

- 浮动元素（AlertDialog 等）使用 `surfaceTint` 色值、32dp blur、8% opacity 的蓝色微光阴影

## Markdown 渲染主题

- **代码块背景**：暗色 `#000000`（"well" 效果），亮色 `#F0F0F0`
- **引用块强调色**：更新 `BlockQuoteColorLight` 为 `#2A8FCC`，`BlockQuoteColorDark` 为 `#5FB6EF`。这两个常量目前已定义但未被引用（dead code），本次不新增引用 —— 仅更新值，供未来实现 block quote 自定义组件时使用
- **文本颜色**：跟随新 `onSurface`（通过 `MaterialTheme.colorScheme.onBackground` 自动获取）
- **代码块圆角**：保持 12dp
- **H1 上方间距**：`block` padding 从 4dp 增加到 16dp，营造 editorial "asymmetrical spacing" 感

## 图标风格

- 引入 `androidx.compose.material:material-icons-extended` 依赖
- 所有图标从 `Icons.Default` / `Icons.Filled` 换为 `Icons.Rounded`
- 图标默认色：`onSurfaceVariant`；激活/主要操作用 `primary`
- 具体替换：
  - `Icons.Default.DateRange` → `Icons.Rounded.Schedule`（时钟图标，表示历史/最近）
  - `Icons.Default.Settings` → `Icons.Rounded.Settings`
  - `Icons.Default.Delete` → `Icons.Rounded.DeleteOutline`
  - `Icons.AutoMirrored.Filled.ArrowBack` → `Icons.AutoMirrored.Rounded.ArrowBack`
- 注意：Extended 库中具体图标名需在实现时验证存在性，如 `Icons.Rounded.Schedule` 不存在则 fallback 为 `Icons.Rounded.AccessTime`

## 涉及文件

| 文件 | 变更类型 | 变更内容 |
|------|----------|----------|
| `build.gradle.kts` (app) | 修改 | 新增 material-icons-extended 依赖 |
| `ui/theme/Color.kt` | 重写 | DarkColorScheme + LightColorScheme 全部配色，包括 secondary、outlineVariant、errorContainer 等所有 token |
| `ui/theme/Theme.kt` | 微调 | 如有需要适配新 scheme |
| `ui/theme/MarkdownTheme.kt` | 修改 | 代码块背景、BlockQuoteColor 值、H1 间距 |
| `ui/component/GlassEffect.kt` | **新建** | GlassTopAppBar composable（blur + fallback） |
| `ui/component/GradientButton.kt` | **新建** | 渐变按钮组件 |
| `ui/screen/HomeScreen.kt` | 修改 | GradientButton 替换 Button，GlassTopAppBar，图标替换，列表无边框 |
| `ui/screen/ViewerScreen.kt` | 修改 | GlassTopAppBar，图标替换 |
| `ui/screen/HistoryScreen.kt` | 修改 | 去 HorizontalDivider，卡片间距+背景+圆角分隔，GlassTopAppBar，图标替换 |
| `ui/screen/SettingsScreen.kt` | 修改 | GlassTopAppBar，图标替换 |

## 不涉及的变更

- 字体不变（保留 Serif）
- ViewModel / Repository / DAO 层无变化
- Navigation 无变化
- 数据库无 migration
