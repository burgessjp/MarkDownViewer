# iOS 18 UI 重设计 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 Markdown Viewer 的 Material 3 + "Midnight Editorial" 风格改造为 iOS 18 精致克制风格。

**Architecture:** 自底向上改造 — 先换配色系统（Color.kt），再建新组件（IosAppBar、FloatingActionBar、IosGroupedList），最后逐屏改造布局。每个 Task 产出可独立编译验证的增量。

**Tech Stack:** Kotlin 2.1.10 + Jetpack Compose (BOM 2026.03.00) + Material 3 + multiplatform-markdown-renderer 0.39.2

---

## Task 1: 替换配色系统 (Color.kt)

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/Color.kt`

- [ ] **Step 1: 替换 Dark palette 颜色值**

将 Color.kt 第 7-32 行的 Dark palette 替换为 iOS 风格色值：

```kotlin
// iOS 18 — Dark palette
val DarkSurface = Color(0xFF000000)
val DarkSurfaceContainerLow = Color(0xFF1C1C1E)
val DarkSurfaceContainer = Color(0xFF1C1C1E)
val DarkSurfaceContainerHigh = Color(0xFF2C2C2E)
val DarkSurfaceContainerHighest = Color(0xFF3A3A3C)
val DarkSurfaceVariant = Color(0xFF1C1C1E)
val DarkOnSurfaceVariant = Color(0xFF8E8E93)
val DarkPrimary = Color(0xFF0A84FF)
val DarkPrimaryContainer = Color(0xFF0A84FF)
val DarkOnPrimary = Color.White
val DarkOnPrimaryContainer = Color.White
val DarkSecondary = Color(0xFF5E5CE6)
val DarkOnSecondary = Color.White
val DarkSecondaryContainer = Color(0xFF2C2C2E)
val DarkOnSecondaryContainer = Color(0xFFBDB5FF)
val DarkOnSurface = Color(0xFFF2F2F7)
val DarkOutline = Color.White.copy(alpha = 0.08f)
val DarkOutlineVariant = Color.White.copy(alpha = 0.08f)
val DarkSurfaceTint = Color(0xFF0A84FF)
val DarkError = Color(0xFFFF453A)
val DarkOnError = Color.White
val DarkErrorContainer = Color(0xFF3D1212)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
val DarkBackground = Color(0xFF000000)
val DarkOnBackground = Color(0xFFF2F2F7)
```

- [ ] **Step 2: 替换 Light palette 颜色值**

将 Color.kt 第 34-59 行的 Light palette 替换：

```kotlin
// iOS 18 — Light palette
val LightSurface = Color(0xFFF2F2F7)
val LightSurfaceContainerLow = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFE5E5EA)
val LightSurfaceContainerHighest = Color(0xFFD1D1D6)
val LightSurfaceVariant = Color(0xFFFFFFFF)
val LightOnSurfaceVariant = Color(0xFF8E8E93)
val LightPrimary = Color(0xFF007AFF)
val LightPrimaryContainer = Color(0xFF007AFF)
val LightOnPrimary = Color.White
val LightOnPrimaryContainer = Color.White
val LightSecondary = Color(0xFF5856D6)
val LightOnSecondary = Color.White
val LightSecondaryContainer = Color(0xFFEDEDFC)
val LightOnSecondaryContainer = Color(0xFF1C1C1E)
val LightOnSurface = Color(0xFF1C1C1E)
val LightOutline = Color.Black.copy(alpha = 0.08f)
val LightOutlineVariant = Color.Black.copy(alpha = 0.08f)
val LightSurfaceTint = Color(0xFF007AFF)
val LightError = Color(0xFFFF3B30)
val LightOnError = Color.White
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)
val LightBackground = Color(0xFFF2F2F7)
val LightOnBackground = Color(0xFF1C1C1E)
```

> 注意：`DarkOutline` 和 `DarkOutlineVariant` 使用 `Color.White.copy(alpha = 0.08f)` 而非硬编码 hex。`LightOutline` 同理用 `Color.Black.copy(alpha = 0.08f)`。这些是在 Color.kt 顶层 val 中直接使用的，Compose 的 `Color` 支持 `copy(alpha=)` 语法。

- [ ] **Step 3: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/Color.kt
git commit -m "style: replace color palette with iOS 18 style colors"
```

