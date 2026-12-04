package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.db.BookDao
import com.example.novelreplica.core.data.db.BookEntity
import com.example.novelreplica.core.data.db.BookshelfDao
import com.example.novelreplica.core.data.db.BookshelfEntity
import com.example.novelreplica.core.data.db.ChapterContentCacheDao
import com.example.novelreplica.core.data.db.ChapterContentCacheEntity
import com.example.novelreplica.core.data.db.ChapterDao
import com.example.novelreplica.core.data.db.ChapterEntity
import com.example.novelreplica.core.data.db.ChapterProgressEntity
import com.example.novelreplica.core.data.db.ProgressDao
import com.example.novelreplica.core.data.db.ReadingHistoryDao
import com.example.novelreplica.core.data.db.ReadingHistoryEntity
import com.example.novelreplica.core.data.db.ReadingProgressEntity
import com.example.novelreplica.core.data.db.SearchHistoryDao
import com.example.novelreplica.core.data.db.SearchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * DAO 的内存 Fake（JVM 单测用）。
 *
 * 语义与 DAO 契约一致（排序/上限/事务），刻意不依赖 Room/Robolectric，
 * 使 T06 的仓库逻辑可在纯 JVM 上确定性验证。
 * 真 Room 的 schema/DDL 由 KSP 编译期校验 + `core/data/schemas/1.json` 保证。
 */

class FakeBookDao : BookDao {
    val rows: LinkedHashMap<String, BookEntity> = LinkedHashMap()

    override suspend fun upsert(book: BookEntity) {
        rows[book.bookId] = book
    }

    override suspend fun upsertAll(books: List<BookEntity>) {
        books.forEach { rows[it.bookId] = it }
    }

    override suspend fun get(bookId: String): BookEntity? = rows[bookId]

    override suspend fun getByIds(bookIds: List<String>): List<BookEntity> = bookIds.mapNotNull { rows[it] }

    override suspend fun searchByName(keyword: String, limit: Int): List<BookEntity> =
        rows.values
            .filter { it.name.contains(keyword) || it.author.contains(keyword) }
            .sortedByDescending { it.readCount }
            .take(limit)

    override suspend fun topByScore(limit: Int): List<BookEntity> =
        rows.values.sortedByDescending { it.score }.take(limit)

    override suspend fun count(): Int = rows.size

    override suspend fun clear() {
        rows.clear()
    }
}

class FakeChapterDao : ChapterDao {
    val rows: LinkedHashMap<Pair<String, String>, ChapterEntity> = LinkedHashMap()

    override suspend fun upsertAll(chapters: List<ChapterEntity>) {
        chapters.forEach { rows[it.bookId to it.chapterId] = it }
    }

    override suspend fun upsert(chapter: ChapterEntity) {
        rows[chapter.bookId to chapter.chapterId] = chapter
    }

    override suspend fun getCatalog(bookId: String): List<ChapterEntity> =
        rows.values.filter { it.bookId == bookId }.sortedBy { it.chapterIndex }

    override suspend fun get(bookId: String, chapterId: String): ChapterEntity? =
        rows[bookId to chapterId]

    override suspend fun count(bookId: String): Int = rows.values.count { it.bookId == bookId }

    override suspend fun lastUpdatedAt(bookId: String): Long? =
        rows.values.filter { it.bookId == bookId }.maxOfOrNull { it.updatedAt }

    override suspend fun deleteByBook(bookId: String) {
        rows.keys.filter { it.first == bookId }.forEach { rows.remove(it) }
    }
}

class FakeChapterContentCacheDao : ChapterContentCacheDao {
    val rows: LinkedHashMap<Pair<String, String>, ChapterContentCacheEntity> = LinkedHashMap()

    override suspend fun upsert(entry: ChapterContentCacheEntity) {
        rows[entry.bookId to entry.chapterId] = entry
    }

    override suspend fun get(bookId: String, chapterId: String): ChapterContentCacheEntity? =
        rows[bookId to chapterId]

    override suspend fun getByBook(bookId: String): List<ChapterContentCacheEntity> =
        rows.values.filter { it.bookId == bookId }

    override suspend fun totalSizeBytes(): Long = rows.values.sumOf { it.sizeBytes }

    override suspend fun getLru(limit: Int): List<ChapterContentCacheEntity> =
        rows.values.sortedBy { it.lastAccessMs }.take(limit)

    override suspend fun touch(bookId: String, chapterId: String, nowMs: Long) {
        val key = bookId to chapterId
        rows[key]?.let { rows[key] = it.copy(lastAccessMs = nowMs) }
    }

    override suspend fun delete(bookId: String, chapterId: String) {
        rows.remove(bookId to chapterId)
    }

