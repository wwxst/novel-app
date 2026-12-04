package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.data.db.ReplicaDatabase
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.progress.ProgressAggregator
import com.example.novelreplica.core.data.repo.DefaultProgressRepository
import com.example.novelreplica.core.util.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicLong

/**
 * **Q2 P0-01 跨模块回归（reader → core:data）**：
 * 模拟阅读器写进度后，`:core:data ProgressRepository` 必须能读到
 * **同一 chapter/page/anchor**（书架/首页读的就是这个仓库），且 20s 聚合循环确实有脏数据可落库。
 *
 * 使用真实 Room in-memory 库（Robolectric）+ `DefaultProgressRepository`，
 * 不是 Fake —— 验证的是整条桥接链，而不是适配器自己的语义。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderProgressBridgeTest {

    private lateinit var db: ReplicaDatabase
    private lateinit var core: DefaultProgressRepository
    private lateinit var bridge: CoreDataReadingProgressRepository
    private val now = AtomicLong(1_000L)

    @Before
    fun setUp() {
        db = ReplicaDatabase.inMemory(RuntimeEnvironment.getApplication())
        val clock = Clock { now.get() }
        core = DefaultProgressRepository(
            dao = db.progressDao(),
            lastChapterKv = InMemoryKvStore(),
            clock = clock,
            io = Dispatchers.Unconfined,
            aggregator = ProgressAggregator(clock)
        )
        bridge = CoreDataReadingProgressRepository(core) { TOTAL_CHAPTERS }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun readerSave_thenCoreProgressRepositoryReadsSameChapterPageAnchor() = runBlocking {
        val snapshot = snapshot()

        bridge.save(snapshot)

        val loaded = core.load(BOOK_ID)
        assertNotNull("阅读器保存后 :core:data 必须能读到进度（修复前恒 null → 书架 0%）", loaded)
        loaded!!
        assertEquals("chapterId", CHAPTER_ID, loaded.chapterId)
        assertEquals("chapterIndex", 2, loaded.chapterIndex)
        assertEquals("pageIndex", 4, loaded.pageIndex)
        assertEquals("paragraphIndex（主锚点）", 7, loaded.paragraphIndex)
        assertEquals("charOffsetInParagraph（主锚点）", 41, loaded.charOffsetInParagraph)
        assertEquals("charOffsetInChapter（兜底锚点）", 512, loaded.charOffsetInChapter)
        assertEquals("layoutFingerprint", "fp-abc", loaded.layoutFingerprint)
        assertEquals("msTimestamp", 1_234L, loaded.msTimestamp)
        // 进度率换算：章内 (page+1)/pageCount = 5/10；全书 (chapterIndex+rate)/total = 2.5/10。
        assertEquals("chapterProgressRate", 0.5f, loaded.chapterProgressRate, 0.0001f)
        assertEquals("totalChapterProgressRate（书架已读 N% 的来源）", 0.25f, loaded.totalChapterProgressRate, 0.0001f)
        // SP 快速恢复键也已写入（原版冷启动先读 KV）。
        assertEquals(CHAPTER_ID, core.lastChapterId())
    }

    @Test
    fun bridgeLoad_roundTripsTheSameAnchor() = runBlocking {
        bridge.save(snapshot())
        val roundTrip = bridge.load(BOOK_ID)
        assertNotNull(roundTrip)
        roundTrip!!
        assertEquals(CHAPTER_ID, roundTrip.chapterId)
        assertEquals(4, roundTrip.pageIndex)
        assertEquals(7, roundTrip.paragraphIndex)
        assertEquals(41, roundTrip.charOffsetInParagraph)
        assertEquals("fp-abc", roundTrip.layoutFingerprint)
    }

    @Test
    fun record_fillsAggregator_andFlushIfDueHitsAfter20s() = runBlocking {
        // 翻页路径：只进内存聚合器（ReplicaApp 的 20s 循环就是靠它落库）。
        bridge.record(snapshot())
        assertTrue("record 后聚合器应有脏数据（修复前 startAutoFlush 永远空转）", core.aggregator().isDirty)
        assertEquals("内存态页号", 4, core.current.value?.pageIndex)
        assertFalse("20s 窗口未到不应落库", core.flushIfDue())

        now.addAndGet(20_000L)
        assertTrue("20s 窗口到期后 flushIfDue 必须命中并落库", core.flushIfDue())
        assertNotNull(db.progressDao().getRecent(BOOK_ID))
        assertNotNull(core.load(BOOK_ID))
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
        updatedAtMs = 1_234L,
        chapterPageCount = 10
    )

    private companion object {
        const val BOOK_ID: String = "9000000000000000001"
        const val CHAPTER_ID: String = "9101000000000000003"
        const val TOTAL_CHAPTERS: Int = 10
    }
}
