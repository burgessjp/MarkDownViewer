# HomeScreen 最近打开文件列表 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在首页展示最近 3 条历史记录，点击可直接打开文件，减少进入历史页的路径深度。

**Architecture:** 纯 UI 层改动。复用现有 `HistoryViewModel.historyRecords` 数据源，在 `AppNavigation` 的 HOME composable 块中 collect 并取前 3 条传入 `HomeScreen`。`HistoryItem` 从 `HistoryScreen` 提取为包级可见组件供两页面共享。

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Navigation Compose

**Spec:** `docs/superpowers/specs/2026-03-26-homescreen-recent-files-design.md`

---

## Chunk 1: Implementation

### Task 1: Make HistoryItem visible across files

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt:280`

- [ ] **Step 1: Remove `private` modifier from `HistoryItem`**

Change line 280 from:
```kotlin
private fun HistoryItem(
```
to:
```kotlin
fun HistoryItem(
```

This makes it `public` (Kotlin default), accessible from `HomeScreen.kt` in the same package.

- [ ] **Step 2: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "refactor: make HistoryItem public for reuse in HomeScreen"
```

---

### Task 2: Add recent files list to HomeScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt`

- [ ] **Step 1: Add new parameters to HomeScreen**

Add `recentRecords` and `onOpenRecord` parameters to the `HomeScreen` composable signature. Change lines 34-38 to:

```kotlin
fun HomeScreen(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    recentRecords: List<HistoryEntity> = emptyList(),
    onOpenRecord: (HistoryEntity) -> Unit = {}
) {
```

Add required imports at the top of the file:
```kotlin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import com.peng.markdownviewer.data.db.HistoryEntity
```

- [ ] **Step 2: Implement two-branch layout in the Scaffold body**

Replace the entire `Scaffold` body (lines 68-107, from `{ paddingValues ->` to the closing `}` of the `Column`) with:

```kotlin
    ) { paddingValues ->
        if (recentRecords.isEmpty()) {
            // Empty state: preserve existing centered layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MD",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "轻量级 Markdown 查看器",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(48.dp))

                Button(
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "打开文件",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else {
            // Has recent records: top-aligned compact layout with recent list
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(60.dp))

                Text(
                    text = "MD",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "轻量级 Markdown 查看器",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "打开文件",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // "最近打开" section header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "最近打开",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToHistory) {
                        Text("查看全部")
                    }
                }

                // Recent file list items
                recentRecords.forEachIndexed { index, record ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRecord(record) }
                    ) {
                        HistoryItem(record = record)
                    }
                    if (index < recentRecords.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
```

Note: `Box` wrapping with `clickable` ensures ripple covers the full item width including padding.

- [ ] **Step 3: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt
git commit -m "feat(home): add recent files list with two-branch layout"
```

---

### Task 3: Wire data and callbacks in AppNavigation

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt:100-112`

- [ ] **Step 1: Update Routes.HOME composable block**

Replace lines 100-112 (the `composable(Routes.HOME)` block) with:

```kotlin
        composable(Routes.HOME) {
            val historyRecords by historyViewModel.historyRecords.collectAsState()
            HomeScreen(
                onOpenFile = {
                    filePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "application/pdf"))
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onNavigateToHistory = {
                    navController.navigate(Routes.HISTORY)
                },
                recentRecords = historyRecords.take(3),
                onOpenRecord = { record ->
                    val uri = Uri.parse(record.uri)
                    openedFromHistory = true
                    markdownViewModel.loadFile(uri, persisted = true)
                    navController.navigate(Routes.VIEWER) {
                        popUpTo(Routes.HOME) { inclusive = false }
                    }
                }
            )
        }
```

- [ ] **Step 2: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt
git commit -m "feat(home): wire recent files data and open-record callback"
```

---

### Task 4: Final verification

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Verify APK output**

Run: `ls -la app/build/outputs/apk/debug/app-debug.apk`
Expected: File exists with recent timestamp
