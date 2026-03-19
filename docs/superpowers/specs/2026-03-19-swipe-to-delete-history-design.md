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
- 只允许向左滑动（`enableDismissFromStartToEnd = false`）

### 保留功能

- 顶部"清空全部历史"按钮及确认弹窗保持不变

### 移除功能

- 移除每条 `HistoryItem` 右侧的 X 关闭按钮

## 技术方案

### 修改范围

仅修改 `HistoryScreen.kt` 一个文件。

### 实现细节

1. **SwipeToDismissBox 包裹**：在 `LazyColumn` 的 `items` 中，用 Material 3 的 `SwipeToDismissBox` 包裹每个 `HistoryItem`
2. **方向限制**：`enableDismissFromEndToStart = true`，`enableDismissFromStartToEnd = false`
3. **背景层**：`backgroundContent` 放置红色背景 + 垃圾桶图标 + "删除" 文字，右对齐
4. **状态控制**：监听 `SwipeToDismissBoxState`，滑动到 `EndToStart` 时不自动删除，等待用户点击按钮
5. **删除动画**：点击删除按钮后调用 `onDeleteRecord(record.uri)`，用 `AnimatedVisibility` 让该行收缩消失
6. **移除 X 按钮**：从 `HistoryItem` composable 中移除 `onDelete` 参数和关闭图标按钮

### 依赖

- Material 3 `SwipeToDismissBox` API（已在项目依赖中）
- 无需新增依赖
