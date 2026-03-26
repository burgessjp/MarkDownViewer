# Midnight Editorial Theme Redesign Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rewrite the app's visual theme from Telegram-style to "Midnight Editorial" — pitch black dark mode, tonal layering, glassmorphism, gradient buttons, rounded icons.

**Architecture:** Bottom-up approach: Color.kt first (foundation), then new components (GlassTopAppBar, GradientButton), then MarkdownTheme, then each Screen. Each task is independently buildable.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, RenderEffect (API 31+)

**Spec:** `docs/superpowers/specs/2026-03-26-midnight-editorial-theme-design.md`

---

## Chunk 1: Foundation (Color + Theme + Components)

### Task 1: Rewrite Color.kt with Midnight Editorial palette

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/Color.kt`

- [ ] **Step 1: Replace entire Color.kt content**

Replace the full file with:

```kotlin
package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Midnight Editorial — Dark palette
val DarkSurface = Color(0xFF0E0E0E)
val DarkSurfaceContainerLow = Color(0xFF131313)
val DarkSurfaceContainer = Color(0xFF1A1A1A)
val DarkSurfaceContainerHigh = Color(0xFF212121)
val DarkSurfaceContainerHighest = Color(0xFF262626)
val DarkSurfaceVariant = Color(0xFF262626)
val DarkOnSurfaceVariant = Color(0xFFADAAAA)
val DarkPrimary = Color(0xFF5FB6EF)
val DarkPrimaryContainer = Color(0xFF50A9E0)
val DarkOnPrimary = Color.White
val DarkOnPrimaryContainer = Color.White
val DarkSecondary = Color(0xFF49ACFF)
val DarkOnSecondary = Color.White
val DarkSecondaryContainer = Color(0xFF1A3A5C)
val DarkOnSecondaryContainer = Color(0xFFC8E6FF)
val DarkOnSurface = Color(0xFFE8E6E3)
val DarkOutline = Color(0xFF3A3A3A)
val DarkOutlineVariant = Color(0xFF2A2A2A)
val DarkSurfaceTint = Color(0xFF5FB6EF)
val DarkError = Color(0xFFFF6B6B)
val DarkOnError = Color.White
val DarkErrorContainer = Color(0xFF3D1212)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
val DarkBackground = Color(0xFF0E0E0E)
val DarkOnBackground = Color(0xFFE8E6E3)

// Midnight Editorial — Light palette (symmetric flip)
val LightSurface = Color(0xFFFAFAFA)
val LightSurfaceContainerLow = Color(0xFFF5F5F5)
val LightSurfaceContainer = Color(0xFFEFEFEF)
val LightSurfaceContainerHigh = Color(0xFFE8E8E8)
val LightSurfaceContainerHighest = Color(0xFFE0E0E0)
val LightSurfaceVariant = Color(0xFFE8E8E8)
val LightOnSurfaceVariant = Color(0xFF6B6B6B)
val LightPrimary = Color(0xFF2A8FCC)
val LightPrimaryContainer = Color(0xFF2483BC)
val LightOnPrimary = Color.White
val LightOnPrimaryContainer = Color.White
val LightSecondary = Color(0xFF1A7AB5)
val LightOnSecondary = Color.White
val LightSecondaryContainer = Color(0xFFD0EAFF)
val LightOnSecondaryContainer = Color(0xFF0E1D2A)
val LightOnSurface = Color(0xFF1A1A1A)
val LightOutline = Color(0xFFD0D0D0)
val LightOutlineVariant = Color(0xFFE0E0E0)
val LightSurfaceTint = Color(0xFF2A8FCC)
val LightError = Color(0xFFD32F2F)
val LightOnError = Color.White
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)
val LightBackground = Color(0xFFFAFAFA)
val LightOnBackground = Color(0xFF1A1A1A)

