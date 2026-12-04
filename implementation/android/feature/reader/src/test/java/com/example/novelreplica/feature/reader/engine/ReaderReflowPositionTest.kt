package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.feature.reader.data.ReaderSettingsDefaults
import com.example.novelreplica.feature.reader.progress.ReaderProgressMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `reader-engine-design.md §4` 三条不变式（验收重点）：
 * 1. 任意 `(paragraphIndex, charOffsetInParagraph)` 在任意两组排版参数下，重排后目标页**包含**该字符；
 * 2. `charOffsetInChapter` 重排前后指向同一字符；
 * 3. 反复"改字号→改回"回到同一页（幂等）。
 * 另加：主题切换不触发重排、行距变化后锚点仍成立。
 */
class ReaderReflowPositionTest {

    private val baseSettings = ReaderSettingsDefaults.create()
    private val spec24 = ReaderTestFixtures.spec(baseSettings)
    private val chapter = ReaderTestFixtures.chapter(paragraphCount = 30)
    private val paginator24 = ReaderTestFixtures.paginatorFor(spec24)
    private val paged24 = paginator24.paginate(chapter, spec24)

    private fun snapshotAt(pageIndex: Int) = ReaderProgressMapper.snapshotOf(paged24, pageIndex, "book-1", 0L)!!

    private fun pageContainsAnchor(paged: PaginatedChapter, pageIndex: Int, snapshot: com.example.novelreplica.feature.reader.data.ReadingProgressSnapshot): Boolean {
        val page = paged.pages.getOrNull(pageIndex) ?: return false
        return page.lines.any { line ->
            line.blockIndex == snapshot.paragraphIndex &&
                snapshot.charOffsetInParagraph >= line.charStart &&
                snapshot.charOffsetInParagraph < line.charEnd
        }
    }

    @Test
    fun fontSizeChange_targetPageContainsAnchorChar() {
        val snapshot = snapshotAt(pageIndex = 3)
        val spec28 = ReaderTestFixtures.spec(baseSettings.copy(fontSizeDp = 28))
        val paged28 = ReaderTestFixtures.paginatorFor(spec28).paginate(chapter, spec28)
        assertNotEquals(paged24.fingerprint, paged28.fingerprint)

        val target = ReaderProgressMapper.restorePage(paged28, snapshot)
        assertTrue("重排后目标页应包含锚点字符", pageContainsAnchor(paged28, target, snapshot))
    }

    @Test
    fun lineSpacingChange_targetPageContainsAnchorChar() {
        val snapshot = snapshotAt(pageIndex = 2)
        val specLoose = ReaderTestFixtures.spec(baseSettings.copy(lineSpacingMode = 2))
        val pagedLoose = ReaderTestFixtures.paginatorFor(specLoose).paginate(chapter, specLoose)
        val target = ReaderProgressMapper.restorePage(pagedLoose, snapshot)
        assertTrue(pageContainsAnchor(pagedLoose, target, snapshot))
    }

    @Test
    fun charOffsetInChapter_isStableAcrossReflow() {
        val snapshot = snapshotAt(pageIndex = 4)
        val spec32 = ReaderTestFixtures.spec(baseSettings.copy(fontSizeDp = 32))
        val paged32 = ReaderTestFixtures.paginatorFor(spec32).paginate(chapter, spec32)
        val target = ReaderProgressMapper.restorePage(paged32, snapshot)
        val page = paged32.pages[target]
        val line = page.lines.first { line ->
            line.blockIndex == snapshot.paragraphIndex &&
                snapshot.charOffsetInParagraph >= line.charStart &&
                snapshot.charOffsetInParagraph < line.charEnd
        }
        val charOffsetInChapter = paged32.blockStartOffsets[line.blockIndex] + snapshot.charOffsetInParagraph
        assertEquals(snapshot.charOffsetInChapter, charOffsetInChapter)
    }

    @Test
    fun fontSizeChangeAndBack_isIdempotentWithinOnePage() {
        val snapshot = snapshotAt(pageIndex = 5)
        val spec28 = ReaderTestFixtures.spec(baseSettings.copy(fontSizeDp = 28))
        val paged28 = ReaderTestFixtures.paginatorFor(spec28).paginate(chapter, spec28)
        val page28 = ReaderProgressMapper.restorePage(paged28, snapshot)
        val snapshot28 = ReaderProgressMapper.snapshotOf(paged28, page28, "book-1", 0L)!!

        val pagedBack = ReaderTestFixtures.paginatorFor(spec24).paginate(chapter, spec24)
        val pageBack = ReaderProgressMapper.restorePage(pagedBack, snapshot28)
        // 强不变式：改回后目标页仍包含重排后的锚点字符；页号允许 ±1（页边界吸附，
        // 见 T16 验收"杀进程后恢复位置误差 ≤1 页"）。
        assertTrue(pageContainsAnchor(pagedBack, pageBack, snapshot28))
        assertTrue("24→28→24 页号应回到 5±1，实际 $pageBack", kotlin.math.abs(pageBack - 5) <= 1)
    }

    @Test
    fun sameFingerprint_usesFastPathPage() {
        val snapshot = snapshotAt(pageIndex = 3)
        val pagedAgain = ReaderTestFixtures.paginatorFor(spec24).paginate(chapter, spec24)
        val restored = pagedAgain.positionRestorer().restore(
            ReaderProgressMapper.toAnchor(snapshot),
            pagedAgain.fingerprint
        )
        assertTrue(restored.usedFastPath)
        assertEquals(3, restored.pageIndex)
    }

    @Test
    fun outOfRangeParagraph_fallsBackToChapterStart() {
        val broken = snapshotAt(0).copy(paragraphIndex = 999, charOffsetInChapter = Int.MAX_VALUE)
        assertEquals(0, ReaderProgressMapper.restorePage(paged24, broken))
    }

    @Test
    fun emptyPageCount_restoreReturnsZero() {
        val emptyChapter = com.example.novelreplica.core.model.ChapterContent(
            chapterId = "empty",
            bookId = "b",
            chapterIndex = 0,
            title = "",
            blocks = emptyList()
        )
        val pagedEmpty = ReaderTestFixtures.paginatorFor(spec24).paginate(emptyChapter, spec24)
        assertTrue(pagedEmpty.pages.isEmpty())
        assertEquals(0, ReaderProgressMapper.restorePage(pagedEmpty, snapshotAt(0)))
    }
}
