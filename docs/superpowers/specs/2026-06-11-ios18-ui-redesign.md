# iOS 18 精致克制风格 UI 重设计

> 日期：2026-06-11
> 状态：待实现
> 范围：全部 5 个屏幕 + 主题系统 + 组件

## 设计目标

将当前 Material 3 + "Midnight Editorial" 风格改造为 iOS 18 精致克制风格。核心原则：大量留白、轻量分割、柔和圆角、iOS 分组列表、底部悬浮操作栏。

字体使用 System Default，不引入第三方字体。只做静态视觉改造，不改动画。

## 1. 配色系统

### Light Mode

| 角色 | 当前值 | 新值 | 说明 |
|------|--------|------|------|
| Primary | `#2A8FCC` | `#007AFF` | iOS 系统蓝 |
| PrimaryContainer | `#D4E9FF` | `rgba(0,122,255,0.12)` | Primary 12% 透明度 |
| OnPrimary | `#FFFFFF` | `#FFFFFF` | 不变 |
| Surface | `#FAFAFA` | `#F2F2F7` | iOS 系统灰背景 |
| OnSurface | `#1C1B1F` | `#1C1C1E` | 微调 |
| SurfaceContainerLow | `#F5F0F6` | `#FFFFFF` | 卡片白 |
| SurfaceVariant | `#E7E0EC` | `#FFFFFF` | 顶栏/卡片背景 |
| OnSurfaceVariant | `#49454F` | `#8E8E93` | iOS secondary label |
| Outline | `#79747E` | `rgba(0,0,0,0.08)` | iOS 分隔线 |
| OutlineVariant | `#CAC4D0` | `rgba(0,0,0,0.08)` | 同上，0.5px |
| Error | `#D32F2F` | `#FF3B30` | iOS 红 |
| Secondary | `#1A7AB5` | `#5856D6` | iOS 紫（辅助） |
| Tertiary | — | `#34C759` | iOS 绿（成功态） |
| DestructiveBg | — | `rgba(255,59,48,0.1)` | 删除背景 |

### Dark Mode

| 角色 | 当前值 | 新值 | 说明 |
|------|--------|------|------|
| Primary | `#5FB6EF` | `#0A84FF` | iOS 暗色蓝 |
| Surface | `#0E0E0E` | `#000000` | 纯黑 |
| OnSurface | `#E6E1E5` | `#F2F2F7` | |
| SurfaceContainerLow | `#1D1B20` | `#1C1C1E` | 卡片深灰 |
| SurfaceVariant | `#2B2930` | `#1C1C1E` | |
| OnSurfaceVariant | `#CAC4D0` | `#8E8E93` | |
| Outline | `#938F99` | `rgba(255,255,255,0.08)` | |
| Error | `#FF6B6B` | `#FF453A` | |

### iOS 分隔线规范

- 宽度：0.5dp（使用 `Divider` 的 `thickness` 参数）
- 颜色 Light：`Color.Black.copy(alpha = 0.08f)`
- 颜色 Dark：`Color.White.copy(alpha = 0.08f)`
- 列表项内分隔线左边留 44dp offset（iOS 标准）
- 最后一项无分隔线
- 分组之间间距 16dp

## 2. TopBar 组件改造

### 废弃组件

- `GlassTopAppBar`
- `GlassCenterAlignedTopAppBar`

### 新组件

#### `IosLargeTitleAppBar`

用于 Home、Library、Settings 页面。

```
┌─────────────────────────────────┐
│  小号灰色标签 14sp medium         │  ← section label
│  大标题 30sp bold                 │  ← title
│                          ⚙️      │  ← 可选操作图标（1-2个）
├─────────────────────────────────┤  ← 0.5px 分隔线
```

- 背景：白色（Light）/ 纯黑（Dark），不透明
- 无半透明效果
- 小号标签：`onSurfaceVariant` 颜色（`#8E8E93`）
- 大标题：`onSurface` 颜色，字重 Bold
- 右侧图标：24dp，`onSurfaceVariant` 颜色

#### `IosInlineAppBar`

用于 Viewer、History 页面。

```
┌─────────────────────────────────┐
│  ‹  标题 16sp bold         ⋯    │  ← 返回 + 标题 + 右侧操作
├─────────────────────────────────┤  ← 0.5px 分隔线
```

