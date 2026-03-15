# Image Share Feature Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add image share functionality to ViewerScreen — render full Markdown document as a long image, save to gallery or share to other apps.

**Architecture:** Extend existing MVVM architecture. Add `ShareRepository` (data layer) for bitmap rendering/saving, extend `MarkdownViewModel` with `ShareState`, and add overflow menu + share intent handling to `ViewerScreen`.

**Tech Stack:** Kotlin, Jetpack Compose, Markwon 4.6.2, Android MediaStore, FileProvider, AndroidViewModel

---

## File Structure

| File | Action | Responsibility |
|------|--------|---------------|
| `app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt` | Create | Render markdown to Bitmap, save to gallery via MediaStore, save to cache for sharing |
| `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt` | Modify | Add `ShareState`, `shareState` flow, `saveAsImage()`, `shareAsImage()`, `resetShareState()` |
| `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt` | Modify | Add overflow menu, processing overlay, Snackbar, share intent launching, permission request |
| `app/src/main/res/xml/file_paths.xml` | Create | FileProvider path declaration for cache directory |
| `app/src/main/AndroidManifest.xml` | Modify | Register FileProvider, add WRITE_EXTERNAL_STORAGE permission |

---

## Chunk 1: Infrastructure (FileProvider + Manifest + ShareRepository)

### Task 1: Configure FileProvider and Manifest

**Files:**
- Create: `app/src/main/res/xml/file_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml:2-107`

- [ ] **Step 1: Create file_paths.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="share_images" path="share_images/" />
</paths>
```

- [ ] **Step 2: Add FileProvider and permission to AndroidManifest.xml**

Add `WRITE_EXTERNAL_STORAGE` permission before `<application>`:

```xml
<uses-permission
    android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
```

Add FileProvider inside `<application>`, after the closing `</activity>` tag (line 104):

```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

- [ ] **Step 3: Commit**

```bash
git add app/src/main/res/xml/file_paths.xml app/src/main/AndroidManifest.xml
git commit -m "feat: configure FileProvider and storage permission for image sharing"
```

---