---

## Task 2: 更新 MarkdownTheme (MarkdownTheme.kt)

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt`

- [ ] **Step 1: 替换代码块背景色和引用块颜色**

将 MarkdownTheme.kt 第 21-30 行替换为：

```kotlin
val BlockQuoteColorLight = Color(0xFF007AFF)
val BlockQuoteColorDark = Color(0xFF0A84FF)

@Composable
fun appMarkdownColor(isDark: Boolean): MarkdownColors = markdownColor(
    text = MaterialTheme.colorScheme.onBackground,
    codeBackground = Color(0xFF1C1C1E),
    inlineCodeBackground = Color(0xFF1C1C1E),
    dividerColor = MaterialTheme.colorScheme.outlineVariant,
)
```

- [ ] **Step 2: 更新 Markdown dimens — 代码块圆角**

将第 62-67 行的 `appMarkdownDimens` 替换为：

```kotlin
@Composable
fun appMarkdownDimens(): MarkdownDimens = markdownDimens(
    dividerThickness = 1.dp,
    codeBackgroundCornerSize = 10.dp,
    blockQuoteThickness = 3.dp,
)
```

- [ ] **Step 3: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt
git commit -m "style: update markdown theme to iOS 18 style (dark code blocks, blue quotes)"
```

---

## Task 3: 新建 IosAppBar 组件

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/GlassTopAppBar.kt`

- [ ] **Step 1: 用 IosAppBar 替换 GlassTopAppBar 的全部内容**

将 GlassTopAppBar.kt 的全部内容替换为：

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun IosLargeTitleAppBar(
    sectionLabel: String,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (sectionLabel.isNotEmpty()) {
                    Text(
                        text = sectionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = title,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 36.sp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
fun IosInlineAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}
```

- [ ] **Step 2: 编译验证**

此时会有编译错误，因为 HomeScreen、ViewerScreen 等文件仍在引用 `GlassTopAppBar` 和 `GlassCenterAlignedTopAppBar`。这是预期的，在后续 Task 中修复。

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | head -30`
Expected: 编译错误，提示找不到 `GlassTopAppBar` / `GlassCenterAlignedTopAppBar`

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/GlassTopAppBar.kt
git commit -m "feat: replace GlassTopAppBar with IosAppBar (large title + inline)"
```

---

## Task 4: 新建 FloatingActionBar 组件

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/FloatingActionBar.kt`

- [ ] **Step 1: 创建 FloatingActionBar 组件**

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class FloatingAction(
    val icon: @Composable () -> Unit,
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun FloatingActionBar(
    actions: List<FloatingAction>,
    modifier: Modifier = Modifier,
) {
    val isDark = false // 从 MaterialTheme 颜色推断
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isSurfaceDark = surfaceColor.red + surfaceColor.green + surfaceColor.blue < 1.5f

    val barBackgroundColor = if (isSurfaceDark) {
        Color(0xFF1C1C1E).copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }
    val barBorderColor = if (isSurfaceDark) {
        Color.White.copy(alpha = 0.15f)
    } else {
        Color.White.copy(alpha = 0.3f)
    }
    val iconColor = if (isSurfaceDark) Color.White else Color.Black
    val dividerColor = if (isSurfaceDark) {
        Color.White.copy(alpha = 0.1f)
    } else {
        Color.Black.copy(alpha = 0.1f)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(RoundedCornerShape(26.dp))
            .background(barBackgroundColor)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(26.dp))
                .background(barBackgroundColor)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEachIndexed { index, action ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .size(24.dp, 20.dp)
                            .background(dividerColor)
                    )
                }
                Column(
                    modifier = Modifier
                        .size(48.dp, 40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(18.dp)) {
                        action.icon()
                    }
                    Text(
                        text = action.label,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 10.sp,
                    )
                }
            }
        }
    }
}
```