- 背景：白色 / 纯黑
- 返回箭头：Primary 蓝色
- 标题：16sp bold
- 右侧操作按钮：32dp 圆形，`rgba(0,0,0,0.04)` 背景

## 3. 各屏幕布局

### Home 页面

```
IosLargeTitleAppBar("首页", "MD Viewer", actions=[设置图标, 文库图标])
├── 空状态：居中 "MD" logo + "优雅的 Markdown 阅读器" + GradientButton
└── 有数据：iOS 分组列表（最近打开）
    └── 列表项：文件图标(圆角方块) + 文件名 + 时间 + chevron ›
```

- 无悬浮操作栏
- GradientButton 保留，颜色改为 Primary → 稍深蓝渐变，圆角 14dp

### Viewer 页面

```
IosInlineAppBar("README.md", backArrow, rightAction=⋯更多按钮)
├── Markdown 内容区（全屏白色背景）
├── 底部悬浮操作栏（居中磨砂药丸）
│   ├── ☆ 收藏
│   ├── </> 源码切换
│   ├── ☰ 目录
│   └── ↗ 分享
└── 底部信息栏（进度 / 编码 / 格式）
```

**悬浮操作栏规格：**
- 形状：药丸，`RoundedCornerShape(26.dp)`
- 高度：约 52dp（内部按钮 40dp + 上下 padding 6dp）
- 背景 Light：`Color.White.copy(alpha = 0.65f)` + 磨砂模糊
- 背景 Dark：`Color(0xFF1C1C1E).copy(alpha = 0.65f)` + 磨砂模糊（深灰半透明）
- 阴影：`0 2dp 20dp rgba(0,0,0,0.08)`
- 描边 Light：`0.5dp Color.White.copy(alpha = 0.3f)`
- 描边 Dark：`0.5dp Color.White.copy(alpha = 0.15f)`
- 定位：距底部 36dp，水平居中
- 按钮宽度：48dp，间距用 0.5dp 竖线分割
- 每个按钮：图标 + 8sp 文字标签
- 始终可见，不随内容滚动消失

**右上角更多按钮：**
- 32×32dp 圆形，`rgba(0,0,0,0.04)` 背景
- 点击弹出菜单：复制全文、保存为图片、分享文件等低频操作

### Library 页面

```
IosLargeTitleAppBar("文档库", "文库", actions=[设置图标])
├── iOS 搜索栏（圆角10dp，灰色背景）
├── 筛选标签横滑（iOS 胶囊样式）
├── iOS 分组列表（文档列表）
│   └── 列表项：文件图标(32dp圆角方块) + 文件名 + 大小/时间 + chevron ›
├── 底部悬浮操作栏（居中磨砂药丸）
│   ├── 🔍 搜索
│   ├── ⬇️ 排序
│   ├── 🏷️ 标签
│   └── ⋯ 更多
└── 滑动删除（iOS 红色 #FF3B30）
```

### Settings 页面

```
IosLargeTitleAppBar("", "设置", actions=[])
├── 分组："外观"
│   ├── 主题选择（iOS 分组列表样式）
│   │   └── 每行：图标 + 文字 + 右侧蓝色勾（选中态）
│   └── 0.5px 分隔线
├── 分组间距 16dp
└── 分组："排版"
    ├── 字体预览卡片
    ├── 字号滑块
    └── 字体选择（3列紧凑卡片）
```

### History 页面

```
IosInlineAppBar("历史记录", backArrow, actions=[])
├── iOS 分组列表（历史记录）
│   └── 列表项：同 Library 样式
└── 清空按钮（分组卡片底部，iOS destructive style，红色文字 #FF3B30）
```

## 4. iOS 分组列表样式

### 容器

- 背景：白色 / `#1C1C1E`
- 圆角：10dp
- 外边距：水平 16dp，垂直 0dp（组间 16dp）
- 用 `Card` + `RoundedCornerShape(10.dp)` 实现

### 列表项

- Padding：水平 16dp，垂直 11dp
- 分隔线：0.5dp，`rgba(0,0,0,0.08)`
  - 左侧 offset 44dp（通过 `indent` 参数或自定义 `Divider`）
  - 最后一项无分隔线
