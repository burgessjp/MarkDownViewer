# 历史记录 Room 迁移 + MD5 去重 Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace DataStore-based history storage with Room database, add MD5-based content deduplication, and update file naming to use original names instead of timestamp prefixes.

**Architecture:** Room database with UNIQUE constraint on contentMd5 for dedup. FileRepository computes MD5 during file read via DigestInputStream. MarkdownViewModel owns the history-recording logic (moved from AppNavigation). HistoryRepository wraps DAO + cache file management.

**Tech Stack:** Room 2.7.1, KSP 2.1.10-1.0.31, existing Compose/Material3/MVVM stack.

**Spec:** `docs/superpowers/specs/2026-03-22-history-room-dedup-design.md`

---

## File Structure

| File | Action | Responsibility |
|------|--------|----------------|
| `gradle/libs.versions.toml` | Modify | Add Room + KSP versions and dependencies |
| `build.gradle.kts` (root) | Modify | Add KSP plugin `apply false` |
| `app/build.gradle.kts` | Modify | Apply KSP plugin, add Room dependencies |
| `data/db/HistoryEntity.kt` | Create | Room entity with UNIQUE contentMd5 index |
| `data/db/HistoryDao.kt` | Create | DAO: getAll, getAllOnce, findByMd5, insert, updateTimestamp, delete, deleteAll, deleteByUri |
| `data/db/AppDatabase.kt` | Create | Room database singleton |
| `data/FileRepository.kt` | Modify | ReadResult with MD5, computeMd5 for PDFs, copyToLocal with sequential naming |
| `data/HistoryRepository.kt` | Rewrite | Room-backed, replaces DataStore. addOrUpdateRecord, delete with cache cleanup |
| `viewmodel/MarkdownViewModel.kt` | Modify | Add HistoryRepository, record history after file load with dedup-aware copy |
| `viewmodel/HistoryViewModel.kt` | Modify | Adapt to new HistoryRepository API |
| `ui/AppNavigation.kt` | Modify | Remove history-recording from LaunchedEffect, update callbacks |
| `ui/screen/HistoryScreen.kt` | Modify | Use HistoryEntity instead of HistoryRecord |

---

## Chunk 1: Build Configuration + Room Data Layer

### Task 1: Add Room and KSP dependencies to version catalog and build files

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts` (root)
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Add Room and KSP to version catalog**

In `gradle/libs.versions.toml`, add to `[versions]`:
```toml
room = "2.7.1"
ksp = "2.1.10-1.0.31"
```

Add to `[libraries]`:
```toml
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
```

Add to `[plugins]`:
```toml
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

- [ ] **Step 2: Add KSP plugin to root build.gradle.kts**

In `build.gradle.kts` (root), add:
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
```

- [ ] **Step 3: Apply KSP plugin and add Room dependencies in app build.gradle.kts**

In `app/build.gradle.kts`, add the KSP plugin:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}
```

Add Room dependencies after the DataStore line:
```kotlin
    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
```

- [ ] **Step 4: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml build.gradle.kts app/build.gradle.kts
git commit -m "feat: add Room and KSP dependencies for history storage migration"
```

---

### Task 2: Create Room Entity, DAO, and Database

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/HistoryEntity.kt`
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/HistoryDao.kt`
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/AppDatabase.kt`

- [ ] **Step 1: Create HistoryEntity**

Create `app/src/main/java/com/peng/markdownviewer/data/db/HistoryEntity.kt`:

```kotlin
package com.peng.markdownviewer.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "history",
    indices = [Index(value = ["contentMd5"], unique = true)]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val fileName: String,
    val contentMd5: String,
    val localCachePath: String? = null,
    val fileSize: Long = 0,
    val timestamp: Long
)
```

- [ ] **Step 2: Create HistoryDao**

Create `app/src/main/java/com/peng/markdownviewer/data/db/HistoryDao.kt`:

```kotlin
package com.peng.markdownviewer.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history")
    suspend fun getAllOnce(): List<HistoryEntity>

    @Query("SELECT * FROM history WHERE contentMd5 = :md5 LIMIT 1")
    suspend fun findByMd5(md5: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: HistoryEntity): Long

    @Query("UPDATE history SET timestamp = :timestamp, uri = :uri WHERE contentMd5 = :md5")
    suspend fun updateTimestamp(md5: String, uri: String, timestamp: Long)

    @Delete
    suspend fun delete(entity: HistoryEntity)

    @Query("DELETE FROM history WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM history")
    suspend fun deleteAll()
}
```

- [ ] **Step 3: Create AppDatabase**

