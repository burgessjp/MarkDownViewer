# Share File Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add "分享文件" menu item to ViewerScreen that shares the original file to other apps via FileProvider.

**Architecture:** Copy original file to app cache via ContentResolver, serve through existing FileProvider. Follows existing ShareRepository/ViewModel/Screen pattern.

**Tech Stack:** Android FileProvider, ContentResolver, Kotlin coroutines, Jetpack Compose

---

## Chunk 1: FileProvider Config + ShareRepository

### Task 1: Add FileProvider path for share_files

**Files:**
- Modify: `app/src/main/res/xml/file_paths.xml`

- [ ] **Step 1: Add share_files cache path**

Add a new `<cache-path>` entry to `file_paths.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="share_images" path="share_images/" />
    <cache-path name="share_files" path="share_files/" />
</paths>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/xml/file_paths.xml
git commit -m "feat: add FileProvider path for file sharing"
```

### Task 2: Add copyFileToCache to ShareRepository

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt`

- [ ] **Step 1: Add SHARE_FILES_DIR_NAME constant**

In the `companion object` (line 19-23), add:

```kotlin
private const val SHARE_FILES_DIR_NAME = "share_files"
```

- [ ] **Step 2: Add copyFileToCache method**

Add inside the class, after `saveBitmapToCache` and before the closing `}` of `ShareRepository` (between lines 147 and 148):

```kotlin
suspend fun copyFileToCache(sourceUri: Uri, fileName: String): Result<Uri> =
    withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, SHARE_FILES_DIR_NAME)
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            } else {
                cacheDir.mkdirs()
            }

            val file = File(cacheDir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("无法读取文件"))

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
```

- [ ] **Step 3: Build to verify**

```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/ShareRepository.kt
git commit -m "feat: add copyFileToCache for file sharing"
```

## Chunk 2: ViewModel + ViewerScreen

### Task 3: Add ShareFileReady state and shareFile() to ViewModel

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt`

- [ ] **Step 1: Add ShareFileReady to ShareState sealed class**

After line 30 (`ShareReady`), before line 31 (`Error`), add:

```kotlin
data class ShareFileReady(val uri: Uri, val mimeType: String) : ShareState()
```

- [ ] **Step 2: Add shareFile() method**

Add after `shareAsImage` (after line 153):

```kotlin
fun shareFile() {
    if (_shareState.value is ShareState.Processing) return
    val uri = _currentUri.value ?: return
    val state = _uiState.value
    val fileName = when (state) {
        is MarkdownUiState.Success -> state.fileName
        is MarkdownUiState.PlainText -> state.fileName
        is MarkdownUiState.PdfReady -> state.fileName
        else -> return
    }
    val mimeType = when (state) {
        is MarkdownUiState.Success -> "text/markdown"
        is MarkdownUiState.PlainText -> "text/plain"
        is MarkdownUiState.PdfReady -> "application/pdf"
        else -> return
    }

    _shareState.value = ShareState.Processing
    viewModelScope.launch {
        shareRepository.copyFileToCache(uri, fileName)
            .onSuccess { cachedUri ->
                _shareState.value = ShareState.ShareFileReady(cachedUri, mimeType)
            }
            .onFailure { error ->
                _shareState.value = ShareState.Error(error.message ?: "分享失败")
            }
    }
}
```

- [ ] **Step 3: Build to verify**

```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt
git commit -m "feat: add shareFile() and ShareFileReady state"
```

### Task 4: Update ViewerScreen menu and share handler

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt`

- [ ] **Step 1: Add Send icon import**

Add after the existing `filled.Share` import (line 24):

```kotlin
import androidx.compose.material.icons.automirrored.filled.Send
```

- [ ] **Step 2: Handle ShareFileReady in LaunchedEffect**

In the `LaunchedEffect(shareState)` block (line 104-125), add a new branch after `ShareReady` handling (after line 117):

```kotlin
is ShareState.ShareFileReady -> {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = state.mimeType
        putExtra(Intent.EXTRA_STREAM, state.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "分享文件"))
    markdownViewModel.resetShareState()
}
```

- [ ] **Step 3: Expand menu visibility to include PdfReady**

Change line 156 from:

```kotlin
if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText) {
```

to:

```kotlin
if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
```

- [ ] **Step 4: Wrap image menu items with condition**

Wrap the two existing `DropdownMenuItem` blocks (保存为图片 and 分享图片, lines 168-202) inside a condition so they only show for non-PDF states:

```kotlin
if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText) {
    DropdownMenuItem(
        text = { Text("保存为图片") },
        // ... existing code unchanged ...
    )
    DropdownMenuItem(
        text = { Text("分享图片") },
        // ... existing code unchanged ...
    )
}
```

- [ ] **Step 5: Add "分享文件" menu item**

After the image menu items condition block, add:

```kotlin
DropdownMenuItem(
    text = { Text("分享文件") },
    onClick = {
        menuExpanded = false
        markdownViewModel.shareFile()
    },
    leadingIcon = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = null
        )
    }
)
```

- [ ] **Step 6: Build to verify**

```bash
ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/ViewerScreen.kt
git commit -m "feat: add share file menu item to ViewerScreen"
```

## Manual Testing Checklist

After all tasks complete:

1. Open a `.md` file → menu should show 保存为图片, 分享图片, 分享文件
2. Open a `.txt` file → menu should show 保存为图片, 分享图片, 分享文件
3. Open a `.pdf` file → menu should show only 分享文件
4. Tap 分享文件 → system share chooser appears → select an app → file received correctly
5. Share a large file → processing overlay shows during copy
