# 迁移到 multiplatform-markdown-renderer 实现计划

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 Markdown 渲染从 Markwon 4.6.2 + Prism4j 迁移到 multiplatform-markdown-renderer (MMR) 0.39.2，实现纯 Compose 原生渲染。

**Architecture:** 移除所有 Markwon 相关依赖和代码（AndroidView 桥接、RecyclerView adapter、自定义插件），替换为 MMR 的 `Markdown()` Composable + 自定义组件覆盖。主题配置通过 MMR 的工厂函数（`markdownColor()`、`markdownTypography()`、`markdownPadding()`）集中管理。保存/分享为图片功能从 View 截图改为 Compose `GraphicsLayer` 截图。

**Tech Stack:** multiplatform-markdown-renderer-m3 0.39.2, multiplatform-markdown-renderer-code 0.39.2 (dev.snipme:highlights), Jetpack Compose, Material 3

**Spec:** `docs/superpowers/specs/2026-03-21-migrate-to-mmr-design.md`

---

## File Structure

### 新建文件
| 文件 | 职责 |
|------|------|
| `ui/theme/MarkdownTheme.kt` | MMR 的颜色、排版、间距、尺寸配置 |
| `ui/component/MarkdownContent.kt` | 核心 Markdown 渲染 Composable，替代 MarkdownView.kt |

### 修改文件
| 文件 | 变更内容 |
|------|----------|
| `gradle/libs.versions.toml` | 移除 Markwon/Prism4j 依赖，新增 MMR 依赖 |
| `app/build.gradle.kts` | 移除 kapt 插件，替换依赖声明 |
| `app/proguard-rules.pro` | 移除 Markwon/Prism4j 规则 |
| `ui/screen/ViewerScreen.kt` | 替换渲染调用，适配截图功能 |
| `viewmodel/MarkdownViewModel.kt` | 截图方法签名从 View 改为 Bitmap |
| `data/ShareRepository.kt` | 新增接收 Bitmap 的方法 |

### 删除文件
| 文件 | 说明 |
|------|------|
| `markdown/MarkwonProvider.kt` | Markwon 实例工厂 |
| `markdown/CodeBlockPlugin.kt` | 代码块插件 + CodeBlockEntry |
| `markdown/BlockQuotePlugin.kt` | 引用块插件 |
| `markdown/CustomTablePlugin.kt` | 表格插件 |
| `markdown/MarkdownSpacingDecoration.kt` | RecyclerView 间距装饰 |
| `markdown/PrismLanguages.java` | Prism4j 注解定义 |
| `ui/component/MarkdownView.kt` | AndroidView 桥接层 |
| `res/layout/item_code_block.xml` | 代码块 XML 布局 |
| `res/layout/item_markdown_text.xml` | 文本项 XML 布局 |

---

## Chunk 1: 依赖替换与构建配置

### Task 1: 更新 libs.versions.toml

**Files:**
- Modify: `gradle/libs.versions.toml`

- [ ] **Step 1: 移除 Markwon/Prism4j 版本和库声明，新增 MMR**

将 `gradle/libs.versions.toml` 修改为：

```toml
[versions]
agp = "9.1.0"
kotlin = "2.1.10"
composeBom = "2026.03.00"
activityCompose = "1.10.1"
lifecycleViewmodel = "2.9.0"
navigationCompose = "2.9.7"
datastore = "1.1.4"
mmr = "0.39.2"
coreKtx = "1.16.0"

[libraries]
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-material-icons = { group = "androidx.compose.material", name = "material-icons-extended" }
activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleViewmodel" }
lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycleViewmodel" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
mmr-m3 = { group = "com.mikepenz", name = "multiplatform-markdown-renderer-m3", version.ref = "mmr" }
mmr-code = { group = "com.mikepenz", name = "multiplatform-markdown-renderer-code", version.ref = "mmr" }
core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

注意：`legacy-kapt` 插件声明也一并移除。

- [ ] **Step 2: 验证变更正确**

目视确认：
- `markwon`、`prism4j` 版本号已移除
- 所有 `markwon-*`、`prism4j`、`prism4j-bundler` 库声明已移除
- `mmr-m3`、`mmr-code` 已新增
- `legacy-kapt` 插件已移除

---

### Task 2: 更新 build.gradle.kts

**Files:**
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: 移除 kapt 插件，替换依赖**

将 `app/build.gradle.kts` 修改为：

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
```

将 dependencies 块中 Markwon/Prism4j 部分替换为 MMR：