Create `app/src/main/java/com/peng/markdownviewer/data/db/AppDatabase.kt`:

```kotlin
package com.peng.markdownviewer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [HistoryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "markdown_viewer.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
```

- [ ] **Step 4: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/
git commit -m "feat: add Room Entity, DAO, and Database for history storage"
```

---

## Chunk 2: FileRepository + HistoryRepository Rewrite

### Task 3: Add ReadResult and MD5 computation to FileRepository

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/FileRepository.kt`

- [ ] **Step 1: Add ReadResult data class and update readContent to compute MD5**

Add `ReadResult` data class and replace `readContent()` with MD5-computing version. Also add `computeMd5()` for PDF files. Update `readMarkdownFile()` to return `ReadResult`. Update `copyToLocal()` to use original name + conflict sequence.

The full updated `FileRepository.kt`:

```kotlin
package com.peng.markdownviewer.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID

enum class FileType {
    MARKDOWN, PDF, PLAIN_TEXT
}

data class MarkdownFile(
    val fileName: String,
    val content: String
)

data class ReadResult(
    val content: String,
    val md5: String,
    val fileSize: Long
)

class FileRepository(private val context: Context) {

    fun getFileType(uri: Uri): FileType {
        val fileName = getFileName(uri).lowercase()
        val mimeType = context.contentResolver.getType(uri)

        return when {
            fileName.endsWith(".pdf") || mimeType == "application/pdf" -> FileType.PDF
            fileName.endsWith(".txt") || fileName.endsWith(".html") || fileName.endsWith(".htm") -> FileType.PLAIN_TEXT
            mimeType == "text/html" -> FileType.PLAIN_TEXT
            else -> FileType.MARKDOWN
        }
    }

    fun readMarkdownFile(uri: Uri): Result<MarkdownFile> {
        return try {
            val fileName = getFileName(uri)
            val readResult = readContent(uri)
            Result.success(MarkdownFile(fileName, readResult.content))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readContent(uri: Uri): ReadResult {
        val digest = MessageDigest.getInstance("MD5")

        val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            DigestInputStream(inputStream, digest).use { dis ->
                BufferedReader(InputStreamReader(dis, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        } ?: throw IllegalStateException("无法打开文件")

        val md5 = digest.digest().joinToString("") { "%02x".format(it) }
        return ReadResult(content, md5, content.toByteArray(Charsets.UTF_8).size.toLong())
    }

    fun computeMd5(uri: Uri): Pair<String, Long> {
        val digest = MessageDigest.getInstance("MD5")
        var size = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            DigestInputStream(input, digest).use { dis ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (dis.read(buffer).also { bytesRead = it } != -1) {
                    size += bytesRead
                }
            }
        } ?: throw IllegalStateException("无法打开文件")
        val md5 = digest.digest().joinToString("") { "%02x".format(it) }
        return Pair(md5, size)
    }

    fun isPdf(uri: Uri): Boolean {
        val mimeType = context.contentResolver.getType(uri)
        if (mimeType == "application/pdf") return true
        val fileName = getFileName(uri)
        return fileName.lowercase().endsWith(".pdf")
    }

    fun getFileDisplayName(uri: Uri): String = getFileName(uri)

    fun copyToLocal(uri: Uri, fileName: String): Uri {
        val cacheDir = File(context.filesDir, "history_cache")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val localFile = findAvailableFile(cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            localFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("无法打开文件")

        return localFile.toUri()
    }

    private fun findAvailableFile(dir: File, fileName: String): File {
        val base = fileName.substringBeforeLast(".", fileName)
        val ext = if (fileName.contains(".")) ".${fileName.substringAfterLast(".")}" else ""

        val candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate

        for (i in 1..1000) {
            val numbered = File(dir, "${base}_$i$ext")
            if (!numbered.exists()) return numbered
        }

        return File(dir, "${UUID.randomUUID()}$ext")
    }

    private fun getFileName(uri: Uri): String {
        var name = "untitled.md"

        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        name = cursor.getString(nameIndex)
                    }
                }
            }
        } else {
            name = uri.lastPathSegment ?: name
        }

        return name
    }
}
```

Key changes:
- Added `ReadResult(content, md5, fileSize)` data class
- `readContent()` is now public and returns `ReadResult` using `DigestInputStream` wrapped with `BufferedReader` (streams text without double-buffering)
- Added `computeMd5(uri)` for PDF files — streams raw bytes
- `copyToLocal()` changed from timestamp prefix to `findAvailableFile()` with original name + sequence number (cap 1000, fallback UUID)
- `readMarkdownFile()` still returns `MarkdownFile` for backward compat during migration
- Removed unused `ContentResolver` import