### Task 2: Create ShareRepository

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt`

- [ ] **Step 1: Create ShareRepository with renderToBitmap**

Create `data/ShareRepository.kt`. The class takes Application context at construction (matching `FileRepository` pattern). Key implementation details:

- Create off-screen `TextView` with same styling as `MarkdownView.kt`: `Typeface.SERIF`, 16sp, 16dp padding
- Use explicit color values (not `?attr/` theme references) since Application context won't resolve Activity theme attributes
- Use `MarkwonProvider.get(isDark)` for rendering — must call `setMarkdown` on main thread
- `Bitmap.Config.RGB_565` for half memory usage (no transparency needed)
- Hard cap at 30000px height, return error if exceeded
- Chunked rendering if height > 16384px (Canvas limit): render chunks, draw onto final bitmap

```kotlin
package com.peng.markdownviewer.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import com.peng.markdownviewer.markdown.MarkwonProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class ShareRepository(private val context: Context) {

    companion object {
        private const val MAX_HEIGHT = 30000
        private const val CANVAS_MAX_HEIGHT = 16384
        private const val CACHE_DIR_NAME = "share_images"
    }

    /**
     * Render markdown content to a Bitmap.
     * Must be called from main thread (Markwon/View operations).
     */
    fun renderToBitmap(markdown: String, isDark: Boolean, width: Int): Result<Bitmap> {
        return try {
            val markwonProvider = MarkwonProvider(context)
            val markwon = markwonProvider.get(isDark)

            val textView = TextView(context).apply {
                typeface = Typeface.SERIF
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                val padding = (16 * context.resources.displayMetrics.density).toInt()
                setPadding(padding, padding, padding, padding)

                if (isDark) {
                    setTextColor(Color.parseColor("#E0E0E0"))
                } else {
                    setTextColor(Color.parseColor("#1A1A1A"))
                }
                setLinkTextColor(Color.parseColor("#2AABEE"))
            }

            markwon.setMarkdown(textView, markdown)

            val widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            textView.measure(widthSpec, heightSpec)

            val measuredHeight = textView.measuredHeight
            if (measuredHeight > MAX_HEIGHT) {
                return Result.failure(IllegalStateException("文档过长，无法生成图片"))
            }

            textView.layout(0, 0, width, measuredHeight)

            val backgroundColor = if (isDark) Color.parseColor("#1A1A1A") else Color.WHITE

            val bitmap = if (measuredHeight <= CANVAS_MAX_HEIGHT) {
                renderSingle(textView, width, measuredHeight, backgroundColor)
            } else {
                renderChunked(textView, width, measuredHeight, backgroundColor)
            }

            Result.success(bitmap)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun renderSingle(
        textView: TextView,
        width: Int,
        height: Int,
        backgroundColor: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)
        textView.draw(canvas)
        return bitmap
    }

    /**
     * Chunked rendering: render each chunk to a temporary bitmap, then encode
     * each chunk as pixels into the final bitmap via setPixels/getPixels.
     * This avoids creating a Canvas for the final tall bitmap (which would
     * exceed the Canvas size limit on most devices).
     */
    private fun renderChunked(
        textView: TextView,
        width: Int,
        totalHeight: Int,
        backgroundColor: Int
    ): Bitmap {
        // Create final bitmap — Bitmap.createBitmap supports larger sizes than Canvas
        val finalBitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.RGB_565)

        var yOffset = 0
        while (yOffset < totalHeight) {
            val chunkHeight = minOf(CANVAS_MAX_HEIGHT, totalHeight - yOffset)
            val chunk = Bitmap.createBitmap(width, chunkHeight, Bitmap.Config.RGB_565)
            val chunkCanvas = Canvas(chunk)
            chunkCanvas.drawColor(backgroundColor)
            chunkCanvas.translate(0f, -yOffset.toFloat())
            textView.draw(chunkCanvas)

            // Copy pixels from chunk to final bitmap row by row
            val pixels = IntArray(width * chunkHeight)
            chunk.getPixels(pixels, 0, width, 0, 0, width, chunkHeight)
            finalBitmap.setPixels(pixels, 0, width, 0, yOffset, width, chunkHeight)
            chunk.recycle()

            yOffset += chunkHeight
        }

        return finalBitmap
    }

    /**
     * Save bitmap to device gallery via MediaStore.
     * Call from IO dispatcher.
     */
    suspend fun saveBitmapToGallery(bitmap: Bitmap, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val displayName = fileName.substringBeforeLast('.') + "_${System.currentTimeMillis()}.png"

                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                ) ?: return@withContext Result.failure(IllegalStateException("无法创建图片文件"))

                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: return@withContext Result.failure(IllegalStateException("无法写入图片"))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, contentValues, null, null)
                }

                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Save bitmap to cache directory for sharing via FileProvider.
     * Cleans old cached files first. Call from IO dispatcher.
     */
    suspend fun saveBitmapToCache(bitmap: Bitmap, fileName: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val cacheDir = File(context.cacheDir, CACHE_DIR_NAME)
                if (cacheDir.exists()) {
                    cacheDir.listFiles()?.forEach { it.delete() }
                } else {
                    cacheDir.mkdirs()
                }

                val displayName = fileName.substringBeforeLast('.') + ".png"
                val file = File(cacheDir, displayName)
                file.outputStream().use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }

                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                Result.success(uri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt
git commit -m "feat: add ShareRepository for bitmap rendering and saving"
```

---

## Chunk 2: ViewModel Extension

### Task 3: Extend MarkdownViewModel with share functionality

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt`

- [ ] **Step 1: Add ShareState sealed class and share methods**

Add imports at the top of the file:

```kotlin
import com.peng.markdownviewer.data.ShareRepository
```

Add `ShareState` sealed class after `MarkdownUiState` (after line 19):

```kotlin
sealed class ShareState {
    data object Idle : ShareState()
    data object Processing : ShareState()
    data class SaveSuccess(val uri: Uri) : ShareState()
    data class ShareReady(val uri: Uri) : ShareState()
    data class Error(val message: String) : ShareState()
}
```

Add ShareRepository, shareState, and methods inside `MarkdownViewModel` class. After `private val fileRepository` (line 23), add:

```kotlin
private val shareRepository = ShareRepository(application)

private val _shareState = MutableStateFlow<ShareState>(ShareState.Idle)
val shareState: StateFlow<ShareState> = _shareState.asStateFlow()
```

Add these methods after the `reset()` method (after line 57):

```kotlin
fun saveAsImage(isDark: Boolean, viewWidth: Int) {
    if (_shareState.value is ShareState.Processing) return
    val state = _uiState.value
    if (state !is MarkdownUiState.Success) return

    _shareState.value = ShareState.Processing
    viewModelScope.launch {
        // renderToBitmap must run on Main thread (View operations)
        // viewModelScope.launch defaults to Dispatchers.Main
        val bitmapResult = shareRepository.renderToBitmap(state.content, isDark, viewWidth)

        bitmapResult
            .onSuccess { bitmap ->
                shareRepository.saveBitmapToGallery(bitmap, state.fileName)
                    .onSuccess { uri ->
                        _shareState.value = ShareState.SaveSuccess(uri)
                    }
                    .onFailure { error ->
                        _shareState.value = ShareState.Error(error.message ?: "保存失败")
                    }
                bitmap.recycle()
            }
            .onFailure { error ->
                _shareState.value = ShareState.Error(error.message ?: "生成图片失败")
            }
    }
}

fun shareAsImage(isDark: Boolean, viewWidth: Int) {
    if (_shareState.value is ShareState.Processing) return
    val state = _uiState.value
    if (state !is MarkdownUiState.Success) return

    _shareState.value = ShareState.Processing
    viewModelScope.launch {
        val bitmapResult = shareRepository.renderToBitmap(state.content, isDark, viewWidth)

        bitmapResult
            .onSuccess { bitmap ->
                shareRepository.saveBitmapToCache(bitmap, state.fileName)
                    .onSuccess { uri ->
                        _shareState.value = ShareState.ShareReady(uri)
                    }
                    .onFailure { error ->
                        _shareState.value = ShareState.Error(error.message ?: "分享失败")
                    }
                bitmap.recycle()
            }
            .onFailure { error ->
                _shareState.value = ShareState.Error(error.message ?: "生成图片失败")
            }
    }
}

fun resetShareState() {
    _shareState.value = ShareState.Idle
}

fun onPermissionDenied() {
    _shareState.value = ShareState.Error("需要存储权限才能保存图片")
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt
git commit -m "feat: add share state and image export methods to MarkdownViewModel"
```

---

## Chunk 3: UI Layer (ViewerScreen)

### Task 4: Add overflow menu, share handling, and loading overlay to ViewerScreen

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Update ViewerScreen with full share UI**

Replace the entire content of `ViewerScreen.kt`. Key changes:
- Add overflow menu (MoreVert icon → DropdownMenu) visible only in Success state
- Add processing overlay with CircularProgressIndicator when ShareState.Processing
- Observe shareState: launch share intent on ShareReady, show Snackbar on SaveSuccess/Error
- Permission request for WRITE_EXTERNAL_STORAGE on API 26-28
- Get isDark and viewWidth from Compose context for passing to ViewModel

```kotlin
package com.peng.markdownviewer.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.peng.markdownviewer.data.ThemeMode
import com.peng.markdownviewer.ui.component.MarkdownView
import com.peng.markdownviewer.viewmodel.MarkdownUiState
import com.peng.markdownviewer.viewmodel.MarkdownViewModel
import com.peng.markdownviewer.viewmodel.ShareState
import com.peng.markdownviewer.viewmodel.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    markdownViewModel: MarkdownViewModel = viewModel(),
    themeViewModel: ThemeViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by markdownViewModel.uiState.collectAsState()
    val shareState by markdownViewModel.shareState.collectAsState()
    val themeMode by themeViewModel.themeMode.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val viewWidth = with(density) { configuration.screenWidthDp.dp.roundToPx() }

    val snackbarHostState = remember { SnackbarHostState() }
    var menuExpanded by remember { mutableStateOf(false) }

    // Permission launcher for API 26-28 save to gallery
    var pendingSaveAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingSaveAfterPermission) {
            pendingSaveAfterPermission = false
            markdownViewModel.saveAsImage(isDark, viewWidth)
        } else if (!granted) {
            pendingSaveAfterPermission = false
            markdownViewModel.onPermissionDenied()
        }
    }

    // Handle share state changes
    LaunchedEffect(shareState) {
        when (val state = shareState) {
            is ShareState.SaveSuccess -> {
                snackbarHostState.showSnackbar("已保存到相册")
                markdownViewModel.resetShareState()
            }
            is ShareState.ShareReady -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, state.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "分享图片"))
                markdownViewModel.resetShareState()
            }
            is ShareState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                markdownViewModel.resetShareState()
            }
            else -> {}
        }
    }

    val title = when (val state = uiState) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.Loading -> "加载中..."
        is MarkdownUiState.Error -> "错误"
        else -> "Markdown Viewer"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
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
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (uiState is MarkdownUiState.Success) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "更多选项"
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("保存为图片") },
                                    onClick = {
                                        menuExpanded = false
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                            pendingSaveAfterPermission = true
                                            permissionLauncher.launch(
                                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                                            )
                                        } else {
                                            markdownViewModel.saveAsImage(isDark, viewWidth)
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = null
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("分享图片") },
                                    onClick = {
                                        menuExpanded = false
                                        markdownViewModel.shareAsImage(isDark, viewWidth)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is MarkdownUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                is MarkdownUiState.Success -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        MarkdownView(
                            markdown = state.content,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                is MarkdownUiState.Error -> {
                    ErrorContent(
                        message = state.message,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is MarkdownUiState.Idle -> {
                    // Nothing to show
                }
            }

            // Processing overlay
            if (shareState is ShareState.Processing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
    }
}
```

Note: The `ViewerScreen` now takes `themeViewModel` parameter with `viewModel()` as default. This creates a separate ThemeViewModel instance scoped to the navigation destination, but it reads from the same DataStore as the app-level instance, so theme state will be consistent. This matches how `MarkdownView.kt` already obtains its ThemeViewModel internally. No changes to `AppNavigation.kt` needed.

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: add overflow menu and image share UI to ViewerScreen"
```

---

### Task 5: Build and verify

- [ ] **Step 1: Build the project**

```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Fix any compilation errors if needed**

Review build output, fix imports or type mismatches.

- [ ] **Step 3: Commit fixes if any**

```bash
git add -A
git commit -m "fix: resolve compilation issues in image share feature"
```