```kotlin
dependencies {
    // Compose BOM
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.material.icons)

    // Activity & Lifecycle
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    // Navigation
    implementation(libs.navigation.compose)

    // DataStore
    implementation(libs.datastore.preferences)

    // Markdown rendering (MMR)
    implementation(libs.mmr.m3)
    implementation(libs.mmr.code)

    // Core KTX
    implementation(libs.core.ktx)
}
```

保留 `configurations.all { exclude(...) }` — 先保守，后续验证再决定是否移除。

- [ ] **Step 2: 更新 proguard-rules.pro**

将 `app/proguard-rules.pro` 替换为：

```pro
# MMR uses pure Compose (no reflection), no special rules needed.
# Keep this file for future ProGuard rules if needed.
```

- [ ] **Step 3: 验证 Gradle sync 成功**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew --refresh-dependencies dependencies 2>&1 | tail -20`

Expected: Gradle sync 成功，能解析 `com.mikepenz:multiplatform-markdown-renderer-m3:0.39.2` 和 `com.mikepenz:multiplatform-markdown-renderer-code:0.39.2`

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/proguard-rules.pro
git commit -m "build: 替换 Markwon/Prism4j 依赖为 MMR 0.39.2"
```

---

## Chunk 2: 创建 Markdown 主题与渲染组件

### Task 3: 创建 MarkdownTheme.kt

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt`

- [ ] **Step 1: 编写 MarkdownTheme.kt**

```kotlin
package com.peng.markdownviewer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownColors
import com.mikepenz.markdown.model.MarkdownDimens
import com.mikepenz.markdown.model.MarkdownPadding
import com.mikepenz.markdown.model.MarkdownTypography
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.markdownPadding

// Telegram 风格的 Markdown 引用块颜色
val BlockQuoteColorLight = Color(0xFF2AABEE)
val BlockQuoteColorDark = Color(0xFF6EC6F5)

@Composable
fun appMarkdownColor(isDark: Boolean): MarkdownColors = markdownColor(
    text = MaterialTheme.colorScheme.onBackground,
    codeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
    inlineCodeBackground = if (isDark) Color(0xFF1E1E2E) else Color(0xFFF5F5F5),
    dividerColor = MaterialTheme.colorScheme.outlineVariant,
)

