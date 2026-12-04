package com.example.novelreplica.feature.reader.engine

import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * **Q2 P2-05 测量口径说明的回归**：分页断行用的 [AndroidLineMeasurer] 对 CJK 固定按 1em，
 * 对全角标点同样按全角处理（否则标点会按西方字形宽度断行，与绘制侧不一致）；
 * 非 CJK 字符则委托 `Paint.measureText`。
 *
 * 这是"分页测量 == 绘制测量"的**已知近似**：绘制走 `StaticLayout` + 系统字体真实 advance，
 * 断行按 1em；差异只在字形 advance ≠ 1em 时出现（全角标点/emoji/字体回退），
 * 因此 instrumented 测试用真实字体验证 ink 几何（见 `ReaderGeometryInstrumentedTest`）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidLineMeasurerTest {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 63f }
    private val measurer = AndroidLineMeasurer(paint)

    @Test
    fun cjkCharacters_areMeasuredAsExactlyOneEm() {
        assertEquals(63f, measurer.widthOf('雨'), 0.0001f)
        assertEquals(63f, measurer.widthOf('落'), 0.0001f)
        // 全角标点也必须按 1em（CjkChars 口径与 CjkTextBreaker 的禁则表一致）。
        assertEquals(63f, measurer.widthOf('。'), 0.0001f)
        assertEquals(63f, measurer.widthOf('，'), 0.0001f)
    }

    @Test
    fun nonCjkCharacters_delegateToPaintMeasureText() {
        // 用固定宽度 Paint 子类证明"非 CJK 走 measureText"（不依赖 Robolectric 字体度量）。
        val fixed = AndroidLineMeasurer(FixedWidthPaint(42f).apply { textSize = 63f })
        assertEquals(42f, fixed.widthOf('a'), 0.0001f)
        assertEquals(42f, fixed.widthOf('Z'), 0.0001f)
    }

    private class FixedWidthPaint(private val fixedWidth: Float) : Paint() {
        override fun measureText(text: String?): Float = fixedWidth
    }
}