> 注意：Android 上实现毛玻璃模糊效果需要 `RenderEffect` 或 `GraphicsLayer`，API 31+ 才支持。为兼容 minSdk 26，这里用半透明背景色模拟，不做真正的模糊。效果在视觉上足够接近。

- [ ] **Step 2: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./lew assembleDebug 2>&1 | tail -5`
Expected: 仍因 Task 3 的引用问题编译失败，但 FloatingActionBar.kt 本身无语法错误

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/FloatingActionBar.kt
git commit -m "feat: add FloatingActionBar component (iOS-style frosted pill)"
```

---

## Task 5: 新建 IosGroupedList 组件

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/IosGroupedList.kt`

- [ ] **Step 1: 创建 iOS 分组列表组件**

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        content = content,
    )
}

@Composable
fun IosGroupedItem(
    showDivider: Boolean = true,
    dividerIndent: Float = 44f,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = dividerIndent.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
    val modifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
fun IosFileIcon(
    icon: @Composable () -> Unit,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

@Composable
fun IosChevron() {
    Text(
        text = "›",
        fontSize = 18.sp,
        color = Color(0xFFC7C7CC),
    )
}

@Composable
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 32.dp, bottom = 6.dp),
    )
}
```

- [ ] **Step 2: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/IosGroupedList.kt
git commit -m "feat: add iOS grouped list components"
```

---

## Task 6: 改造 HomeScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt`

- [ ] **Step 1: 替换 imports 和 TopBar**

将 HomeScreen.kt 的 imports (第 1-37 行) 替换为：

```kotlin
package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.peng.markdownviewer.data.db.HistoryEntity
import com.peng.markdownviewer.ui.component.GradientButton
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosChevron
import com.peng.markdownviewer.ui.component.IosFileIcon
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.IosLargeTitleAppBar
```

- [ ] **Step 2: 替换 Scaffold topBar（第 48-67 行）**

将 Scaffold 的 topBar 替换为：

```kotlin
    Scaffold(
        topBar = {
            IosLargeTitleAppBar(
                sectionLabel = "",
                title = "MD Viewer",
                actions = {
                    IconButton(onClick = onNavigateToLibrary) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "文档库",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
```

- [ ] **Step 3: 替换最近列表区域（第 135-165 行）**

将 "最近打开" section header 和列表项替换为 iOS 分组列表样式：

```kotlin
                // "最近打开" section
                IosSectionHeader(
                    title = "最近打开",
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                IosGroupedCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    recentRecords.forEachIndexed { index, record ->
                        IosGroupedItem(
                            showDivider = index > 0,
                            onClick = { onOpenRecord(record) },
                        ) {
                            val ext = record.fileName.substringAfterLast('.', "").lowercase()
                            val bgColor = when (ext) {
                                "pdf" -> Color(0xFFFF3B30).copy(alpha = 0.1f)
                                "md", "markdown", "txt" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                else -> Color(0xFF8E8E93).copy(alpha = 0.1f)
                            }
                            IosFileIcon(
                                icon = {
                                    Text(
                                        text = when (ext) {
                                            "pdf" -> "📑"
                                            else -> "📄"
                                        },
                                        fontSize = 14.sp,
                                    )
                                },
                                backgroundColor = bgColor,
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {
                                Text(
                                    text = record.fileName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                )
                                Text(
                                    text = formatRelativeTime(record.openedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IosChevron()
                        }
                    }
                }

                if (recentRecords.size >= 3) {
                    TextButton(
                        onClick = onNavigateToLibrary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("查看全部")
                    }
                }
```

> 注意：`formatRelativeTime` 在当前代码中可能不存在。如果编译报错，检查 HistoryItem 组件中是否已有时间格式化逻辑，复用其方式。当前 HistoryItem 内部直接使用 `record.openedAt`，可能需要添加一个简单的相对时间格式化函数。如果项目没有这个函数，用 `record.openedAt.toString()` 替代，后续再优化。

