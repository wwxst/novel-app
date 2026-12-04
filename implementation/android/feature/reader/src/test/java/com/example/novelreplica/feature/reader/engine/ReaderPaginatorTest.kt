package com.example.novelreplica.feature.reader.engine

import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.util.chapter.PageTurnResult
import com.example.novelreplica.core.util.chapter.TurnDirection
import com.example.novelreplica.core.util.chapter.ChapterNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T13 分页验收：每行字数 15/13、满页行数、章首页行数区间、块字符偏移、图片独占页、可绘制页几何。
 */
class ReaderPaginatorTest {

    private val spec = ReaderTestFixtures.spec()
    private val paginator = ReaderTestFixtures.paginatorFor(spec)

    @Test
    fun normalLine15Chars_firstLine13Chars_at24dp() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 1, paragraphLength = 60)
        val paged = paginator.paginate(chapter, spec)
        // 合成标题块 + 正文段（排版块下标 1）
        val lines = paged.pages.flatMap { it.lines }.filter { it.blockIndex == 1 }
        assertTrue(lines.size >= 3)
        assertEquals(13, lines[0].charEnd - lines[0].charStart)
        assertEquals(15, lines[1].charEnd - lines[1].charStart)
        assertEquals(15, lines[2].charEnd - lines[2].charStart)
    }

    @Test
    fun chapterFirstPage_startsWithTitle_andHas11to13BodyLines() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 30)
        val paged = paginator.paginate(chapter, spec)
        val first = paged.pages.first()
        assertEquals(0, first.topBlockIndex)
        assertEquals(chapter.title, paged.titleText)
        assertTrue("章首页正文行数应在实测 11–13 区间: ${first.lines.size}", first.lines.size in 11..13)
        assertTrue(first.lines.none { it.blockIndex == 0 })
    }

    @Test
    fun pages_neverExceedContentHeight_andFullPageFits15Lines() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 30)
        val paged = paginator.paginate(chapter, spec)
        assertTrue(paged.pages.size > 1)
        paged.renderPages.forEach { page ->
            assertTrue(
                "页 ${page.pageIndex} 超出内容盒: ${page.usedHeightPx} > ${spec.contentHeightPx}",
                page.usedHeightPx <= spec.contentHeightPx
            )
            assertTrue(page.lines.size <= 15)
        }
        // 非章首页的满页应接近 15 行（12–15）
        val fullPage = paged.pages[1]
        assertTrue("满页行数: ${fullPage.lines.size}", fullPage.lines.size in 12..15)
    }

    @Test
    fun blockStartOffsets_mapCharsBackToPaginationBlocks() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 3, paragraphLength = 30)
        val paged = paginator.paginate(chapter, spec)
        // 合成标题块在 0，正文块从 1 开始；offsets 长度 = blocks + 1
        assertEquals(paged.blocks.size + 1, paged.blockStartOffsets.size)
        assertEquals(0, paged.blockStartOffsets[0])
        assertEquals(chapter.title.length, paged.blockStartOffsets[1])
        assertEquals(chapter.title.length + 30, paged.blockStartOffsets[2])
        assertEquals(1, paged.paginationBlockIndexOf(0))
        assertEquals(0, paged.contentBlockIndexOf(1))
        assertEquals(chapter.title.length + 30, paged.blockStartOffsets[2])
    }

    @Test
    fun imageBlock_occupiesOwnPage() {
        val chapter = ReaderTestFixtures.chapterWithBlocks(
            ContentBlock.Paragraph("雨落在屋檐上无声无息地汇成细流又顺着瓦片滑下去"),
            ContentBlock.Image(src = "mock://images/1.webp", alt = "雨夜"),
            ContentBlock.Paragraph("风从海面上来带着咸味和凉意把旧衣裳吹得猎猎作响")
        )
        val paged = paginator.paginate(chapter, spec)
        assertTrue(paged.pages.size >= 3)
        val imagePage = paged.pages.firstOrNull { page -> page.lines.isEmpty() && page.topBlockIndex > 0 }
        assertNotNull("应存在图片独占页", imagePage)
        val renderPage = paged.renderPages.first { it.pageIndex == imagePage!!.pageIndex }
        assertEquals("雨夜", renderPage.imageAlt)
        assertTrue(renderPage.lines.isEmpty())
    }

    @Test
    fun titleBlock_inContent_isNotDuplicated() {
        val chapter = ReaderTestFixtures.chapterWithBlocks(
            ContentBlock.Title("第9章 旧钟"),
            ContentBlock.Paragraph("旧钟走到整点时会慢半拍可镇上的人都说那半拍正好够他们想起一个人")
        )
        val paged = paginator.paginate(chapter, spec)
        assertEquals("第9章 旧钟", paged.titleText)
        assertEquals(0, paged.titleBlockIndex)
        assertTrue(!paged.syntheticTitleBlock)
        assertEquals(0, paged.paginationBlockIndexOf(0))
    }

    @Test
    fun pagination_isCancellable() {
        val chapter = ReaderTestFixtures.chapter(paragraphCount = 30)
        var thrown = false
        try {
            paginator.paginate(chapter, spec) { false }
        } catch (expected: java.util.concurrent.CancellationException) {
            thrown = true
        }
        assertTrue(thrown)
    }

    @Test
    fun readerTurnResolver_handlesChapterBoundaries() {
        // 本章末页再翻 → 下一章
        val next = ChapterNavigator.turn(TurnDirection.NEXT, currentChapterIndex = 1, currentPageIndex = 4, pageCount = 5, totalChapters = 10)
        assertTrue(next is PageTurnResult.NextChapter)
        // 本章首页再往前 → 上一章
        val previous = ChapterNavigator.turn(TurnDirection.PREV, currentChapterIndex = 1, currentPageIndex = 0, pageCount = 5, totalChapters = 10)
        assertTrue(previous is PageTurnResult.PreviousChapter)
        // 全书首页/末页 → 边界提示
        val first = ChapterNavigator.turn(TurnDirection.PREV, currentChapterIndex = 0, currentPageIndex = 0, pageCount = 5, totalChapters = 10)
        assertEquals(ChapterNavigator.MESSAGE_FIRST_PAGE, (first as PageTurnResult.Boundary).message)
        val last = ChapterNavigator.turn(TurnDirection.NEXT, currentChapterIndex = 9, currentPageIndex = 4, pageCount = 5, totalChapters = 10)
        assertEquals(ChapterNavigator.MESSAGE_LAST_PAGE, (last as PageTurnResult.Boundary).message)
    }
}
