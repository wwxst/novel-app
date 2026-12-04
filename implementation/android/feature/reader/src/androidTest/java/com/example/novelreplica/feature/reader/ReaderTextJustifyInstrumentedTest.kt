package com.example.novelreplica.feature.reader

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.novelreplica.feature.reader.engine.ReaderTextJustifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * **Q2 P2-04 两端对齐二次换行确认（instrumented）**。
 *
 * JVM 单测只能验证 `letterSpacingEm` 的单调性与边界；"是否真的触发 StaticLayout 二次换行"
 * 必须在真实字体度量下验证（JVM 无字体）。本测试用真实 `TextPaint` 构建单行 layout：
 * - 拉伸后行数必须仍为 1（没有因为浮点取整/末尾字距而折行）；
 * - `getLineWidth(0)` 必须 ≤ 可用宽度。
 */
@RunWith(AndroidJUnit4::class)
class ReaderTextJustifyInstrumentedTest {

    @Test
    fun justifiedSingleLine_staysSingleLineAndWithinWidth() {
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 63f }
        val text = "雨落在屋檐上无声无息地汇成" // 14 个 CJK 字符（< 15 字容量）
        val availableWidth = 954 // 24dp 边距 / 1080 宽
        val naturalWidth = paint.measureText(text)
        assertTrue("测试前置：自然宽度应小于可用宽度", naturalWidth < availableWidth)

        val spacing = ReaderTextJustifier.letterSpacingEm(
            lineWidthPx = naturalWidth,
            availableWidthPx = availableWidth.toFloat(),
            charCount = text.length,
            fontSizePx = 63,
            isLastLineOfBlock = false
        )
        assertTrue("非末行应有正的 letterSpacing", spacing > 0f)

        paint.letterSpacing = spacing
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, availableWidth)
            .setIncludePad(false)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1f)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()

        assertEquals("两端对齐不得把单行挤成两行（P2-04）", 1, layout.lineCount)
        assertTrue(
            "行宽 ${layout.getLineWidth(0)} 不得超过可用宽度 $availableWidth",
            layout.getLineWidth(0) <= availableWidth + 0.01f
        )
    }
}
