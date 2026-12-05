# 设计系统

UI 重设计（2026-12 方案 B，参考 FlClash 默认形态：`Material You 种子色板 + Apple 风格悬浮胶囊、明度分层与弹簧动效 + 浮层轻量毛玻璃`）后的一致性真源。**取值的唯一真源是代码**：`ui/theme/Color.kt`（色）、`ui/theme/Type.kt`（字）、`ui/theme/SurfaceChrome.kt`（浮层材质与弹簧动效）；改 token 先改代码，再同步本档。

## 三层 token 架构

```
Primitive（原色，Color.kt private val）      冷白 / 石墨 / OLED 纯黑 + 5 组低彩度种子强调色
        ↓
Semantic（语义角色，M3 colorScheme）          background / surfaceContainerLow / primary …
        ↓
Component（组件 token，SurfaceChrome / ReadingSettings）
                                              FloatingGlassSurface / SlidingPillSegmentedRow / 弹簧反馈
```

规则：**组件层永远引用 Semantic 层**（`MaterialTheme.colorScheme.*` 或 `ui/theme/` 扩展），不得引用 Primitive 层，不得写裸 hex（`Color(0x…)`）。

## Layer 1 · Primitive（中性纸阶 + 种子强调色）

### 中性表面（表面近灰、彩度封顶，正文零染污）

| 变量族 | 浅色「冷白」 | 深色「石墨」 | 纯黑「OLED」 | 用途 |
|---|---|---|---|---|
| Background | `#F5F6F8` | `#111215` | `#000000` | 全局底色与正文背景 |
| SurfaceLowest | `#FFFFFF` | `#1A1C21` | `#101114` | 分组卡片、继续阅读卡、圆钮底 |
| SurfaceLow | `#F0F2F5` | `#1E2027` | `#15171C` | 次级容器、预览底 |
| Container / High / Highest | `#ECEEF2` `#E4E7EC` `#DCE0E7` | `#22252C` `#2B2F38` `#343944` | `#181A1F` `#22252C` `#2B2F38` | 胶囊槽底、代码块、按压态 |
| Ink / InkSecondary | `#16181D` / `#6F7582` | `#F2F3F7` / `#858C9B` | `#F4F5F8` / `#7E8492` | 主/次文字与图标 |
| Hairline | `#E5E7EC` | `#262932` | `#1E2028` | 块内轻分隔线、浮层外描边 |
| Error / Gold | `#C83E37` / `#C28A24` | `#F0625D` / `#DDA94B` | `#F26B66` / `#E0AE52` | 破坏性动作 / 收藏星 |

### 种子强调色（AccentSeed，可选 + Android 12+ 动态取色）

| 预设 | 浅色 `primary` | 深色/OLED `primary` | 说明 |
|---|---|---|---|
| `BLUE`（默认） | `#0057C9` | `#6DA3FF` | 冷蓝，与桌面图标同源 |
| `GREEN` | `#0D7A5F` | `#4DD0AE` | 松绿 |
| `AMBER` | `#B35C00` | `#F5A742` | 暖琥珀 |
| `VIOLET` | `#6347D6` | `#A993FF` | 紫罗兰 |
| `MONO` | `#18181B` | `#F4F4F5` | 极简黑白 |
| `DYNAMIC` | 系统动态主色（API 31+，仅取主强调色，中性表面仍保持低彩度纸阶） | 同左 | 防止动态取色染花正文纸面 |

## Layer 2 · 材质与动效规范（SurfaceChrome.kt）

1. **平面内容层 vs 悬浮交互层**：
   - 内容卡片（继续阅读、分组文档列表、设置分组块）：`22dp` 圆角、`surfaceContainerLowest` 底、无描边、靠明度差与极轻阴影分层。
   - 悬浮交互层（文档库底部搜索胶囊、查看器底部悬浮胶囊工具栏、底部弹层）：`CircleShape` 或 `28dp` 圆角、`FloatingGlassSurface`（开启毛玻璃且 API 31+ 时用轻半透明底 + 0.75dp 高光边 + 弥散阴影；关闭或低版本自动降级为高不透明度浮层底 + hairline 描边，正文滚动零额外开销）。
