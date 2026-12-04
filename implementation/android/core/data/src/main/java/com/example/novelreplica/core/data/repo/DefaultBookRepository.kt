package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.BookRepository
import com.example.novelreplica.core.data.db.BookDao
import com.example.novelreplica.core.data.db.toEntity
import com.example.novelreplica.core.data.db.toModel
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [BookRepository] 默认实现：MockApi 取数 + Room `books` 表落地。
 *
 * 原版 `t_book` 只在"进入书籍"后写入（首页浏览不写，`research/reverse-engineering/data-flow.md §2.5`）；
 * 复刻为了书架/详情离线可渲染，列表/详情链路都会 upsert（设计选择，已记录）。
 */
class DefaultBookRepository(
    private val api: MockApi,
    private val bookDao: BookDao,
    private val clock: Clock = SystemWallClock,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : BookRepository {

    override suspend fun getBookList(kind: ListKind): List<BookSummary> = withContext(io) {
        val books = api.getBookList(kind)
        if (books.isNotEmpty()) {
            bookDao.upsertAll(books.map { it.toEntity(clock.nowMs()) })
        }
        books
    }

    override suspend fun getBookDetail(bookId: String): BookDetail = withContext(io) {
        val detail = api.getBookDetail(bookId)
        bookDao.upsert(detail.book.toEntity(clock.nowMs()))
        detail
    }

    override suspend fun getRankTabs(): List<RankTab> = withContext(io) {
        api.getRankTabs()
    }

    override suspend fun getRank(tabId: String): RankList = withContext(io) {
        val rank = api.getRank(tabId)
        val books = rank.pages.flatMap { page -> page.items }.mapNotNull { it.book }
        if (books.isNotEmpty()) {
            bookDao.upsertAll(books.map { it.toEntity(clock.nowMs()) })
        }
        rank
    }

    override suspend fun getCachedBook(bookId: String): BookSummary? = withContext(io) {
        bookDao.get(bookId)?.toModel()
    }

    override suspend fun getCachedBooks(bookIds: List<String>): List<BookSummary> = withContext(io) {
        if (bookIds.isEmpty()) return@withContext emptyList()
        val byId = bookDao.getByIds(bookIds).associateBy { it.bookId }
        bookIds.mapNotNull { id -> byId[id]?.toModel() }
    }
}
