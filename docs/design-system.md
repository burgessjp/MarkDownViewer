# 设计系统

UI 改版（2026-11 极简化）后的一致性真源。**取值的唯一真源是代码**：`ui/theme/Color.kt`（色）、`ui/theme/Type.kt`（字）；本档定义使用规则、组件规格与审计纪律。改 token 先改 Color.kt，再同步本档。

## 三层 token 架构

```
Primitive（原色，Color.kt private val）      冷白 / 石墨 两套 hex
        ↓
Semantic（语义角色，M3 colorScheme）          background / onSurface / primary …
        ↓
Component（组件 token，调用点组合）           accentSegmentedColors() / 分组卡描边 / 色签选中圈 …
```

规则：**组件层永远引用 Semantic 层**（`MaterialTheme.colorScheme.*` 或 theme 扩展），不得引用 Primitive 层，不得写裸 hex。主题换肤只动 Color.kt 一处。

## Layer 1 · Primitive（冷白 / 石墨）

| 变量族 | 浅色「冷白」 | 深色「石墨」 | 用途 |
|---|---|---|---|
| Paper / NightPaper | `#FAFAFA` | `#131316` | 全局底色 |
| Lowest | `#FFFFFF` | `#17171A` | 设置分组卡 |
| Sunken | `#F4F4F5` | `#212125` | 搜索框底 |
| Container / High / Highest | `#F0F0F2` `#EBEBEE` `#E4E4E7` | `#1F1F23` `#232327` `#27272C` | 纸阶（弹层递进） |
| Ink / NightInk | `#18181B` | `#E9E9EC` | 主文字、图标 |
| InkSecondary | `#71717A` | `#8E8E96` | 次级文字、未选中图标 |
| Hairline | `#E4E4E7` | `#27272C` | 分隔线、边框（outlineVariant） |
| InkBlue / NightBlue | `#0057C9` | `#7CA4DE` | 唯一强调色（primary）；浅色与桌面图标同源（icon Blue40），深色为同色相提亮变体 |
| OnInkBlue / OnNightBlue | `#FDFCF9` | `#10151C` | primary 上文字 |
| InkBlueSubtle | `#DCE6F6` / `#2A3A52` | 同左 | 仅 M3 内部组件兜底，**不做选中态** |
| PaperRed / NightRed | `#C0453E` | `#E5484D` | 破坏性动作 |
| PaperGold / NightGold | `#B8892F` | `#C9A35C` | 收藏星（tertiary） |

## Layer 2 · Semantic（角色法则）

**四色职责，之外无色：**

| 色 | 职责 | colorScheme 槽位 |
|---|---|---|
| 蓝 | 主行动 + 状态指示 | `primary` / `onPrimary` |
| 墨 | 界面、文字、次要控件 | `onSurface` / `onSurfaceVariant` / `surface*` / `outlineVariant` |
| 红 | 破坏性（删除/清空/移除） | `error` |
| 金 | 收藏 | `tertiary` |

**蓝的允许用点（共 8 处，新增需先改本档）：** FAB、空态主按钮、页签下划线、书签竖线、书签行百分比数字、查看器进度线、页内搜索高亮（普通 30% / 当前 60%）、正文链接。

其余一律墨色：分段选中是 primary 实底（历史遗留 accentSubtle 仅作 M3 组件兜底）；溢出底单选中项文字 primary。

## Layer 3 · 字阶（Type.kt）

M3 标准 spec 值，`appTypography(fontFamily)` 随全局字体设置。专用样式：

| 样式 | 定义 | 用途 |
|---|---|---|
| `brandTitle()` | titleMedium(16sp) + Serif + SemiBold | 三屏顶栏标题、文件夹 sheet 标题 |
| 列表行标题 | titleMedium（16sp Medium） | 文档行、书签行标题 |
| 次级文字 | bodySmall / onSurfaceVariant | 相对时间、路径、版本号 |
| 小节头 | labelSmall + letterSpacing 1.5sp | 设置页「外观/排版/渲染/通用」 |

正文排版（阅读面）在 `MarkdownTheme.kt`，独立字阶，不在本系统。

## 组件规格

### 文档库 LibraryScreen

