# Document Library Step 1: DB v2 Migration + Bottom Navigation

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extend the database to v2 (add isFavorited, TagEntity, DocumentTagCrossRef) and restructure navigation from top-bar icons to a bottom navigation bar with three tabs (Home, Library placeholder, Settings).

**Architecture:** Single Room migration adds all new tables at once. Navigation changes from flat NavHost to a nested structure: outer NavHost for full-screen routes (Viewer), inner NavHost inside a Scaffold with BottomNavigationBar for tab routes. LibraryScreen is a placeholder in this step — it shows the existing history list to prove the navigation works.

**Tech Stack:** Room 2.7.1 (migration), Jetpack Navigation Compose, Material 3 NavigationBar

---

## File Structure

| Action | File | Responsibility |
|--------|------|----------------|
| Create | `data/db/TagEntity.kt` | Tag data class with Room annotations |
| Create | `data/db/DocumentTagCrossRef.kt` | Many-to-many join table |
| Create | `data/db/TagDao.kt` | Tag CRUD operations |
| Modify | `data/db/HistoryEntity.kt` | Add `isFavorited` field |
| Modify | `data/db/HistoryDao.kt` | Add favorite-related queries |
| Modify | `data/db/AppDatabase.kt` | v2 migration, register new entities and DAOs |
| Create | `ui/screen/LibraryScreen.kt` | Placeholder library screen (reuses HistoryScreen list) |
| Modify | `ui/AppNavigation.kt` | Bottom nav bar + nested navigation |
| Modify | `ui/screen/HomeScreen.kt` | Remove top-bar history/settings icons |
| Modify | `MainActivity.kt` | Pass historyViewModel to AppNavigation (already done, verify) |

---

## Chunk 1: Database v2 Migration

### Task 1: Create TagEntity

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/TagEntity.kt`

- [ ] **Step 1: Create TagEntity data class**

```kotlin
package com.peng.markdownviewer.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val isPreset: Boolean = false,
    val sortOrder: Int = 0
)
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/TagEntity.kt
git commit -m "feat(db): add TagEntity for document tagging"
```

---

### Task 2: Create DocumentTagCrossRef

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/DocumentTagCrossRef.kt`

- [ ] **Step 1: Create cross-reference entity**

```kotlin
package com.peng.markdownviewer.data.db

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "document_tag_cross_ref",
    primaryKeys = ["documentId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = HistoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DocumentTagCrossRef(
    val documentId: Long,
    val tagId: Long
)
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/DocumentTagCrossRef.kt
git commit -m "feat(db): add DocumentTagCrossRef join table"
```

---

### Task 3: Create TagDao

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/data/db/TagDao.kt`

- [ ] **Step 1: Create TagDao interface**

```kotlin
package com.peng.markdownviewer.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, name ASC")
    fun getAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Query("UPDATE tags SET name = :name, color = :color WHERE id = :id")
    suspend fun update(id: Long, name: String, color: Int)

    @Query("DELETE FROM tags WHERE id = :id AND isPreset = 0")
    suspend fun deleteIfNotPreset(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: DocumentTagCrossRef)

    @Query("DELETE FROM document_tag_cross_ref WHERE documentId = :documentId AND tagId = :tagId")
    suspend fun deleteCrossRef(documentId: Long, tagId: Long)

    @Query("SELECT t.* FROM tags t INNER JOIN document_tag_cross_ref ref ON t.id = ref.tagId WHERE ref.documentId = :documentId ORDER BY t.sortOrder ASC")
    suspend fun getTagsForDocument(documentId: Long): List<TagEntity>

    @Query("SELECT t.* FROM tags t INNER JOIN document_tag_cross_ref ref ON t.id = ref.tagId WHERE ref.documentId = :documentId ORDER BY t.sortOrder ASC")
    fun getTagsForDocumentFlow(documentId: Long): Flow<List<TagEntity>>
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/TagDao.kt
git commit -m "feat(db): add TagDao with CRUD and cross-ref operations"
```

---

### Task 4: Add isFavorited to HistoryEntity

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/db/HistoryEntity.kt`

- [ ] **Step 1: Add isFavorited field**

