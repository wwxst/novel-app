package com.example.novelreplica.core.util.chapter

import org.junit.Assert.assertEquals
import org.junit.Test

/** T02 验收：章节纯文本切分（CRLF/空行/缩进归一化）。 */
class ChapterSplitterTest {

    @Test
    fun splitsParagraphs_normalizingCrlfAndIndent() {
        val raw = "  第一段落。\r\n\r\n\u3000\u3000第二段落。\r\n第三段落。\r\n"
        val paragraphs = ChapterSplitter.splitIntoParagraphs(raw)
        assertEquals(listOf("第一段落。", "第二段落。", "第三段落。"), paragraphs)
    }

    @Test
    fun joinAndCharCount() {
        val paragraphs = listOf("一二三", "四 五")
        assertEquals("一二三\n四 五", ChapterSplitter.joinParagraphs(paragraphs))
        // 字数统计不含空白
        assertEquals(5, ChapterSplitter.charCount(paragraphs))
        assertEquals(emptyList<String>(), ChapterSplitter.splitIntoParagraphs(""))
    }
}
