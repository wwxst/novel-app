package com.example.novelreplica.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * DAO 契约（`architecture/data-schema.md §2`）。
 *
 * 每个查询对应一个页面需求：
 * - [BookDao]：首页/书架/搜索的书目投影；
 * - [ChapterDao]：目录（按 chapter_index 排序）与章节边界；
 * - [ChapterContentCacheDao]：正文缓存索引（TTL / LRU / 按书清理）；
 * - [BookshelfDao]：书架列表（置顶 > 最近阅读 > 加入时间）与操作；
 * - [ReadingHistoryDao]：阅读历史；
 * - [ProgressDao]：最近进度 + 逐章进度（同一事务写两张表）；
 * - [SearchHistoryDao]：搜索历史（去重上限）。
 */
@Dao
interface BookDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(books: List<BookEntity>)

    @Query("SELECT * FROM books WHERE book_id = :bookId")
    suspend fun get(bookId: String): BookEntity?

    @Query("SELECT * FROM books WHERE book_id IN (:bookIds)")
    suspend fun getByIds(bookIds: List<String>): List<BookEntity>

    @Query(
        "SELECT * FROM books WHERE name LIKE '%' || :keyword || '%' " +
            "OR author LIKE '%' || :keyword || '%' " +
            "ORDER BY read_count DESC LIMIT :limit"
    )
    suspend fun searchByName(keyword: String, limit: Int): List<BookEntity>

    @Query("SELECT * FROM books ORDER BY score DESC, read_count DESC LIMIT :limit")
    suspend fun topByScore(limit: Int): List<BookEntity>

    @Query("SELECT COUNT(*) FROM books")
    suspend fun count(): Int

    @Query("DELETE FROM books")
    suspend fun clear()
}

@Dao
interface ChapterDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(chapters: List<ChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(chapter: ChapterEntity)

    /** 目录：按 chapter_index 升序（排序不动，`data-schema.md §2.2`）。 */
    @Query("SELECT * FROM chapters WHERE book_id = :bookId ORDER BY chapter_index ASC")
    suspend fun getCatalog(bookId: String): List<ChapterEntity>

    @Query("SELECT * FROM chapters WHERE book_id = :bookId AND chapter_id = :chapterId")
    suspend fun get(bookId: String, chapterId: String): ChapterEntity?

    @Query("SELECT COUNT(*) FROM chapters WHERE book_id = :bookId")
    suspend fun count(bookId: String): Int

    /** 目录最近一次落库时间（目录 TTL 24h 判定用）。 */
    @Query("SELECT MAX(updated_at) FROM chapters WHERE book_id = :bookId")
    suspend fun lastUpdatedAt(bookId: String): Long?

    @Query("DELETE FROM chapters WHERE book_id = :bookId")
    suspend fun deleteByBook(bookId: String)
}

@Dao
interface ChapterContentCacheDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ChapterContentCacheEntity)

    @Query("SELECT * FROM chapter_content_cache WHERE book_id = :bookId AND chapter_id = :chapterId")
    suspend fun get(bookId: String, chapterId: String): ChapterContentCacheEntity?

    @Query("SELECT * FROM chapter_content_cache WHERE book_id = :bookId")
    suspend fun getByBook(bookId: String): List<ChapterContentCacheEntity>

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM chapter_content_cache")
    suspend fun totalSizeBytes(): Long

    /** LRU 候选（最久未访问在前）。 */
    @Query("SELECT * FROM chapter_content_cache ORDER BY last_access_ms ASC LIMIT :limit")
    suspend fun getLru(limit: Int): List<ChapterContentCacheEntity>

    @Query(
        "UPDATE chapter_content_cache SET last_access_ms = :nowMs " +
            "WHERE book_id = :bookId AND chapter_id = :chapterId"
    )
    suspend fun touch(bookId: String, chapterId: String, nowMs: Long)

    @Query("DELETE FROM chapter_content_cache WHERE book_id = :bookId AND chapter_id = :chapterId")
    suspend fun delete(bookId: String, chapterId: String)

    @Query("DELETE FROM chapter_content_cache WHERE book_id = :bookId")
    suspend fun deleteByBook(bookId: String)

    @Query("DELETE FROM chapter_content_cache")
    suspend fun clear()
}