@Composable
fun appMarkdownTypography(baseFontSize: TextUnit = 16.sp): MarkdownTypography {
    val scale = baseFontSize / 16.sp
    return markdownTypography(
        h1 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp * scale,
            lineHeight = 36.sp * scale,
        ),
        h2 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp * scale,
            lineHeight = 32.sp * scale,
        ),
        h3 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp * scale,
            lineHeight = 28.sp * scale,
        ),
        h4 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp * scale,
            lineHeight = 26.sp * scale,
        ),
        h5 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp * scale,
            lineHeight = 24.sp * scale,
        ),
        h6 = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp * scale,
            lineHeight = 22.sp * scale,
        ),
        text = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
        code = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp * scale,
            lineHeight = 20.sp * scale,
        ),
        paragraph = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
        quote = TextStyle(
            fontFamily = SerifFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
        ordered = TextStyle(
            fontFamily = SerifFontFamily,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
        bullet = TextStyle(
            fontFamily = SerifFontFamily,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
        list = TextStyle(
            fontFamily = SerifFontFamily,
            fontSize = baseFontSize,
            lineHeight = baseFontSize * 1.5f,
        ),
    )
}

@Composable
fun appMarkdownPadding(): MarkdownPadding = markdownPadding(
    block = 4.dp,
    list = 4.dp,
    listItemTop = 4.dp,
    listItemBottom = 4.dp,
    listIndent = 8.dp,
)

@Composable
fun appMarkdownDimens(): MarkdownDimens = markdownDimens(
    dividerThickness = 1.dp,
    codeBackgroundCornerSize = 12.dp,
    blockQuoteThickness = 3.dp,
)
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/theme/MarkdownTheme.kt
git commit -m "feat: 添加 MMR Markdown 主题配置"
```

---

### Task 4: 创建 MarkdownContent.kt

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt`

- [ ] **Step 1: 编写 MarkdownContent.kt**

```kotlin
package com.peng.markdownviewer.ui.component

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.markdownComponents
import com.mikepenz.markdown.codefence.MarkdownHighlightedCodeBlock
import com.mikepenz.markdown.codefence.MarkdownHighlightedCodeFence
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.theme.appMarkdownColor
import com.peng.markdownviewer.ui.theme.appMarkdownDimens
import com.peng.markdownviewer.ui.theme.appMarkdownPadding
import com.peng.markdownviewer.ui.theme.appMarkdownTypography
import com.peng.markdownviewer.viewmodel.ThemeViewModel
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxThemes

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeViewModel = viewModel(),
) {
    val themeMode by themeViewModel.themeMode.collectAsState()
    val fontSize by themeViewModel.fontSize.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val highlightsBuilder = remember(isDark) {
        Highlights.Builder().theme(SyntaxThemes.atom(darkMode = isDark))
    }

    Markdown(
        content = markdown,
        modifier = modifier.padding(horizontal = 16.dp),
        colors = appMarkdownColor(isDark),
        typography = appMarkdownTypography(baseFontSize = fontSize.markdownSp.sp),
        padding = appMarkdownPadding(),
        dimens = appMarkdownDimens(),
        components = markdownComponents(
            codeFence = {
                MarkdownHighlightedCodeFence(
                    content = it.content,
                    node = it.node,
                    highlightsBuilder = highlightsBuilder,
                    showHeader = true,
                )
            },
            codeBlock = {
                MarkdownHighlightedCodeBlock(
                    content = it.content,
                    node = it.node,
                    highlightsBuilder = highlightsBuilder,
                    showHeader = true,
                )
            },
        ),
    )
}
```

注意：import 路径可能需要在编译时根据 MMR 的实际包结构调整。`MarkdownHighlightedCodeFence` 来自 `-code` 模块，确切 import 路径需要在 Gradle sync 后确认。

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownContent.kt
git commit -m "feat: 添加 MMR MarkdownContent 渲染组件"
```

---

## Chunk 3: 适配 ViewerScreen 与截图功能

### Task 5: 修改 ViewerScreen.kt — 替换渲染调用

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: 替换 MarkdownUiState.Success 分支**

将 ViewerScreen.kt 中第 252-258 行的：

```kotlin
is MarkdownUiState.Success -> {
    MarkdownView(
        markdown = state.content,
        modifier = Modifier.fillMaxSize(),
        onViewCreated = { view -> markdownView = view }
    )
}
```

替换为：

```kotlin
is MarkdownUiState.Success -> {
    MarkdownContent(
        markdown = state.content,
        modifier = Modifier.fillMaxSize(),
    )
}
```

- [ ] **Step 2: 更新 import**

移除：
```kotlin
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import com.peng.markdownviewer.ui.component.MarkdownView
import com.peng.markdownviewer.data.FontSize
```

新增：
```kotlin
import android.graphics.Bitmap
import com.peng.markdownviewer.ui.component.MarkdownContent
```

- [ ] **Step 3: 移除 backgroundColor/textColor 计算和 markdownView 状态**

移除第 80-81 行的：
```kotlin
val backgroundColor = if (isDark) Color.parseColor("#1A1A1A") else Color.WHITE
val textColor = if (isDark) Color.parseColor("#E0E0E0") else Color.parseColor("#1A1A1A")
```

以及第 88 行的：
```kotlin
var markdownView by remember { mutableStateOf<View?>(null) }
```

- [ ] **Step 4: 临时注释保存/分享图片菜单项**

暂时注释掉依赖 `markdownView` 的「保存为图片」和「分享图片」菜单项（ViewerScreen.kt 第 178-214 行），以便项目先能编译通过。在 Task 6 中适配截图功能后恢复。

将 `if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText)` 整个块注释掉（包括两个 DropdownMenuItem）。

- [ ] **Step 5: 简化 PlainText 分支**

PlainText 分支也依赖 `markdownView = this`。移除 PlainText 的 `markdownView = this` 那行（第 275 行）。PlainText 的截图功能将在 Task 6 一并适配。

- [ ] **Step 6: 移除 permissionLauncher 中对 markdownView 的引用**

将第 91-102 行的权限回调暂时简化，移除对 `markdownView` 的引用。

- [ ] **Step 7: 验证编译**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin 2>&1 | tail -30`

Expected: 编译成功（可能有 unused import 警告，但无错误）

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: ViewerScreen 替换 MarkdownView 为 MarkdownContent"
```

---

### Task 6: 适配保存/分享为图片功能

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt`
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: MarkdownViewModel 新增接收 Bitmap 的方法**

在 `MarkdownViewModel.kt` 中新增不依赖 View 的方法：

