# 历史记录功能设计

## 概述

为 Markdown 查看器新增文件查看历史记录功能，最多保存 20 条最近查看的文件记录。用户可从独立的历史页面浏览、重新打开或删除历史记录。

## 需求

- 每次成功查看文件后自动记录
- 最多保存 20 条，超出时移除最旧的
- 重复打开同一文件时更新时间戳并移到顶部
- 支持单条删除和一键清空
- 独立的 HistoryScreen，从 HomeScreen TopAppBar 图标进入

## 数据层

### DataStore 共享

现有 `ThemePreferenceRepository` 中的 DataStore 实例是 `private` 的，不能跨文件复用。需要将 DataStore 实例提取到共享位置：

- 新建 `data/DataStoreProvider.kt`，定义 `internal val Context.dataStore` 扩展属性
- 修改 `ThemePreferenceRepository` 改为导入共享实例
- `HistoryRepository` 同样导入共享实例

### 数据模型

```kotlin
data class HistoryRecord(
    val uri: String,       // 文件 URI，作为唯一标识
    val fileName: String,  // 文件显示名
    val timestamp: Long    // 最后查看时间（毫秒）
)
```

### HistoryRepository

- 存储：共享 DataStore（"settings"），新增 `stringPreferencesKey("history_records")` 存储 JSON 数组
- 序列化：使用 Android 自带的 `org.json`（JSONArray/JSONObject），不引入新依赖
- API：
  - `val historyRecords: Flow<List<HistoryRecord>>` — 响应式读取历史列表
  - `suspend fun addRecord(record: HistoryRecord)` — 添加记录（已存在则更新时间戳移到顶部，超 20 条移除最旧）
  - `suspend fun removeRecord(uri: String)` — 删除单条记录
  - `suspend fun clearAll()` — 清空全部记录

### URI 持久化权限

通过 file picker 获取的 URI 有临时读取权限，App 重启后会失效。必须在获取 URI 时调用 `contentResolver.takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)` 持久化权限。

- file picker 返回 URI 时：立即调用 `takePersistableUriPermission`
- intent 传入的 URI：尝试调用，失败时忽略（外部 App 可能不支持）
- 删除历史记录时：调用 `releasePersistableUriPermission` 释放权限
- 打开历史记录失败时：显示 Toast 提示文件不可访问，自动从历史中移除该记录

## ViewModel 层

### HistoryViewModel

- 持有 `HistoryRepository` 实例
- `val historyRecords: StateFlow<List<HistoryRecord>>` — 使用 `stateIn()` 转换，与 ThemeViewModel 模式一致
- 方法：
  - `addRecord(fileName: String, uri: String)` — 添加记录
  - `removeRecord(uri: String)` — 删除单条
  - `clearAll()` — 清空全部

### 记录写入时机

在 `AppNavigation` 中，通过 `LaunchedEffect` 监听 `MarkdownUiState`。当状态变为 `Success` 时，取出 `fileName` 和当前 URI，调用 `historyViewModel.addRecord(fileName, uri)`。这样确保只有成功加载的文件才被记录，且 fileName 已经可用。

## UI 层

### HistoryScreen（新建）

- `Scaffold` + `TopAppBar`（左对齐标题，与 SettingsScreen/ViewerScreen 风格一致）
- 标题"历史记录"
- TopAppBar 左侧：返回箭头；右侧：清空全部按钮（垃圾桶图标），清空时弹出确认对话框
- `LazyColumn` 列表，每项显示：
  - 文件名（主文本）
  - 格式化时间戳（副文本）
  - 右侧删除按钮（X 图标）
- 列表为空时显示空状态提示
- 点击列表项：调用 `markdownViewModel.loadFile(uri)` 并导航到 ViewerScreen
- 打开失败时：显示 Toast 并自动移除该记录

### HomeScreen 改动

- TopAppBar 右侧新增历史记录图标按钮（时钟图标），位于设置图标左边
- 点击导航到 HistoryScreen

### 导航改动

- `Routes` 新增 `HISTORY = "history"`
- `AppNavigation` 中添加 `composable(Routes.HISTORY)` 路由
- 从 HistoryScreen 打开文件后，pop History 出栈再导航到 Viewer，使得 Viewer 按返回直接回到 Home

## 技术选型

- **存储方案：DataStore + JSON** — 项目已使用 DataStore，20 条记录用 JSON 序列化完全够用，无需引入 Room
- **序列化：org.json** — Android 内置，无需新依赖
- **架构模式：** 与现有 MVVM + Repository 模式完全一致
