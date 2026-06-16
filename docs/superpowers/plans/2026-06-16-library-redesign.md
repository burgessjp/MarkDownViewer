# 文档库重设计 + 导航重构 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 砍掉 Home 首屏，将 Library 升级为 App 首屏，并按 spec 重写文档库（富信息列表项 + 时间分组 + 常驻搜索/筛选/排序 + 左滑删除 + 长按分组菜单 + 接通全部断链功能）。

**Architecture:** 导航从 HOME→LIBRARY 改为 LIBRARY 作为 startDestination；HomeScreen 文件保留但断开导航（红线，后续单独删）。LibraryScreen 从 `verticalScroll + Column` 重构为 `LazyColumn`，新增纯逻辑层（时间分组算法）保证可单测。复用现有 `IosGroupedCard`/`IosDocumentIcon`，新增 `Tag` 图标、左滑行组件、分组 context menu 组件。

**Tech Stack:** Kotlin 2.1.10 + Jetpack Compose (BOM 2026.03.00) + Material 3 + Navigation Compose。测试：JUnit 4 + MockK（已有）。

**测试策略说明：** 项目当前无 Compose UI 测试依赖。本计划对**纯逻辑层（时间分组算法）写 TDD 单测**；UI 层（Composable）以 `assembleDebug` 编译通过 + 手动验证为准，不引入仪器测试依赖（YAGNI）。

---

## 文件结构

| 文件 | 责任 | 动作 |
|---|---|---|
| `ui/icon/AppIcons.kt` | 图标库 | 新增 `Tag` 图标 |
| `ui/util/DateGrouping.kt` | 时间分组纯算法（今天/昨天/本周/更早） | 新建 |
| `test/.../util/DateGroupingTest.kt` | 时间分组算法单测 | 新建 |
| `ui/component/SwipeToDeleteRow.kt` | 左滑单键删除行组件 | 新建 |
| `ui/component/DocumentContextMenu.kt` | 长按分组菜单组件 | 新建 |
| `ui/screen/LibraryScreen.kt` | 文档库主屏（重写） | 重写 |
| `ui/screen/SettingsScreen.kt` | 新增"清空全部文档"入口 | 修改 |
| `ui/AppNavigation.kt` | startDestination 改 LIBRARY、移除 HOME、打开文件逻辑移交 | 修改 |
| `ui/screen/HomeScreen.kt` | 断开导航，保留文件 | 不动 |

---

## Task 1: 新增 Tag 图标

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/icon/AppIcons.kt`（在 `Article` 之后、`AppIcons` object 闭合 `}` 之前插入）

- [ ] **Step 1: 在 AppIcons object 内新增 Tag 图标**

在 `val Article: ImageVector by lazy { ... }` 定义之后，插入：

```kotlin
    val Tag: ImageVector by lazy { buildIcon("Tag", autoMirror = false) {
                moveTo(243.31f, 68.85f)
                lineTo(187.15f, 12.69f)
                arcTo(14.16f, 14.16f, 0f, false, false, 177.13f, 8.54f)
                lineTo(38.93f, 8.14f)
                arcTo(14.14f, 14.14f, 0f, false, false, 24.82f, 22.29f)
                lineTo(24.48f, 160.52f)
                arcTo(14f, 14f, 0f, false, false, 28.61f, 170.48f)
                lineTo(172.23f, 314.1f)
                arcTo(14.14f, 14.14f, 0f, false, false, 192.23f, 314.1f)
                lineTo(288.5f, 217.83f)
                arcTo(14.14f, 14.14f, 0f, false, false, 288.5f, 197.83f)
                lineTo(150.56f, 59.89f)
                close()
                moveTo(82.5f, 82.5f)
                arcTo(14f, 14f, 0f, true, true, 82.5f, 110.5f)
                arcTo(14f, 14f, 0f, false, true, 82.5f, 82.5f)
                close()
    } }
```

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/icon/AppIcons.kt
git commit -m "feat: add Tag icon for document context menu"
```

