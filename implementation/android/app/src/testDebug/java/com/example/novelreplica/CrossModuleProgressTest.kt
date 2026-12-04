package com.example.novelreplica

import com.example.novelreplica.core.data.db.ReplicaDatabase
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.progress.ProgressAggregator
import com.example.novelreplica.core.data.repo.DefaultProgressRepository
import com.example.novelreplica.core.data.repo.DefaultShelfRepository
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.feature.reader.data.CoreDataReadingProgressRepository
import com.example.novelreplica.feature.reader.data.ReadingProgressSnapshot
import com.example.novelreplica.feature.shelf.ShelfStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicLong

/**
 * **Q2 P0-01 端到端（无设备）跨模块证据**：reader 写进度 → 书架路径读到同一进度。
 *
 * 链路与运行时一致：
 * `CoreDataReadingProgressRepository`（`:feature:reader`）
 *   → `DefaultProgressRepository`（`:core:data`，Room + SP 快速键）
 *   → `ShelfRepository` / `ShelfFragment` 的读取方式（`progressRepository.load(bookId)`
 *      取 `totalChapterProgressRate`，再用 `ShelfStrings.progressLabel` 生成「已读 N%」）。
 *
 * 覆盖两条写路径：
 * 1. 切章/退出 `save`（saveNow → 立即落库，返回书架马上可见）；
 * 2. 翻页 `record` + 20s `flushIfDue`（`ReplicaApp` 的应用级聚合循环，修复前永远空转）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrossModuleProgressTest {

    private lateinit var db: ReplicaDatabase
    private lateinit var progress: DefaultProgressRepository
    private lateinit var shelf: DefaultShelfRepository
    private lateinit var bridge: CoreDataReadingProgressRepository
    private val now = AtomicLong(10_000L)

    @Before
    fun setUp() {
        db = ReplicaDatabase.inMemory(RuntimeEnvironment.getApplication())
        val clock = Clock { now.get() }
        progress = DefaultProgressRepository(
            dao = db.progressDao(),
            lastChapterKv = InMemoryKvStore(),
            clock = clock,
            io = Dispatchers.Unconfined,
            aggregator = ProgressAggregator(clock)
        )
        shelf = DefaultShelfRepository(
            shelfDao = db.bookshelfDao(),
            historyDao = db.readingHistoryDao(),
            bookDao = db.bookDao(),
            clock = clock,
            io = Dispatchers.Unconfined
        )
        bridge = CoreDataReadingProgressRepository(progress) { TOTAL_CHAPTERS }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveNow_thenShelfReadsSameChapterPageAnchorAndProgressLabel() = runBlocking {
        shelf.addToShelf(BOOK_ID)
        bridge.save(snapshot())

        // ShelfFragment.loadProgress() 的读法（经 ShellServices.data.progressRepository）。
        val shelfItems = shelf.getShelf()
        assertEquals(1, shelfItems.size)
        val rate = progress.load(shelfItems.first().bookId)?.totalChapterProgressRate
        assertNotNull("书架读不到阅读器写入的进度（修复前恒 null → 显示未读）", rate)
        assertEquals(0.25f, rate!!, 0.0001f)
        assertEquals("已读 25%", ShelfStrings.progressLabel(rate))

        // 同一 chapter/page/anchor（书架继续阅读会用它恢复位置）。
        val loaded = progress.load(BOOK_ID)!!
        assertEquals(CHAPTER_ID, loaded.chapterId)
        assertEquals(4, loaded.pageIndex)
        assertEquals(7, loaded.paragraphIndex)
        assertEquals(41, loaded.charOffsetInParagraph)
        assertEquals("fp-abc", loaded.layoutFingerprint)
    }

    @Test
    fun recordThenAutoFlush_isReadableByShelf() = runBlocking {
        shelf.addToShelf(BOOK_ID)
        // 翻页：只进内存（reader.recordProgress 的真实路径）。
        bridge.record(snapshot())
        assertNotNull(progress.current.value)
        // 20s 聚合循环（ReplicaApp.installShellServices → startAutoFlush 的 flushIfDue）。
        now.addAndGet(20_000L)
        assertEquals(true, progress.flushIfDue())

        val rate = progress.load(BOOK_ID)!!.totalChapterProgressRate
        assertEquals(0.25f, rate, 0.0001f)
        assertEquals("已读 25%", ShelfStrings.progressLabel(rate))
    }

    private fun snapshot(): ReadingProgressSnapshot = ReadingProgressSnapshot(
        bookId = BOOK_ID,
        chapterId = CHAPTER_ID,
        chapterIndex = 2,
        pageIndex = 4,
        paragraphIndex = 7,
        charOffsetInParagraph = 41,
        lineInParagraphOffset = 1,
        charOffsetInChapter = 512,
        layoutFingerprint = "fp-abc",
        updatedAtMs = 12_345L,
        chapterPageCount = 10
    )

    private companion object {
        const val BOOK_ID: String = "9000000000000000001"
        const val CHAPTER_ID: String = "9101000000000000003"
        const val TOTAL_CHAPTERS: Int = 10
    }
}