- [ ] **Step 2: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/FileRepository.kt
git commit -m "feat: add MD5 computation and sequential file naming to FileRepository"
```

---

### Task 4: Rewrite HistoryRepository to use Room

**Files:**
- Rewrite: `app/src/main/java/com/peng/markdownviewer/data/HistoryRepository.kt`

- [ ] **Step 1: Rewrite HistoryRepository**

Replace the entire contents of `HistoryRepository.kt`:

```kotlin
package com.peng.markdownviewer.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.peng.markdownviewer.data.db.AppDatabase
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class HistoryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dao = AppDatabase.getInstance(appContext).historyDao()

    val historyRecords: Flow<List<HistoryEntity>> = dao.getAll()

    suspend fun addOrUpdateRecord(
        uri: String,
        fileName: String,
        contentMd5: String,
        localCachePath: String?,
        fileSize: Long
    ) {
        val existing = dao.findByMd5(contentMd5)
        if (existing != null) {
            dao.updateTimestamp(contentMd5, uri, System.currentTimeMillis())
        } else {
            dao.insert(
                HistoryEntity(
                    uri = uri,
                    fileName = fileName,
                    contentMd5 = contentMd5,
                    localCachePath = localCachePath,
                    fileSize = fileSize,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Check if a record with this MD5 already exists. Returns the existing entity or null.
     * Used by ViewModel to skip copyToLocal for duplicate content.
     */
    suspend fun findByMd5(contentMd5: String): HistoryEntity? {
        return dao.findByMd5(contentMd5)
    }

    suspend fun deleteRecord(entity: HistoryEntity) {
        dao.delete(entity)
        entity.localCachePath?.let { path ->
            withContext(Dispatchers.IO) {
                File(path).delete()
            }
        }
        releasePermission(entity.uri)
    }

    suspend fun deleteByUri(uri: String) {
        dao.deleteByUri(uri)
        releasePermission(uri)
    }

    suspend fun deleteAll() {
        val records = dao.getAllOnce()
        dao.deleteAll()

        withContext(Dispatchers.IO) {
            val cacheDir = File(appContext.filesDir, "history_cache")
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
        }

        records.forEach { releasePermission(it.uri) }
    }

    private fun releasePermission(uriString: String) {
        try {
            appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString), Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) { }
    }
}
```

Key changes:
- Removed `HistoryRecord` data class (was in this file)
- Constructor takes `Context`, gets DAO from `AppDatabase.getInstance()`
- `addOrUpdateRecord()` does find-by-md5 then update or insert
- `findByMd5()` exposed publicly for ViewModel to check before copyToLocal
- `deleteRecord()` deletes Room record + cache file + releases URI permission
- `deleteByUri()` for error-handling path where we only have the URI string
- `deleteAll()` uses `getAllOnce()` (not Flow) to get records, then clears all
- No more DataStore, JSON, or MAX_RECORDS limit

- [ ] **Step 2: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (may show warnings for unused imports elsewhere — we'll fix those in later tasks)

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/HistoryRepository.kt
git commit -m "feat: rewrite HistoryRepository to use Room instead of DataStore"
```

---

## Chunk 3: ViewModel + UI Layer Adaptation

### Task 5: Update MarkdownViewModel to record history

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt`

- [ ] **Step 1: Add HistoryRepository and record history in loadFile()**

In `MarkdownViewModel.kt`:

1. Add `HistoryRepository` import and field:
```kotlin
import com.peng.markdownviewer.data.HistoryRepository
```

Add field after `shareRepository`:
```kotlin
    private val historyRepository = HistoryRepository(application)
```

2. Add `FileRepository` import (already exists via `fileRepository` field — just need the `ReadResult` reference).

3. Replace the `loadFile()` method to compute MD5 and record history. Key design: check MD5 for duplicates BEFORE copying to local (avoids orphaned files). History recording is in its own try-catch so DB failures don't block UI:

```kotlin
    fun loadFile(uri: Uri, persisted: Boolean = false) {
        _currentUri.value = uri
        _uriPersisted.value = persisted
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = MarkdownUiState.Loading

            when (fileRepository.getFileType(uri)) {
                FileType.PDF -> {
                    val fileName = fileRepository.getFileDisplayName(uri)
                    _uiState.value = MarkdownUiState.PdfReady(fileName, uri)
                    // Record history separately — don't block UI
                    try {
                        val (md5, fileSize) = fileRepository.computeMd5(uri)
                        val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, md5)
                        historyRepository.addOrUpdateRecord(historyUri, fileName, md5, localCachePath, fileSize)
                    } catch (_: Exception) { }
                }
                FileType.PLAIN_TEXT -> {
                    try {
                        val readResult = fileRepository.readContent(uri)
                        val fileName = fileRepository.getFileDisplayName(uri)
                        _uiState.value = MarkdownUiState.PlainText(fileName, readResult.content)
                        // Record history separately
                        try {
                            val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, readResult.md5)
                            historyRepository.addOrUpdateRecord(historyUri, fileName, readResult.md5, localCachePath, readResult.fileSize)
                        } catch (_: Exception) { }
                    } catch (e: Exception) {
                        _uiState.value = MarkdownUiState.Error(e.message ?: "读取文件失败")
                    }
                }
                FileType.MARKDOWN -> {
                    try {
                        val readResult = fileRepository.readContent(uri)
                        val fileName = fileRepository.getFileDisplayName(uri)
                        _uiState.value = MarkdownUiState.Success(fileName, readResult.content)
                        // Record history separately
                        try {
                            val (historyUri, localCachePath) = resolveHistoryUri(uri, fileName, persisted, readResult.md5)
                            historyRepository.addOrUpdateRecord(historyUri, fileName, readResult.md5, localCachePath, readResult.fileSize)
                        } catch (_: Exception) { }
                    } catch (e: Exception) {
                        _uiState.value = MarkdownUiState.Error(e.message ?: "读取文件失败")
                    }
                }
            }
        }
    }

    /**
     * Determines the URI to store in history and the local cache path.
     * Checks for existing MD5 match first to avoid orphaned file copies.
     */
    private suspend fun resolveHistoryUri(
        uri: Uri, fileName: String, persisted: Boolean, md5: String
    ): Pair<String, String?> {
        if (persisted) return Pair(uri.toString(), null)

        // Check if duplicate content already exists — reuse its URI
        val existing = historyRepository.findByMd5(md5)
        if (existing != null) return Pair(existing.uri, existing.localCachePath)

        // New content — copy to local
        return try {
            val localUri = fileRepository.copyToLocal(uri, fileName)
            Pair(localUri.toString(), localUri.path)
        } catch (_: Exception) {
            Pair(uri.toString(), null)
        }
    }
