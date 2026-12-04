package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.ShelfRepository
import com.example.novelreplica.core.data.db.BookshelfDao
import com.example.novelreplica.core.data.db.BookshelfEntity
import com.example.novelreplica.core.data.db.BookDao
import com.example.novelreplica.core.data.db.ReadingHistoryDao
import com.example.novelreplica.core.data.db.ReadingHistoryEntity
import com.example.novelreplica.core.data.db.toEntity
import com.example.novelreplica.core.data.db.toModel
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.model.ReadingHistory
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * [ShelfRepository] 默认实现：书架 + 阅读历史（`data-schema.md §2.4/§2.5`）。
 *
 * 无登录/云同步：书架纯本地（`ARCHITECTURE.md §2.2`）。
 */
class DefaultShelfRepository(
    private val shelfDao: BookshelfDao,
    private val historyDao: ReadingHistoryDao,
    private val bookDao: BookDao,
    private val clock: Clock = SystemWallClock,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ShelfRepository {

    override val shelf: Flow<List<BookshelfItem>> = shelfDao.observeAll().map { rows ->
        rows.map { entity ->
            entity.toModel(book = bookDao.get(entity.bookId)?.toModel())
        }
    }

    override suspend fun getShelf(): List<BookshelfItem> = withContext(io) {
        shelfDao.getAll().map { entity ->
            entity.toModel(book = bookDao.get(entity.bookId)?.toModel())
        }
    }

    override suspend fun addToShelf(bookId: String, addType: Int, book: BookSummary?): Boolean = withContext(io) {
        val now = clock.nowMs()
        if (book != null) {
            bookDao.upsert(book.toEntity(now))
        }
        val existing = shelfDao.get(bookId)
        if (existing != null) {
            false
        } else {
            shelfDao.upsert(
                BookshelfEntity(
                    bookId = bookId,
                    addType = addType,
                    addBookshelfTimeSec = now,
                    sortIndex = shelfDao.maxSortIndex() + 1,
                    lastReadTime = now,
                    updatedAt = now
                )
            )
            true
        }
    }

    override suspend fun removeFromShelf(bookId: String) = withContext(io) {
        shelfDao.delete(bookId)
    }

    override suspend fun isOnShelf(bookId: String): Boolean = withContext(io) {
        shelfDao.count(bookId) > 0
    }

    override suspend fun setPinned(bookId: String, pinned: Boolean) = withContext(io) {
        shelfDao.updatePinned(bookId, if (pinned) 1 else 0, clock.nowMs())
    }

    override suspend fun updateLastRead(bookId: String, timeMs: Long) = withContext(io) {
        shelfDao.updateLastRead(bookId, timeMs)
    }

    override suspend fun getHistory(limit: Int): List<ReadingHistory> = withContext(io) {
        historyDao.getRecent(limit).map { it.toModel() }
    }

    override suspend fun recordHistory(
        book: BookSummary,
        resource: String,
        pageInfoJson: String,
        timeMs: Long
    ) = withContext(io) {
        val now = clock.nowMs()
        val readTime = if (timeMs > 0) timeMs else now
        bookDao.upsert(book.toEntity(now))
        historyDao.upsert(
            ReadingHistoryEntity(
                bookId = book.bookId,
                bookName = book.name,
                authorName = book.author,
                coverUrl = book.coverUrl,
                bookType = 0,
                resource = resource,
                pageInfoJson = pageInfoJson,
                readTime = readTime,
                isDelete = 0,
                updatedAt = now
            )
        )
        // 阅读历史与书架最近阅读时间保持同步（原版 t_book_record 与书架行同一时刻更新）。
        if (shelfDao.count(book.bookId) > 0) {
            shelfDao.updateLastRead(book.bookId, readTime)
        }
    }

    override suspend fun clearHistory() = withContext(io) {
        historyDao.clear()
    }
}
