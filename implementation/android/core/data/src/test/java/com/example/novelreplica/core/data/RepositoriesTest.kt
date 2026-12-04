package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.cache.ChapterFileCache
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.progress.ProgressAggregator
import com.example.novelreplica.core.data.repo.DefaultBookRepository
import com.example.novelreplica.core.data.repo.DefaultChapterRepository
import com.example.novelreplica.core.data.repo.DefaultProgressRepository
import com.example.novelreplica.core.data.repo.DefaultSearchRepository
import com.example.novelreplica.core.data.repo.DefaultShelfRepository
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.util.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicLong

/** 书籍仓库：mock 取数 + `books` 表落地。 */
class BookRepositoryTest {

    @Test
    fun `getBookList upserts books into room cache`() = runTest {
        val dao = FakeBookDao()
        val api = FakeMockApi()
        val repo = DefaultBookRepository(api, dao, io = Dispatchers.Unconfined)
        val books = repo.getBookList(ListKind.RECOMMEND)
        assertEquals(1, api.getBookListCalls)
        assertEquals(2, books.size)
        assertEquals(2, dao.rows.size)
        assertEquals(TestData.BOOK_ID, dao.rows[TestData.BOOK_ID]!!.bookId)
    }

    @Test
    fun `getBookDetail upserts book`() = runTest {
        val dao = FakeBookDao()
        val repo = DefaultBookRepository(FakeMockApi(), dao, io = Dispatchers.Unconfined)
        val detail = repo.getBookDetail(TestData.BOOK_ID)
        assertEquals(TestData.BOOK_ID, detail.book.bookId)
        assertEquals(TestData.BOOK_ID, dao.rows[TestData.BOOK_ID]?.bookId)
    }

    @Test
    fun `getRank upserts rank books`() = runTest {
        val dao = FakeBookDao()
        val api = FakeMockApi()
        val repo = DefaultBookRepository(api, dao, io = Dispatchers.Unconfined)
        val rank = repo.getRank("recommend")
        assertEquals(1, api.getRankCalls)
        assertEquals(2, rank.pages.first().items.size)
        assertEquals(2, dao.rows.size)
    }

    @Test
    fun `cached books keep requested order`() = runTest {
        val dao = FakeBookDao()
        val repo = DefaultBookRepository(FakeMockApi(), dao, io = Dispatchers.Unconfined)
        repo.getBookList(ListKind.SHELF)
        val cached = repo.getCachedBooks(listOf(TestData.BOOK_ID_2, TestData.BOOK_ID, "missing"))
        assertEquals(listOf(TestData.BOOK_ID_2, TestData.BOOK_ID), cached.map { it.bookId })
        assertNotNull(repo.getCachedBook(TestData.BOOK_ID))
        assertNull(repo.getCachedBook("missing"))
    }
}

/** 章节仓库：目录 24h TTL + 正文文件缓存命中/强制刷新/按书清理。 */
class ChapterRepositoryTest {

    private val now = AtomicLong(1_000_000L)
    private val clock = Clock { now.get() }
    private lateinit var rootDir: File
    private lateinit var cache: ChapterFileCache

    private fun newRepo(
        api: FakeMockApi = FakeMockApi(),
        chapterDao: FakeChapterDao = FakeChapterDao(),
        cacheDao: FakeChapterContentCacheDao = FakeChapterContentCacheDao()
    ): DefaultChapterRepository {
        rootDir = Files.createTempDirectory("chapter-repo-test").toFile()
        cache = ChapterFileCache(rootDir, clock)
        return DefaultChapterRepository(api, chapterDao, cacheDao, cache, clock, io = Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        if (::rootDir.isInitialized) rootDir.deleteRecursively()
    }

    @Test
    fun `first chapter load fetches from api and writes file plus index`() = runTest {
        val api = FakeMockApi()
        val cacheDao = FakeChapterContentCacheDao()
        val repo = newRepo(api, cacheDao = cacheDao)
        val content = repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)
        assertEquals(1, api.getChapterCalls)
        assertEquals(TestData.CHAPTER_ID, content.chapterId)
        assertEquals(1, cacheDao.rows.size)
        assertEquals(86_400_000L, cacheDao.rows[TestData.BOOK_ID to TestData.CHAPTER_ID]!!.ttlMs)
        assertTrue(cache.fileFor(TestData.BOOK_ID, TestData.CHAPTER_ID).isFile)
        assertTrue(repo.cacheSizeBytes() > 0L)
    }