```kotlin
fun saveAsImage(bitmap: Bitmap) {
    if (_shareState.value is ShareState.Processing) return
    val state = _uiState.value
    val fileName = when (state) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.PlainText -> state.fileName
        else -> return
    }

    _shareState.value = ShareState.Processing
    viewModelScope.launch {
        shareRepository.saveBitmapToGallery(bitmap, fileName)
            .onSuccess { uri ->
                _shareState.value = ShareState.SaveSuccess(uri)
            }
            .onFailure { error ->
                _shareState.value = ShareState.Error(error.message ?: "保存失败")
            }
        bitmap.recycle()
    }
}

fun shareAsImage(bitmap: Bitmap) {
    if (_shareState.value is ShareState.Processing) return
    val state = _uiState.value
    val fileName = when (state) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.PlainText -> state.fileName
        else -> return
    }

    _shareState.value = ShareState.Processing
    viewModelScope.launch {
        shareRepository.saveBitmapToCache(bitmap, fileName)
            .onSuccess { uri ->
                _shareState.value = ShareState.ShareReady(uri)
            }
            .onFailure { error ->
                _shareState.value = ShareState.Error(error.message ?: "分享失败")
            }
        bitmap.recycle()
    }
}
```

保留原有 `saveAsImage(view: View, backgroundColor: Int)` 和 `shareAsImage(view: View, backgroundColor: Int)` 方法，PlainText 分支仍需使用。

- [ ] **Step 2: ViewerScreen 使用 GraphicsLayer 实现 Compose 截图**

**重要限制：** `GraphicsLayer` 只能捕获当前可见的视口内容，无法捕获完整的长文档。这是相比旧方案（RecyclerView 全高度截图）的功能退化。本次迁移先接受此限制（保存当前可见区域），后续可优化为离屏渲染完整内容。

在 ViewerScreen.kt 中：

1. 添加 `graphicsLayer` 状态用于 Compose 截图：

```kotlin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.asAndroidBitmap

// 在 ViewerScreen composable 内部：
val graphicsLayer = rememberGraphicsLayer()
```

2. 将 `MarkdownContent` 包裹在可截图的容器中：

```kotlin
is MarkdownUiState.Success -> {
    MarkdownContent(
        markdown = state.content,
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                graphicsLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(graphicsLayer)
            },
    )
}
```

3. 恢复「保存为图片」和「分享图片」菜单项，改为使用 graphicsLayer：

```kotlin
DropdownMenuItem(
    text = { Text("保存为图片") },
    onClick = {
        menuExpanded = false
        val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // TODO: 权限处理 — 先保存 bitmap，等权限回调后再使用
            pendingSaveAfterPermission = true
            pendingBitmap = bitmap
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            markdownViewModel.saveAsImage(bitmap)
        }
    },
    leadingIcon = { Icon(Icons.Default.Save, null) }
)
DropdownMenuItem(
    text = { Text("分享图片") },
    onClick = {
        menuExpanded = false
        val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
        markdownViewModel.shareAsImage(bitmap)
    },
    leadingIcon = { Icon(Icons.Default.Share, null) }
)
```

4. 为权限回调添加 `pendingBitmap` 状态：

```kotlin
var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
```

更新权限回调：
```kotlin
val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted && pendingSaveAfterPermission) {
        pendingSaveAfterPermission = false
        pendingBitmap?.let { markdownViewModel.saveAsImage(it) }
        pendingBitmap = null
    } else if (!granted) {
        pendingSaveAfterPermission = false
        pendingBitmap = null
        markdownViewModel.onPermissionDenied()
    }
}
```

5. PlainText 分支保留原有 View 截图方式，恢复 `markdownView` 状态但仅用于 PlainText：

```kotlin
var plainTextView by remember { mutableStateOf<View?>(null) }
```

PlainText 的 AndroidView factory 中：`plainTextView = this`

保存/分享菜单的 PlainText 路径使用原有 `markdownViewModel.saveAsImage(view, backgroundColor)` 方法。

注意：`GraphicsLayer` API 需要 Compose 1.7+（项目使用 BOM 2026.03.00，已满足）。如果 `GraphicsLayer` API 不可用，退回方案是使用 `Modifier.drawWithCache` + `Picture`。

- [ ] **Step 3: 验证编译**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin 2>&1 | tail -30`

Expected: 编译成功

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt \
       app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt \
       app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: 适配保存/分享为图片功能到 Compose 截图"
```

---

## Chunk 4: 删除旧文件与最终验证

### Task 7: 删除 Markwon 相关文件