---

## Task 2: 时间分组算法（TDD）

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/util/DateGrouping.kt`
- Test: `app/src/test/java/com/peng/markdownviewer/ui/util/DateGroupingTest.kt`

分组规则（以"当前时间"为基准，当前时间作为参数注入以便测试）：
- 今天：timestamp 在今天 00:00 起
- 昨天：昨天 00:00 ~ 今天 00:00
- 本周：本周一 00:00 ~ 昨天 00:00（周一为周首）
- 更早：本周一 00:00 之前

- [ ] **Step 1: 写失败的测试**

新建 `app/src/test/java/com/peng/markdownviewer/ui/util/DateGroupingTest.kt`：

```kotlin
package com.peng.markdownviewer.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DateGroupingTest {

    // 基准"当前时间" = 2026-06-16 15:00 (周二)。now 与所有被测日期基于同一个 Calendar，
    // 确保 groupByDate 收到的 nowMillis 与测试构造的日期在同一时区/日历口径下一致。
    private fun nowMillis(): Long = baseCal().timeInMillis

    private fun baseCal(): java.util.Calendar = java.util.Calendar.getInstance().apply {
        firstDayOfWeek = java.util.Calendar.MONDAY
        clear()
        set(2026, java.util.Calendar.JUNE, 16, 15, 0, 0) // 2026-06-16 15:00 周二
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        baseCal().apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun `同一日的文档分到今天`() {
        val groups = groupByDate(listOf(at(2026, 6, 16, 10)), nowMillis())
        assertEquals(1, groups.size)
        assertEquals(DateBucket.TODAY, groups.first().bucket)
    }

    @Test
    fun `昨天的文档分到昨天`() {
        val groups = groupByDate(listOf(at(2026, 6, 15, 10)), nowMillis())
        assertEquals(DateBucket.YESTERDAY, groups.first().bucket)
    }

    @Test
    fun `本周早于昨天的文档分到本周`() {
        // now 是周二，本周一(6-15 是周一? 校验: 2026-06-16 是周二 → 周一是 6-15)
        // 注: 上面"昨天"=6-15 也是周一。为得到 THIS_WEEK 且非 YESTERDAY，取上周日不可能，
        // 故本用例取本周一 6-15 上午——但那会落在 YESTERDAY。修正: THIS_WEEK 区间为 [周一, 昨天)，
        // 当 now=周二时，周一即昨天，无更早的本周日。因此本用例改为: now=周四, 本周一落在 THIS_WEEK。
        val nowThu = baseCal().apply { clear(); set(2026, java.util.Calendar.JUNE, 18, 15, 0, 0) }.timeInMillis
        val monday = at(2026, 6, 15, 9) // 6-15 周一
        val groups = groupByDate(listOf(monday), nowThu)
        assertEquals(DateBucket.THIS_WEEK, groups.first().bucket)
    }

    @Test
    fun `本周一之前的文档分到更早`() {
        val lastWeek = at(2026, 6, 7, 9) // 上周日之前
        val groups = groupByDate(listOf(lastWeek), nowMillis())
        assertEquals(DateBucket.EARLIER, groups.first().bucket)
    }

    @Test
    fun `多文档按 bucket 顺序分组并保持桶内原始顺序`() {
        val earlier = at(2026, 6, 1, 9)
        val today1 = at(2026, 6, 16, 9)
        val today2 = at(2026, 6, 16, 10)
        val groups = groupByDate(listOf(today1, earlier, today2), nowMillis())
        assertEquals(listOf(DateBucket.TODAY, DateBucket.EARLIER), groups.map { it.bucket })
        val todayGroup = groups.first { it.bucket == DateBucket.TODAY }
        assertEquals(listOf(today1, today2), todayGroup.timestamps)
    }

    @Test
    fun `空列表返回空分组`() {
        assertEquals(emptyList<DateGroup>(), groupByDate(emptyList(), nowMillis()))
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test --tests "com.peng.markdownviewer.ui.util.DateGroupingTest"`
Expected: 编译失败 / 测试失败（`groupByDate` 未定义）

- [ ] **Step 3: 实现算法**

新建 `app/src/main/java/com/peng/markdownviewer/ui/util/DateGrouping.kt`：

```kotlin
package com.peng.markdownviewer.ui.util

import java.util.Calendar

enum class DateBucket(val label: String) {
    TODAY("今天"),
    YESTERDAY("昨天"),
    THIS_WEEK("本周"),
    EARLIER("更早"),
}

data class DateGroup(val bucket: DateBucket, val timestamps: List<Long>)

/**
 * 将一组时间戳按"今天/昨天/本周/更早"分组，结果按 DateBucket 声明顺序排列，
 * 每个桶内保持输入顺序（调用方负责按 timestamp 排序后再传入）。
 */
fun groupByDate(timestamps: List<Long>, nowMillis: Long): List<DateGroup> {
    if (timestamps.isEmpty()) return emptyList()

    fun startOfDay(calendar: Calendar, offsetDays: Int): Long {
        val c = (calendar.clone() as Calendar)
        c.add(Calendar.DAY_OF_YEAR, offsetDays)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    val base = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        firstDayOfWeek = Calendar.MONDAY
    }
    val todayStart = startOfDay(base, 0)
    val yesterdayStart = startOfDay(base, -1)
    // 周一首为周首：算出距本周一的天数偏移
    val dayOfWeek = base.get(Calendar.DAY_OF_WEEK)
    val mondayOffset = ((dayOfWeek - Calendar.MONDAY) + 7) % 7
    val realWeekStart = startOfDay(base, -mondayOffset)

    val buckets = LinkedHashMap<DateBucket, MutableList<Long>>()
    DateBucket.values().forEach { buckets[it] = mutableListOf() }

    for (ts in timestamps) {
        val bucket = when {
            ts >= todayStart -> DateBucket.TODAY
            ts >= yesterdayStart -> DateBucket.YESTERDAY
            ts >= realWeekStart -> DateBucket.THIS_WEEK
            else -> DateBucket.EARLIER
        }
        buckets[bucket]!!.add(ts)
    }

    return DateBucket.values()
        .map { DateGroup(it, buckets[it]!!) }
        .filter { it.timestamps.isNotEmpty() }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test --tests "com.peng.markdownviewer.ui.util.DateGroupingTest"`
Expected: 6 个测试全部 PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/util/DateGrouping.kt app/src/test/java/com/peng/markdownviewer/ui/util/DateGroupingTest.kt
git commit -m "feat: add date grouping algorithm with tests"
```

---

## Task 3: 左滑删除行组件 SwipeToDeleteRow

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/SwipeToDeleteRow.kt`

封装"内容 + 背景红色删除键"，左滑露出删除键。用 `anchoredDraggable`（Material3）实现。

- [ ] **Step 1: 实现组件**

新建 `app/src/main/java/com/peng/markdownviewer/ui/component/SwipeToDeleteRow.kt`：

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.ui.icon.AppIcons

private enum class SwipeAnchor { Start, End }

/**
 * 左滑露出右侧红色"删除"键的单键滑动行。点击删除键触发 [onDelete] 并复位。
 */
@Composable
fun SwipeToDeleteRow(
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val deleteActionWidthPx = with(density) { 80.dp.toPx() }
    val state = remember {
        AnchoredDraggableState(
            initialValue = SwipeAnchor.Start,
            positionalThreshold = { it * 0.5f },
            velocityThreshold = { with(density) { 125.dp.toPx() } },
            animationSpec = tween(),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                state.updateAnchors(
                    DraggableAnchors {
                        SwipeAnchor.Start at 0f
                        SwipeAnchor.End at -deleteActionWidthPx
                    }
                )
            },
    ) {
        // 背景：删除键靠右
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(MaterialTheme.colorScheme.error)
                .padding(end = 0.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onError,
                    )
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError,
                    )
                }
            }
        }
        // 前景内容：跟随滑动
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x = state.requireOffset().toInt(), y = 0) }
                .anchoredDraggable(state, Orientation.Horizontal),
        ) {
            content()
        }
    }
}

// 复位 helper：删除触发后调用
suspend fun resetSwipe(state: AnchoredDraggableState<SwipeAnchor>) {
    state.animateTo(SwipeAnchor.Start)
}
```

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL（若有 API 不匹配，按 Material3 BOM 2026.03.00 的 anchoredDraggable 实际签名微调）

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/SwipeToDeleteRow.kt
git commit -m "feat: add SwipeToDeleteRow component"
```

---

## Task 4: 长按分组菜单组件 DocumentContextMenu

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/DocumentContextMenu.kt`

封装菜单数据 + DropdownMenu 渲染（分区分隔）。菜单触发由调用方用 `combinedClickable` 的长按回调驱动；本组件提供 `DocumentMenuItem` 数据和渲染。

- [ ] **Step 1: 实现组件**

新建 `app/src/main/java/com/peng/markdownviewer/ui/component/DocumentContextMenu.kt`：

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * 分组的文档 context menu。标题区显示文件名，下方按区分组排列操作。
 */
@Composable
fun DocumentContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    title: String,
    sections: List<DocumentMenuSection>,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        sections.forEachIndexed { index, section ->
            if (index > 0) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            section.items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    leadingIcon = item.icon?.let {
                        { Icon(it, contentDescription = null, tint = item.tint ?: MaterialTheme.colorScheme.onSurface) }
                    },
                    onClick = {
                        onDismiss()
                        item.onClick()
                    },
                )
            }
        }
    }
}

