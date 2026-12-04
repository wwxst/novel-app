package com.example.novelreplica.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.novelreplica.core.data.DataModule

/**
 * Room 数据库 `replica.db` v1（`data-schema.md §2`）。
 *
 * 8 张表（T06 验收要求列出的全部表；`data-schema.md §2.9` 的可选 `reading_time` 未建，
 * 记录见 WAVE1-STATUS.md）：
 * `books` / `chapters` / `chapter_content_cache` / `bookshelf` / `reading_history` /
 * `reading_progress` / `chapter_progress` / `search_history`。
 *
 * - `exportSchema = true`：schema JSON 输出到 `core/data/schemas/1.json`（KSP 参数见 build.gradle.kts）；
 * - 迁移规则见 `data-schema.md §7`：以后加版本必须写 Migration，禁止 release 里 destructive fallback。
 */
@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        ChapterContentCacheEntity::class,
        BookshelfEntity::class,
        ReadingHistoryEntity::class,
        ReadingProgressEntity::class,
        ChapterProgressEntity::class,
        SearchHistoryEntity::class
    ],
    version = DataModule.DATABASE_VERSION,
    exportSchema = true
)
abstract class ReplicaDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao

    abstract fun chapterDao(): ChapterDao

    abstract fun chapterContentCacheDao(): ChapterContentCacheDao

    abstract fun bookshelfDao(): BookshelfDao

    abstract fun readingHistoryDao(): ReadingHistoryDao

    abstract fun progressDao(): ProgressDao

    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        /** 生产库（单进程、单例由 `ReplicaData` 持有）。 */
        fun build(context: Context, name: String = DataModule.DATABASE_NAME): ReplicaDatabase =
            Room.databaseBuilder(context.applicationContext, ReplicaDatabase::class.java, name).build()

        /**
         * 内存库：仅用于 JVM/instrumented 测试。
         * 需要 Android Context（JVM 单测需 Robolectric 或 instrumented 环境）。
         */
        fun inMemory(context: Context): ReplicaDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, ReplicaDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }
}
