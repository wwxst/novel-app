package com.example.novelreplica.core.util.pagination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T02 验收 1/2：24dp/954px 假测度下普通行 15 字、段首行 13 字；避头尾禁则生效。
 * 假测度：CJK = 1em，latin = 0.5em（24dp → 63px）。
 */
class CjkTextBreakerTest {

    private val em = 63f
    private val measurer = CharWidthMeasurer { char ->
        if (CjkChars.isFullWidth(char)) em else em * 0.5f
    }
    private val breaker = CjkTextBreaker(measurer)

    @Test
    fun fullWidthLine_fits15Chars_at24dp() {
        val text = "一".repeat(40)
        val lines = breaker.breakBlock(text, blockIndex = 0, contentWidthPx = 954f)
        assertEquals(15, lines[0].charCount)
        assertEquals(15, lines[1].charCount)
        assertEquals(10, lines[2].charCount)
        // 行区间连续且覆盖全文
        assertEquals(0, lines[0].charStart)
        assertEquals(text.length, lines.last().charEnd)
    }

    @Test
    fun firstLine_fits13Chars_with2emIndent() {
        val text = "一".repeat(40)
        val lines = breaker.breakBlock(
            text,
            blockIndex = 0,
            contentWidthPx = 954f,
            firstLineIndentPx = 126f
        )
        assertEquals(13, lines[0].charCount)
        assertEquals(15, lines[1].charCount)
    }

    @Test
    fun kinsoku_movesCommaOffLineStart() {
        // 前 15 字正好占满一行，第 16 字是行首禁则的逗号 → 必须把第 15 字挪到下一行
        val text = "一".repeat(15) + "，" + "二".repeat(10)
        val lines = breaker.breakBlock(text, blockIndex = 0, contentWidthPx = 954f)
        assertEquals(14, lines[0].charCount)
        assertEquals('一', text[lines[1].charStart])
        assertFalse(CjkChars.forbidsLineStart(text[lines[1].charStart]))
    }

    @Test
    fun kinsoku_movesOpenBracketOffLineEnd() {
        // 第 15 字是行尾禁则的左括号 → 必须挪到下一行
        val text = "一".repeat(14) + "（" + "二".repeat(20)
        val lines = breaker.breakBlock(text, blockIndex = 0, contentWidthPx = 954f)
        assertEquals(14, lines[0].charCount)
        assertFalse(CjkChars.forbidsLineEnd(text[lines[0].charEnd - 1]))
    }

    @Test
    fun emptyText_yieldsNoLines() {
        assertTrue(breaker.breakBlock("", blockIndex = 0, contentWidthPx = 954f).isEmpty())
    }

    @Test
    fun latinWord_isNotSplitAcrossLines() {
        val text = "hello world hello"
        val lines = breaker.breakBlock(text, blockIndex = 0, contentWidthPx = 400f)
        // 行尾可能带一个空格；关键是不在词中间断行
        assertEquals("hello world", text.substring(lines[0].charStart, lines[0].charEnd).trim())
        assertTrue(lines.size >= 2)
    }

    @Test
    fun overlongLatinWord_hardSplitsIntoChars() {
        val lines = breaker.breakBlock("abcdefghij", blockIndex = 0, contentWidthPx = 100f)
        // 每个 ASCII 字符 31.5px → 100px 最多 3 个字符/行
        assertTrue(lines.size >= 4)
        assertTrue(lines.all { it.charCount <= 3 })
        assertEquals(10, lines.sumOf { it.charCount })
    }

    @Test
    fun mixedText_linesAreContiguousWithoutGaps() {
        val text = "春眠不觉晓处处闻啼鸟夜来风雨声花落知多少，hello world 123"
        val lines = breaker.breakBlock(text, blockIndex = 7, contentWidthPx = 500f)
        assertEquals(0, lines[0].charStart)
        assertEquals(text.length, lines.last().charEnd)
        for (i in 1 until lines.size) {
            assertEquals(lines[i - 1].charEnd, lines[i].charStart)
        }
        assertEquals(7, lines[0].blockIndex)
        assertEquals(lines.indices.toList(), lines.map { it.lineIndexInBlock })
    }
}