    @Test
    fun `second chapter load hits file cache`() = runTest {
        val api = FakeMockApi()
        val repo = newRepo(api)
        repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)
        repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)
        assertEquals(1, api.getChapterCalls)
    }

    @Test
    fun `forceRefresh bypasses cache`() = runTest {
        val api = FakeMockApi()
        val repo = newRepo(api)
        repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)
        repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID, forceRefresh = true)
        assertEquals(2, api.getChapterCalls)
    }

    @Test
    fun `catalog cached within 24h then refetched`() = runTest {
        val api = FakeMockApi()
        val repo = newRepo(api)
        val first = repo.getCatalog(TestData.BOOK_ID)
        assertEquals(3, first.totalChapters)
        repo.getCatalog(TestData.BOOK_ID)
        assertEquals(1, api.getCatalogCalls)
        now.addAndGet(86_400_001L)
        repo.getCatalog(TestData.BOOK_ID)
        assertEquals(2, api.getCatalogCalls)
    }

    @Test
    fun `clearBookCache removes file index and catalog`() = runTest {
        val cacheDao = FakeChapterContentCacheDao()
        val chapterDao = FakeChapterDao()
        val repo = newRepo(FakeMockApi(), chapterDao, cacheDao)
        repo.getCatalog(TestData.BOOK_ID)
        repo.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)
        assertTrue(cacheDao.rows.isNotEmpty())
        repo.clearBookCache(TestData.BOOK_ID)
        assertTrue(cacheDao.rows.isEmpty())
        assertTrue(chapterDao.rows.isEmpty())
        assertFalse(cache.fileFor(TestData.BOOK_ID, TestData.CHAPTER_ID).isFile)
        assertEquals(0L, repo.cacheSizeBytes())
    }
}

/** 书架 + 历史仓库。 */
class ShelfRepositoryTest {

    private fun newRepo(
        shelfDao: FakeBookshelfDao = FakeBookshelfDao(),
        historyDao: FakeReadingHistoryDao = FakeReadingHistoryDao(),
        bookDao: FakeBookDao = FakeBookDao(),
        clock: Clock = Clock { 1_000L }
    ) = DefaultShelfRepository(shelfDao, historyDao, bookDao, clock, Dispatchers.Unconfined)

    @Test
    fun `add to shelf stores row and book projection`() = runTest {
        val repo = newRepo()
        assertTrue(repo.addToShelf(TestData.BOOK_ID, book = TestData.book()))
        assertTrue(repo.isOnShelf(TestData.BOOK_ID))
        val shelf = repo.getShelf()
        assertEquals(1, shelf.size)
        assertEquals(TestData.BOOK_ID, shelf.first().book?.bookId)
        assertEquals("测试书${TestData.BOOK_ID}", shelf.first().book?.name)
    }

    @Test
    fun `adding twice is idempotent`() = runTest {
        val repo = newRepo()
        assertTrue(repo.addToShelf(TestData.BOOK_ID, book = TestData.book()))
        assertFalse(repo.addToShelf(TestData.BOOK_ID, book = TestData.book()))
        assertEquals(1, repo.getShelf().size)
    }

    @Test
    fun `pin remove and last read update`() = runTest {
        val repo = newRepo()
        repo.addToShelf(TestData.BOOK_ID, book = TestData.book())
        repo.setPinned(TestData.BOOK_ID, true)
        assertEquals(1, repo.getShelf().first().isPinned)
        repo.updateLastRead(TestData.BOOK_ID, 5_000L)
        assertEquals(5_000L, repo.getShelf().first().lastReadTime)
        repo.removeFromShelf(TestData.BOOK_ID)
        assertFalse(repo.isOnShelf(TestData.BOOK_ID))
        assertTrue(repo.getShelf().isEmpty())
    }

    @Test
    fun `record history keeps redundant fields and syncs shelf last read`() = runTest {
        val repo = newRepo(clock = Clock { 2_000L })
        repo.addToShelf(TestData.BOOK_ID, book = TestData.book())
        repo.recordHistory(TestData.book(), resource = "排行榜", pageInfoJson = "{\"tab\":\"store\"}", timeMs = 3_000L)
        val history = repo.getHistory()
        assertEquals(1, history.size)
        assertEquals("测试书${TestData.BOOK_ID}", history.first().bookName)
        assertEquals("测试作者", history.first().authorName)
        assertEquals("排行榜", history.first().resource)
        assertEquals(3_000L, history.first().readTime)
        assertEquals(3_000L, repo.getShelf().first().lastReadTime)
        repo.clearHistory()
        assertTrue(repo.getHistory().isEmpty())
    }

    @Test
    fun `shelf flow emits updated projection`() = runTest {
        val repo = newRepo()
        repo.addToShelf(TestData.BOOK_ID, book = TestData.book())
        val emitted = repo.shelf.first()
        assertEquals(1, emitted.size)
        assertEquals(TestData.BOOK_ID, emitted.first().bookId)
    }
}

/** 搜索仓库：历史去重/上限 20/清空。 */
class SearchRepositoryTest {

    private val now = AtomicLong(1_000L)

    private fun newRepo(): Triple<DefaultSearchRepository, FakeSearchHistoryDao, FakeMockApi> {
        val api = FakeMockApi()
        val dao = FakeSearchHistoryDao()
        val repo = DefaultSearchRepository(api, dao, Clock { now.incrementAndGet() }, Dispatchers.Unconfined)
        return Triple(repo, dao, api)
    }

    @Test
    fun `search records keyword and returns results`() = runTest {
        val (repo, dao, _) = newRepo()
        val result = repo.search("测试")
        assertTrue(result.books.isNotEmpty())
        assertEquals(1, dao.rows.size)
        assertEquals("测试", dao.rows.keys.first())
        assertEquals(1, dao.rows.values.first().hitCount)
    }