2. **弹簧物理动效**：
   - 统一采用临界阻尼 / 轻弹性 Spring（`AppMotion.SpringStandard` / `AppMotion.SpringBouncy`）。
   - `PillSegmentedRow` 使用**真实滑动的胶囊指示块**（按选中项实际宽度与偏移平滑滑移）。
   - `pressScale()` Modifier 为卡片、胶囊按钮提供 `0.97f` 按压缩放反馈。
   - `AppNavigation` 采用横向平滑滑动 + 视差缩放转场。

## Layer 3 · 字阶（Type.kt）

M3 标准 spec 值，`appTypography(fontFamily)` 随全局字体设置。专用样式：

| 样式 | 定义 | 用途 |
|---|---|---|
| `brandTitle()` | titleMedium(16sp) + Serif + SemiBold | 次级顶栏与 Sheet 标题 |
| `largeScreenTitle()` | headlineMedium(28sp) + Bold + letterSpacing(-0.5sp) | 文档库大标题（随滚动收起） |
| 列表行标题 | bodyLarge(15–16sp) Medium | 文档行、书签行标题 |
| 次级文字 | bodySmall / onSurfaceVariant | 相对时间、大小、路径、版本号 |

正文排版（阅读面）在 `MarkdownTheme.kt`，独立字阶。

## 页面与组件规格

### 文档库 LibraryScreen
- **顶栏**：大标题「文档」随列表滚动连续插值收起为紧凑标题；右上角为唯一圆形设置齿轮按钮，直达设置页。
- **继续阅读卡**：独立 `22dp` 圆角状态卡（搜索态隐藏），展示书签标识、文件名、百分比与细进度条。
- **筛选与文件夹分层**：顶部左侧 `PillSegmentedRow`（「全部 / 收藏」滑动胶囊）+ 右侧当前排序轻胶囊（点击弹出排序底单）；下方独立横滑文件夹芯片行（`FolderChip` + 挂载按钮）。
- **文档列表**：按时间分组装入 `22dp` 圆角分组卡片，组内用 `16dp` 缩进 hairline 分隔；每条支持左滑直接删除并弹出底部 Snackbar 无损撤销；搜索态在文件名下方显示 FTS 命中摘要高亮。
- **底部悬浮双胶囊 Dock**：贴近拇指区，左侧为悬浮搜索胶囊（聚焦时主色描边点亮、阴影抬升，右侧 `+` 按钮弹簧收起让出完整宽度），右侧为 `54dp` 圆形主操作按钮（打开文件）；列表底部留足安全间距避免遮挡。

### 查看器 ViewerScreen
- **顶栏与进度线**：轻量渐变顶栏（圆形返回钮 + 文件名）+ 2dp 细阅读进度线；向下滚动正文进入沉浸态，顶栏与底部悬浮胶囊同步弹性收起，轻点屏幕呼出。
- **底部悬浮胶囊工具栏（取代通栏 BottomAppBar）**：居中悬浮胶囊，包含「目录 / 搜索 / 收藏 / Aa / 更多」五个核心入口。
- **原地形变搜索（Morph）**：点击搜索图标，底部悬浮胶囊平滑展开为全宽悬浮搜索框 + 匹配计数 + 上下跳转 + 关闭按钮，无需伸手去屏幕顶端操作。
- **半透视 Aa 面板 & TOC / 更多底单**：`Aa` 面板采用轻遮罩 + `28dp` 大圆角底单，调整字号滑杆（带触觉反馈）与滑动胶囊字体时，上方正文实时可见变化。

### 设置 SettingsScreen
- 分组卡片采用 `22dp` 圆角、`surfaceContainerLowest` 底、无边框。
- **外观块**：主题模式（系统 / 浅色 / 深色）滑动胶囊 + 主题色圆点选择（含动态取色与 5 组种子色）+ 纯黑深色模式（OLED）开关。
- **排版块**：实时排版预览卡 + 字号滑杆 + 字体滑动胶囊。
- **渲染与数据块**：渲染方式（自动 / 原生 / HTML）滑动胶囊 + 清空全部文档（`error` 色）+ 开源许可。

## 纪律与审计

1. **禁裸色**：`ui/` 下（除 `theme/`、`icon/`）不得出现 `Color(0x…)`。审计命令（期望零输出）：

   ```bash
   grep -rn "Color(0x" app/src/main/java/com/peng/markdownviewer --include="*.kt" \
     | grep -v "/theme/" | grep -v "/icon/"
   ```
