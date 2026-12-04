package com.example.novelreplica.feature.reader.progress

import com.example.novelreplica.feature.reader.data.ReaderSettingsDefaults
import com.example.novelreplica.feature.reader.data.ReadingProgressSnapshot
import com.example.novelreplica.feature.reader.engine.ReaderTestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T16 进度验收：页→锚点→页回环、翻页防抖保存、退出 flush、百分比口径。
 */
class ReaderProgressTest {

    private val spec = ReaderTestFixtures.spec(ReaderSettingsDefaults.create())
    private val chapter = ReaderTestFixtures.chapter(paragraphCount = 30)
    private val paged = ReaderTestFixtures.paginatorFor(spec).paginate(chapter, spec)

    @Test
    fun snapshotOfPage_roundTripsToSamePage() {
        for (pageIndex in 0 until paged.pageCount) {
            val snapshot = ReaderProgressMapper.snapshotOf(paged, pageIndex, "book-1", 123L)
            assertNotNull(snapshot)
            val nonNull = snapshot!!
            assertNotNull(nonNull.chapterId)
            assertEquals("book-1", nonNull.bookId)
            assertEquals(pageIndex, ReaderProgressMapper.restorePage(paged, nonNull))
        }
    }

    @Test
    fun snapshotContainsParagraphAnchorAndFingerprint() {
        val snapshot = ReaderProgressMapper.snapshotOf(paged, 2, "book-1", 1L)!!
        assertEquals(spec.layoutFingerprint, snapshot.layoutFingerprint)
        assertTrue(snapshot.paragraphIndex in chapter.blocks.indices.let { 1..chapter.blocks.size })
        assertTrue(snapshot.charOffsetInParagraph >= 0)
        assertTrue(snapshot.charOffsetInChapter >= 0)
    }

    @Test
    fun progressAutoSaver_debouncesAndSavesLatest() {
        var now = 1_000L
        val saver = ProgressAutoSaver(debounceMs = 800L, clockMs = { now })
        val first = snapshotAt(1)
        val second = snapshotAt(3)

        saver.record(first)
        assertNull("防抖窗口内不落库", saver.pendingIfDue())
        now += 300
        saver.record(second)
        now += 500
        assertNull("最后一次变更未满 800ms", saver.pendingIfDue())
        now += 400
        val saved = saver.pendingIfDue()
        assertNotNull(saved)
        assertEquals(3, saved!!.pageIndex)
        assertNull("已取走，不再重复保存", saver.pendingIfDue())
    }

    @Test
    fun progressAutoSaver_takePendingForcesFlushOnExit() {
        val saver = ProgressAutoSaver(debounceMs = 800L, clockMs = { 0L })
        val snapshot = snapshotAt(4)
        saver.record(snapshot)
        assertTrue(saver.hasPending)
        val flushed = saver.takePending()
        assertEquals(4, flushed!!.pageIndex)
        assertTrue(!saver.hasPending)
    }

    @Test
    fun chapterPercent_usesCurrentPage() {
        val lastPage = paged.pageCount - 1
        val snapshot = snapshotAt(lastPage)
        assertEquals(100, snapshot.chapterPercent(paged.pageCount))
        // 章内百分比口径 = (pageIndex+1)/pageCount（原版首屏"读到 5%"同口径）
        assertEquals(10, snapshot.copy(pageIndex = 0).chapterPercent(10))
        assertEquals(50, snapshot.copy(pageIndex = 4).chapterPercent(10))
    }

    private fun snapshotAt(pageIndex: Int): ReadingProgressSnapshot =
        ReaderProgressMapper.snapshotOf(paged, pageIndex, "book-1", 0L)!!
}
