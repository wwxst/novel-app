package com.example.novelreplica.core.util.progress

import com.example.novelreplica.core.util.pagination.BlockKind
import com.example.novelreplica.core.util.pagination.BreakedLine
import com.example.novelreplica.core.util.pagination.ComposedBlock
import com.example.novelreplica.core.util.pagination.PageComposer
import com.example.novelreplica.core.util.pagination.PaginationParams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T02 验收：进度锚点换算 + `reader-engine-design.md §4` 的位置恢复不变式。
 *
 * 构造 4 页排版：block0（0..99 字）10 行、block1（章内偏移 100..199）10 行，
 * 每行 10 字、每页 5 行；block1 第 7 行（行号 6）落在第 4 页（pageIndex=3）。
 */
class PositionRestorerTest {

    private val pages = run {
        val composer = PageComposer(PaginationParams(954, 500, 100, 50))
        fun block(blockIndex: Int, count: Int): ComposedBlock = ComposedBlock(
            blockIndex = blockIndex,
            kind = BlockKind.PARAGRAPH,
            lines = (0 until count).map { i ->
                BreakedLine(blockIndex, i * 10, (i + 1) * 10, i, 10 * 63f)
            }
        )
        composer.compose(listOf(block(0, 10), block(1, 10)))
    }

    private val blockStartOffsets = intArrayOf(0, 100)
    private val restorer = PositionRestorer(pages, blockStartOffsets)

    @Test
    fun layoutHasFourPages() {
        assertEquals(4, pages.size)
        // block1 的第一行（章内偏移 100）落在第 3 页（pageIndex=2）
        assertEquals(1, pages[2].lines.first().blockIndex)
    }

    @Test
    fun locatesPageByParagraphAndCharAnchor() {
        val anchor = ProgressAnchor(
            chapterId = "c1",
            paragraphIndex = 1,
            charOffsetInParagraph = 65,
            charOffsetInChapter = 165,
            pageIndex = 0,
            layoutFingerprint = "old"
        )
        val restored = restorer.restore(anchor, newFingerprint = "new")
        assertEquals(3, restored.pageIndex)
        assertEquals(1, restored.lineIndexInPage)
        assertEquals(AnchorFallback.FINGERPRINT_MISMATCH, restored.fallback)
        assertTrue(!restored.usedFastPath)
    }

    @Test
    fun fastPathUsed_whenFingerprintAndPageMatch() {
        val anchor = ProgressAnchor(
            chapterId = "c1",
            paragraphIndex = 1,
            charOffsetInParagraph = 65,
            charOffsetInChapter = 165,
            pageIndex = 3,
            layoutFingerprint = "fp"
        )
        val restored = restorer.restore(anchor, newFingerprint = "fp")
        assertTrue(restored.usedFastPath)
        assertEquals(AnchorFallback.NONE, restored.fallback)
        assertEquals(3, restored.pageIndex)
    }

    @Test
    fun pageDrift_whenFingerprintMatchesButPageStale() {
        val anchor = ProgressAnchor(
            chapterId = "c1",
            paragraphIndex = 1,
            charOffsetInParagraph = 65,
            charOffsetInChapter = 165,
            pageIndex = 0,
            layoutFingerprint = "fp"
        )
        val restored = restorer.restore(anchor, newFingerprint = "fp")
        assertEquals(3, restored.pageIndex)
        assertEquals(AnchorFallback.PAGE_DRIFT, restored.fallback)
        assertTrue(!restored.usedFastPath)
    }

    @Test
    fun outOfRangeParagraph_fallsBackToChapterCharOffset() {
        val anchor = ProgressAnchor(
            chapterId = "c1",
            paragraphIndex = 99, // 越界（内容版本变化）
            charOffsetInParagraph = 0,
            charOffsetInChapter = 160,
            layoutFingerprint = "fp"
        )
        val restored = restorer.restore(anchor, newFingerprint = "fp")
        assertEquals(3, restored.pageIndex)
        assertEquals(AnchorFallback.PARAGRAPH_OUT_OF_RANGE, restored.fallback)
    }

    @Test
    fun unresolvableAnchor_fallsBackToChapterStart() {
        val anchor = ProgressAnchor(
            chapterId = "c1",
            paragraphIndex = 99,
            charOffsetInParagraph = 0,
            charOffsetInChapter = 99_999,
            layoutFingerprint = "fp"
        )
        val restored = restorer.restore(anchor, newFingerprint = "fp")
        assertEquals(0, restored.pageIndex)
        assertEquals(AnchorFallback.CHAPTER_START, restored.fallback)
        assertTrue(!restored.usedFastPath)
    }

    @Test
    fun emptyLayout_restoresToChapterStart() {
        val empty = PositionRestorer(emptyList(), IntArray(0))
        val restored = empty.restore(
            ProgressAnchor("c1", 0, 0, 0, 0, 7, "fp"),
            newFingerprint = "fp"
        )
        assertEquals(0, restored.pageIndex)
        assertEquals(AnchorFallback.EMPTY_LAYOUT, restored.fallback)
    }

    @Test
    fun anchorOfPage_roundTripsToSamePage() {
        val anchor = restorer.anchorOf(pageIndex = 3, chapterId = "c1", chapterIndex = 0, fingerprint = "fp")
        requireNotNull(anchor)
        assertEquals(1, anchor.paragraphIndex)
        // 第 4 页首行 = block1 的行 i=5（block1 起点 100 + 行内 50）
        assertEquals(150, anchor.charOffsetInChapter)
        assertEquals(3, anchor.pageIndex)
        val restored = restorer.restore(anchor, newFingerprint = "fp")
        assertEquals(3, restored.pageIndex)
        assertTrue(restored.usedFastPath)
    }

    @Test
    fun fingerprint_stableAndChangesWithLayoutOnly() {
        val a = LayoutFingerprint.compute(24, "system", 1, 1, 1080, 2400)
        val b = LayoutFingerprint.compute(24, "system", 1, 1, 1080, 2400)
        assertEquals(a, b)
        assertEquals(40, a.length) // sha1 hex
        assertNotEquals(a, LayoutFingerprint.compute(28, "system", 1, 1, 1080, 2400))
        assertNotEquals(a, LayoutFingerprint.compute(24, "songti", 1, 1, 1080, 2400))
        assertNotEquals(a, LayoutFingerprint.compute(24, "system", 2, 1, 1080, 2400))
        // themeId 不在指纹里：换主题不重排 → 指纹不变的语义由参数签名保证
    }

    @Test
    fun locate_returnsNullForInvalidParagraph() {
        assertNull(restorer.locate(paragraphIndex = -1, charOffsetInParagraph = 0))
        assertNull(restorer.locate(paragraphIndex = 5, charOffsetInParagraph = 0))
    }
}