@Dao
interface BookshelfDao {

    /** 书架排序：置顶 > 最近阅读 > 加入时间。 */
    @Query(
        "SELECT * FROM bookshelf ORDER BY is_pinned DESC, last_read_time DESC, " +
            "add_bookshelf_time_sec DESC, sort_index ASC"
    )
    suspend fun getAll(): List<BookshelfEntity>

    @Query(
        "SELECT * FROM bookshelf ORDER BY is_pinned DESC, last_read_time DESC, " +
            "add_bookshelf_time_sec DESC, sort_index ASC"
    )
    fun observeAll(): Flow<List<BookshelfEntity>>

    @Query("SELECT * FROM bookshelf WHERE book_id = :bookId")
    suspend fun get(bookId: String): BookshelfEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BookshelfEntity)

    @Query("DELETE FROM bookshelf WHERE book_id = :bookId")
    suspend fun delete(bookId: String)

    @Query("SELECT COUNT(*) FROM bookshelf WHERE book_id = :bookId")
    suspend fun count(bookId: String): Int

    @Query("UPDATE bookshelf SET last_read_time = :timeMs, updated_at = :timeMs WHERE book_id = :bookId")
    suspend fun updateLastRead(bookId: String, timeMs: Long)

    @Query(
        "UPDATE bookshelf SET is_pinned = :pinned, pinned_time = :timeMs, updated_at = :timeMs " +
            "WHERE book_id = :bookId"
    )
    suspend fun updatePinned(bookId: String, pinned: Int, timeMs: Long)

    @Query("SELECT COALESCE(MAX(sort_index), -1) FROM bookshelf")
    suspend fun maxSortIndex(): Int
}

@Dao
interface ReadingHistoryDao {

    @Query("SELECT * FROM reading_history WHERE is_delete = 0 ORDER BY read_time DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ReadingHistoryEntity>

    @Query("SELECT * FROM reading_history WHERE book_id = :bookId")
    suspend fun get(bookId: String): ReadingHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: ReadingHistoryEntity)

    /** 软删除（原版有 `is_delete` 语义）。 */
    @Query("UPDATE reading_history SET is_delete = 1 WHERE book_id = :bookId")
    suspend fun softDelete(bookId: String)

    @Query("DELETE FROM reading_history")
    suspend fun clear()
}

@Dao
interface ProgressDao {

    @Query("SELECT * FROM reading_progress WHERE book_id = :bookId")
    suspend fun getRecent(bookId: String): ReadingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(progress: ReadingProgressEntity)

    @Query("SELECT * FROM chapter_progress WHERE book_id = :bookId AND chapter_id = :chapterId")
    suspend fun getChapter(bookId: String, chapterId: String): ChapterProgressEntity?

    @Query("SELECT * FROM chapter_progress WHERE book_id = :bookId ORDER BY chapter_id ASC")
    suspend fun getChapters(bookId: String): List<ChapterProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(progress: ChapterProgressEntity)

    /** 同一事务写 `reading_progress` + `chapter_progress`（`data-schema.md §3.5`）。 */
    @Transaction
    suspend fun save(recent: ReadingProgressEntity, chapter: ChapterProgressEntity) {
        upsertRecent(recent)
        upsertChapter(chapter)
    }

    @Query("DELETE FROM reading_progress")
    suspend fun clearRecent()

    @Query("DELETE FROM chapter_progress")
    suspend fun clearChapters()
}

@Dao
interface SearchHistoryDao {

    @Query("SELECT * FROM search_history ORDER BY update_time DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<SearchHistoryEntity>

    @Query("SELECT * FROM search_history WHERE keyword = :keyword")
    suspend fun get(keyword: String): SearchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(history: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE keyword = :keyword")
    suspend fun delete(keyword: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    /** 只保留最近 [max] 条（`SearchRepository.MAX_HISTORY`）。 */
    @Query(
        "DELETE FROM search_history WHERE keyword NOT IN " +
            "(SELECT keyword FROM search_history ORDER BY update_time DESC LIMIT :max)"
    )
    suspend fun trimTo(max: Int)
}