```

Also add import for `ReadResult` (it's in the same data package, should resolve automatically).

- [ ] **Step 2: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/MarkdownViewModel.kt
git commit -m "feat: move history recording into MarkdownViewModel with MD5 dedup"
```

---

### Task 6: Update HistoryViewModel to use new Repository API

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/viewmodel/HistoryViewModel.kt`

- [ ] **Step 1: Rewrite HistoryViewModel**

Replace the entire contents:

```kotlin
package com.peng.markdownviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.peng.markdownviewer.data.HistoryRepository
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HistoryRepository(application)

    val historyRecords = repository.historyRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun deleteRecord(entity: HistoryEntity) {
        viewModelScope.launch {
            repository.deleteRecord(entity)
        }
    }

    fun deleteByUri(uri: String) {
        viewModelScope.launch {
            repository.deleteByUri(uri)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }
}
```

Key changes:
- `historyRecords` type is now `StateFlow<List<HistoryEntity>>`
- Removed `addRecord()` (now in MarkdownViewModel)
- `removeRecord(uri)` replaced with `deleteRecord(entity)` (needs full entity for Room @Delete)
- Added `deleteByUri(uri)` for error-handling path in AppNavigation
- `clearAll` simplified — no more callback with URI list, repository handles cleanup

- [ ] **Step 2: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: May not compile yet due to AppNavigation still referencing old API. Continue to next task.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/viewmodel/HistoryViewModel.kt
git commit -m "feat: update HistoryViewModel for Room-based repository"
```

---

