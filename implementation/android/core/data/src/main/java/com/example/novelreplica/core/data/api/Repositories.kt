package com.example.novelreplica.core.data.api

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ChapterProgress
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.model.ReadingHistory
import com.example.novelreplica.core.model.ReadingProgress
import com.example.novelreplica.core.model.SearchHistory
import com.example.novelreplica.core.model.SearchResult
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.net.api.ListKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 书籍数据仓库：mock 后端 + Room `books` 表落地（`ARCHITECTURE.md §4 M9`）。
 *
 * 所有方法均为 suspend，调用方负责切线程（实现内部已使用 IO 调度器）。
 * 失败时抛 [com.example.novelreplica.core.net.api.ApiException]（由 MockApi 抛出）。
 */
interface BookRepository {
    /** 列表投影：书架/首页推荐/搜索结果共用（对应 `MockApi.getBookList`）。 */
    suspend fun getBookList(kind: ListKind = ListKind.RECOMMEND): List<BookSummary>

    suspend fun getBookDetail(bookId: String): BookDetail

    suspend fun getRankTabs(): List<RankTab>

    /** 榜单；[RankList.pages] 每页 4+4（横向分页）。 */
    suspend fun getRank(tabId: String): RankList

    /** Room 缓存命中的书（无则 null）。 */
    suspend fun getCachedBook(bookId: String): BookSummary?

    /** Room 缓存命中的多本书（用于书架 join；保持入参顺序，缺失项跳过）。 */
    suspend fun getCachedBooks(bookIds: List<String>): List<BookSummary>
}

/**
 * 章节数据仓库：目录（Room `chapters`）+ 正文（文件缓存 TTL 信封，`data-schema.md §2.3/§5`）。
 *
 * 正文**不进 DB**：Room 只存缓存索引，正文写 `files/chapters/<bookId>/<chapterId>.json`。
 */
interface ChapterRepository {
    /** 目录；缓存 24h 内直接命中（[forceRefresh] = true 强制重新拉取）。 */
    suspend fun getCatalog(bookId: String, forceRefresh: Boolean = false): Catalog

    /** 正文；缓存新鲜则命中（[forceRefresh] = true 强制重新拉取）。 */
    suspend fun getChapter(bookId: String, chapterId: String, forceRefresh: Boolean = false): ChapterContent

    /** 按书清理缓存（设置页「清理缓存」）：正文文件 + 索引 + 目录。 */
    suspend fun clearBookCache(bookId: String)

    /** 当前缓存总大小（`chapter_content_cache.size_bytes` 汇总，供设置页展示）。 */
    suspend fun cacheSizeBytes(): Long

    /** LRU 淘汰至 [CacheConfig.MAX_BYTES] 以内；返回被淘汰的条目数。 */
    suspend fun evictLruIfNeeded(): Int
}

/**
 * 书架 + 阅读历史（`data-schema.md §2.4/§2.5`，原版 `t_bookshelf` / `t_book_record`）。
 */
interface ShelfRepository {
    /** 书架列表（置顶 > 最近阅读 > 加入时间；带书籍投影）。 */
    val shelf: Flow<List<BookshelfItem>>

    suspend fun getShelf(): List<BookshelfItem>

    /** 加入书架；[book] 非空时同时写 `books` 表（保证书架可渲染）。@return 是否为新加入 */
    suspend fun addToShelf(bookId: String, addType: Int = 0, book: BookSummary? = null): Boolean

    suspend fun removeFromShelf(bookId: String)

    suspend fun isOnShelf(bookId: String): Boolean

    /** 置顶/取消置顶。 */
    suspend fun setPinned(bookId: String, pinned: Boolean)

    /** 更新书架「最近阅读」时间（排序用）。 */
    suspend fun updateLastRead(bookId: String, timeMs: Long)

    suspend fun getHistory(limit: Int = 50): List<ReadingHistory>

    /** 写阅读历史（冗余书名/作者/封面，`data-schema.md §2.5`）。 */
    suspend fun recordHistory(
        book: BookSummary,
        resource: String = "home",
        pageInfoJson: String = "",
        timeMs: Long = 0L
    )

    suspend fun clearHistory()
}

/**
 * 阅读进度仓库（`data-schema.md §3.5`、`ARCHITECTURE.md §6.4`）。
 *
 * 写入策略：翻页只更新内存（[update]）→ 每 20s（[flushIfDue]）+ 切章/退出（[saveNow]/[flush]）
 * 聚合落库，对齐原版实测 ~21.5s 聚合窗口。
 */
interface ProgressRepository {
    /** 当前阅读进度（内存，StateFlow）。 */
    val current: StateFlow<ReadingProgress?>

    /** 从 DB 读最近进度（无则 null）。 */
    suspend fun load(bookId: String): ReadingProgress?

    /** 翻页：只更新内存并置脏（不写库）。 */
    fun update(progress: ReadingProgress)

    /** 立即落库（事务写 `reading_progress` + `chapter_progress`）；@return 是否有写入 */
    suspend fun flush(): Boolean

    /** 若距上次落库 ≥20s 且脏，则落库；@return 是否写入 */
    suspend fun flushIfDue(): Boolean

    /** 立即保存（切章 / Activity onStop）：写内存后强制 flush。 */
    suspend fun saveNow(progress: ReadingProgress)

    suspend fun getChapterProgress(bookId: String, chapterId: String): ChapterProgress?

    suspend fun getChapterProgresses(bookId: String): List<ChapterProgress>

    /** SP 快速恢复键 `key_last_chapter_id_list`（原版冷启动先读 KV 再读 DB）。 */
    fun lastChapterId(): String?

    fun setLastChapterId(chapterId: String)

    /** 启动 20s 聚合循环（在阅读期间调用；scope 结束即停止）。 */
    fun startAutoFlush(scope: kotlinx.coroutines.CoroutineScope, intervalMs: Long = AUTO_FLUSH_INTERVAL_MS): Job

    companion object {
        /** 原版实测聚合窗口 ~21.5s → 复刻 20s。 */
        const val AUTO_FLUSH_INTERVAL_MS: Long = 20_000L
    }
}

/**
 * 搜索仓库（`data-schema.md §2.8`，原版 `t_search_record`）。
 *
 * 搜索历史本地持久化、去重（命中次数累加）、上限 [MAX_HISTORY] 条。
 */
interface SearchRepository {
    /** 搜索（mock 后端）；非空关键词会写入历史。 */
    suspend fun search(keyword: String): SearchResult

    suspend fun getHotWords(): List<String>

    /** 最近搜索历史（倒序，最多 [MAX_HISTORY] 条）。 */
    suspend fun getHistory(): List<SearchHistory>

    /** 记录关键词（去重 + 命中计数 + 裁剪到上限）。 */
    suspend fun saveKeyword(keyword: String)

    suspend fun removeKeyword(keyword: String)

    suspend fun clearHistory()

    companion object {
        /** 原版上限未知（data-models.md 未解决项 1）→ 设计选择：最近 20 条。 */
        const val MAX_HISTORY: Int = 20
    }
}
