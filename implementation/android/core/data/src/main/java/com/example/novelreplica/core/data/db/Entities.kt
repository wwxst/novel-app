package com.example.novelreplica.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room 实体（`architecture/data-schema.md §2`）。
 *
 * 约定：
 * - 列名 = 原版 DDL 列名（snake_case），Kotlin 属性用 camelCase + `@ColumnInfo`；
 * - 主键 `book_id` / `chapter_id` 一律 TEXT（原版 19 位雪花 ID，超出 Int 范围）；
 * - 时间戳统一 INTEGER 毫秒（原版混用秒/毫秒，复刻统一为毫秒）；
 * - 每表带 `updated_at`（设计选择：便于缓存失效与调试）。
 */

/** 表 `books`（对应原版 `t_book`）。 */
@Entity(
    tableName = "books",
    indices = [
        Index(value = ["name"]),
        Index(value = ["score"], orders = [Index.Order.DESC])
    ]
)
data class BookEntity(
    @PrimaryKey
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "short_name")
    val shortName: String? = null,
    @ColumnInfo(name = "author")
    val author: String = "",
    @ColumnInfo(name = "author_id")
    val authorId: String? = null,
    @ColumnInfo(name = "abstraction")
    val abstraction: String = "",
    @ColumnInfo(name = "category")
    val category: String = "",
    /** 逗号分隔（原版同类字段即字符串）。 */
    @ColumnInfo(name = "tags")
    val tags: String = "",
    @ColumnInfo(name = "serial_count")
    val serialCount: Int = 0,
    @ColumnInfo(name = "last_serial_count")
    val lastSerialCount: Int = 0,
    @ColumnInfo(name = "is_finish")
    val isFinish: Int = 0,
    @ColumnInfo(name = "word_number")
    val wordNumber: Long = 0L,
    /** 原版 score 是字符串（"9.9"），保持字符串避免精度争议。 */
    @ColumnInfo(name = "score")
    val score: String = "",
    @ColumnInfo(name = "read_count")
    val readCount: Long = 0L,
    @ColumnInfo(name = "cover_url")
    val coverUrl: String = "",
    @ColumnInfo(name = "small_cover_url")
    val smallCoverUrl: String? = null,
    /** 封面主色（`#383030` 形态）。 */
    @ColumnInfo(name = "color_dominate")
    val colorDominate: String = "",
    @ColumnInfo(name = "last_chapter_title")
    val lastChapterTitle: String = "",
    @ColumnInfo(name = "last_chapter_update_time")
    val lastChapterUpdateTime: Long = 0L,
    @ColumnInfo(name = "platform")
    val platform: String = "",
    @ColumnInfo(name = "source")
    val source: String = "",
    @ColumnInfo(name = "is_ebook")
    val isEbook: Int = 0,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/** 表 `chapters`（目录，对应原版目录缓存 + `t_book_content_detail`）。 */