Add after `val timestamp: Long` (line 18):

```kotlin
val isFavorited: Boolean = false
```

The full data class becomes:
```kotlin
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val fileName: String,
    val contentMd5: String,
    val localCachePath: String? = null,
    val fileSize: Long = 0,
    val timestamp: Long,
    val isFavorited: Boolean = false
)
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/HistoryEntity.kt
git commit -m "feat(db): add isFavorited field to HistoryEntity"
```

---

### Task 5: Add favorite queries to HistoryDao

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/db/HistoryDao.kt`

- [ ] **Step 1: Add favorite-related queries**

Add these methods to HistoryDao (after existing methods, before the closing `}`):

```kotlin
@Query("UPDATE history SET isFavorited = NOT isFavorited WHERE id = :id")
suspend fun toggleFavorite(id: Long)

@Query("SELECT * FROM history WHERE isFavorited = 1 ORDER BY timestamp DESC")
fun getFavorites(): Flow<List<HistoryEntity>>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/HistoryDao.kt
git commit -m "feat(db): add toggleFavorite and getFavorites to HistoryDao"
```

---

### Task 6: Update AppDatabase to v2

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/data/db/AppDatabase.kt`

- [ ] **Step 1: Rewrite AppDatabase with v2 migration**

Replace the entire file with:

```kotlin
package com.peng.markdownviewer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HistoryEntity::class, TagEntity::class, DocumentTagCrossRef::class],
    version = 2
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun tagDao(): TagDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add isFavorited column to history
                db.execSQL("ALTER TABLE history ADD COLUMN isFavorited INTEGER NOT NULL DEFAULT 0")

                // Create tags table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS tags (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        color INTEGER NOT NULL,
                        isPreset INTEGER NOT NULL DEFAULT 0,
                        sortOrder INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tags_name ON tags (name)")

                // Create cross-ref table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS document_tag_cross_ref (
                        documentId INTEGER NOT NULL,
                        tagId INTEGER NOT NULL,
                        PRIMARY KEY (documentId, tagId),
                        FOREIGN KEY (documentId) REFERENCES history(id) ON DELETE CASCADE,
                        FOREIGN KEY (tagId) REFERENCES tags(id) ON DELETE CASCADE
                    )
                """.trimIndent())

                // Insert preset tags
                val presets = listOf(
                    Triple("工作", 0xFF4CAF50.toInt(), 0),
                    Triple("学习", 0xFF2196F3.toInt(), 1),
                    Triple("技术", 0xFF9C27B0.toInt(), 2),
                    Triple("笔记", 0xFFFF9800.toInt(), 3),
                    Triple("参考", 0xFF607D8B.toInt(), 4)
                )
                presets.forEach { (name, color, order) ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO tags (name, color, isPreset, sortOrder) VALUES (?, ?, 1, ?)",
                        arrayOf(name, color, order)
                    )
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "markdown_viewer.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
```