| 组件 | 规格 |
|---|---|
| 顶栏 | containerColor = background（滚动不变色）；brandTitle 标题；动作仅 ⋮；`enterAlwaysScrollBehavior` 且**必须**挂到 TopAppBar（孤儿 nestedScroll 连接会吞手势——2026-11 滚动回归根因） |
| FAB | 56dp，primary 底 / onPrimary 图标，M3 默认形状；空库态隐藏；列表尾 padding ≥88dp |
| 筛选行 | 统一页签语言：全部/收藏 选中 = onSurface + 2dp primary 下划线（`width(IntrinsicSize.Max)`——Min 会把 CJK 挤成单字换行；`Role.Tab`）；文件夹入口 = FolderTab（folder 13dp 图标 + 名，无选中态）；「＋」= 行尾 36dp 圆形图标钮（contentDescription「添加文件夹」）；整行横滑 |
| 书签行 | **并入列表首行**（搜索态隐藏）：3dp primary 竖线 · 标题 bodyLarge · 相对时间 bodySmall · 百分比 titleMedium(primary)。无进度线（百分比已自述）；浏览态列表不再重复渲染该书签文档 |
| 文档行 | 标题 bodyLarge Medium + 相对时间 bodySmall（标题下方），vertical 14dp，**无分隔线**（纯间距分层）。无图标/摘要/大小；**搜索态**恢复摘要行（FTS 命中高亮） |
| 收藏星 | 常驻：已收藏 tertiary 实心，未收藏描边灰 |
| 多选顶栏 | ✕ + N + 全选/收藏/分享/删除五动作；行首 22dp 圆形选择圈（14dp check），选中 primary 实心 |
| 溢出底单 | ModalBottomSheet：排序项 54dp 行（选中 = primary + SemiBold + Check）→ divider → 设置行（CaretRight） |
| 空库态 | 64dp hairline 圆圈（内 + 图标 onSurfaceVariant）+ 蓝底「打开文件」按钮，零引导文案 |
| 搜索框 | surfaceContainerLow 底 · 12dp 圆角 · 42dp 高 · placeholder「搜索」；**位于列表首项**（书签、分组头随其后） |

### 设置 SettingsScreen

| 组件 | 规格 |
|---|---|
| 分组 | 两组制不变：「外观」= 主题/字体/字号/渲染方式；「通用」= 清空文档/开源许可 |
| 分组块（纸阶，2026-11-10） | Surface：20dp 圆角 · **无描边** · surfaceContainerLow 底 · 水平 16dp 外边距 · 块间距 16dp（分组靠色阶不靠线框） |
| 小节头 | 收入块内：labelMedium + 1.2sp 字距 + onSurfaceVariant，padding(start 20, top 16, bottom 6) |
| 行 | min 高 56dp · 水平 20dp 内边距 · label bodyLarge · 控件走 trailing（`Spacer(weight 1f)` 推右，字号滑杆定宽 160dp）；块内 hairline **全宽**分隔 |
| 胶囊分段 | 共用 `PillSegmentedRow`（规格见共用控件节）；主题选项纯文字无图标 |
| 破坏性行 | label 用 `error` 色（清空文档） |
| 页脚 | `v{VERSION_NAME}` labelSmall 居中 |

### 共用控件（ReadingSettings.kt）

| 组件 | 规格 |
|---|---|
| 胶囊分段（`PillSegmentedRow`，全局唯一分段语言） | surfaceContainerLowest 胶囊容器（50% 圆角 · 3dp 内边距 · 2dp 段距）· 选中段 primary 实底 + onPrimary · 未选中 onSurfaceVariant · 段内边距(14, 9) 约 40dp 高。2026-11-10 起取代 M3 SegmentedButton（`accentSegmentedColors` 已随旧实现移除） |
| 字体分段 | `FontSelectionRow`（设置页与 Aa 面板共用）：选项文字以自身字形渲染（衬线项 Serif、等宽项 Monospace）——即预览 |
| 字号滑杆 | `A-` ——滑杆—— `A+`（两端字形即刻度）；track hairline / activeTrack / thumb 均 primary；无刻度文字 |
| Aa 面板 | 无标题无分组：字号滑杆 → divider → 字体分段（胶囊行居中）；阅读面跟随应用主题，无独立阅读主题 |

### 查看器 ViewerScreen

顶栏：返回 · titleMedium 文件名 · **Aa**（衬线 SemiBold，直达阅读设置）· ⋮。**溢出动作 = 底部动作单**（ViewerActionSheet：54dp 行、图标 18dp + bodyLarge、禁用项 onSurfaceVariant 40%，与文档库溢出单同一语言——全 app 唯一溢出范式）。页内搜索条无 placeholder，空查询不显示计数。TOC sheet 当前项 = surfaceContainerHigh 底 + 蓝点 + primary 文字（不用 primaryContainer）。底栏/进度线/沉浸/HTML 模式零特殊规格。

### 开源许可 LicensesScreen

AboutLibraries 组件但颜色全部经自定义 `LibraryColors` 中性化：license/funding/version chip = surfaceContainerHigh 底 + onSurfaceVariant 字（组件默认 Google 蓝违反四色职责）；顶栏 brandTitle；许可正文弹窗走系统色。

## 边界：阅读面已并入本系统

阅读面（查看器内容 / TXT / 源码 / 导出图）直接从 M3 colorScheme 取色（`ReadingColors` = background / onBackground / surfaceContainerHigh / primary），即冷白/石墨本身；独立阅读主题（白纸/暖纸/雾灰/墨黑）已于 2026-11-08 移除。

## 纪律与审计

1. **禁裸色**：`ui/` 下（除 `theme/`、`icon/`）不得出现 `Color(0x…)`。审计命令（期望零输出）：

   ```bash
   grep -rn "Color(0x" app/src/main/java/com/peng/markdownviewer --include="*.kt" \
     | grep -v "/theme/" | grep -v "/icon/"
   ```

   基线：2026-11-08 零违规。

2. **新色流程**：先加 Color.kt（浅深两套成对）→ 挂 colorScheme 槽位 → 组件引用槽位 → 本档 Primitive 表补行。
3. **砍文案原则**：界面不靠文字解释自己；被砍文字的语义必须进 contentDescription。
