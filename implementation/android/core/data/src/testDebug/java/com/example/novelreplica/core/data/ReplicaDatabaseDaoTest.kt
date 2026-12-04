package com.example.novelreplica.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.novelreplica.core.data.db.ReplicaDatabase
import com.example.novelreplica.core.data.db.toChapterEntity
import com.example.novelreplica.core.data.db.toEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room `replica.db` in-memory DAO 测试（T06 验收 2/6）。
 *
 * 使用 Robolectric（固定 4.14.1）在 JVM 上真实打开 Room 内存库，
 * 验证 SQL 本身（排序/唯一键/事务/上限裁剪）而不只是 Fake 语义；
 * SQLite DDL 的正确性同时由 KSP 编译期校验 + `core/data/schemas/1.json` 保证。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReplicaDatabaseDaoTest {

    private lateinit var db: ReplicaDatabase

    @Before
    fun setUp() {
        db = ReplicaDatabase.inMemory(ApplicationProvider.getApplicationContext<Context>())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `book dao upserts and queries`() = runBlocking {
        val dao = db.bookDao()
        dao.upsert(TestData.book().toEntity(1L))
        dao.upsertAll(listOf(TestData.book(TestData.BOOK_ID_2).toEntity(2L)))
        assertEquals(2, dao.count())
        assertNotNull(dao.get(TestData.BOOK_ID))
        assertEquals(2, dao.getByIds(listOf(TestData.BOOK_ID, TestData.BOOK_ID_2)).size)
        assertEquals(1, dao.searchByName("测试书${TestData.BOOK_ID}", 10).size)
        assertEquals(1, dao.topByScore(1).size)
    }

    @Test
    fun `chapter dao returns catalog ordered by chapter index`() = runBlocking {
        val dao = db.chapterDao()
        val catalog = TestData.catalog(chapterCount = 3)
        // 故意乱序写入，验证 SQL ORDER BY。
        dao.upsertAll(catalog.chapters.reversed().map { it.toEntity(TestData.BOOK_ID, 1L) })
        val rows = dao.getCatalog(TestData.BOOK_ID)
        assertEquals(3, rows.size)
        assertEquals(listOf(0, 1, 2), rows.map { it.chapterIndex })
        assertEquals(3, dao.count(TestData.BOOK_ID))
        assertEquals(1L, dao.lastUpdatedAt(TestData.BOOK_ID))
        dao.deleteByBook(TestData.BOOK_ID)
        assertEquals(0, dao.count(TestData.BOOK_ID))
    }

    @Test
    fun `progress transaction writes recent and chapter tables`() = runBlocking {
        val dao = db.progressDao()
        val progress = TestData.progress(chapterProgressRate = 0.75f)
        dao.save(
            recent = progress.toEntity(1_000L).copy(updateState = 1),
            chapter = progress.toChapterEntity(1_000L)
        )
        val recent = dao.getRecent(TestData.BOOK_ID)!!
        assertEquals(TestData.CHAPTER_ID, recent.chapterId)
        assertEquals(1, recent.updateState)
        // 锚点字段是数据资产，必须原样落库。
        assertEquals(2, recent.paragraphIndex)
        assertEquals(5, recent.charOffsetInParagraph)
        assertEquals(50, recent.charOffsetInChapter)
        val chapter = dao.getChapter(TestData.BOOK_ID, TestData.CHAPTER_ID)!!
        assertEquals(0.75f, chapter.chapterProgressRate, 0.0001f)
        assertEquals(0, chapter.isFinished)
        assertEquals(1, dao.getChapters(TestData.BOOK_ID).size)
    }

    @Test
    fun `search history trim keeps latest 20`() = runBlocking {
        val dao = db.searchHistoryDao()
        repeat(22) { index ->
            dao.upsert(com.example.novelreplica.core.data.db.SearchHistoryEntity(keyword = "kw$index", updateTime = index.toLong()))
        }
        dao.trimTo(20)
        val rows = dao.getRecent(100)
        assertEquals(20, rows.size)
        // 最新的 kw21 保留，最旧的 kw0/kw1 被裁掉。
        assertEquals("kw21", rows.first().keyword)
        assertEquals(false, rows.any { it.keyword == "kw0" })
    }

    @Test
    fun `chapter content cache totals and lru order`() = runBlocking {
        val dao = db.chapterContentCacheDao()
        dao.upsert(
            com.example.novelreplica.core.data.db.ChapterContentCacheEntity(
                bookId = TestData.BOOK_ID,
                chapterId = "c1",
                filePath = "chapters/${TestData.BOOK_ID}/c1.json",
                expireAtMs = 1_000L,
                ttlMs = 86_400_000L,
                sizeBytes = 100L,
                lastAccessMs = 10L
            )
        )
        dao.upsert(
            com.example.novelreplica.core.data.db.ChapterContentCacheEntity(
                bookId = TestData.BOOK_ID,
                chapterId = "c2",
                filePath = "chapters/${TestData.BOOK_ID}/c2.json",
                expireAtMs = 2_000L,
                ttlMs = 86_400_000L,
                sizeBytes = 250L,
                lastAccessMs = 20L
            )
        )
        assertEquals(350L, dao.totalSizeBytes())
        assertEquals("c1", dao.getLru(1).first().chapterId)
        dao.touch(TestData.BOOK_ID, "c1", 999L)
        assertEquals("c2", dao.getLru(1).first().chapterId)
        dao.deleteByBook(TestData.BOOK_ID)
        assertEquals(0L, dao.totalSizeBytes())
    }

    @Test
    fun `bookshelf and history dao`() = runBlocking {
        val shelfDao = db.bookshelfDao()
        shelfDao.upsert(
            com.example.novelreplica.core.data.db.BookshelfEntity(
                bookId = TestData.BOOK_ID,
                addBookshelfTimeSec = 10L,
                lastReadTime = 10L
            )
        )
        assertEquals(1, shelfDao.count(TestData.BOOK_ID))
        shelfDao.updatePinned(TestData.BOOK_ID, 1, 20L)
        shelfDao.updateLastRead(TestData.BOOK_ID, 30L)
        val row = shelfDao.get(TestData.BOOK_ID)!!
        assertEquals(1, row.isPinned)
        assertEquals(30L, row.lastReadTime)
        assertEquals(1, shelfDao.getAll().size)

        val historyDao = db.readingHistoryDao()
        historyDao.upsert(
            com.example.novelreplica.core.data.db.ReadingHistoryEntity(
                bookId = TestData.BOOK_ID,
                bookName = "测试书",
                authorName = "作者",
                readTime = 30L
            )
        )
        assertEquals(1, historyDao.getRecent(10).size)
        historyDao.softDelete(TestData.BOOK_ID)
        assertEquals(0, historyDao.getRecent(10).size)
    }
}
