package com.example.novelreplica.core.util.pagination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException

/**
 * T02 验收 3：15 行/页、段间距由参数传入（不写死）、页首不加段间距、图片 break、标题独占页。
 */
class PageComposerTest {

    private val params = PaginationParams(
        contentWidthPx = 954,
        contentHeightPx = 2190,
        linePitchPx = 138,
        paragraphGapPx = 50
    )
    private val composer = PageComposer(params)

    private fun lines(blockIndex: Int, count: Int, charsPerLine: Int = 15): List<BreakedLine> =
        (0 until count).map { i ->
            BreakedLine(
                blockIndex = blockIndex,
                charStart = i * charsPerLine,
                charEnd = (i + 1) * charsPerLine,
                lineIndexInBlock = i,
                widthPx = charsPerLine * 63f
            )
        }

    private fun paragraph(blockIndex: Int, count: Int, charsPerLine: Int = 15): ComposedBlock =
        ComposedBlock(blockIndex, BlockKind.PARAGRAPH, lines(blockIndex, count, charsPerLine))

    @Test
    fun fullPage_fits15Lines_at24dpMediumSpacing() {
        val pages = composer.compose(listOf(paragraph(0, 30)))
        assertEquals(2, pages.size)
        assertEquals(15, pages[0].lines.size)
        assertEquals(15, pages[1].lines.size)
        // 满页已用高度 = 15 × 138 = 2070px ≤ 2190px
        assertEquals(2070, pages[0].usedHeightPx)
    }

    @Test
    fun paragraphGap_isPassedAsParameter_andCausesPageBreak() {
        val local = PageComposer(
            PaginationParams(
                contentWidthPx = 954,
                contentHeightPx = 520,
                linePitchPx = 100,
                paragraphGapPx = 50
            )
        )
        val pages = local.compose(listOf(paragraph(0, 3, charsPerLine = 10), paragraph(1, 3, charsPerLine = 10)))
        // 3 行(300) + 段间距 50 + 第 1 行(100) = 450 ≤ 520；第 2 行需 550 > 520 → 换页
        assertEquals(2, pages.size)
        assertEquals(4, pages[0].lines.size)
        assertEquals(2, pages[1].lines.size)
        assertEquals(450, pages[0].usedHeightPx)
    }

    @Test
    fun pageTop_hasNoParagraphGapByDefault_butCanBeSwitched() {
        val noGap = PageComposer(
            PaginationParams(954, 300, 100, 50)
        )
        val pagesNoGap = noGap.compose(listOf(paragraph(0, 3, 10), paragraph(1, 1, 10)))
        assertEquals(2, pagesNoGap.size)
        assertEquals(100, pagesNoGap[1].usedHeightPx) // 页首不加段间距

        val withGap = PageComposer(
            PaginationParams(954, 300, 100, 50, addParagraphGapAtPageTop = true)
        )
        val pagesWithGap = withGap.compose(listOf(paragraph(0, 3, 10), paragraph(1, 1, 10)))
        assertEquals(150, pagesWithGap[1].usedHeightPx) // 开关打开后页首加段间距
    }

    @Test
    fun titleBlock_startsNewPage_andConsumesTopSpace() {
        // 24dp 下章标题占位：46 + 1.47×63 + 64 ≈ 203px（T02 以参数传入，不写死）
        val titleComposer = PageComposer(
            PaginationParams(
                contentWidthPx = 954,
                contentHeightPx = 2190,
                linePitchPx = 138,
                paragraphGapPx = 50,
                titleBlockHeightPx = 203
            )
        )
        val title = ComposedBlock(0, BlockKind.TITLE, lines(0, 1, charsPerLine = 8))
        val body = paragraph(1, 20)
        val pages = titleComposer.compose(listOf(title, body))
        // 标题块 203px + 标题行 138 + 段落行：341 + 13×138 = 2135 ≤ 2190（第 14 行 2273 超页）
        assertEquals(2, pages.size)
        assertEquals(14, pages[0].lines.size)
        assertEquals(0, pages[0].lines.first().blockIndex)
        assertEquals(0, pages[0].topBlockIndex)
        assertEquals(7, pages[1].lines.size)
    }

    @Test
    fun titleBlock_alwaysStartsNewPage() {
        val pages = PageComposer(PaginationParams(954, 1000, 100, 50)).compose(
            listOf(
                paragraph(0, 5, 10),
                ComposedBlock(1, BlockKind.TITLE, lines(1, 1, 8)),
                paragraph(2, 3, 10)
            )
        )
        assertEquals(5, pages[0].lines.size)
        assertEquals(1, pages[1].lines.first().blockIndex)
        assertTrue(pages[1].lines.size >= 1)
    }

    @Test
    fun imageBlock_occupiesOwnPage() {
        val pages = PageComposer(PaginationParams(954, 1000, 100, 50)).compose(
            listOf(
                paragraph(0, 2, 10),
                ComposedBlock(1, BlockKind.IMAGE, emptyList()),
                paragraph(2, 2, 10)
            )
        )
        assertEquals(3, pages.size)
        assertEquals(2, pages[0].lines.size)
        assertTrue(pages[1].isEmpty)
        assertEquals(1, pages[1].topBlockIndex)
        assertEquals(2, pages[2].lines.first().blockIndex)
    }

    @Test
    fun compose_isCancellable() {
        var thrown = false
        try {
            composer.compose(listOf(paragraph(0, 30))) { false }
        } catch (expected: CancellationException) {
            thrown = true
        }
        assertTrue("应按 ensureActive 语义抛 CancellationException", thrown)
    }

    @Test
    fun pageTopAnchor_pointsToFirstLine() {
        val pages = composer.compose(listOf(paragraph(0, 30)))
        assertEquals(0, pages[0].topBlockIndex)
        assertEquals(0, pages[0].topCharOffsetInBlock)
        assertEquals(15 * 15, pages[1].topCharOffsetInBlock) // 第二页首行 charStart
    }
}
