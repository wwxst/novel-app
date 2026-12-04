package com.example.novelreplica.feature.reader.tts

import com.example.novelreplica.core.util.pagination.BlockKind
import com.example.novelreplica.feature.reader.engine.RenderLine
import com.example.novelreplica.feature.reader.engine.RenderPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 听书文本构建单测（task-23 / VS-P1-03 听书悬浮球）。
 *
 * 悬浮球点击后的真实行为依赖"当前页可朗读文本"：本测试保证标题/正文拼接、
 * 空页/空行处理与超长切块都确定，不依赖 Android `TextToSpeech`。
 */
class TtsTextBuilderTest {

    private fun line(text: String, index: Int = 0) = RenderLine(
        text = text,
        blockIndex = 0,
        charStart = 0,
        charEnd = text.length,
        lineIndexInBlock = index,
        kind = BlockKind.PARAGRAPH,
        topPx = 0,
        indentPx = 0,
        naturalWidthPx = 100f,
        isLastLineOfBlock = false
    )

    private fun page(title: String?, lines: List<RenderLine>) = RenderPage(
        pageIndex = 0,
        topBlockIndex = 0,
        topCharOffsetInBlock = 0,
        title = title,
        imageAlt = null,
        lines = lines,
        usedHeightPx = 0
    )

    @Test
    fun pageText_joinsTitleAndBodyLines() {
        val text = TtsTextBuilder.pageText(page("第1章 雨落", listOf(line("山路尽头"), line("有灯光。"))))
        assertEquals("第1章 雨落。山路尽头有灯光。", text)
    }

    @Test
    fun pageText_handlesTitleOnlyAndEmpty() {
        assertEquals("第1章 测试。", TtsTextBuilder.pageText(page("第1章 测试", emptyList())))
        assertEquals("", TtsTextBuilder.pageText(page(null, emptyList())))
        assertEquals("", TtsTextBuilder.pageText(null))
        // 空白行被跳过
        assertEquals("正文", TtsTextBuilder.pageText(page(null, listOf(line("  "), line("正文")))))
    }

    @Test
    fun chunk_shortTextIsSingleChunk() {
        assertEquals(listOf("短文本"), TtsTextBuilder.chunk("短文本"))
        assertTrue(TtsTextBuilder.chunk("").isEmpty())
    }

    @Test
    fun chunk_splitsLongTextAndPrefersPunctuation() {
        val sentence = "这是第一句话。"
        val text = sentence.repeat(20)
        val chunks = TtsTextBuilder.chunk(text, maxChars = 50)
        assertTrue("应切成多块", chunks.size > 1)
        assertEquals(text, chunks.joinToString(""))
        chunks.forEach { chunk -> assertTrue(chunk.length <= 50) }
        // 优先在句号后断开（除最后一块）
        chunks.dropLast(1).forEach { chunk -> assertTrue(chunk.endsWith("。")) }
    }

    @Test
    fun chunk_neverExceedsLimitForNoPunctuationText() {
        val text = "字".repeat(100)
        val chunks = TtsTextBuilder.chunk(text, maxChars = 30)
        assertEquals(text, chunks.joinToString(""))
        chunks.forEach { assertTrue(it.length <= 30) }
    }
}