data class DocumentMenuSection(val items: List<DocumentMenuItem>)

data class DocumentMenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val tint: androidx.compose.ui.graphics.Color? = null,
    val onClick: () -> Unit,
)
```

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/DocumentContextMenu.kt
git commit -m "feat: add DocumentContextMenu component"
```

---

## Task 5: 重写 LibraryScreen 主体

**Files:**
- Modify (rewrite): `app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt`

这是核心任务。重写为：LazyColumn + 常驻搜索/筛选/排序条 + 时间分组（TIME 排序时）/平铺（其它排序）+ 富信息列表项（星标 + 标签预览）+ 左滑删除 + 长按菜单。接通 ViewModel 全部能力。`TagManagementSheet` 保留并在菜单触发。

- [ ] **Step 1: 重写 LibraryScreen.kt**

完整替换 `app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt` 内容为：

```kotlin
package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BorderStroke
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.data.db.TagEntity
import com.peng.markdownviewer.ui.component.DocumentContextMenu
import com.peng.markdownviewer.ui.component.DocumentMenuItem
import com.peng.markdownviewer.ui.component.DocumentMenuSection
import com.peng.markdownviewer.ui.component.IosDocumentIcon
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.SwipeToDeleteRow
import com.peng.markdownviewer.ui.icon.AppIcons
import com.peng.markdownviewer.ui.util.DateBucket
import com.peng.markdownviewer.ui.util.SortMode
import com.peng.markdownviewer.ui.util.groupByDate
import com.peng.markdownviewer.viewmodel.DocumentWithTags
import com.peng.markdownviewer.viewmodel.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    libraryViewModel: LibraryViewModel,
    onOpenRecord: (HistoryEntity) -> Unit,
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateBack: () -> Unit = {},
) {
    val documents by libraryViewModel.documents.collectAsState()
    val allTags by libraryViewModel.allTags.collectAsState()
    val selectedTagIds by libraryViewModel.selectedTagIds.collectAsState()
    val searchQuery by libraryViewModel.searchQuery.collectAsState()
    val showFavoritesOnly by libraryViewModel.showFavoritesOnly.collectAsState()
    val sortMode by libraryViewModel.sortMode.collectAsState()

    var deleteTarget by remember { mutableStateOf<HistoryEntity?>(null) }
    var tagSheetDocument by remember { mutableStateOf<DocumentWithTags?>(null) }
    var menuDoc by remember { mutableStateOf<DocumentWithTags?>(null) }
    var menuOpened by remember { mutableStateOf(false) }
    var sortMenuOpened by remember { mutableStateOf(false) }

    if (deleteTarget != null) {
        val target = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除文档") },
            text = { Text("确定要删除「${target.fileName}」吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    libraryViewModel.deleteDocument(target)
                    deleteTarget = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("取消") }
            },
        )
    }

    if (tagSheetDocument != null) {
        TagManagementSheet(
            documentWithTags = tagSheetDocument!!,
            allTags = allTags,
            onDismiss = { tagSheetDocument = null },
            onToggleTag = { docId, tagId, hasTag ->
                if (hasTag) libraryViewModel.removeTagFromDocument(docId, tagId)
                else libraryViewModel.addTagToDocument(docId, tagId)
            },
            onCreateTag = { name, color -> libraryViewModel.createTag(name, color) },
        )
    }

    Scaffold(
        topBar = {
            LibraryTopBar(
                onOpenFile = onOpenFile,
                onNavigateToSettings = onNavigateToSettings,
            )
        },
    ) { paddingValues ->
        if (documents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "还没有文档\n点右上角「＋」打开文件",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            item {
                SearchAndFilters(
                    searchQuery = searchQuery,
                    onSearchChange = { libraryViewModel.setSearchQuery(it) },
                    showFavoritesOnly = showFavoritesOnly,
                    onToggleFavorites = { libraryViewModel.toggleFavoritesFilter() },
                    allTags = allTags,
                    selectedTagIds = selectedTagIds,
                    onToggleTag = { libraryViewModel.toggleTagFilter(it) },
                )
            }
            item {
                SortBar(
                    count = documents.size,
                    sortMode = sortMode,
                    onSortClick = { sortMenuOpened = true },
                    sortMenuOpened = sortMenuOpened,
                    onSortDismiss = { sortMenuOpened = false },
                    onSortSelect = {
                        libraryViewModel.setSortMode(it)
                        sortMenuOpened = false
                    },
                )
            }

            if (sortMode == SortMode.TIME) {
                val now = System.currentTimeMillis()
                val grouped = groupByDate(documents.map { it.document.timestamp }, now)
                grouped.forEach { group ->
                    item(key = "header_${group.bucket}") {
                        IosSectionHeader(
                            title = group.bucket.label,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp),
                        )
                    }
                    val bucketTimestamps = group.timestamps.toSet()
                    val bucketDocs = documents.filter { it.document.timestamp in bucketTimestamps }
                    item(key = "card_${group.bucket}") {
                        IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                            bucketDocs.forEachIndexed { index, docWithTags ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 56.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                                DocumentRow(
                                    docWithTags = docWithTags,
                                    onClick = { onOpenRecord(docWithTags.document) },
                                    onLongClick = {
                                        menuDoc = docWithTags
                                        menuOpened = true
                                    },
                                    onToggleFavorite = {
                                        libraryViewModel.toggleFavorite(docWithTags.document.id)
                                    },
                                    onSwipeDelete = { deleteTarget = docWithTags.document },
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        documents.forEachIndexed { index, docWithTags ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 56.dp),
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                            DocumentRow(
                                docWithTags = docWithTags,
                                onClick = { onOpenRecord(docWithTags.document) },
                                onLongClick = {
                                    menuDoc = docWithTags
                                    menuOpened = true
                                },
                                onToggleFavorite = {
                                    libraryViewModel.toggleFavorite(docWithTags.document.id)
                                },
                                onSwipeDelete = { deleteTarget = docWithTags.document },
                            )
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // 长按 context menu（锚定在屏幕，使用 Box 包裹坐标，这里用简单 DropdownMenu 挂在隐藏锚点）
    DocumentContextMenu(
        expanded = menuOpened,
        onDismiss = { menuOpened = false },
        title = menuDoc?.document?.fileName ?: "",
        sections = menuDoc?.let { doc ->
            listOf(
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem("打开阅读", AppIcons.Article) { onOpenRecord(doc.document) },
                        DocumentMenuItem("分享", AppIcons.PaperPlaneTilt) { /* TODO: 接 ShareRepository，本任务外 */ },
                    ),
                ),
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem(
                            if (doc.document.isFavorited) "取消收藏" else "添加收藏",
                            AppIcons.Star,
                        ) { libraryViewModel.toggleFavorite(doc.document.id) },
                        DocumentMenuItem("管理标签", AppIcons.Tag) { tagSheetDocument = doc },
                    ),
                ),
                DocumentMenuSection(
                    listOf(
                        DocumentMenuItem("删除", AppIcons.Trash, tint = MaterialTheme.colorScheme.error) {
                            deleteTarget = doc.document
                        },
                    ),
                ),
            )
        } ?: emptyList(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTopBar(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    androidx.compose.material3.TopAppBar(
        title = {
            Text(
                text = "文档库",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        actions = {
            IconButton(onClick = onOpenFile) {
                Icon(AppIcons.Plus, contentDescription = "打开文件", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(AppIcons.GearSix, contentDescription = "设置", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun SearchAndFilters(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showFavoritesOnly: Boolean,
    onToggleFavorites: () -> Unit,
    allTags: List<TagEntity>,
    selectedTagIds: Set<Long>,
    onToggleTag: (Long) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜索文档...") },
            leadingIcon = { Icon(AppIcons.MagnifyingGlass, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(AppIcons.X, contentDescription = "清除搜索")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !showFavoritesOnly,
                onClick = { if (showFavoritesOnly) onToggleFavorites() },
                label = { Text("全部") },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
            )
            FilterChip(
                selected = showFavoritesOnly,
                onClick = { if (!showFavoritesOnly) onToggleFavorites() },
                label = { Text("收藏") },
                leadingIcon = {
                    Icon(AppIcons.Star, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.dp, Color.Transparent),
            )
        }
        if (allTags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                allTags.forEach { tag ->
                    val isSelected = tag.id in selectedTagIds
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleTag(tag.id) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(tag.color), CircleShape),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tag.name)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                    )
                }
            }
        }
    }
}

@Composable
private fun SortBar(
    count: Int,
    sortMode: SortMode,
    onSortClick: () -> Unit,
    sortMenuOpened: Boolean,
    onSortDismiss: () -> Unit,
    onSortSelect: (SortMode) -> Unit,
) {
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSortClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$count 个文档", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "按${sortModeLabel(sortMode)} ▾",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        DropdownMenu(expanded = sortMenuOpened, onDismissRequest = onSortDismiss) {
            SortMode.values().forEach { mode ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(sortModeLabel(mode)) },
                    onClick = { onSortSelect(mode) },
                )
            }
        }
    }
}

private fun sortModeLabel(mode: SortMode): String = when (mode) {
    SortMode.TIME -> "时间"
    SortMode.NAME -> "名称"
    SortMode.SIZE -> "大小"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentRow(
    docWithTags: DocumentWithTags,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeDelete: () -> Unit,
) {
    val record = docWithTags.document
    val context = LocalContext.current
    SwipeToDeleteRow(onDelete = onSwipeDelete) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IosDocumentIcon(fileName = record.fileName, modifier = Modifier.padding(top = 1.dp))
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                val sizeStr = if (record.fileSize > 0) Formatter.formatShortFileSize(context, record.fileSize) else ""
                val timeStr = DateUtils.getRelativeTimeSpanString(
                    record.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
                ).toString()
                Text(
                    text = if (sizeStr.isNotEmpty()) "$sizeStr · $timeStr" else timeStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (docWithTags.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        docWithTags.tags.take(4).forEach { tag ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(Color(tag.color), CircleShape))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(tag.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (record.isFavorited) AppIcons.Star else AppIcons.StarBorder,
                contentDescription = if (record.isFavorited) "取消收藏" else "收藏",
                tint = if (record.isFavorited) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
            )
        }
    }
}

// --- TagManagementSheet（保留原有实现） ---
// 见 Task 5 Step 2
```

