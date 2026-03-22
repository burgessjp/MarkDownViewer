# 历史记录 Room 迁移 + MD5 去重

**日期**: 2026-03-22
**状态**: 已批准

## 背景

当前历史记录存储在 DataStore 中，以 JSON 序列化方式管理，最多 20 条，按 URI 去重。存在两个问题：

1. **重复记录**：同一文件从微信打开时，由于 URI 不可持久化，会复制到本地缓存并生成新 URI，导致相同内容的文件产生多条历史记录
2. **条数限制**：20 条上限过于restrictive，且 DataStore + JSON 不适合存储大量结构化数据

## 目标

- 用 Room 数据库替代 DataStore 存储历史记录，去掉条数限制
- 用 MD5 校验实现内容级去重，解决微信等外部应用重复打开同一文件的问题
- 本地缓存文件名去掉时间戳前缀，改为保留原名 + 冲突序号
- 支持单条删除和清空全部，删除时联动删除本地缓存文件

## 设计

### 1. 数据层 — Room Entity、DAO、Database

**HistoryEntity**:

```kotlin
@Entity(
    tableName = "history",
    indices = [Index(value = ["contentMd5"], unique = true)]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,            // 原始 URI
    val fileName: String,       // 显示用文件名
    val contentMd5: String,     // 文件内容 MD5 哈希（UNIQUE 约束，天然防并发重复）
    val localCachePath: String?,// 本地缓存路径（外部文件才有）
    val fileSize: Long = 0,     // 文件大小（字节）
    val timestamp: Long         // 最后打开时间
)
```

**HistoryDao**:

```kotlin
@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE contentMd5 = :md5 LIMIT 1")
    suspend fun findByMd5(md5: String): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: HistoryEntity): Long

    @Query("UPDATE history SET timestamp = :timestamp, uri = :uri WHERE contentMd5 = :md5")
    suspend fun updateTimestamp(md5: String, uri: String, timestamp: Long)

    @Delete
    suspend fun delete(entity: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun deleteAll()
}
```

**AppDatabase**:

```kotlin
@Database(entities = [HistoryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
}
```

- `contentMd5` 列加 UNIQUE 索引，加速去重查询且防止并发插入重复
- `localCachePath` 可空，file picker 有持久权限时不需要本地缓存

### 2. 去重与文件缓存逻辑

**打开文件时的去重流程**:

```
用户打开文件 → 读取内容 → 计算 MD5
    ↓
查询 Room: findByMd5(md5)
    ├─ 找到 → 更新 timestamp，复用已有本地缓存文件，导航到查看页
    └─ 未找到 → 需要本地缓存？
         ├─ 是（外部 URI，无持久权限）→ copyToLocal() 保存文件，插入 Room 记录
         └─ 否（有持久权限）→ 直接插入 Room 记录（localCachePath = null）
```

**文件命名规则**（保留原名 + 冲突序号）:

```
history_cache/
  readme.md          ← 第一个 readme.md
  readme_1.md        ← 不同内容的第二个 readme.md
  article.md
```

检查目标路径是否存在，存在则递增序号直到找到可用名（上限 1000，超过则回退到 UUID 命名）。

**MD5 计算**:
- **文本文件** (Markdown/PlainText): 在 `FileRepository.readContent()` 读取文件时使用 `DigestInputStream` 顺便计算，零额外 IO。引入 `ReadResult(content: String, md5: String, fileSize: Long)` data class。
- **PDF 文件**: 在 `FileRepository` 中新增 `computeMd5(uri: Uri): Pair<String, Long>` 方法，流式读取原始字节计算 MD5 和文件大小，不需要解析 PDF 内容。

**MD5 在各层的传播**:
- `FileRepository.readContent()` 返回 `ReadResult`（含 md5, fileSize）
- `MarkdownViewModel.loadFile()` 中获取到 md5 后，调用 `HistoryRepository.addOrUpdateRecord()` 记录历史。历史记录的添加从 `AppNavigation` 移入 `ViewModel`，因为 ViewModel 拥有完整的文件信息。
- `MarkdownUiState` 不需要携带 md5/fileSize — 这些是内部数据，不影响 UI 展示。

