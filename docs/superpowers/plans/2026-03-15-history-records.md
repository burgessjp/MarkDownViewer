# 历史记录功能实现计划

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 Markdown 查看器新增文件查看历史记录功能，最多 20 条，独立页面展示，支持删除和清空。

**Architecture:** 遵循现有 MVVM + Repository 模式。新建 HistoryRepository（DataStore + JSON）、HistoryViewModel、HistoryScreen。修改 DataStore 为共享实例，在 AppNavigation 中监听文件加载成功状态写入记录，并处理 URI 持久化权限。

**Tech Stack:** Kotlin, Jetpack Compose, DataStore Preferences, org.json, Navigation Compose

**Spec:** `docs/superpowers/specs/2026-03-15-history-records-design.md`

---

## Chunk 1: 数据层

### Task 1: 提取共享 DataStore 实例

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/DataStoreProvider.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/data/ThemePreferenceRepository.kt`

- [ ] **Step 1: 创建 DataStoreProvider.kt**

```kotlin
package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
```

- [ ] **Step 2: 修改 ThemePreferenceRepository 使用共享实例**

删除 `ThemePreferenceRepository.kt` 中的第 16 行：
```kotlin
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
```

添加导入：
```kotlin
import com.peng.markdownviewer.data.dataStore
```

其余代码不变，`context.dataStore` 会自动解析到共享扩展属性。

- [ ] **Step 3: 构建验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/DataStoreProvider.kt app/src/main/java/com/peng/markdownviewer/data/ThemePreferenceRepository.kt
git commit -m "refactor: 提取 DataStore 实例为共享扩展属性"
```

---

### Task 2: 创建 HistoryRecord 数据模型和 HistoryRepository

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/HistoryRepository.kt`

- [ ] **Step 1: 创建 HistoryRepository.kt**

```kotlin
package com.peng.markdownviewer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class HistoryRecord(
    val uri: String,
    val fileName: String,
    val timestamp: Long
)

class HistoryRepository(private val context: Context) {

    companion object {
        private const val MAX_RECORDS = 20
        private val historyKey = stringPreferencesKey("history_records")
    }

    val historyRecords: Flow<List<HistoryRecord>> = context.dataStore.data.map { prefs ->
        val json = prefs[historyKey] ?: "[]"
        parseRecords(json)
    }

    suspend fun addRecord(fileName: String, uri: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            val records = parseRecords(json).toMutableList()

            // 移除已存在的相同 URI 记录
            records.removeAll { it.uri == uri }

            // 插入到顶部
            records.add(0, HistoryRecord(uri, fileName, System.currentTimeMillis()))

            // 保留最多 MAX_RECORDS 条
            val trimmed = records.take(MAX_RECORDS)

            prefs[historyKey] = serializeRecords(trimmed)
        }
    }

    suspend fun removeRecord(uri: String) {
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            val records = parseRecords(json).filterNot { it.uri == uri }
            prefs[historyKey] = serializeRecords(records)
        }
    }

    suspend fun clearAll(): List<String> {
        var uris = emptyList<String>()
        context.dataStore.edit { prefs ->
            val json = prefs[historyKey] ?: "[]"
            uris = parseRecords(json).map { it.uri }
            prefs[historyKey] = "[]"
        }
        return uris
    }

    private fun parseRecords(json: String): List<HistoryRecord> {
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                HistoryRecord(
                    uri = obj.getString("uri"),
                    fileName = obj.getString("fileName"),
                    timestamp = obj.getLong("timestamp")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeRecords(records: List<HistoryRecord>): String {
        val array = JSONArray()
        records.forEach { record ->
            array.put(JSONObject().apply {
                put("uri", record.uri)
                put("fileName", record.fileName)
                put("timestamp", record.timestamp)
            })
        }
        return array.toString()
    }
}
```

- [ ] **Step 2: 构建验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/HistoryRepository.kt
git commit -m "feat: 添加 HistoryRecord 数据模型和 HistoryRepository"
```

---

## Chunk 2: ViewModel 层

### Task 3: 创建 HistoryViewModel

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/viewmodel/HistoryViewModel.kt`

- [ ] **Step 1: 创建 HistoryViewModel.kt**

```kotlin
package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRecord
import com.peng.markdownviewer.data.HistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HistoryRepository(application)

    val historyRecords: StateFlow<List<HistoryRecord>> = repository.historyRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addRecord(fileName: String, uri: String) {
        viewModelScope.launch {
            repository.addRecord(fileName, uri)
        }
    }

    fun removeRecord(uri: String) {
        viewModelScope.launch {
            repository.removeRecord(uri)
        }
    }

    fun clearAll(onCleared: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            val uris = repository.clearAll()
            onCleared(uris)
        }
    }
```

- [ ] **Step 2: 构建验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/HistoryViewModel.kt
git commit -m "feat: 添加 HistoryViewModel"
```

---

## Chunk 3: UI 层 — HistoryScreen

