package com.example.novelreplica.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T03 验收：
 * 1. 阅读设置默认值与 `data-schema.md §4` 一致；
 * 2. 19 档字号数组、四档行距 pitch/段距、5 档页边距与设备实测一致；
 * 3. 进度锚点字段齐备（`char_offset_in_paragraph` / `char_offset_in_chapter` / `layout_fingerprint`）。
 */
class ReaderSettingsTest {

    @Test
    fun defaults_matchDataSchema() {
        val settings = ReaderSettings()
        assertEquals(24, settings.fontSizeDp)
        assertEquals(1, settings.lineSpacingMode)
        // Q2 P1-06：默认页边距 = 1（适中 24dp / 内容盒 954px），与 feature:reader 唯一同源。
        assertEquals(1, settings.pageMarginMode)
        assertEquals(ReaderSettings.DEFAULT_PAGE_MARGIN_MODE, settings.pageMarginMode)
        assertEquals(24, ReaderSettings.PAGE_MARGIN_INK_DP.getValue(settings.pageMarginMode))
        assertEquals(2, settings.themeId)
        assertEquals(5, settings.darkThemeId)
        assertEquals(2, settings.pageTurnMode)
        assertTrue(settings.intelligentTheme)
    }

    @Test
    fun fontSizeSteps_matchMeasuredArray() {
        assertEquals(19, ReaderSettings.FONT_SIZE_STEPS_DP.size)
        assertTrue(ReaderSettings.isValidFontSize(13))
        assertTrue(ReaderSettings.isValidFontSize(24))
        assertTrue(ReaderSettings.isValidFontSize(44))
        assertFalse(ReaderSettings.isValidFontSize(14))
        assertFalse(ReaderSettings.isValidFontSize(99))
    }

    @Test
    fun spacingTables_matchDeviceMeasurements() {
        // [E:reader-interactions.md §4]：24dp 下四档行距 pitch / 段距额外
        assertEquals(listOf(113, 129, 138, 153), (-1..2).map { ReaderSettings.LINE_PITCH_PX_AT_24DP.getValue(it) })
        assertEquals(listOf(41, 49, 50, 63), (-1..2).map { ReaderSettings.PARAGRAPH_GAP_PX_AT_24DP.getValue(it) })
        // 页边距 5 档；智能匹配（4）按"适中"处理
        assertEquals(listOf(20, 24, 28, 32, 24), (0..4).map { ReaderSettings.PAGE_MARGIN_INK_DP.getValue(it) })
    }

    @Test
    fun readingProgress_hasAllAnchorFields() {
        val progress = ReadingProgress(
            bookId = "9000000000000000001",
            chapterId = "9100000000000000101",
            chapterIndex = 0,
            pageIndex = 3,
            paragraphIndex = 7,
            lineInParagraphOffset = 2,
            charOffsetInParagraph = 41,
            charOffsetInChapter = 512,
            layoutFingerprint = "abc"
        )
        assertEquals(7, progress.paragraphIndex)
        assertEquals(41, progress.charOffsetInParagraph)
        assertEquals(512, progress.charOffsetInChapter)
        assertEquals("abc", progress.layoutFingerprint)
        // 保留原版三字段，复刻写入与 paragraph/char 相同值
        assertEquals(0, progress.containerIndex)
        assertEquals("READ", progress.bookType)
        assertEquals("NOVEL", progress.genreType)
    }
}