**Files:**
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/MarkwonProvider.kt`
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt`
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/BlockQuotePlugin.kt`
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/CustomTablePlugin.kt`
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/MarkdownSpacingDecoration.kt`
- Delete: `app/src/main/java/com/peng/markdownviewer/markdown/PrismLanguages.java`
- Delete: `app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt`
- Delete: `app/src/main/res/layout/item_code_block.xml`
- Delete: `app/src/main/res/layout/item_markdown_text.xml`

- [ ] **Step 1: 删除所有 Markwon 相关文件**

```bash
rm app/src/main/java/com/peng/markdownviewer/markdown/MarkwonProvider.kt
rm app/src/main/java/com/peng/markdownviewer/markdown/CodeBlockPlugin.kt
rm app/src/main/java/com/peng/markdownviewer/markdown/BlockQuotePlugin.kt
rm app/src/main/java/com/peng/markdownviewer/markdown/CustomTablePlugin.kt
rm app/src/main/java/com/peng/markdownviewer/markdown/MarkdownSpacingDecoration.kt
rm app/src/main/java/com/peng/markdownviewer/markdown/PrismLanguages.java
rm app/src/main/java/com/peng/markdownviewer/ui/component/MarkdownView.kt
rm app/src/main/res/layout/item_code_block.xml
rm app/src/main/res/layout/item_markdown_text.xml
```

- [ ] **Step 2: 检查是否有残留引用**

```bash
grep -r "markwon\|MarkwonProvider\|CodeBlockPlugin\|BlockQuotePlugin\|CustomTablePlugin\|MarkdownSpacingDecoration\|PrismLanguages\|MarkdownView\|item_code_block\|item_markdown_text" app/src/main/ --include="*.kt" --include="*.java" --include="*.xml"
```

Expected: 无匹配结果（或只有 MarkdownView 出现在新的 import 中但实际应该已经替换）

- [ ] **Step 3: 检查 markdown 包是否为空，若空则删除**

```bash
ls app/src/main/java/com/peng/markdownviewer/markdown/
```

如果目录为空则删除：`rmdir app/src/main/java/com/peng/markdownviewer/markdown/`

- [ ] **Step 4: 验证编译**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew compileDebugKotlin 2>&1 | tail -30`

Expected: 编译成功

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "refactor: 删除 Markwon 相关旧文件和 markdown 包"
```

---

### Task 8: 构建 Debug APK 验证

**Files:** 无新文件

- [ ] **Step 1: 构建 Debug APK**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug 2>&1 | tail -30`

Expected: BUILD SUCCESSFUL，APK 生成于 `app/build/outputs/apk/debug/app-debug.apk`

- [ ] **Step 2: 构建 Release APK 验证 ProGuard**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleRelease 2>&1 | tail -30`

Expected: BUILD SUCCESSFUL。如果 R8 报错（缺少 class），需要在 `proguard-rules.pro` 中添加对应的 keep 规则。

- [ ] **Step 3: 如有 ProGuard 问题则修复并 commit**

常见的 keep 规则（如果需要）：
```pro
-keep class org.intellij.markdown.** { *; }
-keep class dev.snipme.highlights.** { *; }
```

---

## 实现注意事项

1. **import 路径**：MMR 的 import 路径在编译时可能需要微调。关键 import：
   - `com.mikepenz.markdown.m3.Markdown` — 主 Composable
   - `com.mikepenz.markdown.m3.markdownColor` — 颜色工厂
   - `com.mikepenz.markdown.m3.markdownTypography` — 排版工厂
   - `com.mikepenz.markdown.model.markdownPadding` — 间距工厂
   - `com.mikepenz.markdown.model.markdownDimens` — 尺寸工厂
   - `com.mikepenz.markdown.compose.components.markdownComponents` — 组件工厂（注意：可能在 `compose.components` 包下）
   - `com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence` — 代码高亮组件（注意：可能在 `compose.elements` 包下，而非 `codefence`）

2. **代码块行号**：本次迁移先使用 MMR 默认的代码块渲染（带语法高亮和 header）。行号功能作为后续优化单独实现。

3. **`configurations.all { exclude("annotations-java5") }`**：保留。Markwon 移除后如果不再需要可在验证后移除。

4. **GraphicsLayer 截图限制**：只能截取当前可见视口。本次迁移先接受此限制，后续可优化。

5. **滚动**：MMR 的 `Markdown()` Composable 内部使用 `Column` 渲染，需验证是否自带滚动。如果不自带，需要在外层包裹 `verticalScroll` modifier 或使用 MMR 的 `LazyMarkdown` 变体。

6. **文本选择**：MMR 使用 Compose `Text` 渲染，文本选择行为与 Markwon `TextView` 不同。需在设备上验证实际效果。

7. **CLAUDE.md 更新**：迁移完成后需更新 `CLAUDE.md`，反映新的 MMR 架构，移除 Markwon/Prism4j/kapt 相关描述。

8. **per-element 间距**：spec 中定义的 H1/H2: 24dp top, 12dp bottom 等精细间距无法通过 `markdownPadding()` 实现（它不支持 per-heading-level 配置）。如需精细控制，后续可通过自定义 heading 组件实现。