- [ ] **Step 2: Build to verify migration compiles**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/data/db/AppDatabase.kt
git commit -m "feat(db): upgrade to v2 with tags, cross-ref, and isFavorited migration"
```

---

## Chunk 2: Navigation Restructure

### Task 7: Create placeholder LibraryScreen

**Files:**
- Create: `app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt`

- [ ] **Step 1: Create LibraryScreen**

This is a placeholder that reuses the existing HistoryScreen list items. It shows all history records and will be expanded in Step 2 of the overall plan.

```kotlin
package com.peng.markdownviewer.ui.screen

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.peng.markdownviewer.data.db.HistoryEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    historyRecords: List<HistoryEntity>,
    onOpenRecord: (HistoryEntity) -> Unit,
    onDeleteRecord: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    var expandedUri by remember { mutableStateOf<String?>(null) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空所有记录") },
            text = { Text("确定要删除所有历史记录吗？此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    showClearDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header row with title and clear button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "文档库",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            )
            if (historyRecords.isNotEmpty()) {
                IconButton(onClick = { showClearDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "清空全部",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (historyRecords.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无文档记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(
                    items = historyRecords,
                    key = { it.uri }
                ) { record ->
                    SwipeableLibraryItem(
                        record = record,
                        onClick = { onOpenRecord(record) },
                        onDelete = { onDeleteRecord(record) },
                        expandedUri = expandedUri,
                        onExpandedChange = { expandedUri = it }
                    )
                }
            }
        }
    }
}

// --- Reused swipe-to-delete components (same pattern as HistoryScreen) ---

private enum class DragAnchors { Start, End }

@Composable
private fun DeleteBackground(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE53935))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "删除",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("删除", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SwipeableLibraryItem(
    record: HistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    expandedUri: String?,
    onExpandedChange: (String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val actionWidth = with(density) { 72.dp.toPx() }
    var isRemoving by remember { mutableStateOf(false) }

    val state = remember(record.uri) {
        AnchoredDraggableState(
            initialValue = DragAnchors.Start,
            positionalThreshold = { it * 0.5f },
            velocityThreshold = { with(density) { 100.dp.toPx() } },
            snapAnimationSpec = tween(),
            decayAnimationSpec = exponentialDecay(),
            anchors = DraggableAnchors {
                DragAnchors.Start at 0f
                DragAnchors.End at -actionWidth
            }
        )
    }

    LaunchedEffect(expandedUri) {
        if (expandedUri != record.uri && state.currentValue == DragAnchors.End) {
            state.animateTo(DragAnchors.Start)
        }
    }

    LaunchedEffect(state.currentValue) {
        if (state.currentValue == DragAnchors.End) {
            onExpandedChange(record.uri)
        }
    }

    AnimatedVisibility(
        visible = !isRemoving,
        exit = shrinkVertically(tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
        ) {
            DeleteBackground(
                onClick = {
                    isRemoving = true
                    scope.launch {
                        delay(300)
                        onDelete()
                    }
                }
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(state.requireOffset().roundToInt(), 0) }
                    .anchoredDraggable(state, Orientation.Horizontal)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClick)
            ) {
                LibraryItem(record = record)
            }
        }
    }
}

@Composable
private fun LibraryItem(record: HistoryEntity) {
    val context = LocalContext.current
    val ext = record.fileName.substringAfterLast('.', "").lowercase()
    val (icon, iconTint) = when (ext) {
        "md", "markdown", "mdown", "mkd" -> Icons.Rounded.Description to MaterialTheme.colorScheme.primary
        "pdf" -> Icons.Rounded.PictureAsPdf to Color(0xFFE53935)
        else -> Icons.AutoMirrored.Rounded.TextSnippet to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconTint.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = record.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row {
                if (record.fileSize > 0) {
                    Text(
                        text = Formatter.formatShortFileSize(context, record.fileSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = " · ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/LibraryScreen.kt
git commit -m "feat(ui): add placeholder LibraryScreen with document list"
```

---

### Task 8: Restructure AppNavigation with Bottom Navigation Bar

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt`

- [ ] **Step 1: Rewrite AppNavigation**

Replace the entire file with the new navigation structure. Key changes:
- Add `BottomNavItem` sealed class for tab definitions
- Wrap tab screens in a Scaffold with `NavigationBar`
- ViewerScreen remains outside the tab NavHost (full-screen overlay, no bottom bar)
- File picker logic stays at top level
- History records and file opening logic are wired to LibraryScreen

```kotlin
package com.peng.markdownviewer.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.peng.markdownviewer.ui.screen.HomeScreen
import com.peng.markdownviewer.ui.screen.LibraryScreen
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
    const val LIBRARY = "library"
}

private sealed class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    data object Home : BottomNavItem(Routes.HOME, Icons.Rounded.Home, "首页")
    data object Library : BottomNavItem(Routes.LIBRARY, Icons.Rounded.FolderOpen, "文档库")
    data object Settings : BottomNavItem(Routes.SETTINGS, Icons.Rounded.Settings, "设置")
}

private val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Library,
    BottomNavItem.Settings
)

@Composable
fun AppNavigation(
    initialUri: Uri? = null,
    themeViewModel: ThemeViewModel = viewModel(),
    markdownViewModel: MarkdownViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel()
) {
    val rootNavController = rememberNavController()
    val context = LocalContext.current

    val uiState by markdownViewModel.uiState.collectAsState()
    var openedFromHistory by remember { mutableStateOf(false) }

    // Handle file access errors from history
    LaunchedEffect(uiState) {
        if (uiState is MarkdownUiState.Error && openedFromHistory) {
            val uri = markdownViewModel.currentUri.value
            Toast.makeText(context, "文件无法访问，已从记录中移除", Toast.LENGTH_SHORT).show()
            if (uri != null) historyViewModel.deleteByUri(uri.toString())
            openedFromHistory = false
            markdownViewModel.reset()
            rootNavController.popBackStack(Routes.HOME, false)
        }
    }

    // Load initial URI if provided (deep link / intent)
    LaunchedEffect(initialUri) {
        if (initialUri != null) {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    initialUri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            markdownViewModel.loadFile(initialUri, persisted)
        }
    }

    // File picker
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val persisted = try {
                context.contentResolver.takePersistableUriPermission(
                    it, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            } catch (_: SecurityException) { false }
            openedFromHistory = false
            markdownViewModel.loadFile(it, persisted)
            rootNavController.navigate(Routes.VIEWER) {
                launchSingleTop = true
            }
        }
    }

    val openFilePicker = {
        filePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "application/pdf"))
    }

    val openRecord = { record: com.peng.markdownviewer.data.db.HistoryEntity ->
        openedFromHistory = true
        val recordUri = Uri.parse(record.uri)
        markdownViewModel.loadFile(recordUri, uriPersisted = false)
        rootNavController.navigate(Routes.VIEWER) {
            launchSingleTop = true
        }
    }

    // Start destination
    val startDestination = if (initialUri != null) Routes.VIEWER else Routes.HOME

    NavHost(
        navController = rootNavController,
        startDestination = if (startDestination == Routes.VIEWER) Routes.VIEWER else "main"
    ) {
        // Main screen with bottom nav
        composable("main") {
            MainScreen(
                markdownViewModel = markdownViewModel,
                historyViewModel = historyViewModel,
                themeViewModel = themeViewModel,
                onOpenFile = openFilePicker,
                onOpenRecord = openRecord,
                onNavigateToViewer = {
                    rootNavController.navigate(Routes.VIEWER) {
                        launchSingleTop = true
                    }
                }
            )
        }

        // Full-screen viewer (no bottom nav)
        composable(Routes.VIEWER) {
            ViewerScreen(
                viewModel = markdownViewModel,
                onNavigateBack = {
                    if (!rootNavController.popBackStack()) {
                        rootNavController.navigate("main") {
                            popUpTo(rootNavController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MainScreen(
    markdownViewModel: MarkdownViewModel,
    historyViewModel: HistoryViewModel,
    themeViewModel: ThemeViewModel,
    onOpenFile: () -> Unit,
    onOpenRecord: (com.peng.markdownviewer.data.db.HistoryEntity) -> Unit,
    onNavigateToViewer: () -> Unit
) {
    val tabNavController = rememberNavController()
    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val historyRecords by historyViewModel.historyRecords.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentRoute == item.route,
                        onClick = {
                            if (currentRoute != item.route) {
                                tabNavController.navigate(item.route) {
                                    popUpTo(tabNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = tabNavController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenFile = onOpenFile,
                    recentRecords = historyRecords.take(3),
                    onOpenRecord = onOpenRecord
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    historyRecords = historyRecords,
                    onOpenRecord = onOpenRecord,
                    onDeleteRecord = { historyViewModel.deleteRecord(it) },
                    onClearAll = { historyViewModel.deleteAll() }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    themeViewModel = themeViewModel,
                    onNavigateBack = {
                        tabNavController.navigate(Routes.HOME) {
                            popUpTo(tabNavController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    }
}
```

- [ ] **Step 2: Build to verify compilation**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt
git commit -m "feat(nav): restructure to bottom navigation bar with Home/Library/Settings tabs"
```

---

### Task 9: Simplify HomeScreen (remove top-bar icons)

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt`

- [ ] **Step 1: Remove navigation icon parameters and top bar actions**

The HomeScreen currently has `onNavigateToSettings` and `onNavigateToHistory` parameters used for top-bar icon buttons. Since navigation is now handled by the bottom bar, remove these:

1. Remove `onNavigateToSettings: () -> Unit` parameter
2. Remove `onNavigateToHistory: () -> Unit` parameter
3. Replace `GlassCenterAlignedTopAppBar` with a simple top bar or remove it entirely (the screen title is handled by the content itself)
4. Remove the history/settings `IconButton` actions from the top bar

The function signature changes from:
```kotlin
fun HomeScreen(
    onOpenFile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    recentRecords: List<HistoryEntity> = emptyList(),
    onOpenRecord: (HistoryEntity) -> Unit = {}
)
```

To:
```kotlin
fun HomeScreen(
    onOpenFile: () -> Unit,
    recentRecords: List<HistoryEntity> = emptyList(),
    onOpenRecord: (HistoryEntity) -> Unit = {}
)
```

Remove the `Scaffold` wrapper and `GlassCenterAlignedTopAppBar` entirely. The content should be the Column directly (since there's no top bar needed — the bottom nav provides navigation context). Remove the `actions` block that contained the Schedule and Settings icons.

Also remove the "查看全部" (View All) TextButton from the recent records section header, since users can now tap the Library tab.

Remove unused imports: `Icons.Rounded.Schedule`, `Icons.Rounded.Settings`, `GlassCenterAlignedTopAppBar`, `IconButton`, `Scaffold`, `ExperimentalMaterial3Api`, `stringResource`, `R`, `TextButton`.

- [ ] **Step 2: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/HomeScreen.kt
git commit -m "feat(home): remove top-bar nav icons, navigation handled by bottom bar"
```

---

### Task 10: Update SettingsScreen to remove back button

**Files:**
- Modify: `app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt`

- [ ] **Step 1: Remove back navigation from SettingsScreen**

Since SettingsScreen is now a tab (not a pushed screen), the back arrow and `onNavigateBack` callback are no longer needed. Remove:

1. The `onNavigateBack` parameter
2. The `GlassTopAppBar` with its `navigationIcon` back button
3. The `Scaffold` wrapper — the content Column becomes the root

The function signature changes from:
```kotlin
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel(),
    onNavigateBack: () -> Unit
)
```

To:
```kotlin
fun SettingsScreen(
    themeViewModel: ThemeViewModel = viewModel()
)
```

Remove the `Scaffold` and `GlassTopAppBar` wrapper. The `Column` with `verticalScroll` becomes the root composable. Adjust padding: add top padding to account for status bar (use `WindowInsets.statusBars` padding or a fixed top spacer).

Remove unused imports: `Icons.AutoMirrored.Rounded.ArrowBack`, `GlassTopAppBar`, `IconButton`, `Scaffold`.

- [ ] **Step 2: Update AppNavigation to stop passing onNavigateBack to SettingsScreen**

In AppNavigation.kt, the `SettingsScreen` call changes from:
```kotlin
SettingsScreen(
    themeViewModel = themeViewModel,
    onNavigateBack = { ... }
)
```
To:
```kotlin
SettingsScreen(
    themeViewModel = themeViewModel
)
```

- [ ] **Step 3: Build to verify**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/peng/markdownviewer/ui/screen/SettingsScreen.kt app/src/main/java/com/peng/markdownviewer/ui/AppNavigation.kt
git commit -m "feat(settings): remove back button, now accessed via bottom nav tab"
```

---

### Task 11: Final build verification and cleanup

**Files:**
- Possibly modify: any file with compilation issues

- [ ] **Step 1: Clean build**

Run: `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew clean assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Verify HistoryScreen is no longer referenced**

Check that `HistoryScreen` is no longer imported or called anywhere except its own file. It can remain in the codebase (the LibraryScreen will eventually fully replace it, and it serves as reference), but should not be in the navigation graph.

Run: `grep -r "HistoryScreen" --include="*.kt" app/src/main/java/ | grep -v "HistoryScreen.kt"`
Expected: No matches (or only the import in AppNavigation if still present — remove if so)

- [ ] **Step 3: Commit cleanup if needed**

```bash
git add -A
git commit -m "chore: remove unused HistoryScreen references"
```