- [ ] **Step 2: 把现有 TagManagementSheet 与 TAG_COLORS 粘回文件末尾**

将当前 `LibraryScreen.kt` 末尾的 `TAG_COLORS` 常量和 `TagManagementSheet` composable（原 305–455 行，含 `@OptIn(ExperimentalMaterial3Api::class)` 起的整段）原样追加到新文件末尾（替换上面注释 `// 见 Task 5 Step 2` 的位置）。签名不变，无需改动。

- [ ] **Step 3: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: 若 `SortMode` 引用报错——`SortMode` 定义在 `LibraryViewModel.kt`（包 `com.peng.markdownviewer.viewmodel`），而 `DateGrouping.kt` 不应定义它。**修正导入**：删除 `import ...ui.util.SortMode`，改为 `import com.peng.markdownviewer.viewmodel.SortMode`（见 Task 2 说明：`SortMode` 已存在于 ViewModel 包，DateGrouping.kt 不重复定义）。重新编译直到 BUILD SUCCESSFUL。

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt
git commit -m "feat: rewrite LibraryScreen with grouping, swipe, context menu"
```

> **类型一致性说明：** `SortMode` 复用 `com.peng.markdownviewer.viewmodel.SortMode`（已存在，含 TIME/NAME/SIZE）。Task 2 的 `DateGrouping.kt` 只定义 `DateBucket`/`DateGroup`/`groupByDate`，**不**定义 `SortMode`。LibraryScreen 的 import 应为 `import com.peng.markdownviewer.viewmodel.SortMode`。

---

## Task 6: SettingsScreen 新增"清空全部文档"入口

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt`