### Task 7: Update HistoryScreen for HistoryEntity

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt`

- [ ] **Step 1: Replace HistoryRecord with HistoryEntity throughout**

Changes needed in `HistoryScreen.kt`:

1. Replace import:
```kotlin
// Remove: import com.peng.markdownviewer.data.HistoryRecord
// Add:
import com.peng.markdownviewer.data.db.HistoryEntity
```

2. Update `SwipeableHistoryItem` signature — change `record: HistoryRecord` to `record: HistoryEntity`, and `onDelete: (String) -> Unit` to `onDelete: (HistoryEntity) -> Unit`:

```kotlin
@Composable
private fun SwipeableHistoryItem(
    record: HistoryEntity,
    onClick: () -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    expandedUri: String?,
    onExpandedChange: (String?) -> Unit
)
```

3. In `SwipeableHistoryItem`, update the delete callback call (line ~153):
```kotlin
// Change: onDelete(record.uri)
onDelete(record)
```

4. Update `HistoryScreen` signature:
```kotlin
fun HistoryScreen(
    historyRecords: List<HistoryEntity>,
    onOpenRecord: (HistoryEntity) -> Unit,
    onDeleteRecord: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    onNavigateBack: () -> Unit
)
```

5. In the `LazyColumn` items call, update the key:
```kotlin
items(historyRecords, key = { it.id }) { record ->
```

6. Update `HistoryItem` to accept `HistoryEntity`:
```kotlin
@Composable
private fun HistoryItem(
    record: HistoryEntity
)
```

The body stays the same — `record.fileName` and `record.timestamp` exist on both types.

- [ ] **Step 2: Verify build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: May not compile yet due to AppNavigation. Continue to next task.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HistoryScreen.kt
git commit -m "feat: update HistoryScreen to use HistoryEntity"
```

---

### Task 8: Update AppNavigation — remove history recording, adapt callbacks

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt`

- [ ] **Step 1: Remove history recording from LaunchedEffect and update callbacks**

Major changes to `AppNavigation.kt`:

1. Remove `FileRepository` import and the `fileRepository` remember:
```kotlin
// Remove: import com.peng.markdownviewer.data.FileRepository
// Remove: val fileRepository = remember { FileRepository(context.applicationContext) }
```

2. Simplify the `LaunchedEffect(uiState)` block — remove all history recording logic, keep only the error handling for history opens:

```kotlin
    LaunchedEffect(uiState) {
        val uri = currentUri
        if (uiState is MarkdownUiState.Error && openedFromHistory && uri != null) {
            Toast.makeText(context, "文件不可访问，已从历史记录中移除", Toast.LENGTH_SHORT).show()
            historyViewModel.deleteByUri(uri.toString())
            openedFromHistory = false
            navController.popBackStack()
        }
        if (uiState is MarkdownUiState.Success || uiState is MarkdownUiState.PlainText || uiState is MarkdownUiState.PdfReady) {
            openedFromHistory = false
        }
    }
```

3. Remove `import com.peng.markdownviewer.data.FileRepository` and update the HistoryRecord import:
```kotlin
// Remove: import com.peng.markdownviewer.data.HistoryRecord
// Add: import com.peng.markdownviewer.data.db.HistoryEntity
```

4. Update the history composable's callbacks:

```kotlin
        composable(Routes.HISTORY) {
            val historyRecords by historyViewModel.historyRecords.collectAsState()
            HistoryScreen(
                historyRecords = historyRecords,
                onOpenRecord = { record ->
                    val uri = Uri.parse(record.uri)
                    openedFromHistory = true
                    markdownViewModel.loadFile(uri, persisted = true)
                    navController.navigate(Routes.VIEWER) {
                        popUpTo(Routes.HOME)
                    }
                },
                onDeleteRecord = { entity ->
                    historyViewModel.deleteRecord(entity)
                },
                onClearAll = {
                    historyViewModel.deleteAll()
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
```

5. Remove unused imports: `Intent` (if no longer used), `FileRepository`.

- [ ] **Step 2: Verify full build compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt
git commit -m "feat: remove history recording from AppNavigation, simplify callbacks"
```

---

## Chunk 4: Cleanup + Final Verification

### Task 9: Clean up old DataStore history code and unused imports

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/HistoryRepository.kt` (already done in Task 4)
- Verify: no remaining references to `HistoryRecord`

- [ ] **Step 1: Search for any remaining references to HistoryRecord**

Run: `grep -rn "HistoryRecord" app/src/main/java/`
Expected: No matches (all replaced with HistoryEntity)

- [ ] **Step 2: Search for remaining old HistoryRepository API calls**

Run: `grep -rn "addRecord\|removeRecord\|clearAll" app/src/main/java/`
Expected: No matches (all replaced with new API)

- [ ] **Step 3: Verify no unused imports**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL with no errors

- [ ] **Step 4: Commit cleanup if any fixes were needed**

```bash
git add -A
git commit -m "chore: clean up old DataStore history references"
```

---

### Task 10: Full build verification and smoke test

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Verify APK exists**

Run: `ls -la app/build/outputs/apk/debug/app-debug.apk`
Expected: File exists

- [ ] **Step 3: Final commit if any adjustments were needed**

```bash
git add -A
git commit -m "chore: final build verification for Room history migration"
```