### 3. Repository 层改造

**HistoryRepository**:
- 构造函数注入 `HistoryDao`（替代 DataStore）
- `getHistory(): Flow<List<HistoryEntity>>` — 代理 DAO 的 Flow
- `addOrUpdateRecord(uri, fileName, contentMd5, localCachePath, fileSize)` — 先 findByMd5，存在则调用 updateTimestamp 更新时间戳和 URI，不存在则 insert
- `deleteRecord(entity)` — 删 Room 记录 + 删 localCachePath 对应的缓存文件 + 释放 persistable URI permission（如有）
- `deleteAll()` — 清空记录 + 清空 history_cache 目录 + 释放所有 persistable URI permissions
- 移除所有 DataStore 历史记录相关代码和 JSON 序列化

**FileRepository**:
- `readContent()` 返回 `ReadResult(content, md5, fileSize)`
- `copyToLocal()` 去掉时间戳前缀，改为原名 + 冲突序号命名

### 4. ViewModel 层改造

**MarkdownViewModel**:
- `loadFile()` 中获取 ReadResult 后直接调用 `HistoryRepository.addOrUpdateRecord()`，历史记录添加从 AppNavigation 移入 ViewModel
- PDF 文件: `loadFile()` 中调用 `FileRepository.computeMd5()` 获取哈希后同样记录历史

**HistoryViewModel**:
- `historyRecords` 类型改为 `Flow<List<HistoryEntity>>`
- 新增 `deleteRecord(entity)` 和 `deleteAll()` 方法
- 移除旧 DataStore 逻辑

### 5. UI 层改造

**HistoryScreen**:
- 每条记录支持滑动删除（已有设计，可能已实现）
- 增加「清空全部」按钮，带确认对话框
- 去掉 20 条限制

### 6. 依赖与构建配置

**libs.versions.toml 新增**:

```toml
[versions]
room = "2.7.1"
ksp = "2.1.10-1.0.31"  # 必须与 Kotlin 版本匹配

[libraries]
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }

[plugins]
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

**build.gradle.kts**:
- 添加 `alias(libs.plugins.ksp)` 插件
- 添加 `room-runtime`、`room-ktx` 依赖
- 添加 `ksp(libs.room.compiler)` 注解处理
- Room 2.7.x 自带 ProGuard consumer rules，release 构建无需额外配置

### 7. 数据迁移

不迁移旧 DataStore 数据，新版本从空历史开始。升级后清理 DataStore 中的 `history_records` key。

### 8. 清理

- 移除 `HistoryRecord` data class
- 移除 `HistoryRepository` 中的 DataStore 历史记录代码
- DataStore 保留（ThemePreferenceRepository 仍在使用）

## 涉及文件

| 文件 | 改动 |
|------|------|
| `gradle/libs.versions.toml` | 新增 Room 依赖 |
| `app/build.gradle.kts` | 添加 KSP 插件和 Room 依赖 |
| `data/db/AppDatabase.kt` | 新增 |
| `data/db/HistoryEntity.kt` | 新增 |
| `data/db/HistoryDao.kt` | 新增 |
| `data/FileRepository.kt` | readContent 返回 ReadResult，copyToLocal 改命名 |
| `data/HistoryRepository.kt` | 重写，DataStore → Room |
| `viewmodel/MarkdownViewModel.kt` | 历史记录添加移入此处 |
| `viewmodel/HistoryViewModel.kt` | 适配新 Repository，新增删除方法 |
| `ui/screen/HistoryScreen.kt` | 清空按钮、去掉条数限制 |
| `ui/AppNavigation.kt` | 适配新的历史记录添加逻辑 |
| `MainActivity.kt` | 提供 AppDatabase 单例 |