在设置页加一个危险操作区，触发 `libraryViewModel.deleteAll()`。SettingsScreen 当前不持有 libraryViewModel——通过参数注入。

- [ ] **Step 1: 给 SettingsScreen 增加 onDeleteAll 参数与入口**

读取 SettingsScreen 当前签名后，在 SettingsScreen 的参数列表新增 `onDeleteAll: () -> Unit`，并在页面底部新增一个 grouped section，含"清空全部文档"行（红色文字），点击弹 AlertDialog 二次确认。

具体实现：在 SettingsScreen 的最后一个分组后追加：

```kotlin
IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
    IosGroupedItem(
        showDivider = false,
        onClick = { showClearAllDialog = true },
    ) {
        Text("清空全部文档", color = MaterialTheme.colorScheme.error)
    }
}
```

并在 composable 顶部增加状态与 dialog：

```kotlin
var showClearAllDialog by remember { mutableStateOf(false) }
if (showClearAllDialog) {
    AlertDialog(
        onDismissRequest = { showClearAllDialog = false },
        title = { Text("清空全部文档") },
        text = { Text("将删除文档库中所有记录，此操作不可撤销。") },
        confirmButton = {
            TextButton(onClick = { onDeleteAll(); showClearAllDialog = false }) {
                Text("清空", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { showClearAllDialog = false }) { Text("取消") } },
    )
}
```

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL（SettingsScreen 签名变更会触发 AppNavigation 的调用方错误，Task 7 修复）

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt
git commit -m "feat: add clear-all-documents entry in Settings"
```

---

## Task 7: 重构 AppNavigation —— Library 作首屏

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt`

