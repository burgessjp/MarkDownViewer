# 历史记录滑动删除设计

## 概述

将历史记录的删除交互从右侧 X 按钮改为向左滑动露出删除按钮，提升操作体验。

## 交互设计

### 滑动行为

- 向左滑动 `HistoryItem`，露出约 72dp 宽的红色删除按钮区域
- 删除按钮显示垃圾桶图标 + "删除" 文字，白色前景，红色背景
- 滑动距离限制在按钮宽度，不会滑过头
- 松手自动吸附：滑动超过一半则展开，不到一半则弹回
- 点击删除按钮执行删除，该行带动画收缩消失
- 只允许向左滑动

### 删除动画时序

1. 用户点击删除按钮
2. 设置本地 `visible = false`，触发 `AnimatedVisibility` 收缩退出动画
3. 动画结束后回调 `onDeleteRecord(record.uri)` 从数据源移除

### 分隔线处理

`HorizontalDivider` 包含在可滑动内容内部，随内容一起滑动，避免视觉不一致。

### 保留功能

- 顶部清空全部历史图标按钮（垃圾桶图标）及确认弹窗保持不变

### 移除功能

- 移除每条 `HistoryItem` 右侧的 X 关闭按钮

### 快速滑动

快速向左 fling 时，无论滑动距离是否超过 50%，都直接吸附到展开状态（使用 125dp/s 速度阈值）。

### 点击其他区域

当某行处于展开状态时，点击该行的非按钮区域或点击其他行时，已展开的行自动收回到关闭状态。

### 状态恢复

滑动状态不做持久化。屏幕旋转或页面返回后，所有项目恢复为未滑动状态。

## 技术方案

### 修改范围

仅修改 `HistoryScreen.kt` 一个文件。

### 实现方式：`AnchoredDraggable`

使用 Compose Foundation 的 `AnchoredDraggable` API 而非 `SwipeToDismissBox`，因为本需求是"滑动露出按钮"而非"滑动删除"，`AnchoredDraggable` 提供对锚点和滑动距离的精确控制。

### 实现细节

1. **定义滑动状态**：创建 `enum DragAnchors { Start, End }`，`Start` = 0 偏移（关闭），`End` = -72dp（打开露出按钮）
2. **AnchoredDraggableState**：用 `remember { AnchoredDraggableState(...) }` 管理每个列表项的滑动状态，配置两个锚点和 50% 位置阈值
3. **布局结构**：`Box` 包裹，底层放红色删除按钮（右对齐），上层放 `HistoryItem` 并应用 `Modifier.offset` + `Modifier.anchoredDraggable`
4. **方向限制**：通过锚点设置天然限制为只能向左滑动（偏移范围 -72dp ~ 0）
5. **删除动画**：点击删除按钮后设置 `visible = false`，`AnimatedVisibility` 以 `shrinkVertically` 退出，动画结束后调用 `onDeleteRecord`
6. **移除 X 按钮**：从 `HistoryItem` composable 中移除 `onDelete` 参数和关闭图标按钮
7. **分隔线**：将 `HorizontalDivider` 移入可滑动的内容区域内

### 依赖

- Compose Foundation `AnchoredDraggable` API（已在项目依赖中）
- 无需新增依赖