val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceTint = DarkSurfaceTint,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    surfaceTint = LightSurfaceTint,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)
```

- [ ] **Step 2: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/Color.kt
git commit -m "feat(theme): rewrite color palette to Midnight Editorial"
```

---

### Task 2: Update MarkdownTheme.kt

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt:21-22,27-28,55`

- [ ] **Step 1: Update BlockQuoteColor constants**

Change lines 21-22 from:
```kotlin
val BlockQuoteColorLight = Color(0xFF2AABEE)
val BlockQuoteColorDark = Color(0xFF6EC6F5)
```
to:
```kotlin
val BlockQuoteColorLight = Color(0xFF2A8FCC)
val BlockQuoteColorDark = Color(0xFF5FB6EF)
```

- [ ] **Step 2: Update code block backgrounds**

Change lines 27-28 from:
```kotlin
    codeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
    inlineCodeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
```
to:
```kotlin
    codeBackground = if (isDark) Color.Black else Color(0xFFF0F0F0),
    inlineCodeBackground = if (isDark) Color.Black else Color(0xFFF0F0F0),
```

- [ ] **Step 3: Update block padding for editorial spacing**

Change line 55 from:
```kotlin
    block = 4.dp,
```
to:
```kotlin
    block = 16.dp,
```

- [ ] **Step 4: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt
git commit -m "feat(theme): update markdown theme for Midnight Editorial"
```

---

### Task 3: Create GradientButton component

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/GradientButton.kt`

- [ ] **Step 1: Create GradientButton.kt**

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
        ),
        start = Offset(0f, Float.POSITIVE_INFINITY),
        end = Offset(Float.POSITIVE_INFINITY, 0f),
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(gradient)
            .clickable(onClick = onClick)
            .padding(horizontal = 32.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
        )
    }
}
```

- [ ] **Step 2: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/GradientButton.kt
git commit -m "feat(theme): add GradientButton component with 135° gradient"
```

---

### Task 4: Create GlassTopAppBar component

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/GlassTopAppBar.kt`

- [ ] **Step 1: Create GlassTopAppBar.kt**

```kotlin
package com.peng.markdownviewer.ui.component

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun glassBackground(): Modifier {
    val glassColor = MaterialTheme.colorScheme.surfaceVariant
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .graphicsLayer {
                renderEffect = RenderEffect
                    .createBlurEffect(20f, 20f, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
            .background(glassColor.copy(alpha = 0.6f))
    } else {
        Modifier.background(glassColor.copy(alpha = 0.9f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(glassBackground())
    ) {
        TopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassCenterAlignedTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(glassBackground())
    ) {
        CenterAlignedTopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}
```

- [ ] **Step 2: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/GlassTopAppBar.kt
git commit -m "feat(theme): add GlassTopAppBar with blur effect and API fallback"
```

---

## Chunk 2: Screen Adaptations

### Task 5: Update HomeScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt`

- [ ] **Step 1: Update imports**

Replace icon imports (lines 17-18):
```kotlin
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
```
with:
```kotlin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
```

Add new imports after existing ones:
```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.peng.markdownviewer.ui.component.GlassCenterAlignedTopAppBar
import com.peng.markdownviewer.ui.component.GradientButton
```

Remove the unused `Button` and `ButtonDefaults` imports (lines 19-20):
```kotlin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
```

Remove the unused `HorizontalDivider` import (line 23):
```kotlin
import androidx.compose.material3.HorizontalDivider
```

Remove the unused `TopAppBarDefaults` import (line 30):
```kotlin
import androidx.compose.material3.TopAppBarDefaults
```

- [ ] **Step 2: Replace TopAppBar with GlassCenterAlignedTopAppBar**

Replace lines 51-77 (the entire `topBar` content inside the Scaffold) with:
```kotlin
        topBar = {
            GlassCenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToHistory) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "历史记录"
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置"
                        )
                    }
                },
            )
        }
```

- [ ] **Step 3: Replace Button with GradientButton in both branches**