改动：
1. `startDestination` 由 `HOME` 改为 `LIBRARY`。
2. 移除 `Routes.HOME` 的 `composable` 块（保留常量定义以减少扩散，但不再挂载；或直接移除常量——选择保留常量避免误删引用，仅移除 composable）。
3. 打开文件逻辑（`filePickerLauncher`/`openFilePicker`）从 Home 触发改由 Library 触发：LibraryScreen 新增 `onOpenFile` 回调。
4. LibraryScreen 的 `onNavigateBack` 移除（首屏无返回），新增 `onNavigateToSettings`。
5. Viewer 的 `onNavigateBack` 回退目标由 `HOME` 改为 `LIBRARY`。
6. SettingsScreen 调用新增 `onDeleteAll = { libraryViewModel.deleteAll() }`。

- [ ] **Step 1: 修改 AppNavigation.kt**

将 `startDestination` 行改为：

```kotlin
val startDestination = if (initialUri != null) Routes.VIEWER else Routes.LIBRARY
```

移除 `NavHost` 内的 `composable(Routes.HOME) { ... }` 整个块（约 116–124 行）。

将 `composable(Routes.LIBRARY) { ... }` 块替换为：

```kotlin
composable(Routes.LIBRARY) {
    LibraryScreen(
        libraryViewModel = libraryViewModel,
        onOpenRecord = openRecord,
        onOpenFile = openFilePicker,
        onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
    )
}
```