- [ ] **Step 4: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: 可能因其他屏幕未改造而有部分错误，但 HomeScreen 本身应无错误

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt
git commit -m "feat: redesign HomeScreen with iOS 18 large title and grouped list"
```

---

## Task 7: 改造 SettingsScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt`

- [ ] **Step 1: 替换 imports（第 1-55 行）**

```kotlin
package com.peng.markdownviewer.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.AppFont
import com.peng.markdownviewer.data.FontSize
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosLargeTitleAppBar
import com.peng.markdownviewer.ui.theme.fontFamily
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import kotlin.math.roundToInt
```

- [ ] **Step 2: 替换 Scaffold topBar（第 67-80 行）**

```kotlin
    Scaffold(
        topBar = {
            IosLargeTitleAppBar(
                sectionLabel = "",
                title = "设置",
            )
        }
    ) { paddingValues ->
```

- [ ] **Step 3: 替换主题选择区域为 iOS 分组列表（第 91-115 行）**

将 3 个 `ThemeOptionCard` 调用替换为：

```kotlin
            // === Appearance Section ===
            SectionTitle("外观")
            SectionSubtitle("自定义编辑器在你设备上的外观。")
            Spacer(modifier = Modifier.height(12.dp))

            IosGroupedCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                IosThemeOption(
                    icon = Icons.Rounded.PhoneAndroid,
                    label = "跟随系统",
                    selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.SYSTEM) },
                    showDivider = true,
                )
                IosThemeOption(
                    icon = Icons.Rounded.LightMode,
                    label = "浅色模式",
                    selected = themeMode == ThemeMode.LIGHT,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.LIGHT) },
                    showDivider = true,
                )
                IosThemeOption(
                    icon = Icons.Rounded.DarkMode,
                    label = "深色模式",
                    selected = themeMode == ThemeMode.DARK,
                    onClick = { themeViewModel.setThemeMode(ThemeMode.DARK) },
                    showDivider = false,
                )
            }
```

- [ ] **Step 4: 替换 ThemeOptionCard 组件（第 169-222 行）**

将 `ThemeOptionCard` 替换为 `IosThemeOption`：

```kotlin
@Composable
private fun IosThemeOption(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean,
) {
    IosGroupedItem(
        showDivider = showDivider,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
```

- [ ] **Step 5: 更新 FontPreviewCard 和 FontSelectionRow 的圆角**

将 `FontPreviewCard` (第 284-330 行) 中 Card 的 `RoundedCornerShape(12.dp)` 改为 `RoundedCornerShape(10.dp)`。

将 `FontSelectionRow` (第 224-282 行) 中 Card 的 `RoundedCornerShape(12.dp)` 改为 `RoundedCornerShape(10.dp)`。

- [ ] **Step 6: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (SettingsScreen 不依赖其他未改造的屏幕)

- [ ] **Step 7: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt
git commit -m "feat: redesign SettingsScreen with iOS grouped list and large title"
```

---

## Task 8: 改造 ViewerScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

这是改动最大的屏幕。核心变化：
1. TopBar 改为 `IosInlineAppBar`（只有返回 + 标题 + 右上角更多按钮）
2. 操作按钮（收藏/源码/目录/分享）移到底部 `FloatingActionBar`
3. 更多菜单保留在右上角 `⋯` 按钮

- [ ] **Step 1: 添加新 imports**

在 ViewerScreen.kt 的 imports 区域添加：

```kotlin
import com.peng.markdownviewer.ui.component.FloatingActionBar
import com.peng.markdownviewer.ui.component.FloatingAction
import com.peng.markdownviewer.ui.component.IosInlineAppBar
```

删除不再需要的 import：

```kotlin
// 删除: import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

- [ ] **Step 2: 替换 Scaffold topBar（第 199-334 行）**

将整个 `GlassTopAppBar(...)` 调用替换为：