In the empty-state branch, replace lines 106-118 (the `Button` composable) with:
```kotlin
                GradientButton(
                    text = "打开文件",
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                )
```

In the has-records branch, replace lines 148-160 (the `Button` composable) with:
```kotlin
                GradientButton(
                    text = "打开文件",
                    onClick = onOpenFile,
                    modifier = Modifier.size(width = 200.dp, height = 48.dp),
                )
```

- [ ] **Step 4: Replace HorizontalDivider with card-style items in the recent list**

Replace lines 183-194 (the `recentRecords.forEachIndexed` block) with:
```kotlin
                recentRecords.forEach { record ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onOpenRecord(record) }
                    ) {
                        HistoryItem(record = record)
                    }
                }
```

- [ ] **Step 5: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt
git commit -m "feat(theme): apply Midnight Editorial to HomeScreen"
```

---

### Task 6: Update HistoryScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`

- [ ] **Step 1: Update imports**

Replace icon imports:
- `import androidx.compose.material.icons.automirrored.filled.ArrowBack` → `import androidx.compose.material.icons.automirrored.rounded.ArrowBack`
- `import androidx.compose.material.icons.filled.Delete` → `import androidx.compose.material.icons.rounded.DeleteOutline`

Remove unused import:
- `import androidx.compose.material3.HorizontalDivider`

Remove unused imports:
- `import androidx.compose.material3.TopAppBar`
- `import androidx.compose.material3.TopAppBarDefaults`

Add new imports:
```kotlin
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

- [ ] **Step 2: Update DeleteBackground icon**

In `DeleteBackground` (line 81), change:
```kotlin
                imageVector = Icons.Default.Delete,
```
to:
```kotlin
                imageVector = Icons.Rounded.DeleteOutline,
```

- [ ] **Step 3: Remove HorizontalDivider from SwipeableHistoryItem**

Delete line 179:
```kotlin
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
```

- [ ] **Step 4: Add card-style padding and background to LazyColumn items**

In the `HistoryScreen` composable, wrap the `SwipeableHistoryItem` call inside the `items` block. Replace lines 265-272:
```kotlin
                items(historyRecords, key = { it.id }) { record ->
                    SwipeableHistoryItem(
                        record = record,
                        onClick = { onOpenRecord(record) },
                        onDelete = onDeleteRecord,
                        expandedUri = expandedUri,
                        onExpandedChange = { expandedUri = it }
                    )
                }
```
with:
```kotlin
                items(historyRecords, key = { it.id }) { record ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        SwipeableHistoryItem(
                            record = record,
                            onClick = { onOpenRecord(record) },
                            onDelete = onDeleteRecord,
                            expandedUri = expandedUri,
                            onExpandedChange = { expandedUri = it }
                        )
                    }
                }
```

- [ ] **Step 5: Replace TopAppBar with GlassTopAppBar**

Replace lines 218-243 (the entire `TopAppBar` in `HistoryScreen`) with:
```kotlin
            GlassTopAppBar(
                title = { Text("历史记录") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (historyRecords.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "清空全部"
                            )
                        }
                    }
                },
            )
```

- [ ] **Step 6: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat(theme): apply Midnight Editorial to HistoryScreen"
```

---

### Task 7: Update ViewerScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Update imports**

Replace:
- `import androidx.compose.material.icons.automirrored.filled.ArrowBack` → `import androidx.compose.material.icons.automirrored.rounded.ArrowBack`
- `import androidx.compose.material.icons.automirrored.filled.Article` → `import androidx.compose.material.icons.automirrored.rounded.Article`
- `import androidx.compose.material.icons.automirrored.filled.List` → `import androidx.compose.material.icons.automirrored.rounded.List`
- `import androidx.compose.material.icons.filled.Code` → `import androidx.compose.material.icons.rounded.Code`
- `import androidx.compose.material.icons.filled.ContentCopy` → `import androidx.compose.material.icons.rounded.ContentCopy`
- `import androidx.compose.material.icons.filled.MoreVert` → `import androidx.compose.material.icons.rounded.MoreVert`
- `import androidx.compose.material.icons.filled.Save` → `import androidx.compose.material.icons.rounded.Save`
- `import androidx.compose.material.icons.filled.Share` → `import androidx.compose.material.icons.rounded.Share`
- `import androidx.compose.material.icons.automirrored.filled.Send` → `import androidx.compose.material.icons.automirrored.rounded.Send`