    override suspend fun deleteByBook(bookId: String) {
        rows.keys.filter { it.first == bookId }.forEach { rows.remove(it) }
    }

    override suspend fun clear() {
        rows.clear()
    }
}

class FakeBookshelfDao : BookshelfDao {
    val rows: LinkedHashMap<String, BookshelfEntity> = LinkedHashMap()
    private val changes = MutableStateFlow(0)

    private fun sorted(): List<BookshelfEntity> = rows.values.sortedWith(
        compareByDescending<BookshelfEntity> { it.isPinned }
            .thenByDescending { it.lastReadTime }
            .thenByDescending { it.addBookshelfTimeSec }
            .thenBy { it.sortIndex }
    )

    override suspend fun getAll(): List<BookshelfEntity> = sorted()

    override fun observeAll(): Flow<List<BookshelfEntity>> = changes.map { sorted() }

    override suspend fun get(bookId: String): BookshelfEntity? = rows[bookId]

    override suspend fun upsert(item: BookshelfEntity) {
        rows[item.bookId] = item
        changes.value++
    }

    override suspend fun delete(bookId: String) {
        rows.remove(bookId)
        changes.value++
    }

    override suspend fun count(bookId: String): Int = if (rows.containsKey(bookId)) 1 else 0

    override suspend fun updateLastRead(bookId: String, timeMs: Long) {
        rows[bookId]?.let { rows[bookId] = it.copy(lastReadTime = timeMs, updatedAt = timeMs) }
        changes.value++
    }

    override suspend fun updatePinned(bookId: String, pinned: Int, timeMs: Long) {
        rows[bookId]?.let {
            rows[bookId] = it.copy(isPinned = pinned, pinnedTime = timeMs, updatedAt = timeMs)
        }
        changes.value++
    }

    override suspend fun maxSortIndex(): Int = rows.values.maxOfOrNull { it.sortIndex } ?: -1
}

class FakeReadingHistoryDao : ReadingHistoryDao {
    val rows: LinkedHashMap<String, ReadingHistoryEntity> = LinkedHashMap()

    override suspend fun getRecent(limit: Int): List<ReadingHistoryEntity> =
        rows.values.filter { it.isDelete == 0 }.sortedByDescending { it.readTime }.take(limit)

    override suspend fun get(bookId: String): ReadingHistoryEntity? = rows[bookId]

    override suspend fun upsert(history: ReadingHistoryEntity) {
        rows[history.bookId] = history
    }

    override suspend fun softDelete(bookId: String) {
        rows[bookId]?.let { rows[bookId] = it.copy(isDelete = 1) }
    }

    override suspend fun clear() {
        rows.clear()
    }
}

class FakeProgressDao : ProgressDao {
    val recentRows: LinkedHashMap<String, ReadingProgressEntity> = LinkedHashMap()
    val chapterRows: LinkedHashMap<Pair<String, String>, ChapterProgressEntity> = LinkedHashMap()

    override suspend fun getRecent(bookId: String): ReadingProgressEntity? = recentRows[bookId]

    override suspend fun upsertRecent(progress: ReadingProgressEntity) {
        recentRows[progress.bookId] = progress
    }

    override suspend fun getChapter(bookId: String, chapterId: String): ChapterProgressEntity? =
        chapterRows[bookId to chapterId]

    override suspend fun getChapters(bookId: String): List<ChapterProgressEntity> =
        chapterRows.values.filter { it.bookId == bookId }.sortedBy { it.chapterId }

    override suspend fun upsertChapter(progress: ChapterProgressEntity) {
        chapterRows[progress.bookId to progress.chapterId] = progress
    }

    override suspend fun clearRecent() {
        recentRows.clear()
    }

    override suspend fun clearChapters() {
        chapterRows.clear()
    }
}

class FakeSearchHistoryDao : SearchHistoryDao {
    val rows: LinkedHashMap<String, SearchHistoryEntity> = LinkedHashMap()

    override suspend fun getRecent(limit: Int): List<SearchHistoryEntity> =
        rows.values.sortedByDescending { it.updateTime }.take(limit)

    override suspend fun get(keyword: String): SearchHistoryEntity? = rows[keyword]

    override suspend fun upsert(history: SearchHistoryEntity) {
        rows[history.keyword] = history
    }

    override suspend fun delete(keyword: String) {
        rows.remove(keyword)
    }

    override suspend fun clear() {
        rows.clear()
    }

    override suspend fun trimTo(max: Int) {
        rows.values
            .sortedByDescending { it.updateTime }
            .drop(max)
            .forEach { rows.remove(it.keyword) }
    }
}