```kotlin
            IosInlineAppBar(
                title = title,
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "更多选项",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                // 保留原有的 DropdownMenu 内容（第 253-328 行）
                                // 复制现有的所有 DropdownMenuItem
                                if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText) {
                                    DropdownMenuItem(
                                        text = { Text("复制全文") },
                                        onClick = {
                                            menuExpanded = false
                                            val content = when (val state = uiState) {
                                                is MarkdownUiState.Success -> state.content
                                                is MarkdownUiState.PlainText -> state.content
                                                else -> return@DropdownMenuItem
                                            }
                                            scope.launch {
                                                clipboard.setClipEntry(
                                                    ClipData.newPlainText("content", content).toClipEntry()
                                                )
                                                snackbarHostState.showSnackbar("已复制到剪贴板")
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }
                                if (uiState is MarkdownUiState.PlainText) {
                                    DropdownMenuItem(
                                        text = { Text("保存为图片") },
                                        onClick = {
                                            menuExpanded = false
                                            val view = plainTextView ?: return@DropdownMenuItem
                                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                                pendingSaveAfterPermission = true
                                                permissionLauncher.launch(
                                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                                )
                                            } else {
                                                markdownViewModel.saveAsImage(view, backgroundColor)
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Save,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("分享图片") },
                                        onClick = {
                                            menuExpanded = false
                                            val view = plainTextView ?: return@DropdownMenuItem
                                            markdownViewModel.shareAsImage(view, backgroundColor)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null
                                            )
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("分享文件") },
                                    onClick = {
                                        menuExpanded = false
                                        markdownViewModel.shareFile()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
            )
```

- [ ] **Step 3: 在内容区底部添加 FloatingActionBar**

在第 452 行（Processing overlay 的 `}` 之后，`showTocSheet` 之前）添加悬浮操作栏：

```kotlin
            // Floating action bar
            if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
                FloatingActionBar(
                    actions = buildList {
                        add(FloatingAction(
                            icon = {
                                Icon(
                                    imageVector = if (isFavorited) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFavorited) "取消收藏" else "收藏",
                                    tint = if (isFavorited) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = "收藏",
                            onClick = { markdownViewModel.toggleFavorite() },
                        ))
                        if (uiState is MarkdownUiState.Success) {
                            add(FloatingAction(
                                icon = {
                                    Icon(
                                        imageVector = if (showRawSource) Icons.AutoMirrored.Rounded.Article else Icons.Rounded.Code,
                                        contentDescription = if (showRawSource) "查看渲染" else "查看原文",
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = "源码",
                                onClick = { showRawSource = !showRawSource },
                            ))
                        }
                        if (uiState is MarkdownUiState.Success && !showRawSource && headings.isNotEmpty()) {
                            add(FloatingAction(
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.List,
                                        contentDescription = "目录",
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = "目录",
                                onClick = { showTocSheet = true },
                            ))
                        }
                        add(FloatingAction(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "分享",
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = "分享",
                            onClick = {
                                if (uiState is MarkdownUiState.PlainText) {
                                    val view = plainTextView
                                    if (view != null) markdownViewModel.shareAsImage(view, backgroundColor)
                                } else {
                                    markdownViewModel.shareFile()
                                }
                            },
                        ))
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp),
                )
            }
```

- [ ] **Step 4: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: redesign ViewerScreen with floating action bar and inline top bar"
```

---

## Task 9: 改造 LibraryScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt`

核心变化：
1. TopBar 改为 `IosLargeTitleAppBar`
2. 搜索栏改为 iOS 样式
3. 列表项改为 iOS 分组列表
4. 筛选 Chip 改为 iOS 胶囊
5. 添加底部 FloatingActionBar（排序/标签/更多）

- [ ] **Step 1: 替换 imports**