将 Viewer 的 `onNavigateBack` 中 `popUpTo(Routes.HOME)` 改为 `popUpTo(Routes.LIBRARY)`：

```kotlin
onNavigateBack = {
    markdownViewModel.reset()
    if (!navController.popBackStack()) {
        navController.navigate(Routes.LIBRARY) {
            popUpTo(Routes.LIBRARY) { inclusive = true }
        }
    }
}
```

将 `composable(Routes.SETTINGS)` 块替换为：

```kotlin
composable(Routes.SETTINGS) {
    SettingsScreen(
        themeViewModel = themeViewModel,
        onDeleteAll = { libraryViewModel.deleteAll() },
        onNavigateBack = { navController.popBackStack() },
    )
}
```

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL，无未使用 import 报错（若 `HomeScreen`/`Routes.HOME` 相关 import 变未使用，删除对应 import）

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt
git commit -m "feat: make Library the start destination, drop Home route"
```

---

## Task 8: 全量编译 + 单测 + 手动验证

- [ ] **Step 1: 跑全部单测**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test`
Expected: 全部 PASS（含新增 DateGroupingTest）

- [ ] **Step 2: 全量编译 release 验证（可选，确认无 ProGuard 问题）**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 手动验证清单（安装到设备/模拟器）**

- [ ] 启动 App（无外部 intent）默认落 Library，无 Home 中转
- [ ] Library 顶栏「＋」弹系统文件选择器，选中文件进入 Viewer 正常渲染
- [ ] 从文件管理器分享 .md 文件仍直达 Viewer
- [ ] 时间排序时见「今天/昨天/本周/更早」分组；切名称/大小退化为平铺
- [ ] 排序条切换三种排序生效
- [ ] 搜索、收藏筛选、标签筛选（AND）生效
- [ ] 星标点击切换收藏态并持久化（重启仍在）
- [ ] 左滑出红色删除，二次确认后删除生效
- [ ] 长按出分组菜单：打开/分享/收藏切换/管理标签（能打开 sheet 并打标签）/删除
- [ ] 设置页可清空全部文档

- [ ] **Step 4: 最终 Commit（如有遗漏修复）**

```bash
git add -A
git commit -m "fix: address verification findings"
```

---

## 验证标准（来自 spec）

- [ ] 启动 App 默认落 Library，无 Home 中转
- [ ] 顶栏「＋」可弹系统文件选择器并正常渲染
- [ ] deep link 直达 Viewer 不回归
- [ ] 时间排序分组可见；名称/大小退化为平铺
- [ ] 三种排序可切换生效
- [ ] 搜索/收藏/标签筛选（AND）生效
- [ ] 常驻星标切换收藏并持久化
- [ ] 左滑删除 + 二次确认生效
- [ ] 长按分组菜单 5 类操作全可达，「管理标签」能打开 sheet 并打标签
- [ ] 设置页可清空全部
- [ ] `./gradlew assembleDebug` 通过
