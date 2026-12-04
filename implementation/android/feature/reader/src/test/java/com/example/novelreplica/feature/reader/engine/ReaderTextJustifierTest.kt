package com.example.novelreplica.feature.reader.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 两端对齐：末行左对齐、满行拉伸、异常输入不越界。 */
class ReaderTextJustifierTest {

    @Test
    fun fullLine_getsPositiveExtraSpace() {
        val extra = ReaderTextJustifier.extraWidthPx(
            lineWidthPx = 945f,
            availableWidthPx = 954f,
            isLastLineOfBlock = false
        )
        assertEquals(9f, extra, 0.01f)
    }

    @Test
    fun lastLine_isLeftAligned() {
        assertEquals(
            0f,
            ReaderTextJustifier.extraWidthPx(500f, 954f, isLastLineOfBlock = true),
            0.01f
        )
        assertEquals(
            0f,
            ReaderTextJustifier.letterSpacingEm(500f, 954f, 10, 63, isLastLineOfBlock = true),
            0.0001f
        )
    }

    @Test
    fun letterSpacing_isSmallAndBounded() {
        val spacing = ReaderTextJustifier.letterSpacingEm(
            lineWidthPx = 945f,
            availableWidthPx = 954f,
            charCount = 15,
            fontSizePx = 63,
            isLastLineOfBlock = false
        )
        assertTrue(spacing > 0f)
        assertTrue(spacing < 0.05f)
        // Q2 P2-04：保留 0.5px 安全余量，保证 letterSpacing 后的渲染宽度 < 可用宽度
        // （letterSpacing 在行末字符后同样生效，吃满 extra 会触发 StaticLayout 二次换行）。
        assertEquals(
            (9f - ReaderTextJustifier.JUSTIFY_SAFETY_SLACK_PX) / (15 * 63f),
            spacing,
            0.0001f
        )
    }

    @Test
    fun overlongLine_getsNoNegativeSpacing() {
        assertEquals(
            0f,
            ReaderTextJustifier.letterSpacingEm(1000f, 954f, 15, 63, isLastLineOfBlock = false),
            0.0001f
        )
    }

    @Test
    fun pathologicalInput_isClamped() {
        val spacing = ReaderTextJustifier.letterSpacingEm(0f, 954f, 1, 63, isLastLineOfBlock = false)
        assertEquals(0f, spacing, 0.0001f)
        val large = ReaderTextJustifier.letterSpacingEm(0f, 100_000f, 2, 1, isLastLineOfBlock = false)
        assertTrue(large <= 0.5f)
    }
}