- 右侧 chevron：`>` 符号，颜色 `#C7C7CC`，18sp

### 文件图标

- 尺寸：32×32dp
- 圆角：7dp
- 背景 + 颜色按文件类型：
  - MD：`rgba(0,122,255,0.1)` 蓝底 + 蓝色描述图标
  - PDF：`rgba(255,59,48,0.1)` 红底 + 红色 PDF 图标
  - 其他：`rgba(142,142,147,0.1)` 灰底 + 灰色图标

### 滑动删除

- 保留现有 `AnchoredDraggable` 逻辑
- 背景色改为 `#FF3B30`（iOS 红）
- 删除宽度 72dp

## 5. 搜索栏

- 圆角：10dp
- 背景 Light：`Color(0x1F767680)`（rgba(118,118,128,0.12)）
- 背景 Dark：`Color(0x3D767680)`（rgba(118,118,128,0.24)）
- 无边框，无 outline
- 内部：搜索图标 + placeholder 文字
- 高度：36dp

## 6. 筛选标签（Chip）

- 选中态：Primary 填充 + 白色文字
- 默认态：`rgba(118,118,128,0.12)` 背景 + `onSurface` 文字
- 圆角：16dp（胶囊形）
- Padding：`6dp 14dp`
- 字号：13sp，medium weight
- 去掉 Material FilterChip 的边框（`border = BorderStroke(0.dp, Color.Transparent)`）

## 7. MarkdownTheme 调整

### 代码块

- 背景 Light/Dark 统一：`#1C1C1E`（深色）
- 圆角：10dp
- Padding：14dp
- 语法高亮色板（Apple 风格）：
  - 关键字：`#FF9F0A`（橙色）
  - 函数名：`#64D2FF`（青色）
  - 字符串：`#30D158`（绿色）
  - 注释：`#8E8E93`（灰色）
  - 数字：`#FF375F`（玫红）

### 引用块

- 左侧：3dp 竖线，Primary 蓝色
- 背景：`rgba(0,122,255,0.06)` 浅蓝
- 圆角：左侧 0dp，右侧 6dp

### 标题

- 保持现有字号层级
- H1-H3 tracking 微调：`(-0.3).sp`
- 字重保持 Bold

## 8. Settings 页面主题选择

- 改为 iOS 分组列表样式
- 每行：图标 + 主题名称 + 右侧蓝色勾（选中时）
- 分隔线 0.5dp，左 offset 44dp
- 去掉当前的卡片 + radio 按钮样式

## 9. 涉及的文件

### 主题系统（必改）
- `ui/theme/Color.kt` — 全部颜色值替换
- `ui/theme/Theme.kt` — 主题构建逻辑
- `ui/theme/Type.kt` — tracking 微调
- `ui/theme/MarkdownTheme.kt` — 代码块/引用块/色板

### 组件（新建 + 改造）
- `ui/component/GlassTopAppBar.kt` → 废弃，新建 `ui/component/IosAppBar.kt`
- `ui/component/GradientButton.kt` — 颜色和圆角微调
- 新建 `ui/component/FloatingActionBar.kt` — 底部悬浮操作栏
- 新建 `ui/component/IosGroupedList.kt` — iOS 分组列表容器 + 列表项
- 新建 `ui/component/IosSearchBar.kt` — iOS 搜索栏

### 屏幕（布局改造）
- `ui/screen/HomeScreen.kt` — IosLargeTitleAppBar + 分组列表
- `ui/screen/ViewerScreen.kt` — IosInlineAppBar + 悬浮操作栏
- `ui/screen/LibraryScreen.kt` — IosLargeTitleAppBar + 搜索栏 + 分组列表 + 悬浮操作栏
- `ui/screen/SettingsScreen.kt` — IosLargeTitleAppBar + 分组列表
- `ui/screen/HistoryScreen.kt` — IosInlineAppBar + 分组列表

## 10. 不改动的部分

- 导航逻辑（AppNavigation.kt）
- ViewModel 层
- Repository / Room 数据库
- 文件处理逻辑
- PDF 渲染（PdfView.kt）
- 动画系统
- Markdown 内容渲染逻辑（MarkdownContent.kt 的组件注册和 TOC 追踪）
