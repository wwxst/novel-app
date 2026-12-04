package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.view.View
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P12 / task-31 听书悬浮球 View 级回归（Robolectric）。
 *
 * 覆盖本轮 P1 的两个真实缺陷：
 * 1. 旧实现初始化后**整个球是 GONE**（`LayoutParams.apply { visibility = GONE }` 误设到外层 View），
 *    设备 `dumpsys activity top` 实证 `ReaderTtsBallView ... G.E...... 0,0-0,0`；
 * 2. 旧实现没有 56dp 视觉尺寸兜底，内部子 View 可能 0×0。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderTtsBallViewTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun constructedBall_isVisible_andMeasures56Dp() {
        val ball = ReaderTtsBallView(context)
        assertEquals("初始化后球体必须 VISIBLE（旧缺陷：恒 GONE）", View.VISIBLE, ball.visibility)
        val spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        ball.measure(spec, spec)
        val expected = (ReaderTtsBallSpec.DIAMETER_DP * context.resources.displayMetrics.density).toInt()
        assertEquals("宽度 = 56dp", expected, ball.measuredWidth)
        assertEquals("高度 = 56dp", expected, ball.measuredHeight)
        assertTrue("内部圆球必须被测量（非 0×0）", ball.childCount >= 2)
        assertEquals(expected, ball.getChildAt(0).measuredWidth)
    }

    @Test
    fun idleShowsGlyph_playingShowsPauseBars() {
        val ball = ReaderTtsBallView(context)
        val glyph = ball.getChildAt(0) as TextView
        val pause = ball.getChildAt(1)
        assertEquals("「听」字", "听", glyph.text.toString())
        assertEquals("idle 显示「听」", View.VISIBLE, glyph.visibility)
        assertEquals("idle 隐藏暂停条", View.GONE, pause.visibility)
        assertFalse(ball.isPlaying)

        ball.setPlaying(true)
        assertEquals("播放态隐藏「听」", View.GONE, glyph.visibility)
        assertEquals("播放态显示暂停条", View.VISIBLE, pause.visibility)
        assertTrue(ball.isPlaying)

        ball.setPlaying(false)
        assertEquals(View.VISIBLE, glyph.visibility)
        assertEquals(View.GONE, pause.visibility)
    }

    @Test
    fun tapInvokesCallback() {
        val ball = ReaderTtsBallView(context)
        var taps = 0
        ball.onTap = { taps++ }
        ball.performClick()
        assertEquals("点击必须有真实回调（不是无响应假球）", 1, taps)
    }

    @Test
    fun ballColorAndGlyphColorMatchOriginalEvidence() {
        assertEquals(0xFF715E40.toInt(), ReaderTtsBallView.DEFAULT_BG)
        assertEquals(0xFFFFF1E0.toInt(), ReaderTtsBallSpec.GLYPH_COLOR)
        assertNotEquals("旧实现的暖白底 #FFF1E0 不是原版球底色", 0xFFFFF1E0.toInt(), ReaderTtsBallView.DEFAULT_BG)
    }

    @Test
    fun visibilityGating_matchesOriginalMenuStates() {
        val ball = ReaderTtsBallView(context)
        ball.visibility = if (ReaderTtsBallSpec.isVisible(true)) View.VISIBLE else View.GONE
        assertTrue(ball.isBallVisible)
        ball.visibility = if (ReaderTtsBallSpec.isVisible(false)) View.VISIBLE else View.GONE
        assertFalse(ball.isBallVisible)
    }
}