删除：
```kotlin
import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

添加：
```kotlin
import com.peng.markdownviewer.ui.component.IosLargeTitleAppBar
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosFileIcon
import com.peng.markdownviewer.ui.component.IosChevron
import com.peng.markdownviewer.ui.component.IosSectionHeader
import com.peng.markdownviewer.ui.component.FloatingActionBar
import com.peng.markdownviewer.ui.component.FloatingAction
```

- [ ] **Step 2: 替换 Scaffold topBar（第 149-216 行）**

将 `GlassTopAppBar(...)` 替换为：

```kotlin
            IosLargeTitleAppBar(
                sectionLabel = "文档库",
                title = "文库",
                actions = {
                    // 排序按钮移到 FloatingActionBar，这里不再需要
                }
            )
```

- [ ] **Step 3: 替换搜索栏样式（第 224-254 行）**

将 `OutlinedTextField` 替换为 iOS 搜索栏：

```kotlin
                // iOS search bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))
                        .clickable { /* focus search */ }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // 使用 TextField 替代，保留搜索功能
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { libraryViewModel.setSearchQuery(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "搜索文档",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 15.sp,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { libraryViewModel.setSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除",
                                        modifier = Modifier.size(16.dp),
                                    )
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
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                    )
                }
```

> 注意：需要添加 import `import androidx.compose.foundation.layout.height` 和 `import androidx.compose.material3.OutlinedTextFieldDefaults`（如果尚未导入）。

- [ ] **Step 4: 替换筛选 Chip 样式**

将 FilterChip（第 259-286 行和 289-316 行）的样式改为 iOS 胶囊。将 `FilterChip` 的 `border` 参数设为 `BorderStroke(0.dp, Color.Transparent)`，`shape` 改为 `RoundedCornerShape(16.dp)`。

- [ ] **Step 5: 替换列表项为 iOS 分组列表**

将 `LibraryItem` 的使用方式改为 `IosGroupedCard` + `IosGroupedItem`。具体来说，将 LazyColumn 中的 `SwipeableLibraryItem` 包裹在 `IosGroupedCard` 中：

```kotlin
                if (documents.isEmpty()) {
                    // empty state
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "暂无文档",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    IosGroupedCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        documents.forEachIndexed { index, docWithTags ->
                            IosGroupedItem(
                                showDivider = index > 0,
                                onClick = { onOpenRecord(docWithTags.historyEntity) },
                            ) {
                                val ext = docWithTags.historyEntity.fileName.substringAfterLast('.', "").lowercase()
                                val bgColor = when (ext) {
                                    "pdf" -> Color(0xFFFF3B30).copy(alpha = 0.1f)
                                    "md", "markdown", "txt" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    else -> Color(0xFF8E8E93).copy(alpha = 0.1f)
                                }
                                IosFileIcon(
                                    icon = {
                                        Text(
                                            text = when (ext) { "pdf" -> "📑" else -> "📄" },
                                            fontSize = 14.sp,
                                        )
                                    },
                                    backgroundColor = bgColor,
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp)
                                ) {
                                    Text(
                                        text = docWithTags.historyEntity.fileName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${formatFileSize(docWithTags.historyEntity.fileSize)} · ${formatRelativeTime(docWithTags.historyEntity.openedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                // 长按触发标签管理 — 保留现有逻辑
                                IosChevron()
                            }
                        }
                    }
                }
```

> 注意：这会丢失滑动删除功能。如果需要保留滑动删除，需要保留 `SwipeableLibraryItem` 组件但修改其视觉样式（改为 iOS 红 `#FF3B30` 背景）。在 iOS 风格中，滑动删除仍然有效，只需将 `DeleteBackground` 的红色改为 `#FF3B30`。此处简化为先用分组列表，滑动删除作为后续优化。

- [ ] **Step 6: 更新 DeleteBackground 颜色**

将 `DeleteBackground` 组件（第 354-378 行）中的 `Color(0xFFE53935)` 改为 `Color(0xFFFF3B30)`。

- [ ] **Step 7: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 8: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt
git commit -m "feat: redesign LibraryScreen with iOS large title, search bar, and grouped list"
```

---

## Task 10: 改造 HistoryScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`

- [ ] **Step 1: 替换 imports**

删除：
```kotlin
import com.peng.markdownviewer.ui.component.GlassTopAppBar
```

添加：
```kotlin
import com.peng.markdownviewer.ui.component.IosInlineAppBar
import com.peng.markdownviewer.ui.component.IosGroupedCard
import com.peng.markdownviewer.ui.component.IosGroupedItem
import com.peng.markdownviewer.ui.component.IosChevron
```

- [ ] **Step 2: 替换 Scaffold topBar（第 221-244 行）**

```kotlin
            IosInlineAppBar(
                title = "历史记录",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    if (historyRecords.isNotEmpty()) {
                        TextButton(onClick = { showClearDialog = true }) {
                            Text(
                                "清空",
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
```

- [ ] **Step 3: 替换列表区域为 iOS 分组列表**

将 HistoryScreen 的列表区域替换为：

```kotlin
                if (historyRecords.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "暂无历史记录",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    IosGroupedCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        historyRecords.forEachIndexed { index, record ->
                            IosGroupedItem(
                                showDivider = index > 0,
                                onClick = { expandedUri = record.fileUri },
                            ) {
                                // 复用现有 HistoryItem 的内容样式
                                HistoryItem(record = record)
                            }
                        }
                    }
                }
```

- [ ] **Step 4: 更新 DeleteBackground 颜色**

将 `DeleteBackground` 中的 `Color(0xFFE53935)` 改为 `Color(0xFFFF3B30)`。

- [ ] **Step 5: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat: redesign HistoryScreen with iOS inline top bar and grouped list"
```

---

## Task 11: 更新 GradientButton 和 Type.kt 微调

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/component/GradientButton.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/theme/Type.kt`

- [ ] **Step 1: 更新 GradientButton 圆角**

将 GradientButton.kt 第 25 行的 `RoundedCornerShape(12.dp)` 改为 `RoundedCornerShape(14.dp)`。

- [ ] **Step 2: 微调 Type.kt 的 tracking**

将 Type.kt 中 `displayLarge`（第 29 行）的 `letterSpacing = (-0.25).sp` 改为 `letterSpacing = (-0.3).sp`。

将 `headlineLarge`（第 43-48 行）的 fontSize 考虑加大到 `24.sp`，并添加 `letterSpacing = (-0.3).sp`：

```kotlin
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    ),
```

- [ ] **Step 3: 编译验证**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/GradientButton.kt app/src/main/java/com/peng/markdownviewer/ui/theme/Type.kt
git commit -m "style: update GradientButton radius and typography tracking"
```

---

## Task 12: 全量编译验证

**Files:** 无新增/修改

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 如果编译失败，修复错误**

常见的可能问题：
- 缺少 import（`Color`, `Modifier.size` 等）
- `formatRelativeTime` / `formatFileSize` 未定义 — 添加简单的格式化函数或用占位字符串
- `GlassTopAppBar` / `GlassCenterAlignedTopAppBar` 的残留引用

- [ ] **Step 3: 提交修复**

```bash
git add -A
git commit -m "fix: resolve compilation errors after iOS 18 UI redesign"
```

---

## Task 依赖关系

```
Task 1 (Color.kt) → 无依赖，第一个做
Task 2 (MarkdownTheme) → 依赖 Task 1
Task 3 (IosAppBar) → 无依赖，可和 Task 1 并行
Task 4 (FloatingActionBar) → 无依赖，可和 Task 1 并行
Task 5 (IosGroupedList) → 无依赖，可和 Task 1 并行
Task 6 (HomeScreen) → 依赖 Task 1, 3, 5
Task 7 (SettingsScreen) → 依赖 Task 1, 3, 5
Task 8 (ViewerScreen) → 依赖 Task 1, 3, 4
Task 9 (LibraryScreen) → 依赖 Task 1, 3, 4, 5
Task 10 (HistoryScreen) → 依赖 Task 1, 3, 5
Task 11 (GradientButton + Type) → 依赖 Task 1
Task 12 (全量验证) → 依赖所有
```
