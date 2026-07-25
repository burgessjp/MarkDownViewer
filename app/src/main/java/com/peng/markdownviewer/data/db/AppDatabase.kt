package com.peng.markdownviewer.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HistoryEntity::class,
        HistoryFtsEntity::class,
        FolderEntity::class, LibraryFileEntity::class, LibraryFtsEntity::class,
    ],
    version = 5
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun folderDao(): FolderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN isFavorited INTEGER NOT NULL DEFAULT 0")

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

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS document_tag_cross_ref (
                        documentId INTEGER NOT NULL,
                        tagId INTEGER NOT NULL,
                        PRIMARY KEY (documentId, tagId),
                        FOREIGN KEY (documentId) REFERENCES history(id) ON DELETE CASCADE,
                        FOREIGN KEY (tagId) REFERENCES tags(id) ON DELETE CASCADE
                    )
                """.trimIndent())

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN scrollPosition INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE history ADD COLUMN contentLength INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE history ADD COLUMN preview TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS history_fts USING FTS4(fileName TEXT, content TEXT)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS folders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        treeUri TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS library_files (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        folderId INTEGER NOT NULL,
                        docUri TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        relativePath TEXT NOT NULL,
                        lastModified INTEGER NOT NULL,
                        size INTEGER NOT NULL,
                        preview TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_library_files_docUri ON library_files (docUri)")
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS library_fts USING FTS4(fileName TEXT, content TEXT)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 标签系统整体移除（含预设与用户数据）
                db.execSQL("DROP TABLE IF EXISTS document_tag_cross_ref")
                db.execSQL("DROP TABLE IF EXISTS tags")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "markdown_viewer.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
