# 文档库功能设计

## 概述

将现有的"历史记录"升级为完整的"文档库"，支持收藏、自定义标签、分组筛选和搜索。通过底部导航栏提供入口，与首页和设置并列。

## 实施策略

渐进式扩展，分 4 步实施。数据库模型在第一步一次性设计好（v1→v2 单次 migration），避免后续多次 migration。全文搜索作为第 4 步单独实施（v2→v3）。

---

## 数据模型

### HistoryEntity 扩展

新增字段：
- `isFavorited: Boolean = false` — 收藏标记

### TagEntity（新建）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 自增主键 |
| name | String | 标签名称（UNIQUE） |
| color | Int | 标签颜色值 |
| isPreset | Boolean | 是否预设标签（预设不可删除） |
| sortOrder | Int | 排序权重 |

### DocumentTagCrossRef（新建）

| 字段 | 类型 | 说明 |
|------|------|------|
| documentId | Long | FK → HistoryEntity.id |
| tagId | Long | FK → TagEntity.id |

联合主键：(documentId, tagId)

### 预设标签

工作、学习、技术、笔记、参考（5 个），用户可自建更多。

### 数据库版本

v1 → v2，单次 migration 完成：
- ALTER TABLE history ADD COLUMN isFavorited INTEGER NOT NULL DEFAULT 0
- CREATE TABLE tags (...)
- CREATE TABLE document_tag_cross_ref (...)
- INSERT 预设标签

---

## 导航重构

### 现状

HomeScreen 顶部有历史和设置两个图标入口，各屏幕通过 NavHost 平铺。

### 改为底部导航栏

三个 Tab：
- **首页**（Home 图标）— 现有 HomeScreen，去掉顶部历史/设置图标
- **文档库**（FolderOpen 图标）— 新的 LibraryScreen
- **设置**（Settings 图标）— 现有 SettingsScreen

### 导航架构

- Scaffold 包含 BottomNavigationBar + 内部 NavHost（三个 Tab 页面）
- ViewerScreen 作为全屏覆盖页（不带底部栏），在 Tab NavHost 之外
- HistoryScreen 不再独立存在，功能并入 LibraryScreen 的"全部"视图

### HomeScreen 调整

- 去掉顶部的历史/设置图标按钮
- 保留"最近打开"板块（最近 3 个文件）
- 保留"打开文件"按钮

---

## LibraryScreen（文档库页面）

### 页面结构

**顶部：** 搜索栏（文件名 + 标签名搜索，全文搜索留到 Step 4）

**Tab 切换：**
- **收藏** — 只显示 isFavorited = true 的文档
- **全部** — 所有历史文档（替代原 HistoryScreen）

**标签筛选：** Tab 下方横向滚动标签 Chip 行，点击筛选对应标签的文档。

### 文档列表项

复用现有 HistoryScreen 的项目样式：
- 文件类型图标（Markdown/PDF/其他）
- 文件名
- 文件大小 + 相对时间
- **新增：** 收藏按钮（空心/实心星标）
- **新增：** 标签 Chip（最多显示 2 个，多余显示 +N）
- 保留滑动删除

### 排序

- 默认：最近打开时间
- 可切换：按文件名、按文件大小

### 标签管理

- **添加标签：** 长按文档 → 弹出标签选择 BottomSheet（勾选/取消标签）
- **管理标签：** BottomSheet 底部有"管理标签"入口 → 打开标签管理页面
- **标签管理页：** 增删改标签名称、调整颜色，预设标签不可删除

### 收藏操作

- ViewerScreen 顶部栏加收藏按钮（空心/实心星标）
- LibraryScreen 列表项上也可直接点击收藏

---

## ViewModel 层

### LibraryViewModel（新建）

**State：**
- `documents: StateFlow<List<DocumentWithTags>>` — 文档列表（带标签信息）
- `tags: StateFlow<List<TagEntity>>` — 所有标签
- `selectedTagIds: StateFlow<Set<Long>>` — 当前筛选的标签
- `searchQuery: StateFlow<String>` — 搜索关键词
- `showFavoritesOnly: StateFlow<Boolean>` — 是否只显示收藏
- `sortMode: StateFlow<SortMode>` — 排序方式

**Actions：**
- `toggleFavorite(documentId)` — 切换收藏状态
- `toggleTagFilter(tagId)` — 切换标签筛选
- `setSearchQuery(query)` — 设置搜索
- `setSortMode(mode)` — 设置排序
- `addTagToDocument(documentId, tagId)` — 给文档添加标签
- `removeTagFromDocument(documentId, tagId)` — 移除文档标签
- `createTag(name, color)` — 创建自定义标签
- `deleteTag(tagId)` — 删除标签（预设不可删）
- `deleteDocument(entity)` — 删除文档
- `deleteAll()` — 清空所有

### MarkdownViewModel 扩展

- 新增 `isFavorited: StateFlow<Boolean>` — 当前文档的收藏状态
- 新增 `toggleFavorite()` — 切换当前文档收藏

---

## 实施步骤

| 步骤 | 内容 | 交付物 |
|------|------|--------|
| Step 1 | 数据库 v2 migration + 导航重构为底部导航栏 | AppDatabase v2, TagEntity, DocumentTagCrossRef, BottomNav, HomeScreen 调整 |
| Step 2 | LibraryScreen 基础 + 收藏功能 | LibraryScreen, LibraryViewModel, HistoryDao 扩展, ViewerScreen 收藏按钮 |
| Step 3 | 标签系统 | TagDao, 标签选择 BottomSheet, 标签管理页, 标签筛选 UI |
| Step 4 | 全文搜索（v3 migration） | FTS 虚拟表, content 字段, 搜索 UI 升级 |

每步独立可用，可以做完一步就发布。

---

## 不做的事情

- 文件编辑功能
- 云同步
- 文件夹层级分组（用标签替代）
- 批量操作（后续按需添加）