### Task 4: 创建 HistoryScreen

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`

- [ ] **Step 1: 创建 HistoryScreen.kt**

```kotlin
package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.HistoryRecord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyRecords: List<HistoryRecord>,
    onOpenRecord: (HistoryRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearAll: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空历史记录") },
            text = { Text("确定要清空所有历史记录吗？") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    showClearDialog = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("历史记录") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (historyRecords.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "清空全部"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        if (historyRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无历史记录",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(historyRecords, key = { it.uri }) { record ->
                    HistoryItem(
                        record = record,
                        onClick = { onOpenRecord(record) },
                        onDelete = { onDeleteRecord(record.uri) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(
    record: HistoryRecord,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = DateUtils.getRelativeTimeSpanString(
                    record.timestamp,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS
                ).toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "删除",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
```

- [ ] **Step 2: 构建验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat: 添加 HistoryScreen 页面"
```

---

## Chunk 4: 导航集成和 URI 权限处理

### Task 5: 集成导航、历史记录写入和 URI 权限

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/MainActivity.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt`

- [ ] **Step 1: 修改 HomeScreen 添加历史记录入口**

在 `HomeScreen` 函数签名中添加参数：
```kotlin
fun HomeScreen(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit  // 新增
)
```

在 `actions` 块中，在设置按钮前面添加历史记录按钮：
```kotlin
actions = {
    IconButton(onClick = onNavigateToHistory) {
        Icon(
            imageVector = Icons.Default.DateRange,
            contentDescription = "历史记录"
        )
    }
    IconButton(onClick = onNavigateToSettings) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "设置"
        )
    }
},
```

无需额外导入，`Icons.Default.DateRange` 在 `material-icons-core` 中已包含。

- [ ] **Step 2: 修改 AppNavigation 添加路由和历史记录逻辑**

完整替换 `AppNavigation.kt` 为：

```kotlin
package com.peng.markdownviewer.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.ui.screen.HistoryScreen
import com.peng.markdownviewer.ui.screen.HomeScreen
import com.peng.markdownviewer.ui.screen.SettingsScreen
import com.peng.markdownviewer.ui.screen.ViewerScreen
import com.peng.markdownviewer.viewmodel.HistoryViewModel
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ThemeViewModel

object Routes {
    const val HOME = "home"
    const val VIEWER = "viewer"
    const val SETTINGS = "settings"
    const val HISTORY = "history"
}

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel()
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val startDestination = if (initialUri != null) Routes.VIEWER else Routes.HOME

    // 是否从历史记录打开（用于错误处理）
    var openedFromHistory by remember { mutableStateOf(false) }

    // 监听文件加载状态，currentUri 由 MarkdownViewModel 管理
    val uiState by markdownViewModel.uiState.collectAsState()
    val currentUri by markdownViewModel.currentUri.collectAsState()
    LaunchedEffect(uiState) {
        val uri = currentUri
        when {
            uiState is MarkdownUiState.Success && uri != null -> {
                val success = uiState as MarkdownUiState.Success
                historyViewModel.addRecord(success.fileName, uri.toString())
                openedFromHistory = false
            }
            uiState is MarkdownUiState.Error && openedFromHistory && uri != null -> {
                Toast.makeText(context, "文件不可访问，已从历史记录中移除", Toast.LENGTH_SHORT).show()
                historyViewModel.removeRecord(uri.toString())
                openedFromHistory = false
                navController.popBackStack()
            }
        }
    }

    // Load file from intent as a side effect
    LaunchedEffect(initialUri) {
        initialUri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            markdownViewModel.loadFile(it)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) { }
            openedFromHistory = false
            markdownViewModel.loadFile(it)
            navController.navigate(Routes.VIEWER)
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenFile = {
                    filePickerLauncher.launch(arrayOf("text/*", "*/*"))
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.HISTORY)
                }
            )
        }

        composable(Routes.VIEWER) {
            ViewerScreen(
                markdownViewModel = markdownViewModel,
                onNavigateBack = {
                    markdownViewModel.reset()
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                themeViewModel = themeViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.HISTORY) {
            val historyRecords by historyViewModel.historyRecords.collectAsState()
            HistoryScreen(
                historyRecords = historyRecords,
                onOpenRecord = { record ->
                    val uri = Uri.parse(record.uri)
                    openedFromHistory = true
                    markdownViewModel.loadFile(uri)
                    navController.navigate(Routes.VIEWER) {
                        popUpTo(Routes.HOME)
                    }
                },
                onDeleteRecord = { uri ->
                    try {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                    historyViewModel.removeRecord(uri)
                },
                onClearAll = {
                    historyViewModel.clearAll { uris ->
                        uris.forEach { uri ->
                            try {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            } catch (_: SecurityException) { }
                        }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
```

- [ ] **Step 3: 修改 MainActivity 添加 HistoryViewModel**

在 `MainActivity.kt` 中添加 `HistoryViewModel` 实例并传递给 `AppNavigation`：

添加导入：
```kotlin
import com.peng.markdownviewer.viewmodel.HistoryViewModel
```

在 `markdownViewModel` 声明下方添加：
```kotlin
private val historyViewModel: HistoryViewModel by viewModels()
```

在 `AppNavigation` 调用处添加参数：
```kotlin
AppNavigation(
    initialUri = initialUri,
    themeViewModel = themeViewModel,
    markdownViewModel = markdownViewModel,
    historyViewModel = historyViewModel
)
```

修改 `onNewIntent` 方法，使 intent 打开的文件也记录到历史：

```kotlin
override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    val uri = extractUri(intent)
    Log.d("MarkdownViewer", "onNewIntent intent=${intent.action} uri=$uri data=${intent.data} type=${intent.type}")
    uri?.let {
        // 尝试持久化权限
        try {
            contentResolver.takePersistableUriPermission(
                it, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) { }
        markdownViewModel.loadFile(it)
    }
}
```

注意：`onNewIntent` 打开的文件会通过 `AppNavigation` 中的 `LaunchedEffect(uiState)` 监听 `Success` 状态来写入历史。但 `currentFileUri` 在 `AppNavigation` 中是 Compose state，无法从 Activity 直接设置。为解决此问题，在 `MarkdownViewModel` 中新增一个 `currentUri` 字段：

**额外修改 `MarkdownViewModel.kt`：**

在 `MarkdownViewModel` 类中添加：
```kotlin
// 当前正在加载的文件 URI，供 AppNavigation 用于历史记录写入
private val _currentUri = MutableStateFlow<Uri?>(null)
val currentUri: StateFlow<Uri?> = _currentUri.asStateFlow()
```

修改 `loadFile` 方法，在开头添加：
```kotlin
fun loadFile(uri: Uri) {
    _currentUri.value = uri
    viewModelScope.launch(Dispatchers.IO) {
        // ... 原有代码不变
    }
}
```

修改 `reset` 方法：
```kotlin
fun reset() {
    _uiState.value = MarkdownUiState.Idle
    _currentUri.value = null
}
```

**相应修改 `AppNavigation.kt`：**

移除 `var currentFileUri by remember { mutableStateOf<Uri?>(initialUri) }` 这行，改为使用 ViewModel 中的 currentUri：
```kotlin
val currentUri by markdownViewModel.currentUri.collectAsState()
```

`LaunchedEffect` 中的 `currentFileUri` 相应替换为 `currentUri`，并在写入历史后调用 `markdownViewModel.reset()` 前不再手动置空（因为 reset 会清空 currentUri）。

实际上，为了简化，可以去掉 AppNavigation 中的 `currentFileUri` 状态，统一由 `markdownViewModel.currentUri` 管理。对应地修改 LaunchedEffect：

```kotlin
LaunchedEffect(uiState) {
    val uri = currentUri
    when {
        uiState is MarkdownUiState.Success && uri != null -> {
            val success = uiState as MarkdownUiState.Success
            historyViewModel.addRecord(success.fileName, uri.toString())
            openedFromHistory = false
        }
        uiState is MarkdownUiState.Error && openedFromHistory && uri != null -> {
            Toast.makeText(context, "文件不可访问，已从历史记录中移除", Toast.LENGTH_SHORT).show()
            historyViewModel.removeRecord(uri.toString())
            openedFromHistory = false
            navController.popBackStack()
        }
    }
}
```

file picker 回调中移除 `currentFileUri = it`（因为 `loadFile` 内部已设置 `_currentUri`）。

- [ ] **Step 4: 构建验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt app/src/main/java/com/peng/markdownviewer/MainActivity.kt app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt
git commit -m "feat: 集成历史记录导航、写入逻辑和 URI 权限处理"
```

---

## Chunk 5: 最终验证

### Task 6: 完整构建和验证

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 验证 APK 产出**

Run: `ls -la app/build/outputs/apk/debug/app-debug.apk`
Expected: APK 文件存在

- [ ] **Step 3: 功能验证清单（手动测试）**

1. 打开 App，首页 TopAppBar 有时钟图标（历史记录入口）
2. 点击历史记录图标进入 HistoryScreen，显示"暂无历史记录"
3. 返回首页，打开一个文件，成功查看后返回
4. 进入历史记录页面，显示刚查看的文件（文件名 + 时间）
5. 点击历史记录中的文件，能重新打开查看
6. 从 ViewerScreen 返回直接回到 Home（不经过 History）
7. 重复打开同一文件，历史记录中只有一条且时间更新
8. 打开超过 20 个不同文件，确认只保留最新 20 条
9. 点击单条记录右侧 X 按钮，该条记录被删除
10. 点击清空按钮，弹出确认对话框，确认后全部清空
11. 退出 App 重新打开，历史记录仍然存在（持久化验证）
12. 从历史记录打开之前查看过的文件（URI 权限持久化验证）
13. 从外部 App 分享文件到本 App（onNewIntent），验证也会被记录到历史
14. 从历史记录打开一个已被删除的文件，验证 Toast 提示并自动移除