    @Test
    fun `duplicate keyword increments hit count without new row`() = runTest {
        val (repo, dao, _) = newRepo()
        repo.saveKeyword("都市")
        repo.saveKeyword(" 都市 ")
        assertEquals(1, dao.rows.size)
        assertEquals(2, dao.rows["都市"]!!.hitCount)
    }

    @Test
    fun `history is trimmed to max 20`() = runTest {
        val (repo, dao, _) = newRepo()
        repeat(22) { index -> repo.saveKeyword("关键词$index") }
        assertEquals(20, dao.rows.size)
        assertEquals(20, repo.getHistory().size)
    }

    @Test
    fun `remove and clear history`() = runTest {
        val (repo, dao, _) = newRepo()
        repo.saveKeyword("都市")
        repo.saveKeyword("穿越")
        repo.removeKeyword("都市")
        assertFalse(dao.rows.containsKey("都市"))
        repo.clearHistory()
        assertTrue(repo.getHistory().isEmpty())
    }

    @Test
    fun `hot words pass through`() = runTest {
        val (repo, _, api) = newRepo()
        api.hotWords = listOf("经典", "穿越")
        assertEquals(listOf("经典", "穿越"), repo.getHotWords())
    }
}

/** 进度仓库：内存即时 + 20s 聚合 + 事务写两张表 + SP 快速键。 */
class ProgressRepositoryTest {

    private val now = AtomicLong(10_000L)

    @Test
    fun `saveNow writes recent and chapter progress plus kv last chapter`() = runTest {
        val dao = FakeProgressDao()
        val kv = InMemoryKvStore()
        val repo = DefaultProgressRepository(
            dao, kv, Clock { now.get() }, Dispatchers.Unconfined, ProgressAggregator(Clock { now.get() })
        )
        repo.saveNow(TestData.progress(chapterProgressRate = 0.6f))
        assertNotNull(dao.recentRows[TestData.BOOK_ID])
        assertEquals(1, dao.recentRows[TestData.BOOK_ID]!!.updateState)
        assertNotNull(dao.chapterRows[TestData.BOOK_ID to TestData.CHAPTER_ID])
        assertEquals(0.6f, dao.chapterRows[TestData.BOOK_ID to TestData.CHAPTER_ID]!!.chapterProgressRate, 0.0001f)
        assertEquals(TestData.CHAPTER_ID, kv.getString(DataKeys.LAST_CHAPTER_ID, ""))
        assertEquals(TestData.CHAPTER_ID, repo.lastChapterId())
    }

    @Test
    fun `update only touches memory`() = runTest {
        val dao = FakeProgressDao()
        val repo = DefaultProgressRepository(
            dao, InMemoryKvStore(), Clock { now.get() }, Dispatchers.Unconfined,
            ProgressAggregator(Clock { now.get() })
        )
        repo.update(TestData.progress(pageIndex = 9))
        assertEquals(9, repo.current.value!!.pageIndex)
        assertTrue(dao.recentRows.isEmpty())
        assertFalse(repo.flushIfDue())
    }

    @Test
    fun `flushIfDue respects 20s window`() = runTest {
        val dao = FakeProgressDao()
        val repo = DefaultProgressRepository(
            dao, InMemoryKvStore(), Clock { now.get() }, Dispatchers.Unconfined,
            ProgressAggregator(Clock { now.get() })
        )
        repo.update(TestData.progress())
        assertFalse(repo.flushIfDue())
        now.addAndGet(20_000L)
        assertTrue(repo.flushIfDue())
        assertNotNull(dao.recentRows[TestData.BOOK_ID])
    }

    @Test
    fun `flush is idempotent when not dirty`() = runTest {
        val dao = FakeProgressDao()
        val repo = DefaultProgressRepository(
            dao, InMemoryKvStore(), Clock { now.get() }, Dispatchers.Unconfined,
            ProgressAggregator(Clock { now.get() })
        )
        assertFalse(repo.flush())
        repo.update(TestData.progress())
        assertTrue(repo.flush())
        assertFalse(repo.flush())
    }

    @Test
    fun `load and chapter progress queries`() = runTest {
        val dao = FakeProgressDao()
        val repo = DefaultProgressRepository(
            dao, InMemoryKvStore(), Clock { now.get() }, Dispatchers.Unconfined,
            ProgressAggregator(Clock { now.get() })
        )
        assertNull(repo.load(TestData.BOOK_ID))
        repo.saveNow(TestData.progress(pageIndex = 4, chapterProgressRate = 1f))
        val loaded = repo.load(TestData.BOOK_ID)!!
        assertEquals(4, loaded.pageIndex)
        assertEquals(1f, loaded.chapterProgressRate, 0.0001f)
        assertEquals(1, repo.getChapterProgress(TestData.BOOK_ID, TestData.CHAPTER_ID)!!.isFinished)
        assertEquals(1, repo.getChapterProgresses(TestData.BOOK_ID).size)
    }
}