@Entity(
    tableName = "chapters",
    primaryKeys = ["book_id", "chapter_id"],
    indices = [
        Index(value = ["book_id", "chapter_index"], unique = true)
    ]
)
data class ChapterEntity(
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    /** 0 基，唯一于 (book_id, chapter_index)。 */
    @ColumnInfo(name = "chapter_index")
    val chapterIndex: Int,
    @ColumnInfo(name = "title")
    val title: String = "",
    @ColumnInfo(name = "word_count")
    val wordCount: Int = 0,
    @ColumnInfo(name = "update_time")
    val updateTime: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/** 表 `chapter_content_cache`（正文章节缓存索引；正文本体在文件里）。 */
@Entity(
    tableName = "chapter_content_cache",
    primaryKeys = ["book_id", "chapter_id"],
    indices = [Index(value = ["last_access_ms"])]
)
data class ChapterContentCacheEntity(
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    /** 相对 `filesDir`，如 `chapters/<bookId>/<chapterId>.json`。 */
    @ColumnInfo(name = "file_path")
    val filePath: String,
    @ColumnInfo(name = "expire_at_ms")
    val expireAtMs: Long,
    /** 默认 86_400_000（24h）。 */
    @ColumnInfo(name = "ttl_ms")
    val ttlMs: Long,
    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long = 0L,
    @ColumnInfo(name = "last_access_ms")
    val lastAccessMs: Long = 0L
)

/** 表 `bookshelf`（对应原版 `t_bookshelf`）。 */
@Entity(tableName = "bookshelf")
data class BookshelfEntity(
    @PrimaryKey
    @ColumnInfo(name = "book_id")
    val bookId: String,
    /** 加入方式。 */
    @ColumnInfo(name = "add_type")
    val addType: Int = 0,
    @ColumnInfo(name = "add_bookshelf_time_sec")
    val addBookshelfTimeSec: Long = 0L,
    @ColumnInfo(name = "is_pinned")
    val isPinned: Int = 0,
    @ColumnInfo(name = "pinned_time")
    val pinnedTime: Long = 0L,
    @ColumnInfo(name = "is_asterisked")
    val isAsterisked: Int = 0,
    @ColumnInfo(name = "is_chased_updates")
    val isChasedUpdates: Int = 0,
    /** 分组 id；复刻不做分组 UI，默认 "0"。 */
    @ColumnInfo(name = "booklist_id")
    val booklistId: String = "0",
    /** 复刻新增：拖拽排序（设计选择）。 */
    @ColumnInfo(name = "sort_index")
    val sortIndex: Int = 0,
    @ColumnInfo(name = "last_read_time")
    val lastReadTime: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/** 表 `reading_history`（对应原版 `t_book_record`）。冗余字段必留。 */
@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "book_name")
    val bookName: String = "",
    @ColumnInfo(name = "author_name")
    val authorName: String = "",
    @ColumnInfo(name = "cover_url")
    val coverUrl: String = "",
    /** 0=小说（原版 0/2，复刻只有 0）。 */
    @ColumnInfo(name = "book_type")
    val bookType: Int = 0,
    /** 来源入口（原版实测 "排行榜"）。 */
    @ColumnInfo(name = "resource")
    val resource: String = "",
    @ColumnInfo(name = "page_info_json")
    val pageInfoJson: String = "",
    @ColumnInfo(name = "read_time")
    val readTime: Long = 0L,
    @ColumnInfo(name = "is_delete")
    val isDelete: Int = 0,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/**
 * 表 `reading_progress`（最近断点，对应原版 `t_recent_book_read_progress`）——**核心**。
 *
 * 锚点字段（paragraph/char/offset 三件套）是数据资产，任何迁移不得丢列（`data-schema.md §7.3`）。
 */
@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    @ColumnInfo(name = "chapter_index")
    val chapterIndex: Int,
    /** 0 基；仅同一 layout_fingerprint 下有效。 */
    @ColumnInfo(name = "page_index")
    val pageIndex: Int,
    /** 原名 paragraph_id（0 基段落下标）。 */
    @ColumnInfo(name = "paragraph_index")
    val paragraphIndex: Int = 0,
    @ColumnInfo(name = "line_in_paragraph_offset")
    val lineInParagraphOffset: Int = 0,
    /** 原名 start_element_offset 的等价物（段内字符偏移，主锚点）。 */
    @ColumnInfo(name = "char_offset_in_paragraph")
    val charOffsetInParagraph: Int = 0,
    /** 复刻新增：章内字符偏移（跨段落兜底锚点）。 */
    @ColumnInfo(name = "char_offset_in_chapter")
    val charOffsetInChapter: Int = 0,
    @ColumnInfo(name = "container_index")
    val containerIndex: Int = 0,
    @ColumnInfo(name = "element_index")
    val elementIndex: Int = 0,
    @ColumnInfo(name = "element_offset")
    val elementOffset: Int = 0,
    @ColumnInfo(name = "book_page_progress")
    val bookPageProgress: Float = 0f,
    @ColumnInfo(name = "chapter_progress_rate")
    val chapterProgressRate: Float = 0f,
    @ColumnInfo(name = "total_chapter_progress_rate")
    val totalChapterProgressRate: Float = 0f,
    /** 复刻新增：排版参数指纹（`data-schema.md §3.3`）。 */
    @ColumnInfo(name = "layout_fingerprint")
    val layoutFingerprint: String = "",
    @ColumnInfo(name = "book_type")
    val bookType: String = "READ",
    @ColumnInfo(name = "genre_type")
    val genreType: String = "NOVEL",
    /** 0=原始消费 / 1=已加工。 */
    @ColumnInfo(name = "update_state")
    val updateState: Int = 1,
    @ColumnInfo(name = "ms_timestamp")
    val msTimestamp: Long = 0L,
    @ColumnInfo(name = "create_timestamp_ms")
    val createTimestampMs: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/** 表 `chapter_progress`（逐章断点，对应原版 `t_chapter_read_progress`）。 */
@Entity(
    tableName = "chapter_progress",
    primaryKeys = ["book_id", "chapter_id"],
    indices = [Index(value = ["book_id"])]
)
data class ChapterProgressEntity(
    @ColumnInfo(name = "book_id")
    val bookId: String,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    @ColumnInfo(name = "chapter_progress_rate")
    val chapterProgressRate: Float = 0f,
    @ColumnInfo(name = "is_finished")
    val isFinished: Int = 0,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L
)

/** 表 `search_history`（对应原版 `t_search_record`）。 */
@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "keyword")
    val keyword: String,
    @ColumnInfo(name = "update_time")
    val updateTime: Long = 0L,
    /** 复刻新增：去重合并计数。 */
    @ColumnInfo(name = "hit_count")
    val hitCount: Int = 1
)