Remove unused imports:
- `import androidx.compose.material3.TopAppBar`
- `import androidx.compose.material3.TopAppBarDefaults`

Add new import:
```kotlin
import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

- [ ] **Step 2: Update hardcoded colors for PlainText**

Replace lines 113-114:
```kotlin
    val backgroundColor = if (isDark) Color.parseColor("#1A1A1A") else Color.WHITE
    val textColor = if (isDark) Color.parseColor("#E0E0E0") else Color.parseColor("#1A1A1A")
```
with:
```kotlin
    val backgroundColor = if (isDark) Color.parseColor("#0E0E0E") else Color.parseColor("#FAFAFA")
    val textColor = if (isDark) Color.parseColor("#E8E6E3") else Color.parseColor("#1A1A1A")
```

- [ ] **Step 3: Replace TopAppBar with GlassTopAppBar**

Replace lines 194-322 (the `TopAppBar(...)` call) with:
```kotlin
            GlassTopAppBar(
                title = {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    // ... keep existing action logic but replace icon references
                },
            )
```

Note: The actions block is complex. Replace ALL icon references within the actions block:
- `Icons.AutoMirrored.Filled.Article` → `Icons.AutoMirrored.Rounded.Article`
- `Icons.Default.Code` → `Icons.Rounded.Code`
- `Icons.AutoMirrored.Filled.List` → `Icons.AutoMirrored.Rounded.List`
- `Icons.Default.MoreVert` → `Icons.Rounded.MoreVert`
- `Icons.Default.ContentCopy` → `Icons.Rounded.ContentCopy`
- `Icons.Default.Save` → `Icons.Rounded.Save`
- `Icons.Default.Share` → `Icons.Rounded.Share`
- `Icons.AutoMirrored.Filled.Send` → `Icons.AutoMirrored.Rounded.Send`

And remove the `colors = TopAppBarDefaults.topAppBarColors(...)` parameter since GlassTopAppBar handles colors internally.

- [ ] **Step 4: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat(theme): apply Midnight Editorial to ViewerScreen"
```

---

### Task 8: Update SettingsScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt`

- [ ] **Step 1: Update imports**

Replace:
- `import androidx.compose.material.icons.automirrored.filled.ArrowBack` → `import androidx.compose.material.icons.automirrored.rounded.ArrowBack`

Remove unused imports:
- `import androidx.compose.material3.HorizontalDivider`
- `import androidx.compose.material3.TopAppBar`
- `import androidx.compose.material3.TopAppBarDefaults`

Add:
```kotlin
import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

- [ ] **Step 2: Replace TopAppBar with GlassTopAppBar**

Replace lines 52-66 (the `TopAppBar(...)` call) with:
```kotlin
            GlassTopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
            )
```

- [ ] **Step 3: Remove HorizontalDivider in theme options**

Replace lines 96-101 (the divider between theme radio options):
```kotlin
                    if (index < themeOptions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
```
with:
```kotlin
                    // No divider — No-Line Rule: visual separation via card background
```

- [ ] **Step 4: Verify build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt
git commit -m "feat(theme): apply Midnight Editorial to SettingsScreen"
```

---

### Task 9: Final clean build verification

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Verify APK output**

Run: `ls -la app/build/outputs/apk/debug/app-debug.apk`
Expected: File exists with recent timestamp
