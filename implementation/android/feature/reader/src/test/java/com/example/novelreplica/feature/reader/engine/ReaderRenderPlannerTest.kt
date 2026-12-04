package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.util.pagination.BlockKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 可绘制页几何：行 y 序列、段距、页首不重复段距、段首行缩进、末行判定。
 */
class ReaderRenderPlannerTest {

    private val spec = ReaderTestFixtures.spec()
    private val paginator = ReaderTestFixtures.paginatorFor(spec)

    @Test
    fun lineTops_followPitchAndParagraphGap() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 2, paragraphLength = 30)
        val paged = paginator.paginate(chapter, spec)
        val page = paged.renderPages.first()
        assertTrue(page.lines.size >= 4)

        val first = page.lines[0]
        assertEquals(spec.titleBlockHeightPx, first.topPx)

        // 同一段内相邻行：y 相差 pitch
        assertEquals(first.topPx + spec.linePitchPx, page.lines[1].topPx)
        assertEquals(page.lines[1].topPx + spec.linePitchPx, page.lines[2].topPx)

        // 段首行缩进 = 2em；非段首行缩进 0
        assertEquals(spec.firstLineIndentPx, first.indentPx)
        assertEquals(0, page.lines[1].indentPx)
    }

    @Test
    fun titlePage_firstBodyLineStartsAfterTitleBlock() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 10)
        val paged = paginator.paginate(chapter, spec)
        val page = paged.renderPages.first()
        assertTrue(page.title != null)
        assertEquals(spec.titleBlockHeightPx, page.lines.first().topPx)
    }

    @Test
    fun paragraphGap_appliedBetweenBlocks() {
        // 大量短段，保证同一页内出现跨段
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 5, paragraphLength = 10)
        val paged = paginator.paginate(chapter, spec)
        val page = paged.renderPages.first()
        val crossBlock = page.lines.zipWithNext().firstOrNull { (a, b) -> a.blockIndex != b.blockIndex }
        assertTrue("应存在跨段行对", crossBlock != null)
        val (before, after) = crossBlock!!
        assertEquals(before.topPx + spec.linePitchPx + spec.paragraphGapPx, after.topPx)
    }

    @Test
    fun lastLineOfBlock_flaggedForLastLineOnly() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 1, paragraphLength = 10)
        val paged = paginator.paginate(chapter, spec)
        val line = paged.renderPages.first().lines.first()
        assertTrue(line.isLastLineOfBlock)
        assertTrue(line.text.isNotEmpty())
        assertEquals(BlockKind.PARAGRAPH, line.kind)
    }

    @Test
    fun quoteBlock_rendersWithQuoteKindAndNoIndent() {
        val chapter = ReaderTestFixtures.chapterWithBlocks(
            com.example.novelreplica.core.model.ContentBlock.Quote("长街尽头的灯忽然亮了一下随后又暗下去仿佛有人在暗处轻轻叹了口气")
        )
        val paged = paginator.paginate(chapter, spec)
        val line = paged.renderPages.first().lines.first()
        assertEquals(BlockKind.QUOTE, line.kind)
        assertEquals(0, line.indentPx)
    }
}
